# KN Fruity Launcher

A colorful Android home screen with four fruit themes and a free grid: put every app and widget exactly where
you want it. No internet permission, no ads, no account.

![The home screen in peachy, strawberry, papaya and blueberry](docs/fruits.png)

It's the colorful sibling of [KN Mono Launcher](https://github.com/goob-ror/KNMonoLauncher), and both can be
installed side by side. Made for the vivo Y28 and light enough for other low-end phones. Needs Android 10 or newer.

## What it does

- **Four fruits:** peachy, strawberry, papaya and blueberry. Each one sets every color, the cut fruit next to the
  clock and the shape of the icon tiles.
- **A free home grid:** hold any app or widget and drag it anywhere. Gaps stay where you leave them, and whatever is
  in the way makes room. Hold and let go to change its size or remove it.
- **Widgets:** clock, Google search (text, voice, camera), Spotify, a photo box that changes by itself, to-dos, habits,
  focus timer, notes, today's calendar, screen time, battery and memory, and more. Several come in a small size.
- **Three fonts:** chunky (Gabarito), soft (Fredoka) and light (Outfit).
- **App icons your way:** in the fruit's color, in their own color, or names only.
- **Lock screen and recents in your fruit:** they follow KN's wallpaper on their own: the cut fruit on the lock
  screen, or your picture. Pick "phone" as wallpaper to keep your phone's own.
- **Backup and restore** of your settings as a file.

| Do this on home | What happens |
|---|---|
| Swipe right to left | App list |
| Swipe left to right | Settings |
| Swipe down | Notifications |
| Hold and drag an app or widget | Move it |
| Hold an app or widget and let go | Size, remove |
| Hold an empty spot | All widgets |

## Two versions

| | Full | Lite |
|---|---|---|
| Spotify card | Song, controls and cover art | Song and controls, no cover art |
| Needs for Spotify | Notification access | "Device Broadcast Status" turned on in Spotify |
| Google Play Protect | May block it when installed from a file | Made to avoid that block |

Everything else is the same. They share one app id, so either installs over the other and keeps your settings.

## Install

Download the lite APK from the [latest release](https://github.com/goob-ror/KNFruityLauncher/releases/latest) and open
it on your phone. For the full version, or to build it yourself, see [Build](#build). With a cable:

```
adb install -r KNFruityLauncher-0.7.0-lite.apk
```

Then open the app; the first-time setup walks you through the rest. Every permission is optional.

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
| Lock screen and recents in your fruit | Setting the wallpaper, no prompt. KN replaces your phone's wallpaper unless you pick "phone" as wallpaper in settings > look. |

## Build

Needs JDK 17 or newer and the Android SDK (36).

```
./gradlew testFullDebugUnitTest testLiteDebugUnitTest assembleRelease
```

The APKs land in `app/build/outputs/apk/lite/release/` and `app/build/outputs/apk/full/release/`. Without a
`keystore.properties` file they are signed with the debug key: fine for your own phone, not for a store.

Written in Kotlin with Jetpack Compose.

## Where things are

- `ui/Fruit.kt`: the four palettes and tile shapes. `ui/FruitArt.kt`: the drawn fruits and seeds.
- `Spotify.kt`, `Album.kt`, `Google.kt`: the three connections. `ui/FruitWidgets.kt`: their cards.
- `Grid.kt`: the math behind the home grid. `ui/HomeGrid.kt`: showing and dragging it.
- `Logic.kt`: other plain functions. `LogicTest.kt` covers both.

## Credits

Fonts are under the SIL Open Font License; see `licenses/`.

KN Fruity Launcher is not affiliated with Spotify, Google or vivo.
