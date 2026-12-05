package com.task.a31daysandroidai.ui.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** Writes [bitmap] as a PNG under cache/shared_images (see res/xml/file_paths.xml) and returns a content Uri. */
fun saveToCache(context: Context, bitmap: Bitmap, fileName: String): Uri {
    val dir = File(context.cacheDir, "shared_images").apply { mkdirs() }
    val file = File(dir, fileName)
    // Hardware bitmaps can't always be compressed directly, so copy to a software one first.
    val software = if (bitmap.config == Bitmap.Config.HARDWARE) {
        bitmap.copy(Bitmap.Config.ARGB_8888, false)
    } else {
        bitmap
    }
    file.outputStream().use { out ->
        check(software.compress(Bitmap.CompressFormat.PNG, 100, out)) { "Could not encode the image" }
    }
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

fun shareImage(context: Context, uri: Uri, chooserTitle: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "#31DaysOfAndroidAI")
        clipData = ClipData.newRawUri(null, uri) // lets the share sheet show a preview
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, chooserTitle))
}
