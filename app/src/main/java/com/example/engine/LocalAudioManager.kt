package com.example.engine

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.File
import java.util.Locale

class LocalAudioManager(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var currentRecordingFile: File? = null

    fun ensureTts(onReady: (Boolean) -> Unit = {}) {
        if (tts != null) {
            onReady(ttsReady)
            return
        }
        tts = TextToSpeech(context.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                tts?.language = Locale.US
            }
            onReady(ttsReady)
        }
    }

    fun speakPreview(text: String) {
        if (text.isBlank()) return
        ensureTts { ready ->
            if (ready) {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "studio_preview")
            }
        }
    }

    fun synthesizeSceneToWav(
        sceneId: Long,
        text: String,
        onResult: (Result<String>) -> Unit,
    ) {
        if (text.isBlank()) {
            onResult(Result.failure(IllegalArgumentException("Narration text is empty.")))
            return
        }
        ensureTts { ready ->
            if (!ready) {
                onResult(Result.failure(IllegalStateException("Offline TTS voice engine is unavailable on this device.")))
                return@ensureTts
            }
            val dir = File(context.filesDir, "media").apply { if (!exists()) mkdirs() }
            val outFile = File(dir, "tts_scene_${sceneId}_${System.currentTimeMillis() / 1000}.wav")
            val utteranceId = "tts_${System.currentTimeMillis()}"
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) {
                    if (id == utteranceId) {
                        if (outFile.exists() && outFile.length() > 0L) {
                            onResult(Result.success(Uri.fromFile(outFile).toString()))
                        } else {
                            onResult(Result.failure(IllegalStateException("TTS engine produced an empty audio file.")))
                        }
                    }
                }
                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    if (id == utteranceId) {
                        onResult(Result.failure(IllegalStateException("TTS synthesis failed.")))
                    }
                }
            })
            val res = tts?.synthesizeToFile(text, null, outFile, utteranceId)
            if (res != TextToSpeech.SUCCESS) {
                onResult(Result.failure(IllegalStateException("Unable to start offline TTS synthesis.")))
            }
        }
    }

    fun startRecording(sceneId: Long): Result<String> {
        return try {
            stopRecording()
            val dir = File(context.filesDir, "media").apply { if (!exists()) mkdirs() }
            val file = File(dir, "voice_scene_${sceneId}_${System.currentTimeMillis() / 1000}.m4a")
            currentRecordingFile = file

            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setAudioEncodingBitRate(96_000)
            rec.setAudioSamplingRate(44_100)
            rec.setOutputFile(file.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            Result.success(file.absolutePath)
        } catch (e: Exception) {
            currentRecordingFile = null
            recorder?.release()
            recorder = null
            Result.failure(e)
        }
    }

    fun stopRecording(): String? {
        val file = currentRecordingFile
        try {
            recorder?.stop()
        } catch (_: Exception) {
            // Very short recording may fail stop; clean up safely
        } finally {
            try { recorder?.release() } catch (_: Exception) {}
            recorder = null
            currentRecordingFile = null
        }
        return if (file != null && file.exists() && file.length() > 0L) {
            Uri.fromFile(file).toString()
        } else null
    }

    fun playAudioUri(uriString: String, volume: Float = 1f) {
        stopPlayback()
        try {
            player = MediaPlayer().apply {
                setDataSource(context, Uri.parse(uriString))
                setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                setOnCompletionListener { stopPlayback() }
                prepare()
                start()
            }
        } catch (_: Exception) {
            stopPlayback()
        }
    }

    fun stopPlayback() {
        try { player?.stop() } catch (_: Exception) {}
        try { player?.release() } catch (_: Exception) {}
        player = null
    }

    fun release() {
        stopRecording()
        stopPlayback()
        try { tts?.stop() } catch (_: Exception) {}
        try { tts?.shutdown() } catch (_: Exception) {}
        tts = null
    }
}
