package com.privacyshield.scrubber.ui.picker

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Build
import android.os.ext.SdkExtensions
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.widget.photopicker.EmbeddedPhotoPickerClient
import android.widget.photopicker.EmbeddedPhotoPickerFeatureInfo
import android.widget.photopicker.EmbeddedPhotoPickerProviderFactory
import android.widget.photopicker.EmbeddedPhotoPickerSession
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresExtension
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import com.privacyshield.scrubber.data.DirectoryGalleryRepository
import com.privacyshield.scrubber.data.DirectoryListing
import com.privacyshield.scrubber.data.DirectoryNavigationState

object EmbeddedPickerSupport {
    const val MAX_BATCH_SELECTION = 10

    fun isSupported(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            SdkExtensions.getExtensionVersion(Build.VERSION_CODES.UPSIDE_DOWN_CAKE) >= 15
    }
}

private enum class GalleryBrowseMode(val label: String) {
    GALLERY("Gallery"),
    FOLDERS("Folders"),
}

/**
 * Zero-permission photo selection surface with two modes:
 * 1. Native Embedded Photo Picker (expanded for smooth scrolling & Albums tab) or System Picker fallback.
 * 2. Zero-permission Directory Browser (SAF OpenDocumentTree) allowing users to move between folders
 *    and scroll smoothly through images inside the gallery box.
 */
