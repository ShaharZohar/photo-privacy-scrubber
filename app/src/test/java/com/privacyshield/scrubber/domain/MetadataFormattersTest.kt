package com.privacyshield.scrubber.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MetadataFormattersTest {

    @Test
    fun formatCoordinates_formatsNorthWestAndSouthEast() {
        assertEquals(
            "37.77490° N, 122.41940° W",
            MetadataFormatters.formatCoordinates(37.77490, -122.41940),
        )
        assertEquals(
            "33.86882° S, 151.20929° E",
            MetadataFormatters.formatCoordinates(-33.86882, 151.20929),
        )
    }

    @Test
    fun formatFileSize_handlesZeroNegativeAndUnits() {
        assertEquals("0 B", MetadataFormatters.formatFileSize(-100))
        assertEquals("0 B", MetadataFormatters.formatFileSize(0))
        assertEquals("512 B", MetadataFormatters.formatFileSize(512))
        assertEquals("1.5 KB", MetadataFormatters.formatFileSize(1536))
        assertEquals("2.5 MB", MetadataFormatters.formatFileSize(2_621_440))
        assertEquals("1.0 GB", MetadataFormatters.formatFileSize(1_073_741_824))
    }

    @Test
    fun formatExifDateTime_convertsStandardExifAndPreservesUnknown() {
        assertEquals(
            "2026-12-29 14:30:05",
            MetadataFormatters.formatExifDateTime("2026:12:29 14:30:05"),
        )
        assertEquals(
            "2026-12-29",
            MetadataFormatters.formatExifDateTime(" 2026-12-29 "),
        )
    }
}
