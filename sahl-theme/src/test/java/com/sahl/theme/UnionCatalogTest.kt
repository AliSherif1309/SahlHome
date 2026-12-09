package com.sahl.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnionCatalogTest {
    private val entries = parseUnionCatalog(
        requireNotNull(javaClass.getResourceAsStream("/union-catalog.json")).bufferedReader().use { it.readText() }
    )

    @Test
    fun catalogHasCompleteBilingualEntriesAndUniqueAliases() {
        val required = setOf(
            "Phone", "Contacts", "Messages", "Camera", "Gallery", "Adhan", "Tasks",
            "Voice", "Tools", "PDF", "Files", "Quran", "Timer"
        ).map { "Sahl" + it }
        assertTrue(entries.map { it.name }.containsAll(required))
        val packages = entries.flatMap { it.packageNames }
        assertEquals(packages.size, packages.toSet().size)
        for (entry in entries) {
            assertTrue(entry.packageNames.any { it.startsWith("com.sahl.") })
            assertTrue(entry.packageNames.any { it.startsWith("com.aly.sahl") })
            assertTrue(entry.packageNames.all { it.matches(Regex("[a-z][a-z0-9]*(\\.[a-z][a-z0-9]*)+")) })
            assertTrue(entry.repo.matches(Regex("https://github\\.com/[\\w-]+/[\\w-]+")))
            assertTrue(entry.labelEn.matches(Regex("[A-Za-z]+(?: [A-Za-z]+)*")))
            assertTrue(entry.labelAr.matches(Regex("[\\u0621-\\u064A]+(?: [\\u0621-\\u064A]+)*")))
            assertTrue(entry.order >= 0)
        }
    }

    @Test
    fun legacyLabelsUseCompleteArabicNouns() {
        val labels = entries.associate { it.name to it.label("ar") }
        val expected = mapOf(
            "SahlPhone" to "الهاتف", "SahlContacts" to "الجهات", "SahlMessages" to "الرسائل",
            "SahlCamera" to "الكاميرا", "SahlGallery" to "المعرض", "SahlAdhan" to "الأذان",
            "SahlTasks" to "المهام", "SahlVoice" to "الصوت"
        )
        assertEquals(expected, labels.filterKeys { it in expected })
    }
}
