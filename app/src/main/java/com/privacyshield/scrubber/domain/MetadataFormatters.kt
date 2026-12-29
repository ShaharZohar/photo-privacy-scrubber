package com.privacyshield.scrubber.domain

import java.util.Locale
import kotlin.math.abs

object MetadataFormatters {

    private val exifDateRegex = Regex("""^(\d{4}):(\d{2}):(\d{2}) (\d{2}:\d{2}:\d{2})$""")

    fun formatCoordinates(lat: Double, lon: Double): String {
        val latDir = if (lat >= 0.0) "N" else "S"
        val lonDir = if (lon >= 0.0) "E" else "W"
        return String.format(
            Locale.US,
            "%.5f° %s, %.5f° %s",
            abs(lat),
            latDir,
            abs(lon),
            lonDir,
        )
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        return when {
            bytes < 1_024L -> "$bytes B"
            bytes < 1_048_576L -> String.format(Locale.US, "%.1f KB", bytes / 1_024.0)
            bytes < 1_073_741_824L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
            else -> String.format(Locale.US, "%.1f GB", bytes / 1_073_741_824.0)
        }
    }

    fun formatExifDateTime(raw: String): String {
        val trimmed = raw.trim()
        val match = exifDateRegex.matchEntire(trimmed) ?: return trimmed
        val (year, month, day, time) = match.destructured
        return "$year-$month-$day $time"
    }
}
