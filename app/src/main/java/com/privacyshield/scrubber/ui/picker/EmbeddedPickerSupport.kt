package com.privacyshield.scrubber.ui.picker

import android.net.Uri
import android.os.Build
import android.os.ext.SdkExtensions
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

object EmbeddedPickerSupport {
    const val MAX_BATCH_SELECTION = 10

    fun isSupported(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            SdkExtensions.getExtensionVersion(Build.VERSION_CODES.UPSIDE_DOWN_CAKE) >= 15
    }
}

/**
 * Zero-permission photo selection surface.
 * Uses Android's native Embedded Photo Picker (EmbeddedPhotoPickerProvider) on Android 14+
 * with SDK Extensions 15+, and gracefully falls back to the zero-permission System Photo Picker
 * contract on older Android versions or if the embedded service is unavailable.
 */
@Composable
fun ZeroPermissionPhotoPickerPanel(
    onUrisGranted: (List<Uri>) -> Unit,
    onUrisRevoked: (List<Uri>) -> Unit,
    onSelectionComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val supportsEmbedded = remember { EmbeddedPickerSupport.isSupported() }
    var embeddedFailed by remember { mutableStateOf(false) }

    if (supportsEmbedded && !embeddedFailed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        EmbeddedPhotoPickerHost(
            onUrisGranted = onUrisGranted,
            onUrisRevoked = onUrisRevoked,
            onSelectionComplete = onSelectionComplete,
            onUnavailable = { embeddedFailed = true },
            modifier = modifier,
        )
    } else {
        FallbackSystemPhotoPickerCard(
            onUrisGranted = { uris ->
                if (uris.isNotEmpty()) {
                    onUrisGranted(uris)
                    onSelectionComplete()
                }
            },
            modifier = modifier,
        )
    }
}

@RequiresExtension(extension = Build.VERSION_CODES.UPSIDE_DOWN_CAKE, version = 15)
@Composable
private fun EmbeddedPhotoPickerHost(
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

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Embedded Photo Picker",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "No gallery access",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
                    .clip(RoundedCornerShape(18.dp)),
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { viewContext ->
                        SurfaceView(viewContext).apply {
                            setZOrderOnTop(true)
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
    }
}

@Composable
private fun FallbackSystemPhotoPickerCard(
    onUrisGranted: (List<Uri>) -> Unit,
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

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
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
                text = "Select Photos to Scrub",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Uses Android's zero-permission Photo Picker. Only the exact photos you pick are read and stripped on-device.",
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
        }
    }
}
