package com.sahl.home

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.util.Calendar
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * Prayer times, Sky phase interpolation, Hijri lunar day, Qibla bearing & boundary scheduling
 * backed by SahlAdhan's Union ContentProvider (com.sahl.adhan.union).
 */
object SahlPrayerData {
    data class PrayerEntry(val key: String, val nameRaw: String, val timeMs: Long)
    data class NextPrayerInfo(val key: String, val nameRaw: String, val timeMs: Long)
    data class SkyPhaseState(val phase: Int, val nextPhase: Int, val blend: Float)

    const val ACTION_PRAYER_TICK = "com.sahl.home.ACTION_PRAYER_TICK"

    private const val CACHE_TTL_MS = 15 * 60_000L
    private const val BLEND_WINDOW_MS = 20 * 60_000L

    @Volatile
    private var memDay = -1
    @Volatile
    private var memFetchedAt = 0L
    @Volatile
    private var memPrayers: List<PrayerEntry> = emptyList()

    @Volatile
    private var memQiblaFetchedAt = 0L
    @Volatile
    private var memQiblaDeg: Float? = null

    fun canonicalKey(raw: String): String {
        val n = raw.trim().lowercase()
        return when {
            n.contains("fajr") || n.contains("فجر") -> "fajr"
            n.contains("sunrise") || n.contains("shuruq") || n.contains("شروق") -> "sunrise"
            n.contains("dhuhr") || n.contains("zuhr") || n.contains("jumuah") || n.contains("ظهر") || n.contains("جمعة") -> "dhuhr"
            n.contains("asr") || n.contains("عصر") -> "asr"
            n.contains("maghrib") || n.contains("مغرب") -> "maghrib"
            n.contains("isha") || n.contains("عشاء") -> "isha"
            else -> n
        }
    }

    fun queryTodayPrayers(c: Context, forceRefresh: Boolean = false): List<PrayerEntry> {
        val now = System.currentTimeMillis()
        val today = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        if (!forceRefresh && memDay == today && memPrayers.isNotEmpty() && (now - memFetchedAt) < CACHE_TTL_MS) {
            return memPrayers
        }

        val p = Sahl.prefs(c)
        if (!forceRefresh && p.getInt("cached_prayers_day", -1) == today) {
            val cachedAt = p.getLong("cached_prayers_at", 0L)
            if ((now - cachedAt) < CACHE_TTL_MS) {
                val parsed = parsePrayersJson(p.getString("cached_prayers_json", null))
                if (parsed.isNotEmpty()) {
                    memDay = today
                    memFetchedAt = cachedAt
                    memPrayers = parsed
                    return parsed
                }
            }
        }

        val fresh = ArrayList<PrayerEntry>()
        try {
            c.contentResolver.query(Uri.parse("${Sahl.ADHAN_UNION}/prayers"), null, null, null, null)?.use { cur ->
                val nameCol = cur.getColumnIndex("name").let { if (it >= 0) it else 1 }
                val timeCol = cur.getColumnIndex("time").let {
                    if (it >= 0) it else cur.getColumnIndex("time_ms").let { t2 -> if (t2 >= 0) t2 else 2 }
                }
                while (cur.moveToNext()) {
                    val name = if (cur.columnCount > nameCol) cur.getString(nameCol) ?: "" else ""
                    val tMs = if (cur.columnCount > timeCol) cur.getLong(timeCol) else 0L
                    if (name.isNotBlank() && tMs > 0L) {
                        fresh.add(PrayerEntry(canonicalKey(name), name, tMs))
                    }
                }
            }
        } catch (_: Exception) {
        }

        if (fresh.isNotEmpty()) {
            val sorted = fresh.sortedBy { it.timeMs }
            memDay = today
            memFetchedAt = now
            memPrayers = sorted
            savePrayersCache(c, today, now, sorted)
            return sorted
        }

        // Fall back to any same-day cached data even if older than 15m
        if (p.getInt("cached_prayers_day", -1) == today) {
            val parsed = parsePrayersJson(p.getString("cached_prayers_json", null))
            if (parsed.isNotEmpty()) {
                memDay = today
                memPrayers = parsed
                return parsed
            }
        }
        return emptyList()
    }

    private fun savePrayersCache(c: Context, day: Int, at: Long, list: List<PrayerEntry>) {
        val arr = JSONArray()
        for (e in list) {
            arr.put(JSONObject().apply {
                put("k", e.key)
                put("n", e.nameRaw)
                put("t", e.timeMs)
            })
        }
        Sahl.prefs(c).edit()
            .putInt("cached_prayers_day", day)
            .putLong("cached_prayers_at", at)
            .putString("cached_prayers_json", arr.toString())
            .apply()
    }

    private fun parsePrayersJson(raw: String?): List<PrayerEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<PrayerEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(PrayerEntry(o.optString("k"), o.optString("n"), o.optLong("t")))
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun nextPrayer(c: Context, nowMs: Long = System.currentTimeMillis()): NextPrayerInfo? {
        val list = queryTodayPrayers(c)
        val hit = list.firstOrNull { it.timeMs > nowMs } ?: return null
        return NextPrayerInfo(hit.key, hit.nameRaw, hit.timeMs)
    }

