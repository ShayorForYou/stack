# Stack

<p align="center">
  <img src="docs/images/store/feature-graphic.png" width="720" alt="Stack: see what your apps are made of" />
</p>

<p align="center">
  <a href="../../releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/ShayorForYou/stack?label=release&color=D9982A" /></a>
  <a href="../../actions/workflows/ci.yml"><img alt="CI" src="https://github.com/ShayorForYou/stack/actions/workflows/ci.yml/badge.svg" /></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-5B8BCB" />
  <img alt="No permissions" src="https://img.shields.io/badge/permissions-none-5B8BCB" />
</p>

See what the apps on your Android phone are made of. Stack reads each installed app, names the framework it was built with, and lists the libraries and packages inside it, with versions where the app records them. It asks for no permissions, and nothing leaves your phone unless you share it.

## Screenshots

<p align="center">
  <img src="docs/images/store/01-home.png" width="190" alt="Your phone, decoded: the home screen with the number of apps analysed, top frameworks and recent updates" />
  <img src="docs/images/store/02-app.png" width="190" alt="Look inside an app: Firefox's page with its size ring, Android versions and libraries" />
  <img src="docs/images/store/03-packages.png" width="190" alt="Down to the package: a module opened in the list, with its Maven coordinates, a copy button and a link" />
  <img src="docs/images/store/04-changes.png" width="190" alt="What did it change: the seven libraries that moved when Clock You went from 11.0 to 13.0" />
</p>
<p align="center">
  <img src="docs/images/store/05-updates.png" width="190" alt="See what's moving: a chart of native and cross-platform app updates by day, and what they changed" />
  <img src="docs/images/store/06-compare.png" width="190" alt="Side by side: Clock You and Calendar compared by size and shared libraries" />
  <img src="docs/images/store/07-libraries.png" width="190" alt="The libraries you carry: libraries ranked by how many apps use them" />
  <img src="docs/images/store/08-dark.png" width="190" alt="Easy at night: the home screen in the dark theme" />
</p>

## Features

**Detection**
- Recognises **18 frameworks**, from Flutter, React Native and Unity to Jetpack Compose and classic Android Views.
- Knows **124 libraries and tools**, such as OkHttp, Room, Firebase, Lottie and Stripe, grouped by what they do.
- Shows the evidence for every match, and its version when the app records one.
- Lists the exact versions of the Jetpack modules a build left behind.

**Each app**
- An animated ring of what takes up space: code, native libraries, assets and resources.
- The Android versions it runs from and was built for, its processor type and its Gradle plugin version.
- Its Dart, npm, Cordova, Capacitor, .NET or Unity packages, in a searchable list.
- Tap a package and its row unfolds, ready to copy its name and version, copy its link, or open its page on pub.dev, npm, NuGet or Maven.
- What each update changed: libraries added, removed, or moved to another version. Stack compares with what it saw last time, so this starts with the first update after you install it.
- A text report you can share.

**Beyond one app**
- Open an APK file, or a split `.apks` / `.xapk` bundle, without installing it. Stack also appears under "Open with" and "Share".
- Compare two apps, or a file with the installed version: sizes, and what they share or don't.
- Export everything as CSV or JSON.

**Your phone as a whole**
- App updates by day, week or month, split into native and cross-platform. Drag across the chart to read it.
- Every framework and library ranked by how many of your apps use it. Tap one to see which.
- Search by app name, or by a library or package inside the app. Filter by framework, and sort by date, name, library count or size.

**Design**
- Every control is custom, from the back button to the charts. No Material components.
- Icons fly between screens, numbers roll, and the light behind the app moves as you navigate. A back swipe can be previewed and cancelled.
- Light, dark and automatic themes. It starts light; automatic follows the system.
- Two columns in landscape and on wide screens. Works with TalkBack and larger text.
- Results are saved, so only new and updated apps are read again. The scan button reads everything afresh.

## Packages, by framework

What Stack can show depends on what each framework leaves inside the app.

