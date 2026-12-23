#!/bin/sh
# Usage: tools/shots.sh <name prefixes, comma separated | all> [gui scale] [language]
# Pictures land in run/screenshots.
cd "$(dirname "$0")/.." || exit 1
mkdir -p build run
rm -rf run/saves/shots-* # only worlds made by this script
[ "$1" = demo_open ] && cp -r build/demo/* run/saves/shots-packed
[ "$1" = showcase_open ] && cp -r build/showcase/* run/saves/shots-packed
timeout "${SHOT_TIMEOUT:-150}" ./gradlew runShots --console=plain "-Pshots=${1:-all}" "-PshotScale=${2:-2}" "-PshotLang=${3:-en_us}" > build/shots.log 2>&1
grep -nE 'SHOT|SOUND |sound event|error:|Caused by|Missing (model|texture)|Unable to (load|resolve|bake)|missing textures|BUILD FAILED' build/shots.log | cut -c1-260 | head -60
