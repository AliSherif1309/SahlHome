package com.sahl.home

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File
import java.io.FileNotFoundException

/** Read-only URI grants for the two ZIP files Sahl Home sends through the share sheet. */
class SahlShareProvider : ContentProvider() {
    companion object {
        private const val ROOT = "shared_cache"
        private val names = setOf("Sahl_Sound_Pack.zip", "Sahl_HeliBoard_Pack.zip")

        fun uriFor(context: Context, name: String): Uri {
            require(name in names)
            return Uri.Builder().scheme("content").authority("${context.packageName}.fileprovider")
                .appendPath(ROOT).appendPath(name).build()
        }
    }

    override fun onCreate() = true

    private fun archive(uri: Uri): File {
        val segments = uri.pathSegments
        if (segments.size != 2 || segments[0] != ROOT || segments[1] !in names) {
            throw FileNotFoundException(uri.toString())
        }
        val cache = requireNotNull(context).cacheDir.canonicalFile
        val file = File(cache, segments[1]).canonicalFile
        if (file.parentFile != cache || !file.isFile) throw FileNotFoundException(uri.toString())
        return file
    }

    override fun getType(uri: Uri): String? = try {
        archive(uri)
        "application/zip"
    } catch (_: FileNotFoundException) {
        null
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val file = archive(uri)
        val columns = (projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE))
            .filter { it == OpenableColumns.DISPLAY_NAME || it == OpenableColumns.SIZE }
        return MatrixCursor(columns.toTypedArray(), 1).apply {
            addRow(columns.map { if (it == OpenableColumns.DISPLAY_NAME) file.name else file.length() })
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") throw FileNotFoundException("Only read mode is supported")
        return ParcelFileDescriptor.open(archive(uri), ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri = throw UnsupportedOperationException()
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException()
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException()
}
