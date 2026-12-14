$ErrorActionPreference = 'Stop'
$listing = java -jar benchmarks/target/benchmarks.jar -l
if ($LASTEXITCODE) { throw 'JMH discovery failed' }
$listing | Write-Host
$expected = 'allPairs','characters','contiguous','cosine','jaccard','lcs','normalize','reference','words' |
    ForEach-Object { "com.mariabekiarova.docsimilarity.bench.EngineBench.$_" }
$actual = @($listing | Where-Object { $_.Trim() -and $_.Trim() -ne 'Benchmarks:' })
if (Compare-Object $expected $actual -CaseSensitive) { throw 'Unexpected JMH method list' }
