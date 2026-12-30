package com.privacyshield.scrubber.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.privacyshield.scrubber.domain.DiffFieldStatus
import com.privacyshield.scrubber.domain.MetadataCategory
import com.privacyshield.scrubber.domain.MetadataFieldDiff
import com.privacyshield.scrubber.domain.MetadataFormatters
import com.privacyshield.scrubber.domain.PrivacyRiskLevel
import com.privacyshield.scrubber.domain.ScrubbedPhotoResult
import com.privacyshield.scrubber.ui.theme.RiskHighCoral
import com.privacyshield.scrubber.ui.theme.RiskLowSlate
import com.privacyshield.scrubber.ui.theme.RiskMediumAmber
import com.privacyshield.scrubber.ui.theme.ShieldEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VisualDiffSection(
    result: ScrubbedPhotoResult,
    onToggleField: (String) -> Unit = {},
    onToggleCategory: (MetadataCategory) -> Unit = {},
    onSelectAllFields: () -> Unit = {},
    onClearFieldSelection: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Verification Summary Banner
        VerificationSummaryBanner(result = result)

        // 2. Quick Wiped Category Badges
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (result.hadGpsLocation) {
                SummaryBadge(
                    icon = Icons.Rounded.LocationOff,
                    text = if (result.isWiped) "GPS Location Wiped" else "GPS Location Found",
                    containerColor = RiskHighCoral.copy(alpha = 0.14f),
                    contentColor = RiskHighCoral,
                )
            }
            if (result.hadDeviceInfo) {
                SummaryBadge(
                    icon = Icons.Rounded.PhoneAndroid,
                    text = if (result.isWiped) "Device Model Cleared" else "Device Model Found",
                    containerColor = RiskMediumAmber.copy(alpha = 0.14f),
                    contentColor = RiskMediumAmber,
                )
            }
            if (result.hadTimestamps) {
                SummaryBadge(
                    icon = Icons.Rounded.CalendarMonth,
                    text = if (result.isWiped) "Timestamps Removed" else "Timestamps Found",
                    containerColor = RiskMediumAmber.copy(alpha = 0.14f),
                    contentColor = RiskMediumAmber,
                )
            }
            SummaryBadge(
                icon = Icons.Rounded.Tune,
                text = result.scrubMethod.label,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            SummaryBadge(
                icon = Icons.Rounded.CheckCircle,
                text = if (result.isWiped) {
                    "${MetadataFormatters.formatFileSize(result.beforeSizeBytes)} → ${MetadataFormatters.formatFileSize(result.afterSizeBytes)}"
                } else {
                    MetadataFormatters.formatFileSize(result.beforeSizeBytes)
                },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // 3. Before & After Metadata Readout grouped by category
        if (result.diffs.isEmpty()) {
            AlreadyCleanCard(isWiped = result.isWiped)
        } else {
            // Selection header bar (before wiping) or Summary header (after wiping)
            MetadataSelectionHeader(
                result = result,
                onSelectAll = onSelectAllFields,
                onClearAll = onClearFieldSelection,
            )

            val grouped = result.diffs.groupBy { it.category }
            MetadataCategory.entries.forEach { category ->
                val categoryDiffs = grouped[category].orEmpty()
                if (categoryDiffs.isNotEmpty()) {
                    DiffCategoryCard(
                        category = category,
                        diffs = categoryDiffs,
                        isSelectable = !result.isWiped,
                        selectedKeys = result.selectedKeysToWipe,
                        onToggleCategory = { onToggleCategory(category) },
                        onToggleField = onToggleField,
                    )
                }
            }
        }
    }
}

@Composable
private fun VerificationSummaryBanner(result: ScrubbedPhotoResult) {
    val isClean = result.isVerifiedClean
    val isPending = !result.isWiped
    val bannerContainer = when {
        isClean -> MaterialTheme.colorScheme.primaryContainer
        isPending && result.pendingWipeCount == 0 -> MaterialTheme.colorScheme.secondaryContainer
        isPending -> RiskMediumAmber.copy(alpha = 0.18f)
        else -> MaterialTheme.colorScheme.errorContainer
    }
    val bannerContent = when {
        isClean -> MaterialTheme.colorScheme.onPrimaryContainer
        isPending && result.pendingWipeCount == 0 -> MaterialTheme.colorScheme.onSecondaryContainer
        isPending -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onErrorContainer
    }
    val iconTint = when {
        isPending && result.pendingWipeCount > 0 -> RiskMediumAmber
        else -> bannerContent
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bannerContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (isClean) Icons.Rounded.GppGood else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(30.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        isClean -> if (result.wipedCount > 0) {
                            val keptSuffix = if (result.keptCount > 0) " · ${result.keptCount} Kept" else ""
                            "${result.wipedCount} Tag${if (result.wipedCount == 1) "" else "s"} Wiped$keptSuffix"
                        } else {
                            "Verified Clean — No Leaks Found"
                        }
                        isPending -> if (result.diffs.isNotEmpty()) {
                            "${result.diffs.size} Metadata Tag${if (result.diffs.size == 1) "" else "s"} Found — ${result.selectedWipeCount} Selected"
                        } else {
                            "Inspecting — No EXIF Metadata Found"
                        }
                        else -> "${result.verifiedRemainingSensitiveTags} Tag(s) Could Not Be Removed"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = bannerContent,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when {
                        isClean -> "Verified by re-reading the output file. See wiped vs kept tags below."
                        isPending -> "Review current metadata below, choose which fields to wipe, or tap Wipe All."
                        else -> "Inspect the retained metadata entries below before sharing."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = bannerContent.copy(alpha = 0.85f),
                )
            }
        }
    }
}

