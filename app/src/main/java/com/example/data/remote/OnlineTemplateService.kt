package com.example.data.remote

import android.util.Log
import com.example.data.templates.DesignTemplate
import com.example.model.BackgroundStyle
import com.example.model.CanvasBackground
import com.example.model.DesignCategory
import com.example.model.DesignDocument
import com.example.model.DesignFont
import com.example.model.DesignLayer
import com.example.model.ImageLayer
import com.example.model.ShapeKind
import com.example.model.ShapeLayer
import com.example.model.TextAlignMode
import com.example.model.TextLayer
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID

private const val TAG = "OnlineTemplateService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

@Serializable
private data class OnlineTemplatesResponse(
    val templates: List<OnlineTemplateDto> = emptyList()
)

@Serializable
private data class OnlineTemplateDto(
    val title: String = "Studio Edition",
    val subtitle: String = "Curated studio layout",
    val category: String = "GRAPHIC",
    val tag: String = "Curated",
    val backgroundStyle: String = "SOLID",
    val primaryColorHex: String = "#161922",
    val secondaryColorHex: String = "#281B2E",
    val showSubtleGrid: Boolean = false,
    val visualSlot: String = "NONE",
    val visualX: Double = 0.5,
    val visualY: Double = 0.52,
    val visualW: Double = 0.36,
    val visualH: Double = 0.34,
    val shapes: List<OnlineShapeDto> = emptyList(),
    val texts: List<OnlineTextDto> = emptyList()
)

@Serializable
private data class OnlineShapeDto(
    val kind: String = "RECTANGLE",
    val x: Double = 0.5,
    val y: Double = 0.5,
    val w: Double = 0.35,
    val h: Double = 0.2,
    val fillColorHex: String = "#FF5A36",
    val cornerRadiusDp: Double = 12.0
)

@Serializable
private data class OnlineTextDto(
    val text: String = "",
    val x: Double = 0.5,
    val y: Double = 0.5,
    val w: Double = 0.72,
    val h: Double = 0.1,
    val font: String = "PLUS_JAKARTA",
    val fontSizeSp: Double = 18.0,
    val colorHex: String = "#F5F4F0",
    val align: String = "LEFT",
    val bold: Boolean = false,
    val badgeColorHex: String? = null,
    val cvFieldKey: String? = null
)

object OnlineTemplateService {

    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val shapeSchema = Schema.obj(
        properties = mapOf(
            "kind" to Schema.enumeration(
                values = listOf("RECTANGLE", "PILL", "CIRCLE", "LINE", "OUTLINE_BOX"),
                description = "Shape primitive type"
            ),
            "x" to Schema.double(description = "Center X normalized 0.05..0.95"),
            "y" to Schema.double(description = "Center Y normalized 0.05..0.95"),
            "w" to Schema.double(description = "Width normalized 0.02..1.0"),
            "h" to Schema.double(description = "Height normalized 0.004..1.0"),
            "fillColorHex" to Schema.string(description = "Hex color string like #FF5A36 or #33FFFFFF"),
            "cornerRadiusDp" to Schema.double(description = "Corner radius 0..32")
        )
    )

    private val textSchema = Schema.obj(
        properties = mapOf(
            "text" to Schema.string(description = "Display copy for the design"),
            "x" to Schema.double(description = "Center X normalized 0.1..0.9"),
            "y" to Schema.double(description = "Center Y normalized 0.08..0.92"),
            "w" to Schema.double(description = "Text box width normalized 0.25..0.90"),
            "h" to Schema.double(description = "Text box height normalized 0.04..0.40"),
            "font" to Schema.enumeration(
                values = listOf("PLUS_JAKARTA", "PLAYFAIR", "BEBAS_NEUE", "SPACE_GROTESK", "LORA", "JETBRAINS_MONO"),
                description = "Typography family"
            ),
            "fontSizeSp" to Schema.double(description = "Normalized font size 8.5..48.0"),
            "colorHex" to Schema.string(description = "Hex color like #F5F4F0 or #14161D"),
            "align" to Schema.enumeration(values = listOf("LEFT", "CENTER", "RIGHT")),
            "bold" to Schema.boolean(),
            "badgeColorHex" to Schema.string(description = "Optional pill background hex like #FF5A36", nullable = true),
            "cvFieldKey" to Schema.string(description = "Optional CV key: name, role, contact, summary, experience, skills, education", nullable = true)
        ),
        optionalProperties = listOf("badgeColorHex", "cvFieldKey")
    )

