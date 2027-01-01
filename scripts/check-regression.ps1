#requires -Version 7.0
param(
    [ValidateSet('Quick','Backend','Integration','Full')][string]$Mode = 'Full',
    [string]$Python = 'python',
    [string]$Base,
    [switch]$Online
)
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
$root = Split-Path $PSScriptRoot
$work = New-Item -ItemType Directory (Join-Path ([IO.Path]::GetTempPath()) ("ats-tests-" + [guid]::NewGuid()))
$results = [ordered]@{}
$settings = @('-gs','../settings.xml','-s','../settings.xml')
if (!$Online) { $settings += '-o' }
$env:JAVA_TOOL_OPTIONS = '-XX:ActiveProcessorCount=2 -Xmx1024m'
$Python = (Get-Command $Python -CommandType Application).Source | Select-Object -First 1
$env:PATH = (Split-Path $Python) + [IO.Path]::PathSeparator + $env:PATH
function Invoke-RegressionStep([string]$Name,[string]$Folder,[scriptblock]$Run) {
    Write-Host "=== $Name ==="
    Push-Location $Folder
    try {
        $results[$Name] = 'FAIL'
        & $Run
        if ($LASTEXITCODE -eq 0) { $results[$Name] = 'PASS' }
        elseif ($Name -eq 'Maintenance' -and $LASTEXITCODE -eq 2) { $results[$Name] = 'INCOMPLETE' }
    } catch { Write-Warning $_.Exception.Message }
    finally { Pop-Location }
}
Write-Host "Isolated build directory $work"

if ($Mode -in 'Quick','Full') {
    $baseArgs = @()
    if ($Base) { $baseArgs = @('--base', $Base) }
    Invoke-RegressionStep Release $root { & $Python -I -B -X utf8 scripts/release.py }
    Invoke-RegressionStep Recruiting $root { & $Python -I -B -X utf8 scripts/generate_recruiting.py --check }
    Invoke-RegressionStep Contracts $root { & $Python -I -B -X utf8 scripts/check_migration.py }
    Invoke-RegressionStep Inventory $root { & $Python -I -B -X utf8 tests/performance/catalog/export.py --check }
    Invoke-RegressionStep ToolTests $root { & $Python -I -B -X utf8 -m unittest discover -s scripts }
    Invoke-RegressionStep Maintenance $root { & $Python -I -B -X utf8 scripts/maintenance.py @baseArgs }
    Invoke-RegressionStep Bootstrap $root { & $Python -I -B -X utf8 -m unittest discover -s database }
    Invoke-RegressionStep Installer $root { & $Python -I -B -X utf8 scripts/offline/test_installer.py }
    Invoke-RegressionStep Types "$root/web" { npm run typecheck }
    Invoke-RegressionStep Web "$root/web" {
        node --test --test-concurrency=2 --test-reporter=tap 'tests/*.test.mjs' |
            Tee-Object -FilePath "$work/tests.tap" | Where-Object { $_ -notmatch '^(ok |# Subtest:|  |1\.\.)' }
    }
    if ($results.Web -eq 'PASS') {
        $tap = Get-Content "$work/tests.tap"
        if (!($tap -cmatch '^# tests [1-9]\d*$') -or !($tap -cmatch '^# skipped 0$') -or
            !($tap -cmatch '^# todo 0$') -or !($tap -cmatch '^# cancelled 0$')) {
            $results.Web = 'INCOMPLETE'
        }
    }
}
if ($Mode -ne 'Quick') {
    New-Item -ItemType Directory -Path "$work/server","$work/database" | Out-Null
    Copy-Item "$root/server/src","$root/server/pom.xml" "$work/server" -Recurse
    Copy-Item "$root/database/baseline.sql" "$work/database"
    Set-Content "$work/settings.xml" '<settings/>'
}
if ($Mode -in 'Backend','Full') {
    Invoke-RegressionStep Maven "$work/server" { mvn @settings clean package }
}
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

