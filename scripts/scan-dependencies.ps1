# Run from the repository root in PowerShell 7 with OSV-Scanner on PATH.
param([string]$Scanner = 'osv-scanner')
$ErrorActionPreference = 'Stop'

function Invoke-InventoryScan([string]$Path) {
    & $Scanner scan source --offline --download-offline-databases -L $Path
    if ($LASTEXITCODE) { throw "Scan failed or reported findings for $Path" }
}

foreach ($pom in 'pom.xml', 'benchmarks/pom.xml') {
    .\mvnw.cmd -ntp -f $pom org.cyclonedx:cyclonedx-maven-plugin:2.9.1:makeBom '-DincludeTestScope=true' '-DoutputFormat=json'
    if ($LASTEXITCODE) { throw "Inventory failed for $pom" }
    Invoke-InventoryScan (Join-Path (Split-Path (Resolve-Path $pom)) 'target/bom.json')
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
    'org.cyclonedx:cyclonedx-maven-plugin:2.9.1'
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
Invoke-InventoryScan $path
