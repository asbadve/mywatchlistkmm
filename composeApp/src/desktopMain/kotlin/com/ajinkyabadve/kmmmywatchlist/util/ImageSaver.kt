package com.ajinkyabadve.kmmmywatchlist.util

import io.github.aakira.napier.Napier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

private object ImageSaverConstant {
    const val TAG = "ImageSaver"
    const val USER_HOME = "user.home"
    const val DOWNLOADS = "Downloads"
    const val SAVE_FAILED = "Saving image failed"
    const val SAVE_NOT_PERMITTED = "Saving image not permitted"
}

actual class ImageSaver actual constructor() {
    actual suspend fun saveImage(
        bytes: ByteArray,
        fileName: String,
    ): String? =
        withContext(Dispatchers.IO) {
            try {
                val downloadsDir = File(System.getProperty(ImageSaverConstant.USER_HOME), ImageSaverConstant.DOWNLOADS)
                if (!downloadsDir.exists()) {
                    downloadsDir.mkdirs()
                }
                File(downloadsDir, fileName).writeBytes(bytes)
                "${ImageSaverConstant.DOWNLOADS}/$fileName"
            } catch (e: IOException) {
                Napier.e(tag = ImageSaverConstant.TAG, throwable = e) { ImageSaverConstant.SAVE_FAILED }
                null
            } catch (e: SecurityException) {
                Napier.e(tag = ImageSaverConstant.TAG, throwable = e) { ImageSaverConstant.SAVE_NOT_PERMITTED }
                null
            }
        }
}
