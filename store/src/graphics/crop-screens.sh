#!/usr/bin/env bash
# Crop the raw captures (status and gesture bars off) to the size each panel
# in phone.html shows, so the browser never rescales them.
# Usage: crop-screens.sh <folder with the raw captures>
set -euo pipefail
raw=${1:?folder with the raw captures}
out=$(cd "$(dirname "$0")" && pwd)/screens
mkdir -p "$out"
crop() { # capture, name, first row, rows, width, height
  ffmpeg -v error -y -i "$raw/$1" -vf "crop=1080:$4:0:$3,scale=$5:$6:flags=lanczos,format=rgb24" -frames:v 1 "$out/$2.png"
}
full() { crop "$1" "$2" 136 2219 714 1467; }
close() { crop "$1" "$2" "$3" 1843 880 1502; }
full phone-01-waiting.png 01-waiting
close phone-02-host-23.png 02-host 139
full phone-03-kinh.png 03-kinh
full phone-04-both-17-top.png 04-both
# The board shot stops above the caller bar; the page colour fills the last rows.
ffmpeg -v error -y -i "$raw/phone-05-board-40.png" -vf "crop=1080:1812:0:331,scale=880:1476:flags=lanczos,format=rgb24,pad=880:1502:0:0:0xFFFBEB" -frames:v 1 "$out/05-board.png"
close phone-06-settings-auto.png 06-auto 225
close phone-07-text-xl.png 07-large-text 440
full phone-08-dark.png 08-dark
