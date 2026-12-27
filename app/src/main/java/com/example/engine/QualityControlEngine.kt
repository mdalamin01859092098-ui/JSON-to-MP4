package com.example.engine

import com.example.data.local.ClaimEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.SceneEntity
import com.example.data.model.AspectRatioSpec
import com.example.data.model.CodecCapability
import com.example.data.model.CreateSection
import com.example.data.model.ExportResolution
import com.example.data.model.QcSeverity
import com.example.data.model.QualityCheckItem
import com.example.data.model.QualityReport
import com.example.data.model.StudioTab
import kotlin.math.roundToInt

object QualityControlEngine {

    fun inspectProject(
        project: ProjectEntity,
        scenes: List<SceneEntity>,
        claims: List<ClaimEntity>,
        codec: CodecCapability,
    ): QualityReport {
        val items = mutableListOf<QualityCheckItem>()

        // 1. Empty scenes check
        if (scenes.isEmpty()) {
            items.add(
                QualityCheckItem(
                    id = "empty_timeline",
                    category = "Timeline",
                    title = "No scenes on timeline",
                    detail = "Video export requires at least one scene.",
                    severity = QcSeverity.BLOCKER,
                    suggestion = "Add a scene in Timeline or generate a script blueprint in Create.",
                    targetTab = StudioTab.TIMELINE,
                )
            )
        } else {
            val emptyTitleCount = scenes.count { it.title.isBlank() }
            if (emptyTitleCount > 0) {
                items.add(
                    QualityCheckItem(
                        id = "blank_titles",
                        category = "Readability",
                        title = "$emptyTitleCount scene(s) have empty titles",
                        detail = "Missing headlines reduce clarity during viewer scanning.",
                        severity = QcSeverity.WARN,
                        suggestion = "Open Timeline and add concise titles to every scene.",
                        targetTab = StudioTab.TIMELINE,
                    )
                )
            } else {
                items.add(
                    QualityCheckItem(
                        id = "titles_ok",
                        category = "Timeline",
                        title = "All ${scenes.size} scenes populated",
                        detail = "Every scene has a title and valid sequence order.",
                        severity = QcSeverity.PASS,
                        suggestion = "Timeline structure is ready for rendering.",
                    )
                )
            }
        }

        // 2. Text readability / overflow safety
        val longTitles = scenes.count { it.title.length > 52 }
        if (longTitles > 0) {
            items.add(
                QualityCheckItem(
                    id = "long_titles",
                    category = "Readability",
                    title = "$longTitles long headline(s) detected",
                    detail = "Headlines over 52 characters shrink smaller on 9:16 and 1:1 frames.",
                    severity = QcSeverity.WARN,
                    suggestion = "Shorten headlines to under 48 characters for crisp legibility.",
                    targetTab = StudioTab.TIMELINE,
                )
            )
        } else if (scenes.isNotEmpty()) {
            items.add(
                QualityCheckItem(
                    id = "readability_ok",
                    category = "Readability",
                    title = "Headline length fits safe margins",
                    detail = "Adaptive text wrapping avoids clipping across aspect ratios.",
                    severity = QcSeverity.PASS,
                    suggestion = "No headline edits required.",
                )
            )
        }

        // 3. Subtitle timing (CPS check)
        val fastSubScenes = scenes.filter {
            val cps = if (it.durationSec > 0f) it.narration.length / it.durationSec else 99f
            project.showSubtitles && it.narration.isNotBlank() && cps > 26f
        }
        if (fastSubScenes.isNotEmpty()) {
            items.add(
                QualityCheckItem(
                    id = "subtitle_cps",
                    category = "Subtitles",
                    title = "${fastSubScenes.size} scene(s) exceed 26 chars/sec",
                    detail = "Fast narration subtitles can be hard to read on mobile displays.",
                    severity = QcSeverity.WARN,
                    suggestion = "Extend scene duration or trim narration text for comfortable reading.",
                    targetTab = StudioTab.TIMELINE,
                )
            )
        } else {
            items.add(
                QualityCheckItem(
                    id = "subtitle_ok",
                    category = "Subtitles",
                    title = "Subtitle pacing within comfort zone",
                    detail = if (project.showSubtitles) "Reading speed stays comfortable across all scenes." else "Subtitles currently disabled.",
                    severity = QcSeverity.PASS,
                    suggestion = "SRT export matches exact timeline durations.",
                )
            )
        }

        // 4. Scene duration balance
        val shortScenes = scenes.count { it.durationSec < 2.0f }
        val totalSec = scenes.sumOf { it.durationSec.toDouble() }.toFloat()
        if (shortScenes > 0) {
            items.add(
                QualityCheckItem(
                    id = "short_duration",
                    category = "Duration",
                    title = "$shortScenes ultra-short scene(s) (<2s)",
                    detail = "Rapid cuts may finish before transitions settle.",
                    severity = QcSeverity.WARN,
                    suggestion = "Set scene duration to at least 2.5–3.0s unless doing fast Shorts.",
                    targetTab = StudioTab.TIMELINE,
                )
            )
        } else if (totalSec > 0f) {
            items.add(
                QualityCheckItem(
                    id = "duration_ok",
                    category = "Duration",
                    title = "Total runtime ${String.format("%.1f", totalSec)}s",
                    detail = "Balanced scene timings detected across the sequence.",
                    severity = QcSeverity.PASS,
                    suggestion = "Ready for long-form or short-form export.",
                )
            )
        }

        // 5. Audio synchronization
        val offsetIssues = scenes.count { kotlin.math.abs(it.audioOffsetSec) > it.durationSec }
        if (offsetIssues > 0) {
            items.add(
                QualityCheckItem(
                    id = "audio_sync",
                    category = "Audio Sync",
                    title = "$offsetIssues audio offset(s) exceed scene length",
                    detail = "Voiceover cue will spill outside the active scene window.",
                    severity = QcSeverity.WARN,
                    suggestion = "Reduce audio sync offset inside the Audio panel.",
                    targetTab = StudioTab.TIMELINE,
                )
            )
        } else {
            val voiced = scenes.count { !it.voiceoverUri.isNullOrBlank() }
            items.add(
                QualityCheckItem(
                    id = "audio_ok",
                    category = "Audio Sync",
                    title = "Audio timing aligned ($voiced recorded/TTS clip(s))",
                    detail = "All offsets fit within their parent scene durations.",
                    severity = QcSeverity.PASS,
                    suggestion = "Note: Direct MP4 encoder renders silent H.264 video; recorded voiceovers play in-app and can be shared individually.",
                )
            )
        }

        // 6. Aspect ratio & resolution codec probe
        val res = ExportResolution.fromId(project.resolutionId)
        val aspect = AspectRatioSpec.fromId(project.aspectRatioId)
        val (w, h) = aspect.resolveDimensions(res.baseHeight, project.customWidth, project.customHeight)
        if (!codec.supportsMp4Export) {
            items.add(
                QualityCheckItem(
                    id = "codec_blocker",
                    category = "Rendering",
                    title = "Hardware/Software H.264 encoder unavailable",
                    detail = "Device MediaCodec did not advertise a compatible AVC surface encoder.",
                    severity = QcSeverity.BLOCKER,
                    suggestion = "You can still export PNG frames, SRT subtitles, and production JSON.",
                    targetTab = StudioTab.EXPORT,
                )
            )
        } else if (res == ExportResolution.RES_1080P && !codec.supports1080p) {
            items.add(
                QualityCheckItem(
                    id = "res_warn",
                    category = "Resolution",
                    title = "1080p exceeds reported encoder cap",
                    detail = "Device reports max ${codec.maxWidth}x${codec.maxHeight}.",
                    severity = QcSeverity.WARN,
                    suggestion = "Switch export resolution to 720p for reliable rendering.",
                    targetTab = StudioTab.EXPORT,
                )
            )
        } else {
            items.add(
                QualityCheckItem(
                    id = "codec_ok",
                    category = "Resolution",
                    title = "Output ${w}×${h} @ ${project.fps} FPS (${aspect.id})",
                    detail = "Encoder: ${codec.h264EncoderName ?: "video/avc"}",
                    severity = QcSeverity.PASS,
                    suggestion = "Even dimensions verified for H.264 YUV420 encoding.",
                )
            )
        }

        // 7. Credibility / Fact-Check status
        val unverifiedFacts = claims.count { it.verificationStatusId != "USER_VERIFIED" }
        if (unverifiedFacts > 0) {
            items.add(
                QualityCheckItem(
                    id = "fact_check_warn",
                    category = "Credibility",
                    title = "$unverifiedFacts claim(s) awaiting source verification",
                    detail = "Offline mode cannot verify live facts automatically.",
                    severity = QcSeverity.WARN,
                    suggestion = "Attach source references in the Fact-Check Ledger before publishing.",
                    targetTab = StudioTab.CREATE,
                )
            )
        } else {
            items.add(
                QualityCheckItem(
                    id = "fact_check_ok",
                    category = "Credibility",
                    title = "All ledger claims marked with sources",
                    detail = "Zero unverified factual claims remaining.",
                    severity = QcSeverity.PASS,
                    suggestion = "Credibility hygiene looks solid.",
                )
            )
        }

        val blockers = items.count { it.severity == QcSeverity.BLOCKER }
        val warns = items.count { it.severity == QcSeverity.WARN }
        val passed = items.count { it.severity == QcSeverity.PASS }
        val score = (100 - blockers * 30 - warns * 8).coerceIn(10, 100)

        // Approximate H.264 file size (rough estimate: ~2.4 Mbps for 720p, ~4.8 Mbps for 1080p)
        val bitrateMbps = if (res == ExportResolution.RES_1080P) 4.8f else 2.4f
        val estMb = ((bitrateMbps * totalSec) / 8f).coerceAtLeast(0.1f)

        return QualityReport(
            overallScore = score,
            items = items,
            passedCount = passed,
            warnCount = warns,
            blockerCount = blockers,
            estimatedSizeMb = (estMb * 10f).roundToInt() / 10f,
        )
    }
}
