$ErrorActionPreference = 'Stop'
$jar = @(Get-ChildItem target -File -Filter 'document-similarity-engine-*.jar')
if ($jar.Count -ne 1) { throw 'Expected one packaged application' }
$entries = jar tf $jar[0].FullName
if ($LASTEXITCODE -or
    $entries -notcontains 'org/springframework/boot/loader/launch/JarLauncher.class' -or
    $entries -notcontains 'BOOT-INF/classes/com/mariabekiarova/docsimilarity/DocSimilarityApplication.class') {
    throw 'Missing Spring Boot launcher or application'
}
if ($entries -match '^BOOT-INF/lib/(.*jacoco|.*spotbugs|jmh-|.*junit|dependency-check|cyclonedx|osv-scanner|gitleaks)') {
    throw 'Unexpected test, quality or benchmark dependency'
}
Write-Host 'Boot launcher, entry point and runtime library checks passed'
