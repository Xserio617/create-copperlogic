#!/bin/sh
# Builds the small world for filming a short video (see Showcase.java), tries it and packs it.
# Result: build/Copperlogic-Showcase.zip, pictures in run/screenshots/showcase_*.png
cd "$(dirname "$0")/.." || exit 1
SHOT_TIMEOUT="${SHOT_TIMEOUT:-110}" sh tools/shots.sh showcase 2 en_us
grep 'SHOWCASE' build/shots.log | cut -c1-520
grep -q 'SHOTS DONE' build/shots.log || exit 1
W="build/showcase/Copperlogic Showcase"
rm -rf build/showcase && mkdir -p build/showcase
cp -r run/saves/shots-* "$W" || exit 1
rm -rf "$W/session.lock" "$W/playerdata" "$W/stats" "$W/advancements"
python -c "import shutil; shutil.make_archive('build/Copperlogic-Showcase', 'zip', 'build/showcase')"
ls -l build/Copperlogic-Showcase.zip
