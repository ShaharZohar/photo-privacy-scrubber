package com.privacyshield.scrubber.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.privacyshield.scrubber.domain.ExifMetadataCatalog
import com.privacyshield.scrubber.domain.MetadataSnapshot
import com.privacyshield.scrubber.domain.ScrubMethod
import com.privacyshield.scrubber.domain.ScrubOptions
import com.privacyshield.scrubber.domain.ScrubbedPhotoResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

class ExifScrubberEngine(private val context: Context) {

    private val scrubbedDir: File
        get() = File(context.cacheDir, "scrubbed").apply {
            if (!exists()) mkdirs()
        }

    suspend fun inspectPhoto(
        sourceUri: Uri,
        options: ScrubOptions = ScrubOptions(),
        existingId: String? = null,
    ): ScrubbedPhotoResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val originalName = resolveDisplayName(sourceUri) ?: "photo.jpg"
        val detectedMime = resolver.getType(sourceUri) ?: "image/jpeg"
        val inspectionId = existingId ?: UUID.randomUUID().toString().take(8)
        val beforeSizeBytes = resolveFileSize(sourceUri)

        // Prefer seekable FileDescriptor (reads HEIC/Samsung Motion Photos reliably); fallback to InputStream
        val beforeSnapshot = runCatching {
            resolver.openFileDescriptor(sourceUri, "r")?.use { pfd ->
                extractSnapshot(ExifInterface(pfd.fileDescriptor))
            }
        }.getOrNull() ?: resolver.openInputStream(sourceUri)?.use { input ->
            extractSnapshot(ExifInterface(input))
        } ?: throw IOException("Unable to read selected image.")

        val diffs = ExifMetadataCatalog.computeInspectionDiffs(beforeSnapshot, options)
        val remainingSensitive = ExifMetadataCatalog.countRemainingSensitiveTags(beforeSnapshot, options)
        val defaultSelected = diffs
            .filter { it.status == com.privacyshield.scrubber.domain.DiffFieldStatus.DETECTED }
            .map { it.tagKey }
            .toSet()

