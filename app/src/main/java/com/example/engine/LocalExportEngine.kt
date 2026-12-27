package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.Surface
import com.example.data.local.ProjectEntity
import com.example.data.local.SceneEntity
import com.example.data.model.AspectRatioSpec
import com.example.data.model.CodecCapability
import com.example.data.model.ExportResolution
import com.example.data.model.GraphicDesignState
import com.example.data.model.TemplateLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.coroutines.coroutineContext
import kotlin.math.max
import kotlin.math.roundToInt

data class ExportOutputResult(
    val fileName: String,
    val filePath: String,
    val fileSizeBytes: Long,
    val savedToGallery: Boolean,
    val format: String,
    val durationSec: Float,
)

object LocalExportEngine {

    private const val MIME_AVC = "video/avc"

    fun probeCodecCapabilities(): CodecCapability {
        return try {
            val codecList = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            val encoderInfo = codecList.codecInfos.firstOrNull { info ->
                info.isEncoder && info.supportedTypes.any { it.equals(MIME_AVC, ignoreCase = true) }
            }
            if (encoderInfo == null) {
                CodecCapability(
                    h264EncoderName = null,
                    supportsMp4Export = false,
                    maxWidth = 0,
                    maxHeight = 0,
                    maxFrameRate = 0,
                    supports1080p = false,
                    supports60Fps = false,
                    notes = "No H.264 encoder detected. PNG, SRT, and JSON exports remain available.",
                )
            } else {
                val caps = encoderInfo.getCapabilitiesForType(MIME_AVC).videoCapabilities
                val maxW = caps?.supportedWidths?.upper ?: 1280
                val maxH = caps?.supportedHeights?.upper ?: 720
                val maxFps = caps?.supportedFrameRates?.upper?.toInt() ?: 30
                val supports1080 = maxW >= 1920 || maxH >= 1080
                val supports60 = maxFps >= 60
                CodecCapability(
                    h264EncoderName = encoderInfo.name,
                    supportsMp4Export = true,
                    maxWidth = maxW,
                    maxHeight = maxH,
                    maxFrameRate = maxFps,
                    supports1080p = supports1080,
                    supports60Fps = supports60,
                    notes = "Local on-device MP4 encoding ready via Android MediaCodec + MediaMuxer.",
                )
            }
        } catch (e: Exception) {
            CodecCapability(
                h264EncoderName = null,
                supportsMp4Export = false,
                maxWidth = 0,
                maxHeight = 0,
                maxFrameRate = 0,
                supports1080p = false,
                supports60Fps = false,
                notes = "Codec probe fallback: ${e.message ?: "unknown error"}.",
            )
        }
    }

    private fun exportsDir(context: Context): File =
        File(context.filesDir, "exports").apply { if (!exists()) mkdirs() }

