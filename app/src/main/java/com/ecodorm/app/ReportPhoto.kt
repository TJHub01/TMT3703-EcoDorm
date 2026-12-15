package com.ecodorm.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.File
import java.io.IOException

internal class ReportPhoto(context: Context) {
    private val directory = File(context.cacheDir, "report-photos")

    fun create(): File {
        directory.mkdirs()
        return File.createTempFile("ecodorm_", ".jpg", directory)
    }

    fun file(name: String): File {
        require(name.matches(Regex("ecodorm_[0-9]+[.]jpg")))
        return File(directory, name)
    }

    fun preview(name: String): Bitmap? {
        val image = file(name)
        if (image.length() !in 1..20_000_000) return null
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(image.path, options)
        if (options.outMimeType != "image/jpeg" ||
            options.outWidth <= 0 || options.outHeight <= 0 ||
            options.outWidth.toLong() * options.outHeight > 64_000_000) return null
        options.inJustDecodeBounds = false
        options.inSampleSize = 1
        while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > 1000) {
            options.inSampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeFile(image.path, options) ?: return null
        val orientation = try {
            ExifInterface(image.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } catch (_: IOException) {
            return bitmap
        }
        val transform = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> transform.setRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> transform.setRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> transform.setRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> transform.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> transform.setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                transform.setRotate(90f)
                transform.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                transform.setRotate(270f)
                transform.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, transform, true)
    }

    fun delete(name: String?) {
        if (name != null) file(name).delete()
    }
}
