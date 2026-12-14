# Publish only fixed keys and numeric counters. Missing reports stay absent on early failure.
$ErrorActionPreference = 'Stop'
$summary = [ordered]@{}
$reports = @(Get-ChildItem target/surefire-reports/TEST-*.xml -ErrorAction SilentlyContinue)
if ($reports.Count) {
    $tests = [ordered]@{ tests = 0; failures = 0; errors = 0; skipped = 0 }
    foreach ($file in $reports) {
        $suite = ([xml](Get-Content -Raw -LiteralPath $file.FullName)).testsuite
        foreach ($key in @($tests.Keys)) {
            $tests[$key] += [int]$suite.$key
        }
    }
    $summary.surefire = $tests
}
if (Test-Path target/site/jacoco/jacoco.xml) {
    $report = ([xml](Get-Content -Raw target/site/jacoco/jacoco.xml)).report
    $summary.jacoco = [ordered]@{}
    foreach ($metric in 'LINE','BRANCH','METHOD','INSTRUCTION') {
        $counter = $report.counter | Where-Object type -eq $metric
        $summary.jacoco[$metric] = @{ covered = [int]$counter.covered; missed = [int]$counter.missed }
    }
}
if (Test-Path target/spotbugsXml.xml) {
    $bugs = ([xml](Get-Content -Raw target/spotbugsXml.xml)).BugCollection
    $summary.spotbugs = @{
        findings = [int]$bugs.FindBugsSummary.total_bugs
        errors = [int]$bugs.Errors.errors
        missingClasses = [int]$bugs.Errors.missingClasses
    }
}
if ($summary.Count) {
    $summary | ConvertTo-Json -Depth 4 | Set-Content -Encoding utf8 target/quality-summary.json
}
