package com.ajinkyabadve.kmmmywatchlist.util

import io.github.aakira.napier.Napier
import kotlinx.browser.document
import org.khronos.webgl.Int8Array
import org.w3c.dom.HTMLAnchorElement
import org.w3c.files.Blob
import org.w3c.files.BlobPropertyBag

private object ImageSaverConstant {
    const val TAG = "ImageSaver"
    const val MIME_TYPE_JPEG = "image/jpeg"
    const val ANCHOR = "a"
    const val SAVED_TO = "Downloads"
    const val SAVE_FAILED = "Saving image failed"
}

actual class ImageSaver actual constructor() {
    actual suspend fun saveImage(
        bytes: ByteArray,
        fileName: String,
    ): String? {
        // A browser that doesn't make an <a> element can't download anything - not an exception.
        val link = document.createElement(ImageSaverConstant.ANCHOR) as? HTMLAnchorElement ?: return null
        return try {
            val blob = Blob(arrayOf(Int8Array(bytes.toTypedArray())), BlobPropertyBag(type = ImageSaverConstant.MIME_TYPE_JPEG))
            val url = createObjectURL(blob)
            link.href = url
            link.download = fileName
            document.body?.appendChild(link)
            link.click()
            document.body?.removeChild(link)
            revokeObjectURL(url)
            ImageSaverConstant.SAVED_TO
        } catch (e: IllegalStateException) {
            Napier.e(tag = ImageSaverConstant.TAG, throwable = e) { ImageSaverConstant.SAVE_FAILED }
            null
        } catch (e: ClassCastException) {
            Napier.e(tag = ImageSaverConstant.TAG, throwable = e) { ImageSaverConstant.SAVE_FAILED }
            null
        }
    }

    private fun createObjectURL(blob: Blob): String = js("URL.createObjectURL(blob)") as String

    private fun revokeObjectURL(url: String) {
        js("URL.revokeObjectURL(url)")
    }
}
