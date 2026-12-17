package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import kotlin.math.min

/**
 * Encodes a gallery image selected via Android's zero-permission Photo Picker
 * into a crisp 144x144 center-cropped JPEG data URI small enough for instant Firestore sync.
 */
fun encodeAvatarUriToDataUrl(context: Context, uri: Uri): String? {
    return runCatching {
        val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: return null

        val side = min(rawBitmap.width, rawBitmap.height).coerceAtLeast(1)
        val xOffset = (rawBitmap.width - side) / 2
        val yOffset = (rawBitmap.height - side) / 2
        val cropped = Bitmap.createBitmap(rawBitmap, xOffset, yOffset, side, side)
        val scaled = Bitmap.createScaledBitmap(cropped, 144, 144, true)

        if (cropped !== rawBitmap) rawBitmap.recycle()
        if (scaled !== cropped) cropped.recycle()

        var quality = 78
        var bytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bytes = out.toByteArray()
            quality -= 14
        } while (bytes.size > 30_000 && quality >= 36)

        scaled.recycle()

        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val dataUrl = "data:image/jpeg;base64,$encoded"
        if (dataUrl.length <= 44_000) dataUrl else null
    }.getOrNull()
}

/**
 * Decodes a persisted "data:image/...;base64,..." avatar URI into a Compose ImageBitmap.
 */
fun decodeDataUrlToImageBitmap(dataUrl: String): ImageBitmap? {
    return runCatching {
        val commaIdx = dataUrl.indexOf(',')
        if (commaIdx <= 0 || commaIdx >= dataUrl.lastIndex) return null
        val base64Part = dataUrl.substring(commaIdx + 1)
        val decoded = Base64.decode(base64Part, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(decoded, 0, decoded.size)?.asImageBitmap()
    }.getOrNull()
}
