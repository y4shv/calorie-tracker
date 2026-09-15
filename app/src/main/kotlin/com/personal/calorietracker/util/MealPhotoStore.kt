package com.personal.calorietracker.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.exifinterface.media.ExifInterface
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Compresses meal photos to the size Gemini is sent (1024 px on the long edge, JPEG ~80) and
 * keeps a copy in app-private storage so saved meals can still show their photos later.
 */
@Singleton
class MealPhotoStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val photoDir: File
        get() = File(context.filesDir, "meal_photos").apply { mkdirs() }

    /** Reads [source], compresses it, and writes it into app-private storage. Returns the new path. */
    suspend fun importPhoto(source: Uri): String? = withContext(Dispatchers.IO) {
        val bitmap = decodeScaled(source) ?: return@withContext null
        val rotated = applyExifRotation(source, bitmap)
        val target = File(photoDir, "${UUID.randomUUID()}.jpg")
        target.outputStream().use { out ->
            rotated.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        }
        rotated.recycle()
        target.absolutePath
    }

    /** Creates an empty file for the camera to write into, plus the content Uri to hand the camera. */
    fun createCaptureTarget(): Pair<File, Uri> {
        val file = File(photoDir, "capture_${UUID.randomUUID()}.jpg")
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        return file to uri
    }

    suspend fun toBase64Jpeg(path: String): String? = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists()) return@withContext null
        val bytes = file.readBytes()
        Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun delete(path: String) {
        runCatching { File(path).delete() }
    }

    private fun decodeScaled(source: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val longEdge = max(bounds.outWidth, bounds.outHeight)
        if (longEdge <= 0) return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(longEdge)
        }
        val decoded = context.contentResolver.openInputStream(source)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null

        return scaleToLongEdge(decoded, MAX_LONG_EDGE)
    }

    private fun calculateInSampleSize(longEdge: Int): Int {
        var sampleSize = 1
        while (longEdge / (sampleSize * 2) >= MAX_LONG_EDGE) {
            sampleSize *= 2
        }
        return sampleSize
    }

    private fun scaleToLongEdge(bitmap: Bitmap, maxLongEdge: Int): Bitmap {
        val longEdge = max(bitmap.width, bitmap.height)
        if (longEdge <= maxLongEdge) return bitmap
        val scale = maxLongEdge.toDouble() / longEdge
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).roundToInt().coerceAtLeast(1),
            (bitmap.height * scale).roundToInt().coerceAtLeast(1),
            true,
        )
        if (scaled != bitmap) bitmap.recycle()
        return scaled
    }

    /** Camera photos often carry their rotation in EXIF rather than in the pixels. */
    private fun applyExifRotation(source: Uri, bitmap: Bitmap): Bitmap {
        val orientation = context.contentResolver.openInputStream(source)?.use { stream ->
            ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated != bitmap) bitmap.recycle()
        return rotated
    }

    private companion object {
        const val MAX_LONG_EDGE = 1024
        const val JPEG_QUALITY = 80
    }
}
