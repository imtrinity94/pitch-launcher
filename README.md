# Pitch

<img src="docs/social-preview.png" alt="Pitch, a pure black Android home screen that starts with words, not icons">

A pure black, text-first Android home screen for AMOLED phones, made with the tall Galaxy Z Fold 7 cover screen in mind.

<p>
  <img src="docs/screens/home.png" width="24%" alt="Home with the Dune wallpaper: clock, date, to-do, pinned and recent apps">
  <img src="docs/screens/giant.png" width="24%" alt="Home with the Giant wallpaper, the clock changing from white to black where it crosses the planet">
  <img src="docs/screens/search.png" width="24%" alt="All apps as coloured symbols, with the keyboard open">
  <img src="docs/screens/wallpapers.png" width="24%" alt="Choosing a wallpaper">
</p>

On white paper, with its own wallpapers:

<p>
  <img src="docs/screens/snow.png" width="24%" alt="White home with the Snow wallpaper">
  <img src="docs/screens/current.png" width="24%" alt="White home with the Current wallpaper">
  <img src="docs/screens/poppy.png" width="24%" alt="White home with the Poppy wallpaper">
  <img src="docs/screens/ridge.png" width="24%" alt="White home with the Ridge wallpaper">
</p>

Unfolded, the clock and tasks move to the left and the apps to the right:

<img src="docs/screens/unfolded.png" width="60%" alt="Home on the unfolded inner screen with the Leaf wallpaper">

**[Try it in your browser](https://pitch-launcher.vercel.app)**

**Completely free and safe to use.** No ads, no account, no tracking, and all the code is here to read.

## What it does

- **Home in words.** A large clock and date, alarm, countdown timer, screen time, tasks, pinned apps, recent apps, and the apps you usually open at this hour.
- **One swipe to search.** Swipe up for all apps with the keyboard already open. The last four apps you searched for are waiting at the top. Typing finds apps first, then contacts, text messages, shortcuts inside apps, the Play Store and the web.
- **Notifications in the app's own colour**, beside its name.
- **Music controls** beside whichever app is playing.
- **Ten font styles.** One family each, from the clock to the smallest word and the news too: plain Metropolis, serif, rounded, narrow, wide or monospaced. The clock follows.
- **A clock of your own.** Nineteen fonts, on one line, stacked or in words, solid, outlined or two tone, in nine colours.
- **Your own pictures as wallpapers**, placed separately for the cover and the inner screen. Text turns dark where they are bright.
- **Thirty wallpapers**, fifteen drawn for a black page and fifteen for a white one. Text changes ink right where the picture turns bright or dark. Or keep it plain.
- **App symbols drawn as one set**, each a single flat shape in the app's own colour or all in one ink. Sorted by colour, a classic A to Z list, or any icon pack made for Android launchers.
- **Stories from [The Hinge Times](https://github.com/imtrinity94/the-hinge-times)**, one swipe away, set in Pitch's own type and colours. Pull down to update them, without opening that app.

## Best news feed: The Hinge Times

Swipe right on home for your news. Pitch works best with [The Hinge Times](https://the-hinge-times.vercel.app), a feed reader made for foldables: install it, add the blogs and sites you like, and its latest stories appear in Pitch by themselves.

## Works best with Arcticons

[Arcticons](https://play.google.com/store/apps/details?id=com.donnnno.arcticons) is a free pack of line icons, and it suits Pitch perfectly. Install it, then choose it in Pitch under Settings, Icons. It works on black and on white, in one ink or in each app's own colour.

<p>
  <img src="docs/screens/arcticons-black.png" width="30%" alt="All apps as white Arcticons on black">
  <img src="docs/screens/arcticons-colour.png" width="30%" alt="All apps as Arcticons in each app's own colour, sorted by colour">
  <img src="docs/screens/arcticons-white.png" width="30%" alt="All apps as black Arcticons on white">
</p>

Icons in these pictures by the [Arcticons Team](https://github.com/Arcticons-Team/Arcticons), [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Pitch recolours them to suit the page. Pitch is a separate project and doesn't include the pack.

## Use it

| Do this | To get |
| --- | --- |
| Swipe up | All apps, with the keyboard open |
| Swipe down | Notifications |
| Swipe right | The Hinge Times |
| Tap the alarm or timer line | Set an alarm or start a countdown |
| Tap "To do" | The full list, and add a task |
| Double tap an empty area | Lock the phone (turn on in Settings first) |
| Long press the clock | Its font, layout, style, colour and size |
| Long press an app | Pin to home, app info, keep off home, uninstall |
| Long press an empty area | Settings |

## Install

Pitch needs Android 8 or newer. Download the APK from [Releases](https://github.com/imtrinity94/pitch-launcher/releases/latest) and open it. To get updates too, add it to Obtainium with the button below, or paste this repository's link into the Orbit tab of Orion Store.

<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.imtrinity94.pitch%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fimtrinity94%2Fpitch-launcher%22%2C%22author%22%3A%22imtrinity94%22%2C%22name%22%3A%22Pitch%22%7D"><img src="docs/obtainium.png" alt="Get it on Obtainium" height="48"></a>

Coming from 0.3.1 or older? Uninstall it first: the signing key changed in 0.4.0.

In Pitch's settings, make it the home app and allow usage access and notification access. If Android calls a setting restricted, open App info, tap the three dots and choose "Allow restricted settings".

Stories need The Hinge Times 0.10.0 or newer. Updating them from Pitch needs 0.18.0 or newer.

To check a download, its signing certificate should have this SHA-256 fingerprint:

```
7D:4C:3A:EE:81:EA:A7:12:42:15:FC:C5:67:E9:E7:36:89:DA:D6:D0:ED:2B:0D:13:5A:F2:E1:E3:A4:2E:C0:A3
```

## Privacy

App use, notifications and tasks stay on the phone. Contacts and text messages are searched only if you allow it in Settings, only while you type, and are never copied or sent. The internet is used only for the pictures beside stories, which can be turned off, and for the temperature, if you choose a town for it. [Open-Meteo.com](https://open-meteo.com/) is then sent the town's position, never your phone's. Its weather data is under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).

## Build

Pushing to `main` runs the tests and builds the APK on GitHub. A new `versionName` in `app/build.gradle.kts` also publishes a release, if the build has Pitch's signing key.

To build it yourself, run `./gradlew assembleRelease`. Without the key, the APK is signed with your own debug key.

## Licence

Pitch is under the [MIT licence](LICENSE). The fonts keep their own: Metropolis (public domain) and, all under the OFL, for text and the clock IBM Plex Sans, Newsreader, Archivo, JetBrains Mono and a cut of Mona Sans renamed Pitch Wide, and for the clock IBM Plex Sans Condensed, Anton, League Gothic, Sofia Sans Extra Condensed, Unbounded, Fredoka, Fraunces, Bodoni Moda, Instrument Serif, Outfit, Barlow Condensed and Doto (OFL, Doto with its colon redrawn). See `licenses/`.
