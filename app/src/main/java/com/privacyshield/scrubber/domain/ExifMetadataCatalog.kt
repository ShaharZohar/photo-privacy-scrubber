package com.privacyshield.scrubber.domain

import androidx.exifinterface.media.ExifInterface

data class ExifTagSpec(
    val tag: String,
    val label: String,
    val category: MetadataCategory,
    val riskLevel: PrivacyRiskLevel,
    val isCameraSetting: Boolean = false,
)

data class MetadataSnapshot(
    val gpsLatLon: Pair<Double, Double>? = null,
    val gpsAltitudeMeters: Double? = null,
    val rawTags: Map<String, String> = emptyMap(),
    val orientation: Int = ExifInterface.ORIENTATION_UNDEFINED,
)

object ExifMetadataCatalog {

    const val SYNTHETIC_GPS_COORDS_KEY = "GPS_COORDINATES"
    const val SYNTHETIC_GPS_ALTITUDE_KEY = "GPS_ALTITUDE"
    const val ORIENTATION_KEY = ExifInterface.TAG_ORIENTATION

    val trackedTags: List<ExifTagSpec> = listOf(
        // Location & GPS (High Risk)
        ExifTagSpec(ExifInterface.TAG_GPS_AREA_INFORMATION, "GPS Area Info", MetadataCategory.LOCATION, PrivacyRiskLevel.HIGH),
        ExifTagSpec(ExifInterface.TAG_GPS_DATESTAMP, "GPS Date", MetadataCategory.LOCATION, PrivacyRiskLevel.HIGH),
        ExifTagSpec(ExifInterface.TAG_GPS_TIMESTAMP, "GPS UTC Time", MetadataCategory.LOCATION, PrivacyRiskLevel.HIGH),
        ExifTagSpec(ExifInterface.TAG_GPS_PROCESSING_METHOD, "GPS Method", MetadataCategory.LOCATION, PrivacyRiskLevel.HIGH),
        ExifTagSpec(ExifInterface.TAG_GPS_IMG_DIRECTION, "Compass Bearing", MetadataCategory.LOCATION, PrivacyRiskLevel.HIGH),
        ExifTagSpec(ExifInterface.TAG_GPS_SPEED, "Movement Speed", MetadataCategory.LOCATION, PrivacyRiskLevel.HIGH),

        // Device & Camera Identity (Medium Risk)
        ExifTagSpec(ExifInterface.TAG_MAKE, "Device Manufacturer", MetadataCategory.DEVICE, PrivacyRiskLevel.MEDIUM),
        ExifTagSpec(ExifInterface.TAG_MODEL, "Device Model", MetadataCategory.DEVICE, PrivacyRiskLevel.MEDIUM),
        ExifTagSpec(ExifInterface.TAG_SOFTWARE, "OS / Software", MetadataCategory.DEVICE, PrivacyRiskLevel.MEDIUM),
        ExifTagSpec(ExifInterface.TAG_LENS_MAKE, "Lens Manufacturer", MetadataCategory.DEVICE, PrivacyRiskLevel.MEDIUM),
        ExifTagSpec(ExifInterface.TAG_LENS_MODEL, "Lens Model", MetadataCategory.DEVICE, PrivacyRiskLevel.MEDIUM),
        ExifTagSpec(ExifInterface.TAG_CAMERA_OWNER_NAME, "Camera Owner", MetadataCategory.DEVICE, PrivacyRiskLevel.HIGH),
        ExifTagSpec(ExifInterface.TAG_BODY_SERIAL_NUMBER, "Device Serial #", MetadataCategory.DEVICE, PrivacyRiskLevel.HIGH),
        ExifTagSpec(ExifInterface.TAG_LENS_SERIAL_NUMBER, "Lens Serial #", MetadataCategory.DEVICE, PrivacyRiskLevel.HIGH),
        ExifTagSpec(ExifInterface.TAG_ARTIST, "Author / Artist", MetadataCategory.DEVICE, PrivacyRiskLevel.MEDIUM),
        ExifTagSpec(ExifInterface.TAG_COPYRIGHT, "Copyright", MetadataCategory.DEVICE, PrivacyRiskLevel.MEDIUM),
        ExifTagSpec(ExifInterface.TAG_IMAGE_UNIQUE_ID, "Unique Image ID", MetadataCategory.DEVICE, PrivacyRiskLevel.MEDIUM),

        // Timestamps (Medium Risk)
        ExifTagSpec(ExifInterface.TAG_DATETIME_ORIGINAL, "Photo Taken Time", MetadataCategory.TIMESTAMP, PrivacyRiskLevel.MEDIUM),
        ExifTagSpec(ExifInterface.TAG_DATETIME_DIGITIZED, "Digitized Time", MetadataCategory.TIMESTAMP, PrivacyRiskLevel.MEDIUM),
        ExifTagSpec(ExifInterface.TAG_DATETIME, "File Modified Time", MetadataCategory.TIMESTAMP, PrivacyRiskLevel.MEDIUM),
        ExifTagSpec(ExifInterface.TAG_OFFSET_TIME_ORIGINAL, "Timezone Offset", MetadataCategory.TIMESTAMP, PrivacyRiskLevel.MEDIUM),
        ExifTagSpec(ExifInterface.TAG_OFFSET_TIME, "File Timezone", MetadataCategory.TIMESTAMP, PrivacyRiskLevel.MEDIUM),

        // Camera Settings & Embedded Notes (Low Risk, optional toggle for camera settings)
        ExifTagSpec(ExifInterface.TAG_USER_COMMENT, "User Comment", MetadataCategory.TECHNICAL, PrivacyRiskLevel.MEDIUM),
        ExifTagSpec(ExifInterface.TAG_IMAGE_DESCRIPTION, "Image Description", MetadataCategory.TECHNICAL, PrivacyRiskLevel.MEDIUM),
        ExifTagSpec(ExifInterface.TAG_MAKER_NOTE, "Manufacturer Note", MetadataCategory.TECHNICAL, PrivacyRiskLevel.LOW),
        ExifTagSpec(ExifInterface.TAG_XMP, "Embedded XMP Data", MetadataCategory.TECHNICAL, PrivacyRiskLevel.LOW),
        ExifTagSpec(ExifInterface.TAG_FOCAL_LENGTH, "Focal Length", MetadataCategory.TECHNICAL, PrivacyRiskLevel.LOW, isCameraSetting = true),
        ExifTagSpec(ExifInterface.TAG_F_NUMBER, "Aperture (f-stop)", MetadataCategory.TECHNICAL, PrivacyRiskLevel.LOW, isCameraSetting = true),
        ExifTagSpec(ExifInterface.TAG_EXPOSURE_TIME, "Shutter Speed", MetadataCategory.TECHNICAL, PrivacyRiskLevel.LOW, isCameraSetting = true),
        ExifTagSpec(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY, "ISO Sensitivity", MetadataCategory.TECHNICAL, PrivacyRiskLevel.LOW, isCameraSetting = true),
        ExifTagSpec(ExifInterface.TAG_FLASH, "Flash Mode", MetadataCategory.TECHNICAL, PrivacyRiskLevel.LOW, isCameraSetting = true),
    )

