#!/bin/sh
# Builds the tutorial world with a station for everything the mod can do and packs it.
# Result: build/Copperlogic-Tutorial-World.zip, pictures in run/screenshots/demo_*.png
cd "$(dirname "$0")/.." || exit 1
SHOT_TIMEOUT="${SHOT_TIMEOUT:-150}" sh tools/shots.sh demo 2 en_us
grep 'DEMO' build/shots.log | cut -c1-260
grep -q 'SHOTS DONE' build/shots.log || exit 1
rm -rf build/demo && mkdir -p build/demo
cp -r run/saves/shots-* "build/demo/Copperlogic Tutorial World" || exit 1
rm -rf "build/demo/Copperlogic Tutorial World/session.lock" "build/demo/Copperlogic Tutorial World/playerdata" \
    "build/demo/Copperlogic Tutorial World/stats" "build/demo/Copperlogic Tutorial World/advancements"
python -c "import shutil; shutil.make_archive('build/Copperlogic-Tutorial-World', 'zip', 'build/demo')"
ls -l build/Copperlogic-Tutorial-World.zip
