package com.sahl.notes.media

import android.content.Context
import android.media.MediaPlayer
import android.media.PlaybackParams
import com.sahl.notes.data.NoteAttachmentEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class VoicePlaybackState(
    val activeAttachmentId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1.0f
)

/**
 * Shared inline voice note player supporting play/pause, custom waveform scrubbing,
 * 1x / 1.5x / 2x playback speed, and single-active-clip behavior across Home cards & Editor.
 */
object VoicePlayerController {
    val SUPPORTED_SPEEDS = listOf(1.0f, 1.5f, 2.0f)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(VoicePlaybackState())
    val state: StateFlow<VoicePlaybackState> = _state.asStateFlow()

    private var player: MediaPlayer? = null
    private var tickerJob: Job? = null

    fun togglePlayPause(context: Context, attachment: NoteAttachmentEntity) {
        val current = _state.value
        val activePlayer = player
        if (current.activeAttachmentId == attachment.id && activePlayer != null) {
            if (current.isPlaying) {
                runCatching { activePlayer.pause() }
                tickerJob?.cancel()
                _state.value = current.copy(
                    isPlaying = false,
                    positionMs = runCatching { activePlayer.currentPosition.toLong() }.getOrDefault(current.positionMs)
                )
            } else {
                applySpeed(activePlayer, current.speed)
                runCatching { activePlayer.start() }
                _state.value = current.copy(isPlaying = true)
                startTicker()
            }
            return
        }

        val speedToKeep = current.speed
        stop()
        val file = MediaStorage.resolveFile(context, attachment.localPath)
        if (!file.isFile) return

        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                applySpeed(this, speedToKeep)
                setOnCompletionListener {
                    tickerJob?.cancel()
                    _state.value = VoicePlaybackState(
                        activeAttachmentId = attachment.id,
                        isPlaying = false,
                        positionMs = 0L,
                        durationMs = runCatching { duration.toLong() }.getOrDefault(attachment.durationMs),
                        speed = _state.value.speed
                    )
                    runCatching { seekTo(0) }
                }
                start()
            }
            player = mp
            val realDuration = runCatching { mp.duration.toLong() }
                .getOrDefault(attachment.durationMs)
                .coerceAtLeast(attachment.durationMs)
            _state.value = VoicePlaybackState(
                activeAttachmentId = attachment.id,
                isPlaying = true,
                positionMs = 0L,
                durationMs = realDuration,
                speed = speedToKeep
            )
            startTicker()
        }.onFailure {
            stop()
        }
    }

    fun cycleSpeed(): Float {
        val current = _state.value
        val idx = SUPPORTED_SPEEDS.indexOfFirst { kotlin.math.abs(it - current.speed) < 0.05f }
        val nextSpeed = SUPPORTED_SPEEDS[(idx + 1) % SUPPORTED_SPEEDS.size]
        setSpeed(nextSpeed)
        return nextSpeed
    }

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.5f)
        val current = _state.value
        player?.let { mp ->
            if (current.isPlaying) {
                applySpeed(mp, clamped)
            }
        }
        _state.value = current.copy(speed = clamped)
    }

    private fun applySpeed(mp: MediaPlayer, speed: Float) {
        runCatching {
            val params = runCatching { mp.playbackParams }.getOrElse { PlaybackParams() }
            params.speed = speed
            mp.playbackParams = params
        }
    }

    fun seekTo(attachmentId: String, positionMs: Long) {
        val current = _state.value
        val activePlayer = player ?: return
        if (current.activeAttachmentId != attachmentId) return
        val clamped = positionMs.coerceIn(0L, current.durationMs.coerceAtLeast(1L))
        runCatching { activePlayer.seekTo(clamped.toInt()) }
        _state.value = current.copy(positionMs = clamped)
    }

    fun seekToOrPlay(context: Context, attachment: NoteAttachmentEntity, positionMs: Long) {
        val current = _state.value
        if (current.activeAttachmentId != attachment.id || player == null) {
            togglePlayPause(context, attachment)
        }
        seekTo(attachment.id, positionMs)
    }

    fun stopIfPlaying(attachmentId: String) {
        if (_state.value.activeAttachmentId == attachmentId) {
            stop()
        }
    }

    fun stop() {
        tickerJob?.cancel()
        tickerJob = null
        val mp = player
        player = null
        runCatching { mp?.stop() }
        runCatching { mp?.reset() }
        runCatching { mp?.release() }
        _state.value = VoicePlaybackState(speed = _state.value.speed)
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val mp = player ?: break
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                val cur = _state.value
                _state.value = cur.copy(isPlaying = playing, positionMs = pos)
                if (!playing) break
                delay(100L)
            }
        }
    }

    fun formatDuration(durationMs: Long): String {
        val totalSec = (durationMs.coerceAtLeast(0L) / 1000L).toInt()
        val mins = totalSec / 60
        val secs = totalSec % 60
        return "%d:%02d".format(mins, secs)
    }

    fun formatSpeed(speed: Float): String = when {
        kotlin.math.abs(speed - 1.5f) < 0.05f -> "1.5x"
        kotlin.math.abs(speed - 2.0f) < 0.05f -> "2x"
        else -> "1x"
    }
}
