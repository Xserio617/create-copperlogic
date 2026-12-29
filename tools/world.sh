#!/bin/sh
# Builds a world in the game, tries it and packs it: tools/world.sh demo | showcase | vehicles
#   demo      a station for everything the mod can do (DemoWorld.java)
#   showcase  the small world for filming (Showcase.java)
#   vehicles  car, plane and airship (VehicleWorld.java); needs Aeronautics and Sable in run/mods
# Result: a zip in build, pictures in run/screenshots.
cd "$(dirname "$0")/.." || exit 1
LANG_TO_USE=en_us
case "$1" in
    demo) NAME="Copperlogic Tutorial World" ;;
    showcase) NAME="Copperlogic Showcase" ;;
    vehicles) NAME="Copperlogic Arac Testi" LANG_TO_USE=tr_tr ;;
    *) sed -n '2,6s/^# //p' "$0"; exit 1 ;;
esac
SHOT_TIMEOUT="${SHOT_TIMEOUT:-150}" sh tools/shots.sh "$1" 2 "$LANG_TO_USE"
grep -E 'DEMO|SHOWCASE' build/shots.log | cut -c1-520
grep -q 'SHOTS DONE' build/shots.log || exit 1
W="build/$1/$NAME"
rm -rf "build/$1" && mkdir -p "build/$1"
cp -r run/saves/shots-* "$W" || exit 1
rm -rf "$W/session.lock" "$W/playerdata" "$W/stats" "$W/advancements"
ZIP="build/$(echo "$NAME" | tr ' ' -)"
python -c "import shutil, sys; shutil.make_archive(sys.argv[1], 'zip', sys.argv[2])" "$ZIP" "build/$1"
ls -l "$ZIP.zip"
