package com.privacyshield.scrubber.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DirectoryBreadcrumb(
    val documentId: String,
    val name: String,
)

data class GalleryDirectoryItem(
    val documentId: String,
    val name: String,
)

data class GalleryImageItem(
    val documentId: String,
    val uri: Uri,
    val name: String,
    val lastModified: Long,
)

data class DirectoryListing(
    val folders: List<GalleryDirectoryItem> = emptyList(),
    val images: List<GalleryImageItem> = emptyList(),
)

data class DirectoryNavigationState(
    val stack: List<DirectoryBreadcrumb> = emptyList(),
) {
    val current: DirectoryBreadcrumb?
        get() = stack.lastOrNull()

    val canGoUp: Boolean
        get() = stack.size > 1

    fun openRoot(documentId: String, name: String): DirectoryNavigationState {
        return DirectoryNavigationState(
            stack = listOf(DirectoryBreadcrumb(documentId = documentId, name = name)),
        )
    }

    fun enterDirectory(folder: GalleryDirectoryItem): DirectoryNavigationState {
        return DirectoryNavigationState(
            stack = stack + DirectoryBreadcrumb(documentId = folder.documentId, name = folder.name),
        )
    }

    fun navigateUp(): DirectoryNavigationState {
        if (!canGoUp) return this
        return DirectoryNavigationState(stack = stack.dropLast(1))
    }

    fun navigateToIndex(index: Int): DirectoryNavigationState {
        if (index !in stack.indices) return this
        return DirectoryNavigationState(stack = stack.take(index + 1))
    }
}

class DirectoryGalleryRepository(private val context: Context) {

    fun resolveRootBreadcrumb(treeUri: Uri): DirectoryBreadcrumb {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val cleanName = rootDocId
            .substringAfter(':', rootDocId)
            .substringAfterLast('/')
            .ifBlank { "Selected Folder" }
        return DirectoryBreadcrumb(documentId = rootDocId, name = cleanName)
    }

    suspend fun listDirectory(
        treeUri: Uri,
        documentId: String,
    ): DirectoryListing = withContext(Dispatchers.IO) {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )

        val folders = mutableListOf<GalleryDirectoryItem>()
        val images = mutableListOf<GalleryImageItem>()

        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

            while (cursor.moveToNext()) {
                val childId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                val name = (if (nameIdx >= 0) cursor.getString(nameIdx) else null) ?: "Untitled"
                val mime = (if (mimeIdx >= 0) cursor.getString(mimeIdx) else null).orEmpty()
                val lastMod = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L

                if (name.startsWith(".")) continue

                when {
                    mime == DocumentsContract.Document.MIME_TYPE_DIR -> {
                        folders += GalleryDirectoryItem(documentId = childId, name = name)
                    }
                    mime.startsWith("image/") -> {
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                        images += GalleryImageItem(
                            documentId = childId,
                            uri = docUri,
                            name = name,
                            lastModified = lastMod,
                        )
                    }
                }
            }
        }

        DirectoryListing(
            folders = folders.sortedBy { it.name.lowercase() },
            images = images.sortedByDescending { it.lastModified },
        )
    }
}
