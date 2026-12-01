#!/usr/bin/env bash
# CI: runs the GameTest server once for one set and saves its log for LogCheckMatrixTest.
#   tools/ci-gametest.sh <name> [gradle flags...]
# Starts from a fresh world in a game dir of its own, build/gating-run (-PgameTestDir, as tools/gating-matrix.ps1), so run/ and a world you
# play in are never touched; then saves its logs/latest.log, gradle.log and result.txt to build/gating/<name>/.
# A run is killed after 25 minutes (state=timeout), so a hung boot cannot hold the job until GitHub's 6-hour limit.
# It does not judge the run: Gradle's exit code says nothing about a boot failure (an FML dependency stop exits 0) and is
# non-zero for any failed required test (tools/gametest-known-failures.txt says which may fail; it is empty). The workflow's last step runs LogCheckMatrixTest,
# which fails a set without a completion line, with an unknown required failure, or with a LogCheck problem.
set -u
name="$1"
shift
out="build/gating/$name"
dir="build/gating-run"
# the core config and build.gradle's -PpartsOff backup too: a killed partsOff run never restores them, and its switches would leak into later sets
rm -rf "$dir/world" "$dir/crash-reports" "$dir/logs/latest.log" "$dir/config/supernaturalbloodlines-common.toml" build/partsOff.bak "$out"
mkdir -p "$out"
timeout --kill-after=1m 25m ./gradlew runGameTestServer --console=plain "-PgameTestDir=$dir" "$@" 2>&1 | tee "$out/gradle.log"
code=${PIPESTATUS[0]}
if [ -f "$dir/logs/latest.log" ]; then cp "$dir/logs/latest.log" "$out/"; fi
if [ -d "$dir/crash-reports" ]; then cp -r "$dir/crash-reports" "$out/"; fi
if [ "$code" = 124 ] || [ "$code" = 137 ]; then
  state=timeout
  # the game JVM is the daemon's child, not this script's: stop the daemon, then any game JVM still on this game dir
  ./gradlew --stop >/dev/null 2>&1 || true
  pkill -f "$dir" >/dev/null 2>&1 || true
elif grep -q 'GAME TESTS COMPLETE' "$out/gradle.log"; then state=ran; else state=boot-failed; fi
printf 'state=%s\nexit=%s\n' "$state" "$code" > "$out/result.txt"
echo "$name: state=$state exit=$code"
