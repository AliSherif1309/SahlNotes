package com.sahl.notes.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sahl.notes.SahlNotesApp
import com.sahl.notes.widget.SahlNotesWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) {
            return
        }
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = (appContext as SahlNotesApp).repository
                ReminderScheduler.rescheduleAll(appContext, repo)
                SahlNotesWidgetProvider.refreshAllNow(appContext)
            } finally {
                pending.finish()
            }
        }
    }
}
