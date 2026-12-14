#requires -Version 7.2
param([string]$Scanner = 'osv-scanner')
$ErrorActionPreference = 'Stop'
$wrapper = if ($IsWindows) { './mvnw.cmd' } else { './mvnw' }
$treePlugin = 'org.apache.maven.plugins:maven-dependency-plugin:3.11.0'
$bomPlugin = 'org.cyclonedx:cyclonedx-maven-plugin:2.9.1'

function Get-ResolvedCoordinates($Node) {
    foreach ($child in $Node.children) {
        "$($child.groupId):$($child.artifactId):$($child.version)"
        Get-ResolvedCoordinates $child
    }
}

function Read-Inventory([string]$Path) {
    $bom = Get-Content -Raw $Path | ConvertFrom-Json
    if ($bom.bomFormat -ne 'CycloneDX' -or $bom.components -isnot [array] -or !$bom.components.Count) {
        throw "Invalid or empty inventory $Path"
    }
    foreach ($item in $bom.components) {
        $purl = "pkg:maven/$($item.group)/$($item.name)@$($item.version)"
        if (!$item.group -or !$item.name -or !$item.version -or ($item.purl -split '\?')[0] -cne $purl) {
            throw "Incomplete Maven component in $Path"
        }
    }
    $bom.components
}

$paths = foreach ($pom in 'pom.xml', 'benchmarks/pom.xml') {
    $target = Join-Path (Split-Path (Resolve-Path $pom)) 'target'
    $path = Join-Path $target 'bom.json'
    & $wrapper -B -ntp -f $pom "${treePlugin}:tree" "${bomPlugin}:makeBom" `
        '-DoutputType=json' '-DoutputFile=target/dependency-tree.json' `
        '-DincludeTestScope=true' '-DoutputFormat=json' | Out-Host
    if ($LASTEXITCODE) { throw "Inventory generation failed for $pom" }
    $tree = Get-Content -Raw (Join-Path $target 'dependency-tree.json') | ConvertFrom-Json
    $resolved = @(Get-ResolvedCoordinates $tree | Sort-Object -Unique)
    $inventory = @(Read-Inventory $path | ForEach-Object { "$($_.group):$($_.name):$($_.version)" })
    if (!$resolved.Count -or (Compare-Object $resolved $inventory -CaseSensitive)) {
        throw "CycloneDX inventory differs from the resolved tree for $pom"
    }
    $path
}

# Direct tools only. Review this list when changing build or packaging plugins.
$root = ([xml](Get-Content -Raw pom.xml)).project
$bench = ([xml](Get-Content -Raw benchmarks/pom.xml)).project
$boot = $root.parent.version
$jmh = $bench.properties.'jmh.version'
$plugins = @($root.build.plugins.plugin) + @($root.profiles.profile.build.plugins.plugin) + @($bench.build.plugins.plugin)
$coordinates = @(
    "org.springframework.boot:spring-boot-jarmode-tools:$boot"
    "org.springframework.boot:spring-boot-loader:$boot"
    "org.openjdk.jmh:jmh-generator-annprocess:$jmh"
    $bomPlugin
    $treePlugin
    foreach ($plugin in $plugins) {
        $version = $plugin.version
        if ($plugin.artifactId -eq 'spring-boot-maven-plugin') { $version = $boot }
        if (!$version) { throw "Missing version for $($plugin.artifactId)" }
        "$($plugin.groupId):$($plugin.artifactId):$version"
    }
)
$components = foreach ($coordinate in ($coordinates | Sort-Object -Unique)) {
    $group, $name, $version = $coordinate.Split(':')
    @{ type = 'library'; group = $group; name = $name; version = $version; purl = "pkg:maven/$group/$name@$version" }
}
$path = 'target/tools.cdx.json'
@{ bomFormat = 'CycloneDX'; specVersion = '1.6'; version = 1; components = $components } |
    ConvertTo-Json -Depth 5 | Set-Content -Encoding utf8 $path
$paths += $path

function Assert-CurrentDatabase([string]$Cache) {
    $archive = Join-Path $Cache 'osv-scalibr/Maven/all.zip'
    if (!(Test-Path $archive -PathType Leaf)) { throw 'OSV Maven database download missing' }
    $headers = (Invoke-WebRequest -Method Head -TimeoutSec 60 `
        'https://osv-vulnerabilities.storage.googleapis.com/Maven/all.zip').Headers
    $published = [DateTimeOffset]::Parse([string]($headers['Last-Modified'] | Select-Object -First 1))
    $age = [DateTimeOffset]::UtcNow - $published
    if ($age.TotalDays -gt 7 -or $age.TotalMinutes -lt -5) { throw "Stale or invalid OSV database timestamp $published" }
    # Match the publisher's object checksum over HTTPS to detect a stale cache or partial download.
    $digest = [Convert]::ToBase64String([Convert]::FromHexString((Get-FileHash $archive -Algorithm MD5).Hash))
    if (($headers['x-goog-hash'] -join ',') -cnotmatch ('md5=' + [regex]::Escape($digest))) {
        throw 'Downloaded OSV database differs from current publisher metadata'
    }
    Write-Host "Verified Maven database published $($published.UtcDateTime.ToString('u'))"
}

$previous = $env:OSV_SCANNER_LOCAL_DB_CACHE_DIRECTORY
$cache = Join-Path ([IO.Path]::GetTempPath()) ("docsim-osv-" + [guid]::NewGuid())
$env:OSV_SCANNER_LOCAL_DB_CACHE_DIRECTORY = $cache
$refresh = @('--download-offline-databases')
$findings = 0
try {
    foreach ($path in $paths) {
        $expected = @(Read-Inventory $path)
        $report = Join-Path $cache (([guid]::NewGuid().ToString()) + '.json')
        [IO.Directory]::CreateDirectory($cache) | Out-Null
        & $Scanner scan source --offline @refresh --all-packages --format json --output-file $report -L $path
        $code = $LASTEXITCODE
        if ($code -notin 0,1) { throw "OSV execution or database refresh failed with exit $code for $path" }
        if ($refresh) {
            Assert-CurrentDatabase $cache
            $refresh = @()
        }
        $result = Get-Content -Raw $report | ConvertFrom-Json
        $packages = @($result.results.packages)
        if (!$packages.Count -or (Compare-Object $expected.purl $packages.package.purl -CaseSensitive)) {
            throw "Incomplete OSV package coverage for $path"
        }
        $affected = @($packages | Where-Object vulnerabilities)
        if ($code -eq 1 -and !$affected.Count) { throw "OSV failed without confirmed findings for $path" }
        Write-Host "$(Resolve-Path -Relative $path) - $($packages.Count) packages checked, $($affected.Count) affected"
        foreach ($entry in $affected) {
            Write-Host "$($entry.package.name) $($entry.package.version) $($entry.vulnerabilities.id -join ', ')"
        }
        $findings += $affected.Count
    }
} finally {
    $env:OSV_SCANNER_LOCAL_DB_CACHE_DIRECTORY = $previous
}
if ($findings) { throw "Vulnerabilities reported in $findings inventory entries" }