| Framework | Package names | Package versions | Framework version |
|---|:---:|:---:|---|
| Flutter, debug build | ✅ | ✅ | Dart |
| Flutter, release build | ✅ | ❌ | Dart |
| Cordova | ✅ | ✅ | Cordova |
| .NET, MAUI and Xamarin | ✅ | ⚠️ Some | .NET |
| React Native | ⚠️ Those with native code or bundled assets | ⚠️ Rarely | Expo SDK, if used |
| Capacitor | ✅ | ❌ | ❌ |
| Unity | ✅ | ❌ | Unity |

✅ yes · ⚠️ partly · ❌ not recorded in the app

A version is shown only when the app ties it to that package by name. Stack never guesses from a loose number.

<details>
<summary><b>All 18 frameworks</b></summary>

| Framework | What it is |
|---|---|
| Flutter | Google's cross-platform UI toolkit |
| React Native | Native interfaces driven by React and JavaScript |
| .NET | MAUI or Xamarin, written in C# |
| Compose Multiplatform | Shared Kotlin interface by JetBrains |
| Capacitor | Web app in a native shell, by Ionic |
| Cordova | Web app in a native shell, by Apache |
| NativeScript | Native interfaces from TypeScript |
| Titanium | JavaScript apps on native controls |
| Qt | C++ and QML application framework |
| Kivy | Python apps packaged for Android |
| Web app | A progressive web app opened as a trusted activity |
| Unity | Real-time engine behind most mobile games |
| Unreal Engine | Epic's high-fidelity game engine |
| Godot | Open source 2D and 3D game engine |
| Cocos | Lightweight engine for 2D games |
| libGDX | Java game development framework |
| Jetpack Compose | Android's declarative Kotlin interface toolkit |
| Android Views | Classic native interface built from XML layouts |

</details>

## Privacy

Stack asks for **no permissions**, not even internet access. It lists only apps with a launcher icon, which lets it work without Android's "see all apps" permission. A link opens in your browser only when you tap it. The full text is in [PRIVACY.md](PRIVACY.md).

## What it can miss

- Code shrinkers rename packages, so a library can be present without being found. Treat the counts as a minimum.
- "Jetpack Compose" means the app includes Compose, not that every screen uses it.
- Apps without a launcher icon are not listed.

## Download

Get the latest APK from [Releases](../../releases/latest), about 1.5 MB. The `.aab` file next to it is for Google Play and can't be installed directly. Requires Android 8.0 or newer.

## Building

Open the project in Android Studio, or run:

```sh
./gradlew installRelease       # build and install, signed with your debug key
./gradlew testDebugUnitTest    # unit tests
```

| Where in `app/src/main/java/com/shayor/stack` | What |
|---|---|
| `data/` | The analyzer, installed apps and APK files, saved results, update history, comparison and export |
| `ui/kit/` | The custom design system: surfaces, controls, charts and icons |
| `ui/screens/` | The screens |

To recognise another library, add an entry to [`Catalog.kt`](app/src/main/java/com/shayor/stack/data/Catalog.kt).

## Releases

Releases are built by GitHub Actions when a version tag is pushed:

1. Set `versionName` (and bump `versionCode`) in [`app/build.gradle.kts`](app/build.gradle.kts).
2. Write the release notes in `.github/release-notes/<version>.md`.
3. Commit and push to `main`, then tag and push the tag: `git tag 1.3.0 && git push origin 1.3.0`.

The [workflow](.github/workflows/ci.yml) checks that the tag matches `versionName`, runs the unit tests and lint, builds a signed APK and an app bundle for Google Play, checks that neither is debug-signed, and publishes both with their SHA-256. Pushes to `main` and pull requests are tested, linted and built without publishing.

Signing uses four repository secrets: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`.

### Store assets

[`docs/images/store`](docs/images/store) has the captioned screenshots (1080×1920) and the feature graphic (1024×500). [`tools/store_images.sh`](tools/store_images.sh) rebuilds them from the plain screenshots in [`screens/`](docs/images/store/screens); the layout is in [`tools/store_images.html`](tools/store_images.html).

## Credits

- [Outfit](https://github.com/Outfitio/Outfit-Fonts) typeface, under the SIL Open Font License ([`licenses/Outfit-OFL.txt`](licenses/Outfit-OFL.txt)).
- Brand marks from [Simple Icons](https://simpleicons.org) (CC0). They belong to their owners, who are not affiliated with Stack.
