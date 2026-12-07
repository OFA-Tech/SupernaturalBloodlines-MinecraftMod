# Runs the GameTest server once per mod set and saves what each run printed.
#   tools/gating-matrix.ps1                      every set below
#   pwsh -Command "& ./tools/gating-matrix.ps1 -Sets 'none','vampirism,werewolves'"   chosen sets ('all' = every linked mod, no -PkeepOnly)
#   (with pwsh -File a comma list arrives as ONE set, so use -Command for several)
#   A set may carry extra Gradle flags after a bar, e.g. 'all|-PnoAccessories'.
# Per set, under build/gating/<set>/: latest.log, gradle.log, crash-reports (if any), result.txt.
# result.txt: state=<ran|tests-failed|boot-failed|build-failed|timeout>, exit, seconds, the GameTest summary lines, the failed tests, and notes.
#   ran           a "GAME TESTS COMPLETE" line was printed, and every failed required test is listed for this set in tools/gametest-known-failures.txt
#   tests-failed  a "GAME TESTS COMPLETE" line was printed, and a required test failed that is not in that list
#   build-failed  Gradle never started the server task (compile or configuration error)
#   boot-failed   the server task started and printed no completion line (mod loading or world load failed)
#   timeout       the run was killed after -TimeoutMinutes
# The exit code alone is not enough: an FML dependency stop and a mod-loading exception exit 0.
# Then read the logs with:  ./gradlew test --tests '*LogCheckMatrixTest' --rerun -i   (writes problems.txt per set)
# The runs use a game dir of their own, build/gating-run (-PgameTestDir), so run/ (and a world you play in) is never touched. Its world is
# deleted before every set: a reused world grows until the run runs out of memory.
# The script exits 1 when a set's state is not ran (Gradle's exit code is 1 for any failed required test, so it is only recorded); each set's line is added to build/gating/summary.csv as it ends.
param(
    [string[]]$Sets = @('all', 'all|-PnoAccessories', 'none', 'vampirism', 'vampirism,werewolves', 'tensura', 'enchanted', 'vampirism,enchanted',
        'vampirism,tensura', 'enchanted,tensura', 'vampirism,enchanted,geckolib', 'geckolib', 'curios', 'vampirism,curios', 'accessories', 'relativeblocks', 'vampirism,enchanted,relativeblocks',
        'burnt', 'vampirism,enchanted,burnt', 'smouldered', 'vampirism,smouldered', 'waystones', 'vampirism,enchanted,waystones',
        'sophisticatedbackpacks', 'sophisticatedbackpacks,sophisticatedstorage', 'vampirism,sophisticatedbackpacks', 'vampirism,werewolves,sophisticatedbackpacks'),
    [int]$TimeoutMinutes = 25
)
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

# Deletes a path, retrying while a dying JVM still holds it; returns an empty string on success or a note.
function Remove-WithRetry([string]$path) {
    if (-not (Test-Path $path)) { return '' }
    for ($try = 1; $try -le 5; $try++) {
        try { Remove-Item $path -Recurse -Force -ErrorAction Stop; return '' } catch { Start-Sleep -Seconds 3 }
    }
    return "could not delete $path (still in use): this run may have started from an old world or log"
}

# "<set> | <test>" lines: a test is known to fail only in the sets it is listed for
$knownRows = @(Get-Content (Join-Path $root 'tools/gametest-known-failures.txt') | ForEach-Object { $_.Trim() } | Where-Object { $_ -and -not $_.StartsWith('#') } |
    ForEach-Object { $s, $t = $_ -split '\|', 2; [pscustomobject]@{ Set = $s.Trim(); Test = $t.Trim() } })