    private val templateItemSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short realistic studio template name"),
            "subtitle" to Schema.string(description = "4 to 7 word style summary"),
            "category" to Schema.enumeration(values = listOf("CV", "BANNER", "FLYER", "GRAPHIC")),
            "tag" to Schema.string(description = "Short badge like Curated, Editorial, Fresh, Studio"),
            "backgroundStyle" to Schema.enumeration(values = listOf("SOLID", "LINEAR_GRADIENT", "RADIAL_GLOW")),
            "primaryColorHex" to Schema.string(description = "Hex #RRGGBB"),
            "secondaryColorHex" to Schema.string(description = "Hex #RRGGBB"),
            "showSubtleGrid" to Schema.boolean(),
            "visualSlot" to Schema.enumeration(values = listOf("NONE", "PORTRAIT", "PRODUCT", "STUDIO_HERO")),
            "visualX" to Schema.double(description = "Optional image center X 0.15..0.85"),
            "visualY" to Schema.double(description = "Optional image center Y 0.15..0.85"),
            "visualW" to Schema.double(description = "Optional image width 0.18..0.75"),
            "visualH" to Schema.double(description = "Optional image height 0.14..0.60"),
            "shapes" to Schema.array(items = shapeSchema),
            "texts" to Schema.array(items = textSchema)
        ),
        optionalProperties = listOf("visualX", "visualY", "visualW", "visualH")
    )

    private val catalogSchema = Schema.obj(
        properties = mapOf(
            "templates" to Schema.array(
                items = templateItemSchema,
                description = "Collection of 4 distinct, tasteful graphic design templates"
            )
        )
    )

    private fun buildGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = catalogSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val systemPrompt = content {
        text(
            "You are a senior editorial graphic designer curating a high-end template marketplace " +
                "for CVs, widescreen 16:9 banners, 4:5 flyers/posters, and 1:1 social graphics. " +
                "Design crisp, visually balanced layouts with strong contrast between text and background, " +
                "generous margins, and clean non-overlapping vertical spacing. " +
                "Never mention AI, prompts, or generation in any template title, subtitle, or text."
        )
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildGenerationConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildGenerationConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    suspend fun fetchOnlineTemplates(
        category: DesignCategory?,
        themeFilter: String
    ): List<DesignTemplate> {
        val categoryInstruction = if (category != null) {
            "Create 4 distinct, ready-to-use ${category.label} templates (all with category=${category.name})."
        } else {
            "Create 4 distinct, ready-to-use templates: 1 CV, 1 BANNER, 1 FLYER, and 1 GRAPHIC."
        }
        val styleInstruction = if (themeFilter.isNotBlank()) {
            " Aesthetic focus: ${themeFilter.trim()}."
        } else {
            " Vary the visual directions across modern editorial, bold brutalist, warm luxury paper, and sleek dark studio."
        }
        val prompt = buildString {
            append(categoryInstruction)
            append(styleInstruction)
            append(" Use high-contrast text colors, realistic placeholder copy, balanced shapes, and clean typography. ")
            append("For CV templates, include cvFieldKey values (name, role, contact, summary, experience, skills) and keep body fontSizeSp around 8.5-10.5 and name around 24-28. ")
            append("For BANNER/FLYER/GRAPHIC templates, use bold display headings (26-46sp) and keep all elements inside x=0.12..0.88, y=0.10..0.90.")
        }

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            error("Unable to load online templates right now.")
        }

        return parseTemplatesJson(jsonText)
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary template fetch timed out; trying fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary template fetch hit transient error; trying fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    internal fun parseTemplatesJson(rawJson: String): List<DesignTemplate> {
        val response = jsonParser.decodeFromString<OnlineTemplatesResponse>(rawJson)
        return response.templates.map { item ->
            val templateId = "online_${UUID.randomUUID()}"
            val title = item.title.ifBlank { "Studio Edition" }
            val subtitle = item.subtitle.ifBlank { "Curated studio layout" }
            val category = DesignCategory.entries.firstOrNull {
                it.name.equals(item.category, ignoreCase = true)
            } ?: DesignCategory.GRAPHIC
            val tag = item.tag.ifBlank { "Curated" }

            val bgStyle = BackgroundStyle.entries.firstOrNull {
                it.name.equals(item.backgroundStyle, ignoreCase = true)
            } ?: BackgroundStyle.SOLID
            val primaryBg = parseColorHex(item.primaryColorHex, 0xFF161922)
            val secondaryBg = parseColorHex(item.secondaryColorHex, 0xFF281B2E)

            val layers = mutableListOf<DesignLayer>()

            item.shapes.forEachIndexed { sIdx, s ->
                val kind = ShapeKind.entries.firstOrNull {
                    it.name.equals(s.kind, ignoreCase = true)
                } ?: ShapeKind.RECTANGLE
                layers.add(
                    ShapeLayer(
                        id = "${templateId}_s$sIdx",
                        name = kind.label,
                        xFraction = s.x.toFloat().coerceIn(0.02f, 0.98f),
                        yFraction = s.y.toFloat().coerceIn(0.02f, 0.98f),
                        widthFraction = s.w.toFloat().coerceIn(0.01f, 1.0f),
                        heightFraction = s.h.toFloat().coerceIn(0.004f, 1.0f),
                        kind = kind,
                        fillColorHex = parseColorHex(s.fillColorHex, 0xFFFF5A36),
                        cornerRadiusDp = s.cornerRadiusDp.toFloat().coerceIn(0f, 40f)
                    )
                )
            }

            val visualSlot = item.visualSlot.uppercase()
            val drawableName = when (visualSlot) {
                "PORTRAIT" -> "img_sample_portrait"
                "PRODUCT" -> "img_sample_product"
                "STUDIO_HERO" -> "img_studio_hero"
                else -> null
            }
            if (drawableName != null) {
                layers.add(
                    ImageLayer(
                        id = "${templateId}_img",
                        name = "Feature Visual",
                        xFraction = item.visualX.toFloat().coerceIn(0.12f, 0.88f),
                        yFraction = item.visualY.toFloat().coerceIn(0.12f, 0.88f),
                        widthFraction = item.visualW.toFloat().coerceIn(0.15f, 0.85f),
                        heightFraction = item.visualH.toFloat().coerceIn(0.12f, 0.70f),
                        drawableName = drawableName,
                        circleCrop = visualSlot == "PORTRAIT",
                        cornerRadiusDp = 16f,
                        cvFieldKey = if (category == DesignCategory.CV && visualSlot == "PORTRAIT") "photo" else null
                    )
                )
            }

            item.texts.forEachIndexed { tIdx, t ->
                val text = t.text.trim()
                if (text.isNotEmpty()) {
                    val font = DesignFont.entries.firstOrNull {
                        it.name.equals(t.font, ignoreCase = true)
                    } ?: DesignFont.PLUS_JAKARTA
                    val align = TextAlignMode.entries.firstOrNull {
                        it.name.equals(t.align, ignoreCase = true)
                    } ?: TextAlignMode.LEFT
                    val badgeColor = t.badgeColorHex
                        ?.takeIf { it.isNotBlank() && it != "null" }
                        ?.let { parseColorHex(it, 0xFFFF5A36) }
                    val cvKey = t.cvFieldKey?.takeIf { it.isNotBlank() && it != "null" }

                    layers.add(
                        TextLayer(
                            id = "${templateId}_t$tIdx",
                            name = text.lineSequence().firstOrNull()?.take(16) ?: "Text",
                            xFraction = t.x.toFloat().coerceIn(0.08f, 0.92f),
                            yFraction = t.y.toFloat().coerceIn(0.06f, 0.94f),
                            widthFraction = t.w.toFloat().coerceIn(0.20f, 0.94f),
                            heightFraction = t.h.toFloat().coerceIn(0.03f, 0.50f),
                            text = text,
                            font = font,
                            fontSizeSp = t.fontSizeSp.toFloat().coerceIn(8f, 52f),
                            colorHex = parseColorHex(t.colorHex, 0xFFF5F4F0),
                            align = align,
                            bold = t.bold,
                            badgeColorHex = badgeColor,
                            cvFieldKey = cvKey
                        )
                    )
                }
            }

            DesignTemplate(
                id = templateId,
                title = title,
                subtitle = subtitle,
                category = category,
                tag = tag,
                buildDocument = {
                    DesignDocument(
                        id = UUID.randomUUID().toString(),
                        title = title,
                        category = category,
                        canvasWidthPx = category.defaultWidthPx,
                        canvasHeightPx = category.defaultHeightPx,
                        background = CanvasBackground(
                            style = bgStyle,
                            primaryColorHex = primaryBg,
                            secondaryColorHex = secondaryBg,
                            showSubtleGrid = item.showSubtleGrid
                        ),
                        layers = layers
                    )
                }
            )
        }
    }

    internal fun parseColorHex(hex: String?, fallback: Long): Long {
        val cleaned = hex?.trim()?.removePrefix("#").orEmpty()
        if (cleaned.length != 6 && cleaned.length != 8) return fallback
        val parsed = cleaned.toLongOrNull(16) ?: return fallback
        return if (cleaned.length == 6) (0xFF000000L or parsed) else parsed
    }
}
