#!/usr/bin/env bash
# Makes the promo's sound from ffmpeg generators only: no music, no voice.
# Usage: ./build-audio.sh OUT.wav
set -euo pipefail
out=$1
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT

synth() { # name, seconds, expression
  ffmpeg -v error -y -f lavfi -i "aevalsrc=exprs='$3':s=48000:d=$2" -c:a pcm_f32le "$tmp/$1.wav"
}
# Wooden tick for a tap or a mark, and a fuller one for a token that lands.
synth tick 0.25 '0.55*sin(2*PI*180*t)*exp(-26*t)+0.35*sin(2*PI*710*t)*exp(-60*t)+0.15*sin(2*PI*1630*t)*exp(-110*t)'
synth land 0.40 '0.80*sin(2*PI*180*t)*exp(-15*t)+0.40*sin(2*PI*452*t)*exp(-32*t)+0.25*sin(2*PI*1180*t)*exp(-70*t)'
# Drum: the pitch falls from about 190 to 105 Hz; the overtones carry on phone speakers.
synth drum 1.00 '0.80*sin(2*PI*(105*t+4.7*(1-exp(-18*t))))*exp(-5.5*t)+0.35*sin(2*PI*(214*t+4*(1-exp(-20*t))))*exp(-9*t)+0.15*sin(2*PI*900*t)*exp(-60*t)'
ffmpeg -v error -y -f lavfi -i "anoisesrc=color=pink:seed=99:r=48000:d=0.5" \
  -af "highpass=f=1200,lowpass=f=6500,afade=t=in:d=0.18:curve=qsin,afade=t=out:st=0.18:d=0.32:curve=qsin,volume=2.2" \
  -c:a pcm_f32le "$tmp/swish.wav"

# sound, time in the film, gain. The times match index.html.
events=(
  "tick 1.567 .8"  "swish 1.65 .35"
  "swish 3.2 .8"   "drum 3.5 .8"
  "land 4.533 1"   "land 5.767 1"    "land 6.967 1"   "swish 7.65 .7"  "drum 8.05 .8"
  "tick 8.933 .9"  "tick 9.667 .9"   "tick 10.4 1"    "drum 12.5 .6"
  "land 13.4 1"    "tick 14.1 1"     "drum 14.2 1"    "drum 14.45 1"
  "drum 16.5 .8"   "land 17.133 1"   "land 19.133 1"  "swish 19.72 .9" "drum 20.0 .8"
  "tick 21.683 .9" "tick 22.717 .9"  "tick 23.75 .9"
  "drum 24.0 .8"   "tick 24.6 1"     "tick 25.2 1"
  "swish 26.2 .8"  "drum 26.5 .8"    "land 27.25 1"   "drum 27.27 .9"
)
inputs=() graph="" mix="" n=0
for event in "${events[@]}"; do
  read -r name at gain <<<"$event"
  ms=$(awk -v t="$at" 'BEGIN{printf "%d", t * 1000 + .5}')
  inputs+=(-i "$tmp/$name.wav")
  graph+="[$n]volume=$gain,adelay=${ms}[e$n];"
  mix+="[e$n]"
  n=$((n + 1))
done
# GAIN brings the mix to -14 LUFS; the limiter leaves room for AAC overshoot.
ffmpeg -v error -y "${inputs[@]}" -filter_complex \
  "${graph}${mix}amix=inputs=$n:normalize=0,apad,atrim=0:28.5,aformat=channel_layouts=stereo,volume=${GAIN:-4.3}dB,aresample=192000,alimiter=limit=${LIMIT:-0.8}:attack=1:release=60:level=0,aresample=48000,afade=t=out:st=28.2:d=0.3" \
  -c:a pcm_s24le "$out"
