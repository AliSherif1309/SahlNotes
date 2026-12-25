package com.sahl.notes.notifications

import android.content.Context
import android.net.Uri

/**
 * Contract mirrored verbatim from SahlAdhan's SahlPrayerStateProvider.
 */
object SahlPrayerStateContract {
    const val AUTHORITY = "com.sahl.adhan.union"
    const val PATH_PRAYER_STATE = "prayer_state"
    const val PATH_PRAYERS = "prayers"
    val PRAYER_STATE_URI: Uri
        get() = Uri.parse("content://$AUTHORITY/$PATH_PRAYER_STATE")
    val PRAYERS_URI: Uri
        get() = Uri.parse("content://$AUTHORITY/$PATH_PRAYERS")

    const val COL_NEXT_PRAYER_NAME = "next_prayer_name"
    const val COL_NEXT_PRAYER_EPOCH_MS = "next_prayer_epoch_ms"
    const val COL_CURRENT_PRAYER_NAME = "current_prayer_name"
    const val COL_IN_PRAYER_WINDOW = "in_prayer_window"
    const val COL_TIME_OF_DAY_PERIOD = "time_of_day_period"
    const val COL_IS_FRIDAY = "is_friday"
    const val COL_GENTLE_REMEMBRANCE_ENABLED = "gentle_remembrance_enabled"
    const val COL_UPDATED_AT_MS = "updated_at_ms"

    const val PRAYER_FAJR = "FAJR"
    const val PRAYER_DHUHR = "DHUHR"
    const val PRAYER_ASR = "ASR"
    const val PRAYER_MAGHRIB = "MAGHRIB"
}

enum class PrayerPresetSlot(val prayerName: String, val prayerIndex: Int) {
    AFTER_FAJR(SahlPrayerStateContract.PRAYER_FAJR, 0),
    AFTER_DHUHR(SahlPrayerStateContract.PRAYER_DHUHR, 1),
    AFTER_ASR(SahlPrayerStateContract.PRAYER_ASR, 2),
    AFTER_MAGHRIB(SahlPrayerStateContract.PRAYER_MAGHRIB, 3);

    companion object {
        fun fromPrayerName(name: String?): PrayerPresetSlot? =
            entries.firstOrNull { it.prayerName.equals(name?.trim(), ignoreCase = true) }

        fun fromIndex(index: Int): PrayerPresetSlot? =
            entries.firstOrNull { it.prayerIndex == index }
    }
}

data class SahlPrayerStateSnapshot(
    val nextPrayerName: String,
    val nextPrayerEpochMs: Long,
    val currentPrayerName: String,
    val inPrayerWindow: Boolean,
    val timeOfDayPeriod: String,
    val isFriday: Boolean,
    val updatedAtMs: Long
)

data class PrayerReminderPreset(
    val slot: PrayerPresetSlot,
    val triggerAtMs: Long
)

data class PrayerPresetsResult(
    val fromSahlAdhan: Boolean,
    val state: SahlPrayerStateSnapshot?,
    val presets: List<PrayerReminderPreset>
)

/**
 * Local-only, zero-battery reader for SahlAdhan's prayer_state & prayers ContentProvider.
 * Falls back silently when SahlAdhan is absent or permission is unavailable.
 */
object SahlPrayerStateClient {
    const val AFTER_PRAYER_OFFSET_MS: Long = 15L * 60_000L

    fun queryState(context: Context): SahlPrayerStateSnapshot? = runCatching {
        context.contentResolver.query(
            SahlPrayerStateContract.PRAYER_STATE_URI,
            null,
            null,
            null,
            null
        )?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            fun str(col: String): String {
                val idx = cursor.getColumnIndex(col)
                return if (idx >= 0 && !cursor.isNull(idx)) cursor.getString(idx).orEmpty() else ""
            }
            fun lng(col: String): Long {
                val idx = cursor.getColumnIndex(col)
                return if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else 0L
            }
            fun flag(col: String): Boolean {
                val idx = cursor.getColumnIndex(col)
                return idx >= 0 && !cursor.isNull(idx) && cursor.getInt(idx) != 0
            }
            val nextName = str(SahlPrayerStateContract.COL_NEXT_PRAYER_NAME)
            val nextEpoch = lng(SahlPrayerStateContract.COL_NEXT_PRAYER_EPOCH_MS)
            if (nextName.isBlank() || nextEpoch <= 0L) return@use null
            SahlPrayerStateSnapshot(
                nextPrayerName = nextName,
                nextPrayerEpochMs = nextEpoch,
                currentPrayerName = str(SahlPrayerStateContract.COL_CURRENT_PRAYER_NAME),
                inPrayerWindow = flag(SahlPrayerStateContract.COL_IN_PRAYER_WINDOW),
                timeOfDayPeriod = str(SahlPrayerStateContract.COL_TIME_OF_DAY_PERIOD),
                isFriday = flag(SahlPrayerStateContract.COL_IS_FRIDAY),
                updatedAtMs = lng(SahlPrayerStateContract.COL_UPDATED_AT_MS)
            )
        }
    }.getOrNull()

    fun queryAfterPrayerPresets(
        context: Context,
        nowMs: Long = System.currentTimeMillis(),
        offsetMs: Long = AFTER_PRAYER_OFFSET_MS
    ): PrayerPresetsResult {
        val state = queryState(context)
        val bySlot = LinkedHashMap<PrayerPresetSlot, Long>()

        // Query full today+tomorrow prayer timetable from SahlAdhan when available
        runCatching {
            context.contentResolver.query(
                SahlPrayerStateContract.PRAYERS_URI,
                null,
                null,
                null,
                null
            )?.use { cursor ->
                val idxCol = cursor.getColumnIndex("index")
                val timeCol = cursor.getColumnIndex("time")
                if (idxCol >= 0 && timeCol >= 0) {
                    while (cursor.moveToNext()) {
                        val slot = PrayerPresetSlot.fromIndex(cursor.getInt(idxCol)) ?: continue
                        val prayerEpoch = cursor.getLong(timeCol)
                        val candidate = prayerEpoch + offsetMs
                        if (candidate > nowMs) {
                            val currentBest = bySlot[slot]
                            if (currentBest == null || candidate < currentBest) {
                                bySlot[slot] = candidate
                            }
                        }
                    }
                }
            }
        }

        // Ensure the immediate next prayer reported by /prayer_state is included even if /prayers was absent
        if (state != null) {
            val nextSlot = PrayerPresetSlot.fromPrayerName(state.nextPrayerName)
            val candidate = state.nextPrayerEpochMs + offsetMs
            if (nextSlot != null && candidate > nowMs && nextSlot !in bySlot) {
                bySlot[nextSlot] = candidate
            }
        }

        val orderedPresets = PrayerPresetSlot.entries.mapNotNull { slot ->
            bySlot[slot]?.let { triggerAt -> PrayerReminderPreset(slot = slot, triggerAtMs = triggerAt) }
        }

        val available = state != null || orderedPresets.isNotEmpty()
        return PrayerPresetsResult(
            fromSahlAdhan = available,
            state = state,
            presets = orderedPresets
        )
    }
}
