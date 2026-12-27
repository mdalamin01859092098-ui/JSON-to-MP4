package com.example.engine

import com.example.data.local.ClaimEntity
import com.example.data.local.SceneEntity
import com.example.data.model.RetentionReport
import com.example.data.model.TemplateLibrary
import kotlin.math.roundToInt

data class GeneratedBlueprint(
    val topic: String,
    val title: String,
    val audience: String,
    val hook: String,
    val conclusion: String,
    val recommendedTemplateId: String,
    val scenes: List<SceneEntity>,
    val claims: List<ClaimEntity>,
    val analysisSummary: String,
)

object ContentIntelligenceEngine {

    fun generateBlueprint(
        rawTopic: String,
        targetAudienceInput: String = "",
        tone: String = "Documentary",
        sceneCount: Int = 5,
    ): GeneratedBlueprint {
        val topic = rawTopic.trim().ifBlank { "How Renewable Microgrids Work" }
        val lower = topic.lowercase()

        val recommendedTemplateId = when {
            lower.containsAny("weather", "storm", "rain", "forecast", "hurricane", "heat", "climate") -> "weather_forecast"
            lower.containsAny("breaking", "alert", "urgent", "live", "news", "headline") -> "breaking_news"
            lower.containsAny("market", "stock", "finance", "economy", "inflation", "bank", "budget") -> "financial_news"
            lower.containsAny("tech", "software", "chip", "hardware", "robot", "code", "app", "phone") -> "technology_news"
            lower.containsAny("history", "ancient", "century", "war", "archive", "empire") -> "historical_documentary"
            lower.containsAny("science", "space", "physics", "biology", "ocean", "cell", "planet") -> "science_explainer"
            lower.containsAny("map", "country", "border", "city", "geography", "river", "mountain") -> "geographic_visualization"
            lower.containsAny("data", "chart", "study", "survey", "metric", "report") -> "data_journalism"
            lower.containsAny("travel", "journey", "island", "explore", "guide") -> "travel_documentary"
            lower.containsAny("short", "reel", "tiktok", "quick", "60s") -> "social_media_shorts"
            lower.containsAny("business", "strategy", "team", "company", "pitch") -> "corporate_presentation"
            tone.equals("News", ignoreCase = true) -> "international_news"
            tone.equals("Educational", ignoreCase = true) -> "educational_explainer"
            tone.equals("Investigative", ignoreCase = true) -> "investigative_doc"
            tone.equals("Storytelling", ignoreCase = true) -> "cinematic_storytelling"
            else -> "documentary_cinematic"
        }

        val template = TemplateLibrary.getById(recommendedTemplateId)

        val inferredAudience = targetAudienceInput.trim().ifBlank {
            when (template.category) {
                "News" -> "Informed general viewers seeking concise, verified briefings"
                "Weather" -> "Local residents & travelers tracking upcoming conditions"
                "Business" -> "Analysts, founders & decision-makers"
                "Education" -> "Curious learners, students & self-educators"
                "Data" -> "Evidence-focused readers & journalists"
                "Social" -> "Mobile-first viewers looking for crisp visual takeaways"
                else -> "General viewers interested in clear, fact-grounded storytelling"
            }
        }

        val cleanHeadline = topic.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { w ->
                w.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
            .take(56)

        val title = when (tone) {
            "News" -> "Inside $cleanHeadline: What We Know"
            "Educational" -> "$cleanHeadline Explained Clearly"
            "Investigative" -> "Examining $cleanHeadline: The Core Evidence"
            "Storytelling" -> "The Story Behind $cleanHeadline"
            else -> "$cleanHeadline: A Grounded Breakdown"
        }

        val hook = "Have you ever wondered what actually drives $topic—and why the first answer most people hear is incomplete? Let's trace the real mechanics step by step."
        val conclusion = "Returning to the question we opened with: understanding $topic comes down to checking primary evidence, watching the trade-offs, and applying the facts thoughtfully."

        val safeCount = sceneCount.coerceIn(3, 8)
        val scenes = mutableListOf<SceneEntity>()

        // Scene 0: Opening Hook (Curiosity Gap + Open Loop)
        scenes.add(
            SceneEntity(
                projectId = 0,
                orderIndex = 0,
                title = cleanHeadline,
                subtitle = "Opening Hook • Curiosity gap & promise",
                narration = hook,
                visualSuggestion = "Strong visual opener using ${template.name} palette. Reveal title after 0.6s.",
                lowerThird = "${template.badgeLabel}  |  $cleanHeadline",
                tickerText = "TEMPLATE SCRIPT • NO FABRICATED STATS • ATTACH VERIFIED SOURCES BEFORE EXPORT",
                durationSec = 5.5f,
                transitionId = template.defaultTransition.id,
                animationId = template.defaultAnimation.id,
                backgroundStyleId = template.defaultBackground.id,
                chartDataCsv = "Step 1:30,Step 2:55,Step 3:72,Goal:90",
                roleTag = "HOOK",
            )
        )

        // Middle structured scenes (Context, Mechanism, Pattern Interrupt, Evidence Placeholder, Implications)
        val middleTemplates = listOf(
            Triple(
                "What Matters Most First",
                "Context & stakes — set clear viewer expectations",
                "To understand $topic without hype, start with the fundamentals. What changed recently, and who feels the practical effect first?",
            ) to Triple("CONTEXT", "grid", "kinetic_rise"),
            Triple(
                "How the System Actually Works",
                "Core mechanism explained in plain language",
                "Think of $topic as three linked parts: inputs, constraints, and feedback. When one shifts, the rest adjust to keep balance.",
            ) to Triple("SECTION", "mesh", "type_reveal"),
            Triple(
                "The Surprising Trade-Off",
                "Pattern interrupt • Relevant viewer question",
                "Pause and ask yourself: if one approach looks faster, what hidden cost does it shift elsewhere? That trade-off explains most real-world debates.",
            ) to Triple("INTERRUPT", "chart", "data_pulse"),
            Triple(
                "What the Evidence Shows",
                "Insert verified data & cite primary sources",
                "Here is where verified data belongs. Replace this placeholder chart with measurements from a primary dataset you have independently checked.",
            ) to Triple("EVIDENCE", "chart", "data_pulse"),
            Triple(
                "Regional & Human Lens",
                "Real-world framing — distinguish facts from estimates",
                "Conditions vary widely by location and community. Mark clearly which statements are verified observations and which are estimates or forecasts.",
            ) to Triple("SECTION", "map", "slow_push"),
        )

        val middleNeeded = (safeCount - 2).coerceAtLeast(1)
        for (i in 0 until middleNeeded) {
            val (texts, meta) = middleTemplates[i % middleTemplates.size]
            val (sTitle, sSub, sNarr) = texts
            val (role, bg, anim) = meta
            scenes.add(
                SceneEntity(
                    projectId = 0,
                    orderIndex = scenes.size,
                    title = sTitle,
                    subtitle = sSub,
                    narration = sNarr,
                    visualSuggestion = "Supporting ${if (bg == "chart") "animated chart graphic (replace placeholder numbers)" else "themed visual frame"} for scene ${i + 2}.",
                    lowerThird = "$role  |  ${cleanHeadline.take(26)}",
                    tickerText = "VERIFY FACTUAL CLAIMS IN FACT-CHECK LEDGER • LOCAL OFFLINE DRAFT",
                    durationSec = 5.5f,
                    transitionId = if (i % 2 == 0) "slide_left" else "fade",
                    animationId = anim,
                    backgroundStyleId = if (template.id == "weather_forecast" && i == 1) "radar" else bg,
                    chartDataCsv = "A:40,B:65,C:50,D:80",
                    roleTag = role,
                )
            )
        }

        // Closing Conclusion (Resolves Open Loop)
        scenes.add(
            SceneEntity(
                projectId = 0,
                orderIndex = scenes.size,
                title = "Key Takeaways & Next Step",
                subtitle = "Loop resolved • Verified conclusion",
                narration = conclusion,
                visualSuggestion = "Clean editorial close with summary points and attached source credits.",
                lowerThird = "SUMMARY  |  LOOP RESOLVED",
                tickerText = "READY FOR REVIEW • RUN QUALITY CONTROL BEFORE LOCAL MP4 EXPORT",
                durationSec = 5.0f,
                transitionId = "fade",
                animationId = "hold_clean",
                backgroundStyleId = "template",
                chartDataCsv = "Clarity:90,Sources:85,Pacing:88,Hook:82",
                roleTag = "CONCLUSION",
            )
        )

        // Credibility-safe placeholder claims (ZERO invented statistics or fake citations!)
        val claims = listOf(
            ClaimEntity(
                projectId = 0,
                statement = "Core factual claim about $topic — add exact figures only from a verified primary document.",
                categoryId = "FACT",
                verificationStatusId = "NEEDS_SOURCE",
                sourceTitle = "",
                sourceNote = "Flagged automatically: offline engine never invents statistics or citations.",
            ),
            ClaimEntity(
                projectId = 0,
                statement = "Editorial interpretation or trade-off perspective on $topic.",
                categoryId = "OPINION",
                verificationStatusId = "UNVERIFIED",
                sourceTitle = "",
                sourceNote = "Clearly label as analysis/opinion when narrating.",
            ),
            ClaimEntity(
                projectId = 0,
                statement = "Forward-looking outlook or forecast scenario related to $topic.",
                categoryId = "PREDICTION",
                verificationStatusId = "NEEDS_SOURCE",
                sourceTitle = "",
                sourceNote = "Distinguish estimates and forecasts from observed facts.",
            ),
        )

        val summary = "Local analysis matched \"$cleanHeadline\" to the ${template.name} design system (${template.category}). Built a $safeCount-scene retention arc with an opening curiosity hook, pattern interrupt, evidence slot flagged for source attachment, and loop-closing conclusion. No external APIs or invented statistics were used."

        return GeneratedBlueprint(
            topic = topic,
            title = title,
            audience = inferredAudience,
            hook = hook,
            conclusion = conclusion,
            recommendedTemplateId = recommendedTemplateId,
            scenes = scenes,
            claims = claims,
            analysisSummary = summary,
        )
    }

    fun analyzeRetention(
        hook: String,
        conclusion: String,
        scenes: List<SceneEntity>,
    ): RetentionReport {
        val totalNarration = scenes.joinToString(" ") { it.narration }
        val totalWords = totalNarration.split(Regex("\\s+")).count { it.isNotBlank() }
        val totalDurationSec = scenes.sumOf { it.durationSec.toDouble() }.toFloat().coerceAtLeast(1f)
        val wpm = ((totalWords / totalDurationSec) * 60f).roundToInt()

        val hookLower = hook.lowercase()
        val hasQuestion = hook.contains("?")
        val hasCuriosityWord = hookLower.containsAny("why", "how", "what", "hidden", "secret", "first", "actually", "shift", "question", "wondered")
        val hookStrength = (42 + (if (hasQuestion) 24 else 0) + (if (hasCuriosityWord) 22 else 0) + (if (hook.length in 35..190) 12 else 4)).coerceIn(25, 100)

        val detectedQuestions = scenes.count { it.narration.contains("?") }
        val detectedInterrupts = scenes.count {
            it.roleTag == "INTERRUPT" || it.transitionId == "wipe_bar" || it.backgroundStyleId in setOf("chart", "radar", "map")
        }
        val loopKeywords = listOf("later", "opening", "question", "returning", "close the loop", "trace", "unpack", "first answer")
        val detectedLoops = if (loopKeywords.any { totalNarration.lowercase().contains(it) }) {
            (if (conclusion.lowercase().containsAny("return", "open", "question", "takeaway")) 2 else 1)
        } else 0

        val avgDuration = if (scenes.isEmpty()) 0f else totalDurationSec / scenes.size
        val pacingScore = when {
            scenes.size < 2 -> 40
            avgDuration in 3.5f..8.0f -> 92
            avgDuration in 2.5f..11.0f -> 78
            else -> 58
        }

        val loopClarity = (45 + detectedLoops * 24 + (if (conclusion.isNotBlank()) 12 else 0)).coerceIn(30, 100)

        val readabilityScore = when {
            wpm in 115..165 -> 95
            wpm in 85..190 -> 82
            wpm in 50..220 -> 68
            else -> 52
        }

        val overall = ((hookStrength * 0.28f) + (pacingScore * 0.24f) + (loopClarity * 0.24f) + (readabilityScore * 0.24f)).roundToInt()

        val tips = mutableListOf<String>()
        if (!hasQuestion) tips.add("Add a genuine question in your opening hook to create a non-clickbait curiosity gap.")
        if (detectedInterrupts == 0) tips.add("Add a chart, map, or wipe transition mid-way to introduce a visual pattern interrupt.")
        if (wpm > 175) tips.add("Narration pace is brisk ($wpm WPM). Consider extending scene durations for comfortable comprehension.")
        if (wpm in 1..95) tips.add("Narration is concise ($wpm WPM). Tightening long pauses keeps momentum steady.")
        if (detectedLoops == 0) tips.add("Reference your opening question in the closing scene to satisfy the narrative loop.")
        if (scenes.size < 4) tips.add("Consider adding an evidence or example scene between context and conclusion.")
        if (tips.isEmpty()) tips.add("Strong retention structure: clear hook, balanced pacing, visual interrupts, and a resolved closing loop.")

        return RetentionReport(
            score = overall,
            hookStrength = hookStrength,
            pacingScore = pacingScore,
            loopClarity = loopClarity,
            readabilityScore = readabilityScore,
            estimatedWordsPerMin = wpm,
            detectedLoops = detectedLoops,
            detectedQuestions = detectedQuestions,
            detectedPatternInterrupts = detectedInterrupts,
            coachingTips = tips,
        )
    }

    private fun String.containsAny(vararg words: String): Boolean = words.any { this.contains(it) }
}
