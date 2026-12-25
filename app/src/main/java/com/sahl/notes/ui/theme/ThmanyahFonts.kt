package com.sahl.notes.ui.theme

import android.content.Context
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Offline Thmanyah Sans loader matching SahlMaps / SahlTasks build-time staging.
 * Reconstructs the packaged offline assets (r/m/b.bin) into noBackupFilesDir and
 * exposes a Jetpack Compose FontFamily (Regular, Medium, Bold) with safe fallback.
 */
object ThmanyahFonts {
    private val KEY = "Sahl-TV/thmanyah-font/scramble-v1".toByteArray(Charsets.US_ASCII)

    @Volatile
    private var cachedFamily: FontFamily? = null

    @Volatile
    private var cachedRegularTypeface: android.graphics.Typeface? = null

    @Volatile
    private var cachedBoldTypeface: android.graphics.Typeface? = null

    fun warmUp(context: Context) {
        fontFamily(context)
    }

    fun typefaceRegular(context: Context): android.graphics.Typeface {
        cachedRegularTypeface?.let { return it }
        val loaded = runCatching {
            extractFont(context, "r")?.let { android.graphics.Typeface.createFromFile(it) }
        }.getOrNull() ?: android.graphics.Typeface.SANS_SERIF
        cachedRegularTypeface = loaded
        return loaded
    }

    fun typefaceBold(context: Context): android.graphics.Typeface {
        cachedBoldTypeface?.let { return it }
        val loaded = runCatching {
            (extractFont(context, "b") ?: extractFont(context, "m"))
                ?.let { android.graphics.Typeface.createFromFile(it) }
        }.getOrNull() ?: android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
        cachedBoldTypeface = loaded
        return loaded
    }

    fun fontFamily(context: Context): FontFamily {
        cachedFamily?.let { return it }
        synchronized(this) {
            cachedFamily?.let { return it }
            val loaded = runCatching {
                val r = extractFont(context, "r")
                val m = extractFont(context, "m")
                val b = extractFont(context, "b")
                val fonts = buildList {
                    if (r != null) add(Font(file = r, weight = FontWeight.Normal))
                    if (m != null) add(Font(file = m, weight = FontWeight.Medium))
                    if (m != null) add(Font(file = m, weight = FontWeight.SemiBold))
                    if (b != null) add(Font(file = b, weight = FontWeight.Bold))
                }
                if (fonts.isNotEmpty()) FontFamily(fonts) else FontFamily.SansSerif
            }.getOrDefault(FontFamily.SansSerif)
            cachedFamily = loaded
            return loaded
        }
    }

    private fun extractFont(context: Context, name: String): File? {
        val dir = File(context.noBackupFilesDir, "thmanyah-build-48")
        val out = File(dir, "$name.otf")
        return try {
            if (!dir.isDirectory && !dir.mkdirs()) return null
            if (!out.isFile) {
                val data = context.assets.open("thmanyah/$name.bin").use { input ->
                    val bytes = ByteArrayOutputStream()
                    val chunk = ByteArray(8192)
                    while (true) {
                        val count = input.read(chunk)
                        if (count == -1) break
                        bytes.write(chunk, 0, count)
                    }
                    bytes.toByteArray()
                }
                for (i in data.indices) {
                    data[i] = (data[i].toInt() xor KEY[i % KEY.size].toInt()).toByte()
                }
                if (!hasValidFontHeader(data)) return null
                val temp = File(dir, "$name.tmp")
                FileOutputStream(temp).use { it.write(data) }
                if (!temp.renameTo(out)) {
                    temp.delete()
                    return null
                }
            }
            val header = ByteArray(4)
            val read = FileInputStream(out).use { it.read(header) }
            if (read != 4 || !hasValidFontHeader(header)) {
                out.delete()
                return null
            }
            out
        } catch (_: Exception) {
            out.delete()
            null
        }
    }

    private fun hasValidFontHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        val isOtf = bytes[0] == 'O'.code.toByte() &&
            bytes[1] == 'T'.code.toByte() &&
            bytes[2] == 'T'.code.toByte() &&
            bytes[3] == 'O'.code.toByte()
        val isTtf = bytes[0] == 0.toByte() &&
            bytes[1] == 1.toByte() &&
            bytes[2] == 0.toByte() &&
            bytes[3] == 0.toByte()
        return isOtf || isTtf
    }
}
