package com.example.engine

import com.example.data.local.ProjectEntity
import com.example.data.local.SceneEntity
import com.example.data.model.AspectRatioSpec
import com.example.data.model.BackgroundStyle
import com.example.data.model.TemplateLibrary
import com.example.data.model.TransitionType
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class JsonValidationResult(
    val isValid: Boolean,
    val title: String = "",
    val templateId: String = "breaking_news",
    val aspectRatioId: String = "16:9",
    val resolutionId: String = "720p",
    val fps: Int = 30,
    val watermarkText: String = "CREATIVE STUDIO",
    val hookText: String = "",
    val conclusionText: String = "",
    val scenes: List<SceneEntity> = emptyList(),
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val totalDurationSec: Float = 0f,
    val cleanedJsonPreview: String = "",
)

object JsonProductionEngine {

    val exampleJson: String = """
{
  "projectTitle": "Coastal Storm Briefing",
  "topic": "48-hour coastal weather outlook and preparation steps",
  "templateId": "weather_forecast",
  "aspectRatio": "16:9",
  "resolution": "720p",
  "fps": 30,
  "watermark": "LOCAL DESK",
  "hook": "A fast-moving pressure trough approaches the coast within 48 hours—here is what to watch first.",
  "conclusion": "Check official local meteorological bulletins for live advisories before traveling.",
  "scenes": [
    {
      "title": "48-Hour Coastal Outlook",
      "subtitle": "Template weather briefing • Replace with official data",
      "narration": "A fast-moving pressure trough approaches the coast within 48 hours. Let's inspect timing, wind corridors, and preparation steps.",
      "visualSuggestion": "Animated Doppler radar sweep with coastal rings",
      "lowerThird": "FORECAST DESK  |  REGIONAL OVERVIEW",
      "tickerText": "PLACEHOLDER BRIEFING • VERIFY WITH OFFICIAL METEOROLOGICAL AGENCY",
      "durationSec": 5.0,
      "transition": "fade",
      "animation": "data_pulse",
      "backgroundStyle": "radar",
      "chartData": "Wind:58,Rain:72,Surge:41,Cloud:88",
      "role": "HOOK"
    },
    {
      "title": "Expected Intensity Windows",
      "subtitle": "Illustrative timeline bar chart",
      "narration": "Replace these placeholder values with verified hourly forecast measurements from your local weather office.",
      "visualSuggestion": "Animated bar chart displaying 6-hour forecast blocks",
      "lowerThird": "TIMING  |  ILLUSTRATIVE PLACEHOLDER",
      "tickerText": "SOURCE REQUIRED: ATTACH LOCAL WEATHER BULLETIN IN FACT-CHECK LEDGER",
      "durationSec": 5.5,
      "transition": "slide_left",
      "animation": "data_pulse",
      "backgroundStyle": "chart",
      "chartData": "06h:35,12h:68,18h:84,00h:49",
      "role": "EVIDENCE"
    },
    {
      "title": "Three Readiness Checks",
      "subtitle": "Clear summary and official guidance reminder",
      "narration": "Secure loose outdoor items, confirm battery lighting, and follow official local emergency channels for updates.",
      "visualSuggestion": "Clean closing card with source verification badge",
      "lowerThird": "SAFETY SUMMARY  |  OFFLINE TEMPLATE",
      "tickerText": "END OF BRIEFING • EXPORT LOCALLY TO MP4 OR SRT",
      "durationSec": 4.5,
      "transition": "fade",
      "animation": "hold_clean",
      "backgroundStyle": "template",
      "chartData": "Alerts:95,Plan:85,Supplies:80,Check:90",
      "role": "CONCLUSION"
    }
  ]
}
    """.trimIndent()

    val schemaExplanation: String =
        "Paste any structured JSON (even wrapped in ```json code blocks). Automatically detects scenes, slides, segments, shots, chapters, or a root JSON array — mapping title/headline, narration/script/voiceover/text, and duration/seconds automatically."

