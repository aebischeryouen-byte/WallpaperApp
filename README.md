# Pixel Panorama Live Wallpaper

A live wallpaper for Android made of dots: six places, showing the weather where the phone is.

## Places
St. Moritz, Copenhagen (Nyhavn), Italy (Cinque Terre) and Fribourg. Pick one in the app, or let the app take the nearest.
A fifth one, St. Moritz seen across the lake, is painted realistically with finer dots after a photo. It is only shown when picked.
There the Signalbahn runs by its timetable (or earlier, when a cabin is full), in real time.
The sixth is an invented mountain lake in coarse dots. Snow and ice there follow the place where the phone is (snow depth from Open-Meteo).

## What it shows
- Sky by the real position of the sun and moon (with phase), clouds, snow, rain, fog and storms from Open-Meteo
- Snow on the ground by the real snow depth at the place (Open-Meteo), ice on Lake St. Moritz estimated from the real temperatures
- Windows that turn on and off, lamps, chimney smoke, trains, boats, a gondola, a funicular, a lighthouse, and more
- Events by date (races on the frozen lake, ski marathon, fireworks, Christmas lights) and a few hidden surprises
- Taps: a ripple on the water, a falling star in the sky, a firework after a double tap

## Widget
"Pixel Panorama" shows today: now, every 3 hours, sunrise and sunset. Tapping a slot shows that hour in the wallpaper for 6 seconds.

## Battery
Live mode animates at about 15 frames per second while the wallpaper is visible. In Battery Saver it switches to a still picture updated each minute (or choose always live or always still in the app).

## Build
Every push to `main` builds `StMoritz.apk` with GitHub Actions and attaches it to the release "latest".
Locally: `gradle assembleRelease` with the Android SDK (platform 35).

The key in `signing/` is a plain shared key so that each new APK installs over the old one. It protects nothing; do not reuse it.

## Permissions
Internet (weather) and approximate location (about once an hour). No ads, no tracking.
