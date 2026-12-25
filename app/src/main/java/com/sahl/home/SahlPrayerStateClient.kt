package com.sahl.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import java.util.Calendar
import java.util.TimeZone

/**
 * Shared contract for reading Sahl Adhan's live prayer context locally across Sahl Union apps.
 */
object SahlPrayerStateContract {
    const val AUTHORITY = "com.sahl.adhan.union"
    const val PATH_PRAYER_STATE = "prayer_state"
    const val CONTENT_URI_STRING = "content://$AUTHORITY/$PATH_PRAYER_STATE"
    val CONTENT_URI: Uri
        get() = Uri.parse(CONTENT_URI_STRING)

    const val PERMISSION_UNION_READ = "com.sahl.permission.UNION_READ"
    const val ACTION_PRAYER_STATE_CHANGED = "com.sahl.adhan.action.PRAYER_STATE_CHANGED"

    const val COL_NEXT_PRAYER_NAME = "next_prayer_name"
    const val COL_NEXT_PRAYER_EPOCH_MS = "next_prayer_epoch_ms"
    const val COL_IN_PRAYER_WINDOW = "in_prayer_window"
    const val COL_TIME_OF_DAY_PERIOD = "time_of_day_period"
    const val COL_IS_FRIDAY = "is_friday"
    const val COL_GENTLE_REMEMBRANCE_ENABLED = "gentle_remembrance_enabled"
    const val COL_UPDATED_AT_MS = "updated_at_ms"

    const val PRAYER_FAJR = "FAJR"
    const val PRAYER_SUNRISE = "SUNRISE"
    const val PRAYER_DHUHR = "DHUHR"
    const val PRAYER_ASR = "ASR"
    const val PRAYER_MAGHRIB = "MAGHRIB"
    const val PRAYER_ISHA = "ISHA"
    const val PRAYER_JUMUAH = "JUMUAH"

    const val PERIOD_MORNING = "MORNING"
    const val PERIOD_AFTERNOON = "AFTERNOON"
    const val PERIOD_EVENING = "EVENING"
    const val PERIOD_NIGHT = "NIGHT"

    const val NEAR_PRAYER_WINDOW_MINUTES = 20L
    const val NEAR_PRAYER_WINDOW_MS = NEAR_PRAYER_WINDOW_MINUTES * 60_000L

    const val PACKAGE_SAHL_ADHAN = "com.sahl.adhan"
    const val PACKAGE_SAHL_QURAN = "com.aly.sahlquran"

    val QUERY_COLUMNS = arrayOf(
        COL_NEXT_PRAYER_NAME,
        COL_NEXT_PRAYER_EPOCH_MS,
        COL_IN_PRAYER_WINDOW,
        COL_TIME_OF_DAY_PERIOD,
        COL_IS_FRIDAY,
        COL_GENTLE_REMEMBRANCE_ENABLED
    )
}

/**
 * Snapshot of prayer & time-of-day context from Sahl Adhan or local clock fallback.
 */
data class PrayerStateSnapshot(
    val nextPrayerName: String?,
    val nextPrayerEpochMs: Long,
    val inPrayerWindow: Boolean,
    val timeOfDayPeriod: String,
    val isFriday: Boolean,
    val gentleRemembranceEnabled: Boolean,
    val fromSahlAdhan: Boolean
)

enum class WhisperKind {
    NEAR_PRAYER,
    FRIDAY,
    MORNING,
    EVENING,
    DHIKR
}

/**
 * Pure selection result for the calm home-screen whisper strip.
 */
data class WhisperSelection(
    val kind: WhisperKind,
    val textAr: String,
    val textEn: String,
    val minutesToNextPrayer: Long? = null,
    val prayerKey: String? = null,
    val dhikrIndex: Int = 0
)

/**
 * Lightweight, zero-wakeup Sahl Union prayer-state reader with graceful standalone clock fallback.
 */
object SahlPrayerStateClient {
    const val PREF_GENTLE_REMEMBRANCE = "gentle_remembrance_enabled"

    private val validPeriods = setOf(
        SahlPrayerStateContract.PERIOD_MORNING,
        SahlPrayerStateContract.PERIOD_AFTERNOON,
        SahlPrayerStateContract.PERIOD_EVENING,
        SahlPrayerStateContract.PERIOD_NIGHT
    )

    private val rotatingDhikr = listOf(
        "سبحان الله وبحمده" to "SubhanAllah wa bihamdihi",
        "أستغفر الله العظيم" to "Astaghfirullah al-Azim",
        "لا حول ولا قوة إلا بالله" to "La hawla wa la quwwata illa billah"
    )

