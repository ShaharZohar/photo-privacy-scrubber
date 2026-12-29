# PrivacyScrub Architecture

## 1. Zero-Permission Security Model

PrivacyScrub is designed around strict least-privilege principles:

- **Manifest Permissions**: None. `AndroidManifest.xml` declares zero `<uses-permission>` entries.
- **No Network Access**: Without `android.permission.INTERNET`, the OS kernel prevents any outbound network traffic.
- **Ephemeral Cache Isolation**: Selected photos are read from temporary `content://` URI grants into `context.cacheDir/scrubbed/`. Cleaned copies are exposed strictly via `androidx.core.content.FileProvider` (`${applicationId}.fileprovider`) with `FLAG_GRANT_READ_URI_PERMISSION`, and cleared via `ExifScrubberEngine.clearScrubbedCache()` on session reset or `ViewModel.onCleared()`.

## 2. Embedded Photo Picker Pipeline

`EmbeddedPickerSupport.kt` checks runtime capability via:

```kotlin
Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
    SdkExtensions.getExtensionVersion(Build.VERSION_CODES.UPSIDE_DOWN_CAKE) >= 15
```

- **Supported Devices (Android 14+ with SDK Extensions 15+ / Android 16)**:
  - Binds `com.android.photopicker.core.embedded.EmbeddedService.BIND` via `EmbeddedPhotoPickerProviderFactory.create(context)`.
  - Hosts the system picker surface inside a Compose `AndroidView(SurfaceView)` using `session.surfacePackage`.
  - Streams `onUriPermissionGranted` and `onUriPermissionRevoked` callbacks directly to `ScrubberViewModel` for instant background scrubbing as photos are tapped.
- **Fallback (API 26–33 or devices without the embedded service)**:
  - Automatically switches to `ActivityResultContracts.PickVisualMedia` and `PickMultipleVisualMedia`, preserving the zero-permission guarantee.

## 3. EXIF Stripping & Verification Flow

For each selected image URI, `ExifScrubberEngine.scrubPhoto()` executes on `Dispatchers.IO`:

1. **Copy to Private Cache**: Streams bytes from `ContentResolver.openInputStream(uri)` into `cacheDir/scrubbed/clean_<name>_<id>.<ext>`.
2. **Before Snapshot**: Reads GPS coordinates, altitude, orientation, and all tracked tags in `ExifMetadataCatalog` using `androidx.exifinterface.media.ExifInterface`.
3. **Lossless EXIF Strip**: Sets every target tag (50+ GPS, device, timestamp, serial, owner, MakerNote, XMP, and optional exposure tags) to `null` and calls `saveAttributes()`, preserving `TAG_ORIENTATION` when `ScrubOptions.preserveOrientation` is enabled.
4. **Clean JPEG Re-encode Fallback**: If `ExifInterface.saveAttributes()` is unsupported for the container (e.g., HEIC/HEIF) or any sensitive tag remains, decodes the bitmap, applies EXIF orientation via `Matrix`, and compresses a clean 95% JPEG with zero EXIF headers.
5. **Post-Scrub Verification**: Opens a fresh `ExifInterface` instance on the final output file, computes `List<MetadataFieldDiff>`, and counts `verifiedRemainingSensitiveTags`. The UI displays a verified-clean banner only when `verifiedRemainingSensitiveTags == 0`.

## 4. Verification & Testing

- `ExifMetadataCatalogTest`: Validates diff generation (`WIPED`, `PRESERVED`, `RETAINED`), orientation preservation, camera-settings toggle behavior, and remaining-tag verification counts.
- `MetadataFormattersTest`: Validates thread-safe `Locale.US` GPS coordinate formatting, file-size formatting, and EXIF timestamp normalization.
