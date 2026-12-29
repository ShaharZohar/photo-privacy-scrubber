# PrivacyScrub — Photo Metadata Scrubber & Privacy Share

A single-purpose, **zero-permission, 100% offline** Android privacy shield for anyone who posts photos to online marketplaces, forums, or group chats.

## Privacy Guarantees

- **Zero Permissions Requested**: Does not request `READ_MEDIA_IMAGES`, `READ_EXTERNAL_STORAGE`, `ACCESS_MEDIA_LOCATION`, or `INTERNET`.
- **100% On-Device & Offline**: Photos never leave your phone until you explicitly choose a destination in Android's Share Sheet.
- **Original Photos Untouched**: Scrubbed copies are written to an ephemeral app-private cache (`cacheDir/scrubbed/`) and automatically cleaned up when you clear the session or exit.

## Key Features

- **Zero-Permission Selection**: Embeds Android's native **Embedded Photo Picker** (`android.widget.photopicker.EmbeddedPhotoPickerProvider` on Android 14+ with SDK Extensions 15+) directly inside the Compose UI hierarchy, with automatic fallback to Android's zero-permission System Photo Picker (`PickVisualMedia` / `PickMultipleVisualMedia`) on older versions.
- **Instant EXIF Stripping**: Uses `androidx.exifinterface:exifinterface` to wipe hidden GPS coordinates, altitude, timestamps, timezone offsets, device make/model, OS/software, lens info, serial numbers, owner/author tags, MakerNotes, XMP, and optional camera exposure settings—while preserving photo orientation by default. Automatically falls back to clean JPEG re-encoding for formats that don't support in-place EXIF writes (e.g., HEIC/HEIF).
- **Verified Visual Diff Check**: Re-reads the scrubbed output file with a fresh `ExifInterface` instance and renders a before-and-after readout grouped by risk category (**Location & GPS**, **Device & Camera**, **Date & Timestamps**, **Camera Settings & Comments**) before handing the clean `FileProvider` URI to the Android Share Sheet.
- **Share-In & Share-Out Shield**: Supports `ACTION_SEND` and `ACTION_SEND_MULTIPLE` so you can share any photo directly into PrivacyScrub, verify what was wiped, and forward the clean copy.

## Demo Video

- Watch the end-to-end Android 16 emulator walkthrough: [`demo/privacy_scrub_demo.mp4`](demo/privacy_scrub_demo.mp4)

## Screenshots

| Embedded Photo Picker | Instant Scrub Banner | Visual Diff Summary | Device & Camera Diff | Timestamps Diff & Share |
| :---: | :---: | :---: | :---: | :---: |
| ![Embedded Photo Picker](docs/screenshots/01_embedded_photo_picker.png) | ![Instant Scrub Banner](docs/screenshots/02_instant_scrub_banner.png) | ![Visual Diff Summary](docs/screenshots/03_visual_diff_summary.png) | ![Device & Camera Diff](docs/screenshots/04_visual_diff_device.png) | ![Timestamps Diff & Share](docs/screenshots/05_visual_diff_timestamps.png) |

## Architecture

See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) for the full architecture, EXIF tag catalog, Embedded Photo Picker lifecycle, and `FileProvider` sharing model.

```text
app/src/main/java/com/privacyshield/scrubber/
├── MainActivity.kt                      # Edge-to-edge entry point + ACTION_SEND receiver
├── data/
│   ├── ExifScrubberEngine.kt            # Lossless ExifInterface strip + clean JPEG fallback + verification
│   └── PrivacyShareHelper.kt            # FileProvider single/batch Share Sheet launcher
├── domain/
│   ├── ExifMetadataCatalog.kt           # 50+ tracked/stripped EXIF tags + pure diff engine
│   ├── MetadataFormatters.kt            # Thread-safe GPS, file size, and EXIF timestamp formatters
│   └── ScrubModels.kt                   # Domain models, risk levels, and ScrubOptions
└── ui/
    ├── PrivacyScrubberScreen.kt         # Picker & Diff stages, batch strip, scrubbing rules
    ├── ScrubberViewModel.kt             # Reactive state + ephemeral cache lifecycle
    ├── components/VisualDiffSection.kt  # Before → WIPED visual diff cards & verification banner
    ├── picker/EmbeddedPickerSupport.kt  # Native EmbeddedPhotoPickerProvider host + fallback
    └── theme/Theme.kt                   # Material 3 Privacy Shield light/dark theme
```

## Build & Test

Requires JDK 17 and Android SDK (`compileSdk = 36`, `minSdk = 26`).

```bash
# Run unit tests and build debug APK
./gradlew testDebugUnitTest assembleDebug

# Install on a connected device or Android 16 emulator
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## License

Licensed under the [MIT License](LICENSE).
