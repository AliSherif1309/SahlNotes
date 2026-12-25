package com.sahl.notes.notifications

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SahlPrayerStateClientTest {

    @Test
    fun silentFallbackWhenSahlAdhanIsNotInstalled() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNull(SahlPrayerStateClient.queryState(context))

        val result = SahlPrayerStateClient.queryAfterPrayerPresets(context, nowMs = 1_750_000_000_000L)
        assertFalse(result.fromSahlAdhan)
        assertNull(result.state)
        assertTrue(result.presets.isEmpty())
    }

    @Test
    fun queriesPrayerStateAndResolvesAfterPrayerPresets() {
        val now = 1_750_000_000_000L
        val fajr = now + 1 * 3_600_000L
        val dhuhr = now + 5 * 3_600_000L
        val asr = now + 8 * 3_600_000L
        val maghrib = now + 11 * 3_600_000L

        FakePrayerProvider.nextName = "FAJR"
        FakePrayerProvider.nextEpoch = fajr
        FakePrayerProvider.prayers = listOf(
            0 to fajr,
            1 to dhuhr,
            2 to asr,
            3 to maghrib
        )

        Robolectric.buildContentProvider(FakePrayerProvider::class.java)
            .create(SahlPrayerStateContract.AUTHORITY)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val state = SahlPrayerStateClient.queryState(context)
        assertNotNull(state)
        assertEquals("FAJR", state!!.nextPrayerName)
        assertEquals(fajr, state.nextPrayerEpochMs)

        val presets = SahlPrayerStateClient.queryAfterPrayerPresets(context, nowMs = now)
        assertTrue(presets.fromSahlAdhan)
        assertEquals(
            listOf(
                PrayerPresetSlot.AFTER_FAJR,
                PrayerPresetSlot.AFTER_DHUHR,
                PrayerPresetSlot.AFTER_ASR,
                PrayerPresetSlot.AFTER_MAGHRIB
            ),
            presets.presets.map { it.slot }
        )
        assertEquals(fajr + SahlPrayerStateClient.AFTER_PRAYER_OFFSET_MS, presets.presets[0].triggerAtMs)
        assertEquals(maghrib + SahlPrayerStateClient.AFTER_PRAYER_OFFSET_MS, presets.presets[3].triggerAtMs)
    }

    class FakePrayerProvider : ContentProvider() {
        override fun onCreate(): Boolean = true

        override fun query(
            uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?
        ): Cursor? = when (uri.path) {
            "/${SahlPrayerStateContract.PATH_PRAYER_STATE}" -> {
                MatrixCursor(
                    arrayOf(
                        SahlPrayerStateContract.COL_NEXT_PRAYER_NAME,
                        SahlPrayerStateContract.COL_NEXT_PRAYER_EPOCH_MS,
                        SahlPrayerStateContract.COL_CURRENT_PRAYER_NAME,
                        SahlPrayerStateContract.COL_IN_PRAYER_WINDOW,
                        SahlPrayerStateContract.COL_TIME_OF_DAY_PERIOD,
                        SahlPrayerStateContract.COL_IS_FRIDAY,
                        SahlPrayerStateContract.COL_UPDATED_AT_MS
                    )
                ).apply {
                    addRow(arrayOf<Any>(nextName, nextEpoch, "ISHA", 0, "NIGHT", 0, nextEpoch - 1000L))
                }
            }
            "/${SahlPrayerStateContract.PATH_PRAYERS}" -> {
                MatrixCursor(arrayOf("index", "name", "time")).apply {
                    prayers.forEach { (idx, ts) -> addRow(arrayOf<Any>(idx, "P$idx", ts)) }
                }
            }
            else -> null
        }

        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0

        companion object {
            var nextName: String = "FAJR"
            var nextEpoch: Long = 0L
            var prayers: List<Pair<Int, Long>> = emptyList()
        }
    }
}
