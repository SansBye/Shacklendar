package com.shacklendar.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import java.io.File

/**
 * 背景图片存储与加载：
 * - save：从相册 Uri 解码（处理 EXIF 旋转）并降采样压缩到应用内部存储
 * - load：按目标尺寸降采样解码并缓存
 */
object BackgroundStore {

    private const val MAX_EDGE = 2160

    @Volatile
    private var cachePath: String? = null

    @Volatile
    private var cacheBitmap: Bitmap? = null

    private fun backgroundDir(context: Context): File =
        File(context.filesDir, "background").apply { mkdirs() }

    fun save(context: Context, uri: Uri): String? {
        return try {
            val bitmap = decodeFromUri(context, uri, MAX_EDGE) ?: return null
            val out = File(backgroundDir(context), "custom_bg.jpg")
            out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            bitmap.recycle()
            out.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun load(context: Context, path: String, maxEdge: Int): Bitmap? {
        if (cachePath == path) return cacheBitmap
        val bitmap = decodeFile(path, maxEdge) ?: return null
        cachePath = path
        cacheBitmap = bitmap
        return bitmap
    }

    fun clear(context: Context) {
        cachePath = null
        cacheBitmap = null
        File(backgroundDir(context), "custom_bg.jpg").delete()
    }

    private fun decodeFromUri(context: Context, uri: Uri, maxEdge: Int): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.setTargetSampleSize(computeSample(info.size.width, info.size.height, maxEdge))
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return null
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val rotated = rotateIfNeeded(context, decoded, uri)
            scaleDown(rotated, maxEdge)
        }
    }

    private fun decodeFile(path: String, maxEdge: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val options = BitmapFactory.Options().apply {
                inSampleSize = computeSample(bounds.outWidth, bounds.outHeight, maxEdge)
            }
            BitmapFactory.decodeFile(path, options)
        } catch (_: Exception) {
            null
        }
    }

    private fun computeSample(width: Int, height: Int, maxEdge: Int): Int {
        var sample = 1
        while (width / sample > maxEdge || height / sample > maxEdge) {
            sample *= 2
        }
        return sample
    }

    private fun rotateIfNeeded(context: Context, bitmap: Bitmap, uri: Uri): Bitmap {
        val orientation = try {
            context.contentResolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        return Bitmap.createBitmap(
            bitmap, 0, 0, bitmap.width, bitmap.height,
            Matrix().apply { postRotate(degrees) }, true
        ).also { if (it !== bitmap) bitmap.recycle() }
    }

    private fun scaleDown(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val sample = computeSample(bitmap.width, bitmap.height, maxEdge)
        if (sample == 1) return bitmap
        return Bitmap.createScaledBitmap(
            bitmap, bitmap.width / sample, bitmap.height / sample, true
        ).also { if (it !== bitmap) bitmap.recycle() }
    }
}
