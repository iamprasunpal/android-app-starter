# Android App Starter

Go from nothing to your own Android app with one command, and to a file for the Play Store with a second one. Written in Kotlin with Jetpack Compose.

```bash
./start "My Shop" com.mycompany.shop
```

```bash
./release
```

![The list, the details page and dark mode](docs/screens.png)

## What the commands do for you

| By hand | With this project |
|---|---|
| Rename the package in every folder and file | `./start` |
| Draw the icon in every size, plus the one-colour and Play Store icons | `./start` |
| Choose light and dark colours that are easy to read | `./start` |
| Set up separate test and live versions of the app | `./start` |
| Make an emulator, install the app and open it | `./start` |
| Create a signing key and keep it out of Git | `./release` |
| Raise the version name and build number | `./release` |
| Test, check, shrink and sign the app | `./release` |

## Quick start

You need [Android Studio](https://developer.android.com/studio), opened once so it can download the Android SDK. The commands are for Mac and Linux. I have not tried them on Windows.

1. Press **Use this template** at the top of this page to make your own copy, then download it.
2. Run this in the project folder, with your app's name and package ID:

   ```bash
   ./start "My Shop" com.mycompany.shop --color "#e11d48" --icon logo.png
   ```

The first time takes a few minutes. The colour and icon are optional. Without a picture, the icon is the first letter of the name.

If a phone is connected, the app opens there. Otherwise it opens on an emulator.

| Option | What it does |
|---|---|
| `--color "#e11d48"` | Your main colour. The app makes readable light and dark colours from it |
| `--icon logo.png` | Your logo, as a square PNG or JPG of at least 512 × 512 |
| `--api https://...` | Where the app gets its data. A server on your own computer is used only for the test version |
| `--no-open` | Only build the app |

Run `./start` on its own to build and open the app again. You can also rename it again later.

## The app you get

A small app that works, so you can change it instead of starting from an empty screen. It shows places to visit in Kolkata.

- A list with search, pull to refresh and a details page
- **Works offline:** the last list is saved on the phone
- Light and dark mode, tablets, and labels for screen readers
- Clear messages when there is no internet or nothing is found
- 14 tests that run without a phone

| To change | Edit |
|---|---|
| Name, colour, version and server addresses | `app.properties` |
| What one item contains | `data/Place.kt` |
| Where the list comes from | `data/PlacesApi.kt`. The sample is `sample-api/places.json` |
| The screens | The `ui` folder |
| Texts | `app/src/main/res/values/strings.xml` |

**Test and live versions:** the test version has "Dev" after its name and its own ID, so both can be on one phone. Each can use its own server. To try a server on your own computer from the emulator, set `api.dev=http://10.0.2.2:8000/`.

## Publish it

```bash
./release
```

This runs the tests and makes two files in `builds`:

- An `.aab` file to upload to the [Play Console](https://play.google.com/console)
- An `.apk` file to try on your own phone first

The first release is 1.0.0, then 1.0.1 and so on. To choose the version, use `./release 2.0.0`. If a test fails, no files are made and the version stays the same.

The 512 × 512 icon that the Play Store asks for is in `store/icon.png`.

**Back up the `signing` folder.** It holds the key for all your updates. Git ignores it, so it is only on your computer.

You still need a Play Console account, screenshots and a description. This project does not upload anything.

## Tests

```bash
./gradlew testDevDebugUnitTest
```

To test the two commands in fresh copies of the project:

```bash
tests/commands.sh
```

## Licence

[MIT](LICENSE)
