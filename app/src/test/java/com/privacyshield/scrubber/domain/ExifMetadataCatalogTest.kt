package com.privacyshield.scrubber.domain

import androidx.exifinterface.media.ExifInterface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExifMetadataCatalogTest {

    @Test
    fun computeDiffs_marksGpsDeviceAndTimestampsAsWiped() {
        val before = MetadataSnapshot(
            gpsLatLon = 37.7749 to -122.4194,
            gpsAltitudeMeters = 18.4,
            rawTags = mapOf(
                ExifInterface.TAG_MAKE to "Google",
                ExifInterface.TAG_MODEL to "Pixel 10 Pro",
                ExifInterface.TAG_DATETIME_ORIGINAL to "2026:12:29 11:30:00",
                ExifInterface.TAG_F_NUMBER to "1.7",
            ),
            orientation = ExifInterface.ORIENTATION_ROTATE_90,
        )
        val after = MetadataSnapshot(
            gpsLatLon = null,
            gpsAltitudeMeters = null,
            rawTags = emptyMap(),
            orientation = ExifInterface.ORIENTATION_ROTATE_90,
        )
        val options = ScrubOptions(preserveOrientation = true, stripCameraSettings = true)

        val diffs = ExifMetadataCatalog.computeDiffs(before, after, options)

        val gpsDiff = diffs.first { it.tagKey == ExifMetadataCatalog.SYNTHETIC_GPS_COORDS_KEY }
        assertEquals(DiffFieldStatus.WIPED, gpsDiff.status)
        assertEquals("37.77490° N, 122.41940° W", gpsDiff.beforeValue)
        assertEquals(PrivacyRiskLevel.HIGH, gpsDiff.riskLevel)

        val modelDiff = diffs.first { it.tagKey == ExifInterface.TAG_MODEL }
        assertEquals(DiffFieldStatus.WIPED, modelDiff.status)
        assertEquals("Pixel 10 Pro", modelDiff.beforeValue)

        val dateDiff = diffs.first { it.tagKey == ExifInterface.TAG_DATETIME_ORIGINAL }
        assertEquals(DiffFieldStatus.WIPED, dateDiff.status)
        assertEquals("2026-12-29 11:30:00", dateDiff.beforeValue)

        val orientationDiff = diffs.first { it.tagKey == ExifMetadataCatalog.ORIENTATION_KEY }
        assertEquals(DiffFieldStatus.PRESERVED, orientationDiff.status)
        assertEquals("Rotated 90°", orientationDiff.afterValue)

        assertEquals(0, ExifMetadataCatalog.countRemainingSensitiveTags(after, options))
    }

    @Test
    fun computeDiffs_respectsKeepCameraSettingsOption() {
        val before = MetadataSnapshot(
            rawTags = mapOf(
                ExifInterface.TAG_MAKE to "Samsung",
                ExifInterface.TAG_F_NUMBER to "2.0",
            ),
        )
        val after = MetadataSnapshot(
            rawTags = mapOf(
                ExifInterface.TAG_F_NUMBER to "2.0",
            ),
        )
        val options = ScrubOptions(preserveOrientation = true, stripCameraSettings = false)

        val diffs = ExifMetadataCatalog.computeDiffs(before, after, options)
        val fNumberDiff = diffs.first { it.tagKey == ExifInterface.TAG_F_NUMBER }
        assertEquals(DiffFieldStatus.PRESERVED, fNumberDiff.status)
        assertEquals("f/2.0", fNumberDiff.afterValue)
        assertEquals(0, ExifMetadataCatalog.countRemainingSensitiveTags(after, options))
    }

    @Test
    fun computeDiffs_detectsRetainedSensitiveTags() {
        val before = MetadataSnapshot(gpsLatLon = 40.7128 to -74.0060)
        val after = MetadataSnapshot(gpsLatLon = 40.7128 to -74.0060)
        val options = ScrubOptions()

        val diffs = ExifMetadataCatalog.computeDiffs(before, after, options)
        assertEquals(DiffFieldStatus.RETAINED, diffs.first().status)
        assertEquals(1, ExifMetadataCatalog.countRemainingSensitiveTags(after, options))
    }

    @Test
    fun tagsToStrip_alwaysIncludesGpsAndSensitiveDeviceTags() {
        val tags = ExifMetadataCatalog.tagsToStrip(
            ScrubOptions(preserveOrientation = true, stripCameraSettings = false),
        )
        assertTrue(ExifInterface.TAG_GPS_LATITUDE in tags)
        assertTrue(ExifInterface.TAG_GPS_LONGITUDE in tags)
        assertTrue(ExifInterface.TAG_MODEL in tags)
        assertTrue(ExifInterface.TAG_DATETIME_ORIGINAL in tags)
        assertTrue(ExifInterface.TAG_ORIENTATION !in tags)
        assertTrue(ExifInterface.TAG_F_NUMBER !in tags)
    }

    @Test
    fun computeInspectionDiffs_doesNotMarkTagsAsWiped() {
        val before = MetadataSnapshot(
            gpsLatLon = 32.0853 to 34.7818,
            rawTags = mapOf(
                ExifInterface.TAG_MAKE to "Google",
                ExifInterface.TAG_F_NUMBER to "1.8",
            ),
            orientation = ExifInterface.ORIENTATION_ROTATE_90,
        )
        val options = ScrubOptions(preserveOrientation = true, stripCameraSettings = false)

        val diffs = ExifMetadataCatalog.computeInspectionDiffs(before, options)

        assertTrue(diffs.none { it.status == DiffFieldStatus.WIPED })
        val gpsDiff = diffs.first { it.tagKey == ExifMetadataCatalog.SYNTHETIC_GPS_COORDS_KEY }
        assertEquals(DiffFieldStatus.DETECTED, gpsDiff.status)
        assertEquals(gpsDiff.beforeValue, gpsDiff.afterValue)

        val makeDiff = diffs.first { it.tagKey == ExifInterface.TAG_MAKE }
        assertEquals(DiffFieldStatus.DETECTED, makeDiff.status)

        val fNumberDiff = diffs.first { it.tagKey == ExifInterface.TAG_F_NUMBER }
        assertEquals(DiffFieldStatus.PRESERVED, fNumberDiff.status)

        val orientationDiff = diffs.first { it.tagKey == ExifMetadataCatalog.ORIENTATION_KEY }
        assertEquals(DiffFieldStatus.PRESERVED, orientationDiff.status)
    }

    @Test
    fun selectiveWipe_stripsOnlyChosenKeysAndMarksOthersPreserved() {
        val before = MetadataSnapshot(
            gpsLatLon = 32.0853 to 34.7818,
            rawTags = mapOf(
                ExifInterface.TAG_MAKE to "Samsung",
                ExifInterface.TAG_MODEL to "SM-S921B",
            ),
        )
        val selectedKeys = setOf(ExifMetadataCatalog.SYNTHETIC_GPS_COORDS_KEY)
        val options = ScrubOptions()

        val tags = ExifMetadataCatalog.tagsToStrip(options, selectedKeys)
        assertTrue(ExifInterface.TAG_GPS_LATITUDE in tags)
        assertTrue(ExifInterface.TAG_MAKE !in tags)
        assertTrue(ExifInterface.TAG_MODEL !in tags)

        val after = MetadataSnapshot(
            gpsLatLon = null,
            rawTags = mapOf(
                ExifInterface.TAG_MAKE to "Samsung",
                ExifInterface.TAG_MODEL to "SM-S921B",
            ),
        )
        val diffs = ExifMetadataCatalog.computeDiffs(before, after, options, selectedKeys)
        val gpsDiff = diffs.first { it.tagKey == ExifMetadataCatalog.SYNTHETIC_GPS_COORDS_KEY }
        val makeDiff = diffs.first { it.tagKey == ExifInterface.TAG_MAKE }

        assertEquals(DiffFieldStatus.WIPED, gpsDiff.status)
        assertEquals(DiffFieldStatus.PRESERVED, makeDiff.status)
        assertEquals(0, ExifMetadataCatalog.countRemainingSensitiveTags(after, options, selectedKeys))
    }
}
