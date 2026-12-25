package com.sahl.notes.media

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File
import kotlin.math.sqrt

data class RecordedVoiceClip(
    val relativePath: String,
    val durationMs: Long
)

/**
 * Lightweight offline AAC/M4A voice recorder backed by Android MediaRecorder,
 * with live normalized amplitude sampling for real-time waveform bars.
 */
class VoiceRecorderHelper {
    private var recorder: MediaRecorder? = null
    private var activeFile: File? = null
    private var activeRelativePath: String? = null
    private var startedAtMs: Long = 0L

    val isRecording: Boolean
        get() = recorder != null

    /** Returns normalized mic loudness in `0f..1f` for live waveform visualization. */
    fun readNormalizedAmplitude(): Float {
        val mr = recorder ?: return 0f
        val raw = runCatching { mr.maxAmplitude }.getOrDefault(0).coerceIn(0, 32767)
        val linear = raw / 32767f
        return sqrt(linear).coerceIn(0.06f, 1f)
    }

    fun start(context: Context): Boolean {
        if (recorder != null) return false
        val (file, relativePath) = MediaStorage.newVoiceFile(context)
        return try {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(44_100)
            mr.setAudioEncodingBitRate(64_000)
            mr.setAudioChannels(1)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()

            recorder = mr
            activeFile = file
            activeRelativePath = relativePath
            startedAtMs = System.currentTimeMillis()
            true
        } catch (_: Exception) {
            runCatching { file.delete() }
            cleanup()
            false
        }
    }

    fun stop(): RecordedVoiceClip? {
        val mr = recorder ?: return null
        val file = activeFile
        val rel = activeRelativePath
        val duration = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(500L)
        return try {
            mr.stop()
            mr.reset()
            mr.release()
            recorder = null
            activeFile = null
            activeRelativePath = null
            if (file != null && file.isFile && file.length() > 0L && rel != null) {
                RecordedVoiceClip(relativePath = rel, durationMs = duration)
            } else {
                runCatching { file?.delete() }
                null
            }
        } catch (_: Exception) {
            runCatching { mr.reset() }
            runCatching { mr.release() }
            runCatching { file?.delete() }
            cleanup()
            null
        }
    }

    fun cancel() {
        val mr = recorder
        val file = activeFile
        recorder = null
        activeFile = null
        activeRelativePath = null
        runCatching { mr?.stop() }
        runCatching { mr?.reset() }
        runCatching { mr?.release() }
        runCatching { file?.delete() }
    }

    private fun cleanup() {
        recorder = null
        activeFile = null
        activeRelativePath = null
    }
}
