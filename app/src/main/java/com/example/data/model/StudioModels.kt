package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class StudioTab(val label: String) {
    STUDIO("Home"),
    CREATE("JSON"),
    TIMELINE("Preview"),
    DESIGN("Design"),
    EXPORT("Export"),
}

enum class CreateSection(val label: String) {
    JSON("JSON"),
    SCRIPT("Script"),
    TEMPLATES("Templates"),
    CREDIBILITY("Facts"),
}

enum class CreativeModule(
    val id: String,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val defaultTemplateId: String,
    val targetTab: StudioTab,
    val targetCreateSection: CreateSection? = null,
    val badge: String = "LOCAL",
) {
    VIDEO_PRODUCTION("video", "Video Production", "Video", "Scene-based MP4 editor", "breaking_news", StudioTab.TIMELINE),
    GRAPHIC_DESIGN("graphic", "Image & Graphic Design", "Graphics", "Layers, gradients & PNG", "modern_infographics", StudioTab.DESIGN),
    SCRIPT_WRITING("script", "Script & Article Writing", "Script", "Structured retention engine", "minimalist_editorial", StudioTab.CREATE, CreateSection.SCRIPT),
    DOCUMENTARY("documentary", "Documentary Production", "Doc", "Cinematic narrative arcs", "documentary_cinematic", StudioTab.TIMELINE),
    STORYTELLING("storytelling", "Storytelling Studio", "Story", "Open loops & pacing", "cinematic_storytelling", StudioTab.CREATE, CreateSection.SCRIPT),
    NEWS_PRODUCTION("news", "News Production", "News", "Tickers & lower thirds", "international_news", StudioTab.TIMELINE),
    WEATHER_REPORT("weather", "Weather Report", "Weather", "Radar sweeps & forecasts", "weather_forecast", StudioTab.TIMELINE),
    EDUCATIONAL("education", "Educational Content", "Education", "Step-by-step explainers", "educational_explainer", StudioTab.CREATE, CreateSection.SCRIPT),
    INFOGRAPHICS("infographics", "Infographics Studio", "Infographic", "Visual summary cards", "modern_infographics", StudioTab.DESIGN),
    DATA_VIZ("data_viz", "Data Visualization", "Data Viz", "Animated charts & stats", "data_journalism", StudioTab.TIMELINE),
    PRESENTATION("presentation", "Presentation Design", "Slides", "Executive slide decks", "corporate_presentation", StudioTab.TIMELINE),
    SOCIAL_MEDIA("social", "Social Media Content", "Shorts", "9:16 vertical fast cuts", "social_media_shorts", StudioTab.TIMELINE),
    MOTION_GRAPHICS("motion", "Motion Graphics", "Motion", "Kinetic titles & presets", "technology_news", StudioTab.TIMELINE),
    SUBTITLES("subtitles", "Subtitle Generation", "Subtitles", "Synced captions & SRT", "investigative_doc", StudioTab.TIMELINE),
    AUDIO_VOICEOVER("audio", "Audio & Voiceover", "Audio", "Offline TTS & mic record", "professional_interview", StudioTab.TIMELINE),
    THUMBNAIL("thumbnail", "Thumbnail Design", "Thumbnail", "High-contrast cover PNG", "premium_news_analysis", StudioTab.DESIGN),
}

