package com.sahl.notes.tile

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.sahl.notes.MainActivity
import com.sahl.notes.R
import com.sahl.notes.data.AppPrefs
import com.sahl.notes.notifications.SahlNotif

/**
 * Android Quick Settings Tile ("New Note" / "ملاحظة جديدة") to open a fresh note instantly
 * from the system shade. Uses API 34+ PendingIntent startActivityAndCollapse safely.
 */
class SahlNotesQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        val localized = AppPrefs.wrapContext(this)
        tile.label = localized.getString(R.string.quick_tile_label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = localized.getString(R.string.app_name)
        }
        tile.state = Tile.STATE_INACTIVE
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(SahlNotif.EXTRA_QUICK_CREATE, SahlNotif.QUICK_CREATE_NOTE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                TILE_REQUEST_CODE,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(launchIntent)
        }
    }

    companion object {
        private const val TILE_REQUEST_CODE = 70_401
    }
}
