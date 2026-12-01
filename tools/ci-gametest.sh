#!/usr/bin/env bash
# CI: runs the GameTest server once for one set and saves its log for LogCheckMatrixTest.
#   tools/ci-gametest.sh <name> [gradle flags...]
# Starts from a fresh world, then saves run/logs/latest.log, gradle.log and result.txt to build/gating/<name>/.
# It does not judge the run: Gradle's exit code says nothing about a boot failure (an FML dependency stop exits 0) and is
# non-zero for the known failures in tools/gametest-known-failures.txt. The workflow's last step runs LogCheckMatrixTest,
# which fails a set without a completion line, with an unknown required failure, or with a LogCheck problem.
set -u
name="$1"
shift
out="build/gating/$name"
rm -rf run/world run/crash-reports run/logs/latest.log "$out"
mkdir -p "$out"
./gradlew runGameTestServer --console=plain "$@" 2>&1 | tee "$out/gradle.log"
code=${PIPESTATUS[0]}
if [ -f run/logs/latest.log ]; then cp run/logs/latest.log "$out/"; fi
if [ -d run/crash-reports ]; then cp -r run/crash-reports "$out/"; fi
if grep -q 'GAME TESTS COMPLETE' "$out/gradle.log"; then state=ran; else state=boot-failed; fi
printf 'state=%s\nexit=%s\n' "$state" "$code" > "$out/result.txt"
echo "$name: state=$state exit=$code"
