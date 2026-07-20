# TextGuard — Native Android App (SMS Auto-Scan)

This is a lightweight native Android app. It does two things:

1. Shows your existing TextGuard website (check.php, history.php, about.php —
   unchanged) inside the app via a WebView.
2. Runs a background receiver (`SmsReceiver.kt`) that fires on every incoming
   SMS, sends it to your `analyse.php` API, and shows a notification with the
   verdict — no MacroDroid needed.

This is source code only — it is NOT a compiled, installable app yet. You
need Android Studio (free) to turn it into one. Full steps below.

## Before you build: set your real URL

Two files have a placeholder URL you MUST update to your actual deployed
site before building:

- `app/src/main/java/com/oneunited/textguard/MainActivity.kt`
  → change `TEXTGUARD_URL` (currently set to
  `https://ca-oneunited.com/smishing/index.php`)
- `app/src/main/java/com/oneunited/textguard/SmsReceiver.kt`
  → change `ANALYSE_URL` (currently set to
  `https://ca-oneunited.com/smishing/api/analyse.php`)

If these are already correct for your deployment, you can skip this step.

## Step-by-step: build it in Android Studio

1. **Install Android Studio** (free) from developer.android.com if you don't
   already have it.

2. **Open this folder as a project**:
   - Launch Android Studio
   - "Open" → select the `TextGuardApp` folder (the one containing this
     README and `settings.gradle.kts`)
   - Let it sync — the first sync downloads Gradle and the Android SDK
     pieces it needs, which can take several minutes on first run.
   - If Android Studio asks to "upgrade" the Android Gradle Plugin or Kotlin
     version during sync, it's safe to accept — it'll just make sure the
     versions match what's installed on your machine.

3. **Connect your phone**:
   - On your Android phone: Settings → About phone → tap "Build number" 7
     times to enable Developer Options
   - Settings → Developer Options → enable "USB debugging"
   - Plug your phone into your computer via USB, and accept the "Allow USB
     debugging?" prompt on the phone

4. **Run it**:
   - In Android Studio, click the green ▶ "Run" button (or Shift+F10)
   - Pick your phone from the device list
   - It'll install and launch automatically

5. **Grant permissions on first launch**:
   - Tap "Enable auto-scan" in the app
   - Accept the SMS permission prompt
   - Accept the notification permission prompt (Android 13+)

6. **Test it**: send yourself a text and confirm a notification shows up
   with the verdict within a few seconds.

## Distributing it to other people (without Android Studio)

Once it runs correctly from Android Studio:

- **Build → Generate Signed Bundle / APK** → choose APK → follow the wizard
  to create a signing key (first time only) → build a release APK.
- That produces a single `.apk` file you can send directly to anyone
  (WhatsApp, email, a download link on your site, etc.). They'll need to
  enable "Install from unknown sources" for whichever app they download it
  through — standard for any app installed outside the Play Store.
- This works for any number of people, same as installing any app — no
  extra setup needed per person beyond the normal install + permission
  prompts covered in step 5 above.

## About the Play Store

This app is currently set up for direct/sideloaded installs, which is fine
for RECEIVE_SMS. If you want it listed on the Google Play Store later,
Google's policy requires the app be registered as the user's **default SMS
app** to use that permission — a bigger undertaking (the app would need to
handle sending/composing texts too, not just reading them). Sideloading
avoids that requirement entirely and is the right path for personal or
close-community distribution.

## What's deliberately left out (to keep this lightweight)

- No SMS history duplication inside the app — it reuses your existing PHP
  history.php page in the WebView.
- No OkHttp/Retrofit/Gson — uses Android's built-in HttpURLConnection and
  org.json to keep dependencies minimal and the build fast.
- No custom SMS inbox UI — this app does not become your default SMS app,
  so it can't send texts or replace your Messages app; it only listens for
  incoming ones for scanning purposes.
