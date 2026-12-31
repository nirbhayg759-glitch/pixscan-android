# PixScan — Native Android Document Scanner (CamScanner Alternative)

Built with **Kotlin + Jetpack Compose + Material 3 + Google ML Kit Document Scanner SDK `16.0.0`**. Zero watermarks, offline private PDF vault, auto edge detection, shadow removal, gallery import, and multi-page PDF export (up to 100 pages).

## Build Your APK **WITHOUT** Installing Android Studio (FREE!)
This repo includes a ready **GitHub Actions cloud builder** (`.github/workflows/build-apk.yml`):
1. Create a new empty repository on GitHub (e.g. `pixscan-android`).
2. Push this `pixscan-android` folder to `main`:
   ```powershell
   cd "D:\something 2027\pixscan-android"
   git init -b main
   git add .
   git commit -m "Initial PixScan Android app"
   git remote add origin https://github.com/<YOUR-USERNAME>/pixscan-android.git
   git push -u origin main
   ```
3. Open the repo's **Actions** tab on GitHub → wait ~3–4 minutes → download **`PixScan-debug-apk`** → install on your Android phone!

## Optional: Opening in Android Studio
If you ever want a visual layout previewer, emulator, or Play Store release keystore UI, just open `D:\something 2027\pixscan-android` in Android Studio and press **Run**.

## Monetizing on Google Play (No Custom Domain Required!)
- Unlike website AdSense, **Google AdMob** works directly inside Android apps (no `.in` / `.com` domain needed!).
- Uncomment the `play-services-ads` dependency in `app/build.gradle.kts` and the `APPLICATION_ID` meta-data in `app/src/main/AndroidManifest.xml` with your real AdMob App ID.
- Publishing to **Google Play Console** requires a one-time **$25** developer fee and a signed release `.aab` (`gradle bundleRelease`).