@Composable
private fun MetadataSelectionHeader(
    result: ScrubbedPhotoResult,
    onSelectAll: () -> Unit,
    onClearAll: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = if (result.isWiped) {
                "Wipe Results (${result.wipedCount} wiped, ${result.keptCount} kept)"
            } else {
                "Current Metadata (${result.selectedWipeCount}/${result.diffs.size} selected)"
            },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )

        if (!result.isWiped) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = onSelectAll,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text("Select All", style = MaterialTheme.typography.labelMedium)
                }
                TextButton(
                    onClick = onClearAll,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text("None", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun AlreadyCleanCard(isWiped: Boolean) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = if (isWiped) "Before & After Visual Diff" else "Current Photo Metadata",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isWiped) {
                    "0 GPS coordinates, 0 timestamps, and 0 camera/device tags were present in this image. A verified clean copy is ready for the Share sheet."
                } else {
                    "No GPS coordinates, timestamps, or camera/device EXIF tags were found in this image. You can still tap Wipe All to generate a clean re-encoded copy."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DiffCategoryCard(
    category: MetadataCategory,
    diffs: List<MetadataFieldDiff>,
    isSelectable: Boolean,
    selectedKeys: Set<String>,
    onToggleCategory: () -> Unit,
    onToggleField: (String) -> Unit,
) {
    val allCategorySelected = diffs.all { it.tagKey in selectedKeys }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = categoryIcon(category),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = category.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (isSelectable) {
                    Checkbox(
                        checked = allCategorySelected,
                        onCheckedChange = { onToggleCategory() },
                        modifier = Modifier.size(32.dp),
                    )
                }
            }

            diffs.forEachIndexed { index, diff ->
                if (index > 0) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
                DiffRow(
                    diff = diff,
                    isSelectable = isSelectable,
                    isSelectedForWipe = diff.tagKey in selectedKeys,
                    onToggle = { onToggleField(diff.tagKey) },
                )
            }
        }
    }
}

@Composable
private fun DiffRow(
    diff: MetadataFieldDiff,
    isSelectable: Boolean,
    isSelectedForWipe: Boolean,
    onToggle: () -> Unit,
) {
    val riskColor = when (diff.riskLevel) {
        PrivacyRiskLevel.HIGH -> RiskHighCoral
        PrivacyRiskLevel.MEDIUM -> RiskMediumAmber
        PrivacyRiskLevel.LOW -> RiskLowSlate
        PrivacyRiskLevel.CLEAN -> ShieldEmerald
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isSelectable) {
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onToggle)
                        .padding(vertical = 2.dp)
                } else {
                    Modifier
                },
            ),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                if (isSelectable) {
                    Checkbox(
                        checked = isSelectedForWipe,
                        onCheckedChange = { onToggle() },
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(riskColor),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = diff.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                )
            }
            Text(
                text = diff.riskLevel.label,
                style = MaterialTheme.typography.labelSmall,
                color = riskColor,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            // BEFORE / CURRENT value
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (diff.status == DiffFieldStatus.WIPED) {
                    riskColor.copy(alpha = 0.12f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = diff.beforeValue,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        textDecoration = if (diff.status == DiffFieldStatus.WIPED) {
                            TextDecoration.LineThrough
                        } else {
                            TextDecoration.None
                        },
                    ),
                    color = if (diff.status == DiffFieldStatus.WIPED) {
                        riskColor
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "after scrub",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )

            // AFTER / PLANNED status badge
            val (afterLabel, afterBg, afterFg) = if (isSelectable) {
                if (isSelectedForWipe) {
                    Triple(
                        "WILL WIPE",
                        RiskHighCoral.copy(alpha = 0.16f),
                        RiskHighCoral,
                    )
                } else {
                    Triple(
                        "KEEP",
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                when (diff.status) {
                    DiffFieldStatus.DETECTED -> Triple(
                        "INTACT",
                        RiskMediumAmber.copy(alpha = 0.16f),
                        RiskMediumAmber,
                    )
                    DiffFieldStatus.WIPED -> Triple(
                        "WIPED",
                        ShieldEmerald.copy(alpha = 0.16f),
                        ShieldEmerald,
                    )
                    DiffFieldStatus.PRESERVED -> Triple(
                        "KEPT",
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DiffFieldStatus.RETAINED -> Triple(
                        diff.afterValue ?: "Retained",
                        RiskHighCoral.copy(alpha = 0.16f),
                        RiskHighCoral,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = afterBg,
            ) {
                Text(
                    text = afterLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = afterFg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun SummaryBadge(
    icon: ImageVector,
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
            )
        }
    }
}

private fun categoryIcon(category: MetadataCategory): ImageVector = when (category) {
    MetadataCategory.LOCATION -> Icons.Rounded.LocationOff
    MetadataCategory.DEVICE -> Icons.Rounded.PhoneAndroid
    MetadataCategory.TIMESTAMP -> Icons.Rounded.CalendarMonth
    MetadataCategory.TECHNICAL -> Icons.Rounded.CameraAlt
}
