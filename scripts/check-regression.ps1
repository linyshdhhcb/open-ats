#requires -Version 7.0
param([string]$Python = 'python')
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
$root = Split-Path $PSScriptRoot
$work = New-Item -ItemType Directory (Join-Path $env:TEMP ("ats-tests-" + [guid]::NewGuid()))
$results = [ordered]@{}
function Invoke-RegressionStep([string]$Name,[string]$Folder,[scriptblock]$Run) {
    Push-Location $Folder
    try {
        $results[$Name] = 'FAIL'
        & $Run
        if ($LASTEXITCODE -eq 0) { $results[$Name] = 'PASS' }
    } catch { Write-Warning $_.Exception.Message }
    finally { Pop-Location }
}
Write-Host "Isolated build directory $work"
New-Item -ItemType Directory -Path "$work/server","$work/database" | Out-Null
Copy-Item "$root/server/src","$root/server/pom.xml" "$work/server" -Recurse
Copy-Item "$root/database/baseline.sql" "$work/database"
Set-Content "$work/settings.xml" '<settings/>'
Invoke-RegressionStep Maven "$work/server" { mvn -o -gs ../settings.xml -s ../settings.xml clean package }
if ($results.Maven -eq 'PASS') {
    $reports = Get-ChildItem "$work/server/target/surefire-reports/TEST-*.xml"
    $count = $skips = 0
    $postgresSuites = @('PersonalDataPostgresTest', 'DictionaryWritePostgresTest')
    foreach ($report in $reports) {
        $suite = ([xml](Get-Content -Raw -LiteralPath $report.FullName)).testsuite
        $count += [int]$suite.tests
        $skips += [int]$suite.skipped
        if ([int]$suite.tests -gt 0) {
            $postgresSuites = @($postgresSuites | Where-Object { $_ -ne ($suite.name -split '\.')[-1] })
        }
        foreach ($item in $suite.testcase) {
            if ($null -ne $item.skipped) { Write-Warning "Skipped $($item.classname).$($item.name)" }
        }
    }
    Write-Host "JUnit total $count, skipped $skips"
    if ($postgresSuites.Count) { Write-Warning "Missing PostgreSQL tests: $($postgresSuites -join ', ')" }
    if (!$count -or $skips -or $postgresSuites.Count) { $results.Maven = 'INCOMPLETE' }
}
Invoke-RegressionStep Web "$root/web" { node --test 'tests/*.test.mjs' }
Invoke-RegressionStep Migration $root { & $Python -I -B -X utf8 scripts/check_migration.py }
Invoke-RegressionStep Bootstrap $root { & $Python -I -B -m unittest discover -s database -p test_create_local_admin.py }
$results | ConvertTo-Json | Tee-Object -FilePath "$work/summary.json"
Write-Host 'Regression only. No vulnerability or credential scan. Not release approval.'
if ($results.Values -contains 'FAIL') { exit 1 }
if ($results.Values -contains 'INCOMPLETE') { exit 2 }
exit 0