    /**
     * All GPS tags that must always be cleared from ExifInterface.
     */
    val allGpsTags: List<String> = listOf(
        ExifInterface.TAG_GPS_LATITUDE,
        ExifInterface.TAG_GPS_LATITUDE_REF,
        ExifInterface.TAG_GPS_LONGITUDE,
        ExifInterface.TAG_GPS_LONGITUDE_REF,
        ExifInterface.TAG_GPS_ALTITUDE,
        ExifInterface.TAG_GPS_ALTITUDE_REF,
        ExifInterface.TAG_GPS_TIMESTAMP,
        ExifInterface.TAG_GPS_DATESTAMP,
        ExifInterface.TAG_GPS_PROCESSING_METHOD,
        ExifInterface.TAG_GPS_AREA_INFORMATION,
        ExifInterface.TAG_GPS_IMG_DIRECTION,
        ExifInterface.TAG_GPS_IMG_DIRECTION_REF,
        ExifInterface.TAG_GPS_SPEED,
        ExifInterface.TAG_GPS_SPEED_REF,
        ExifInterface.TAG_GPS_TRACK,
        ExifInterface.TAG_GPS_TRACK_REF,
        ExifInterface.TAG_GPS_DEST_LATITUDE,
        ExifInterface.TAG_GPS_DEST_LATITUDE_REF,
        ExifInterface.TAG_GPS_DEST_LONGITUDE,
        ExifInterface.TAG_GPS_DEST_LONGITUDE_REF,
        ExifInterface.TAG_GPS_DEST_BEARING,
        ExifInterface.TAG_GPS_DEST_BEARING_REF,
        ExifInterface.TAG_GPS_DEST_DISTANCE,
        ExifInterface.TAG_GPS_DEST_DISTANCE_REF,
        ExifInterface.TAG_GPS_DOP,
        ExifInterface.TAG_GPS_H_POSITIONING_ERROR,
        ExifInterface.TAG_GPS_MAP_DATUM,
        ExifInterface.TAG_GPS_MEASURE_MODE,
        ExifInterface.TAG_GPS_SATELLITES,
        ExifInterface.TAG_GPS_STATUS,
        ExifInterface.TAG_GPS_VERSION_ID,
        ExifInterface.TAG_GPS_DIFFERENTIAL,
    )

