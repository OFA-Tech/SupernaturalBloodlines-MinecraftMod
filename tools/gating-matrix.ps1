# Runs the GameTest server once per mod set and saves what each run printed.
#   tools/gating-matrix.ps1                      every set below
#   pwsh -Command "& ./tools/gating-matrix.ps1 -Sets 'none','vampirism,werewolves'"   chosen sets ('all' = every linked mod, no -PkeepOnly)
#   (with pwsh -File a comma list arrives as ONE set, so use -Command for several)
#   A set may carry extra Gradle flags after a bar, e.g. 'all|-PnoAccessories'.
# Per set, under build/gating/<set>/: latest.log, gradle.log, crash-reports (if any), result.txt.
# result.txt says "ran" or "boot-failed" (no GameTest summary line), the exit code, the seconds and the failed tests.
# The exit code alone is not enough: a mod-loading crash exits 0.
# Then read the logs with:  ./gradlew test --tests '*LogCheckMatrixTest' --rerun -i   (writes problems.txt per set)
# The test world (run/world) is deleted before every set: a reused world grows until the run runs out of memory.
param(
    [string[]]$Sets = @('all', 'all|-PnoAccessories', 'none', 'vampirism', 'vampirism,werewolves', 'tensura', 'enchanted', 'vampirism,enchanted',
        'vampirism,tensura', 'enchanted,tensura', 'vampirism,enchanted,geckolib', 'geckolib', 'curios', 'vampirism,curios', 'accessories'),
    [int]$TimeoutMinutes = 25
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root
$summary = @()
foreach ($entry in $Sets) {
    $set, $extra = $entry -split '\|', 2
    $name = ($entry -replace ',', '+') -replace '\|-P', '-' -replace '\|', '-'
    $out = Join-Path $root "build/gating/$name"
    if (Test-Path $out) { Remove-Item $out -Recurse -Force }
    New-Item -ItemType Directory -Path $out | Out-Null
    foreach ($p in 'run/world', 'run/logs/latest.log', 'run/crash-reports') {
        if (Test-Path $p) { Remove-Item $p -Recurse -Force }
    }
    $gradleArgs = @('runGameTestServer', '--console=plain')
    if ($set -ne 'all') { $gradleArgs += "-PkeepOnly=$set" }
    if ($extra) { $gradleArgs += $extra -split ' ' }
    Write-Host "== $name : ./gradlew $($gradleArgs -join ' ')"
    $clock = [Diagnostics.Stopwatch]::StartNew()
    $proc = Start-Process -FilePath (Join-Path $root 'gradlew.bat') -ArgumentList $gradleArgs -WorkingDirectory $root `
        -RedirectStandardOutput (Join-Path $out 'gradle.log') -RedirectStandardError (Join-Path $out 'gradle.err.log') -PassThru -NoNewWindow
    if (-not $proc.WaitForExit($TimeoutMinutes * 60 * 1000)) {
        Stop-Process -Id $proc.Id -Force
        $code = 'timeout'
    } else {
        $code = $proc.ExitCode
    }
    $clock.Stop()
    if (Test-Path 'run/logs/latest.log') { Copy-Item 'run/logs/latest.log' $out }
    if (Test-Path 'run/crash-reports') { Copy-Item 'run/crash-reports' (Join-Path $out 'crash-reports') -Recurse }
    $gradleLog = Get-Content (Join-Path $out 'gradle.log')
    $complete = $gradleLog | Select-String 'GAME TESTS COMPLETE'
    $state = if ($complete) { 'ran' } else { 'boot-failed' }
    $failed = @($gradleLog | Select-String '^\[[^\]]+\] \[[^\]]+\] \[[^\]]+\]:\s+- \S+$' | ForEach-Object { ($_.Line -split ']: ', 2)[1].Trim() })
    $seconds = [int]$clock.Elapsed.TotalSeconds
    @("state=$state", "exit=$code", "seconds=$seconds", ($complete | ForEach-Object { ($_.Line -split ']: ', 2)[1] }), $failed) |
        Set-Content (Join-Path $out 'result.txt')
    $summary += "$name,$state,$code,$seconds"
    Write-Host "   $state exit=$code seconds=$seconds"
}
$summary | Add-Content (Join-Path $root 'build/gating/summary.csv')
