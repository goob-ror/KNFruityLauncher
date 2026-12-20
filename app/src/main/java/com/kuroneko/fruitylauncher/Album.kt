package com.kuroneko.fruitylauncher

import android.content.Context
import android.content.Intent
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AlbumPhoto(val uri: Uri, val image: ImageBitmap)

/**
 * What the slideshow shows: pictures the user picked one by one ([tree] is empty and [ids] are their
 * addresses), or everything in a folder. [ids] is empty when the folder has no photos or is gone.
 */
class AlbumSource(val tree: String, val name: String, val ids: List<String>) {
    val picked: Boolean get() = tree.isEmpty()

    fun uri(id: String): Uri =
        if (picked) Uri.parse(id) else DocumentsContract.buildDocumentUriUsingTree(Uri.parse(tree), id)
}

/** Pictures one by one; plenty for a slideshow and quick to show on the album page. */
const val MAX_PICTURES = 100

/**
 * The photo album widget. It reads only the pictures or the folder chosen in Android's own pickers,
 * so KN needs no photo permission and can't see any other picture. Nothing is copied, and only the photo
 * on screen is in memory.
 */
object Album {
    private const val READ = Intent.FLAG_GRANT_READ_URI_PERMISSION

    /** Where the folder picker opens: the camera's photo folders. */
    val START: Uri = DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:DCIM")

    /** Keeps read access to [tree] after a restart and gives back the [previous] folder. */
    fun keepAccess(ctx: Context, tree: Uri, previous: String): Boolean = try {
        ctx.contentResolver.takePersistableUriPermission(tree, READ)
        if (previous != tree.toString()) dropAccess(ctx, previous)
        true
    } catch (e: SecurityException) {
        false
    }

    fun dropAccess(ctx: Context, tree: String) {
        if (tree.isEmpty()) return
        try {
            ctx.contentResolver.releasePersistableUriPermission(Uri.parse(tree), READ)
        } catch (e: SecurityException) {
            // Already gone.
        }
    }

    /** Keeps read access to newly picked pictures; returns the ones that worked. */
    fun keepPictures(ctx: Context, uris: List<Uri>): List<String> = uris.filter { keepAccess(ctx, it, "") }.map { it.toString() }

    /** Small preview for the album page, or null when the picture is gone. */
    suspend fun thumbnail(ctx: Context, uri: Uri, px: Int): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            ctx.contentResolver.loadThumbnail(uri, Size(px, px), null).asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun folder(ctx: Context, tree: String): AlbumSource = withContext(Dispatchers.IO) {
        try {
            val root = Uri.parse(tree)
            val rootId = DocumentsContract.getTreeDocumentId(root)
            val name = folderName(ctx, DocumentsContract.buildDocumentUriUsingTree(root, rootId))
            AlbumSource(tree, name, imageIds(ctx, root, rootId).sorted())
        } catch (e: Exception) {
            AlbumSource(tree, "", emptyList()) // folder deleted, SD card out, or access taken back
        }
    }

    /** The photo for time slot [slot], or the next one that can be read. */
    suspend fun photo(ctx: Context, source: AlbumSource, slot: Long): AlbumPhoto? = withContext(Dispatchers.IO) {
        for (i in 0 until minOf(5, source.ids.size)) {
            val id = photoAt(source.ids, slot + i) ?: return@withContext null
            val uri = source.uri(id)
            decode(ctx, uri)?.let { return@withContext AlbumPhoto(uri, it) }
        }
        null
    }

    private fun folderName(ctx: Context, doc: Uri): String =
        ctx.contentResolver.query(doc, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }.orEmpty().take(MAX_LABEL_LENGTH)

    private fun imageIds(ctx: Context, root: Uri, rootId: String): List<String> {
        val out = ArrayList<String>()
        ctx.contentResolver.query(
            DocumentsContract.buildChildDocumentsUriUsingTree(root, rootId),
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_MIME_TYPE),
            null, null, null,
        )?.use { c ->
            while (c.moveToNext()) if (c.getString(1)?.startsWith("image/") == true) out += c.getString(0)
        }
        return out
    }

    /** Decodes at about 720 px on the short side (ImageDecoder also turns the photo upright). */
    private fun decode(ctx: Context, uri: Uri): ImageBitmap? = try {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetSampleSize((minOf(info.size.width, info.size.height) / 720).coerceAtLeast(1))
        }.asImageBitmap()
    } catch (e: Exception) {
        null
    } catch (e: OutOfMemoryError) {
        null
    }

    fun open(ctx: Context, photo: AlbumPhoto) = Apps.start(
        ctx, Intent(Intent.ACTION_VIEW).setDataAndType(photo.uri, "image/*").addFlags(READ),
    )
}
