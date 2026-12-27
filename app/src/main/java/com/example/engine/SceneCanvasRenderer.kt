package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.local.SceneEntity
import com.example.data.model.ChartDataPoint
import com.example.data.model.GraphicDesignState
import com.example.data.model.GraphicWidgetType
import com.example.data.model.StudioTemplate
import com.example.data.model.TemplateMotif
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object SceneCanvasRenderer {

    fun parseChartCsv(csv: String): List<ChartDataPoint> {
        val parsed = csv.split(",")
            .mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) {
                    val label = parts[0].trim().take(10)
                    val value = parts[1].trim().toFloatOrNull()
                    if (label.isNotEmpty() && value != null) {
                        ChartDataPoint(label, value.coerceIn(0f, 100f))
                    } else null
                } else null
            }
        return if (parsed.isNotEmpty()) parsed.take(6) else listOf(
            ChartDataPoint("A", 40f),
            ChartDataPoint("B", 72f),
            ChartDataPoint("C", 55f),
            ChartDataPoint("D", 86f),
        )
    }

    fun renderSceneFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        scene: SceneEntity,
        template: StudioTemplate,
        sceneLocalTimeSec: Float,
        globalTimeSec: Float,
        showSubtitles: Boolean,
        showTicker: Boolean,
        showWatermark: Boolean,
        watermarkText: String,
        bgBitmap: Bitmap? = null,
    ) {
        val minDim = min(width, height)
        val isPortrait = height > width * 1.15f
        val duration = scene.durationSec.coerceAtLeast(1f)
        val progress = (sceneLocalTimeSec / duration).coerceIn(0f, 1f)

        val bgTop = template.bgTopHex.toInt()
        val bgBottom = template.bgBottomHex.toInt()
        val accent = template.accentHex.toInt()
        val secondary = template.secondaryHex.toInt()
        val textColor = template.textHex.toInt()
        val lowerThirdBg = template.lowerThirdBgHex.toInt()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Base gradient backdrop
        paint.shader = LinearGradient(0f, 0f, width * 0.4f, height, bgTop, bgBottom, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.shader = null

        // 2. Optional user-uploaded image or bundled template art with slow push zoom
        if (bgBitmap != null && !bgBitmap.isRecycled) {
            val zoom = if (scene.animationId == "slow_push") 1.0f + 0.08f * progress else 1.02f
            drawCenterCropBitmap(canvas, bgBitmap, width, height, zoom, alpha = 150)
            // Moody scrim for guaranteed text readability
            paint.color = Color.argb(130, Color.red(bgBottom), Color.green(bgBottom), Color.blue(bgBottom))
            canvas.drawRect(0f, 0f, width, height, paint)
        }

        // 3. Unique template motif background layer
        drawTemplateMotif(canvas, width, height, template, globalTimeSec, paint)

        // 4. Optional scene-specific dynamic background overlay
        when (scene.backgroundStyleId) {
            "radar" -> drawWeatherRadarOverlay(canvas, width, height, accent, secondary, globalTimeSec, paint, fullBg = true)
            "map" -> drawGeoMapOverlay(canvas, width, height, accent, secondary, globalTimeSec, paint)
            "grid" -> drawPerspectiveGrid(canvas, width, height, accent, globalTimeSec, paint)
            "cinema" -> drawCinemaVignette(canvas, width, height, paint)
            "mesh" -> drawAmbientMeshGlow(canvas, width, height, accent, secondary, globalTimeSec, paint)
        }

        // Letterbox bars for cinematic templates in landscape
        if ((template.motif == TemplateMotif.CINEMA_LETTERBOX || template.motif == TemplateMotif.ANAMORPHIC_GLOW) && !isPortrait) {
            val barH = height * 0.085f
            paint.color = Color.argb(235, 0, 0, 0)
            canvas.drawRect(0f, 0f, width, barH, paint)
            canvas.drawRect(0f, height - barH, width, height, paint)
        }

        // Entrance transition & kinetic progress
        val introT = (sceneLocalTimeSec / 0.65f).coerceIn(0f, 1f)
        val easedIntro = 1f - (1f - introT) * (1f - introT) * (1f - introT)

        val padX = width * 0.07f
        val topMargin = if (isPortrait) height * 0.09f else height * 0.08f

        // 5. Top Broadcast Badge / Kicker & Watermark
        val badgeFontSize = (minDim * 0.032f).coerceIn(10f, 44f)
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.FILL
        }
        val badgeText = "${template.badgeLabel}  •  ${scene.roleTag.uppercase()}"
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = contrastInk(accent)
            textSize = badgeFontSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        val bTextW = badgeTextPaint.measureText(badgeText)
        val bPadH = badgeFontSize * 0.9f
        val bHeight = badgeFontSize * 1.95f
        val bRect = RectF(padX, topMargin, padX + bTextW + bPadH * 2f, topMargin + bHeight)
        canvas.drawRoundRect(bRect, bHeight * 0.22f, bHeight * 0.22f, badgePaint)

        // Live tally dot for breaking/news
        if (template.motif == TemplateMotif.BREAKING_PULSE) {
            val pulseAlpha = (140 + 115 * sin(globalTimeSec * 6f)).toInt().coerceIn(80, 255)
            paint.color = Color.argb(pulseAlpha, 255, 255, 255)
            canvas.drawCircle(bRect.left + bPadH * 0.55f, bRect.centerY(), badgeFontSize * 0.22f, paint)
        }
        canvas.drawText(
            badgeText,
            bRect.left + bPadH,
            bRect.centerY() + badgeFontSize * 0.36f,
            badgeTextPaint,
        )

        if (showWatermark && watermarkText.isNotBlank()) {
            val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(170, Color.red(textColor), Color.green(textColor), Color.blue(textColor))
                textSize = (minDim * 0.028f).coerceIn(9f, 38f)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
                letterSpacing = 0.1f
            }
            canvas.drawText(watermarkText.uppercase(), width - padX, bRect.centerY() + badgeFontSize * 0.32f, wmPaint)
        }

        // 6. Main Headline & Subtitle + Optional Embedded Chart Card
        val showChart = scene.backgroundStyleId == "chart" || template.motif == TemplateMotif.DATA_MATRIX || template.motif == TemplateMotif.TICKER_LEDGER
        val contentTop = bRect.bottom + height * (if (isPortrait) 0.07f else 0.09f)
        val contentWidth = if (showChart && !isPortrait) (width - padX * 2f) * 0.54f else (width - padX * 2f)

        val riseOffset = when (scene.animationId) {
            "kinetic_rise", "lower_third_slide" -> (1f - easedIntro) * minDim * 0.08f
            else -> 0f
        }
        val titleAlpha = (easedIntro * 255).toInt().coerceIn(0, 255)

        val headlineRaw = if (template.uppercaseHeading) scene.title.uppercase() else scene.title
        val displayedHeadline = if (scene.animationId == "type_reveal") {
            val chars = (headlineRaw.length * (sceneLocalTimeSec / 1.1f).coerceIn(0f, 1f)).toInt()
            headlineRaw.take(max(1, chars))
        } else headlineRaw

        val headlineSize = (minDim * (if (isPortrait) 0.082f else 0.092f)).coerceIn(14f, 108f) *
            when {
                headlineRaw.length > 44 -> 0.72f
                headlineRaw.length > 30 -> 0.84f
                else -> 1.0f
            }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(titleAlpha, Color.red(textColor), Color.green(textColor), Color.blue(textColor))
            textSize = headlineSize
            typeface = Typeface.create(
                if (template.serifHeading) Typeface.SERIF else Typeface.DEFAULT,
                Typeface.BOLD,
            )
            setShadowLayer(minDim * 0.015f, 0f, minDim * 0.006f, Color.argb(150, 0, 0, 0))
        }

        val titleLayout = StaticLayout.Builder
            .obtain(displayedHeadline, 0, displayedHeadline.length, titlePaint, max(10, contentWidth.toInt()))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.06f)
            .setMaxLines(3)
            .build()

        canvas.save()
        canvas.translate(padX, contentTop + riseOffset)
        titleLayout.draw(canvas)
        canvas.restore()

        val afterTitleY = contentTop + titleLayout.height + riseOffset + minDim * 0.025f

        // Accent rule bar under headline
        paint.color = accent
        paint.alpha = titleAlpha
        canvas.drawRoundRect(
            padX,
            afterTitleY,
            padX + contentWidth * 0.34f * easedIntro.coerceAtLeast(0.2f),
            afterTitleY + max(2f, minDim * 0.01f),
            4f,
            4f,
            paint,
        )
        paint.alpha = 255

        if (scene.subtitle.isNotBlank()) {
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb((easedIntro * 215).toInt(), Color.red(textColor), Color.green(textColor), Color.blue(textColor))
                textSize = (minDim * 0.042f).coerceIn(10f, 52f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val subLayout = StaticLayout.Builder
                .obtain(scene.subtitle, 0, scene.subtitle.length, subPaint, max(10, contentWidth.toInt()))
                .setLineSpacing(0f, 1.15f)
                .setMaxLines(2)
                .build()
            canvas.save()
            canvas.translate(padX, afterTitleY + minDim * 0.03f)
            subLayout.draw(canvas)
            canvas.restore()
        }

        // Animated chart card
        if (showChart) {
            val chartPoints = parseChartCsv(scene.chartDataCsv)
            val chartRect = if (isPortrait) {
                RectF(padX, height * 0.48f, width - padX, height * 0.72f)
            } else {
                RectF(width * 0.60f, topMargin + bHeight + height * 0.06f, width - padX, height * 0.70f)
            }
            drawAnimatedBarChart(canvas, chartRect, chartPoints, accent, secondary, textColor, easedIntro, globalTimeSec, paint)
        }

        // 7. Ticker & Lower Third safe zones
        val tickerH = if (showTicker && scene.tickerText.isNotBlank()) (minDim * 0.072f).coerceIn(16f, 76f) else 0f
        val bottomAnchor = height - tickerH

        // Lower Third strap
        if (scene.lowerThird.isNotBlank()) {
            val ltHeight = (minDim * 0.095f).coerceIn(22f, 96f)
            val ltTop = bottomAnchor - ltHeight - minDim * 0.025f
            val slideX = (1f - easedIntro) * -width * 0.25f

            val ltRect = RectF(padX + slideX, ltTop, width - padX, ltTop + ltHeight)
            paint.color = lowerThirdBg
            canvas.drawRoundRect(ltRect, ltHeight * 0.14f, ltHeight * 0.14f, paint)
            // Left accent stripe
            paint.color = accent
            canvas.drawRoundRect(
                ltRect.left,
                ltRect.top,
                ltRect.left + max(3f, minDim * 0.014f),
                ltRect.bottom,
                ltHeight * 0.14f,
                ltHeight * 0.14f,
                paint,
            )
            val ltTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                textSize = (minDim * 0.036f).coerceIn(10f, 44f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.04f
            }
            val ltText = truncateToWidth(scene.lowerThird.uppercase(), ltTextPaint, ltRect.width() - minDim * 0.08f)
            canvas.drawText(
                ltText,
                ltRect.left + minDim * 0.036f,
                ltRect.centerY() + ltTextPaint.textSize * 0.35f,
                ltTextPaint,
            )
        }

        // 8. Synced Subtitles above lower third
        if (showSubtitles && scene.narration.isNotBlank()) {
            val words = scene.narration.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isNotEmpty()) {
                // Chunk narration into readable caption windows synchronized to sceneLocalTimeSec
                val wordsPerChunk = if (isPortrait) 8 else 12
                val totalChunks = max(1, (words.size + wordsPerChunk - 1) / wordsPerChunk)
                val chunkIndex = (progress * totalChunks).toInt().coerceIn(0, totalChunks - 1)
                val chunkStart = chunkIndex * wordsPerChunk
                val chunkEnd = min(words.size, chunkStart + wordsPerChunk)
                val caption = words.subList(chunkStart, chunkEnd).joinToString(" ")

                val subSize = (minDim * 0.035f).coerceIn(10f, 44f)
                val capPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = subSize
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                    textAlign = Paint.Align.CENTER
                }
                val maxCapW = (width - padX * 2.4f).coerceAtLeast(40f)
                val capLayout = StaticLayout.Builder
                    .obtain(caption, 0, caption.length, capPaint, maxCapW.toInt())
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setMaxLines(2)
                    .build()
                val ltOffset = if (scene.lowerThird.isNotBlank()) minDim * 0.14f else minDim * 0.04f
                val capBottom = bottomAnchor - ltOffset
                val capTop = capBottom - capLayout.height - subSize * 0.6f
                val pillRect = RectF(
                    width / 2f - maxCapW / 2f - subSize * 0.5f,
                    capTop,
                    width / 2f + maxCapW / 2f + subSize * 0.5f,
                    capBottom,
                )
                paint.color = Color.argb(190, 5, 8, 14)
                canvas.drawRoundRect(pillRect, subSize * 0.35f, subSize * 0.35f, paint)
                canvas.save()
                canvas.translate(width / 2f, capTop + subSize * 0.3f)
                capLayout.draw(canvas)
                canvas.restore()
            }
        }

        // 9. Scrolling News Ticker Bar
        if (tickerH > 0f) {
            val tickerTop = height - tickerH
            paint.color = accent
            canvas.drawRect(0f, tickerTop, width, height, paint)
            val tPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = contrastInk(accent)
                textSize = tickerH * 0.44f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.05f
            }
            val msg = "${scene.tickerText.uppercase()}    •    "
            val msgW = max(1f, tPaint.measureText(msg))
            val scrollOffset = (globalTimeSec * width * 0.14f) % msgW
            canvas.save()
            canvas.clipRect(0f, tickerTop, width, height)
            var x = -scrollOffset
            while (x < width + msgW) {
                canvas.drawText(msg, x, tickerTop + tickerH * 0.66f, tPaint)
                x += msgW
            }
            canvas.restore()
        }

        // 10. Transition overlays (fade / broadcast wipe)
        if (sceneLocalTimeSec < 0.45f) {
            val transT = (sceneLocalTimeSec / 0.45f).coerceIn(0f, 1f)
            when (scene.transitionId) {
                "fade" -> {
                    paint.color = Color.argb(((1f - transT) * 200).toInt(), 0, 0, 0)
                    canvas.drawRect(0f, 0f, width, height, paint)
                }
                "wipe_bar" -> {
                    val wipeX = width * transT
                    paint.color = accent
                    canvas.drawRect(wipeX, 0f, wipeX + width * 0.03f, height, paint)
                }
            }
        }

        // Bottom thin progress rail
        paint.color = Color.argb(90, 255, 255, 255)
        canvas.drawRect(0f, 0f, width, max(2f, minDim * 0.008f), paint)
        paint.color = accent
        canvas.drawRect(0f, 0f, width * progress, max(2f, minDim * 0.008f), paint)
    }

    fun renderGraphicDesign(
        canvas: Canvas,
        width: Float,
        height: Float,
        state: GraphicDesignState,
        bgBitmap: Bitmap? = null,
    ) {
        val minDim = min(width, height)
        val isPortrait = height > width * 1.15f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        if (!state.transparentBackground) {
            paint.shader = LinearGradient(
                0f, 0f, width, height,
                state.bgStartColorHex.toInt(),
                state.bgEndColorHex.toInt(),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, width, height, paint)
            paint.shader = null
        }

        if (bgBitmap != null && !bgBitmap.isRecycled) {
            drawCenterCropBitmap(canvas, bgBitmap, width, height, state.imageCropZoom, alpha = 225)
            val scrimAlpha = (state.overlayOpacity * 255).toInt().coerceIn(0, 230)
            paint.color = Color.argb(scrimAlpha, 6, 10, 18)
            canvas.drawRect(0f, 0f, width, height, paint)
        }

        val accent = state.accentColorHex.toInt()
        val textColor = state.textColorHex.toInt()
        val pad = minDim * 0.075f

        // Geometric background shape layer
        if (state.layerShapeVisible) {
            paint.shader = RadialGradient(
                width * 0.85f, height * 0.22f, max(width, height) * 0.65f,
                Color.argb(95, Color.red(accent), Color.green(accent), Color.blue(accent)),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, width, height, paint)
            paint.shader = null

            // Subtle corner framing brackets
            if (state.showCornerFrame) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = max(2f, minDim * 0.008f)
                paint.color = Color.argb(150, Color.red(accent), Color.green(accent), Color.blue(accent))
                val cLen = minDim * 0.08f
                canvas.drawLine(pad * 0.6f, pad * 0.6f, pad * 0.6f + cLen, pad * 0.6f, paint)
                canvas.drawLine(pad * 0.6f, pad * 0.6f, pad * 0.6f, pad * 0.6f + cLen, paint)
                canvas.drawLine(width - pad * 0.6f - cLen, height - pad * 0.6f, width - pad * 0.6f, height - pad * 0.6f, paint)
                canvas.drawLine(width - pad * 0.6f, height - pad * 0.6f - cLen, width - pad * 0.6f, height - pad * 0.6f, paint)
                paint.style = Paint.Style.FILL
            }
        }

        // Badge / Kicker layer
        var cursorY = pad * 1.15f
        if (state.layerBadgeVisible && state.kicker.isNotBlank()) {
            val kSize = (minDim * 0.036f).coerceIn(10f, 44f)
            val kPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = contrastInk(accent)
                textSize = kSize
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.09f
            }
            val kW = kPaint.measureText(state.kicker.uppercase())
            val bRect = RectF(pad, cursorY, pad + kW + kSize * 1.6f, cursorY + kSize * 1.9f)
            paint.color = accent
            canvas.drawRoundRect(bRect, kSize * 0.25f, kSize * 0.25f, paint)
            canvas.drawText(state.kicker.uppercase(), bRect.left + kSize * 0.8f, bRect.centerY() + kSize * 0.35f, kPaint)

            if (state.badgeText.isNotBlank()) {
                val rPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(190, Color.red(textColor), Color.green(textColor), Color.blue(textColor))
                    textSize = kSize * 0.9f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
                canvas.drawText(state.badgeText, width - pad, bRect.centerY() + kSize * 0.32f, rPaint)
            }
            cursorY = bRect.bottom + minDim * 0.06f
        }

        val hasWidget = state.layerWidgetVisible && state.widgetType != GraphicWidgetType.NONE
        val headlineW = if (hasWidget && !isPortrait) (width - pad * 2f) * 0.54f else (width - pad * 2f)

        // Headline & subheadline layer
        if (state.layerHeadlineVisible && state.headline.isNotBlank()) {
            val baseSize = (minDim * 0.095f * state.fontScale).coerceIn(14f, 128f)
            val hPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textColor
                textSize = baseSize
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                if (state.showShadow) {
                    setShadowLayer(minDim * 0.025f, 0f, minDim * 0.01f, Color.argb(190, 0, 0, 0))
                }
            }
            val layout = StaticLayout.Builder
                .obtain(state.headline, 0, state.headline.length, hPaint, max(10, headlineW.toInt()))
                .setLineSpacing(0f, 1.05f)
                .setMaxLines(4)
                .build()

            canvas.save()
            canvas.translate(pad, cursorY)
            if (state.showOutline) {
                val strokePaint = TextPaint(hPaint).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = max(2f, baseSize * 0.07f)
                    color = accent
                    clearShadowLayer()
                }
                StaticLayout.Builder
                    .obtain(state.headline, 0, state.headline.length, strokePaint, max(10, headlineW.toInt()))
                    .setLineSpacing(0f, 1.05f)
                    .setMaxLines(4)
                    .build()
                    .draw(canvas)
            }
            layout.draw(canvas)
            canvas.restore()

            cursorY += layout.height + minDim * 0.03f
            if (state.showRuleLine) {
                paint.color = accent
                canvas.drawRoundRect(pad, cursorY, pad + headlineW * 0.42f, cursorY + max(3f, minDim * 0.012f), 6f, 6f, paint)
                cursorY += minDim * 0.045f
            }

            if (state.subheadline.isNotBlank()) {
                val sPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(215, Color.red(textColor), Color.green(textColor), Color.blue(textColor))
                    textSize = (minDim * 0.042f).coerceIn(10f, 48f)
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                val sLayout = StaticLayout.Builder
                    .obtain(state.subheadline, 0, state.subheadline.length, sPaint, max(10, headlineW.toInt()))
                    .setMaxLines(3)
                    .build()
                canvas.save()
                canvas.translate(pad, cursorY)
                sLayout.draw(canvas)
                canvas.restore()
            }
        }

        // Graphic Widget Layer (Bar chart / Trend Line / Weather / Stat Callout / Checklist)
        if (hasWidget) {
            val wRect = if (isPortrait) {
                RectF(pad, height * 0.56f, width - pad, height - pad * 1.1f)
            } else {
                RectF(width * 0.60f, height * 0.25f, width - pad, height - pad * 1.2f)
            }
            when (state.widgetType) {
                GraphicWidgetType.BAR_CHART -> drawAnimatedBarChart(canvas, wRect, state.chartPoints, accent, textColor, textColor, 1f, 0f, paint)
                GraphicWidgetType.LINE_CHART -> drawTrendLineCard(canvas, wRect, state.chartPoints, accent, textColor, paint)
                GraphicWidgetType.WEATHER_CARD -> drawWeatherCard(canvas, wRect, accent, textColor, paint)
                GraphicWidgetType.STAT_CALLOUT -> drawStatCalloutCard(canvas, wRect, state.chartPoints.lastOrNull(), accent, textColor, paint)
                GraphicWidgetType.CHECKLIST -> drawChecklistCard(canvas, wRect, accent, textColor, paint)
                GraphicWidgetType.NONE -> Unit
            }
        }

        // Honest disclaimer footer when displaying illustrative widgets
        if (hasWidget && state.widgetType != GraphicWidgetType.CHECKLIST) {
            val fPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(145, Color.red(textColor), Color.green(textColor), Color.blue(textColor))
                textSize = (minDim * 0.022f).coerceIn(8f, 24f)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            }
            canvas.drawText("GRAPHIC ILLUSTRATION • REPLACE WITH VERIFIED SOURCE DATA", pad, height - pad * 0.42f, fPaint)
        }
    }

    private fun drawTemplateMotif(
        canvas: Canvas,
        w: Float,
        h: Float,
        t: StudioTemplate,
        time: Float,
        paint: Paint,
    ) {
        val accent = t.accentHex.toInt()
        val secondary = t.secondaryHex.toInt()
        val aR = Color.red(accent)
        val aG = Color.green(accent)
        val aB = Color.blue(accent)

        when (t.motif) {
            TemplateMotif.BREAKING_PULSE -> {
                paint.shader = RadialGradient(w * 0.85f, h * 0.15f, max(w, h) * 0.5f, Color.argb(85, aR, aG, aB), Color.TRANSPARENT, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, w, h, paint)
                paint.shader = null
                drawDiagonalStripes(canvas, w, h, Color.argb(26, aR, aG, aB), paint)
            }
            TemplateMotif.GLOBAL_MERIDIAN -> drawGeoMapOverlay(canvas, w, h, accent, secondary, time, paint)
            TemplateMotif.WEATHER_RADAR -> drawWeatherRadarOverlay(canvas, w, h, accent, secondary, time, paint, fullBg = true)
            TemplateMotif.CINEMA_LETTERBOX, TemplateMotif.ANAMORPHIC_GLOW -> drawAmbientMeshGlow(canvas, w, h, accent, secondary, time, paint)
            TemplateMotif.DOSSIER_GRID, TemplateMotif.CHALK_BLUEPRINT, TemplateMotif.CIRCUIT_HUD -> drawPerspectiveGrid(canvas, w, h, accent, time, paint)
            TemplateMotif.CORPORATE_SLANT, TemplateMotif.VERTICAL_BOLD -> {
                paint.color = Color.argb(42, aR, aG, aB)
                val path = Path().apply {
                    moveTo(w * 0.58f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h)
                    lineTo(w * 0.36f, h)
                    close()
                }
                canvas.drawPath(path, paint)
            }
            TemplateMotif.TICKER_LEDGER, TemplateMotif.DATA_MATRIX -> {
                paint.color = Color.argb(48, aR, aG, aB)
                val step = max(14f, min(w, h) * 0.08f)
                var x = step * 0.5f
                while (x < w) {
                    var y = step * 0.5f
                    while (y < h) {
                        canvas.drawCircle(x, y, max(1.5f, min(w, h) * 0.005f), paint)
                        y += step
                    }
                    x += step
                }
            }
            TemplateMotif.ATOM_ORBIT -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = max(1.5f, min(w, h) * 0.005f)
                paint.color = Color.argb(65, aR, aG, aB)
                val cx = w * 0.76f
                val cy = h * 0.44f
                for (i in 0..2) {
                    canvas.save()
                    canvas.rotate(i * 55f + time * 10f, cx, cy)
                    canvas.drawOval(RectF(cx - w * 0.22f, cy - h * 0.1f, cx + w * 0.22f, cy + h * 0.1f), paint)
                    canvas.restore()
                }
                paint.style = Paint.Style.FILL
            }
            TemplateMotif.ARCHIVE_SEPIA -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = max(2f, min(w, h) * 0.006f)
                paint.color = Color.argb(95, aR, aG, aB)
                val m = min(w, h) * 0.04f
                canvas.drawRect(m, m, w - m, h - m, paint)
                paint.strokeWidth *= 0.5f
                canvas.drawRect(m * 1.4f, m * 1.4f, w - m * 1.4f, h - m * 1.4f, paint)
                paint.style = Paint.Style.FILL
            }
            TemplateMotif.TOPO_CONTOUR -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = max(1.5f, min(w, h) * 0.004f)
                paint.color = Color.argb(65, aR, aG, aB)
                val cx = w * 0.78f
                val cy = h * 0.48f
                for (r in 1..6) {
                    val rad = r * min(w, h) * 0.09f
                    canvas.drawOval(RectF(cx - rad * 1.35f, cy - rad * 0.85f, cx + rad * 1.35f, cy + rad * 0.85f), paint)
                }
                paint.style = Paint.Style.FILL
            }
            TemplateMotif.MAGAZINE_SERIF -> {
                paint.color = Color.argb(40, aR, aG, aB)
                canvas.drawRect(w * 0.07f, h * 0.18f, w * 0.93f, h * 0.185f, paint)
                canvas.drawRect(w * 0.07f, h * 0.82f, w * 0.93f, h * 0.825f, paint)
            }
            TemplateMotif.ISOMETRIC_BLOCKS -> {
                paint.color = Color.argb(38, aR, aG, aB)
                val bw = min(w, h) * 0.18f
                canvas.drawRoundRect(w * 0.72f, h * 0.14f, w * 0.72f + bw, h * 0.14f + bw, 16f, 16f, paint)
                paint.color = Color.argb(28, Color.red(secondary), Color.green(secondary), Color.blue(secondary))
                canvas.drawRoundRect(w * 0.64f, h * 0.28f, w * 0.64f + bw * 0.9f, h * 0.28f + bw * 0.9f, 16f, 16f, paint)
            }
            TemplateMotif.ROUTE_COMPASS -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = max(1.5f, min(w, h) * 0.005f)
                paint.color = Color.argb(75, aR, aG, aB)
                paint.pathEffect = DashPathEffect(floatArrayOf(12f, 10f), -time * 18f)
                val path = Path().apply {
                    moveTo(w * 0.05f, h * 0.72f)
                    quadTo(w * 0.45f, h * 0.25f, w * 0.92f, h * 0.42f)
                }
                canvas.drawPath(path, paint)
                paint.pathEffect = null
                paint.style = Paint.Style.FILL
            }
            TemplateMotif.DUAL_STUDIO -> {
                paint.color = Color.argb(28, aR, aG, aB)
                canvas.drawRoundRect(w * 0.06f, h * 0.2f, w * 0.48f, h * 0.72f, 14f, 14f, paint)
                canvas.drawRoundRect(w * 0.52f, h * 0.2f, w * 0.94f, h * 0.72f, 14f, 14f, paint)
            }
            TemplateMotif.ANALYST_CONSOLE -> {
                paint.color = Color.argb(55, aR, aG, aB)
                canvas.drawRect(0f, 0f, w, max(4f, h * 0.015f), paint)
                drawPerspectiveGrid(canvas, w, h, secondary, time * 0.5f, paint)
            }
        }
    }

    private fun drawWeatherRadarOverlay(
        canvas: Canvas,
        w: Float,
        h: Float,
        accent: Int,
        secondary: Int,
        time: Float,
        paint: Paint,
        fullBg: Boolean,
    ) {
        val cx = w * 0.72f
        val cy = h * 0.48f
        val maxR = min(w, h) * (if (fullBg) 0.42f else 0.35f)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = max(1.2f, min(w, h) * 0.004f)
        paint.color = Color.argb(72, Color.red(accent), Color.green(accent), Color.blue(accent))
        for (i in 1..4) {
            canvas.drawCircle(cx, cy, maxR * i / 4f, paint)
        }
        canvas.drawLine(cx - maxR, cy, cx + maxR, cy, paint)
        canvas.drawLine(cx, cy - maxR, cx, cy + maxR, paint)
        paint.style = Paint.Style.FILL

        // Radar sweep wedge
        val angleDeg = (time * 55f) % 360f
        paint.color = Color.argb(55, Color.red(accent), Color.green(accent), Color.blue(accent))
        canvas.drawArc(RectF(cx - maxR, cy - maxR, cx + maxR, cy + maxR), angleDeg - 42f, 42f, true, paint)

        // Subtle storm echo blobs
        paint.color = Color.argb(80, Color.red(secondary), Color.green(secondary), Color.blue(secondary))
        canvas.drawCircle(cx - maxR * 0.32f, cy - maxR * 0.18f, maxR * 0.16f, paint)
        canvas.drawCircle(cx + maxR * 0.24f, cy + maxR * 0.22f, maxR * 0.11f, paint)
    }

    private fun drawGeoMapOverlay(canvas: Canvas, w: Float, h: Float, accent: Int, secondary: Int, time: Float, paint: Paint) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = max(1f, min(w, h) * 0.003f)
        paint.color = Color.argb(55, Color.red(accent), Color.green(accent), Color.blue(accent))
        val cx = w * 0.78f
        val cy = h * 0.45f
        val r = min(w, h) * 0.44f
        canvas.drawCircle(cx, cy, r, paint)
        for (i in 1..3) {
            val rx = r * (0.28f * i)
            canvas.drawOval(RectF(cx - rx, cy - r, cx + rx, cy + r), paint)
        }
        for (i in -2..2) {
            val yy = cy + r * (i * 0.34f)
            canvas.drawLine(cx - r * 0.92f, yy, cx + r * 0.92f, yy, paint)
        }
        // Pulsing pin
        paint.style = Paint.Style.FILL
        val p = ((time * 1.4f) % 1f)
        paint.color = Color.argb(((1f - p) * 180).toInt(), Color.red(secondary), Color.green(secondary), Color.blue(secondary))
        canvas.drawCircle(cx - r * 0.2f, cy - r * 0.15f, r * 0.04f + r * 0.16f * p, paint)
        paint.color = secondary
        canvas.drawCircle(cx - r * 0.2f, cy - r * 0.15f, max(3f, r * 0.03f), paint)
    }

    private fun drawPerspectiveGrid(canvas: Canvas, w: Float, h: Float, accent: Int, time: Float, paint: Paint) {
        paint.strokeWidth = max(1f, min(w, h) * 0.0025f)
        paint.color = Color.argb(34, Color.red(accent), Color.green(accent), Color.blue(accent))
        val step = max(18f, min(w, h) * 0.09f)
        val drift = (time * 12f) % step
        var x = -step + drift
        while (x < w + step) {
            canvas.drawLine(x, 0f, x, h, paint)
            x += step
        }
        var y = 0f
        while (y < h) {
            canvas.drawLine(0f, y, w, y, paint)
            y += step
        }
    }

    private fun drawDiagonalStripes(canvas: Canvas, w: Float, h: Float, color: Int, paint: Paint) {
        paint.color = color
        paint.strokeWidth = max(6f, min(w, h) * 0.035f)
        val step = paint.strokeWidth * 3.5f
        var x = -h
        while (x < w + h) {
            canvas.drawLine(x, h, x + h * 0.7f, 0f, paint)
            x += step
        }
    }

    private fun drawAmbientMeshGlow(canvas: Canvas, w: Float, h: Float, accent: Int, secondary: Int, time: Float, paint: Paint) {
        val dx = sin(time * 0.6f) * w * 0.05f
        paint.shader = RadialGradient(
            w * 0.8f + dx, h * 0.28f, max(w, h) * 0.65f,
            Color.argb(80, Color.red(accent), Color.green(accent), Color.blue(accent)),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = RadialGradient(
            w * 0.18f - dx, h * 0.78f, max(w, h) * 0.5f,
            Color.argb(55, Color.red(secondary), Color.green(secondary), Color.blue(secondary)),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
    }

    private fun drawCinemaVignette(canvas: Canvas, w: Float, h: Float, paint: Paint) {
        paint.shader = RadialGradient(
            w / 2f, h / 2f, max(w, h) * 0.78f,
            Color.TRANSPARENT, Color.argb(140, 0, 0, 0),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
    }

    private fun drawAnimatedBarChart(
        canvas: Canvas,
        rect: RectF,
        points: List<ChartDataPoint>,
        accent: Int,
        secondary: Int,
        textColor: Int,
        animT: Float,
        time: Float,
        paint: Paint,
    ) {
        if (points.isEmpty()) return
        paint.color = Color.argb(175, 10, 14, 22)
        canvas.drawRoundRect(rect, rect.height() * 0.08f, rect.height() * 0.08f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = max(1.5f, rect.height() * 0.01f)
        paint.color = Color.argb(95, Color.red(accent), Color.green(accent), Color.blue(accent))
        canvas.drawRoundRect(rect, rect.height() * 0.08f, rect.height() * 0.08f, paint)
        paint.style = Paint.Style.FILL

        val innerPad = rect.width() * 0.08f
        val plotLeft = rect.left + innerPad
        val plotRight = rect.right - innerPad
        val plotTop = rect.top + rect.height() * 0.22f
        val plotBottom = rect.bottom - rect.height() * 0.20f
        val plotH = max(10f, plotBottom - plotTop)
        val plotW = max(10f, plotRight - plotLeft)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(205, Color.red(textColor), Color.green(textColor), Color.blue(textColor))
            textSize = (rect.height() * 0.085f).coerceIn(8f, 26f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText("DATA PANEL (SAMPLE)", plotLeft, rect.top + rect.height() * 0.13f, labelPaint)

        val maxVal = max(1f, points.maxOf { it.value })
        val slotW = plotW / points.size
        val barW = slotW * 0.56f

        points.forEachIndexed { idx, pt ->
            val ratio = (pt.value / maxVal).coerceIn(0.05f, 1f)
            val wobble = if (time > 0f) 1f + 0.025f * sin(time * 2.5f + idx).toFloat() else 1f
            val h = plotH * ratio * animT * wobble
            val bx = plotLeft + idx * slotW + (slotW - barW) / 2f
            val by = plotBottom - h
            paint.color = if (idx == points.lastIndex) secondary else accent
            canvas.drawRoundRect(bx, by, bx + barW, plotBottom, 6f, 6f, paint)

            val vPaint = Paint(labelPaint).apply {
                textAlign = Paint.Align.CENTER
                textSize = (rect.height() * 0.075f).coerceIn(7f, 22f)
            }
            canvas.drawText(pt.value.toInt().toString(), bx + barW / 2f, by - 6f, vPaint)
            canvas.drawText(pt.label.take(6), bx + barW / 2f, plotBottom + vPaint.textSize * 1.25f, vPaint)
        }
    }

    private fun drawTrendLineCard(canvas: Canvas, rect: RectF, points: List<ChartDataPoint>, accent: Int, textColor: Int, paint: Paint) {
        paint.color = Color.argb(185, 10, 14, 22)
        canvas.drawRoundRect(rect, rect.height() * 0.08f, rect.height() * 0.08f, paint)
        val innerPad = rect.width() * 0.09f
        val plotLeft = rect.left + innerPad
        val plotRight = rect.right - innerPad
        val plotTop = rect.top + rect.height() * 0.22f
        val plotBottom = rect.bottom - rect.height() * 0.18f
        val maxVal = max(1f, points.maxOfOrNull { it.value } ?: 100f)
        val path = Path()
        points.forEachIndexed { idx, pt ->
            val x = if (points.size == 1) (plotLeft + plotRight) / 2f else plotLeft + (plotRight - plotLeft) * idx / (points.size - 1)
            val y = plotBottom - (plotBottom - plotTop) * (pt.value / maxVal)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            paint.color = accent
            canvas.drawCircle(x, y, max(4f, rect.height() * 0.025f), paint)
        }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = max(3f, rect.height() * 0.02f)
        paint.color = accent
        canvas.drawPath(path, paint)
        paint.style = Paint.Style.FILL
        val tPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = (rect.height() * 0.085f).coerceIn(8f, 24f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("TREND LINE (ILLUSTRATIVE)", plotLeft, rect.top + rect.height() * 0.13f, tPaint)
    }

    private fun drawWeatherCard(canvas: Canvas, rect: RectF, accent: Int, textColor: Int, paint: Paint) {
        paint.color = Color.argb(185, 8, 22, 38)
        canvas.drawRoundRect(rect, rect.height() * 0.09f, rect.height() * 0.09f, paint)
        drawWeatherRadarOverlay(canvas, rect.width(), rect.height(), accent, Color.YELLOW, 0.4f, paint, fullBg = false)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = (rect.height() * 0.22f).coerceIn(14f, 64f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("24°C", rect.left + rect.width() * 0.1f, rect.top + rect.height() * 0.45f, p)
        p.textSize = (rect.height() * 0.09f).coerceIn(9f, 28f)
        p.color = accent
        canvas.drawText("TEMPLATE FORECAST", rect.left + rect.width() * 0.1f, rect.top + rect.height() * 0.62f, p)
        p.color = Color.argb(200, 226, 232, 240)
        canvas.drawText("Replace with local bulletin", rect.left + rect.width() * 0.1f, rect.top + rect.height() * 0.77f, p)
    }

    private fun drawStatCalloutCard(canvas: Canvas, rect: RectF, pt: ChartDataPoint?, accent: Int, textColor: Int, paint: Paint) {
        paint.color = Color.argb(195, 10, 14, 22)
        canvas.drawRoundRect(rect, rect.height() * 0.09f, rect.height() * 0.09f, paint)
        paint.color = accent
        canvas.drawRect(rect.left, rect.top, rect.right, rect.top + max(4f, rect.height() * 0.04f), paint)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = (rect.height() * 0.32f).coerceIn(18f, 92f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("${pt?.value?.toInt() ?: 84}%", rect.centerX(), rect.centerY() + p.textSize * 0.15f, p)
        p.textSize = (rect.height() * 0.09f).coerceIn(9f, 26f)
        p.color = textColor
        canvas.drawText("PLACEHOLDER METRIC", rect.centerX(), rect.bottom - rect.height() * 0.18f, p)
    }

    private fun drawChecklistCard(canvas: Canvas, rect: RectF, accent: Int, textColor: Int, paint: Paint) {
        paint.color = Color.argb(190, 12, 16, 26)
        canvas.drawRoundRect(rect, rect.height() * 0.09f, rect.height() * 0.09f, paint)
        val lines = listOf("Primary Source Attached", "Audio & Pacing Checked", "No Unverified Claims")
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = (rect.height() * 0.095f).coerceIn(9f, 28f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        lines.forEachIndexed { idx, line ->
            val yy = rect.top + rect.height() * (0.28f + idx * 0.24f)
            paint.color = accent
            canvas.drawCircle(rect.left + rect.width() * 0.12f, yy - p.textSize * 0.3f, p.textSize * 0.36f, paint)
            canvas.drawText(line, rect.left + rect.width() * 0.20f, yy, p)
        }
    }

    private fun drawCenterCropBitmap(canvas: Canvas, bmp: Bitmap, dstW: Float, dstH: Float, zoom: Float, alpha: Int) {
        val srcRatio = bmp.width.toFloat() / max(1, bmp.height).toFloat()
        val dstRatio = dstW / max(1f, dstH)
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (bmp.height * dstRatio / zoom).toInt().coerceIn(1, bmp.width)
            val cropH = (bmp.height / zoom).toInt().coerceIn(1, bmp.height)
            val left = (bmp.width - cropW) / 2
            val top = (bmp.height - cropH) / 2
            Rect(left, top, left + cropW, top + cropH)
        } else {
            val cropW = (bmp.width / zoom).toInt().coerceIn(1, bmp.width)
            val cropH = (bmp.width / dstRatio / zoom).toInt().coerceIn(1, bmp.height)
            val left = (bmp.width - cropW) / 2
            val top = (bmp.height - cropH) / 2
            Rect(left, top, left + cropW, top + cropH)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { this.alpha = alpha }
        canvas.drawBitmap(bmp, srcRect, RectF(0f, 0f, dstW, dstH), paint)
    }

    private fun truncateToWidth(text: String, paint: Paint, maxW: Float): String {
        if (paint.measureText(text) <= maxW) return text
        var end = text.length
        while (end > 3 && paint.measureText(text.substring(0, end) + "…") > maxW) {
            end--
        }
        return text.substring(0, max(1, end)) + "…"
    }

    private fun contrastInk(bgColor: Int): Int {
        val lum = (0.299 * Color.red(bgColor) + 0.587 * Color.green(bgColor) + 0.114 * Color.blue(bgColor)) / 255.0
        return if (lum > 0.58) Color.rgb(10, 14, 22) else Color.WHITE
    }
}
