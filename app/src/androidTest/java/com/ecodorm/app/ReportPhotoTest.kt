package com.ecodorm.app

import android.graphics.Bitmap
import android.media.ExifInterface
import androidx.core.content.FileProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReportPhotoTest {
    @Test
    fun cameraOutputCanBePreviewedAndRemoved() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val photos = ReportPhoto(context)
        val file = photos.create()
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.report-photos", file)
            assertNull(photos.preview(file.name))
            val image = Bitmap.createBitmap(160, 80, Bitmap.Config.ARGB_8888)
            requireNotNull(context.contentResolver.openOutputStream(uri)).use {
                assertTrue(image.compress(Bitmap.CompressFormat.JPEG, 90, it))
            }
            ExifInterface(file.path).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
                saveAttributes()
            }
            val preview = requireNotNull(photos.preview(file.name))
            assertEquals(80, preview.width)
            assertEquals(160, preview.height)
        } finally {
            photos.delete(file.name)
        }
        assertFalse(file.exists())
    }
}
