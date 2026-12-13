package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

data class CompressedImageResult(
    val base64: String,
    val originalKb: Int,
    val compressedKb: Int,
    val width: Int,
    val height: Int,
    val readabilityEnhanced: Boolean
)

object ImageCompressor {

    private const val MAX_INITIAL_EDGE = 1280
    private const val FALLBACK_EDGE = 960
    private const val DEFAULT_TARGET_MAX_BYTES = 90 * 1024

    suspend fun compressFromUri(
        context: Context,
        uri: Uri,
        enhanceReadability: Boolean = true,
        targetMaxBytes: Int = DEFAULT_TARGET_MAX_BYTES
    ): CompressedImageResult = withContext(Dispatchers.IO) {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalArgumentException("Could not read selected image")
        compressFromBytes(rawBytes, enhanceReadability, targetMaxBytes)
    }

    fun compressFromBytes(
        rawBytes: ByteArray,
        enhanceReadability: Boolean = true,
        targetMaxBytes: Int = DEFAULT_TARGET_MAX_BYTES
    ): CompressedImageResult {
        val originalKb = max(1, (rawBytes.size + 1023) / 1024)

        val orientation = try {
            rawBytes.inputStream().use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        val sampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, 2048)

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: throw IllegalArgumentException("Unsupported or corrupted image")

        val oriented = applyExifOrientation(decoded, orientation)
        if (oriented !== decoded) decoded.recycle()

        var working = scaleToMaxEdge(oriented, MAX_INITIAL_EDGE)
        if (working !== oriented) oriented.recycle()

        if (enhanceReadability) {
            val enhanced = applyDocumentReadabilityBoost(working)
            if (enhanced !== working) working.recycle()
            working = enhanced
        }

        var encoded = encodeBestEffort(working, targetMaxBytes)
        if (encoded.size > targetMaxBytes && max(working.width, working.height) > FALLBACK_EDGE) {
            val smaller = scaleToMaxEdge(working, FALLBACK_EDGE)
            if (smaller !== working) working.recycle()
            working = smaller
            encoded = encodeBestEffort(working, targetMaxBytes)
        }

        val finalWidth = working.width
        val finalHeight = working.height
        working.recycle()

        val compressedKb = max(1, (encoded.size + 1023) / 1024)
        val b64 = Base64.encodeToString(encoded, Base64.NO_WRAP)

        return CompressedImageResult(
            base64 = b64,
            originalKb = originalKb,
            compressedKb = compressedKb,
            width = finalWidth,
            height = finalHeight,
            readabilityEnhanced = enhanceReadability
        )
    }

    fun decodeBase64ToBitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.NO_WRAP)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Boosts text/handwriting contrast and brightens paper background slightly so
     * compressed notes and worksheets stay crisp and easy to read.
     */
    internal fun applyDocumentReadabilityBoost(source: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val contrast = 1.24f
        val brightness = 10f
        val translate = (-0.5f * contrast + 0.5f) * 255f + brightness

        val cm = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    private fun encodeBestEffort(bitmap: Bitmap, targetMaxBytes: Int): ByteArray {
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        val qualities = intArrayOf(82, 72, 62, 52, 42, 34)
        var best = ByteArray(0)
        for (q in qualities) {
            val baos = ByteArrayOutputStream()
            bitmap.compress(format, q, baos)
            best = baos.toByteArray()
            if (best.size <= targetMaxBytes) {
                return best
            }
        }
        return best
    }

    private fun scaleToMaxEdge(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = max(w, h)
        if (longest <= maxEdge) return bitmap
        val ratio = maxEdge.toFloat() / longest.toFloat()
        val targetW = max(1, (w * ratio).roundToInt())
        val targetH = max(1, (h * ratio).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        if (height > maxDim || width > maxDim) {
            var halfH = height / 2
            var halfW = width / 2
            while (halfH / inSampleSize >= maxDim && halfW / inSampleSize >= maxDim) {
                inSampleSize *= 2
                halfH /= 2
                halfW /= 2
            }
        }
        return inSampleSize
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
