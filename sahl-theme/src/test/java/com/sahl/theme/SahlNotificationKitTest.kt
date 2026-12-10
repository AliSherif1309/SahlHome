package com.sahl.theme

import org.junit.Assert.*
import org.junit.Test

class SahlNotificationKitTest {
    @Test fun actionLimits() {
        SahlNotificationKit.validateActions(3)
        SahlNotificationKit.validateActions(2, true)
        assertThrows(IllegalArgumentException::class.java) { SahlNotificationKit.validateActions(4) }
        assertThrows(IllegalArgumentException::class.java) { SahlNotificationKit.validateActions(3, true) }
    }
    @Test fun briefingOverflow() {
        assertEquals(0, SahlNotificationKit.visibleRows(0))
        assertEquals(5, SahlNotificationKit.visibleRows(8))
        assertEquals(3, SahlNotificationKit.overflow(8))
        assertEquals(0, SahlNotificationKit.overflow(5))
    }
    @Test fun liveModes() {
        assertTrue(SahlNotificationKit.usesChronometer(SahlNotificationKit.LiveState.Timer(1000)))
        assertFalse(SahlNotificationKit.usesChronometer(SahlNotificationKit.LiveState.Progress(20)))
        assertThrows(IllegalArgumentException::class.java) { SahlNotificationKit.LiveState.Progress(101) }
    }
    @Test fun fallbackText() {
        val content = SahlNotificationKit.Content("Title", "Text")
        assertEquals("Title", content.fallbackTitle)
        assertEquals("Text", content.fallbackText)
        assertEquals("Private", content.copy(fallbackText = "Private").fallbackText)
    }
    @Test fun sahlAdhanAccentTokens() {
        assertEquals(0xFF0B5D4B.toInt(), SahlNotificationStyle.EMERALD)
        assertEquals(0xFF0B5D4B.toInt(), SahlNotificationKit.EMERALD)
        assertEquals(0xFFF5C84C.toInt(), SahlNotificationStyle.GOLD)
        assertEquals(0xFFF5C84C.toInt(), SahlNotificationKit.GOLD)
    }
}