enum class AspectRatioSpec(
    val id: String,
    val label: String,
    val widthRatio: Float,
    val heightRatio: Float,
) {
    RATIO_16_9("16:9", "16:9 Wide", 16f, 9f),
    RATIO_9_16("9:16", "9:16 Shorts", 9f, 16f),
    RATIO_1_1("1:1", "1:1 Square", 1f, 1f),
    RATIO_4_5("4:5", "4:5 Portrait", 4f, 5f),
    RATIO_4_3("4:3", "4:3 Broadcast", 4f, 3f),
    RATIO_21_9("21:9", "21:9 Cinema", 21f, 9f),
    CUSTOM("CUSTOM", "Custom", 16f, 9f);

    fun resolveDimensions(baseHeight: Int, customW: Int = 1280, customH: Int = 720): Pair<Int, Int> {
        if (this == CUSTOM) {
            val w = (customW.coerceIn(320, 2560) / 2) * 2
            val h = (customH.coerceIn(320, 2560) / 2) * 2
            return w to h
        }
        val aspect = widthRatio / heightRatio
        return if (aspect >= 1f) {
            val h = (baseHeight / 2) * 2
            val w = ((baseHeight * aspect).toInt() / 2) * 2
            w.coerceIn(320, 2560) to h.coerceIn(320, 1440)
        } else {
            val w = (baseHeight / 2) * 2
            val h = ((baseHeight / aspect).toInt() / 2) * 2
            w.coerceIn(320, 1440) to h.coerceIn(320, 2560)
        }
    }

    companion object {
        fun fromId(id: String): AspectRatioSpec = entries.firstOrNull { it.id == id } ?: RATIO_16_9
    }
}

enum class ExportResolution(val id: String, val label: String, val baseHeight: Int) {
    RES_720P("720p", "720p HD", 720),
    RES_1080P("1080p", "1080p Full HD", 1080);

    companion object {
        fun fromId(id: String): ExportResolution = entries.firstOrNull { it.id == id } ?: RES_720P
    }
}

enum class ExportFps(val value: Int, val label: String) {
    FPS_24(24, "24 FPS"),
    FPS_30(30, "30 FPS"),
    FPS_60(60, "60 FPS");

    companion object {
        fun fromValue(value: Int): ExportFps = entries.firstOrNull { it.value == value } ?: FPS_30
    }
}

enum class TransitionType(val id: String, val label: String) {
    CUT("cut", "Hard Cut"),
    FADE("fade", "Cross Fade"),
    SLIDE_LEFT("slide_left", "Slide Left"),
    WIPE_BAR("wipe_bar", "Broadcast Wipe"),
    ZOOM_IN("zoom_in", "Cinema Zoom");

    companion object {
        fun fromId(id: String): TransitionType = entries.firstOrNull { it.id == id } ?: FADE
    }
}

enum class AnimationPreset(val id: String, val label: String) {
    KINETIC_RISE("kinetic_rise", "Kinetic Rise"),
    TYPE_REVEAL("type_reveal", "Type Reveal"),
    SLOW_PUSH("slow_push", "Slow Push"),
    LOWER_THIRD_SLIDE("lower_third_slide", "Broadcast Slide"),
    DATA_PULSE("data_pulse", "Data Pulse"),
    HOLD_CLEAN("hold_clean", "Editorial Hold");

    companion object {
        fun fromId(id: String): AnimationPreset = entries.firstOrNull { it.id == id } ?: KINETIC_RISE
    }
}

enum class BackgroundStyle(val id: String, val label: String) {
    TEMPLATE_DEFAULT("template", "Template Art"),
    GRADIENT_MESH("mesh", "Gradient Mesh"),
    NEWS_GRID("grid", "Broadcast Grid"),
    WEATHER_RADAR("radar", "Weather Radar"),
    DATA_CHART("chart", "Animated Chart"),
    WORLD_MAP("map", "Geographic Map"),
    CINEMA_GRAIN("cinema", "Cinema Horizon"),
    MINIMAL_PAPER("minimal", "Editorial Frame");

    companion object {
        fun fromId(id: String): BackgroundStyle = entries.firstOrNull { it.id == id } ?: TEMPLATE_DEFAULT
    }
}

enum class ClaimCategory(val id: String, val label: String) {
    FACT("FACT", "Fact"),
    OPINION("OPINION", "Opinion"),
    ESTIMATE("ESTIMATE", "Estimate"),
    PREDICTION("PREDICTION", "Prediction");

    companion object {
        fun fromId(id: String): ClaimCategory = entries.firstOrNull { it.id == id } ?: FACT
    }
}

enum class VerificationStatus(val id: String, val label: String) {
    UNVERIFIED("UNVERIFIED", "Unverified"),
    NEEDS_SOURCE("NEEDS_SOURCE", "Needs Source"),
    USER_VERIFIED("USER_VERIFIED", "Source Attached");