    /**
     * Computes current sky phase (0=Fajr, 1=Dhuhr/Day, 2=Asr, 3=Maghrib, 4=Isha/Night)
     * and smooth blend factor [0f..1f] within 20 minutes of the next prayer boundary.
     */
    fun currentSkyState(c: Context? = null, nowMs: Long = System.currentTimeMillis()): SkyPhaseState {
        if (c != null) {
            val prayers = queryTodayPrayers(c)
            val fajr = prayers.firstOrNull { it.key == "fajr" }?.timeMs
            val sunrise = prayers.firstOrNull { it.key == "sunrise" }?.timeMs
            val dhuhr = prayers.firstOrNull { it.key == "dhuhr" }?.timeMs
            val asr = prayers.firstOrNull { it.key == "asr" }?.timeMs
            val maghrib = prayers.firstOrNull { it.key == "maghrib" }?.timeMs
            val isha = prayers.firstOrNull { it.key == "isha" }?.timeMs

            if (fajr != null && dhuhr != null && asr != null && maghrib != null && isha != null) {
                val dayStart = sunrise ?: (fajr + 75 * 60_000L)
                val (cur, nxt, nextBoundary) = when {
                    nowMs < fajr -> Triple(4, 0, fajr)
                    nowMs < dayStart -> Triple(0, 1, dayStart)
                    nowMs < asr -> Triple(1, 2, asr)
                    nowMs < maghrib -> Triple(2, 3, maghrib)
                    nowMs < isha -> Triple(3, 4, isha)
                    else -> Triple(4, 0, fajr + 86_400_000L)
                }
                val dist = nextBoundary - nowMs
                val blend = if (dist in 1..BLEND_WINDOW_MS) {
                    1f - (dist.toFloat() / BLEND_WINDOW_MS.toFloat())
                } else 0f
                return SkyPhaseState(cur, nxt, blend.coerceIn(0f, 1f))
            }
        }

        // Fallback when SahlAdhan is not installed or has no cached schedule
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val hr = cal.get(Calendar.HOUR_OF_DAY)
        val phase = when {
            hr in 4..6 -> 0
            hr in 7..14 -> 1
            hr in 15..16 -> 2
            hr in 17..18 -> 3
            else -> 4
        }
        return SkyPhaseState(phase, phase, 0f)
    }

    fun hijriDayOfMonth(): Int = try {
        HijrahDate.now().get(ChronoField.DAY_OF_MONTH).coerceIn(1, 30)
    } catch (_: Exception) {
        1
    }

    /**
     * Queries Qibla bearing from SahlAdhan's Union provider (or cached lat/lon),
     * falling back to Doha (254.0°) if unavailable.
     */
    fun qiblaBearingDegrees(c: Context? = null): Float {
        if (c == null) return 254.0f
        val now = System.currentTimeMillis()
        memQiblaDeg?.let { cached ->
            if ((now - memQiblaFetchedAt) < CACHE_TTL_MS) return cached
        }
        val prefs = Sahl.prefs(c)
        val endpoints = listOf("qibla", "location")
        for (ep in endpoints) {
            try {
                c.contentResolver.query(Uri.parse("${Sahl.ADHAN_UNION}/$ep"), null, null, null, null)?.use { cur ->
                    if (cur.moveToFirst()) {
                        val bearingIdx = cur.getColumnIndex("bearing").let {
                            if (it >= 0) it else cur.getColumnIndex("qibla")
                        }
                        if (bearingIdx >= 0) {
                            val deg = cur.getFloat(bearingIdx)
                            if (deg.isFinite() && deg != 0f) {
                                memQiblaDeg = deg
                                memQiblaFetchedAt = now
                                prefs.edit().putFloat("qibla_bearing_deg", deg).apply()
                                return deg
                            }
                        }
                        val latIdx = cur.getColumnIndex("lat").let { if (it >= 0) it else cur.getColumnIndex("latitude") }
                        val lonIdx = cur.getColumnIndex("lon").let { if (it >= 0) it else cur.getColumnIndex("longitude") }
                        if (latIdx >= 0 && lonIdx >= 0) {
                            val lat = cur.getDouble(latIdx)
                            val lon = cur.getDouble(lonIdx)
                            if (lat != 0.0 || lon != 0.0) {
                                val deg = computeQiblaBearing(lat, lon)
                                memQiblaDeg = deg
                                memQiblaFetchedAt = now
                                prefs.edit().putFloat("qibla_bearing_deg", deg).apply()
                                return deg
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }
        val stored = prefs.getFloat("qibla_bearing_deg", 254.0f)
        memQiblaDeg = stored
        memQiblaFetchedAt = now
        return stored
    }

    private fun computeQiblaBearing(latDeg: Double, lonDeg: Double): Float {
        val phi1 = Math.toRadians(latDeg)
        val phi2 = Math.toRadians(21.4225) // Makkah
        val dLon = Math.toRadians(39.8262 - lonDeg)
        val y = sin(dLon) * cos(phi2)
        val x = cos(phi1) * tan(phi2) - sin(phi1) * cos(dLon) // simplified spherical azimuth
        val az = Math.toDegrees(atan2(y, x * cos(phi2)))
        return (((az % 360.0) + 360.0) % 360.0).toFloat()
    }

    /** Schedules an inexact wake-up right after the next prayer boundary so widgets refresh on time. */
    fun scheduleNextPrayerTick(c: Context) {
        try {
            val am = c.getSystemService(AlarmManager::class.java) ?: return
            val now = System.currentTimeMillis()
            val next = nextPrayer(c, now)
            val triggerAt = if (next != null) {
                next.timeMs + 2_000L
            } else {
                Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 5)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }
            val i = Intent(c, PrayerTickReceiver::class.java).setAction(ACTION_PRAYER_TICK)
            val pi = PendingIntent.getBroadcast(
                c, 6101, i,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            am.setAndAllowWhileIdle(AlarmManager.RTC, triggerAt, pi)
        } catch (_: Exception) {
        }
    }
}
