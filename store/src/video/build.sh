#!/usr/bin/env bash
# Renders the promo scene by scene with HyperFrames, then joins it with the sound.
# Usage: ./build.sh            render all eight scenes
#        ./build.sh 4 7        render only scenes 4 and 7, reuse the others
# Needs Node 22.19+, ffmpeg and Google Chrome.
set -euo pipefail
cd "$(dirname "$0")"
work=../../../.tmp/play-store/video
final=../../video
mkdir -p "$work" "$final"
export HYPERFRAMES_NO_TELEMETRY=1 DO_NOT_TRACK=1 DBUS_SESSION_BUS_ADDRESS=disabled:
export HYPERFRAMES_BROWSER_PATH=${HYPERFRAMES_BROWSER_PATH:-/usr/bin/google-chrome}

cuts=(0 3.5 8 12.5 16.5 20 24 26.5 28.5)
scenes=("$@")
[ $# -gt 0 ] || scenes=(1 2 3 4 5 6 7 8)
for n in "${scenes[@]}"; do
  npx -y hyperframes@0.10.11 render . --fps 30 --quality high --workers 1 \
    --no-browser-gpu --video-frame-format png --strict \
    --start "${cuts[n - 1]}" --end "${cuts[n]}" -o "$PWD/$work/$n.mp4"
done

printf "file '%s.mp4'\n" 1 2 3 4 5 6 7 8 >"$work/list.txt"
./build-audio.sh "$work/sound.wav"
ffmpeg -v error -y -f concat -safe 0 -i "$work/list.txt" -i "$work/sound.wav" \
  -map 0:v -map 1:a -c:v copy -c:a aac -b:a 192k -t 28.5 -map_metadata -1 \
  -movflags +faststart "$final/promo.mp4"
ffmpeg -v error -y -ss 28 -i "$final/promo.mp4" -frames:v 1 \
  -vf "scale=1280:720:flags=lanczos,format=rgb24" "$final/promo-poster.png"