@Composable
fun ZeroPermissionPhotoPickerPanel(
    selectedUris: Set<Uri>,
    onUrisGranted: (List<Uri>) -> Unit,
    onUrisRevoked: (List<Uri>) -> Unit,
    onSelectionComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val supportsEmbedded = remember { EmbeddedPickerSupport.isSupported() }
    var embeddedFailed by remember { mutableStateOf(false) }
    var browseMode by remember { mutableStateOf(GalleryBrowseMode.GALLERY) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            GalleryModeHeader(
                mode = browseMode,
                onModeChange = { browseMode = it },
            )

            when (browseMode) {
                GalleryBrowseMode.GALLERY -> {
                    if (supportsEmbedded && !embeddedFailed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        EmbeddedPhotoPickerBody(
                            onUrisGranted = onUrisGranted,
                            onUrisRevoked = onUrisRevoked,
                            onSelectionComplete = onSelectionComplete,
                            onUnavailable = { embeddedFailed = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    } else {
                        FallbackSystemPhotoPickerBody(
                            onUrisGranted = { uris ->
                                if (uris.isNotEmpty()) {
                                    onUrisGranted(uris)
                                    onSelectionComplete()
                                }
                            },
                            onSwitchToFolders = { browseMode = GalleryBrowseMode.FOLDERS },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }
                }

                GalleryBrowseMode.FOLDERS -> {
                    FolderDirectoryGalleryBody(
                        selectedUris = selectedUris,
                        onToggleImage = { uri ->
                            if (uri in selectedUris) {
                                onUrisRevoked(listOf(uri))
                            } else if (selectedUris.size < EmbeddedPickerSupport.MAX_BATCH_SELECTION) {
                                onUrisGranted(listOf(uri))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun GalleryModeHeader(
    mode: GalleryBrowseMode,
    onModeChange: (GalleryBrowseMode) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (mode == GalleryBrowseMode.GALLERY) {
                    Icons.Rounded.PhotoLibrary
                } else {
                    Icons.Rounded.FolderOpen
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (mode == GalleryBrowseMode.GALLERY) "Photo Picker" else "Folders",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                GalleryBrowseMode.entries.forEach { tab ->
                    val isSelected = tab == mode
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.Transparent
                        },
                        modifier = Modifier.clickable { onModeChange(tab) },
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("ClickableViewAccessibility")
@RequiresExtension(extension = Build.VERSION_CODES.UPSIDE_DOWN_CAKE, version = 15)
@Composable
private fun EmbeddedPhotoPickerBody(
    onUrisGranted: (List<Uri>) -> Unit,
    onUrisRevoked: (List<Uri>) -> Unit,
    onSelectionComplete: () -> Unit,
    onUnavailable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val accentColor = MaterialTheme.colorScheme.primary.toArgb().toLong()
    val currentOnGranted by rememberUpdatedState(onUrisGranted)
    val currentOnRevoked by rememberUpdatedState(onUrisRevoked)
    val currentOnComplete by rememberUpdatedState(onSelectionComplete)
    val currentOnUnavailable by rememberUpdatedState(onUnavailable)

    val featureInfo = remember(accentColor) {
        EmbeddedPhotoPickerFeatureInfo.Builder()
            .setMimeTypes(listOf("image/*"))
            .setMaxSelectionLimit(EmbeddedPickerSupport.MAX_BATCH_SELECTION)
            .setOrderedSelection(true)
            .setAccentColor(accentColor)
            .build()
    }

    var activeSession by remember { mutableStateOf<EmbeddedPhotoPickerSession?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            activeSession?.close()
            activeSession = null
        }
    }

    Box(
        modifier = modifier
            .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
            .clip(RoundedCornerShape(18.dp)),
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { viewContext ->
                SurfaceView(viewContext).apply {
                    setZOrderMediaOverlay(true)
                    // Prevent parent Compose containers from intercepting vertical scroll gestures
                    setOnTouchListener { view, event ->
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                                view.parent?.requestDisallowInterceptTouchEvent(true)
                            }
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                view.parent?.requestDisallowInterceptTouchEvent(false)
                            }
                        }
                        false
                    }
                    holder.addCallback(
                        object : SurfaceHolder.Callback {
                            override fun surfaceCreated(holder: SurfaceHolder) {
                                val token = hostToken
                                val displayId = display?.displayId ?: return
                                if (token == null || width <= 0 || height <= 0) return

                                try {
                                    val provider = EmbeddedPhotoPickerProviderFactory.create(context)
                                    val client = object : EmbeddedPhotoPickerClient {
                                        override fun onSessionOpened(session: EmbeddedPhotoPickerSession) {
                                            activeSession = session
                                            setChildSurfacePackage(session.surfacePackage)
                                            // Expand picker so scrolling and Albums tab work smoothly inside the box
                                            session.notifyPhotoPickerExpanded(true)
                                        }

                                        override fun onSessionError(throwable: Throwable) {
                                            currentOnUnavailable()
                                        }

                                        override fun onUriPermissionGranted(uris: List<Uri>) {
                                            currentOnGranted(uris)
                                        }

                                        override fun onUriPermissionRevoked(uris: List<Uri>) {
                                            currentOnRevoked(uris)
                                        }

                                        override fun onSelectionComplete() {
                                            currentOnComplete()
                                        }
                                    }
                                    provider.openSession(
                                        token,
                                        displayId,
                                        width,
                                        height,
                                        featureInfo,
                                        context.mainExecutor,
                                        client,
                                    )
                                } catch (_: Throwable) {
                                    currentOnUnavailable()
                                }
                            }

                            override fun surfaceChanged(
                                holder: SurfaceHolder,
                                format: Int,
                                width: Int,
                                height: Int,
                            ) {
                                activeSession?.notifyResized(width, height)
                            }

                            override fun surfaceDestroyed(holder: SurfaceHolder) {
                                activeSession?.close()
                                activeSession = null
                            }
                        },
                    )
                }
            },
        )
    }
}

@Composable
private fun FolderDirectoryGalleryBody(
    selectedUris: Set<Uri>,
    onToggleImage: (Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val repository = remember(context) { DirectoryGalleryRepository(context) }

    var rootTreeUri by remember { mutableStateOf<Uri?>(null) }
    var navState by remember { mutableStateOf(DirectoryNavigationState()) }
    var listing by remember { mutableStateOf(DirectoryListing()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val gridState = rememberLazyGridState()

    val openTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            rootTreeUri = uri
            val root = repository.resolveRootBreadcrumb(uri)
            navState = DirectoryNavigationState().openRoot(root.documentId, root.name)
            errorMessage = null
        }
    }

    val currentDocId = navState.current?.documentId
    LaunchedEffect(rootTreeUri, currentDocId) {
        val tree = rootTreeUri ?: return@LaunchedEffect
        val docId = currentDocId ?: return@LaunchedEffect
        isLoading = true
        errorMessage = null
        runCatching {
            repository.listDirectory(tree, docId)
        }.onSuccess { result ->
            listing = result
            gridState.scrollToItem(0)
        }.onFailure { throwable ->
            listing = DirectoryListing()
            errorMessage = throwable.message ?: "Unable to read directory."
        }
        isLoading = false
    }

    if (rootTreeUri == null) {
        Column(
            modifier = modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(60.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Browse Directories",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Pick any folder (DCIM, Pictures, Downloads, etc.) to move between directories and inspect photos without granting full gallery permissions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = { openTreeLauncher.launch(null) },
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Choose Folder")
            }
        }
        return
    }

    Column(
        modifier = modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Directory navigation bar: Up button + Breadcrumbs + Change Root button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (navState.canGoUp) {
                IconButton(
                    onClick = { navState = navState.navigateUp() },
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Up one directory",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            LazyRow(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                itemsIndexed(navState.stack) { index, crumb ->
                    if (index > 0) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    val isCurrent = index == navState.stack.lastIndex
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        },
                        modifier = Modifier.clickable {
                            navState = navState.navigateToIndex(index)
                        },
                    ) {
                        Text(
                            text = crumb.name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            TextButton(
                onClick = { openTreeLauncher.launch(rootTreeUri) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "Change",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // Subdirectories strip
        if (listing.folders.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(listing.folders, key = { it.documentId }) { folder ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.clickable {
                            navState = navState.enterDirectory(folder)
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Image grid with visible vertical scrollbar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(bottom = 6.dp),
        ) {
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                }
                errorMessage != null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                listing.images.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (listing.folders.isNotEmpty()) {
                                "No images in this folder. Open a subfolder above."
                            } else {
                                "No images found in this directory."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                else -> {
                    val thumbColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        state = gridState,
                        contentPadding = PaddingValues(end = 10.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalGridScrollbar(
                                state = gridState,
                                thumbColor = thumbColor,
                                trackColor = trackColor,
                            ),
                    ) {
                        items(listing.images, key = { it.documentId }) { image ->
                            val isSelected = image.uri in selectedUris
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                ),
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clickable { onToggleImage(image.uri) },
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    AsyncImage(
                                        model = image.uri,
                                        contentDescription = image.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                                ),
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surface),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.verticalGridScrollbar(
    state: LazyGridState,
    thumbColor: Color,
    trackColor: Color,
    width: Dp = 4.dp,
): Modifier = drawWithContent {
    drawContent()

    val layoutInfo = state.layoutInfo
    val totalItems = layoutInfo.totalItemsCount
    val visibleItems = layoutInfo.visibleItemsInfo.size
    if (totalItems <= 0 || visibleItems <= 0 || totalItems <= visibleItems) return@drawWithContent

    val scrollbarWidthPx = width.toPx()
    val xOffset = size.width - scrollbarWidthPx - 2.dp.toPx()
    val trackHeight = size.height

    drawRoundRect(
        color = trackColor,
        topLeft = Offset(xOffset, 0f),
        size = Size(scrollbarWidthPx, trackHeight),
        cornerRadius = CornerRadius(scrollbarWidthPx / 2f),
    )

    val proportionVisible = (visibleItems.toFloat() / totalItems.toFloat()).coerceIn(0.12f, 1f)
    val thumbHeight = (trackHeight * proportionVisible).coerceAtLeast(28.dp.toPx())
    val maxFirstIndex = (totalItems - visibleItems).coerceAtLeast(1)
    val scrollFraction = (state.firstVisibleItemIndex.toFloat() / maxFirstIndex.toFloat()).coerceIn(0f, 1f)
    val thumbOffsetY = (trackHeight - thumbHeight) * scrollFraction

    drawRoundRect(
        color = thumbColor,
        topLeft = Offset(xOffset, thumbOffsetY),
        size = Size(scrollbarWidthPx, thumbHeight),
        cornerRadius = CornerRadius(scrollbarWidthPx / 2f),
    )
}

@Composable
private fun FallbackSystemPhotoPickerBody(
    onUrisGranted: (List<Uri>) -> Unit,
    onSwitchToFolders: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val multiPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(
            maxItems = EmbeddedPickerSupport.MAX_BATCH_SELECTION,
        ),
    ) { uris ->
        if (uris.isNotEmpty()) {
            onUrisGranted(uris)
        }
    }

    val singlePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onUrisGranted(listOf(uri))
        }
    }

    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(64.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(32.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Select Photos to Inspect",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Uses Android's zero-permission Photo Picker. Photos are inspected first and only wiped when you choose Wipe Data.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = {
                    singlePickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Text("Pick Photo")
            }

            Button(
                onClick = {
                    multiPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            ) {
                Text("Pick Batch")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onSwitchToFolders,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.FolderOpen,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Browse Directories")
        }
    }
}