$runDir = 'build/gating-run'
$allRan = $true
Remove-Item (Join-Path $root 'build/gating/summary.csv') -ErrorAction SilentlyContinue
foreach ($entry in $Sets) {
    $set, $extra = $entry -split '\|', 2
    $name = ($entry -replace ',', '+') -replace '\|-P', '-' -replace '\|', '-'
    $out = Join-Path $root "build/gating/$name"
    $knownFailures = @($knownRows | Where-Object { $_.Set -eq $name } | ForEach-Object { $_.Test })
    [void](Remove-WithRetry $out)
    New-Item -ItemType Directory -Path $out -Force | Out-Null
    $notes = @()
    foreach ($p in "$runDir/world", "$runDir/logs/latest.log", "$runDir/crash-reports") {
        $note = Remove-WithRetry $p
        if ($note) { $notes += $note; Write-Warning $note }
    }
    $gradleArgs = @('runGameTestServer', '--console=plain', "-PgameTestDir=$runDir")
    if ($set -ne 'all') { $gradleArgs += "-PkeepOnly=$set" }
    if ($extra) { $gradleArgs += $extra -split ' ' }
    Write-Host "== $name : ./gradlew $($gradleArgs -join ' ')"
    $clock = [Diagnostics.Stopwatch]::StartNew()
    $proc = Start-Process -FilePath (Join-Path $root 'gradlew.bat') -ArgumentList $gradleArgs -WorkingDirectory $root `
        -RedirectStandardOutput (Join-Path $out 'gradle.log') -RedirectStandardError (Join-Path $out 'gradle.err.log') -PassThru -NoNewWindow
    $timedOut = -not $proc.WaitForExit($TimeoutMinutes * 60 * 1000)
    if ($timedOut) {
        # gradlew.bat, the Gradle daemon and the game JVM are separate processes: kill the tree, stop the daemon, then any game JVM of this checkout
        & taskkill /T /F /PID $proc.Id 2>&1 | Out-Null
        & (Join-Path $root 'gradlew.bat') --stop 2>&1 | Out-Null
        Get-CimInstance Win32_Process -Filter "Name = 'java.exe'" | Where-Object { $_.CommandLine -like "*$root*" } |
            ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
        $code = 'timeout'
        $notes += "killed after $TimeoutMinutes minutes"
    } else {
        $code = $proc.ExitCode
    }
    $clock.Stop()
    if (Test-Path "$runDir/logs/latest.log") { Copy-Item "$runDir/logs/latest.log" $out }
    if (Test-Path "$runDir/crash-reports") { Copy-Item "$runDir/crash-reports" (Join-Path $out 'crash-reports') -Recurse }
    $gradleLog = @(Get-Content (Join-Path $out 'gradle.log'))
    $complete = @($gradleLog | Select-String 'GAME TESTS COMPLETE')
    $started = @($gradleLog | Select-String '^> Task :runGameTestServer').Count -gt 0
    # "[17:08:40] [Server thread/INFO] [minecraft/GameTestServer]:    - testname", under "N required tests failed :(" or "N optional tests failed"
    $summaryLines = @($gradleLog | Select-String '\[minecraft/GameTestServer\]: (\d+ (required|optional) tests failed.*)$' | ForEach-Object { $_.Matches[0].Groups[1].Value })
    $failed = @($gradleLog | Select-String '\[Server thread/INFO\] \[minecraft/GameTestServer\]:    - (\S+)$' | ForEach-Object { '- ' + $_.Matches[0].Groups[1].Value })
    $unknownFailures = @()
    $inRequired = $false
    foreach ($line in $gradleLog) {
        if (-not ($line -match '\[minecraft/GameTestServer\]: (.*)$')) { continue }
        $message = $Matches[1]
        if ($message -match '^\d+ required tests failed') { $inRequired = $true }
        elseif ($inRequired -and $message -match '^   - (\S+)$') { if ($knownFailures -notcontains $Matches[1]) { $unknownFailures += $Matches[1] } }
        else { $inRequired = $false }
    }
    $state = if ($timedOut) { 'timeout' } elseif ($complete.Count -and $unknownFailures.Count) { 'tests-failed' } elseif ($complete.Count) { 'ran' } elseif ($started) { 'boot-failed' } else { 'build-failed' }
    if ($unknownFailures.Count) { $notes += "required GameTests failed that are not in tools/gametest-known-failures.txt: $($unknownFailures -join ', ')" }
    $seconds = [int]$clock.Elapsed.TotalSeconds
    @("state=$state", "exit=$code", "seconds=$seconds", ($complete | ForEach-Object { ($_.Line -split ']: ', 2)[1] }), $summaryLines, $failed, ($notes | ForEach-Object { "note: $_" })) |
        ForEach-Object { $_ } | Set-Content (Join-Path $out 'result.txt')
    Add-Content (Join-Path $root 'build/gating/summary.csv') "$name,$state,$code,$seconds"
    if ($state -ne 'ran') { $allRan = $false }
    Write-Host "   $state exit=$code seconds=$seconds"
}
if (-not $allRan) { exit 1 }
