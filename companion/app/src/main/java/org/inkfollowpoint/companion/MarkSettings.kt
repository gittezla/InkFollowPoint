package org.inkfollowpoint.companion

import android.content.Context

/**
 * How the reader marks the spoken text. Chosen here, sent with every message (docs/protocol.md, flags), so the
 * reader needs no settings of its own and changes at once.
 */
object MarkSettings {
    const val STYLE_UNDERLINE = 0
    const val STYLE_MARGIN_BAR = 1
    const val STYLE_FRAME = 2
    const val STYLE_GRAY = 3
    const val STYLE_OFF = 4

    private const val FILE = "mark"
    private const val KEY_STYLE = "style"
    private const val KEY_SHORT = "short"
    private const val KEY_TIMING = "timing_ms"

    fun style(context: Context): Int =
        prefs(context).getInt(KEY_STYLE, STYLE_UNDERLINE).coerceIn(STYLE_UNDERLINE, STYLE_OFF)

    fun shortMark(context: Context): Boolean = prefs(context).getBoolean(KEY_SHORT, false)

    fun setStyle(context: Context, style: Int) = prefs(context).edit().putInt(KEY_STYLE, style).apply()

    fun setShortMark(context: Context, short: Boolean) = prefs(context).edit().putBoolean(KEY_SHORT, short).apply()

    /** Above 0: the mark comes later than the player says; below 0: earlier (see Timing). */
    fun timingMs(context: Context): Int = Timing.clamp(prefs(context).getInt(KEY_TIMING, 0))

    fun setTimingMs(context: Context, laterMs: Int) =
        prefs(context).edit().putInt(KEY_TIMING, Timing.clamp(laterMs)).apply()

    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
}
