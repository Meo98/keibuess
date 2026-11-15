package ch.meo.keibuess.core

import android.content.Context

enum class Mode(val label: String) {
    LOG("Nur Log – notiert nur, wann es ausgelöst hätte"),
    OPEN("Öffnen – EasyRide öffnen, ich wische selber"),
    AUTO("Auto – EasyRide öffnen und selber einchecken"),
}

object Settings {
    private const val PREFS = "keibuess"
    fun mode(ctx: Context): Mode =
        ctx.getSharedPreferences(PREFS, 0).getString("mode", null)
            ?.let { runCatching { Mode.valueOf(it) }.getOrNull() } ?: Mode.OPEN

    fun setMode(ctx: Context, m: Mode) =
        ctx.getSharedPreferences(PREFS, 0).edit().putString("mode", m.name).apply()
}
