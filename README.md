# Pitch

A pure black, text-first Android home screen for AMOLED phones, made with the tall Galaxy Z Fold 7 cover screen in mind.

## Use it

| Do this | To get |
| --- | --- |
| Swipe up | All apps, with the keyboard open |
| Swipe down | Notifications |
| Swipe right | The Hinge Times |
| Tap the alarm or timer line | Set an alarm or start a countdown |
| Tap "To do" | The full list, and add a task |
| Double tap an empty area | Lock the phone (turn on in Settings first) |
| Long press an app | Pin to home, app info, keep off home, uninstall |
| Long press an empty area | Settings |

## Install

Download the APK from Releases and open it. In Pitch's settings, make it the home app and allow usage access and notification access. If Android calls a setting restricted, open App info, tap the three dots and choose "Allow restricted settings".

Stories from The Hinge Times need a version of that app that shares them with Pitch.

## Privacy

App use, notifications and tasks stay on the phone. The internet is used only for the pictures beside stories, which can be turned off.

## Build

Pushing to `main` runs the tests and builds the APK on GitHub. A new `versionName` in `app/build.gradle.kts` also publishes a release.

Fonts: Metropolis (public domain) and IBM Plex Sans Condensed (OFL), and for the feed Tinos, PT Serif, Crimson Text and PT Sans (OFL). See `licenses/`.
