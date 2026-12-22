# Stack

See what the apps on your Android phone are made of. Stack reads each installed app, names the framework it was built with, and lists the libraries inside it.

Everything happens on the phone. The app asks for no permissions, not even internet access.

## Features

- **Frameworks.** Flutter, React Native, Unity, Unreal Engine, Godot, .NET, Capacitor, Cordova, Qt, Compose Multiplatform, Jetpack Compose and more.
- **Libraries.** More than 100 common ones, grouped by what they do, with the evidence for each and its version when the app records one.
- **Packages.** The Dart, npm, Cordova, Capacitor, .NET or Unity packages inside cross-platform apps.
- **App updates.** A chart of when your apps were updated, by day, week or month.
- **App pages.** What takes up space, which Android versions the app supports, and a report you can share.

## Download

Get the latest APK from [Releases](../../releases). Requires Android 8.0 or newer.

## What it can miss

- Only apps with a launcher icon are listed. That is what lets Stack work without the "see all apps" permission.
- Code shrinkers rename packages, so a library can be present without being found. Treat the counts as a minimum.
- Flutter keeps exact package versions only in debug builds. Release builds reveal package names and the Dart version.
- React Native packages written only in JavaScript usually leave no trace.

Stack shows a version only when the app ties it to that library by name. It never guesses from a loose number.

## Building

Open the project in Android Studio, or run:

```sh
./gradlew installRelease       # build and install, signed with your debug key
./gradlew testDebugUnitTest    # run the tests
```

| Where in `app/src/main/java/com/shayor/stack` | What |
|---|---|
| `data/` | The analyzer, the list of installed apps and the saved results |
| `ui/kit/` | The custom design system: surfaces, controls, charts and icons |
| `ui/screens/` | The screens |

To recognise another library, add an entry to [`Catalog.kt`](app/src/main/java/com/shayor/stack/data/Catalog.kt).

## Releasing

Every push to `main` is tested, linted and built. Pushing a version tag also publishes a signed APK.

1. Raise `versionName` and `versionCode` in `app/build.gradle.kts`.
2. Optionally, write the release text in `.github/release-notes/<version>.md`.
3. Commit and push to `main`, then push a tag that matches `versionName`:

```sh
git tag 1.1.0
git push origin 1.1.0
```

Signing uses four repository secrets, listed at the top of the [workflow](.github/workflows/ci.yml).

## Licenses

The Outfit typeface is used under the SIL Open Font License; see [`licenses/Outfit-OFL.txt`](licenses/Outfit-OFL.txt). Brand marks come from [Simple Icons](https://simpleicons.org) (CC0) and belong to their owners.
