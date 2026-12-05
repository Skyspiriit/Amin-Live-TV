package com.enigma.aminlivetv

import org.junit.Assert.*
import org.junit.Test

class AppThemeTest {
    @Test fun exactReferenceTokens() {
        assertEquals(listOf("cinema", "turquoise", "pomegranate"), AppTheme.palettes.map { it.key })
        assertEquals(listOf(0xFF141114.toInt(), 0xFF08142A.toInt(), 0xFF1B0A11.toInt()),
            AppTheme.palettes.map { it.background })
        assertEquals(listOf(0xFFF2B544.toInt(), 0xFF2FE0D0.toInt(), 0xFFD98B52.toInt()),
            AppTheme.palettes.map { it.accent })
        assertEquals(listOf(0xFFFFD062.toInt(), 0xFF66F6E8.toInt(), 0xFFF4AB72.toInt()),
            AppTheme.palettes.map { it.focus })
    }
    @Test fun everyLegacyThemeMapsToItsClosestReferenceTheme() {
        mapOf("golden" to "cinema", "saffron" to "cinema", "emerald" to "turquoise",
            "turquoise" to "turquoise", "lapis" to "turquoise", "violet" to "pomegranate",
            "ruby" to "pomegranate").forEach { (saved, expected) ->
            assertEquals(expected, AppTheme.forSaved(saved).key)
        }
    }
    @Test fun canonicalChoicesSurviveAndUnknownChoicesUseDefault() {
        AppTheme.palettes.forEach { assertEquals(it, AppTheme.forSaved(it.key)) }
        assertEquals("cinema", AppTheme.forSaved(null).key)
        assertEquals("cinema", AppTheme.forSaved("obsolete").key)
    }
}
