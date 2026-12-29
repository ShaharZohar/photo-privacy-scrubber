package com.privacyshield.scrubber.domain

import android.net.Uri

enum class MetadataCategory(val title: String) {
    LOCATION("Location & GPS"),
    DEVICE("Device & Camera"),
    TIMESTAMP("Date & Timestamps"),
    TECHNICAL("Camera Settings & Comments"),
}

enum class PrivacyRiskLevel(val label: String) {
    HIGH("High Risk"),
    MEDIUM("Medium Risk"),
    LOW("Low Risk"),
    CLEAN("Clean"),
}

enum class DiffFieldStatus {
    WIPED,
    PRESERVED,
    RETAINED,
}

data class MetadataFieldDiff(
    val tagKey: String,
    val label: String,
    val category: MetadataCategory,
    val riskLevel: PrivacyRiskLevel,
    val beforeValue: String,
    val afterValue: String?,
    val status: DiffFieldStatus,
)

data class ScrubOptions(
    val preserveOrientation: Boolean = true,
    val stripCameraSettings: Boolean = true,
)

enum class ScrubMethod(val label: String) {
    LOSSLESS_EXIF("Lossless EXIF Strip"),
    CLEAN_REENCODE("Clean JPEG Re-encode"),
}

data class ScrubbedPhotoResult(
    val id: String,
    val sourceUri: Uri,
    val cleanFileUri: Uri,
    val cleanFilePath: String,
    val displayName: String,
    val mimeType: String,
    val beforeSizeBytes: Long,
    val afterSizeBytes: Long,
    val scrubMethod: ScrubMethod,
    val diffs: List<MetadataFieldDiff>,
    val verifiedRemainingSensitiveTags: Int,
) {
    val wipedCount: Int
        get() = diffs.count { it.status == DiffFieldStatus.WIPED }

    val hadGpsLocation: Boolean
        get() = diffs.any {
            it.category == MetadataCategory.LOCATION && it.status == DiffFieldStatus.WIPED
        }

    val hadDeviceInfo: Boolean
        get() = diffs.any {
            it.category == MetadataCategory.DEVICE && it.status == DiffFieldStatus.WIPED
        }

    val hadTimestamps: Boolean
        get() = diffs.any {
            it.category == MetadataCategory.TIMESTAMP && it.status == DiffFieldStatus.WIPED
        }

    val highestDetectedRisk: PrivacyRiskLevel
        get() = when {
            diffs.any { it.status == DiffFieldStatus.WIPED && it.riskLevel == PrivacyRiskLevel.HIGH } ->
                PrivacyRiskLevel.HIGH
            diffs.any { it.status == DiffFieldStatus.WIPED && it.riskLevel == PrivacyRiskLevel.MEDIUM } ->
                PrivacyRiskLevel.MEDIUM
            diffs.any { it.status == DiffFieldStatus.WIPED && it.riskLevel == PrivacyRiskLevel.LOW } ->
                PrivacyRiskLevel.LOW
            else -> PrivacyRiskLevel.CLEAN
        }

    val isVerifiedClean: Boolean
        get() = verifiedRemainingSensitiveTags == 0
}
