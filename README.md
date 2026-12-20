# KN Fruity Launcher

A colorful Android home screen, sibling of KN Mono Launcher. Both can be installed side by side.

- **Four fruits:** peachy (default), strawberry, papaya, blueberry. Each sets every color, the cut fruit next
  to the clock and the shape of icon tiles and checkboxes.
- **Three fonts:** chunky (Gabarito), soft (Fredoka), light (Outfit).
- **Swipes on home:** right to left opens the app list, left to right opens settings, down opens
  notifications. Swipe the other way to go back.
- **Widgets:** clock, Google search (text, voice, camera), pinned apps, Spotify, a photo that keeps changing,
  focus timer, to-dos and everything KN Mono has. Home is a free grid: hold any app or widget and
  drag it wherever you like, gaps included. Hold and let go for its size, or to remove it.
  Photo, Spotify and a few others also come in a small size that shares a row.

Designed for the vivo Y28 (720 x 1608). Needs Android 10 or newer.

## Privacy

No internet permission. Everything else is optional:

| Feature | What it uses |
|---|---|
| Spotify widget, full version | Notification access, the only way Android shares what's playing. KN disconnects the listener right away and declares that it wants no notification types. |
| Spotify widget, lite version | Nothing. It listens to Spotify's broadcasts, which you turn on in Spotify (Device Broadcast Status). No cover art. |
| To-dos in Google Calendar (off by default) | Calendar access. To-dos become entries in a calendar on the phone, and Android syncs them. Google Tasks needs internet access, so KN can't use it. |
| Photo album | Only the pictures (or one folder) you choose in Android's own picker. Nothing is copied. |
| Google search | Opens the Google app. KN never sees the search. |
| Tasks page, screen time | Usage access |
| Today's events | Calendar, read only |
| Force stop, disable, lock | Shizuku |

## Build

Needs JDK 17 or newer and the Android SDK (36).

```
./gradlew testFullDebugUnitTest testLiteDebugUnitTest assembleRelease
```

This makes two versions in `app/build/outputs/apk/`:

- `full/release/`: everything.
- `lite/release/`: no notification access, so the Spotify card has no cover art; for phones where Google Play Protect
  blocks the full version when it's installed from a file.

They share one app id, so either installs over the other and keeps the settings. Without a `keystore.properties` file it is signed
with the debug key: fine for your own phone, not for a store.

## Where things are

- `ui/Fruit.kt`: the three palettes and tile shapes. `ui/FruitArt.kt`: the drawn fruits and seeds.
- `Spotify.kt`, `Album.kt`, `Google.kt`: the three connections. `ui/FruitWidgets.kt`: their cards.
- `Logic.kt`: plain functions, covered by `LogicTest.kt`.

Fonts are under the SIL Open Font License; see `licenses/`.
