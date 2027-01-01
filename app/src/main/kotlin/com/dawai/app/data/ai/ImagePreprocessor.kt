package com.dawai.app.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class PreparedPrescriptionImage(
    val savedFilePath: String,
    val base64Jpeg: String
)

object ImagePreprocessor {

    private const val MAX_API_DIMENSION = 1600
    private const val MAX_VAULT_DIMENSION = 2200

    fun preparePrescriptionImage(context: Context, uri: Uri): PreparedPrescriptionImage {
        val rawBitmap = decodeCorrectedBitmap(context, uri, MAX_VAULT_DIMENSION)
            ?: throw IllegalStateException("تعذر قراءة الصورة المختارة. يرجى المحاولة مرة أخرى.")

        val vaultDir = File(context.filesDir, "prescriptions").apply { mkdirs() }
        val vaultFile = File(vaultDir, "rx_${System.currentTimeMillis()}.jpg")
        FileOutputStream(vaultFile).use { out ->
            rawBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }

        val apiBitmap = scaleDown(rawBitmap, MAX_API_DIMENSION)
        val baos = ByteArrayOutputStream()
        apiBitmap.compress(Bitmap.CompressFormat.JPEG, 85, baos)
        val base64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)

        if (apiBitmap !== rawBitmap) {
            apiBitmap.recycle()
        }
        rawBitmap.recycle()

        return PreparedPrescriptionImage(
            savedFilePath = vaultFile.absolutePath,
            base64Jpeg = base64
        )
    }

    fun savePillBoxPhoto(context: Context, uri: Uri): String? {
        val bitmap = decodeCorrectedBitmap(context, uri, 1024) ?: return null
        val pillDir = File(context.filesDir, "pills").apply { mkdirs() }
        val pillFile = File(pillDir, "pill_${System.currentTimeMillis()}.jpg")
        FileOutputStream(pillFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
        }
        bitmap.recycle()
        return pillFile.absolutePath
    }

    fun createTempCaptureFile(context: Context, prefix: String = "capture"): File {
        val dir = File(context.cacheDir, "captures").apply { mkdirs() }
        return File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
    }

    fun loadCroppedSnippet(imagePath: String, normalizedBox: List<Int>): Bitmap? {
        val clamped = GeminiResponseParser.clampCropBox(normalizedBox)
        if (clamped.size != 4) return null
        val file = File(imagePath)
        if (!file.exists()) return null

        val full = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        val width = full.width
        val height = full.height
        if (width <= 0 || height <= 0) {
            full.recycle()
            return null
        }

        // Add subtle padding around the detected medicine line so handwriting is never clipped
        val padY = 18
        val padX = 24
        val yMin = ((clamped[0] - padY).coerceIn(0, 1000) / 1000f * height).roundToInt()
        val xMin = ((clamped[1] - padX).coerceIn(0, 1000) / 1000f * width).roundToInt()
        val yMax = ((clamped[2] + padY).coerceIn(0, 1000) / 1000f * height).roundToInt()
        val xMax = ((clamped[3] + padX).coerceIn(0, 1000) / 1000f * width).roundToInt()

        val cropW = (xMax - xMin).coerceAtLeast(1).coerceAtMost(width - xMin)
        val cropH = (yMax - yMin).coerceAtLeast(1).coerceAtMost(height - yMin)
        if (cropW < 16 || cropH < 16) {
            full.recycle()
            return null
        }

        val cropped = Bitmap.createBitmap(full, xMin, yMin, cropW, cropH)
        if (cropped !== full) {
            full.recycle()
        }
        return cropped
    }

    private fun decodeCorrectedBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }
        val origW = boundsOptions.outWidth
        val origH = boundsOptions.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        while (max(origW / sampleSize, origH / sampleSize) > maxDim * 2) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null

        val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
            runCatching {
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        val rotated = applyExifRotation(decoded, orientation)
        val scaled = scaleDown(rotated, maxDim)
        if (scaled !== rotated) rotated.recycle()
        if (rotated !== decoded) decoded.recycle()
        return scaled
    }

    private fun applyExifRotation(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxDim) return bitmap
        val scale = maxDim.toFloat() / longest.toFloat()
        val targetW = max(1, (bitmap.width * scale).roundToInt())
        val targetH = max(1, (bitmap.height * scale).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
