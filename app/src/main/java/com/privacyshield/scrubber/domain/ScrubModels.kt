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
    DETECTED,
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
    NOT_WIPED("Inspect Only"),
    LOSSLESS_EXIF("Lossless EXIF Strip"),
    CLEAN_REENCODE("Clean JPEG Re-encode"),
}

data class ScrubbedPhotoResult(
    val id: String,
    val sourceUri: Uri,
    val cleanFileUri: Uri?,
    val cleanFilePath: String?,
    val displayName: String,
    val mimeType: String,
    val beforeSizeBytes: Long,
    val afterSizeBytes: Long,
    val scrubMethod: ScrubMethod,
    val diffs: List<MetadataFieldDiff>,
    val verifiedRemainingSensitiveTags: Int,
    val isWiped: Boolean = false,
    val selectedKeysToWipe: Set<String> = emptySet(),
) {
    val previewUri: Uri
        get() = cleanFileUri ?: sourceUri

    val wipedCount: Int
        get() = diffs.count { it.status == DiffFieldStatus.WIPED }

    val keptCount: Int
        get() = diffs.count { it.status == DiffFieldStatus.PRESERVED }

    val pendingWipeCount: Int
        get() = diffs.count { it.status == DiffFieldStatus.DETECTED }

    val selectedWipeCount: Int
        get() = diffs.count { it.tagKey in selectedKeysToWipe }

    val allTagKeys: Set<String>
        get() = diffs.map { it.tagKey }.toSet()

    val sensitiveTagCount: Int
        get() = if (isWiped) wipedCount else pendingWipeCount

    val hadGpsLocation: Boolean
        get() = diffs.any {
            it.category == MetadataCategory.LOCATION &&
                (it.status == DiffFieldStatus.WIPED || it.status == DiffFieldStatus.DETECTED)
        }

    val hadDeviceInfo: Boolean
        get() = diffs.any {
            it.category == MetadataCategory.DEVICE &&
                (it.status == DiffFieldStatus.WIPED || it.status == DiffFieldStatus.DETECTED)
        }

    val hadTimestamps: Boolean
        get() = diffs.any {
            it.category == MetadataCategory.TIMESTAMP &&
                (it.status == DiffFieldStatus.WIPED || it.status == DiffFieldStatus.DETECTED)
        }

    val highestDetectedRisk: PrivacyRiskLevel
        get() = when {
            diffs.any {
                (it.status == DiffFieldStatus.WIPED || it.status == DiffFieldStatus.DETECTED) &&
                    it.riskLevel == PrivacyRiskLevel.HIGH
            } -> PrivacyRiskLevel.HIGH
            diffs.any {
                (it.status == DiffFieldStatus.WIPED || it.status == DiffFieldStatus.DETECTED) &&
                    it.riskLevel == PrivacyRiskLevel.MEDIUM
            } -> PrivacyRiskLevel.MEDIUM
            diffs.any {
                (it.status == DiffFieldStatus.WIPED || it.status == DiffFieldStatus.DETECTED) &&
                    it.riskLevel == PrivacyRiskLevel.LOW
            } -> PrivacyRiskLevel.LOW
            else -> PrivacyRiskLevel.CLEAN
        }

    val isVerifiedClean: Boolean
        get() = isWiped && verifiedRemainingSensitiveTags == 0
}
