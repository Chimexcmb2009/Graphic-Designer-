package com.example.data.templates

import com.example.model.BackgroundStyle
import com.example.model.CanvasBackground
import com.example.model.CvQuickFillData
import com.example.model.DesignCategory
import com.example.model.DesignDocument
import com.example.model.DesignFont
import com.example.model.ImageLayer
import com.example.model.ShapeKind
import com.example.model.ShapeLayer
import com.example.model.TextAlignMode
import com.example.model.TextLayer
import java.util.UUID

data class DesignTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: DesignCategory,
    val tag: String,
    val buildDocument: () -> DesignDocument
)

object TemplateCatalog {

    private val onlineTemplateCache = mutableMapOf<String, DesignTemplate>()

    fun registerOnlineTemplates(templates: List<DesignTemplate>) {
        synchronized(onlineTemplateCache) {
            templates.forEach { onlineTemplateCache[it.id] = it }
        }
    }

    fun findTemplateById(id: String): DesignTemplate? {
        allTemplates.firstOrNull { it.id == id }?.let { return it }
        return synchronized(onlineTemplateCache) { onlineTemplateCache[id] }
    }

    val allTemplates: List<DesignTemplate> = listOf(
        // ==================== CV & RESUME ====================
        DesignTemplate(
            id = "cv_executive_editorial",
            title = "Executive Editorial CV",
            subtitle = "Two-column obsidian & ivory layout",
            category = DesignCategory.CV,
            tag = "Popular"
        ) {
            DesignDocument(
                id = UUID.randomUUID().toString(),
                title = "Executive Editorial CV",
                category = DesignCategory.CV,
                canvasWidthPx = 1240,
                canvasHeightPx = 1754,
                background = CanvasBackground(
                    style = BackgroundStyle.SOLID,
                    primaryColorHex = 0xFFF7F5F0
                ),
                layers = listOf(
                    ShapeLayer(
                        id = "cv1_sidebar",
                        name = "Dark Sidebar",
                        xFraction = 0.17f,
                        yFraction = 0.5f,
                        widthFraction = 0.34f,
                        heightFraction = 1.0f,
                        kind = ShapeKind.RECTANGLE,
                        fillColorHex = 0xFF151822,
                        cornerRadiusDp = 0f
                    ),
                    ShapeLayer(
                        id = "cv1_accent",
                        name = "Coral Stripe",
                        xFraction = 0.34f,
                        yFraction = 0.5f,
                        widthFraction = 0.012f,
                        heightFraction = 1.0f,
                        kind = ShapeKind.RECTANGLE,
                        fillColorHex = 0xFFFF5A36,
                        cornerRadiusDp = 0f
                    ),
                    ImageLayer(
                        id = "cv1_photo",
                        name = "Profile Photo",
                        xFraction = 0.17f,
                        yFraction = 0.14f,
                        widthFraction = 0.22f,
                        heightFraction = 0.155f,
                        drawableName = "img_sample_portrait",
                        circleCrop = true,
                        cvFieldKey = "photo"
                    ),
                    TextLayer(
                        id = "cv1_contact_hdr",
                        name = "Contact Header",
                        xFraction = 0.17f,
                        yFraction = 0.27f,
                        widthFraction = 0.26f,
                        heightFraction = 0.04f,
                        text = "CONTACT",
                        font = DesignFont.JETBRAINS_MONO,
                        fontSizeSp = 9.5f,
                        colorHex = 0xFFFFB547,
                        bold = true,
                        letterSpacingEm = 0.12f
                    ),
                    TextLayer(
                        id = "cv1_contact",
                        name = "Contact Info",
                        xFraction = 0.17f,
                        yFraction = 0.35f,
                        widthFraction = 0.26f,
                        heightFraction = 0.12f,
                        text = "maya.lin@studio.io\n+1 (415) 890-4421\nSan Francisco, CA\nportfolio.mayalin.design",
                        font = DesignFont.PLUS_JAKARTA,
                        fontSizeSp = 8.5f,
                        colorHex = 0xFFE6E8EF,
                        cvFieldKey = "contact"
                    ),
                    TextLayer(
                        id = "cv1_skills_hdr",
                        name = "Skills Header",
                        xFraction = 0.17f,
                        yFraction = 0.48f,
                        widthFraction = 0.26f,
                        heightFraction = 0.04f,
                        text = "CORE SKILLS",
                        font = DesignFont.JETBRAINS_MONO,
                        fontSizeSp = 9.5f,
                        colorHex = 0xFFFFB547,
                        bold = true,
                        letterSpacingEm = 0.12f
                    ),
                    TextLayer(
                        id = "cv1_skills",
                        name = "Skills List",
                        xFraction = 0.17f,
                        yFraction = 0.60f,
                        widthFraction = 0.26f,
                        heightFraction = 0.20f,
                        text = "• Brand Systems\n• Editorial Direction\n• Design Ops & Figma\n• Motion Prototyping\n• Print & Packaging\n• Team Leadership",
                        font = DesignFont.PLUS_JAKARTA,
                        fontSizeSp = 8.8f,
                        colorHex = 0xFFD0D4E0,
                        cvFieldKey = "skills"
                    ),
                    TextLayer(
                        id = "cv1_edu_hdr",
                        name = "Education Header",
                        xFraction = 0.17f,
                        yFraction = 0.77f,
                        widthFraction = 0.26f,
                        heightFraction = 0.04f,
                        text = "EDUCATION",
                        font = DesignFont.JETBRAINS_MONO,
                        fontSizeSp = 9.5f,
                        colorHex = 0xFFFFB547,
                        bold = true,
                        letterSpacingEm = 0.12f
                    ),
                    TextLayer(
                        id = "cv1_edu",
                        name = "Education",
                        xFraction = 0.17f,
                        yFraction = 0.85f,
                        widthFraction = 0.26f,
                        heightFraction = 0.12f,
                        text = "BFA Graphic Design\nRISD, 2018\nSumma Cum Laude",
                        font = DesignFont.PLUS_JAKARTA,
                        fontSizeSp = 8.5f,
                        colorHex = 0xFFD0D4E0,
                        cvFieldKey = "education"
                    ),
                    TextLayer(
                        id = "cv1_name",
                        name = "Full Name",
                        xFraction = 0.67f,
                        yFraction = 0.10f,
                        widthFraction = 0.56f,
                        heightFraction = 0.08f,
                        text = "Maya Lin",
                        font = DesignFont.PLAYFAIR,
                        fontSizeSp = 28f,
                        colorHex = 0xFF14161D,
                        bold = true,
                        cvFieldKey = "name"
                    ),
                    TextLayer(
                        id = "cv1_role",
                        name = "Role Title",
                        xFraction = 0.67f,
                        yFraction = 0.17f,
                        widthFraction = 0.56f,
                        heightFraction = 0.04f,
                        text = "SENIOR BRAND & PRODUCT DESIGNER",
                        font = DesignFont.JETBRAINS_MONO,
                        fontSizeSp = 9.5f,
                        colorHex = 0xFFD93F1E,
                        bold = true,
                        letterSpacingEm = 0.08f,
                        cvFieldKey = "role"
                    ),
                    ShapeLayer(
                        id = "cv1_div1",
                        name = "Divider",
                        xFraction = 0.67f,
                        yFraction = 0.21f,
                        widthFraction = 0.56f,
                        heightFraction = 0.004f,
                        kind = ShapeKind.LINE,
                        fillColorHex = 0xFFD5D0C5
                    ),
                    TextLayer(
                        id = "cv1_summary_hdr",
                        name = "Profile Header",
                        xFraction = 0.67f,
                        yFraction = 0.25f,
                        widthFraction = 0.56f,
                        heightFraction = 0.04f,
                        text = "PROFILE",
                        font = DesignFont.SPACE_GROTESK,
                        fontSizeSp = 11f,
                        colorHex = 0xFF14161D,
                        bold = true,
                        letterSpacingEm = 0.06f
                    ),
                    TextLayer(
                        id = "cv1_summary",
                        name = "Summary",
                        xFraction = 0.67f,
                        yFraction = 0.34f,
                        widthFraction = 0.56f,
                        heightFraction = 0.14f,
                        text = "Design lead with 7+ years crafting cohesive visual identities, editorial campaigns, and high-converting digital products for global consumer brands.",
                        font = DesignFont.LORA,
                        fontSizeSp = 9.5f,
                        colorHex = 0xFF3E424E,
                        cvFieldKey = "summary"
                    ),
                    TextLayer(
                        id = "cv1_exp_hdr",
                        name = "Experience Header",
                        xFraction = 0.67f,
                        yFraction = 0.46f,
                        widthFraction = 0.56f,
                        heightFraction = 0.04f,
                        text = "EXPERIENCE",
                        font = DesignFont.SPACE_GROTESK,
                        fontSizeSp = 11f,
                        colorHex = 0xFF14161D,
                        bold = true,
                        letterSpacingEm = 0.06f
                    ),
                    TextLayer(
                        id = "cv1_exp",
                        name = "Experience",
                        xFraction = 0.67f,
                        yFraction = 0.69f,
                        widthFraction = 0.56f,
                        heightFraction = 0.38f,
                        text = "Principal Brand Designer — Atelier Labs\n2023 – Present\n• Directed cross-platform rebrand increasing conversion 38%.\n• Built scalable component library across mobile and print.\n\nSenior Visual Designer — Northstar Studio\n2020 – 2023\n• Shipped 40+ campaign flyers, launch banners, and packaging.\n• Mentored 5 junior designers in typography and layout craft.\n\nProduct Designer — Forma Collective\n2018 – 2020\n• Designed responsive web and editorial storytelling tools.",
                        font = DesignFont.PLUS_JAKARTA,
                        fontSizeSp = 8.8f,
                        colorHex = 0xFF2B2E38,
                        cvFieldKey = "experience"
                    )
                )
            )
        },

        DesignTemplate(
            id = "cv_minimal_tech",
            title = "Minimalist Tech CV",
            subtitle = "Crisp monochrome grid with mint badge",
            category = DesignCategory.CV,
            tag = "ATS Clean"
        ) {
            DesignDocument(
                id = UUID.randomUUID().toString(),
                title = "Minimalist Tech CV",
                category = DesignCategory.CV,
                canvasWidthPx = 1240,
                canvasHeightPx = 1754,
                background = CanvasBackground(
                    style = BackgroundStyle.SOLID,
                    primaryColorHex = 0xFFFFFFFF
                ),
                layers = listOf(
                    ShapeLayer(
                        id = "cv2_topbar",
                        name = "Top Accent",
                        xFraction = 0.5f,
                        yFraction = 0.012f,
                        widthFraction = 1.0f,
                        heightFraction = 0.024f,
                        kind = ShapeKind.RECTANGLE,
                        fillColorHex = 0xFF0E1015,
                        cornerRadiusDp = 0f
                    ),
                    TextLayer(
                        id = "cv2_name",
                        name = "Full Name",
                        xFraction = 0.36f,
                        yFraction = 0.09f,
                        widthFraction = 0.58f,
                        heightFraction = 0.07f,
                        text = "DAVID OKAFOR",
                        font = DesignFont.SPACE_GROTESK,
                        fontSizeSp = 24f,
                        colorHex = 0xFF11131A,
                        bold = true,
                        cvFieldKey = "name"
                    ),
                    TextLayer(
                        id = "cv2_role",
                        name = "Role Badge",
                        xFraction = 0.31f,
                        yFraction = 0.155f,
                        widthFraction = 0.48f,
                        heightFraction = 0.045f,
                        text = "STAFF ANDROID & SYSTEMS ENGINEER",
                        font = DesignFont.JETBRAINS_MONO,
                        fontSizeSp = 9f,
                        colorHex = 0xFF0A4D34,
                        bold = true,
                        badgeColorHex = 0xFFC7F7E3,
                        cvFieldKey = "role"
                    ),
                    ImageLayer(
                        id = "cv2_photo",
                        name = "Portrait",
                        xFraction = 0.83f,
                        yFraction = 0.125f,
                        widthFraction = 0.18f,
                        heightFraction = 0.13f,
                        drawableName = "img_sample_portrait",
                        cornerRadiusDp = 16f,
                        cvFieldKey = "photo"
                    ),
                    TextLayer(
                        id = "cv2_contact",
                        name = "Contact",
                        xFraction = 0.5f,
                        yFraction = 0.225f,
                        widthFraction = 0.86f,
                        heightFraction = 0.04f,
                        text = "david.okafor@devmail.io  •  github.com/dokafor  •  Austin, TX  •  +1 512 401 9912",
                        font = DesignFont.JETBRAINS_MONO,
                        fontSizeSp = 8.2f,
                        colorHex = 0xFF4F5565,
                        cvFieldKey = "contact"
                    ),
                    ShapeLayer(
                        id = "cv2_div",
                        name = "Divider",
                        xFraction = 0.5f,
                        yFraction = 0.26f,
                        widthFraction = 0.86f,
                        heightFraction = 0.004f,
                        kind = ShapeKind.LINE,
                        fillColorHex = 0xFFE2E5EC
                    ),
                    TextLayer(
                        id = "cv2_sum_hdr",
                        name = "Summary Header",
                        xFraction = 0.5f,
                        yFraction = 0.295f,
                        widthFraction = 0.86f,
                        heightFraction = 0.035f,
                        text = "01 / SUMMARY",
                        font = DesignFont.JETBRAINS_MONO,
                        fontSizeSp = 9.5f,
                        colorHex = 0xFF007A4D,
                        bold = true
                    ),
                    TextLayer(
                        id = "cv2_sum",
                        name = "Summary",
                        xFraction = 0.5f,
                        yFraction = 0.36f,
                        widthFraction = 0.86f,
                        heightFraction = 0.09f,
                        text = "Mobile architect specializing in Jetpack Compose, offline-first SQLite pipelines, and real-time computer vision on Android.",
                        font = DesignFont.PLUS_JAKARTA,
                        fontSizeSp = 9.8f,
                        colorHex = 0xFF202430,
                        cvFieldKey = "summary"
                    ),
                    TextLayer(
                        id = "cv2_exp_hdr",
                        name = "Experience Header",
                        xFraction = 0.5f,
                        yFraction = 0.44f,
                        widthFraction = 0.86f,
                        heightFraction = 0.035f,
                        text = "02 / EXPERIENCE",
                        font = DesignFont.JETBRAINS_MONO,
                        fontSizeSp = 9.5f,
                        colorHex = 0xFF007A4D,
                        bold = true
                    ),
                    TextLayer(
                        id = "cv2_exp",
                        name = "Experience",
                        xFraction = 0.5f,
                        yFraction = 0.58f,
                        widthFraction = 0.86f,
                        heightFraction = 0.24f,
                        text = "Staff Android Engineer — Velocity Studio (2022 – Present)\n• Architected modular Compose canvas engine serving 1.2M creators.\n• Reduced bitmap export latency by 62% with zero-copy rendering.\n\nSenior Mobile Developer — PixelForge (2019 – 2022)\n• Built ML Kit image segmentation and local MediaStore export flows.",
                        font = DesignFont.PLUS_JAKARTA,
                        fontSizeSp = 9.2f,
                        colorHex = 0xFF252936,
                        cvFieldKey = "experience"
                    ),
                    TextLayer(
                        id = "cv2_skills_hdr",
                        name = "Skills Header",
                        xFraction = 0.5f,
                        yFraction = 0.74f,
                        widthFraction = 0.86f,
                        heightFraction = 0.035f,
                        text = "03 / STACK & EDUCATION",
                        font = DesignFont.JETBRAINS_MONO,
                        fontSizeSp = 9.5f,
                        colorHex = 0xFF007A4D,
                        bold = true
                    ),
                    TextLayer(
                        id = "cv2_skills",
                        name = "Skills",
                        xFraction = 0.5f,
                        yFraction = 0.81f,
                        widthFraction = 0.86f,
                        heightFraction = 0.09f,
                        text = "Kotlin • Jetpack Compose • Coroutines & Flow • Room • ML Kit • Gradle KTS • CI/CD",
                        font = DesignFont.PLUS_JAKARTA,
                        fontSizeSp = 9.4f,
                        colorHex = 0xFF1A1D26,
                        bold = true,
                        cvFieldKey = "skills"
                    ),
                    TextLayer(
                        id = "cv2_edu",
                        name = "Education",
                        xFraction = 0.5f,
                        yFraction = 0.89f,
                        widthFraction = 0.86f,
                        heightFraction = 0.07f,
                        text = "B.S. Computer Science — University of Texas at Austin (2015 – 2019)",
                        font = DesignFont.PLUS_JAKARTA,
                        fontSizeSp = 9f,
                        colorHex = 0xFF4F5565,
                        cvFieldKey = "education"
                    )
                )
            )
        },

        DesignTemplate(
            id = "cv_creative_coral",
            title = "Creative Director CV",
            subtitle = "Bold coral header block & modern serif",
            category = DesignCategory.CV,
            tag = "Studio"
        ) {
            DesignDocument(
                id = UUID.randomUUID().toString(),
                title = "Creative Director CV",
                category = DesignCategory.CV,
                canvasWidthPx = 1240,
                canvasHeightPx = 1754,
                background = CanvasBackground(
                    style = BackgroundStyle.SOLID,
                    primaryColorHex = 0xFFFAF7F2
                ),
                layers = listOf(
                    ShapeLayer(
                        id = "cv3_hero_bg",
                        name = "Hero Block",
                        xFraction = 0.5f,
                        yFraction = 0.13f,
                        widthFraction = 1.0f,
                        heightFraction = 0.26f,
                        kind = ShapeKind.RECTANGLE,
                        fillColorHex = 0xFFFF5A36,
                        cornerRadiusDp = 0f
                    ),
                    ImageLayer(
                        id = "cv3_photo",
                        name = "Portrait",
                        xFraction = 0.19f,
                        yFraction = 0.14f,
                        widthFraction = 0.22f,
                        heightFraction = 0.16f,
                        drawableName = "img_sample_portrait",
                        circleCrop = true,
                        cvFieldKey = "photo"
                    ),
                    TextLayer(
                        id = "cv3_name",
                        name = "Name",
                        xFraction = 0.62f,
                        yFraction = 0.10f,
                        widthFraction = 0.58f,
                        heightFraction = 0.08f,
                        text = "Clara Vance",
                        font = DesignFont.PLAYFAIR,
                        fontSizeSp = 27f,
                        colorHex = 0xFFFFFFFF,
                        bold = true,
                        cvFieldKey = "name"
                    ),
                    TextLayer(
                        id = "cv3_role",
                        name = "Role",
                        xFraction = 0.62f,
                        yFraction = 0.165f,
                        widthFraction = 0.58f,
                        heightFraction = 0.04f,
                        text = "CREATIVE DIRECTOR & ART LEAD",
                        font = DesignFont.SPACE_GROTESK,
                        fontSizeSp = 10f,
                        colorHex = 0xFF14161D,
                        bold = true,
                        letterSpacingEm = 0.08f,
                        cvFieldKey = "role"
                    ),
                    TextLayer(
                        id = "cv3_contact",
                        name = "Contact",
                        xFraction = 0.62f,
                        yFraction = 0.215f,
                        widthFraction = 0.58f,
                        heightFraction = 0.05f,
                        text = "clara@vanceatelier.com  •  London, UK  •  @claravance",
                        font = DesignFont.PLUS_JAKARTA,
                        fontSizeSp = 8.5f,
                        colorHex = 0xFFFFEFEA,
                        cvFieldKey = "contact"
                    ),
                    TextLayer(
                        id = "cv3_sum",
                        name = "Summary",
                        xFraction = 0.5f,
                        yFraction = 0.34f,
                        widthFraction = 0.86f,
                        heightFraction = 0.10f,
                        text = "Award-winning creative director blending print typography, campaign photography, and spatial brand storytelling for fashion and cultural institutions.",
                        font = DesignFont.LORA,
                        fontSizeSp = 10.5f,
                        colorHex = 0xFF1E222E,
                        cvFieldKey = "summary"
                    ),
                    ShapeLayer(
                        id = "cv3_card",
                        name = "Skills Card",
                        xFraction = 0.5f,
                        yFraction = 0.49f,
                        widthFraction = 0.86f,
                        heightFraction = 0.13f,
                        kind = ShapeKind.RECTANGLE,
                        fillColorHex = 0xFFEDE8DF,
                        cornerRadiusDp = 14f
                    ),
                    TextLayer(
                        id = "cv3_skills",
                        name = "Skills",
                        xFraction = 0.5f,
                        yFraction = 0.49f,
                        widthFraction = 0.78f,
                        heightFraction = 0.10f,
                        text = "DISCIPLINES: Art Direction • Print & Poster Design • Editorial Typography • Brand Identity • Set Styling",
                        font = DesignFont.SPACE_GROTESK,
                        fontSizeSp = 9.5f,
                        colorHex = 0xFF14161D,
                        bold = true,
                        cvFieldKey = "skills"
                    ),
                    TextLayer(
                        id = "cv3_exp",
                        name = "Experience",
                        xFraction = 0.5f,
                        yFraction = 0.71f,
                        widthFraction = 0.86f,
                        heightFraction = 0.24f,
                        text = "SELECTED EXPERIENCE\n\nCreative Director — Vance Atelier (2021 – Present)\nLed global visual campaigns, exhibition flyers, and print lookbooks.\n\nSenior Art Director — Monograph Press (2018 – 2021)\nDirected 18 editorial issues and visual identity launches.",
                        font = DesignFont.PLUS_JAKARTA,
                        fontSizeSp = 9.2f,
                        colorHex = 0xFF282C38,
                        cvFieldKey = "experience"
                    ),
                    TextLayer(
                        id = "cv3_edu",
                        name = "Education",
                        xFraction = 0.5f,
                        yFraction = 0.89f,
                        widthFraction = 0.86f,
                        heightFraction = 0.06f,
                        text = "MA Visual Communication — Royal College of Art, London",
                        font = DesignFont.JETBRAINS_MONO,
                        fontSizeSp = 8.8f,
                        colorHex = 0xFFD93F1E,
                        bold = true,
                        cvFieldKey = "education"
                    )
                )
            )
        },

        // ==================== BANNER DESIGN ====================
        DesignTemplate(
            id = "banner_product_launch",
            title = "Product Launch Banner",
            subtitle = "16:9 widescreen hero with studio frame",
            category = DesignCategory.BANNER,
            tag = "16:9 HD"
        ) {
            DesignDocument(
                id = UUID.randomUUID().toString(),
                title = "Product Launch Banner",
                category = DesignCategory.BANNER,
                canvasWidthPx = 1920,
                canvasHeightPx = 1080,
                background = CanvasBackground(
                    style = BackgroundStyle.LINEAR_GRADIENT,
                    primaryColorHex = 0xFF11131B,
                    secondaryColorHex = 0xFF2B1C22,
                    angleDegrees = 120f,
                    showSubtleGrid = true
                ),
                layers = listOf(
                    ShapeLayer(
                        id = "bn1_glow",
                        name = "Accent Circle",
                        xFraction = 0.77f,
                        yFraction = 0.52f,
                        widthFraction = 0.42f,
                        heightFraction = 0.74f,
                        kind = ShapeKind.CIRCLE,
                        fillColorHex = 0x33FF5A36
                    ),
                    ImageLayer(
                        id = "bn1_prod",
                        name = "Product Image",
                        xFraction = 0.77f,
                        yFraction = 0.50f,
                        widthFraction = 0.34f,
                        heightFraction = 0.66f,
                        drawableName = "img_sample_product",
                        cornerRadiusDp = 20f
                    ),
                    TextLayer(
                        id = "bn1_tag",
                        name = "Tag Pill",
                        xFraction = 0.24f,
                        yFraction = 0.22f,
                        widthFraction = 0.30f,
                        heightFraction = 0.08f,
                        text = "NEW COLLECTION 2026",
                        font = DesignFont.JETBRAINS_MONO,
                        fontSizeSp = 10f,
                        colorHex = 0xFF11131B,
                        align = TextAlignMode.CENTER,
                        bold = true,
                        badgeColorHex = 0xFFFFB547
                    ),
                    TextLayer(
                        id = "bn1_title",
                        name = "Hero Title",
                        xFraction = 0.33f,
                        yFraction = 0.48f,
                        widthFraction = 0.52f,
                        heightFraction = 0.34f,
                        text = "SCULPTED\nBY FORM",
                        font = DesignFont.BEBAS_NEUE,
                        fontSizeSp = 44f,
                        colorHex = 0xFFF5F4F0,
                        letterSpacingEm = 0.04f
                    ),
                    TextLayer(
                        id = "bn1_sub",
                        name = "Subtitle",
                        xFraction = 0.33f,
                        yFraction = 0.76f,
                        widthFraction = 0.50f,
                        heightFraction = 0.14f,
                        text = "Hand-finished matte ceramics & modern studio objects. Limited seasonal drop.",
                        font = DesignFont.PLUS_JAKARTA,
                        fontSizeSp = 12.5f,
                        colorHex = 0xFFC8CDD9
                    )
                )
            )
        },

        DesignTemplate(
            id = "banner_creator_channel",
            title = "Creator Channel Banner",
            subtitle = "YouTube & LinkedIn cover with portrait",
            category = DesignCategory.BANNER,
            tag = "Creator"
        ) {
            DesignDocument(
                id = UUID.randomUUID().toString(),
                title = "Creator Channel Banner",
                category = DesignCategory.BANNER,
                canvasWidthPx = 1920,
                canvasHeightPx = 1080,
                background = CanvasBackground(
                    style = BackgroundStyle.RADIAL_GLOW,
                    primaryColorHex = 0xFF0E1015,
                    secondaryColorHex = 0xFF3A1D1B
                ),
                layers = listOf(
                    ShapeLayer(
                        id = "bn2_ring",
                        name = "Frame Ring",
                        xFraction = 0.24f,
                        yFraction = 0.50f,
                        widthFraction = 0.31f,
                        heightFraction = 0.55f,
                        kind = ShapeKind.OUTLINE_BOX,
                        fillColorHex = 0xFFFF5A36,
                        strokeWidthDp = 3f,
                        cornerRadiusDp = 28f
                    ),
                    ImageLayer(
                        id = "bn2_portrait",
                        name = "Creator Portrait",
                        xFraction = 0.22f,
                        yFraction = 0.50f,
                        widthFraction = 0.28f,
                        heightFraction = 0.52f,
                        drawableName = "img_sample_portrait",
                        cornerRadiusDp = 24f
                    ),
                    TextLayer(
                        id = "bn2_name",
                        name = "Channel Name",
                        xFraction = 0.65f,
                        yFraction = 0.38f,
                        widthFraction = 0.50f,
                        heightFraction = 0.18f,
                        text = "STUDIO DIALOGUES",
                        font = DesignFont.SPACE_GROTESK,
                        fontSizeSp = 30f,
                        colorHex = 0xFFF5F4F0,
                        bold = true
                    ),
                    TextLayer(
                        id = "bn2_desc",
                        name = "Tagline",
                        xFraction = 0.65f,
                        yFraction = 0.56f,
                        widthFraction = 0.50f,
                        heightFraction = 0.14f,
                        text = "Weekly deep dives on branding, typography & visual systems.",
                        font = DesignFont.LORA,
                        fontSizeSp = 13.5f,
                        colorHex = 0xFFDADDE6
                    ),
                    TextLayer(
                        id = "bn2_cta",
                        name = "CTA Pill",
                        xFraction = 0.56f,
                        yFraction = 0.74f,
                        widthFraction = 0.32f,
                        heightFraction = 0.08f,
                        text = "NEW EPISODES EVERY TUESDAY",
                        font = DesignFont.JETBRAINS_MONO,
                        fontSizeSp = 9.5f,
                        colorHex = 0xFFFFFFFF,
                        align = TextAlignMode.CENTER,
                        bold = true,
                        badgeColorHex = 0xFFFF5A36
                    )
                )
            )
        },

        DesignTemplate(
            id = "banner_sale_promo",
            title = "Flash Sale Promo Banner",
            subtitle = "High-contrast retail promo layout",
            category = DesignCategory.BANNER,
            tag = "Promo"
        ) {
            DesignDocument(
                id = UUID.randomUUID().toString(),
                title = "Flash Sale Banner",
                category = DesignCategory.BANNER,
                canvasWidthPx = 1920,
                canvasHeightPx = 1080,
                background = CanvasBackground(
                    style = BackgroundStyle.SOLID,
                    primaryColorHex = 0xFFF6F2E9
                ),
                layers = listOf(
                    ShapeLayer(
                        id = "bn3_right",
                        name = "Dark Panel",
                        xFraction = 0.78f,
                        yFraction = 0.5f,
                        widthFraction = 0.44f,
                        heightFraction = 1.0f,
                        kind = ShapeKind.RECTANGLE,
                        fillColorHex = 0xFF14161D,
                        cornerRadiusDp = 0f
                    ),
                    TextLayer(
                        id = "bn3_kicker",
                        name = "Kicker",
                        xFraction = 0.30f,
                        yFraction = 0.25f,
                        widthFraction = 0.46f,
                        heightFraction = 0.08f,
                        text = "WEEKEND STUDIO ARCHIVE",
                        font = DesignFont.JETBRAINS_MONO,
                        fontSizeSp = 11f,
                        colorHex = 0xFFD93F1E,
                        bold = true,
                        letterSpacingEm = 0.1f
                    ),
                    TextLayer(
                        id = "bn3_big",
                        name = "Offer Headline",
                        xFraction = 0.30f,
                        yFraction = 0.52f,
                        widthFraction = 0.48f,
                        heightFraction = 0.36f,
                        text = "UP TO\n40% OFF",
                        font = DesignFont.BEBAS_NEUE,
                        fontSizeSp = 48f,
                        colorHex = 0xFF14161D
                    ),
                    TextLayer(
                        id = "bn3_code",
                        name = "Promo Code",
                        xFraction = 0.24f,
                        yFraction = 0.79f,
                        widthFraction = 0.32f,
                        heightFraction = 0.09f,
                        text = "CODE: CRAFT40",
                        font = DesignFont.JETBRAINS_MONO,
                        fontSizeSp = 11f,
                        colorHex = 0xFFFFFFFF,
                        align = TextAlignMode.CENTER,
                        bold = true,
                        badgeColorHex = 0xFF14161D
                    ),
                    TextLayer(
                        id = "bn3_right_txt",
                        name = "Side Label",
                        xFraction = 0.78f,
                        yFraction = 0.50f,
                        widthFraction = 0.32f,
                        heightFraction = 0.30f,
                        text = "LIMITED\nEDITION\nPRINT\nSERIES",
                        font = DesignFont.PLAYFAIR,
                        fontSizeSp = 22f,
                        colorHex = 0xFFFFB547,
                        align = TextAlignMode.CENTER,
                        bold = true
                    )
                )
            )
        },

        // ==================== FLYER & POSTER ====================
        DesignTemplate(
            id = "flyer_design_summit",
            title = "Design Summit Flyer",
            subtitle = "4:5 speaker event poster",
            category = DesignCategory.FLYER,
            tag = "Event"
        ) {
            DesignDocument(
                id = UUID.randomUUID().toString(),
                title = "Design Summit Flyer",
                category = DesignCategory.FLYER,
                canvasWidthPx = 1080,
                canvasHeightPx = 1350,
                background = CanvasBackground(
                    style = BackgroundStyle.RADIAL_GLOW,
                    primaryColorHex = 0xFF12141C,
                    secondaryColorHex = 0xFF3E1C1A,
                    showSubtleGrid = true
                ),
                layers = listOf(
                    TextLayer(
                        id = "fl1_badge",
                        name = "Date Pill",
                        xFraction = 0.5f,
                        yFraction = 0.09f,
                        widthFraction = 0.52f,
                        heightFraction = 0.05f,
                        text = "OCT 24  •  SAN FRANCISCO",
                        font = DesignFont.JETBRAINS_MONO,
                        fontSizeSp = 10.5f,
                        colorHex = 0xFF12141C,
                        align = TextAlignMode.CENTER,
                        bold = true,
                        badgeColorHex = 0xFFFFB547
                    ),
                    TextLayer(
                        id = "fl1_title",
                        name = "Main Headline",
                        xFraction = 0.5f,
                        yFraction = 0.24f,
                        widthFraction = 0.86f,
                        heightFraction = 0.20f,
                        text = "FUTURE\nOF CRAFT",
                        font = DesignFont.BEBAS_NEUE,
                        fontSizeSp = 54f,
                        colorHex = 0xFFF5F4F0,
                        align = TextAlignMode.CENTER,
                        letterSpacingEm = 0.04f
                    ),
                    ShapeLayer(
                        id = "fl1_circle_bg",
                        name = "Backdrop Ring",
                        xFraction = 0.5f,
                        yFraction = 0.54f,
                        widthFraction = 0.58f,
                        heightFraction = 0.46f,
                        kind = ShapeKind.CIRCLE,
                        fillColorHex = 0xFFFF5A36
                    ),
                    ImageLayer(
                        id = "fl1_speaker",
                        name = "Speaker Photo",
                        xFraction = 0.5f,
                        yFraction = 0.54f,
                        widthFraction = 0.52f,
                        heightFraction = 0.42f,
                        drawableName = "img_sample_portrait",
                        circleCrop = true
                    ),
                    ShapeLayer(
                        id = "fl1_footer",
                        name = "Footer Card",
                        xFraction = 0.5f,
                        yFraction = 0.87f,
                        widthFraction = 0.86f,
                        heightFraction = 0.14f,
                        kind = ShapeKind.RECTANGLE,
                        fillColorHex = 0xFF1D212D,
                        strokeColorHex = 0xFF343A4E,
                        strokeWidthDp = 1.5f,
                        cornerRadiusDp = 16f
                    ),
                    TextLayer(
                        id = "fl1_footer_txt",
                        name = "Footer Details",
                        xFraction = 0.5f,
                        yFraction = 0.87f,
                        widthFraction = 0.78f,
                        heightFraction = 0.10f,
                        text = "Keynote with Maya Lin  •  Doors 6:30 PM\nYerba Buena Center  •  RSVP at foliocraft.live",
                        font = DesignFont.PLUS_JAKARTA,
                        fontSizeSp = 11.5f,
                        colorHex = 0xFFF5F4F0,
                        align = TextAlignMode.CENTER
                    )
                )
            )
        },

        DesignTemplate(
            id = "flyer_popup_exhibition",
            title = "Gallery Pop-Up Flyer",
            subtitle = "Warm editorial exhibition poster",
            category = DesignCategory.FLYER,
            tag = "Print"
        ) {
            DesignDocument(
                id = UUID.randomUUID().toString(),
                title = "Gallery Pop-Up Flyer",
                category = DesignCategory.FLYER,
                canvasWidthPx = 1080,
                canvasHeightPx = 1350,
                background = CanvasBackground(
                    style = BackgroundStyle.SOLID,
                    primaryColorHex = 0xFFF4EFE6
                ),
                layers = listOf(
                    ShapeLayer(
                        id = "fl2_border",
                        name = "Editorial Frame",
                        xFraction = 0.5f,
                        yFraction = 0.5f,
                        widthFraction = 0.90f,
                        heightFraction = 0.92f,
                        kind = ShapeKind.OUTLINE_BOX,
                        fillColorHex = 0xFF14161D,
                        strokeWidthDp = 2f,
                        cornerRadiusDp = 4f
                    ),
                    TextLayer(
                        id = "fl2_top",
                        name = "Top Label",
                        xFraction = 0.5f,
                        yFraction = 0.11f,
                        widthFraction = 0.76f,
                        heightFraction = 0.05f,
                        text = "AUTUMN CERAMIC EXHIBITION",
                        font = DesignFont.JETBRAINS_MONO,
                        fontSizeSp = 10.5f,
                        colorHex = 0xFFD93F1E,
                        align = TextAlignMode.CENTER,
                        bold = true,
                        letterSpacingEm = 0.1f
                    ),
                    TextLayer(
                        id = "fl2_head",
                        name = "Exhibition Title",
                        xFraction = 0.5f,
                        yFraction = 0.22f,
                        widthFraction = 0.80f,
                        heightFraction = 0.14f,
                        text = "Earth & Clay",
                        font = DesignFont.PLAYFAIR,
                        fontSizeSp = 40f,
                        colorHex = 0xFF14161D,
                        align = TextAlignMode.CENTER,
                        bold = true
                    ),
                    ImageLayer(
                        id = "fl2_img",
                        name = "Artwork",
                        xFraction = 0.5f,
                        yFraction = 0.54f,
                        widthFraction = 0.68f,
                        heightFraction = 0.44f,
                        drawableName = "img_sample_product",
                        cornerRadiusDp = 18f
                    ),
                    TextLayer(
                        id = "fl2_info",
                        name = "Venue Info",
                        xFraction = 0.5f,
                        yFraction = 0.85f,
                        widthFraction = 0.76f,
                        heightFraction = 0.10f,
                        text = "NOV 12 – 18  •  FREE ADMISSION\n420 Mercer Gallery, New York",
                        font = DesignFont.SPACE_GROTESK,
                        fontSizeSp = 12f,
                        colorHex = 0xFF14161D,
                        align = TextAlignMode.CENTER,
                        bold = true
                    )
                )
            )
        },

        DesignTemplate(
            id = "flyer_night_groove",
            title = "Night Groove Poster",
            subtitle = "Bold music & club night flyer",
            category = DesignCategory.FLYER,
            tag = "Bold"
        ) {
            DesignDocument(
                id = UUID.randomUUID().toString(),
                title = "Night Groove Poster",
                category = DesignCategory.FLYER,
                canvasWidthPx = 1080,
                canvasHeightPx = 1350,
                background = CanvasBackground(
                    style = BackgroundStyle.LINEAR_GRADIENT,
                    primaryColorHex = 0xFF0E1015,
                    secondaryColorHex = 0xFF28163A,
                    angleDegrees = 145f
                ),
                layers = listOf(
                    ShapeLayer(
                        id = "fl3_orb1",
                        name = "Coral Orb",
                        xFraction = 0.22f,
                        yFraction = 0.28f,
                        widthFraction = 0.56f,
                        heightFraction = 0.45f,
                        kind = ShapeKind.CIRCLE,
                        fillColorHex = 0xAAFF5A36
                    ),
                    ShapeLayer(
                        id = "fl3_orb2",
                        name = "Gold Orb",
                        xFraction = 0.78f,
                        yFraction = 0.68f,
                        widthFraction = 0.52f,
                        heightFraction = 0.42f,
                        kind = ShapeKind.CIRCLE,
                        fillColorHex = 0x88FFB547
                    ),
                    TextLayer(
                        id = "fl3_title",
                        name = "Event Title",
                        xFraction = 0.5f,
                        yFraction = 0.34f,
                        widthFraction = 0.88f,
                        heightFraction = 0.34f,
                        text = "MIDNIGHT\nSYNTH\nSESSIONS",
                        font = DesignFont.BEBAS_NEUE,
                        fontSizeSp = 56f,
                        colorHex = 0xFFFFFFFF,
                        align = TextAlignMode.CENTER
                    ),
                    TextLayer(
                        id = "fl3_lineup",
                        name = "Lineup",
                        xFraction = 0.5f,
                        yFraction = 0.68f,
                        widthFraction = 0.80f,
                        heightFraction = 0.14f,
                        text = "KAI NOVA  •  SOLARIS  •  VELVET ECHO\nLIVE ANALOG SETS ALL NIGHT",
                        font = DesignFont.SPACE_GROTESK,
                        fontSizeSp = 13f,
                        colorHex = 0xFFF5F4F0,
                        align = TextAlignMode.CENTER,
                        bold = true
                    ),
                    TextLayer(
                        id = "fl3_ticket",
                        name = "Ticket Pill",
                        xFraction = 0.5f,
                        yFraction = 0.85f,
                        widthFraction = 0.58f,
                        heightFraction = 0.06f,
                        text = "SAT 10 PM  •  WAREHOUSE 09",
                        font = DesignFont.JETBRAINS_MONO,
                        fontSizeSp = 11f,
                        colorHex = 0xFF0E1015,
                        align = TextAlignMode.CENTER,
                        bold = true,
                        badgeColorHex = 0xFF2EE59D
                    )
                )
            )
        },

        // ==================== GRAPHIC DESIGN & SOCIAL ====================
        DesignTemplate(
            id = "graphic_quote_editorial",
            title = "Editorial Quote Card",
            subtitle = "1:1 minimalist serif statement",
            category = DesignCategory.GRAPHIC,
            tag = "1:1"
        ) {
            DesignDocument(
                id = UUID.randomUUID().toString(),
                title = "Editorial Quote Card",
                category = DesignCategory.GRAPHIC,
                canvasWidthPx = 1440,
                canvasHeightPx = 1440,
                background = CanvasBackground(
                    style = BackgroundStyle.LINEAR_GRADIENT,
                    primaryColorHex = 0xFF13191D,
                    secondaryColorHex = 0xFF1D2926,
                    angleDegrees = 135f
                ),
                layers = listOf(
                    ShapeLayer(
                        id = "gr1_frame",
                        name = "Gold Frame",
                        xFraction = 0.5f,
                        yFraction = 0.5f,
                        widthFraction = 0.86f,
                        heightFraction = 0.86f,
                        kind = ShapeKind.OUTLINE_BOX,
                        fillColorHex = 0xFFFFB547,
                        strokeWidthDp = 2f,
                        cornerRadiusDp = 18f
                    ),
                    TextLayer(
                        id = "gr1_quote",
                        name = "Quote Text",
                        xFraction = 0.5f,
                        yFraction = 0.45f,
                        widthFraction = 0.72f,
                        heightFraction = 0.38f,
                        text = "“Simplicity is about subtracting the obvious and adding the meaningful.”",
                        font = DesignFont.PLAYFAIR,
                        fontSizeSp = 24f,
                        colorHex = 0xFFF5F4F0,
                        align = TextAlignMode.CENTER,
                        bold = true
                    ),
                    TextLayer(
                        id = "gr1_author",
                        name = "Attribution",
                        xFraction = 0.5f,
                        yFraction = 0.76f,
                        widthFraction = 0.56f,
                        heightFraction = 0.06f,
                        text = "— JOHN MAEDA",
                        font = DesignFont.JETBRAINS_MONO,
                        fontSizeSp = 11f,
                        colorHex = 0xFF2EE59D,
                        align = TextAlignMode.CENTER,
                        bold = true,
                        letterSpacingEm = 0.1f
                    )
                )
            )
        },

        DesignTemplate(
            id = "graphic_lookbook_square",
            title = "Studio Lookbook Square",
            subtitle = "1:1 visual card with hero art",
            category = DesignCategory.GRAPHIC,
            tag = "Visual"
        ) {
            DesignDocument(
                id = UUID.randomUUID().toString(),
                title = "Studio Lookbook Square",
                category = DesignCategory.GRAPHIC,
                canvasWidthPx = 1440,
                canvasHeightPx = 1440,
                background = CanvasBackground(
                    style = BackgroundStyle.SOLID,
                    primaryColorHex = 0xFFF5F1EA
                ),
                layers = listOf(
                    ImageLayer(
                        id = "gr2_hero",
                        name = "Studio Artwork",
                        xFraction = 0.5f,
                        yFraction = 0.42f,
                        widthFraction = 0.84f,
                        heightFraction = 0.54f,
                        drawableName = "img_studio_hero",
                        cornerRadiusDp = 18f
                    ),
                    TextLayer(
                        id = "gr2_pill",
                        name = "Issue Pill",
                        xFraction = 0.25f,
                        yFraction = 0.78f,
                        widthFraction = 0.34f,
                        heightFraction = 0.055f,
                        text = "ISSUE NO. 04",
                        font = DesignFont.JETBRAINS_MONO,
                        fontSizeSp = 10.5f,
                        colorHex = 0xFFFFFFFF,
                        align = TextAlignMode.CENTER,
                        bold = true,
                        badgeColorHex = 0xFFFF5A36
                    ),
                    TextLayer(
                        id = "gr2_title",
                        name = "Title",
                        xFraction = 0.5f,
                        yFraction = 0.88f,
                        widthFraction = 0.84f,
                        heightFraction = 0.10f,
                        text = "Tactile Paper & Color Systems",
                        font = DesignFont.PLAYFAIR,
                        fontSizeSp = 22f,
                        colorHex = 0xFF14161D,
                        bold = true
                    )
                )
            )
        }
    )

