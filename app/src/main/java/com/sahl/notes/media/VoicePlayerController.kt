package com.sahl.notes.media

import android.content.Context
import android.media.MediaPlayer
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
    val durationMs: Long = 0L
)

/**
 * Shared inline voice note player supporting play/pause, scrubbing, and single-active-clip behavior
 * across both NoteCards and NoteEditorScreen.
 */
object VoicePlayerController {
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
                runCatching { activePlayer.start() }
                _state.value = current.copy(isPlaying = true)
                startTicker()
            }
            return
        }

        // Start a different clip
        stop()
        val file = MediaStorage.resolveFile(context, attachment.localPath)
        if (!file.isFile) return

        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                setOnCompletionListener {
                    tickerJob?.cancel()
                    _state.value = VoicePlaybackState(
                        activeAttachmentId = attachment.id,
                        isPlaying = false,
                        positionMs = 0L,
                        durationMs = runCatching { duration.toLong() }.getOrDefault(attachment.durationMs)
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
                durationMs = realDuration
            )
            startTicker()
        }.onFailure {
            stop()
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
        _state.value = VoicePlaybackState()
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
                delay(150L)
            }
        }
    }

    fun formatDuration(durationMs: Long): String {
        val totalSec = (durationMs.coerceAtLeast(0L) / 1000L).toInt()
        val mins = totalSec / 60
        val secs = totalSec % 60
        return "%d:%02d".format(mins, secs)
    }
}