        ScrubbedPhotoResult(
            id = inspectionId,
            sourceUri = sourceUri,
            cleanFileUri = null,
            cleanFilePath = null,
            displayName = originalName,
            mimeType = detectedMime,
            beforeSizeBytes = beforeSizeBytes,
            afterSizeBytes = beforeSizeBytes,
            scrubMethod = ScrubMethod.NOT_WIPED,
            diffs = diffs,
            verifiedRemainingSensitiveTags = remainingSensitive,
            isWiped = false,
            selectedKeysToWipe = defaultSelected,
        )
    }

    suspend fun scrubPhoto(
        sourceUri: Uri,
        options: ScrubOptions = ScrubOptions(),
        existingId: String? = null,
        selectedKeys: Set<String>? = null,
    ): ScrubbedPhotoResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val originalName = resolveDisplayName(sourceUri) ?: "photo.jpg"
        val detectedMime = resolver.getType(sourceUri) ?: "image/jpeg"
        val extension = extensionForMime(detectedMime)
        val cleanId = existingId ?: UUID.randomUUID().toString().take(8)
        val baseName = originalName.substringBeforeLast('.').ifBlank { "photo" }
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .take(32)

        val workFile = File(scrubbedDir, "clean_${baseName}_$cleanId.$extension")

        // 1. Copy picked content URI into ephemeral app-private cache (zero gallery write access needed)
        resolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(workFile).use { output ->
                input.copyTo(output)
            }
        } ?: throw IOException("Unable to read selected image.")

        val beforeSizeBytes = workFile.length()

        // 2. Capture full BEFORE EXIF metadata snapshot
        val beforeExif = ExifInterface(workFile)
        val beforeSnapshot = extractSnapshot(beforeExif)

        // 3. Attempt lossless ExifInterface stripping first
        var finalFile = workFile
        var finalMime = detectedMime
        var scrubMethod = ScrubMethod.LOSSLESS_EXIF

        val losslessSucceeded = tryLosslessExifStrip(workFile, beforeSnapshot, options, selectedKeys)
        var afterSnapshot = if (losslessSucceeded) {
            extractSnapshot(ExifInterface(workFile))
        } else {
            MetadataSnapshot()
        }

        val remainingAfterLossless = if (losslessSucceeded) {
            ExifMetadataCatalog.countRemainingSensitiveTags(afterSnapshot, options, selectedKeys)
        } else {
            -1
        }

        // 4. Fallback to clean pixel re-encode (e.g. HEIC/HEIF or unsupported ExifInterface write format)
        if (!losslessSucceeded || remainingAfterLossless > 0) {
            val jpegFile = File(scrubbedDir, "clean_${baseName}_$cleanId.jpg")
            reencodeCleanJpeg(
                sourceFile = workFile,
                destFile = jpegFile,
                orientation = if (options.preserveOrientation) beforeSnapshot.orientation else ExifInterface.ORIENTATION_NORMAL,
            )
            if (jpegFile.absolutePath != workFile.absolutePath) {
                workFile.delete()
            }
            finalFile = jpegFile
            finalMime = "image/jpeg"
            scrubMethod = ScrubMethod.CLEAN_REENCODE
            afterSnapshot = extractSnapshot(ExifInterface(finalFile))
        }

        val afterSizeBytes = finalFile.length()
        val diffs = ExifMetadataCatalog.computeDiffs(beforeSnapshot, afterSnapshot, options, selectedKeys)
        val verifiedRemaining = ExifMetadataCatalog.countRemainingSensitiveTags(afterSnapshot, options, selectedKeys)

        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            finalFile,
        )

        ScrubbedPhotoResult(
            id = cleanId,
            sourceUri = sourceUri,
            cleanFileUri = contentUri,
            cleanFilePath = finalFile.absolutePath,
            displayName = originalName,
            mimeType = finalMime,
            beforeSizeBytes = beforeSizeBytes,
            afterSizeBytes = afterSizeBytes,
            scrubMethod = scrubMethod,
            diffs = diffs,
            verifiedRemainingSensitiveTags = verifiedRemaining,
            isWiped = true,
            selectedKeysToWipe = emptySet(),
        )
    }

    fun clearScrubbedCache() {
        scrubbedDir.listFiles()?.forEach { file ->
            file.delete()
        }
    }

    private fun tryLosslessExifStrip(
        file: File,
        beforeSnapshot: MetadataSnapshot,
        options: ScrubOptions,
        selectedKeys: Set<String>? = null,
    ): Boolean {
        return try {
            val exif = ExifInterface(file)
            for (tag in ExifMetadataCatalog.tagsToStrip(options, selectedKeys)) {
                exif.setAttribute(tag, null)
            }
            val keepOrientation = if (selectedKeys != null) {
                ExifMetadataCatalog.ORIENTATION_KEY !in selectedKeys
            } else {
                options.preserveOrientation
            }
            if (keepOrientation &&
                beforeSnapshot.orientation != ExifInterface.ORIENTATION_UNDEFINED
            ) {
                exif.setAttribute(
                    ExifInterface.TAG_ORIENTATION,
                    beforeSnapshot.orientation.toString(),
                )
            }
            exif.saveAttributes()
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun reencodeCleanJpeg(
        sourceFile: File,
        destFile: File,
        orientation: Int,
    ) {
        val decoded = BitmapFactory.decodeFile(sourceFile.absolutePath)
            ?: throw IOException("Unable to decode image for clean re-encoding.")
        val oriented = applyOrientation(decoded, orientation)
        try {
            FileOutputStream(destFile).use { out ->
                oriented.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
        } finally {
            if (oriented !== decoded) {
                oriented.recycle()
            }
            decoded.recycle()
        }
    }

    private fun applyOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun extractSnapshot(exif: ExifInterface): MetadataSnapshot {
        val latLong = exif.latLong?.let { coords ->
            if (coords.size == 2 && !coords[0].isNaN() && !coords[1].isNaN()) {
                coords[0] to coords[1]
            } else {
                null
            }
        }

        val altitude = if (exif.getAttribute(ExifInterface.TAG_GPS_ALTITUDE) != null) {
            val alt = exif.getAltitude(Double.NaN)
            if (alt.isNaN()) null else alt
        } else {
            null
        }

        val rawMap = buildMap {
            for (spec in ExifMetadataCatalog.trackedTags) {
                val value = exif.getAttribute(spec.tag)
                if (!value.isNullOrBlank()) {
                    put(spec.tag, value)
                }
            }
        }

        val orientation = exif.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_UNDEFINED,
        )

        return MetadataSnapshot(
            gpsLatLon = latLong,
            gpsAltitudeMeters = altitude,
            rawTags = rawMap,
            orientation = orientation,
        )
    }

    private fun resolveFileSize(uri: Uri): Long {
        val queried = try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else null
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
        if (queried != null && queried > 0L) return queried

        return try {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                if (afd.length >= 0L) afd.length else 0L
            } ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extensionForMime(mimeType: String): String = when (mimeType.lowercase()) {
        "image/png" -> "png"
        "image/webp" -> "webp"
        "image/heic", "image/heif" -> "heic"
        "image/x-adobe-dng" -> "dng"
        else -> "jpg"
    }
}