    /**
     * Extracts clean JSON text from raw clipboard content (strips markdown fences or extra wrapper prose).
     */
    private fun extractCleanJson(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""

        // Strip markdown ```json ... ``` blocks
        val fenceRegex = Regex("```(?:json|JSON)?\\s*([\\s\\S]*?)```")
        val fenceMatch = fenceRegex.find(trimmed)
        val candidate = fenceMatch?.groupValues?.getOrNull(1)?.trim() ?: trimmed

        // Find outermost object or array bounds if surrounding text exists
        val firstObj = candidate.indexOf('{')
        val firstArr = candidate.indexOf('[')
        val start = when {
            firstObj == -1 && firstArr == -1 -> return candidate
            firstObj == -1 -> firstArr
            firstArr == -1 -> firstObj
            else -> minOf(firstObj, firstArr)
        }
        val endChar = if (candidate[start] == '{') '}' else ']'
        val end = candidate.lastIndexOf(endChar)
        return if (end > start) candidate.substring(start, end + 1).trim() else candidate
    }

    private fun JSONObject.firstNonBlankString(vararg keys: String): String {
        for (k in keys) {
            if (has(k) && !isNull(k)) {
                val v = optString(k, "").trim()
                if (v.isNotEmpty() && !v.equals("null", ignoreCase = true)) return v
            }
        }
        return ""
    }

    private fun JSONObject.parseDurationSeconds(): Pair<Float, Boolean> {
        val keys = listOf("durationSec", "duration_sec", "duration", "seconds", "sec", "length", "time")
        for (k in keys) {
            if (!has(k) || isNull(k)) continue
            val raw = opt(k)
            val parsed: Float? = when (raw) {
                is Number -> raw.toFloat()
                is String -> Regex("(\\d+(?:\\.\\d+)?)").find(raw)?.groupValues?.getOrNull(1)?.toFloatOrNull()
                else -> null
            }
            if (parsed != null && parsed > 0f) {
                return parsed to true
            }
        }
        return 5.0f to false
    }

    private fun JSONObject.extractChartCsv(): String {
        val keys = listOf("chartData", "chart_data", "data", "metrics", "stats")
        for (k in keys) {
            if (!has(k) || isNull(k)) continue
            val raw = opt(k)
            when (raw) {
                is String -> if (raw.contains(":")) return raw
                is JSONArray -> {
                    val items = mutableListOf<String>()
                    for (i in 0 until minOf(raw.length(), 6)) {
                        val o = raw.optJSONObject(i) ?: continue
                        val lbl = o.firstNonBlankString("label", "name", "key", "x").take(10)
                        val valNum = o.optDouble("value", o.optDouble("y", Double.NaN))
                        if (lbl.isNotBlank() && !valNum.isNaN()) {
                            items.add("$lbl:${valNum.toInt()}")
                        }
                    }
                    if (items.isNotEmpty()) return items.joinToString(",")
                }
                is JSONObject -> {
                    val items = mutableListOf<String>()
                    val it = raw.keys()
                    while (it.hasNext() && items.size < 6) {
                        val key = it.next()
                        val num = raw.optDouble(key, Double.NaN)
                        if (!num.isNaN()) items.add("${key.take(10)}:${num.toInt()}")
                    }
                    if (items.isNotEmpty()) return items.joinToString(",")
                }
            }
        }
        return "Q1:38,Q2:64,Q3:52,Q4:79"
    }

    fun validateAndParse(rawJson: String): JsonValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        val cleaned = extractCleanJson(rawJson)
        if (cleaned.isBlank()) {
            return JsonValidationResult(
                isValid = false,
                errors = listOf("JSON box is empty. Tap 'Paste JSON' or 'Example' to load your prompt."),
            )
        }

        // Accept either a root JSONObject OR a direct JSONArray of scenes
        var rootObj: JSONObject? = null
        var scenesArray: JSONArray? = null

        try {
            if (cleaned.startsWith("[")) {
                scenesArray = JSONArray(cleaned)
                warnings.add("Detected root JSON array — auto-wrapped as a new project.")
            } else {
                rootObj = JSONObject(cleaned)
            }
        } catch (e: JSONException) {
            return JsonValidationResult(
                isValid = false,
                errors = listOf("Invalid JSON syntax: ${e.message ?: "Check commas, quotes, and brackets."}"),
            )
        }

