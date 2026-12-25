package com.sahl.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class SahlPrayerStateClientTest {
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun epochUtc(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance(utc).apply {
            set(year, monthZeroBased, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun parseRow_readsAllUnionFields() {
        val now = epochUtc(2026, Calendar.DECEMBER, 24, 14, 0)
        val next = now + 15 * 60_000L
        val snap = SahlPrayerStateClient.parseRow(
            nextPrayerName = " asr ",
            nextPrayerEpochMs = next,
            inPrayerWindow = 1,
            timeOfDayPeriod = "afternoon",
            isFriday = 1,
            gentleRemembranceEnabled = 1,
            nowMs = now,
            timeZone = utc
        )
        assertTrue(snap.fromSahlAdhan)
        assertEquals("ASR", snap.nextPrayerName)
        assertEquals(next, snap.nextPrayerEpochMs)
        assertTrue(snap.inPrayerWindow)
        assertEquals(SahlPrayerStateContract.PERIOD_AFTERNOON, snap.timeOfDayPeriod)
        assertTrue(snap.isFriday)
        assertTrue(snap.gentleRemembranceEnabled)
    }

    @Test
    fun parseRow_invalidPeriodFallsBackToClockHourAndDisabledFlag() {
        val now = epochUtc(2026, Calendar.DECEMBER, 24, 6, 30)
        val snap = SahlPrayerStateClient.parseRow(
            nextPrayerName = "",
            nextPrayerEpochMs = -10L,
            inPrayerWindow = 0,
            timeOfDayPeriod = "UNKNOWN",
            isFriday = 0,
            gentleRemembranceEnabled = 0,
            nowMs = now,
            timeZone = utc
        )
        assertTrue(snap.fromSahlAdhan)
        assertNull(snap.nextPrayerName)
        assertEquals(0L, snap.nextPrayerEpochMs)
        assertFalse(snap.inPrayerWindow)
        assertEquals(SahlPrayerStateContract.PERIOD_MORNING, snap.timeOfDayPeriod)
        assertFalse(snap.isFriday)
        assertFalse(snap.gentleRemembranceEnabled)
    }

    @Test
    fun fallbackPeriodBoundariesMatchSpec() {
        assertEquals(SahlPrayerStateContract.PERIOD_NIGHT, SahlPrayerStateClient.fallbackPeriodForHour(0))
        assertEquals(SahlPrayerStateContract.PERIOD_NIGHT, SahlPrayerStateClient.fallbackPeriodForHour(4))
        assertEquals(SahlPrayerStateContract.PERIOD_MORNING, SahlPrayerStateClient.fallbackPeriodForHour(5))
        assertEquals(SahlPrayerStateContract.PERIOD_MORNING, SahlPrayerStateClient.fallbackPeriodForHour(11))
        assertEquals(SahlPrayerStateContract.PERIOD_AFTERNOON, SahlPrayerStateClient.fallbackPeriodForHour(12))
        assertEquals(SahlPrayerStateContract.PERIOD_AFTERNOON, SahlPrayerStateClient.fallbackPeriodForHour(15))
        assertEquals(SahlPrayerStateContract.PERIOD_EVENING, SahlPrayerStateClient.fallbackPeriodForHour(16))
        assertEquals(SahlPrayerStateContract.PERIOD_EVENING, SahlPrayerStateClient.fallbackPeriodForHour(19))
        assertEquals(SahlPrayerStateContract.PERIOD_NIGHT, SahlPrayerStateClient.fallbackPeriodForHour(20))
        assertEquals(SahlPrayerStateContract.PERIOD_NIGHT, SahlPrayerStateClient.fallbackPeriodForHour(23))
    }

    @Test
    fun fallbackFromClock_detectsFridayAndStandaloneFlag() {
        // 2026-12-25 is a Friday
        val fridayEvening = epochUtc(2026, Calendar.DECEMBER, 25, 17, 0)
        val snapFri = SahlPrayerStateClient.fallbackFromClock(fridayEvening, utc)
        assertFalse(snapFri.fromSahlAdhan)
        assertTrue(snapFri.isFriday)
        assertEquals(SahlPrayerStateContract.PERIOD_EVENING, snapFri.timeOfDayPeriod)
        assertTrue(snapFri.gentleRemembranceEnabled)
        assertNull(snapFri.nextPrayerName)

        // 2026-12-24 is a Thursday
        val thursdayNight = epochUtc(2026, Calendar.DECEMBER, 24, 22, 15)
        val snapThu = SahlPrayerStateClient.fallbackFromClock(thursdayNight, utc)
        assertFalse(snapThu.isFriday)
        assertEquals(SahlPrayerStateContract.PERIOD_NIGHT, snapThu.timeOfDayPeriod)
    }

    @Test
    fun selectWhisper_nearNextPrayerOverridesFridayAndPeriodWithin20Minutes() {
        val now = epochUtc(2026, Calendar.DECEMBER, 25, 11, 45)
        val snap = SahlPrayerStateClient.parseRow(
            nextPrayerName = "MAGHRIB",
            nextPrayerEpochMs = now + 12 * 60_000L,
            inPrayerWindow = 1,
            timeOfDayPeriod = SahlPrayerStateContract.PERIOD_MORNING,
            isFriday = 1,
            gentleRemembranceEnabled = 1,
            nowMs = now,
            timeZone = utc
        )
        val sel = SahlPrayerStateClient.selectWhisper(snap, now, dayOfYear = 359, localEnabled = true)
        assertNotNull(sel)
        assertEquals(WhisperKind.NEAR_PRAYER, sel!!.kind)
        assertEquals(12L, sel.minutesToNextPrayer)
        assertEquals("MAGHRIB", sel.prayerKey)
        assertEquals("بقي 12 دقيقة على صلاة المغرب", sel.textAr)
        assertEquals("Maghrib in 12 min", sel.textEn)
    }

    @Test
    fun selectWhisper_exact20MinBoundaryTriggers_and21MinFallsThrough() {
        val now = epochUtc(2026, Calendar.DECEMBER, 24, 14, 0)
        val at20 = SahlPrayerStateClient.parseRow(
            "ASR", now + 20 * 60_000L, 1, SahlPrayerStateContract.PERIOD_AFTERNOON, 0, 1, now, utc
        )
        val sel20 = SahlPrayerStateClient.selectWhisper(at20, now, dayOfYear = 10)
        assertEquals(WhisperKind.NEAR_PRAYER, sel20!!.kind)
        assertEquals(20L, sel20.minutesToNextPrayer)

        val at21 = SahlPrayerStateClient.parseRow(
            "ASR", now + 21 * 60_000L, 0, SahlPrayerStateContract.PERIOD_AFTERNOON, 0, 1, now, utc
        )
        val sel21 = SahlPrayerStateClient.selectWhisper(at21, now, dayOfYear = 10)
        assertEquals(WhisperKind.DHIKR, sel21!!.kind)
    }

    @Test
    fun selectWhisper_fridayMorningEveningAndNightPriority() {
        val now = epochUtc(2026, Calendar.DECEMBER, 25, 8, 0)
        val fridayMorning = PrayerStateSnapshot(
            nextPrayerName = "DHUHR",
            nextPrayerEpochMs = now + 3 * 3600_000L,
            inPrayerWindow = false,
            timeOfDayPeriod = SahlPrayerStateContract.PERIOD_MORNING,
            isFriday = true,
            gentleRemembranceEnabled = true,
            fromSahlAdhan = true
        )
        val selFri = SahlPrayerStateClient.selectWhisper(fridayMorning, now, dayOfYear = 1)
        assertEquals(WhisperKind.FRIDAY, selFri!!.kind)
        assertEquals("اللهم صلِّ وسلّم على نبينا محمد", selFri.textAr)
        assertEquals("Peace and blessings upon our Prophet", selFri.textEn)

        val morning = fridayMorning.copy(isFriday = false)
        val selMorn = SahlPrayerStateClient.selectWhisper(morning, now, dayOfYear = 1)
        assertEquals(WhisperKind.MORNING, selMorn!!.kind)
        assertEquals("أصبحنا وأصبح الملك لله · أذكار الصباح", selMorn.textAr)

        val evening = morning.copy(timeOfDayPeriod = SahlPrayerStateContract.PERIOD_EVENING)
        val selEve = SahlPrayerStateClient.selectWhisper(evening, now, dayOfYear = 1)
        assertEquals(WhisperKind.EVENING, selEve!!.kind)
        assertEquals("أمسينا وأمسى الملك لله · أذكار المساء", selEve.textAr)

        val nightDay0 = morning.copy(timeOfDayPeriod = SahlPrayerStateContract.PERIOD_NIGHT)
        val selN0 = SahlPrayerStateClient.selectWhisper(nightDay0, now, dayOfYear = 0)
        val selN1 = SahlPrayerStateClient.selectWhisper(nightDay0, now, dayOfYear = 1)
        val selN2 = SahlPrayerStateClient.selectWhisper(nightDay0, now, dayOfYear = 2)
        assertEquals(WhisperKind.DHIKR, selN0!!.kind)
        assertEquals("سبحان الله وبحمده", selN0.textAr)
        assertEquals("أستغفر الله العظيم", selN1!!.textAr)
        assertEquals("لا حول ولا قوة إلا بالله", selN2!!.textAr)
    }

    @Test
    fun selectWhisper_respectsLocalAndUnionDisableGating() {
        val now = epochUtc(2026, Calendar.DECEMBER, 24, 9, 0)
        val enabledSnap = SahlPrayerStateClient.parseRow(
            "DHUHR", now + 5 * 60_000L, 1, SahlPrayerStateContract.PERIOD_MORNING, 1, 1, now, utc
        )
        assertFalse(SahlPrayerStateClient.shouldShowWhisper(false, enabledSnap))
        assertNull(SahlPrayerStateClient.selectWhisper(enabledSnap, now, dayOfYear = 5, localEnabled = false))

        val unionDisabledSnap = enabledSnap.copy(gentleRemembranceEnabled = false)
        assertFalse(SahlPrayerStateClient.shouldShowWhisper(true, unionDisabledSnap))
        assertNull(SahlPrayerStateClient.selectWhisper(unionDisabledSnap, now, dayOfYear = 5, localEnabled = true))

        assertTrue(SahlPrayerStateClient.shouldShowWhisper(true, enabledSnap))
        assertNotNull(SahlPrayerStateClient.selectWhisper(enabledSnap, now, dayOfYear = 5, localEnabled = true))
    }

    @Test
    fun resolveTargetPackage_prefersAdhanThenQuranThenNull() {
        assertEquals(
            SahlPrayerStateContract.PACKAGE_SAHL_ADHAN,
            SahlPrayerStateClient.resolveTargetPackage { it == "com.sahl.adhan" || it == "com.aly.sahlquran" }
        )
        assertEquals(
            SahlPrayerStateContract.PACKAGE_SAHL_QURAN,
            SahlPrayerStateClient.resolveTargetPackage { it == "com.aly.sahlquran" }
        )
        assertNull(SahlPrayerStateClient.resolveTargetPackage { false })
    }
}
