package com.task.a31daysandroidai.ui.share

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/** Writes [text] to cache/shared_files/[fileName] (see res/xml/file_paths.xml) and opens the share sheet for it. */
fun shareTextFile(context: Context, text: String, fileName: String, mimeType: String, chooserTitle: String) {
    val dir = File(context.cacheDir, "shared_files").apply { mkdirs() }
    val file = File(dir, fileName).apply { writeText(text) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, chooserTitle))
}
