package com.sahl.notes.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.drawable.Drawable
import android.os.Build

data class SahlUnionApp(
    val packageName: String,
    val label: String,
    val order: Int,
    val icon: Drawable?,
    val isBadgeGlyph: Boolean
)

/**
 * Discovers installed Sahl Suite companion apps via com.sahl.action.UNION_APP.
 */
object SahlUnionDiscovery {
    const val ACTION_UNION = "com.sahl.action.UNION_APP"
    private const val META_SHORT_LABEL = "com.sahl.union.short_label"
    private const val META_ORDER = "com.sahl.union.order"
    private const val META_BADGE = "com.sahl.union.badge_icon"

    fun discover(context: Context): List<SahlUnionApp> {
        val pm = context.packageManager
        val self = context.packageName
        val intent = Intent(ACTION_UNION)
        val matches = if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.GET_META_DATA.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, PackageManager.GET_META_DATA)
        }

        return matches
            .filter { it.activityInfo.exported && it.activityInfo.packageName != self }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val act = info.activityInfo
                val pkg = act.packageName
                val meta = act.metaData
                val order = meta?.getInt(META_ORDER, 100) ?: 100
                val labelRes = meta?.getInt(META_SHORT_LABEL, 0) ?: 0
                val localized = if (labelRes != 0) {
                    runCatching {
                        val cfg = Configuration().apply {
                            setLocales(context.resources.configuration.locales)
                        }
                        context.createPackageContext(pkg, 0)
                            .createConfigurationContext(cfg)
                            .getString(labelRes)
                    }.getOrNull()
                } else {
                    null
                }
                val finalLabel = localized?.takeIf { it.isNotBlank() }
                    ?: info.loadLabel(pm).toString().ifBlank { pkg }
                val badgeRes = meta?.getInt(META_BADGE, 0) ?: 0
                val badge = if (badgeRes != 0) {
                    runCatching { pm.getDrawable(pkg, badgeRes, act.applicationInfo) }.getOrNull()
                } else {
                    null
                }
                val icon = badge ?: runCatching { pm.getApplicationIcon(pkg) }.getOrNull()
                SahlUnionApp(
                    packageName = pkg,
                    label = finalLabel,
                    order = order,
                    icon = icon,
                    isBadgeGlyph = badge != null
                )
            }
            .sortedWith(compareBy<SahlUnionApp> { it.order }.thenBy { it.label })
    }

    fun launch(context: Context, packageName: String): Boolean = runCatching {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)
}
