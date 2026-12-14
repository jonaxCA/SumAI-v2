package com.stan.sumai.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSettingsTest {

    @Test
    fun `el modo sistema sigue al telefono y los otros lo ignoran`() {
        assertTrue(ThemeMode.SYSTEM.isDark(systemDark = true))
        assertFalse(ThemeMode.SYSTEM.isDark(systemDark = false))
        assertFalse(ThemeMode.LIGHT.isDark(systemDark = true))
        assertTrue(ThemeMode.DARK.isDark(systemDark = false))
    }

    @Test
    fun `un valor guardado desconocido o ausente vuelve a sistema`() {
        assertEquals(ThemeMode.DARK, ThemeMode.fromName("DARK"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromName("NOCHE"))
    }

    @Test
    fun `factor de letra por tamano`() {
        assertEquals(0.87f, AppSettings.fontScale(AppSettings.FONT_SMALL))
        assertEquals(1f, AppSettings.fontScale(AppSettings.FONT_MEDIUM))
        assertEquals(1.2f, AppSettings.fontScale(AppSettings.FONT_LARGE))
        assertEquals(1f, AppSettings.fontScale(99))
    }
}