if ($Mode -in 'Full','Integration') {
    # The staging tree contains no .env files, user profiles, production data or previous builds.
    Copy-Item "$root/release.json","$root/LICENSE","$root/README.md","$root/THIRD-PARTY-NOTICES.txt" $work
    Get-ChildItem -File "$root/database" | Copy-Item -Destination "$work/database"
    Copy-Item "$root/database/migrations" "$work/database" -Recurse
    Copy-Item "$root/scripts" $work -Recurse
    New-Item -ItemType Directory -Path "$work/web","$work/tests","$work/docs/versions","$work/contracts" | Out-Null
    Copy-Item "$root/contracts/*.json" "$work/contracts"
    Copy-Item "$root/docs/STATUS.md","$root/docs/guides" "$work/docs" -Recurse
    Copy-Item "$root/docs/versions/v0.7","$root/docs/versions/v0.8","$root/docs/versions/v0.9" "$work/docs/versions" -Recurse
    Copy-Item "$root/tests/v06" "$work/tests" -Recurse
    foreach ($item in 'src','public','scripts','tests','index.html','careers.html','package*.json','vite.config.ts','tsconfig.json') {
        Copy-Item "$root/web/$item" "$work/web" -Recurse
    }
    Invoke-RegressionStep PostgreSQL $work { & $Python -B -X utf8 database/verify_postgres.py }
    Invoke-RegressionStep Continuity $work { & $Python -I -B -X utf8 -m unittest discover -s tests/v06 }
    Invoke-RegressionStep Baseline $work { & $Python -I -B -X utf8 tests/v06/baseline.py }
    if ($Mode -eq 'Integration') {
        Invoke-RegressionStep Jar "$work/server" { mvn @settings '-DskipTests' clean package }
    }
    $ciOptions = @('--ignore-scripts','--no-audit','--no-fund')
    if (!$Online) { $ciOptions += '--offline' }
    Invoke-RegressionStep WebInstall "$work/web" { npm ci @ciOptions }
    Invoke-RegressionStep Build "$work/web" { npm run build:preview }
    if ($results.Build -eq 'PASS') {
        Invoke-RegressionStep Entrypoints $work { & $Python -I -B -X utf8 web/tests/browser-entrypoints.py web/dist --channel chrome }
        Invoke-RegressionStep Collaboration $work { & $Python -I -B -X utf8 web/tests/browser-v07-team.py web/dist }
        Invoke-RegressionStep Mobile $work { & $Python -I -B -X utf8 web/tests/browser-v07-mobile.py web/dist }
        Invoke-RegressionStep Website $work { & $Python -I -B -X utf8 tests/v06/brand_browser.py web/dist }
        Invoke-RegressionStep Forms $work { & $Python -I -B -X utf8 scripts/offline/verify_forms.py web/dist }
        Invoke-RegressionStep Access $work { & $Python -I -B -X utf8 tests/v06/baseline_access.py --browser }
        foreach ($panel in 'privacy','talent','data') {
            Invoke-RegressionStep "Build-$panel" "$work/web" { node tests/build-recruiting-panel.mjs "--$panel" }
        }
        foreach ($panel in 'migration','privacy','data') {
            Invoke-RegressionStep "Panel-$panel" $work { & $Python -I -B -X utf8 "web/tests/browser-v06-$panel.py" }
        }
        Invoke-RegressionStep Offer $work { & $Python -I -B -X utf8 scripts/verify_offer_panel.py }
        $integration = 'TeamPanelIT','BrandPanelIT','PrivacyPanelIT','PrivacyContinuityIT','OfflineRecruitmentIT','RecruitingPanelIT'
        Invoke-RegressionStep Staff "$work/server" { mvn @settings "-Dtest=$($integration -join ',')" test }
        if ($results.Staff -eq 'PASS') {
            foreach ($class in $integration) {
                $file = "$work/server/target/surefire-reports/TEST-org.openats.infrastructure.security.$class.xml"
                if (!(Test-Path -LiteralPath $file)) { $results.Staff = 'INCOMPLETE'; continue }
                $suite = ([xml](Get-Content -Raw -LiteralPath $file)).testsuite
                if (![int]$suite.tests -or [int]$suite.skipped) { $results.Staff = 'INCOMPLETE' }
            }
        }
        Invoke-RegressionStep Login $work { & $Python -I -B -X utf8 scripts/verify_login_page.py }
        Invoke-RegressionStep Preview $work { & $Python -I -B -X utf8 scripts/package_preview.py }
        Invoke-RegressionStep Demo $work { & $Python -I -B -X utf8 scripts/preview.py --demo-data --governance-demo --single-approval --check }
        if (Test-Path "$work/server/target/openats-server.jar") {
            New-Item -ItemType Directory -Path "$work/package" | Out-Null
            Copy-Item "$work/server/target/openats-server.jar" "$work/package/server.jar"
            Copy-Item "$work/database/baseline.sql" "$work/package"
            Copy-Item "$work/web/dist" "$work/package/web" -Recurse
            Invoke-RegressionStep Candidate $work { & $Python -I -B -X utf8 tests/v06/candidate_http.py package }
            Invoke-RegressionStep Guest $work { & $Python -I -B -X utf8 tests/v06/guest_http.py package }
        } else { $results.Candidate = 'NOT_RUN' }
    } else { $results.Browser = 'NOT_RUN' }
}
$results | ConvertTo-Json | Tee-Object -FilePath "$work/summary.json"
Write-Host 'Regression only. No vulnerability or credential scan. Not release approval.'
$resultCode = 0
if ($results.Values -contains 'FAIL') { $resultCode = 1 }
elseif ($results.Values -contains 'INCOMPLETE' -or $results.Values -contains 'NOT_RUN') { $resultCode = 2 }
& $Python -I -B -X utf8 "$root/scripts/agent_workflow.py" --mode $Mode --summary "$work/summary.json" --exit-code $resultCode
if ($resultCode -eq 1) { exit 1 }
exit $LASTEXITCODE
