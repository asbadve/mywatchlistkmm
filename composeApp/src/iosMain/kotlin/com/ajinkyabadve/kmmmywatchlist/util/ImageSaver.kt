package com.ajinkyabadve.kmmmywatchlist.util

import io.github.aakira.napier.Napier
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIImage
import platform.UIKit.UIImageWriteToSavedPhotosAlbum

private object ImageSaverConstant {
    const val TAG = "ImageSaver"
    const val SAVED_TO = "Photos Album"
    const val SAVE_FAILED = "Saving image failed"
}

actual class ImageSaver actual constructor() {
    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    actual suspend fun saveImage(
        bytes: ByteArray,
        fileName: String,
    ): String? {
        if (bytes.isEmpty()) return null
        return try {
            val nsData =
                bytes.usePinned { pinned ->
                    NSData.create(
                        bytes = pinned.addressOf(0),
                        length = bytes.size.toULong(),
                    )
                }
            UIImage.imageWithData(nsData)?.let { uiImage ->
                UIImageWriteToSavedPhotosAlbum(uiImage, null, null, null)
                ImageSaverConstant.SAVED_TO
            }
        } catch (e: IllegalArgumentException) {
            Napier.e(tag = ImageSaverConstant.TAG, throwable = e) { ImageSaverConstant.SAVE_FAILED }
            null
        } catch (e: IllegalStateException) {
            Napier.e(tag = ImageSaverConstant.TAG, throwable = e) { ImageSaverConstant.SAVE_FAILED }
            null
        }
    }
}