    private fun safeSlug(name: String): String =
        name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "studio_project" }.take(32)

    suspend fun exportVideoMp4(
        context: Context,
        project: ProjectEntity,
        scenes: List<SceneEntity>,
        onProgress: (Float, String) -> Unit,
    ): ExportOutputResult = withContext(Dispatchers.Default) {
        require(scenes.isNotEmpty()) { "Add at least one scene before exporting video." }

        val aspect = AspectRatioSpec.fromId(project.aspectRatioId)
        val res = ExportResolution.fromId(project.resolutionId)
        val (rawW, rawH) = aspect.resolveDimensions(res.baseHeight, project.customWidth, project.customHeight)
        val width = max(320, (rawW / 16) * 16)
        val height = max(240, (rawH / 16) * 16)
        val fps = project.fps.coerceIn(24, 60)
        val bitrate = if (res == ExportResolution.RES_1080P) 4_800_000 else 2_400_000

        val template = TemplateLibrary.getById(project.templateId)
        val orderedScenes = scenes.sortedBy { it.orderIndex }
        val totalDurationSec = orderedScenes.sumOf { it.durationSec.toDouble() }.toFloat().coerceAtLeast(1f)
        val totalFrames = max(1, (totalDurationSec * fps).roundToInt())

        val fileName = "${safeSlug(project.title)}_${aspect.id.replace(':', 'x')}_${res.id}_${System.currentTimeMillis() / 1000}.mp4"
        val outFile = File(exportsDir(context), fileName)

        // Pre-decode any scene background bitmaps once for smooth encoding
        val sceneBitmaps = orderedScenes.associate { scene ->
            scene.id to decodeScaledBitmap(context, scene.mediaUri, width, height)
        }

        val format = MediaFormat.createVideoFormat(MIME_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val encoder = MediaCodec.createEncoderByType(MIME_AVC)
        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var inputSurface: Surface? = null
        var muxerStarted = false
        var trackIndex = -1
        val bufferInfo = MediaCodec.BufferInfo()

        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = encoder.createInputSurface()
            encoder.start()

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) encoder.signalEndOfInputStream()
                var tries = 0
                while (true) {
                    val outIdx = encoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream || ++tries > 40) break
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                trackIndex = muxer.addTrack(encoder.outputFormat)
                                muxer.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val encodedData = encoder.getOutputBuffer(outIdx)
                            if (encodedData != null && bufferInfo.size > 0 && muxerStarted) {
                                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                    encodedData.position(bufferInfo.offset)
                                    encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                    muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                                }
                            }
                            encoder.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            // Build cumulative timeline lookup
            var globalFrame = 0
            var sceneStartTime = 0f
            orderedScenes.forEachIndexed { sIdx, scene ->
                val sceneFrames = max(1, (scene.durationSec * fps).roundToInt())
                val bmp = sceneBitmaps[scene.id]
                for (f in 0 until sceneFrames) {
                    if (!coroutineContext.isActive) throw IllegalStateException("Export canceled by user.")
                    val localTime = f.toFloat() / fps
                    val globalTime = sceneStartTime + localTime

                    val canvas: Canvas = inputSurface.lockCanvas(null)
                    try {
                        SceneCanvasRenderer.renderSceneFrame(
                            canvas = canvas,
                            width = width.toFloat(),
                            height = height.toFloat(),
                            scene = scene,
                            template = template,
                            sceneLocalTimeSec = localTime,
                            globalTimeSec = globalTime,
                            showSubtitles = project.showSubtitles,
                            showTicker = project.showTicker,
                            showWatermark = project.showWatermark,
                            watermarkText = project.watermarkText,
                            bgBitmap = bmp,
                        )
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }

                    drainEncoder(false)
                    globalFrame++
                    if (globalFrame % max(1, fps / 4) == 0 || globalFrame == totalFrames) {
                        val pct = (globalFrame.toFloat() / totalFrames).coerceIn(0f, 0.96f)
                        onProgress(pct, "Rendering scene ${sIdx + 1}/${orderedScenes.size} • Frame $globalFrame/$totalFrames")
                    }
                }
                sceneStartTime += scene.durationSec
            }

            onProgress(0.97f, "Finalizing MP4 container...")
            drainEncoder(true)
        } finally {
            sceneBitmaps.values.forEach { it?.recycle() }
            try { inputSurface?.release() } catch (_: Exception) {}
            try { encoder.stop() } catch (_: Exception) {}
            try { encoder.release() } catch (_: Exception) {}
            try { if (muxerStarted) muxer.stop() } catch (_: Exception) {}
            try { muxer.release() } catch (_: Exception) {}
        }

        if (!outFile.exists() || outFile.length() == 0L) {
            throw IllegalStateException("Encoder produced an empty MP4 file. Try 720p @ 30 FPS.")
        }

        val savedToGallery = saveVideoToMediaStore(context, outFile, fileName)
        onProgress(1f, "MP4 export complete!")

        ExportOutputResult(
            fileName = fileName,
            filePath = outFile.absolutePath,
            fileSizeBytes = outFile.length(),
            savedToGallery = savedToGallery,
            format = "MP4",
            durationSec = totalDurationSec,
        )
    }

    suspend fun exportGraphicPng(
        context: Context,
        projectTitle: String,
        designState: GraphicDesignState,
        aspectRatio: AspectRatioSpec,
        resolution: ExportResolution,
        customW: Int = 1280,
        customH: Int = 720,
    ): ExportOutputResult = withContext(Dispatchers.Default) {
        val (w, h) = aspectRatio.resolveDimensions(resolution.baseHeight, customW, customH)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val bgBmp = decodeScaledBitmap(context, designState.imageUri, w, h)
        try {
            SceneCanvasRenderer.renderGraphicDesign(canvas, w.toFloat(), h.toFloat(), designState, bgBmp)
        } finally {
            bgBmp?.recycle()
        }

        val fileName = "${safeSlug(projectTitle)}_graphic_${System.currentTimeMillis() / 1000}.png"
        val outFile = File(exportsDir(context), fileName)
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        bitmap.recycle()

        val savedToGallery = saveImageToMediaStore(context, outFile, fileName)
        ExportOutputResult(
            fileName = fileName,
            filePath = outFile.absolutePath,
            fileSizeBytes = outFile.length(),
            savedToGallery = savedToGallery,
            format = "PNG",
            durationSec = 0f,
        )
    }

    suspend fun exportSubtitlesSrt(
        context: Context,
        project: ProjectEntity,
        scenes: List<SceneEntity>,
    ): ExportOutputResult = withContext(Dispatchers.IO) {
        val srt = buildString {
            var cursorMs = 0L
            scenes.sortedBy { it.orderIndex }.forEachIndexed { idx, s ->
                val durMs = (s.durationSec * 1000f).toLong().coerceAtLeast(1000L)
                val endMs = cursorMs + durMs
                val text = s.narration.ifBlank { s.subtitle.ifBlank { s.title } }
                appendLine(idx + 1)
                appendLine("${formatSrtTime(cursorMs)} --> ${formatSrtTime(endMs)}")
                appendLine(text)
                appendLine()
                cursorMs = endMs
            }
        }
        val fileName = "${safeSlug(project.title)}_${System.currentTimeMillis() / 1000}.srt"
        val outFile = File(exportsDir(context), fileName)
        outFile.writeText(srt)
        ExportOutputResult(
            fileName = fileName,
            filePath = outFile.absolutePath,
            fileSizeBytes = outFile.length(),
            savedToGallery = false,
            format = "SRT",
            durationSec = scenes.sumOf { it.durationSec.toDouble() }.toFloat(),
        )
    }

    suspend fun exportProjectJsonFile(
        context: Context,
        project: ProjectEntity,
        scenes: List<SceneEntity>,
    ): ExportOutputResult = withContext(Dispatchers.IO) {
        val json = JsonProductionEngine.exportProjectToJson(project, scenes)
        val fileName = "${safeSlug(project.title)}_${System.currentTimeMillis() / 1000}.json"
        val outFile = File(exportsDir(context), fileName)
        outFile.writeText(json)
        ExportOutputResult(
            fileName = fileName,
            filePath = outFile.absolutePath,
            fileSizeBytes = outFile.length(),
            savedToGallery = false,
            format = "JSON",
            durationSec = scenes.sumOf { it.durationSec.toDouble() }.toFloat(),
        )
    }

    fun decodeScaledBitmap(context: Context, uriString: String?, targetW: Int, targetH: Int): Bitmap? {
        if (uriString.isNullOrBlank()) return null
        return try {
            val uri = Uri.parse(uriString)
            if (uriString.startsWith("res://")) {
                val resName = uriString.removePrefix("res://")
                val resId = context.resources.getIdentifier(resName, "drawable", context.packageName)
                if (resId == 0) return null
                BitmapFactory.decodeResource(context.resources, resId)
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / sample > targetW * 2 && bounds.outHeight / sample > targetH * 2) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun formatSrtTime(ms: Long): String {
        val hours = ms / 3_600_000
        val mins = (ms % 3_600_000) / 60_000
        val secs = (ms % 60_000) / 1000
        val remMs = ms % 1000
        return String.format("%02d:%02d:%02d,%03d", hours, mins, secs, remMs)
    }

    private fun saveVideoToMediaStore(context: Context, file: File, displayName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/CreativeStudio")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            context.contentResolver.openOutputStream(uri)?.use { out ->
                FileInputStream(file).use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun saveImageToMediaStore(context: Context, file: File, displayName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/CreativeStudio")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            context.contentResolver.openOutputStream(uri)?.use { out ->
                FileInputStream(file).use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
            true
        } catch (_: Exception) {
            false
        }
    }
}
