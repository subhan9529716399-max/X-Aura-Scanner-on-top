package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class NormalizedCropRect(
    val left: Float = 0.06f,
    val top: Float = 0.12f,
    val right: Float = 0.94f,
    val bottom: Float = 0.88f
)

object ImageProcessing {

    fun createCameraCaptureUri(context: Context): Uri {
        val imageFile = File(context.cacheDir, "scan_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )
    }

    suspend fun decodeBitmapFromUri(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1600
    ): Bitmap? = withContext(Dispatchers.IO) {
        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
            return@withContext null
        }

        val sampleSize = calculateInSampleSize(
            boundsOptions.outWidth,
            boundsOptions.outHeight,
            maxDimension
        )
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return@withContext null

        val orientationDegrees = readExifRotationDegrees(context, uri)
        if (orientationDegrees == 0f) {
            decoded
        } else {
            val rotated = rotateBitmap(decoded, orientationDegrees)
            if (rotated !== decoded) {
                decoded.recycle()
            }
            rotated
        }
    }

    fun rotateBitmap(source: Bitmap, degrees: Float): Bitmap {
        val normalized = ((degrees % 360f) + 360f) % 360f
        if (normalized == 0f) return source
        val matrix = Matrix().apply { postRotate(normalized) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    fun cropAndRotate(
        source: Bitmap,
        rotationDegrees: Int,
        cropRect: NormalizedCropRect
    ): Bitmap {
        val rotated = if (rotationDegrees % 360 != 0) {
            rotateBitmap(source, rotationDegrees.toFloat())
        } else {
            source
        }

        val leftPx = (cropRect.left.coerceIn(0f, 0.9f) * rotated.width).roundToInt()
        val topPx = (cropRect.top.coerceIn(0f, 0.9f) * rotated.height).roundToInt()
        val rightPx = (cropRect.right.coerceIn(cropRect.left + 0.08f, 1f) * rotated.width).roundToInt()
        val bottomPx = (cropRect.bottom.coerceIn(cropRect.top + 0.08f, 1f) * rotated.height).roundToInt()

        val cropWidth = max(1, rightPx - leftPx)
        val cropHeight = max(1, bottomPx - topPx)

        val cropped = Bitmap.createBitmap(rotated, leftPx, topPx, cropWidth, cropHeight)
        if (rotated !== source && cropped !== rotated) {
            rotated.recycle()
        }
        return cropped
    }

    private fun readExifRotationDegrees(context: Context, uri: Uri): Float {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (_: Exception) {
            0f
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        while (width / inSampleSize > maxDim || height / inSampleSize > maxDim) {
            inSampleSize *= 2
        }
        return inSampleSize
    }
}
