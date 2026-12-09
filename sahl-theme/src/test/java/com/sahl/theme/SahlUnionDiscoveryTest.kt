package com.sahl.theme

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SahlUnionDiscoveryTest {
    @Test
    fun excludesSelfAndKeepsOneActivityPerPackage() {
        val registered = listOf(
            SahlUnionApp("com.sahl.home", "Theme", 10),
            SahlUnionApp("com.sahl.gallery", "Second entry", 50),
            SahlUnionApp("com.sahl.gallery", "Gallery", 40)
        )

        assertEquals(
            listOf(SahlUnionApp("com.sahl.gallery", "Gallery", 40)),
            mergeUnionApps("com.sahl.home", Locale.ENGLISH, registered, emptyList())
        )
    }

    @Test
    fun ordersByPriorityThenLocalizedLabelThenPackage() {
        val registered = listOf(
            SahlUnionApp("test.z", "Zebra"),
            SahlUnionApp("test.audio.z", "Audio"),
            SahlUnionApp("test.early", "Zulu", 1),
            SahlUnionApp("test.swedish", "Äpple"),
            SahlUnionApp("test.audio.a", "Audio")
        )
        val swedish = Locale.forLanguageTag("sv-SE")
        val expected = listOf("test.early", "test.audio.a", "test.audio.z", "test.z", "test.swedish")

        assertEquals(expected, mergeUnionApps("com.sahl.home", swedish, registered, emptyList()).map { it.packageName })
        assertEquals(expected, mergeUnionApps("com.sahl.home", swedish, registered.reversed(), emptyList()).map { it.packageName })
    }

    @Test
    fun registrationWinsOverLegacyAndBothPackageFamiliesRemainVisible() {
        val registered = listOf(SahlUnionApp("com.sahl.gallery", "الصور"))
        val legacy = listOf(
            SahlUnionApp("com.sahl.gallery", "المعرض", 10),
            SahlUnionApp("com.aly.sahlpdf", "المستندات", 20),
            SahlUnionApp("com.sahl.tasks", "المهام", 30),
            SahlUnionApp("com.sahl.home", "الثيم", 40)
        )

        val apps = mergeUnionApps("com.sahl.home", Locale.forLanguageTag("ar"), registered, legacy)
        assertEquals(listOf(legacy[1], legacy[2], registered.single()), apps)
    }

    @Test
    fun returnsEmptyWhenOnlySelfIsInstalled() {
        val self = SahlUnionApp("com.sahl.home", "Theme")
        assertTrue(mergeUnionApps(self.packageName, Locale.ENGLISH, listOf(self), listOf(self)).isEmpty())
    }
}