    val extraTimestampTags: List<String> = listOf(
        ExifInterface.TAG_SUBSEC_TIME,
        ExifInterface.TAG_SUBSEC_TIME_ORIGINAL,
        ExifInterface.TAG_SUBSEC_TIME_DIGITIZED,
        ExifInterface.TAG_OFFSET_TIME_DIGITIZED,
    )

    fun tagsToStrip(
        options: ScrubOptions,
        selectedKeys: Set<String>? = null,
    ): List<String> {
        val tags = LinkedHashSet<String>()
        if (selectedKeys == null) {
            tags.addAll(allGpsTags)
            tags.addAll(extraTimestampTags)
            trackedTags.forEach { spec ->
                if (!spec.isCameraSetting || options.stripCameraSettings) {
                    tags.add(spec.tag)
                }
            }
            if (!options.preserveOrientation) {
                tags.add(ExifInterface.TAG_ORIENTATION)
            }
            return tags.toList()
        }

        if (SYNTHETIC_GPS_COORDS_KEY in selectedKeys) {
            tags.add(ExifInterface.TAG_GPS_LATITUDE)
            tags.add(ExifInterface.TAG_GPS_LATITUDE_REF)
            tags.add(ExifInterface.TAG_GPS_LONGITUDE)
            tags.add(ExifInterface.TAG_GPS_LONGITUDE_REF)
        }
        if (SYNTHETIC_GPS_ALTITUDE_KEY in selectedKeys) {
            tags.add(ExifInterface.TAG_GPS_ALTITUDE)
            tags.add(ExifInterface.TAG_GPS_ALTITUDE_REF)
        }
        val anyTimestampSelected = selectedKeys.any {
            it == ExifInterface.TAG_DATETIME_ORIGINAL ||
                it == ExifInterface.TAG_DATETIME_DIGITIZED ||
                it == ExifInterface.TAG_DATETIME
        }
        if (anyTimestampSelected) {
            tags.addAll(extraTimestampTags)
        }
        trackedTags.forEach { spec ->
            if (spec.tag in selectedKeys) {
                tags.add(spec.tag)
            }
        }
        if (ORIENTATION_KEY in selectedKeys) {
            tags.add(ExifInterface.TAG_ORIENTATION)
        }
        return tags.toList()
    }