    fun createBlankDocument(category: DesignCategory): DesignDocument {
        val bg = when (category) {
            DesignCategory.CV -> CanvasBackground(BackgroundStyle.SOLID, 0xFFFBF9F5)
            DesignCategory.BANNER -> CanvasBackground(BackgroundStyle.LINEAR_GRADIENT, 0xFF11131B, 0xFF22283A)
            DesignCategory.FLYER -> CanvasBackground(BackgroundStyle.RADIAL_GLOW, 0xFF14161D, 0xFF341C1E)
            DesignCategory.GRAPHIC -> CanvasBackground(BackgroundStyle.SOLID, 0xFF161922)
        }
        val titleColor = if (category == DesignCategory.CV) 0xFF14161D else 0xFFF5F4F0
        return DesignDocument(
            id = UUID.randomUUID().toString(),
            title = "New ${category.shortLabel}",
            category = category,
            canvasWidthPx = category.defaultWidthPx,
            canvasHeightPx = category.defaultHeightPx,
            background = bg,
            layers = listOf(
                TextLayer(
                    name = "Title",
                    xFraction = 0.5f,
                    yFraction = 0.45f,
                    widthFraction = 0.78f,
                    heightFraction = 0.14f,
                    text = "Tap to Edit ${category.shortLabel}",
                    font = DesignFont.SPACE_GROTESK,
                    fontSizeSp = 26f,
                    colorHex = titleColor,
                    align = TextAlignMode.CENTER,
                    bold = true
                )
            )
        )
    }

