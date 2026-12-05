package com.enigma.aminlivetv

import android.content.Context

/** Tokens copied from Amin Player v1.37 AppThemes.kt and tv.css, not sampled from screenshots. */
internal data class Palette(
    val key: String, val name: String,
    val background: Int, val surface: Int, val tileStart: Int, val selected: Int,
    val ink: Int, val muted: Int, val accent: Int, val focus: Int, val onFocus: Int,
    val line: Int, val lightTop: Int, val lightBottom: Int
) {
    val backgroundDeep get() = background
    val tileEnd get() = surface
}

internal object AppTheme {
    val palettes = listOf(
        Palette("cinema", "سینمای طلایی", 0xFF141114.toInt(), 0xFF1F1A1B.toInt(),
            0xFF2C251E.toInt(), 0xFF3B3127.toInt(), 0xFFFBF3E4.toInt(), 0xFFCFC1A8.toInt(),
            0xFFF2B544.toInt(), 0xFFFFD062.toInt(), 0xFF2A1A00.toInt(), 0xFF4B4034.toInt(),
            0x30F2B544, 0x26B0651F),
        Palette("turquoise", "شب فیروزه‌ای", 0xFF08142A.toInt(), 0xFF0E1F3B.toInt(),
            0xFF15305A.toInt(), 0xFF1E3E6F.toInt(), 0xFFEEF7FF.toInt(), 0xFFA9C3DD.toInt(),
            0xFF2FE0D0.toInt(), 0xFF66F6E8.toInt(), 0xFF00302C.toInt(), 0xFF2B4F7D.toInt(),
            0x212FE0D0, 0x1F3A6DFF),
        Palette("pomegranate", "انار مخملی", 0xFF1B0A11.toInt(), 0xFF27101A.toInt(),
            0xFF3D1824.toInt(), 0xFF4D2131.toInt(), 0xFFFBEFDF.toInt(), 0xFFDFC6B0.toInt(),
            0xFFD98B52.toInt(), 0xFFF4AB72.toInt(), 0xFF2B1005.toInt(), 0xFF63303F.toInt(),
            0x29D98B52, 0x369A1F42)
    )

    private val legacy = mapOf("golden" to "cinema", "saffron" to "cinema",
        "emerald" to "turquoise", "lapis" to "turquoise", "violet" to "pomegranate", "ruby" to "pomegranate")

    fun forSaved(saved: String?): Palette =
        palettes.firstOrNull { it.key == (legacy[saved] ?: saved) } ?: palettes.first()

    @Volatile var current: Palette = palettes.first()
        private set

    fun load(context: Context) {
        val preferences = prefs(context)
        val saved = preferences.getString(KEY, null)
        current = forSaved(saved)
        // Migrate only this key; intro switches and every other user preference retain their values.
        if (saved != null && saved != current.key) preferences.edit().putString(KEY, current.key).apply()
    }

    fun select(context: Context, palette: Palette) {
        current = palette
        prefs(context).edit().putString(KEY, palette.key).apply()
    }

    fun introAnimation(context: Context) = prefs(context).getBoolean(INTRO_ANIMATION, true)
    fun introSound(context: Context) = prefs(context).getBoolean(INTRO_SOUND, true)
    fun setIntro(context: Context, animation: Boolean, sound: Boolean) {
        prefs(context).edit().putBoolean(INTRO_ANIMATION, animation).putBoolean(INTRO_SOUND, sound).apply()
    }
    private fun prefs(context: Context) = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    private const val KEY = "theme"
    private const val INTRO_ANIMATION = "intro-animation"
    private const val INTRO_SOUND = "intro-sound"
}
