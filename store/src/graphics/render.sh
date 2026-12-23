#!/usr/bin/env bash
# Render the feature graphic and the phone screenshots as 24-bit PNG.
# Needs ffmpeg, npx and AGENT_BROWSER_EXECUTABLE_PATH pointing at Chrome.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
store=$(cd "$here/../.." && pwd)
export AGENT_BROWSER_SESSION=${AGENT_BROWSER_SESSION:-loto-store-art}
tmp=$(mktemp -d)
ab() { npx -y agent-browser "$@" >/dev/null; }
trap 'ab close || true; rm -rf "$tmp"' EXIT
shoot() { # page, output
  ab open "about:blank"
  ab open "file://$here/$1"
  ab eval 'document.fonts.ready.then(() => Promise.all([...document.images].map((i) => i.decode()))).then(() => 1)'
  ab screenshot "$tmp/shot.png"
  ffmpeg -v error -y -i "$tmp/shot.png" -vf format=rgb24 -frames:v 1 -compression_level 9 -pred mixed "$2"
}
ab open "about:blank"
ab set viewport 1024 500
shoot feature-graphic.html "$store/graphics/feature-graphic.png"
ab set viewport 1080 1920
i=0
for name in 01-waiting 02-host 03-kinh 04-both 05-board 06-auto 07-large-text 08-dark; do
  i=$((i + 1))
  shoot "phone.html#$i" "$store/screenshots/phone/$name.png"
done
