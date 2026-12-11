package com.ecodorm.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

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
        while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize.coerceAtLeast(1) > 1000) {
            options.inSampleSize = options.inSampleSize.coerceAtLeast(1) * 2
        }
        return BitmapFactory.decodeFile(image.path, options)
    }

    fun delete(name: String?) {
        if (name != null) file(name).delete()
    }
}
