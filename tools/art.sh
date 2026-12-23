#!/bin/sh
# Saves the Aseprite files of design/aseprite as the textures of the game.
# Usage: tools/art.sh     ASEPRITE=path to the program, if it is somewhere else
cd "$(dirname "$0")/.." || exit 1
A="${ASEPRITE:-/c/Program Files/Aseprite/Aseprite.exe}"
tries=0
# Aseprite goes on after a file it could not write (a scanner may hold it for a moment), so look at its output
while out=$("$A" -b --script-param root=. --script tools/art/save.lua 2>&1); [ -n "$out" ]; do
  tries=$((tries + 1))
  [ $tries -ge 5 ] && { echo "$out"; exit 1; }
  sleep 1
done
echo "textures saved"
