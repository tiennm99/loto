# Google Play listing

Everything shown on the store page of Lô tô (`com.miti99.loto`). The release
workflow uploads only the app bundle; these files are entered in Play Console
by hand.

| Path | What it is | Play's limits |
|------|------------|---------------|
| `listing/vi/`, `listing/en-US/` | Texts, one folder per listing language | See below |
| `graphics/feature-graphic.png` | Feature graphic, also the video cover | 1024×500, no alpha |
| `graphics/icon-512.png` | Store icon, a copy of `web/static/icons/icon-maskable-512.png`: a full square, because Play rounds the corners itself | 512×512 with alpha, at most 1024 KB |
| `screenshots/phone/` | Framed screenshots with a caption | 2–8 images, 1080×1920, no alpha, 8 MB each |
| `screenshots/tablet-7/` | Plain captures, no added text | At least 4, 9:16, sides 1080–7680 px, no alpha |
| `screenshots/tablet-10/` | Plain captures, no added text | At least 4, 16:9, sides 1080–7680 px, no alpha |
| `video/` | `promo.mp4` (not in git, because of its size), entered as a YouTube link, and `promo-poster.png`, its 1280×720 YouTube thumbnail | Landscape, under 30 s, app footage for at least 80% |
| `src/` | Editable HTML sources of the graphics and video | |

## Texts

| File | Limit in Unicode characters |
|------|-----------------------------|
| `title.txt` | 30 |
| `short-description.txt` | 80 |
| `full-description.txt` | 4000 |
| `release-notes.txt` | 500 |
| `alt-texts.txt` (`vi` only) | 140 per image |

The files end without a newline, so they can be pasted as they are. To count:

```bash
python3 -c 'import sys; [print(len(open(f, encoding="utf-8").read()), f) for f in sys.argv[1:]]' store/listing/*/*.txt
```

Every claim must be true of the released app. Check the texts whenever a
feature changes.

## Rebuilding the graphics

Needs Bash, FFmpeg, Node and Chrome.

1. Capture with Android demo mode: clock fixed at 12:00, full battery and
   Wi-Fi, no notifications. Use 1080×2400 for the phone, 1080×1920 for the
   7-inch tablet and 2560×1440 for the 10-inch tablet. The phone crop removes
   the status bar. Tablet captures go into `screenshots/` as they are, without
   alpha. The phone file names are listed in `crop-screens.sh`.
2. Crop the phone captures, then render the feature graphic and the framed
   screenshots:

   ```bash
   store/src/graphics/crop-screens.sh path/to/captures
   AGENT_BROWSER_EXECUTABLE_PATH=/path/to/chrome store/src/graphics/render.sh
   ```

The crop positions in `crop-screens.sh` and the captions in `phone.html` belong
to the current screens. Check both after a layout change.

## Rebuilding the video

`src/video/` is a [HyperFrames](https://www.npmjs.com/package/hyperframes)
project: an HTML page with app recordings, rendered to MP4. It needs Node 22.19
or later, FFmpeg and Chrome.

```bash
cd store/src/video
npx -y hyperframes@0.10.11 check .
./build.sh
```

`build.sh` renders the eight scenes, adds the sound that `build-audio.sh`
generates, and writes `store/video/promo.mp4` and `promo-poster.png`. The scene
files stay in `.tmp/play-store/video/` (do not commit them), so after a full build
`./build.sh 4 7` renders only scenes 4 and 7. Set `HYPERFRAMES_BROWSER_PATH`
when Chrome is not at `/usr/bin/google-chrome`.