        val root = rootObj
        if (scenesArray == null && root != null) {
            val arrayKeys = listOf("scenes", "slides", "segments", "shots", "chapters", "sections", "clips", "storyboard", "script", "frames", "items")
            for (k in arrayKeys) {
                val candidate = root.optJSONArray(k)
                if (candidate != null && candidate.length() > 0) {
                    scenesArray = candidate
                    if (k != "scenes") warnings.add("Auto-mapped '$k' array into timeline scenes.")
                    break
                }
            }
            // Fallback: if no array but root has title/script/narration/text, create 1 scene cleanly
            if (scenesArray == null) {
                val singleText = root.firstNonBlankString("narration", "script", "voiceover", "text", "body", "content", "description", "summary")
                val singleTitle = root.firstNonBlankString("projectTitle", "title", "headline", "topic", "name")
                if (singleTitle.isNotBlank() || singleText.isNotBlank()) {
                    scenesArray = JSONArray().put(root)
                    warnings.add("No 'scenes' array found — created 1 scene from top-level prompt fields.")
                }
            }
        }

        if (scenesArray == null || scenesArray.length() == 0) {
            errors.add("Could not find any scenes/slides in this JSON. Add a 'scenes' array with at least 1 object.")
            return JsonValidationResult(isValid = false, errors = errors, warnings = warnings)
        }

        val rawTitle = root?.firstNonBlankString("projectTitle", "project_title", "title", "headline", "topic", "name") ?: ""
        val firstSceneTitle = scenesArray.optJSONObject(0)?.firstNonBlankString("title", "headline", "heading", "name") ?: ""
        val title = rawTitle.ifBlank { firstSceneTitle.ifBlank { "JSON Production" } }

        val templateIdRaw = root?.firstNonBlankString("templateId", "template_id", "template", "style") ?: "breaking_news"
        val matchedTemplate = TemplateLibrary.allTemplates.firstOrNull {
            it.id.equals(templateIdRaw, ignoreCase = true) ||
                it.name.equals(templateIdRaw, ignoreCase = true) ||
                it.category.equals(templateIdRaw, ignoreCase = true)
        }
        val templateId = if (matchedTemplate != null) matchedTemplate.id else {
            if (templateIdRaw.isNotBlank() && templateIdRaw != "breaking_news") {
                warnings.add("Template '$templateIdRaw' not found — using 'breaking_news'.")
            }
            "breaking_news"
        }

        val aspectRaw = root?.firstNonBlankString("aspectRatio", "aspect_ratio", "ratio", "format") ?: "16:9"
        val aspectSpec = AspectRatioSpec.entries.firstOrNull { it.id.equals(aspectRaw, ignoreCase = true) }
        val aspectId = aspectSpec?.id ?: "16:9"

        val resRaw = root?.firstNonBlankString("resolution", "quality") ?: "720p"
        val resId = if (resRaw.contains("1080")) "1080p" else "720p"

        val fpsRaw = root?.optInt("fps", 30) ?: 30
        val fps = if (fpsRaw in listOf(24, 30, 60)) fpsRaw else 30

