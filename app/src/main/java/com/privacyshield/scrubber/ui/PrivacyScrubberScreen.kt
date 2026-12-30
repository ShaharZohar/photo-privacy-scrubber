package com.privacyshield.scrubber.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.privacyshield.scrubber.data.PrivacyShareHelper
import com.privacyshield.scrubber.domain.ScrubOptions
import com.privacyshield.scrubber.domain.ScrubbedPhotoResult
import com.privacyshield.scrubber.ui.components.VisualDiffSection
import com.privacyshield.scrubber.ui.picker.ZeroPermissionPhotoPickerPanel
import com.privacyshield.scrubber.ui.theme.ShieldEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScrubberScreen(
    viewModel: ScrubberViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.dismissError()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "PrivacyScrub",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "0 Permissions • 100% Offline",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
                actions = {
                    if (uiState.results.isNotEmpty()) {
                        IconButton(onClick = { viewModel.clearSession() }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear scrubbed session",
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (!uiState.isPickerVisible && uiState.activeResult != null) {
                ShareBottomBar(
                    results = uiState.results,
                    activeResult = uiState.activeResult!!,
                    onPickMore = { viewModel.togglePickerVisibility(true) },
                    onWipeSelected = { viewModel.wipeSelectedActivePhoto() },
                    onWipeAllActive = { viewModel.wipeActivePhoto() },
                    onWipeAllPending = { viewModel.wipeAllPendingPhotos() },
                    onShareActive = {
                        PrivacyShareHelper.shareSingle(context, uiState.activeResult!!)
                    },
                    onShareAll = {
                        PrivacyShareHelper.shareBatch(context, uiState.results)
                    },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (uiState.isPickerVisible) {
                PickerStageContent(
                    uiState = uiState,
                    onUrisGranted = { uris -> viewModel.onPhotosSelected(uris) },
                    onUrisRevoked = { uris -> viewModel.onPhotosRevoked(uris) },
                    onSelectionComplete = { viewModel.onSelectionComplete() },
                    onInspectDiff = { viewModel.togglePickerVisibility(false) },
                )
            } else {
                DiffStageContent(
                    uiState = uiState,
                    onSelectPhoto = { viewModel.selectPhotoAt(it) },
                    onOptionsChanged = { viewModel.updateOptions(it) },
                    onToggleField = { viewModel.toggleFieldSelection(it) },
                    onToggleCategory = { viewModel.toggleCategorySelection(it) },
                    onSelectAllFields = { viewModel.selectAllFieldsToWipe() },
                    onClearFieldSelection = { viewModel.clearFieldSelection() },
                )
            }

            if (uiState.isScrubbing) {
                ScrubbingOverlay(
                    count = uiState.scrubbingCount,
                    operationLabel = uiState.operationLabel,
                )
            }
        }
    }
}

@Composable
private fun PickerStageContent(
    uiState: ScrubberUiState,
    onUrisGranted: (List<android.net.Uri>) -> Unit,
    onUrisRevoked: (List<android.net.Uri>) -> Unit,
    onSelectionComplete: () -> Unit,
    onInspectDiff: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Privacy shield intro strip
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Pick photos to inspect GPS coordinates, timestamps, and camera/device EXIF. Metadata is only cleared when you choose Wipe Data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // If photos have already been selected & scrubbed via Embedded Picker, show instant Visual Diff CTA
        if (uiState.results.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onInspectDiff),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val summaryLine = if (uiState.unwipedPhotoCount > 0) {
                            "${uiState.results.size} photo${if (uiState.results.size == 1) "" else "s"} ready to inspect (${uiState.totalPendingWipeFields} tags found)"
                        } else {
                            "${uiState.results.size} photo${if (uiState.results.size == 1) "" else "s"} wiped (${uiState.totalWipedFields} tags cleared)"
                        }
                        Text(
                            text = summaryLine,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = if (uiState.unwipedPhotoCount > 0) {
                                "Tap to inspect metadata and choose Wipe Data"
                            } else {
                                "Tap to inspect Before & After Diff and Share"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = "Inspect diff",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        ZeroPermissionPhotoPickerPanel(
            selectedUris = uiState.results.map { it.sourceUri }.toSet(),
            onUrisGranted = onUrisGranted,
            onUrisRevoked = onUrisRevoked,
            onSelectionComplete = onSelectionComplete,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )
    }
}

@Composable
private fun DiffStageContent(
    uiState: ScrubberUiState,
    onSelectPhoto: (Int) -> Unit,
    onOptionsChanged: (ScrubOptions) -> Unit,
    onToggleField: (String) -> Unit,
    onToggleCategory: (com.privacyshield.scrubber.domain.MetadataCategory) -> Unit,
    onSelectAllFields: () -> Unit,
    onClearFieldSelection: () -> Unit,
) {
    val activeResult = uiState.activeResult ?: return

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (uiState.results.size > 1) {
            item {
                BatchPhotoStrip(
                    results = uiState.results,
                    selectedIndex = uiState.selectedIndex,
                    onSelect = onSelectPhoto,
                )
            }
        }

        item {
            CleanPhotoPreviewCard(result = activeResult)
        }

        item {
            VisualDiffSection(
                result = activeResult,
                onToggleField = onToggleField,
                onToggleCategory = onToggleCategory,
                onSelectAllFields = onSelectAllFields,
                onClearFieldSelection = onClearFieldSelection,
            )
        }

        item {
            ScrubOptionsCard(
                options = uiState.options,
                onOptionsChanged = onOptionsChanged,
            )
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun BatchPhotoStrip(
    results: List<ScrubbedPhotoResult>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        itemsIndexed(results, key = { _, item -> item.id }) { index, item ->
            val isSelected = index == selectedIndex
            Surface(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = Modifier
                    .size(72.dp)
                    .clickable { onSelect(index) },
            ) {
                Box {
                    AsyncImage(
                        model = item.previewUri,
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(
                        color = if (item.isWiped) ShieldEmerald else MaterialTheme.colorScheme.tertiary,
                        shape = RoundedCornerShape(topStart = 8.dp),
                        modifier = Modifier.align(Alignment.BottomEnd),
                    ) {
                        Text(
                            text = if (item.isWiped) "-${item.wipedCount}" else "${item.pendingWipeCount}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CleanPhotoPreviewCard(result: ScrubbedPhotoResult) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                model = result.previewUri,
                contentDescription = result.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(78.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (result.isWiped) {
                        "Clean ephemeral copy stored in app cache only. Original photo is untouched."
                    } else {
                        "Inspection mode — no data has been cleared yet. Tap Wipe Data below to strip metadata."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ScrubOptionsCard(
    options: ScrubOptions,
    onOptionsChanged: (ScrubOptions) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Scrubbing Rules",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Preserve orientation",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "Keeps portrait photos upright after EXIF removal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = options.preserveOrientation,
                    onCheckedChange = {
                        onOptionsChanged(options.copy(preserveOrientation = it))
                    },
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Strip camera exposure settings",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "Also wipe ISO, shutter speed, focal length, and aperture.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = options.stripCameraSettings,
                    onCheckedChange = {
                        onOptionsChanged(options.copy(stripCameraSettings = it))
                    },
                )
            }
        }
    }
}

@Composable
private fun ShareBottomBar(
    results: List<ScrubbedPhotoResult>,
    activeResult: ScrubbedPhotoResult,
    onPickMore: () -> Unit,
    onWipeSelected: () -> Unit,
    onWipeAllActive: () -> Unit,
    onWipeAllPending: () -> Unit,
    onShareActive: () -> Unit,
    onShareAll: () -> Unit,
) {
    val pendingCount = results.count { !it.isWiped }
    val wipedCount = results.count { it.isWiped }
    val selectedFieldCount = activeResult.selectedWipeCount
    val hasDiffs = activeResult.diffs.isNotEmpty()

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onPickMore,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Pick")
            }

            if (!activeResult.isWiped) {
                if (hasDiffs) {
                    OutlinedButton(
                        onClick = onWipeSelected,
                        enabled = selectedFieldCount > 0,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "Wipe ($selectedFieldCount)",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }

                Button(
                    onClick = if (pendingCount > 1) onWipeAllPending else onWipeAllActive,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (pendingCount > 1) "Wipe All ($pendingCount)" else "Wipe All",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            } else {
                Button(
                    onClick = if (wipedCount > 1) onShareAll else onShareActive,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (wipedCount > 1) {
                            "Share All ($wipedCount) Clean"
                        } else if (activeResult.isVerifiedClean) {
                            "Share Clean Photo"
                        } else {
                            "Share Photo"
                        },
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }

                if (activeResult.keptCount > 0) {
                    OutlinedButton(
                        onClick = onWipeAllActive,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "Wipe All",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                } else if (pendingCount > 0) {
                    OutlinedButton(
                        onClick = onWipeAllPending,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "Wipe ($pendingCount)",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScrubbingOverlay(
    count: Int,
    operationLabel: String,
) {
    Surface(
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "$operationLabel EXIF metadata for $count photo${if (count == 1) "" else "s"}…",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}
