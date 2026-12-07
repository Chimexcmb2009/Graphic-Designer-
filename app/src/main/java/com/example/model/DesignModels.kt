package com.example.model

import androidx.annotation.DrawableRes
import com.example.R
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class DesignCategory(
    val label: String,
    val shortLabel: String,
    val defaultWidthPx: Int,
    val defaultHeightPx: Int,
    val aspectLabel: String
) {
    CV("CV & Resume", "CV", 1240, 1754, "A4 3:4"),
    BANNER("Banner Design", "Banner", 1920, 1080, "16:9 HD"),
    FLYER("Flyer & Poster", "Flyer", 1080, 1350, "4:5 Print"),
    GRAPHIC("Graphic & Social", "Graphic", 1440, 1440, "1:1 Square")
}

@Serializable
enum class DesignFont(
    val displayName: String,
    val fontResName: String
) {
    PLUS_JAKARTA("Jakarta Sans", "plus_jakarta_sans"),
    PLAYFAIR("Playfair Serif", "playfair_display"),
    BEBAS_NEUE("Bebas Display", "bebas_neue"),
    SPACE_GROTESK("Space Grotesk", "space_grotesk"),
    LORA("Lora Editorial", "lora"),
    JETBRAINS_MONO("JetBrains Mono", "jetbrains_mono");

    @DrawableRes
    fun toFontRes(): Int = when (this) {
        PLUS_JAKARTA -> R.font.plus_jakarta_sans
        PLAYFAIR -> R.font.playfair_display
        BEBAS_NEUE -> R.font.bebas_neue
        SPACE_GROTESK -> R.font.space_grotesk
        LORA -> R.font.lora
        JETBRAINS_MONO -> R.font.jetbrains_mono
    }
}

@Serializable
enum class ShapeKind(val label: String) {
    RECTANGLE("Card"),
    PILL("Pill"),
    CIRCLE("Circle"),
    LINE("Divider"),
    OUTLINE_BOX("Frame")
}

@Serializable
enum class TextAlignMode(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

@Serializable
enum class BackgroundStyle(val label: String) {
    SOLID("Solid"),
    LINEAR_GRADIENT("Linear"),
    RADIAL_GLOW("Radial")
}

@Serializable
data class CanvasBackground(
    val style: BackgroundStyle = BackgroundStyle.SOLID,
    val primaryColorHex: Long = 0xFF161922,
    val secondaryColorHex: Long = 0xFF2A1B2E,
    val angleDegrees: Float = 135f,
    val showSubtleGrid: Boolean = false
)

@Serializable
sealed interface DesignLayer {
    val id: String
    val name: String
    val xFraction: Float      // Center X relative to canvas width (0f..1f)
    val yFraction: Float      // Center Y relative to canvas height (0f..1f)
    val widthFraction: Float  // Width relative to canvas width
    val heightFraction: Float // Height relative to canvas height
    val rotation: Float
    val opacity: Float
    val locked: Boolean
}

@Serializable
@SerialName("text")
data class TextLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Text",
    override val xFraction: Float = 0.5f,
    override val yFraction: Float = 0.5f,
    override val widthFraction: Float = 0.78f,
    override val heightFraction: Float = 0.12f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1f,
    override val locked: Boolean = false,
    val text: String = "Headline",
    val font: DesignFont = DesignFont.SPACE_GROTESK,
    val fontSizeSp: Float = 26f,      // Normalized relative to a 400dp reference canvas width
    val colorHex: Long = 0xFFF5F4F0,
    val align: TextAlignMode = TextAlignMode.LEFT,
    val bold: Boolean = false,
    val letterSpacingEm: Float = 0f,
    val badgeColorHex: Long? = null,
    val cvFieldKey: String? = null
) : DesignLayer

@Serializable
@SerialName("shape")
data class ShapeLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Shape",
    override val xFraction: Float = 0.5f,
    override val yFraction: Float = 0.5f,
    override val widthFraction: Float = 0.35f,
    override val heightFraction: Float = 0.18f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1f,
    override val locked: Boolean = false,
    val kind: ShapeKind = ShapeKind.RECTANGLE,
    val fillColorHex: Long = 0xFFFF5A36,
    val strokeColorHex: Long = 0xFFFFFFFF,
    val strokeWidthDp: Float = 0f,
    val cornerRadiusDp: Float = 12f
) : DesignLayer

@Serializable
@SerialName("image")
data class ImageLayer(
    override val id: String = UUID.randomUUID().toString(),
    override val name: String = "Image",
    override val xFraction: Float = 0.5f,
    override val yFraction: Float = 0.5f,
    override val widthFraction: Float = 0.4f,
    override val heightFraction: Float = 0.35f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1f,
    override val locked: Boolean = false,
    val localFilePath: String? = null,
    val drawableName: String? = null,
    val cornerRadiusDp: Float = 12f,
    val circleCrop: Boolean = false,
    val isCutout: Boolean = false,
    val cvFieldKey: String? = null
) : DesignLayer

@Serializable
data class DesignDocument(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Untitled Design",
    val category: DesignCategory = DesignCategory.GRAPHIC,
    val canvasWidthPx: Int = 1440,
    val canvasHeightPx: Int = 1440,
    val background: CanvasBackground = CanvasBackground(),
    val layers: List<DesignLayer> = emptyList(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val aspectRatio: Float
        get() = (canvasWidthPx.toFloat() / canvasHeightPx.coerceAtLeast(1).toFloat()).coerceIn(0.3f, 3.5f)
}

enum class ExportImageFormat(val extension: String, val mimeType: String, val label: String) {
    PNG("png", "image/png", "PNG (Lossless / Alpha)"),
    JPEG("jpg", "image/jpeg", "JPEG (High Quality)")
}

enum class ExportScale(val multiplier: Float, val label: String, val subtitle: String) {
    STANDARD(1.0f, "1x HD", "Fast social & web"),
    HIGH(1.5f, "1.5x Print", "Crisp sharing & flyers"),
    ULTRA(2.25f, "2.25x Ultra", "3000px+ master export")
}

data class CvQuickFillData(
    val fullName: String = "",
    val roleTitle: String = "",
    val contactInfo: String = "",
    val summary: String = "",
    val experience: String = "",
    val education: String = "",
    val skills: String = ""
)
