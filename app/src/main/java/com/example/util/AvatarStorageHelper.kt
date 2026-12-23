package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Local, offline-safe profile avatar storage helper.
 * Saves square 512x512 JPEG avatars inside app-private filesDir/avatars/
 * so no broad storage permissions or Firebase Storage bucket are required.
 */
object AvatarStorageHelper {
    private const val AVATAR_DIR = "avatars"
    private const val TARGET_SIZE_PX = 512
    private const val MAX_DECODE_DIM = 1024

    fun createTempCameraUri(context: Context): Pair<File, Uri> {
        val dir = File(context.cacheDir, AVATAR_DIR).apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return file to uri
    }

    fun avatarFile(context: Context, clinicId: String, roleKey: String): File {
        val safeClinic = clinicId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val safeRole = roleKey.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val dir = File(context.filesDir, AVATAR_DIR).apply { mkdirs() }
        return File(dir, "avatar_${safeClinic}_${safeRole}.jpg")
    }

    fun getExistingAvatarPath(context: Context, clinicId: String, roleKey: String): String? {
        val f = avatarFile(context, clinicId, roleKey)
        return if (f.exists() && f.length() > 0L) f.absolutePath else null
    }

    fun saveAvatarFromUri(
        context: Context,
        sourceUri: Uri,
        clinicId: String,
        roleKey: String
    ): Result<String> = runCatching {
        val resolver = context.contentResolver

        // 1. Read image bounds only to prevent OOM on large camera photos
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(sourceUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        } ?: error("Unable to read selected image")

        require(boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0) {
            "Invalid image dimensions"
        }

        // 2. Decode downsampled bitmap
        val sampleSize = computeInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, MAX_DECODE_DIM)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val rawBitmap = resolver.openInputStream(sourceUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: error("Failed to decode image")

        // 3. Respect EXIF rotation from camera/gallery
        val rotationDegrees = readExifRotation(context, sourceUri)
        val orientedBitmap = rotateBitmapIfNeeded(rawBitmap, rotationDegrees)
        if (orientedBitmap !== rawBitmap) rawBitmap.recycle()

        // 4. Center-crop square and scale to 512x512
        val side = min(orientedBitmap.width, orientedBitmap.height)
        val cropX = (orientedBitmap.width - side) / 2
        val cropY = (orientedBitmap.height - side) / 2
        val cropped = Bitmap.createBitmap(orientedBitmap, cropX, cropY, side, side)
        if (cropped !== orientedBitmap) orientedBitmap.recycle()

        val scaled = if (side != TARGET_SIZE_PX) {
            Bitmap.createScaledBitmap(cropped, TARGET_SIZE_PX, TARGET_SIZE_PX, true).also {
                if (it !== cropped) cropped.recycle()
            }
        } else {
            cropped
        }

        // 5. Write atomically into app-private directory
        val target = avatarFile(context, clinicId, roleKey)
        val tempOut = File(target.parentFile, "${target.name}.tmp")
        FileOutputStream(tempOut).use { fos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            fos.flush()
        }
        scaled.recycle()
        if (target.exists()) target.delete()
        if (!tempOut.renameTo(target)) {
            tempOut.copyTo(target, overwrite = true)
            tempOut.delete()
        }
        target.absolutePath
    }

    fun deleteAvatar(context: Context, clinicId: String, roleKey: String): Boolean {
        val file = avatarFile(context, clinicId, roleKey)
        return if (file.exists()) file.delete() else false
    }

    fun decodeAvatarBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists() || file.length() == 0L) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val largest = max(width, height)
        while ((largest / inSampleSize) > maxDim * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun readExifRotation(context: Context, uri: Uri): Float {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)
    }

    private fun rotateBitmapIfNeeded(bitmap: Bitmap, degrees: Float): Bitmap {
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
