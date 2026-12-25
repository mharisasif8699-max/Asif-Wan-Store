package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ImageAndFormatUtils {

    fun formatPkr(amount: Long): String {
        val formatter = NumberFormat.getIntegerInstance(Locale.US)
        val absFormatted = formatter.format(kotlin.math.abs(amount))
        return if (amount < 0) "-Rs. $absFormatted" else "Rs. $absFormatted"
    }

    fun currentDateLabel(): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH)
        return sdf.format(Date())
    }

    fun compressImageToBase64DataUri(context: Context, uri: Uri): String? {
        return try {
            val resolver = context.contentResolver
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val origW = boundsOpts.outWidth
            val origH = boundsOpts.outHeight
            if (origW <= 0 || origH <= 0) return null

            val maxDim = 720
            var sampleSize = 1
            while (origW / sampleSize > maxDim * 2 || origH / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val sampled = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val scale = minOf(1f, maxDim.toFloat() / maxOf(sampled.width, sampled.height).toFloat())
            val scaled = if (scale < 1f) {
                val targetW = (sampled.width * scale).toInt().coerceAtLeast(1)
                val targetH = (sampled.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(sampled, targetW, targetH, true).also {
                    if (it !== sampled) sampled.recycle()
                }
            } else {
                sampled
            }

            val out = ByteArrayOutputStream()
            var quality = 68
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            while (out.size() > 450_000 && quality > 30) {
                out.reset()
                quality -= 12
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
            scaled.recycle()

            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            "data:image/jpeg;base64,$b64"
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBase64Image(raw: String): Bitmap? {
        if (raw.isBlank()) return null
        return try {
            val cleanBase64 = if (raw.contains(",")) raw.substringAfter(",") else raw
            val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}