    fun computeInspectionDiffs(
        before: MetadataSnapshot,
        options: ScrubOptions,
    ): List<MetadataFieldDiff> {
        val diffs = mutableListOf<MetadataFieldDiff>()

        before.gpsLatLon?.let { (lat, lon) ->
            val formatted = MetadataFormatters.formatCoordinates(lat, lon)
            diffs += MetadataFieldDiff(
                tagKey = SYNTHETIC_GPS_COORDS_KEY,
                label = "GPS Coordinates",
                category = MetadataCategory.LOCATION,
                riskLevel = PrivacyRiskLevel.HIGH,
                beforeValue = formatted,
                afterValue = formatted,
                status = DiffFieldStatus.DETECTED,
            )
        }

        before.gpsAltitudeMeters?.let { alt ->
            val formatted = String.format(java.util.Locale.US, "%.1f m", alt)
            diffs += MetadataFieldDiff(
                tagKey = SYNTHETIC_GPS_ALTITUDE_KEY,
                label = "GPS Altitude",
                category = MetadataCategory.LOCATION,
                riskLevel = PrivacyRiskLevel.HIGH,
                beforeValue = formatted,
                afterValue = formatted,
                status = DiffFieldStatus.DETECTED,
            )
        }

        for (spec in trackedTags) {
            val rawBefore = before.rawTags[spec.tag]?.takeIf { it.isNotBlank() } ?: continue
            val formattedBefore = formatTagValue(spec, rawBefore)
            val status = if (spec.isCameraSetting && !options.stripCameraSettings) {
                DiffFieldStatus.PRESERVED
            } else {
                DiffFieldStatus.DETECTED
            }
            diffs += MetadataFieldDiff(
                tagKey = spec.tag,
                label = spec.label,
                category = spec.category,
                riskLevel = spec.riskLevel,
                beforeValue = formattedBefore,
                afterValue = formattedBefore,
                status = status,
            )
        }

        if (before.orientation != ExifInterface.ORIENTATION_UNDEFINED &&
            before.orientation != ExifInterface.ORIENTATION_NORMAL
        ) {
            val label = orientationLabel(before.orientation)
            val preserved = options.preserveOrientation
            diffs += MetadataFieldDiff(
                tagKey = ORIENTATION_KEY,
                label = "Photo Orientation",
                category = MetadataCategory.TECHNICAL,
                riskLevel = PrivacyRiskLevel.CLEAN,
                beforeValue = label,
                afterValue = label,
                status = if (preserved) DiffFieldStatus.PRESERVED else DiffFieldStatus.DETECTED,
            )
        }

        return diffs
    }

