#!/bin/sh
# Runs all GameTests and prints a short result. The Gradle task reports success even when the server
# crashes while loading, so the log is checked as well.
cd "$(dirname "$0")/.." || exit 1
mkdir -p build
timeout 300 ./gradlew runGameTestServer --console=plain > build/gametest.log 2>&1
grep -nE 'required tests|optional tests|failed!|failed at|LogTestReporter|Caused by|Failed to start|error:|BUILD FAILED' build/gametest.log | cut -c1-300 | head -60
grep -q 'required tests passed' build/gametest.log
