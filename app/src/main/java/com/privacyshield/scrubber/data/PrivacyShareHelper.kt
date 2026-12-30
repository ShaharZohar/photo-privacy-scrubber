package com.privacyshield.scrubber.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import com.privacyshield.scrubber.domain.ScrubbedPhotoResult

object PrivacyShareHelper {

    fun shareSingle(context: Context, result: ScrubbedPhotoResult) {
        val cleanUri = result.cleanFileUri ?: return
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = result.mimeType
            putExtra(Intent.EXTRA_STREAM, cleanUri)
            clipData = ClipData.newRawUri(result.displayName, cleanUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Share clean photo")
        context.startActivity(chooser)
    }

    fun shareBatch(context: Context, results: List<ScrubbedPhotoResult>) {
        val wipedResults = results.filter { it.isWiped && it.cleanFileUri != null }
        if (wipedResults.isEmpty()) return
        if (wipedResults.size == 1) {
            shareSingle(context, wipedResults.first())
            return
        }

        val uris = ArrayList(wipedResults.mapNotNull { it.cleanFileUri })
        if (uris.isEmpty()) return
        val clip = ClipData.newRawUri("Clean photos", uris.first()).apply {
            uris.drop(1).forEach { addItem(ClipData.Item(it)) }
        }

        val sendIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Share ${wipedResults.size} clean photos")
        context.startActivity(chooser)
    }
}