    companion object {
        fun fromId(id: String): VerificationStatus = entries.firstOrNull { it.id == id } ?: NEEDS_SOURCE
    }
}

enum class GraphicWidgetType(val id: String, val label: String) {
    NONE("none", "No Overlay Widget"),
    BAR_CHART("bar_chart", "Bar Chart"),
    LINE_CHART("line_chart", "Trend Line"),
    WEATHER_CARD("weather_card", "Weather Outlook"),
    STAT_CALLOUT("stat_callout", "Key Metric Box"),
    CHECKLIST("checklist", "Fact Bullet Card");

    companion object {
        fun fromId(id: String): GraphicWidgetType = entries.firstOrNull { it.id == id } ?: NONE
    }
}

data class ChartDataPoint(
    val label: String,
    val value: Float,
)

data class GraphicDesignState(
    val headline: String = "YOUR STORY TITLE HERE",
    val kicker: String = "SPECIAL REPORT",
    val subheadline: String = "Verified local production — zero cloud uploads",
    val badgeText: String = "HD • 16:9",
    val bgStartColorHex: Long = 0xFF0A1628,
    val bgEndColorHex: Long = 0xFF05080F,
    val accentColorHex: Long = 0xFF38BDF8,
    val textColorHex: Long = 0xFFF8FAFC,
    val widgetType: GraphicWidgetType = GraphicWidgetType.BAR_CHART,
    val transparentBackground: Boolean = false,
    val showShadow: Boolean = true,
    val showOutline: Boolean = false,
    val showRuleLine: Boolean = true,
    val showCornerFrame: Boolean = true,
    val fontScale: Float = 1.0f,
    val overlayOpacity: Float = 0.42f,
    val imageUri: String? = null,
    val imageCropZoom: Float = 1.0f,
    val layerHeadlineVisible: Boolean = true,
    val layerBadgeVisible: Boolean = true,
    val layerWidgetVisible: Boolean = true,
    val layerShapeVisible: Boolean = true,
    val chartPoints: List<ChartDataPoint> = listOf(
        ChartDataPoint("Q1", 42f),
        ChartDataPoint("Q2", 68f),
        ChartDataPoint("Q3", 55f),
        ChartDataPoint("Q4", 84f),
    ),
)

enum class QcSeverity { PASS, WARN, BLOCKER }

data class QualityCheckItem(
    val id: String,
    val category: String,
    val title: String,
    val detail: String,
    val severity: QcSeverity,
    val suggestion: String,
    val targetTab: StudioTab = StudioTab.TIMELINE,
)

data class QualityReport(
    val overallScore: Int,
    val items: List<QualityCheckItem>,
    val passedCount: Int,
    val warnCount: Int,
    val blockerCount: Int,
    val estimatedSizeMb: Float,
)

data class RetentionReport(
    val score: Int,
    val hookStrength: Int,
    val pacingScore: Int,
    val loopClarity: Int,
    val readabilityScore: Int,
    val estimatedWordsPerMin: Int,
    val detectedLoops: Int,
    val detectedQuestions: Int,
    val detectedPatternInterrupts: Int,
    val coachingTips: List<String>,
)

data class CodecCapability(
    val h264EncoderName: String?,
    val supportsMp4Export: Boolean,
    val maxWidth: Int,
    val maxHeight: Int,
    val maxFrameRate: Int,
    val supports1080p: Boolean,
    val supports60Fps: Boolean,
    val notes: String,
)

sealed interface ExportProgressState {
    data object Idle : ExportProgressState
    data class Running(val format: String, val progress: Float, val statusMessage: String) : ExportProgressState
    data class Success(val format: String, val fileName: String, val filePath: String, val fileSizeBytes: Long, val savedToGallery: Boolean) : ExportProgressState
    data class Error(val format: String, val message: String) : ExportProgressState
}

fun parseColorHex(hex: Long): Color = Color(hex.toInt())

fun colorFromArgbLong(argb: Long): Color = Color(argb.toInt())
