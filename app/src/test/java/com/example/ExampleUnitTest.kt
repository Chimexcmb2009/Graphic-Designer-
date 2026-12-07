package com.example

import com.example.data.templates.TemplateCatalog
import com.example.model.DesignCategory
import com.example.model.ExportImageFormat
import com.example.model.ExportScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `template catalog provides all design categories`() {
        val categories = TemplateCatalog.allTemplates.map { it.category }.toSet()
        assertTrue(categories.contains(DesignCategory.CV))
        assertTrue(categories.contains(DesignCategory.BANNER))
        assertTrue(categories.contains(DesignCategory.FLYER))
        assertTrue(categories.contains(DesignCategory.GRAPHIC))
    }

    @Test
    fun `cv quick fill extracts and updates resume layers`() {
        val cvTemplate = TemplateCatalog.allTemplates.first { it.category == DesignCategory.CV }
        val doc = cvTemplate.buildDocument()
        val extracted = TemplateCatalog.extractCvQuickFill(doc)
        assertTrue(extracted.fullName.isNotBlank())
        assertTrue(extracted.experience.isNotBlank())

        val updated = TemplateCatalog.applyCvQuickFill(
            doc,
            extracted.copy(
                fullName = "Ada Lovelace",
                roleTitle = "Principal Systems Designer",
                skills = "Kotlin, Typography, Print"
            )
        )
        val after = TemplateCatalog.extractCvQuickFill(updated)
        assertEquals("Ada Lovelace", after.fullName)
        assertEquals("Principal Systems Designer", after.roleTitle)
        assertEquals("Kotlin, Typography, Print", after.skills)
    }

    @Test
    fun `blank documents match category aspect ratios and export scales`() {
        val banner = TemplateCatalog.createBlankDocument(DesignCategory.BANNER)
        assertEquals(1920, banner.canvasWidthPx)
        assertEquals(1080, banner.canvasHeightPx)
        assertTrue(banner.aspectRatio > 1.7f)

        val flyer = TemplateCatalog.createBlankDocument(DesignCategory.FLYER)
        assertEquals(1080, flyer.canvasWidthPx)
        assertEquals(1350, flyer.canvasHeightPx)
        assertEquals(0.8f, flyer.aspectRatio, 0.01f)

        assertEquals("png", ExportImageFormat.PNG.extension)
        assertEquals("jpg", ExportImageFormat.JPEG.extension)
        assertTrue(ExportScale.ULTRA.multiplier > ExportScale.HIGH.multiplier)
    }

    @Test
    fun `online template json parser builds valid categorized templates`() {
        val sampleJson = """
            {
              "templates": [
                {
                  "title": "Nordic Studio Flyer",
                  "subtitle": "Clean editorial exhibition layout",
                  "category": "FLYER",
                  "tag": "Curated",
                  "backgroundStyle": "SOLID",
                  "primaryColorHex": "#F4EFE6",
                  "secondaryColorHex": "#E6DED0",
                  "showSubtleGrid": false,
                  "visualSlot": "PRODUCT",
                  "visualX": 0.5,
                  "visualY": 0.55,
                  "visualW": 0.6,
                  "visualH": 0.4,
                  "shapes": [
                    {
                      "kind": "OUTLINE_BOX",
                      "x": 0.5,
                      "y": 0.5,
                      "w": 0.9,
                      "h": 0.9,
                      "fillColorHex": "#14161D",
                      "cornerRadiusDp": 8
                    }
                  ],
                  "texts": [
                    {
                      "text": "AUTUMN SHOWCASE",
                      "x": 0.5,
                      "y": 0.18,
                      "w": 0.8,
                      "h": 0.1,
                      "font": "PLAYFAIR",
                      "fontSizeSp": 30,
                      "colorHex": "#14161D",
                      "align": "CENTER",
                      "bold": true
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val parsed = com.example.data.remote.OnlineTemplateService.parseTemplatesJson(sampleJson)
        assertEquals(1, parsed.size)
        val tpl = parsed.first()
        assertEquals(DesignCategory.FLYER, tpl.category)
        assertEquals("Nordic Studio Flyer", tpl.title)
        TemplateCatalog.registerOnlineTemplates(parsed)
        assertEquals(tpl.id, TemplateCatalog.findTemplateById(tpl.id)?.id)
        val doc = tpl.buildDocument()
        assertEquals(1080, doc.canvasWidthPx)
        assertEquals(1350, doc.canvasHeightPx)
        assertEquals(3, doc.layers.size)
    }
}