    /**
     * Maps local hour [0..23] to standalone fallback period:
     * MORNING 05:00-11:59, AFTERNOON 12:00-15:59, EVENING 16:00-19:59, NIGHT 20:00-04:59.
     */
    fun fallbackPeriodForHour(hourOfDay: Int): String = when (hourOfDay) {
        in 5..11 -> SahlPrayerStateContract.PERIOD_MORNING
        in 12..15 -> SahlPrayerStateContract.PERIOD_AFTERNOON
        in 16..19 -> SahlPrayerStateContract.PERIOD_EVENING
        else -> SahlPrayerStateContract.PERIOD_NIGHT
    }

    /** Builds a standalone snapshot from the device clock with zero external dependencies. */
    fun fallbackFromClock(
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): PrayerStateSnapshot {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMs }
        return PrayerStateSnapshot(
            nextPrayerName = null,
            nextPrayerEpochMs = 0L,
            inPrayerWindow = false,
            timeOfDayPeriod = fallbackPeriodForHour(cal.get(Calendar.HOUR_OF_DAY)),
            isFriday = cal.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY,
            gentleRemembranceEnabled = true,
            fromSahlAdhan = false
        )
    }

    /** Parses raw column values from Sahl Adhan's `prayer_state` cursor row. */
    fun parseRow(
        nextPrayerName: String?,
        nextPrayerEpochMs: Long,
        inPrayerWindow: Int,
        timeOfDayPeriod: String?,
        isFriday: Int,
        gentleRemembranceEnabled: Int,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): PrayerStateSnapshot {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMs }
        val normalizedPeriod = timeOfDayPeriod?.trim()?.uppercase()
            ?.takeIf { it in validPeriods }
            ?: fallbackPeriodForHour(cal.get(Calendar.HOUR_OF_DAY))
        return PrayerStateSnapshot(
            nextPrayerName = nextPrayerName?.trim()?.uppercase()?.ifBlank { null },
            nextPrayerEpochMs = nextPrayerEpochMs.coerceAtLeast(0L),
            inPrayerWindow = inPrayerWindow == 1,
            timeOfDayPeriod = normalizedPeriod,
            isFriday = isFriday == 1,
            gentleRemembranceEnabled = gentleRemembranceEnabled != 0,
            fromSahlAdhan = true
        )
    }

    /** Queries Sahl Adhan's Union provider, falling back cleanly to the local clock if unavailable. */
    fun readState(context: Context, nowMs: Long = System.currentTimeMillis()): PrayerStateSnapshot {
        try {
            context.contentResolver.query(
                SahlPrayerStateContract.CONTENT_URI,
                SahlPrayerStateContract.QUERY_COLUMNS,
                null,
                null,
                null
            )?.use { cur ->
                if (cur.moveToFirst()) {
                    fun str(col: String): String? {
                        val idx = cur.getColumnIndex(col)
                        return if (idx >= 0 && !cur.isNull(idx)) cur.getString(idx) else null
                    }
                    fun lng(col: String): Long {
                        val idx = cur.getColumnIndex(col)
                        return if (idx >= 0 && !cur.isNull(idx)) cur.getLong(idx) else 0L
                    }
                    fun intVal(col: String, defaultVal: Int = 0): Int {
                        val idx = cur.getColumnIndex(col)
                        return if (idx >= 0 && !cur.isNull(idx)) cur.getInt(idx) else defaultVal
                    }
                    return parseRow(
                        nextPrayerName = str(SahlPrayerStateContract.COL_NEXT_PRAYER_NAME),
                        nextPrayerEpochMs = lng(SahlPrayerStateContract.COL_NEXT_PRAYER_EPOCH_MS),
                        inPrayerWindow = intVal(SahlPrayerStateContract.COL_IN_PRAYER_WINDOW, 0),
                        timeOfDayPeriod = str(SahlPrayerStateContract.COL_TIME_OF_DAY_PERIOD),
                        isFriday = intVal(SahlPrayerStateContract.COL_IS_FRIDAY, 0),
                        gentleRemembranceEnabled = intVal(SahlPrayerStateContract.COL_GENTLE_REMEMBRANCE_ENABLED, 1),
                        nowMs = nowMs
                    )
                }
            }
        } catch (_: Exception) {
            // SahlAdhan not installed, signature mismatch, or provider unavailable.
        }
        return fallbackFromClock(nowMs)
    }

    /** Whether the whisper strip should be visible given local and Sahl Union settings. */
    fun shouldShowWhisper(localEnabled: Boolean, snapshot: PrayerStateSnapshot): Boolean =
        localEnabled && snapshot.gentleRemembranceEnabled

    /** Local SahlHome setting for Gentle Remembrance (ON by default). */
    fun isLocallyEnabled(context: Context): Boolean =
        Sahl.prefs(context).getBoolean(PREF_GENTLE_REMEMBRANCE, true)

    fun setLocallyEnabled(context: Context, enabled: Boolean) {
        Sahl.prefs(context).edit().putBoolean(PREF_GENTLE_REMEMBRANCE, enabled).apply()
    }

    /** Normalizes prayer code/name to a canonical key and localized AR/EN labels. */
    fun localizePrayer(rawName: String): Triple<String, String, String> {
        val clean = rawName.trim()
        val lower = clean.lowercase()
        return when {
            lower.contains("fajr") || lower.contains("فجر") ->
                Triple(SahlPrayerStateContract.PRAYER_FAJR, "الفجر", "Fajr")
            lower.contains("sunrise") || lower.contains("shuruq") || lower.contains("شروق") ->
                Triple(SahlPrayerStateContract.PRAYER_SUNRISE, "الشروق", "Sunrise")
            lower.contains("jumuah") || lower.contains("jumua") || lower.contains("جمعة") ->
                Triple(SahlPrayerStateContract.PRAYER_JUMUAH, "الجمعة", "Jumu'ah")
            lower.contains("dhuhr") || lower.contains("zuhr") || lower.contains("ظهر") ->
                Triple(SahlPrayerStateContract.PRAYER_DHUHR, "الظهر", "Dhuhr")
            lower.contains("asr") || lower.contains("عصر") ->
                Triple(SahlPrayerStateContract.PRAYER_ASR, "العصر", "Asr")
            lower.contains("maghrib") || lower.contains("مغرب") ->
                Triple(SahlPrayerStateContract.PRAYER_MAGHRIB, "المغرب", "Maghrib")
            lower.contains("isha") || lower.contains("عشاء") ->
                Triple(SahlPrayerStateContract.PRAYER_ISHA, "العشاء", "Isha")
            else -> Triple(clean.uppercase(), clean, clean)
        }
    }

    /**
     * Selects the single calm whisper line following strict priority:
     *  1. Near next prayer (within 20 minutes when SahlAdhan data is present)
     *  2. Friday (`is_friday == 1`)
     *  3. Morning (`MORNING`)
     *  4. Evening (`EVENING`)
     *  5. Afternoon / Night (daily rotating short dhikr)
     *
     * Returns `null` when disabled locally or via Sahl Union (`gentle_remembrance_enabled == 0`).
     */
    fun selectWhisper(
        snapshot: PrayerStateSnapshot,
        nowMs: Long,
        dayOfYear: Int,
        localEnabled: Boolean = true
    ): WhisperSelection? {
        if (!shouldShowWhisper(localEnabled, snapshot)) return null

        // 1. Near next prayer (within 20 min before next prayer when SahlAdhan is installed)
        if (snapshot.fromSahlAdhan && !snapshot.nextPrayerName.isNullOrBlank() && snapshot.nextPrayerEpochMs > nowMs) {
            val remainingMs = snapshot.nextPrayerEpochMs - nowMs
            if (remainingMs in 1L..SahlPrayerStateContract.NEAR_PRAYER_WINDOW_MS) {
                val mins = ((remainingMs + 59_999L) / 60_000L).coerceIn(1L, SahlPrayerStateContract.NEAR_PRAYER_WINDOW_MINUTES)
                val (key, arName, enName) = localizePrayer(snapshot.nextPrayerName)
                return WhisperSelection(
                    kind = WhisperKind.NEAR_PRAYER,
                    textAr = "بقي $mins دقيقة على صلاة $arName",
                    textEn = "$enName in $mins min",
                    minutesToNextPrayer = mins,
                    prayerKey = key
                )
            }
        }

        // 2. Friday
        if (snapshot.isFriday) {
            return WhisperSelection(
                kind = WhisperKind.FRIDAY,
                textAr = "اللهم صلِّ وسلّم على نبينا محمد",
                textEn = "Peace and blessings upon our Prophet"
            )
        }

        // 3. Morning
        if (snapshot.timeOfDayPeriod == SahlPrayerStateContract.PERIOD_MORNING) {
            return WhisperSelection(
                kind = WhisperKind.MORNING,
                textAr = "أصبحنا وأصبح الملك لله · أذكار الصباح",
                textEn = "Morning remembrance · Alhamdulillah"
            )
        }

        // 4. Evening
        if (snapshot.timeOfDayPeriod == SahlPrayerStateContract.PERIOD_EVENING) {
            return WhisperSelection(
                kind = WhisperKind.EVENING,
                textAr = "أمسينا وأمسى الملك لله · أذكار المساء",
                textEn = "Evening remembrance · SubhanAllah"
            )
        }

        // 5. Afternoon / Night daily rotating short dhikr
        val idx = ((dayOfYear % rotatingDhikr.size) + rotatingDhikr.size) % rotatingDhikr.size
        val (ar, en) = rotatingDhikr[idx]
        return WhisperSelection(
            kind = WhisperKind.DHIKR,
            textAr = ar,
            textEn = en,
            dhikrIndex = idx
        )
    }

    /** Formats a [WhisperSelection] using localized Android string resources for full EN/AR parity. */
    fun formatWhisper(context: Context, selection: WhisperSelection): String = when (selection.kind) {
        WhisperKind.NEAR_PRAYER -> {
            val mins = (selection.minutesToNextPrayer ?: 1L).toInt()
            val prayerLabel = when (selection.prayerKey) {
                SahlPrayerStateContract.PRAYER_FAJR -> context.getString(R.string.whisper_prayer_fajr)
                SahlPrayerStateContract.PRAYER_SUNRISE -> context.getString(R.string.whisper_prayer_sunrise)
                SahlPrayerStateContract.PRAYER_DHUHR -> context.getString(R.string.whisper_prayer_dhuhr)
                SahlPrayerStateContract.PRAYER_ASR -> context.getString(R.string.whisper_prayer_asr)
                SahlPrayerStateContract.PRAYER_MAGHRIB -> context.getString(R.string.whisper_prayer_maghrib)
                SahlPrayerStateContract.PRAYER_ISHA -> context.getString(R.string.whisper_prayer_isha)
                SahlPrayerStateContract.PRAYER_JUMUAH -> context.getString(R.string.whisper_prayer_jumuah)
                else -> selection.prayerKey ?: ""
            }
            context.getString(R.string.whisper_near_prayer, mins, prayerLabel)
        }
        WhisperKind.FRIDAY -> context.getString(R.string.whisper_friday)
        WhisperKind.MORNING -> context.getString(R.string.whisper_morning)
        WhisperKind.EVENING -> context.getString(R.string.whisper_evening)
        WhisperKind.DHIKR -> when (selection.dhikrIndex) {
            0 -> context.getString(R.string.whisper_dhikr_1)
            1 -> context.getString(R.string.whisper_dhikr_2)
            else -> context.getString(R.string.whisper_dhikr_3)
        }
    }

    /** Chooses SahlAdhan first, then SahlQuran, or null when neither is installed. */
    fun resolveTargetPackage(isInstalled: (String) -> Boolean): String? = when {
        isInstalled(SahlPrayerStateContract.PACKAGE_SAHL_ADHAN) -> SahlPrayerStateContract.PACKAGE_SAHL_ADHAN
        isInstalled(SahlPrayerStateContract.PACKAGE_SAHL_QURAN) -> SahlPrayerStateContract.PACKAGE_SAHL_QURAN
        else -> null
    }

    /** Opens SahlAdhan (preferred) or SahlQuran; no-ops cleanly if neither is installed. */
    fun openTargetApp(context: Context): Boolean {
        val pm = context.packageManager
        val target = resolveTargetPackage { pkg -> pm.getLaunchIntentForPackage(pkg) != null } ?: return false
        val intent = pm.getLaunchIntentForPackage(target) ?: return false
        return try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: Exception) {
            false
        }
    }

    /** Registers a foreground-only receiver for Sahl Adhan state updates. */
    fun registerForegroundListener(context: Context, onChanged: () -> Unit): BroadcastReceiver {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == SahlPrayerStateContract.ACTION_PRAYER_STATE_CHANGED) {
                    onChanged()
                }
            }
        }
        val filter = IntentFilter(SahlPrayerStateContract.ACTION_PRAYER_STATE_CHANGED)
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                context.registerReceiver(
                    receiver,
                    filter,
                    SahlPrayerStateContract.PERMISSION_UNION_READ,
                    null,
                    Context.RECEIVER_EXPORTED
                )
            } else {
                context.registerReceiver(
                    receiver,
                    filter,
                    SahlPrayerStateContract.PERMISSION_UNION_READ,
                    null
                )
            }
        } catch (_: Exception) {
            // Never crash if platform refuses registration.
        }
        return receiver
    }

    fun unregisterForegroundListener(context: Context, receiver: BroadcastReceiver?) {
        if (receiver == null) return
        try {
            context.unregisterReceiver(receiver)
        } catch (_: IllegalArgumentException) {
            // Already unregistered.
        } catch (_: Exception) {
        }
    }
}
