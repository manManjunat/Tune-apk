# Tune MP3 1.3

## Get the signed APK on Windows

[Download the project ZIP](https://github.com/manManjunat/Tune-apk/archive/refs/heads/main.zip) and choose **Extract All**. Open the extracted folder and double-click **Make-Tune.cmd**. It joins the ten files in `installer` and checks the SHA-256 hash. Copy the resulting `Tune.apk` to your phone. The script does not install anything on Windows.

On Linux or macOS, run `cat installer/Tune.part* > Tune.apk` from the project root.

SHA-256 for version 1.3 is `2348e4b6ccedc6c7535785306728e1392cfe53440993039bc3129f88f063a805`.

Install Tune.apk on a 64-bit ARM phone running Android 10 or later. When available, the video thumbnail is embedded as JPEG front cover art inside the MP3. No separate image is saved to the music folder. Paste a single public YouTube video link and tap Download MP3. Keep the app open while it works. The progress bar tracks the download and animates during conversion and saving. Tap the gear before downloading to choose a folder. Android remembers your selection across launches. Choose Use Music/Tune to restore the default. Some system folders cannot be selected. Allow space for the source audio, conversion and final copy. A 320 kbps MP3 uses about 2.4 MB per minute.

Use only where both the platform and rights holder permit downloading. The app contacts YouTube directly. It has no account login, backend, ads or analytics. It requests internet access and writes its own files through MediaStore or the Android folder picker. Private videos, live streams, age gates and sign-in challenges are unsupported. YouTube changes can require an updated extractor. Encoding at 320 kbps cannot increase the original fidelity.

## Building

Open this directory in Android Studio with JDK 17 and Android SDK 35, or run `./gradlew assembleDebug`. The debug APK will be in app/build/outputs/apk/debug. The supplied test APK was built directly with Android build tools 35 and signed locally. A rebuild with another key requires uninstalling that APK first.

## Checks

Run `javac -d build/checks app/src/main/java/app/tune/Links.java checks/LinksTest.java && java -cp build/checks app.tune.LinksTest` to check accepted and rejected URLs. On a phone, try a permitted public video, confirm the saved file plays offline, and check that invalid input produces a field error. Check that cancelling the picker preserves the current folder, restarting retains a chosen folder, and resetting restores Music/Tune. No device test has been performed.

## Components

* https://github.com/yausername/youtubedl-android version 0.18.1 provides the Android wrapper, Python, QuickJS and FFmpeg with LAME.
* https://github.com/yt-dlp/yt-dlp/releases/tag/2026.12.12 supplies the yt-dlp zipapp in app/src/main/res/raw/ytdlp. Its SHA-256 matches the release checksum. To update, replace that resource with a verified compatible zipapp and rebuild. Clear app data if the cached extractor persists.
* Review upstream licenses and corresponding source requirements before redistribution, especially for FFmpeg and its codecs.

## Streaming preview

Pasting a valid link automatically contacts YouTube and uses data before you tap Download MP3. The muted preview fills the background by cropping around the center. It loops while the screen is active. Changing or clearing the link releases the player, as does leaving the screen. The app does not write the preview video to disk. The player buffers the network stream during playback. Only Download MP3 starts an audio download. Some videos lack a compatible direct stream and will show Preview unavailable.

Verify on a phone using a permitted public video. Paste a landscape video and check the center crop, then paste a portrait link and check for stale frames. Clear the link and check that playback stops. Switch apps and return. Confirm no media file appears until you request the MP3.
