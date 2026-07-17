# Manga Live Translator — Android

A standalone Android app: no PC, no server, no account. Start it, open any
manga app or website on your phone, tap the floating button, and a few
seconds later a translated overlay appears on top of whatever's on screen.

Everything runs **on your device** using Google's ML Kit — on-device
Japanese text recognition and on-device translation. Both are free with no
daily limit, and no image ever leaves your phone.

## Getting an installable file (you don't need Android Studio)

You can't literally tap-install straight from this chat — an Android app
has to be compiled first — but you don't need to install Android Studio to
do that. The easiest path:

1. Create a free GitHub account if you don't have one, and create a new
   **public** repository.
2. Upload every file in this project into that repository (drag-and-drop
   works fine on github.com, or `git push` if you're comfortable with git).
3. Go to the repo's **Actions** tab. A workflow called "Build APK" runs
   automatically and produces `manga-translator-debug-apk` as a build
   artifact (takes a couple of minutes).
4. Download that artifact on your phone (or download on a computer and
   AirDrop/USB-transfer/email it to your phone), then open the `.apk` file
   on your phone to install it.
5. Since it's not from the Play Store, Android will ask you to allow
   "install from this source" the first time — that's expected for any
   app installed this way, not a sign of a problem.

If you *do* have Android Studio already, it's simpler: open this folder as
a project and hit Run with your phone plugged in over USB (with USB
debugging enabled).

## Using the app

1. Open the app, tap **Start floating translator**.
2. Grant "draw over other apps" — Android will bounce you to a settings
   screen for this; grant it and come back.
3. Grant the screen-capture permission when the system dialog appears —
   this is required every time you (re)start the service; Android doesn't
   allow apps to skip this dialog.
4. A small floating button appears, draggable to wherever's out of the way.
5. Open any manga app or site. Tap the button — it spins briefly while it
   reads and translates the screen, then a translated version appears
   layered on top, in place.
6. Tap the button again to clear the translation (e.g. before turning the
   page), then tap once more on the new page to translate it.

## Why "tap to translate" instead of continuously live

A manga page is static while you're reading it — the useful moment to
translate is once per page, not dozens of times a second. Continuous
frame-by-frame capture would mean constant battery drain and a translation
that's perpetually a few seconds out of date with whatever you just
scrolled past. Tap-per-page is what similar screen-translation apps settle
on for exactly this reason, and it matches how you'd actually read: look,
tap, read the English, move to the next page.

## Honest limitations

- **OCR quality**: ML Kit's Japanese recognizer is a solid general-purpose
  model, not manga-specialized. Clean printed dialogue in bubbles works
  well; stylized sound-effect text, extreme fonts, or text bent around art
  will sometimes be missed or mis-read. The browser extension version (the
  other artifact from this conversation) uses a manga-tuned pipeline and
  will be noticeably more accurate if you're reading on a computer instead.
- **First-time setup**: the translation model (~30MB) downloads once, the
  first time you use it, over Wi-Fi/data. After that it's fully offline.
- **Android only.** iOS doesn't allow apps to draw a persistent overlay
  over other apps or capture the screen this way, so a true "floating
  translator" isn't possible there under Apple's current rules.
- **Screen-capture permission is re-requested each time** you start the
  service — that's an Android platform requirement for privacy, not a bug
  in this app.
- This is a first working build, not a polished production app — expect to
  do a little troubleshooting on your first build (normal for any new
  native app), especially around exact Gradle/SDK versions if Google
  updates ML Kit after this was written.

## Project layout

```
app/
  src/main/
    AndroidManifest.xml
    java/com/mangatranslator/app/
      MainActivity.kt        — permission flow, start/stop button
      OverlayService.kt      — floating button, screen capture, overlay window
      TranslationEngine.kt   — OCR + translation + drawing the white boxes/text
    res/                     — layouts, colors, launcher icons
.github/workflows/build-apk.yml  — builds an installable APK automatically
```
