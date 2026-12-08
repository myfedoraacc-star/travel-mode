# Travel Mode

A one-button, all-black "travel mode" for Android, built for the **Redmi 15** (HyperOS / Android 15).

Press the **accessibility button** and you land in a black, distraction-free screen with only:

- **Flashcards** – spaced repetition (Again / Hard / Good / Easy, SM-2 scheduling).
- **Notes** – simple notes that save automatically.
- **Motion cues** – dots on the screen edges that slide with the car's movement, so your eyes match what your body feels (helps prevent car sickness). On/off and strength (Low / Normal / High).
- **✕ button** – top right, leaves Travel Mode when you arrive. Back only moves between screens; it doesn't exit.

Everything is stored on the phone. No internet permission, no tracking. The accessibility service only listens for the button; it cannot read your screen.

## Download

**[TravelMode.apk](https://github.com/myfedoraacc-star/travel-mode/releases/latest/download/TravelMode.apk)**: always the newest build.

Every push to `main` is built by GitHub Actions and published to the [latest release](https://github.com/myfedoraacc-star/travel-mode/releases/latest).

## Set up on the Redmi 15

1. Download the APK on the phone and open it. Allow installing from your browser / file manager if asked.
2. Open **Travel Mode** from the app drawer. The setup screen has a button for each step below.
3. **Settings → Additional settings → Accessibility → Downloaded apps → Travel Mode** → turn it on.
4. If it says **"Restricted setting"**: open *App info* for Travel Mode → **⋮** (top right) → **Allow restricted settings**, then repeat step 3.
5. On the same Travel Mode accessibility page, turn on the **shortcut** and choose **Accessibility button**.
6. HyperOS extras (so the button works every time):
   - App info → **Other permissions** → allow **Display pop-up windows while running in the background**.
   - **Autostart**: on.
   - App info → **Battery saver** → **No restrictions**.
7. Press the accessibility button. You're in Travel Mode.

## Build it yourself

Open the folder in Android Studio, or run `./gradlew assembleRelease` with JDK 17 and the Android SDK.
The APK is written to `app/build/outputs/apk/release/app-release.apk`.

## Note on the signing key

`app/travelmode.keystore` is committed so every CI build is signed with the same key and installs as an update over the previous one. Because this repo is public, anyone could sign an APK with this key. Only install APKs from this repo's releases. For more safety, make the repo private or move the key into GitHub Actions secrets.
