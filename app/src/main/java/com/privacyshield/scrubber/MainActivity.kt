package com.privacyshield.scrubber

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.privacyshield.scrubber.ui.PrivacyScrubberScreen
import com.privacyshield.scrubber.ui.ScrubberViewModel
import com.privacyshield.scrubber.ui.theme.PrivacyScrubberTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ScrubberViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingShareIntent(intent)

        setContent {
            PrivacyScrubberTheme {
                PrivacyScrubberScreen(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun handleIncomingShareIntent(intent: Intent?) {
        if (intent == null) return
        val incomingUris = when (intent.action) {
            Intent.ACTION_SEND -> {
                extractSingleUri(intent)?.let { listOf(it) }.orEmpty()
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                extractMultipleUris(intent)
            }
            else -> emptyList()
        }
        if (incomingUris.isNotEmpty()) {
            viewModel.onPhotosSelected(incomingUris, collapsePicker = true)
        }
    }

    @Suppress("DEPRECATION")
    private fun extractSingleUri(intent: Intent): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
    }

    @Suppress("DEPRECATION")
    private fun extractMultipleUris(intent: Intent): List<Uri> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        } else {
            intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
        }
    }
}
