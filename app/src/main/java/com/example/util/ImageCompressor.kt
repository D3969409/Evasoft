package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

object ImageCompressor {
    private const val MAX_DIMENSION_PX = 480
    private const val MAX_BYTES = 75_000 // ~100 KB Base64, safely under Firestore 120,000 char rule

    suspend fun compressUriToBase64(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOptions)
                }
                val rawW = boundsOptions.outWidth.coerceAtLeast(1)
                val rawH = boundsOptions.outHeight.coerceAtLeast(1)
                var sampleSize = 1
                while (max(rawW / sampleSize, rawH / sampleSize) > MAX_DIMENSION_PX * 2) {
                    sampleSize *= 2
                }

                val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                } ?: error("No se pudo leer la imagen seleccionada.")

                val scaled = scaleDownIfNeeded(decoded, MAX_DIMENSION_PX)
                val output = ByteArrayOutputStream()
                var quality = 72
                do {
                    output.reset()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, output)
                    quality -= 10
                } while (output.size() > MAX_BYTES && quality >= 30)

                if (scaled !== decoded) decoded.recycle()
                val bytes = output.toByteArray()
                scaled.recycle()

                require(bytes.size <= 88_000) { "La imagen sigue siendo demasiado grande." }
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            }
        }

    fun decodeBase64ToBitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val scale = maxDim.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
