package com.uj.desh.keyboard

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

object FileManager {
    private const val AUTHORITY = "com.uj.desh.fileprovider"

    fun getUriForFile(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(context, AUTHORITY, file)
    }

    fun cleanTempGifs(context: Context) {
        val gifDir = File(context.cacheDir, "gifs")
        if (gifDir.exists()) {
            gifDir.listFiles()?.forEach { it.delete() }
        }
    }
}