    fun computeDiffs(
        before: MetadataSnapshot,
        after: MetadataSnapshot,
        options: ScrubOptions,
        selectedKeys: Set<String>? = null,
    ): List<MetadataFieldDiff> {
        val diffs = mutableListOf<MetadataFieldDiff>()

        // 1. Synthetic GPS Coordinates diff
        before.gpsLatLon?.let { (lat, lon) ->
            val afterCoords = after.gpsLatLon?.let { (aLat, aLon) ->
                MetadataFormatters.formatCoordinates(aLat, aLon)
            }
            val wasTargeted = selectedKeys == null || SYNTHETIC_GPS_COORDS_KEY in selectedKeys
            val status = when {
                afterCoords == null -> DiffFieldStatus.WIPED
                !wasTargeted -> DiffFieldStatus.PRESERVED
                else -> DiffFieldStatus.RETAINED
            }
            diffs += MetadataFieldDiff(
                tagKey = SYNTHETIC_GPS_COORDS_KEY,
                label = "GPS Coordinates",
                category = MetadataCategory.LOCATION,
                riskLevel = PrivacyRiskLevel.HIGH,
                beforeValue = MetadataFormatters.formatCoordinates(lat, lon),
                afterValue = afterCoords,
                status = status,
            )
        }

        // 2. Synthetic GPS Altitude diff
        before.gpsAltitudeMeters?.let { alt ->
            val beforeAlt = String.format(java.util.Locale.US, "%.1f m", alt)
            val afterAlt = after.gpsAltitudeMeters?.let {
                String.format(java.util.Locale.US, "%.1f m", it)
            }
            val wasTargeted = selectedKeys == null || SYNTHETIC_GPS_ALTITUDE_KEY in selectedKeys
            val status = when {
                afterAlt == null -> DiffFieldStatus.WIPED
                !wasTargeted -> DiffFieldStatus.PRESERVED
                else -> DiffFieldStatus.RETAINED
            }
            diffs += MetadataFieldDiff(
                tagKey = SYNTHETIC_GPS_ALTITUDE_KEY,
                label = "GPS Altitude",
                category = MetadataCategory.LOCATION,
                riskLevel = PrivacyRiskLevel.HIGH,
                beforeValue = beforeAlt,
                afterValue = afterAlt,
                status = status,
            )
        }

        // 3. Tracked EXIF tags
        for (spec in trackedTags) {
            val rawBefore = before.rawTags[spec.tag]?.takeIf { it.isNotBlank() } ?: continue
            val formattedBefore = formatTagValue(spec, rawBefore)
            val rawAfter = after.rawTags[spec.tag]?.takeIf { it.isNotBlank() }
            val formattedAfter = rawAfter?.let { formatTagValue(spec, it) }

            val wasTargeted = if (selectedKeys != null) {
                spec.tag in selectedKeys
            } else {
                !spec.isCameraSetting || options.stripCameraSettings
            }

            val status = when {
                formattedAfter == null -> DiffFieldStatus.WIPED
                !wasTargeted -> DiffFieldStatus.PRESERVED
                else -> DiffFieldStatus.RETAINED
            }

            diffs += MetadataFieldDiff(
                tagKey = spec.tag,
                label = spec.label,
                category = spec.category,
                riskLevel = spec.riskLevel,
                beforeValue = formattedBefore,
                afterValue = formattedAfter,
                status = status,
            )
        }

        // 4. Orientation preservation indicator (only if non-default orientation existed)
        if (before.orientation != ExifInterface.ORIENTATION_UNDEFINED &&
            before.orientation != ExifInterface.ORIENTATION_NORMAL
        ) {
            val label = orientationLabel(before.orientation)
            val preserved = if (selectedKeys != null) {
                ORIENTATION_KEY !in selectedKeys
            } else {
                options.preserveOrientation
            }
            diffs += MetadataFieldDiff(
                tagKey = ORIENTATION_KEY,
                label = "Photo Orientation",
                category = MetadataCategory.TECHNICAL,
                riskLevel = PrivacyRiskLevel.CLEAN,
                beforeValue = label,
                afterValue = if (preserved) label else null,
                status = if (preserved) DiffFieldStatus.PRESERVED else DiffFieldStatus.WIPED,
            )
        }

        return diffs
    }

    fun countRemainingSensitiveTags(
        after: MetadataSnapshot,
        options: ScrubOptions,
        selectedKeys: Set<String>? = null,
    ): Int {
        var remaining = 0
        if (after.gpsLatLon != null && (selectedKeys == null || SYNTHETIC_GPS_COORDS_KEY in selectedKeys)) {
            remaining++
        }
        if (after.gpsAltitudeMeters != null && (selectedKeys == null || SYNTHETIC_GPS_ALTITUDE_KEY in selectedKeys)) {
            remaining++
        }
        for (spec in trackedTags) {
            val targeted = if (selectedKeys != null) {
                spec.tag in selectedKeys
            } else {
                !spec.isCameraSetting || options.stripCameraSettings
            }
            if (!targeted) continue
            if (!after.rawTags[spec.tag].isNullOrBlank()) {
                remaining++
            }
        }
        return remaining
    }

    private fun formatTagValue(spec: ExifTagSpec, raw: String): String {
        return when (spec.tag) {
            ExifInterface.TAG_DATETIME,
            ExifInterface.TAG_DATETIME_ORIGINAL,
            ExifInterface.TAG_DATETIME_DIGITIZED,
            -> MetadataFormatters.formatExifDateTime(raw)

            ExifInterface.TAG_MAKER_NOTE -> "Binary (${raw.length} chars)"
            ExifInterface.TAG_XMP -> "XMP XML (${raw.length} chars)"
            ExifInterface.TAG_F_NUMBER -> "f/$raw"
            ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY -> "ISO $raw"
            else -> raw.trim().take(80)
        }
    }

    private fun orientationLabel(orientation: Int): String = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> "Rotated 90°"
        ExifInterface.ORIENTATION_ROTATE_180 -> "Rotated 180°"
        ExifInterface.ORIENTATION_ROTATE_270 -> "Rotated 270°"
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> "Flipped Horizontal"
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> "Flipped Vertical"
        else -> "Normal"
    }
}
