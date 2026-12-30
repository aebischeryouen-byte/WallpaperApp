# Pixel Panorama Live Wallpaper

A live wallpaper for Android made of dots: 51 places, showing the weather where the phone is, 15 minutes ahead.

## Places
St. Moritz, Copenhagen (Nyhavn), Italy (Cinque Terre) and Fribourg. Pick one in the app, or let the app take the nearest.
A fifth one, St. Moritz seen across the lake, is painted realistically with finer dots after a photo. It is only shown when picked.
There the Signalbahn runs by its timetable (or earlier, when a cabin is full), in real time.
The sixth is an invented mountain lake in medium dots. Snow and ice there follow the place where the phone is (snow depth from Open-Meteo).
45 more are painted in the same way, with every object mirrored in the water below its own foot: Switzerland (Zermatt, Lucerne, Bern, Zurich, the Landwasser viaduct ...), Europe (Preikestolen, Tregde, Lofoten, Paris, Venice ...),
the world (Fuji, Tokyo, New York, Sahara ...) and invented ones (moon base, inside of a watch, underwater city ...). Real places have their real snow.
The rocket launch pad follows the next real launch (Launch Library 2 by The Space Devs) and lifts off at that time.

New places go to `Spots.kt` (always at the end, the position is the number that is stored) with a class made from the parts in `Kit.kt`.

## What it shows
- Sky by the real position of the sun and moon (with phase), clouds, snow, rain, fog and storms from Open-Meteo
- Snow on the ground by the real snow depth at the place (Open-Meteo), ice on Lake St. Moritz estimated from the real temperatures
- Windows that turn on and off, lamps, chimney smoke, trains, boats, a gondola, a funicular, a lighthouse, and more
- Events by date (races on the frozen lake, ski marathon, fireworks, Christmas lights) and a few hidden surprises
- Taps: a ripple on the water, a falling star in the sky, a firework after a double tap

## Widget
"Pixel Panorama" shows today: now, every 3 hours, sunrise and sunset. Tapping a slot shows that hour in the wallpaper for 6 seconds.

## Battery
Live mode animates at 15 frames per second (8 or 30 if you choose so) while the wallpaper is visible. In Battery Saver it switches to a still picture updated each minute (or choose always live or always still in the app).

## Build
Two apps come from this code: Pro (`ch.youen.stmoritz`, all places) and Free (`ch.youen.stmoritz.free`, the places in `Place.free`, the others shown but locked).
Every push to `main` builds `PixelPanorama-Pro.apk` and `PixelPanorama-Free.apk` with GitHub Actions and attaches them to the release "latest".
Locally: `gradle assembleProRelease assembleFreeRelease` with the Android SDK (platform 35).

The key in `signing/` is a plain shared key so that each new APK installs over the old one. It protects nothing; do not reuse it.

## Permissions
Internet (weather) and approximate location (about once an hour). No ads, no tracking.
