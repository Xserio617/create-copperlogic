#!/bin/sh
# Runs all GameTests, or those of the group in $1, and prints a short result. The Gradle task reports success even when the server
# crashes while loading, so the log is checked as well.
cd "$(dirname "$0")/.." || exit 1
mkdir -p build
rm -rf run/gametest # what an earlier run left there would disturb the train and the vehicles
timeout 300 ./gradlew runGameTestServer ${1:+-Ptests=$1} --console=plain > build/gametest.log 2>&1
grep -nE 'required tests|optional tests|failed!|failed at|LogTestReporter|Caused by|Failed to start|error:|BUILD FAILED' build/gametest.log | cut -c1-300 | head -60
grep -q 'required tests passed' build/gametest.log
