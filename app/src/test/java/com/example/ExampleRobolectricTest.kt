package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.core.app.ApplicationProvider
import com.example.data.templates.TemplateCatalog
import com.example.engine.BackgroundRemover
import com.example.engine.CanvasBitmapRenderer
import com.example.model.DesignCategory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches FolioCraft`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("FolioCraft", appName)
    }

    @Test
    fun `template catalog covers all categories and cv quick fill updates document`() {
        val categories = TemplateCatalog.allTemplates.map { it.category }.toSet()
        assertTrue(categories.contains(DesignCategory.CV))
        assertTrue(categories.contains(DesignCategory.BANNER))
        assertTrue(categories.contains(DesignCategory.FLYER))
        assertTrue(categories.contains(DesignCategory.GRAPHIC))

        val cvTemplate = TemplateCatalog.allTemplates.first { it.category == DesignCategory.CV }
        val doc = cvTemplate.buildDocument()
        val extracted = TemplateCatalog.extractCvQuickFill(doc)
        assertTrue(extracted.fullName.isNotBlank())

        val updated = TemplateCatalog.applyCvQuickFill(
            doc,
            extracted.copy(fullName = "Ada Lovelace", roleTitle = "Lead Architect")
        )
        val after = TemplateCatalog.extractCvQuickFill(updated)
        assertEquals("Ada Lovelace", after.fullName)
        assertEquals("Lead Architect", after.roleTitle)
    }

    @Test
    fun `canvas renderer renders document at requested high resolution`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bannerDoc = TemplateCatalog.allTemplates
            .first { it.category == DesignCategory.BANNER }
            .buildDocument()

        val bmp = CanvasBitmapRenderer.renderDocument(context, bannerDoc, 960, 540)
        assertEquals(960, bmp.width)
        assertEquals(540, bmp.height)
    }

    @Test
    fun `background remover clears uniform border while preserving centered subject`() = runTest {
        val bmp = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(230, 232, 236))
        val paint = Paint().apply { color = Color.rgb(255, 90, 54) }
        canvas.drawCircle(60f, 60f, 28f, paint)

        val cutout = BackgroundRemover.removeBackdropFromBorders(
            source = bmp,
            tolerance = 28f,
            featherRadius = 0
        )

        assertEquals(0, Color.alpha(cutout.getPixel(4, 4)))
        assertEquals(255, Color.alpha(cutout.getPixel(60, 60)))
    }
}
