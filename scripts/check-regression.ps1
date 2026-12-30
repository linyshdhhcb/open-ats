#requires -Version 7.0
param([string]$Python = 'python', [string]$V03Snapshot)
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
$replayArgs = @()
if ($V03Snapshot) {
    $snapshot = (Resolve-Path -LiteralPath $V03Snapshot).Path
    Copy-Item -LiteralPath "$root/database/migrations" -Destination "$work/database" -Recurse
    $replayArgs = @('-Dopenats.replayV03=true', "-Dopenats.v03Snapshot=$snapshot")
}
Invoke-RegressionStep Maven "$work/server" { mvn -o -gs ../settings.xml -s ../settings.xml @replayArgs clean package }
if ($results.Maven -eq 'PASS') {
    $reports = Get-ChildItem "$work/server/target/surefire-reports/TEST-*.xml"
    $count = $skips = 0
    # Check the same matrix that was packaged with this test run. A suite may start but run no cases.
    $matrix = Get-Content -LiteralPath "$work/server/src/test/resources/security/api-authorization.md" |
        Where-Object { $_ -cmatch '^\| (GET|POST) ' }
    $required = [Collections.Generic.HashSet[string]]::new([StringComparer]::Ordinal)
    foreach ($row in $matrix) {
        foreach ($test in ($row.Split('|')[8].Trim() -split ',\s*')) {
            [void]$required.Add($test)
        }
    }
    $expected = $required.Count
    $entries = 0
    foreach ($report in $reports) {
        $suite = ([xml](Get-Content -Raw -LiteralPath $report.FullName)).testsuite
        $count += [int]$suite.tests
        $skips += [int]$suite.skipped
        foreach ($item in $suite.testcase) {
            if ($null -ne $item.skipped) {
                Write-Warning "Skipped $($item.classname).$($item.name)"
                continue
            }
            if ($null -ne $item.failure -or $null -ne $item.error) { continue }
            $className = ($item.classname -split '\.')[-1]
            $methodName = ($item.name -split '[\[(]', 2)[0]
            $reference = "$className#$methodName"
            if ($reference -ceq 'ManagementAccessTest#enforceEndpointContract') { $entries++ }
            [void]$required.Remove($reference)
        }
    }
    Write-Host "JUnit total $count, skipped $skips"
    Write-Host "Authorization entries $entries/$($matrix.Count), evidence methods $($expected - $required.Count)/$expected"
    if ($required.Count) { Write-Warning "Missing authorization tests: $($required -join ', ')" }
    if (!$count -or $skips -or !$expected -or $required.Count -or $entries -ne $matrix.Count) {
        $results.Maven = 'INCOMPLETE'
    }
}
Invoke-RegressionStep Web "$root/web" { node --test 'tests/*.test.mjs' }
Invoke-RegressionStep Migration $root { & $Python -I -B -X utf8 scripts/check_migration.py }
Invoke-RegressionStep Bootstrap $root { & $Python -I -B -m unittest discover -s database -p test_create_local_admin.py }
$results | ConvertTo-Json | Tee-Object -FilePath "$work/summary.json"
Write-Host 'Regression only. No vulnerability or credential scan. Not release approval.'
if ($results.Values -contains 'FAIL') { exit 1 }
if ($results.Values -contains 'INCOMPLETE') { exit 2 }
exit 0
