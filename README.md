# St. Moritz Live Wallpaper

A live wallpaper for Android in a retro dot style: a village by a lake in the mountains, inspired by St. Moritz, showing the weather where the phone is.

## What it shows
- Sky by the real position of the sun and moon (with phase), clouds, snow, rain, fog and storms from Open-Meteo
- House windows that turn on and off one by one in the evening and morning, lamps on the promenade, a red blinking antenna
- A Christmas tree from 15 November to the end of February
- The lake with ice floes in December, frozen January to March, open in summer
- Cars racing on the frozen lake in the last week of January
- Snow in winter, meadows in summer

## Widget
"St. Moritz Prognose" shows today: now, every 3 hours, sunrise and sunset. Tapping a slot shows that hour in the wallpaper for 6 seconds.

## Battery
Live mode animates at about 15 frames per second while the wallpaper is visible. In Battery Saver it switches to a still picture updated each minute (or choose always live or always still in the app).

## Build
Every push to `main` builds `StMoritz.apk` with GitHub Actions and attaches it to the release "latest".
Locally: `gradle assembleRelease` with the Android SDK (platform 35).

The key in `signing/` is a plain shared key so that each new APK installs over the old one. It protects nothing; do not reuse it.

## Permissions
Internet (weather) and approximate location (about once an hour). No ads, no tracking.