    fun extractCvQuickFill(doc: DesignDocument): CvQuickFillData {
        fun field(key: String): String =
            doc.layers.filterIsInstance<TextLayer>().firstOrNull { it.cvFieldKey == key }?.text ?: ""
        return CvQuickFillData(
            fullName = field("name"),
            roleTitle = field("role"),
            contactInfo = field("contact"),
            summary = field("summary"),
            experience = field("experience"),
            education = field("education"),
            skills = field("skills")
        )
    }

    fun applyCvQuickFill(doc: DesignDocument, data: CvQuickFillData): DesignDocument {
        val updatedLayers = doc.layers.map { layer ->
            if (layer is TextLayer) {
                when (layer.cvFieldKey) {
                    "name" -> layer.copy(text = data.fullName)
                    "role" -> layer.copy(text = data.roleTitle)
                    "contact" -> layer.copy(text = data.contactInfo)
                    "summary" -> layer.copy(text = data.summary)
                    "experience" -> layer.copy(text = data.experience)
                    "education" -> layer.copy(text = data.education)
                    "skills" -> layer.copy(text = data.skills)
                    else -> layer
                }
            } else {
                layer
            }
        }
        return doc.copy(layers = updatedLayers, title = data.fullName.ifBlank { doc.title })
    }
}