        val parsedScenes = mutableListOf<SceneEntity>()
        for (i in 0 until scenesArray.length()) {
            val rawItem = scenesArray.opt(i)
            val item: JSONObject = when (rawItem) {
                is JSONObject -> rawItem
                is String -> JSONObject().put("title", "Scene ${i + 1}").put("narration", rawItem)
                else -> {
                    warnings.add("Skipped invalid scene entry #${i + 1}.")
                    continue
                }
            }

            val sNarration = item.firstNonBlankString("narration", "script", "voiceover", "voice_over", "text", "body", "content", "description", "dialogue", "copy")
            val sTitle = item.firstNonBlankString("title", "headline", "heading", "name", "header", "label", "topic")
                .ifBlank {
                    sNarration.split(" ").take(6).joinToString(" ").trim().ifBlank { "Scene ${i + 1}" }
                }
            val sSubtitle = item.firstNonBlankString("subtitle", "subheadline", "tagline", "summary", "caption")
            val sVisual = item.firstNonBlankString("visualSuggestion", "visual_suggestion", "visual", "visual_prompt", "image_prompt", "broll", "media_description", "scene_description")
            val sLowerThird = item.firstNonBlankString("lowerThird", "lower_third", "strap", "banner").ifBlank { sTitle.take(40) }
            val sTicker = item.firstNonBlankString("tickerText", "ticker_text", "ticker", "marquee")
            val (duration, _) = item.parseDurationSeconds()
            if (duration < 1f || duration > 120f) {
                warnings.add("Scene #${i + 1} duration clamped into 1.0s–120.0s range.")
            }

            val transitionRaw = item.firstNonBlankString("transition", "transitionId").ifBlank { "fade" }
            val validTrans = TransitionType.entries.firstOrNull { it.id.equals(transitionRaw, ignoreCase = true) }?.id ?: "fade"

            val bgRaw = item.firstNonBlankString("backgroundStyle", "background_style", "background").ifBlank { "template" }
            val validBg = BackgroundStyle.entries.firstOrNull { it.id.equals(bgRaw, ignoreCase = true) }?.id ?: "template"

            parsedScenes.add(
                SceneEntity(
                    projectId = 0,
                    orderIndex = parsedScenes.size,
                    title = sTitle,
                    subtitle = sSubtitle,
                    narration = sNarration,
                    visualSuggestion = sVisual,
                    lowerThird = sLowerThird,
                    tickerText = sTicker,
                    durationSec = duration.coerceIn(1f, 120f),
                    transitionId = validTrans,
                    animationId = item.firstNonBlankString("animation", "animationId").ifBlank { "kinetic_rise" },
                    backgroundStyleId = validBg,
                    chartDataCsv = item.extractChartCsv(),
                    mediaUri = item.firstNonBlankString("mediaUri", "media_uri", "imageUri").ifBlank { null },
                    roleTag = item.firstNonBlankString("role", "type", "tag").ifBlank {
                        when (i) {
                            0 -> "HOOK"
                            scenesArray.length() - 1 -> "CONCLUSION"
                            else -> "SECTION"
                        }
                    }.uppercase(),
                )
            )
        }

        val isValid = parsedScenes.isNotEmpty()
        return JsonValidationResult(
            isValid = isValid,
            title = title,
            templateId = templateId,
            aspectRatioId = aspectId,
            resolutionId = resId,
            fps = fps,
            watermarkText = root?.firstNonBlankString("watermark", "brand", "channel") ?: "CREATIVE STUDIO",
            hookText = root?.firstNonBlankString("hook", "opening_hook") ?: parsedScenes.firstOrNull()?.narration.orEmpty(),
            conclusionText = root?.firstNonBlankString("conclusion", "outro", "summary") ?: parsedScenes.lastOrNull()?.narration.orEmpty(),
            scenes = parsedScenes,
            errors = errors,
            warnings = warnings,
            totalDurationSec = parsedScenes.sumOf { it.durationSec.toDouble() }.toFloat(),
            cleanedJsonPreview = cleaned,
        )
    }

    fun exportProjectToJson(project: ProjectEntity, scenes: List<SceneEntity>): String {
        val root = JSONObject()
        root.put("projectTitle", project.title)
        root.put("topic", project.topic)
        root.put("audience", project.audience)
        root.put("templateId", project.templateId)
        root.put("aspectRatio", project.aspectRatioId)
        root.put("resolution", project.resolutionId)
        root.put("fps", project.fps)
        root.put("watermark", project.watermarkText)
        root.put("hook", project.hookText)
        root.put("conclusion", project.conclusionText)
        val arr = JSONArray()
        scenes.sortedBy { it.orderIndex }.forEach { s ->
            val obj = JSONObject()
            obj.put("title", s.title)
            obj.put("subtitle", s.subtitle)
            obj.put("narration", s.narration)
            obj.put("visualSuggestion", s.visualSuggestion)
            obj.put("lowerThird", s.lowerThird)
            obj.put("tickerText", s.tickerText)
            obj.put("durationSec", s.durationSec.toDouble())
            obj.put("transition", s.transitionId)
            obj.put("animation", s.animationId)
            obj.put("backgroundStyle", s.backgroundStyleId)
            obj.put("chartData", s.chartDataCsv)
            obj.put("role", s.roleTag)
            if (!s.mediaUri.isNullOrBlank()) obj.put("mediaUri", s.mediaUri)
            arr.put(obj)
        }
        root.put("scenes", arr)
        return root.toString(2)
    }
}
