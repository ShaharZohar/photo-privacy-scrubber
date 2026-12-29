package com.privacyshield.scrubber.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import com.privacyshield.scrubber.domain.ScrubbedPhotoResult

object PrivacyShareHelper {

    fun shareSingle(context: Context, result: ScrubbedPhotoResult) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = result.mimeType
            putExtra(Intent.EXTRA_STREAM, result.cleanFileUri)
            clipData = ClipData.newRawUri(result.displayName, result.cleanFileUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Share clean photo")
        context.startActivity(chooser)
    }

    fun shareBatch(context: Context, results: List<ScrubbedPhotoResult>) {
        if (results.isEmpty()) return
        if (results.size == 1) {
            shareSingle(context, results.first())
            return
        }

        val uris = ArrayList(results.map { it.cleanFileUri })
        val clip = ClipData.newRawUri("Clean photos", uris.first()).apply {
            uris.drop(1).forEach { addItem(ClipData.Item(it)) }
        }

        val sendIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Share ${results.size} clean photos")
        context.startActivity(chooser)
    }
}
