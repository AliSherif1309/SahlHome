package com.sahl.home

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.SystemClock
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RemoteViews
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Date
import com.sahl.theme.SahlUnionCard
import com.sahl.theme.R as ThemeR

/**
 * Native Android Home Screen Widgets for the user's real phone launcher:
 *  0. AnalogClockWidget (2x2): Emerald & Gold Analog Clock + Optional Digital & Hijri
 *  1. ClockWidget (4x2): Live Digital TextClock + Hijri + Gregorian + Live Chronometer Next Prayer
 *  2. SanctuaryWidget (4x2): Categorized Quranic Ayah (60+) + Adhkar
 *  3. UnionHubWidget (4x2): Live Clock, Hijri, Live Next Prayer Chronometer + Search, Qibla, Tools & Sahl Apps
 *  4. SahlBarWidget (4x1): Compact Emerald & Gold Dock Bar
 *  4b. AmbientPillWidget (4x1): Compact Home & Lock Glance Pill with Live Chronometer
 *  5. ThemedIconWidget (1x1): Badgeless Sahl Icon/Folder with Live Badges, Shapes & Custom Emblems
 *  6. PrayerTimetableWidget (4x2): All 5 Daily Prayer Times + Gold Highlight + Live Chronometer
 *  7. TasbihWidget (2x1): Tap-to-Count 33/33/33 Tasbih + 1-Tap Reset
 */
object SahlWidgets {
    const val ACTION_CYCLE_AYAH = "com.sahl.home.ACTION_CYCLE_AYAH"
    const val ACTION_CYCLE_DHIKR = "com.sahl.home.ACTION_CYCLE_DHIKR"
    const val ACTION_TASBIH_INC = "com.sahl.home.ACTION_TASBIH_INC"
    const val ACTION_TASBIH_RESET = "com.sahl.home.ACTION_TASBIH_RESET"

    private fun isAr(c: Context) = c.resources.configuration.locales[0].language == "ar"

    fun opt(c: Context, key: String, default: Boolean = true): Boolean =
        Sahl.prefs(c).getBoolean(key, default)

    fun setOpt(c: Context, key: String, value: Boolean) {
        Sahl.prefs(c).edit().putBoolean(key, value).apply()
        updateAll(c)
    }

    fun widgetThemeMode(c: Context): String = Sahl.prefs(c).getString("w_style_theme", "dark") ?: "dark"
    fun setWidgetThemeMode(c: Context, mode: String) {
        Sahl.prefs(c).edit().putString("w_style_theme", mode).apply()
        updateAll(c)
    }

    fun widgetGlassAlpha(c: Context): Int = Sahl.prefs(c).getInt("w_style_alpha", 92).coerceIn(0, 100)
    fun setWidgetGlassAlpha(c: Context, pct: Int) {
        Sahl.prefs(c).edit().putInt("w_style_alpha", pct.coerceIn(0, 100)).apply()
        updateAll(c)
    }

    private fun isLightWidget(c: Context): Boolean {
        return when (widgetThemeMode(c)) {
            "light" -> true
            "auto" -> (c.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) != Configuration.UI_MODE_NIGHT_YES
            else -> false
        }
    }

    private fun applyWidgetSurface(c: Context, v: RemoteViews): Boolean {
        val light = isLightWidget(c)
        val alpha255 = (widgetGlassAlpha(c) * 255) / 100
        v.setImageViewResource(R.id.w_bg_img, if (light) R.drawable.widget_bg_light else R.drawable.widget_bg)
        v.setInt(R.id.w_bg_img, "setImageAlpha", alpha255)
        return light
    }

    private fun vis(show: Boolean) = if (show) View.VISIBLE else View.GONE

    private fun hijriText(c: Context): String = try {
        val loc = c.resources.configuration.locales[0]
        "۞  " + DateTimeFormatter.ofPattern("d MMMM yyyy", loc).format(HijrahDate.now())
    } catch (_: Exception) {
        "۞  Sahl"
    }

    private fun gregorianText(c: Context): String = try {
        val loc = c.resources.configuration.locales[0]
        SimpleDateFormat("EEEE, d MMMM yyyy", loc).format(Date())
    } catch (_: Exception) {
        ""
    }

    /**
     * Binds a live-ticking Chronometer (countdown mode) + prayer label/time to any widget.
     */
    private fun bindLivePrayerCountdown(
        c: Context,
        v: RemoteViews,
        labelId: Int,
        chronoId: Int,
        primaryColor: Int,
        goldColor: Int
    ) {
        val ar = isAr(c)
        val next = SahlPrayerData.nextPrayer(c)
        if (next != null) {
            val loc = c.resources.configuration.locales[0]
            val tFmt = Instant.ofEpochMilli(next.timeMs).atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("HH:mm", loc))
            val pName = IslamicHomeData.localizedPrayerName(next.nameRaw, ar)
            val prefix = if (ar) "🕌  $pName ($tFmt) · بعد" else "🕌  $pName ($tFmt) · in"
            v.setTextViewText(labelId, prefix)
            v.setTextColor(labelId, primaryColor)
            val base = SystemClock.elapsedRealtime() + (next.timeMs - System.currentTimeMillis()).coerceAtLeast(0L)
            v.setChronometer(chronoId, base, null, true)
            v.setChronometerCountDown(chronoId, true)
            v.setTextColor(chronoId, goldColor)
            v.setViewVisibility(chronoId, View.VISIBLE)
        } else {
            v.setTextViewText(labelId, if (ar) "🕌  اضغط لفتح سهل للأذان" else "🕌  Tap to open Sahl Adhan")
            v.setTextColor(labelId, goldColor)
            v.setViewVisibility(chronoId, View.GONE)
        }
    }

    private fun launchPkgPendingIntent(c: Context, reqCode: Int, pkg: String, fallbackCls: Class<*> = MainActivity::class.java): PendingIntent {
        val launch = c.packageManager.getLaunchIntentForPackage(pkg)
            ?: Intent(c, fallbackCls).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(c, reqCode, launch, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun popupPendingIntent(c: Context, reqCode: Int, folderId: String): PendingIntent {
        val i = Intent(c, SahlPopupActivity::class.java).apply {
            putExtra("folder", folderId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return PendingIntent.getActivity(c, reqCode, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    /** Widget 0: Sahl Analog Clock (2×2) */
    fun buildAnalogClockViews(ctx: Context): RemoteViews {
        val c = Sahl.wrap(ctx)
        val v = RemoteViews(c.packageName, R.layout.widget_analog_clock)
        v.setViewVisibility(R.id.w_aclock_digital, vis(opt(c, "w_aclock_digital", true)))
        v.setTextViewText(R.id.w_aclock_hijri, hijriText(c).removePrefix("۞  "))
        v.setViewVisibility(R.id.w_aclock_hijri, vis(opt(c, "w_aclock_hijri", true)))
        v.setOnClickPendingIntent(R.id.w_aclock_root, launchPkgPendingIntent(c, 80, "com.sahl.adhan"))
        return v
    }

    /** Widget 1: Sahl Islamic Clock (4×2) */
    fun buildClockViews(ctx: Context): RemoteViews {
        val c = Sahl.wrap(ctx)
        val v = RemoteViews(c.packageName, R.layout.widget_clock)
        val light = applyWidgetSurface(c, v)
        val ink = if (light) 0xFF1B2A26.toInt() else 0xFFFFFFFF.toInt()
        val sub = if (light) 0xFF4A5A54.toInt() else 0xCCFFFFFF.toInt()
        val gold = if (light) 0xFF0B5D4B.toInt() else 0xFFF5C84C.toInt()

        v.setTextColor(R.id.w_clock_time, ink)
        v.setTextViewText(R.id.w_clock_hijri, hijriText(c))
        v.setTextColor(R.id.w_clock_hijri, gold)
        v.setViewVisibility(R.id.w_clock_hijri, vis(opt(c, "w_clock_hijri", true)))

        v.setTextViewText(R.id.w_clock_greg, gregorianText(c))
        v.setTextColor(R.id.w_clock_greg, sub)
        v.setViewVisibility(R.id.w_clock_greg, vis(opt(c, "w_clock_greg", true)))

        val showPrayer = opt(c, "w_clock_prayer", true)
        v.setViewVisibility(R.id.w_clock_prayer_row, vis(showPrayer))
        if (showPrayer) {
            bindLivePrayerCountdown(c, v, R.id.w_clock_prayer, R.id.w_clock_chrono, gold, gold)
        }

        v.setOnClickPendingIntent(R.id.w_clock_root, launchPkgPendingIntent(c, 81, "com.sahl.adhan"))
        return v
    }

    /** Widget 2: Sahl Islamic Sanctuary (4×2) */
    fun buildSanctuaryViews(ctx: Context): RemoteViews {
        val c = Sahl.wrap(ctx)
        val ar = isAr(c)
        val p = Sahl.prefs(c)
        val offset = p.getInt("widget_ayah_offset", 0)
        val ayah = IslamicHomeData.activeSanctuaryAyah(c, offset)
        val dhikr = IslamicHomeData.currentDhikr()

        val v = RemoteViews(c.packageName, R.layout.widget_sanctuary)
        val light = applyWidgetSurface(c, v)
        val ink = if (light) 0xFF1B2A26.toInt() else 0xFFFFFFFF.toInt()
        val sub = if (light) 0xFF4A5A54.toInt() else 0xCCFFFFFF.toInt()
        val gold = if (light) 0xFF0B5D4B.toInt() else 0xFFF5C84C.toInt()

        v.setTextViewText(R.id.w_sanctuary_hijri, hijriText(c))
        v.setTextColor(R.id.w_sanctuary_hijri, gold)
        v.setViewVisibility(R.id.w_sanctuary_hijri, vis(opt(c, "w_sanc_hijri", true)))

        v.setTextViewText(R.id.w_sanctuary_ref, if (ar) ayah.refAr else ayah.refEn)
        v.setTextColor(R.id.w_sanctuary_ref, sub)
        v.setViewVisibility(R.id.w_sanctuary_ref, vis(opt(c, "w_sanc_ref", true)))

        v.setTextViewText(R.id.w_sanctuary_ayah, ayah.ar)
        v.setTextColor(R.id.w_sanctuary_ayah, ink)
        v.setTextViewText(R.id.w_sanctuary_trans, ayah.en)
        v.setTextColor(R.id.w_sanctuary_trans, sub)
        v.setViewVisibility(R.id.w_sanctuary_trans, vis(opt(c, "w_sanc_trans", !ar)))

        v.setTextViewText(R.id.w_sanctuary_dhikr, "📿  " + dhikr.ar)
        v.setTextColor(R.id.w_sanctuary_dhikr, gold)
        v.setViewVisibility(R.id.w_sanctuary_dhikr, vis(opt(c, "w_sanc_dhikr", true)))

        val cycleIntent = Intent(c, SanctuaryWidget::class.java).setAction(ACTION_CYCLE_AYAH)
        val pi = PendingIntent.getBroadcast(c, 90, cycleIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        v.setOnClickPendingIntent(R.id.w_sanctuary_root, pi)
        return v
    }

    /** Widget 3: Sahl Union Hub (4×2) */
    fun buildUnionHubViews(ctx: Context): RemoteViews {
        val c = Sahl.wrap(ctx)
        val ar = isAr(c)
        val v = RemoteViews(c.packageName, R.layout.widget_union_hub)
        val light = applyWidgetSurface(c, v)
        val ink = if (light) 0xFF1B2A26.toInt() else 0xFFFFFFFF.toInt()
        val sub = if (light) 0xFF4A5A54.toInt() else 0xD9FFFFFF.toInt()
        val gold = if (light) 0xFF0B5D4B.toInt() else 0xFFF5C84C.toInt()
        val pillBg = if (light) R.drawable.widget_pill_bg_light else R.drawable.widget_pill_bg

        v.setTextColor(R.id.w_hub_clock, ink)
        v.setViewVisibility(R.id.w_hub_clock, vis(opt(c, "w_hub_clock", true)))
        v.setTextViewText(R.id.w_hub_title, c.getString(ThemeR.string.sahl_union_title))
        v.setTextColor(R.id.w_hub_title, gold)
        v.setTextViewText(R.id.w_hub_hijri, hijriText(c).removePrefix("۞  "))
        v.setTextColor(R.id.w_hub_hijri, sub)
        v.setViewVisibility(R.id.w_hub_hijri, vis(opt(c, "w_hub_hijri", true)))

        val showPrayer = opt(c, "w_hub_prayer", true)
        v.setViewVisibility(R.id.w_hub_prayer_row, vis(showPrayer))
        if (showPrayer) {
            bindLivePrayerCountdown(c, v, R.id.w_hub_prayer, R.id.w_hub_chrono, ink, gold)
        }

        v.setViewVisibility(R.id.w_hub_actions_row, vis(opt(c, "w_hub_buttons", true)))
        val btns = intArrayOf(R.id.w_hub_btn_search, R.id.w_hub_btn_qibla, R.id.w_hub_btn_tools, R.id.w_hub_btn_apps)
        for (bid in btns) {
            v.setInt(bid, "setBackgroundResource", pillBg)
            v.setTextColor(bid, gold)
        }
        v.setTextViewText(R.id.w_hub_btn_search, if (ar) "🔍 بحث" else "🔍 Search")
        v.setTextViewText(R.id.w_hub_btn_qibla, if (ar) "🧭 القبلة" else "🧭 Qibla")
        v.setTextViewText(R.id.w_hub_btn_tools, if (ar) "🛠 الأدوات" else "🛠 Tools")
        v.setTextViewText(R.id.w_hub_btn_apps, if (ar) "۞ تطبيقات" else "۞ Sahl Apps")

        v.setOnClickPendingIntent(R.id.w_hub_prayer_row, launchPkgPendingIntent(c, 101, "com.sahl.adhan"))
        val searchIntent = try {
            Intent().setComponent(ComponentName("com.sahl.tools", "com.sahl.tools.SearchActivity")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } catch (_: Exception) {
            Intent(c, MainActivity::class.java)
        }
        v.setOnClickPendingIntent(
            R.id.w_hub_btn_search,
            PendingIntent.getActivity(c, 102, searchIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        )
        val qiblaPkg = if (isInstalled(c, "com.sahl.qibla")) "com.sahl.qibla" else "com.aly.trueqibla"
        v.setOnClickPendingIntent(R.id.w_hub_btn_qibla, launchPkgPendingIntent(c, 103, qiblaPkg))
        v.setOnClickPendingIntent(R.id.w_hub_btn_tools, launchPkgPendingIntent(c, 104, "com.sahl.tools"))
        v.setOnClickPendingIntent(R.id.w_hub_btn_apps, popupPendingIntent(c, 105, "all_sahl"))
        return v
    }

    /** Widget 4: Sahl Apps Dock Bar (4×1) */
    fun buildSahlBarViews(ctx: Context): RemoteViews {
        val c = Sahl.wrap(ctx)
        val ar = isAr(c)
        val v = RemoteViews(c.packageName, R.layout.widget_sahl_bar)
        val light = applyWidgetSurface(c, v)
        val ink = if (light) 0xFF1B2A26.toInt() else 0xFFFFFFFF.toInt()
        val gold = if (light) 0xFF0B5D4B.toInt() else 0xFFF5C84C.toInt()
        val pillBg = if (light) R.drawable.widget_pill_bg_light else R.drawable.widget_pill_bg

        for (bid in intArrayOf(R.id.w_bar_phone, R.id.w_bar_messages, R.id.w_bar_camera)) {
            v.setInt(bid, "setBackgroundResource", pillBg)
            v.setTextColor(bid, ink)
        }
        for (bid in intArrayOf(R.id.w_bar_adhan, R.id.w_bar_more)) {
            v.setInt(bid, "setBackgroundResource", pillBg)
            v.setTextColor(bid, gold)
        }

        v.setTextViewText(R.id.w_bar_phone, if (ar) "📞 الهاتف" else "📞 Phone")
        v.setTextViewText(R.id.w_bar_messages, if (ar) "💬 الرسائل" else "💬 SMS")
        v.setTextViewText(R.id.w_bar_adhan, if (ar) "🕌 الأذان" else "🕌 Adhan")
        v.setTextViewText(R.id.w_bar_camera, if (ar) "📷 كاميرا" else "📷 Camera")
        v.setTextViewText(R.id.w_bar_more, if (ar) "۞ سهل" else "۞ Sahl")

        v.setOnClickPendingIntent(R.id.w_bar_phone, launchPkgPendingIntent(c, 201, "com.sahl.phone"))
        v.setOnClickPendingIntent(R.id.w_bar_messages, launchPkgPendingIntent(c, 202, "com.sahl.messages"))
        v.setOnClickPendingIntent(R.id.w_bar_adhan, launchPkgPendingIntent(c, 203, "com.sahl.adhan"))
        v.setOnClickPendingIntent(R.id.w_bar_camera, launchPkgPendingIntent(c, 204, "com.sahl.camera"))
        v.setOnClickPendingIntent(R.id.w_bar_more, popupPendingIntent(c, 205, "all_sahl"))
        return v
    }

    /** Widget 4b: Sahl Ambient Glance Pill (4×1) */
    fun buildAmbientPillViews(ctx: Context): RemoteViews {
        val c = Sahl.wrap(ctx)
        val v = RemoteViews(c.packageName, R.layout.widget_ambient_pill)
        val light = applyWidgetSurface(c, v)
        val ink = if (light) 0xFF1B2A26.toInt() else 0xFFFFFFFF.toInt()
        val gold = if (light) 0xFF0B5D4B.toInt() else 0xFFF5C84C.toInt()
        val pillBg = if (light) R.drawable.widget_pill_bg_light else R.drawable.widget_pill_bg

        val ar = isAr(c)
        val showPrayer = opt(c, "w_amb_prayer", true)
        val showDhikr = opt(c, "w_amb_dhikr", true)
        val showHijri = opt(c, "w_amb_hijri", true)

        v.setTextColor(R.id.w_amb_seal, gold)
        v.setViewVisibility(R.id.w_amb_top_row, vis(showPrayer))
        if (showPrayer) {
            bindLivePrayerCountdown(c, v, R.id.w_amb_top, R.id.w_amb_chrono, gold, gold)
        }

        val dhikrs = if (ar) {
            listOf(
                "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
                "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ",
                "اللَّهُ أَكْبَرُ كَبِيرًا",
                "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ",
                "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ"
            )
        } else {
            listOf(
                "SubhanAllahi wa bihamdihi",
                "Alhamdulillahi Rabbil 'Alamin",
                "Allahu Akbar",
                "La ilaha illAllah",
                "Astaghfirullah al-'Azim"
            )
        }
        val offset = Sahl.prefs(c).getInt("widget_dhikr_offset", 0) % dhikrs.size
        v.setTextViewText(R.id.w_amb_dhikr, dhikrs[offset])
        v.setTextColor(R.id.w_amb_dhikr, ink)
        v.setViewVisibility(R.id.w_amb_dhikr, vis(showDhikr))

        val hShort = try {
            val loc = c.resources.configuration.locales[0]
            DateTimeFormatter.ofPattern("d MMM", loc).format(HijrahDate.now())
        } catch (_: Exception) {
            "Sahl"
        }
        v.setTextViewText(R.id.w_amb_hijri, hShort)
        v.setTextColor(R.id.w_amb_hijri, ink)
        v.setInt(R.id.w_amb_hijri, "setBackgroundResource", pillBg)
        v.setViewVisibility(R.id.w_amb_hijri, vis(showHijri))

        val cycleIntent = Intent(c, AmbientPillWidget::class.java).setAction(ACTION_CYCLE_DHIKR)
        val cyclePi = PendingIntent.getBroadcast(
            c, 7100, cycleIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        v.setOnClickPendingIntent(R.id.w_amb_dhikr, cyclePi)
        v.setOnClickPendingIntent(R.id.w_amb_top_row, launchPkgPendingIntent(c, 7101, "com.sahl.adhan"))
        v.setOnClickPendingIntent(R.id.w_amb_seal, popupPendingIntent(c, 7102, "all_sahl"))
        v.setOnClickPendingIntent(R.id.w_amb_hijri, launchPkgPendingIntent(c, 7103, "com.sahl.adhan"))
        return v
    }

    /** Widget 5: BADGELESS 1×1 Sahl Emerald & Gold Icon Widget */
    fun buildThemedIconViews(ctx: Context, appWidgetId: Int): RemoteViews {
        val c = Sahl.wrap(ctx)
        val p = Sahl.prefs(c)

        if (!p.contains("ti_${appWidgetId}_type")) {
            val pending = SahlThemeShortcuts.dequeuePendingIconConfig(c)
            if (pending != null) {
                SahlThemeShortcuts.bindWidgetId(
                    c,
                    appWidgetId,
                    pending.type,
                    pending.pkg,
                    pending.act,
                    pending.label,
                    pending.folderId,
                    pending.showLabel,
                    pending.styleMode,
                    pending.shapeMode,
                    pending.emblem
                )
            }
        }

        val type = p.getString("ti_${appWidgetId}_type", "folder") ?: "folder"
        val pkg = p.getString("ti_${appWidgetId}_pkg", "") ?: ""
        val act = p.getString("ti_${appWidgetId}_act", "") ?: ""
        val label = p.getString("ti_${appWidgetId}_label", "Sahl") ?: "Sahl"
        val folderId = p.getString("ti_${appWidgetId}_folder", "all_sahl") ?: "all_sahl"
        val showLabel = p.getBoolean("ti_${appWidgetId}_show_label", SahlThemeShortcuts.defaultShowLabel(c))
        val styleMode = p.getInt("ti_${appWidgetId}_style_mode", SahlThemeShortcuts.defaultIconStyle(c))
        val shapeMode = p.getInt("ti_${appWidgetId}_shape", SahlThemeShortcuts.defaultIconShape(c))
        val emblem = p.getString("ti_${appWidgetId}_emblem", "۞") ?: "۞"

        val v = RemoteViews(c.packageName, R.layout.widget_themed_icon)
        v.setTextViewText(R.id.w_icon_label, label)
        v.setViewVisibility(R.id.w_icon_label, if (showLabel) View.VISIBLE else View.GONE)

        if (type == "app" && pkg.isNotEmpty()) {
            val appIcon = try { c.packageManager.getApplicationIcon(pkg) } catch (_: Exception) { null }
            val bmp = SahlThemeShortcuts.createSahlSealIconBitmap(appIcon, if (appIcon == null) "۞" else null, styleMode, shapeMode)
            v.setImageViewBitmap(R.id.w_icon_img, bmp)
            val count = BadgeListenerService.countFor(pkg)
            if (count > 0) {
                v.setTextViewText(R.id.w_icon_badge, if (count > 99) "99+" else count.toString())
                v.setViewVisibility(R.id.w_icon_badge, View.VISIBLE)
            } else {
                v.setViewVisibility(R.id.w_icon_badge, View.GONE)
            }
            val launchIntent = if (act.isNotEmpty()) {
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    .setComponent(ComponentName(pkg, act)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } else {
                c.packageManager.getLaunchIntentForPackage(pkg) ?: Intent(c, MainActivity::class.java)
            }
            val pi = PendingIntent.getActivity(
                c, 3000 + appWidgetId, launchIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            v.setOnClickPendingIntent(R.id.w_icon_root, pi)
        } else {
            val resolvedEmblem = IslamicHomeData.folders(c).firstOrNull { it.id == folderId }?.emblem ?: emblem
            val bmp = SahlThemeShortcuts.createSahlSealIconBitmap(null, resolvedEmblem, styleMode, shapeMode)
            v.setImageViewBitmap(R.id.w_icon_img, bmp)
            v.setViewVisibility(R.id.w_icon_badge, View.GONE)
            v.setOnClickPendingIntent(R.id.w_icon_root, popupPendingIntent(c, 4000 + appWidgetId, folderId))
        }
        return v
    }

    /** Widget 6: 5-Prayer Timetable Widget (4×2) */
    fun buildPrayerTimetableViews(ctx: Context): RemoteViews {
        val c = Sahl.wrap(ctx)
        val ar = isAr(c)
        val v = RemoteViews(c.packageName, R.layout.widget_prayer_timetable)
        val light = applyWidgetSurface(c, v)
        val ink = if (light) 0xFF1B2A26.toInt() else 0xFFFFFFFF.toInt()
        val sub = if (light) 0xFF4A5A54.toInt() else 0xCCFFFFFF.toInt()
        val gold = if (light) 0xFF0B5D4B.toInt() else 0xFFF5C84C.toInt()
        val pillBg = if (light) R.drawable.widget_pill_bg_light else R.drawable.widget_pill_bg

        v.setTextViewText(R.id.w_tt_hijri, hijriText(c))
        v.setTextColor(R.id.w_tt_hijri, gold)
        bindLivePrayerCountdown(c, v, R.id.w_tt_next_lbl, R.id.w_tt_chrono, ink, gold)

        val prayers = SahlPrayerData.queryTodayPrayers(c)
        val nextKey = SahlPrayerData.nextPrayer(c)?.key
        val keys = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
        val fallbackNames = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
        val colIds = intArrayOf(R.id.w_tt_col_0, R.id.w_tt_col_1, R.id.w_tt_col_2, R.id.w_tt_col_3, R.id.w_tt_col_4)
        val nameIds = intArrayOf(R.id.w_tt_n0, R.id.w_tt_n1, R.id.w_tt_n2, R.id.w_tt_n3, R.id.w_tt_n4)
        val timeIds = intArrayOf(R.id.w_tt_t0, R.id.w_tt_t1, R.id.w_tt_t2, R.id.w_tt_t3, R.id.w_tt_t4)
        val loc = c.resources.configuration.locales[0]
        val fmt = DateTimeFormatter.ofPattern("HH:mm", loc)

        for (i in 0..4) {
            val k = keys[i]
            val entry = prayers.firstOrNull { it.key == k }
            val isNext = k == nextKey
            val label = IslamicHomeData.localizedPrayerName(entry?.nameRaw ?: fallbackNames[i], ar)
            val timeStr = if (entry != null) {
                Instant.ofEpochMilli(entry.timeMs).atZone(ZoneId.systemDefault()).format(fmt)
            } else "--:--"

            v.setTextViewText(nameIds[i], label)
            v.setTextViewText(timeIds[i], timeStr)
            if (isNext) {
                v.setInt(colIds[i], "setBackgroundResource", pillBg)
                v.setTextColor(nameIds[i], gold)
                v.setTextColor(timeIds[i], gold)
            } else {
                v.setInt(colIds[i], "setBackgroundResource", 0)
                v.setTextColor(nameIds[i], sub)
                v.setTextColor(timeIds[i], ink)
            }
        }

        v.setOnClickPendingIntent(R.id.w_tt_root, launchPkgPendingIntent(c, 82, "com.sahl.adhan"))
        return v
    }

    /** Widget 7: Home Screen Tasbih Widget (2×1) */
    fun buildTasbihViews(ctx: Context): RemoteViews {
        val c = Sahl.wrap(ctx)
        val ar = isAr(c)
        val v = RemoteViews(c.packageName, R.layout.widget_tasbih)
        val light = applyWidgetSurface(c, v)
        val ink = if (light) 0xFF1B2A26.toInt() else 0xFFFFFFFF.toInt()
        val gold = if (light) 0xFF0B5D4B.toInt() else 0xFFF5C84C.toInt()
        val pillBg = if (light) R.drawable.widget_pill_bg_light else R.drawable.widget_pill_bg

        val count = Sahl.prefs(c).getInt("w_tasbih_count", 0).coerceIn(0, 99)
        val phase = (count / 33) % 3
        val stepCount = if (count > 0 && count % 33 == 0) 33 else count % 33
        val phrase = when (phase) {
            0 -> if (ar) "سُبْحَانَ اللَّهِ" else "SubhanAllah"
            1 -> if (ar) "الْحَمْدُ لِلَّهِ" else "Alhamdulillah"
            else -> if (ar) "اللَّهُ أَكْبَرُ" else "Allahu Akbar"
        }

        v.setTextViewText(R.id.w_tasbih_phrase, phrase)
        v.setTextColor(R.id.w_tasbih_phrase, gold)
        v.setTextViewText(R.id.w_tasbih_count, "$stepCount / 33  ($count)")
        v.setTextColor(R.id.w_tasbih_count, ink)
        v.setInt(R.id.w_tasbih_reset, "setBackgroundResource", pillBg)
        v.setTextColor(R.id.w_tasbih_reset, gold)

        val incIntent = Intent(c, TasbihWidget::class.java).setAction(ACTION_TASBIH_INC)
        val incPi = PendingIntent.getBroadcast(c, 7201, incIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val rstIntent = Intent(c, TasbihWidget::class.java).setAction(ACTION_TASBIH_RESET)
        val rstPi = PendingIntent.getBroadcast(c, 7202, rstIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        v.setOnClickPendingIntent(R.id.w_tasbih_tap, incPi)
        v.setOnClickPendingIntent(R.id.w_tasbih_reset, rstPi)
        return v
    }

    private fun isInstalled(c: Context, pkg: String): Boolean = try {
        c.packageManager.getApplicationInfo(pkg, 0)
        true
    } catch (_: Exception) {
        false
    }

    fun updatePrayerWidgets(ctx: Context) {
        val m = AppWidgetManager.getInstance(ctx)
        m.getAppWidgetIds(ComponentName(ctx, ClockWidget::class.java))
            .forEach { m.updateAppWidget(it, buildClockViews(ctx)) }
        m.getAppWidgetIds(ComponentName(ctx, UnionHubWidget::class.java))
            .forEach { m.updateAppWidget(it, buildUnionHubViews(ctx)) }
        m.getAppWidgetIds(ComponentName(ctx, AmbientPillWidget::class.java))
            .forEach { m.updateAppWidget(it, buildAmbientPillViews(ctx)) }
        m.getAppWidgetIds(ComponentName(ctx, PrayerTimetableWidget::class.java))
            .forEach { m.updateAppWidget(it, buildPrayerTimetableViews(ctx)) }
        SahlPrayerData.scheduleNextPrayerTick(ctx)
    }

    fun updateThemedIconsOnly(ctx: Context) {
        val m = AppWidgetManager.getInstance(ctx)
        m.getAppWidgetIds(ComponentName(ctx, ThemedIconWidget::class.java))
            .forEach { m.updateAppWidget(it, buildThemedIconViews(ctx, it)) }
    }

    fun updateThemedIconsForPackages(ctx: Context, pkgs: Set<String>) {
        if (pkgs.isEmpty()) return
        val m = AppWidgetManager.getInstance(ctx)
        val p = Sahl.prefs(ctx)
        val ids = m.getAppWidgetIds(ComponentName(ctx, ThemedIconWidget::class.java))
        for (id in ids) {
            val type = p.getString("ti_${id}_type", "folder")
            val boundPkg = p.getString("ti_${id}_pkg", "") ?: ""
            if (type == "app" && boundPkg in pkgs) {
                m.updateAppWidget(id, buildThemedIconViews(ctx, id))
            }
        }
    }

    fun updateAll(ctx: Context) {
        val m = AppWidgetManager.getInstance(ctx)
        m.getAppWidgetIds(ComponentName(ctx, AnalogClockWidget::class.java))
            .forEach { m.updateAppWidget(it, buildAnalogClockViews(ctx)) }
        m.getAppWidgetIds(ComponentName(ctx, ClockWidget::class.java))
            .forEach { m.updateAppWidget(it, buildClockViews(ctx)) }
        m.getAppWidgetIds(ComponentName(ctx, SanctuaryWidget::class.java))
            .forEach { m.updateAppWidget(it, buildSanctuaryViews(ctx)) }
        m.getAppWidgetIds(ComponentName(ctx, UnionHubWidget::class.java))
            .forEach { m.updateAppWidget(it, buildUnionHubViews(ctx)) }
        m.getAppWidgetIds(ComponentName(ctx, SahlBarWidget::class.java))
            .forEach { m.updateAppWidget(it, buildSahlBarViews(ctx)) }
        m.getAppWidgetIds(ComponentName(ctx, AmbientPillWidget::class.java))
            .forEach { m.updateAppWidget(it, buildAmbientPillViews(ctx)) }
        m.getAppWidgetIds(ComponentName(ctx, PrayerTimetableWidget::class.java))
            .forEach { m.updateAppWidget(it, buildPrayerTimetableViews(ctx)) }
        m.getAppWidgetIds(ComponentName(ctx, TasbihWidget::class.java))
            .forEach { m.updateAppWidget(it, buildTasbihViews(ctx)) }
        m.getAppWidgetIds(ComponentName(ctx, ThemedIconWidget::class.java))
            .forEach { m.updateAppWidget(it, buildThemedIconViews(ctx, it)) }
        SahlPrayerData.scheduleNextPrayerTick(ctx)
    }
}

class PrayerTickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        SahlPrayerData.queryTodayPrayers(context, forceRefresh = true)
        SahlWidgets.updatePrayerWidgets(context)
    }
}

class AnalogClockWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, SahlWidgets.buildAnalogClockViews(context)) }
    }
}

class ClockWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, SahlWidgets.buildClockViews(context)) }
        SahlPrayerData.scheduleNextPrayerTick(context)
    }
}

class SanctuaryWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, SahlWidgets.buildSanctuaryViews(context)) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == SahlWidgets.ACTION_CYCLE_AYAH) {
            val p = Sahl.prefs(context)
            p.edit().putInt("widget_ayah_offset", (p.getInt("widget_ayah_offset", 0) + 1) % IslamicHomeData.ayahs.size).apply()
            val m = AppWidgetManager.getInstance(context)
            m.getAppWidgetIds(ComponentName(context, SanctuaryWidget::class.java))
                .forEach { m.updateAppWidget(it, SahlWidgets.buildSanctuaryViews(context)) }
        }
    }
}

class UnionHubWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, SahlWidgets.buildUnionHubViews(context)) }
        SahlPrayerData.scheduleNextPrayerTick(context)
    }
}

class SahlBarWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, SahlWidgets.buildSahlBarViews(context)) }
    }
}

class AmbientPillWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, SahlWidgets.buildAmbientPillViews(context)) }
        SahlPrayerData.scheduleNextPrayerTick(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == SahlWidgets.ACTION_CYCLE_DHIKR) {
            val p = Sahl.prefs(context)
            p.edit().putInt("widget_dhikr_offset", (p.getInt("widget_dhikr_offset", 0) + 1) % 5).apply()
            val m = AppWidgetManager.getInstance(context)
            m.getAppWidgetIds(ComponentName(context, AmbientPillWidget::class.java))
                .forEach { m.updateAppWidget(it, SahlWidgets.buildAmbientPillViews(context)) }
        }
    }
}

class PrayerTimetableWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, SahlWidgets.buildPrayerTimetableViews(context)) }
        SahlPrayerData.scheduleNextPrayerTick(context)
    }
}

class TasbihWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, SahlWidgets.buildTasbihViews(context)) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val p = Sahl.prefs(context)
        when (intent.action) {
            SahlWidgets.ACTION_TASBIH_INC -> {
                val next = (p.getInt("w_tasbih_count", 0) + 1) % 100
                p.edit().putInt("w_tasbih_count", next).apply()
                refreshTasbih(context)
            }
            SahlWidgets.ACTION_TASBIH_RESET -> {
                p.edit().putInt("w_tasbih_count", 0).apply()
                refreshTasbih(context)
            }
        }
    }

    private fun refreshTasbih(c: Context) {
        val m = AppWidgetManager.getInstance(c)
        m.getAppWidgetIds(ComponentName(c, TasbihWidget::class.java))
            .forEach { m.updateAppWidget(it, SahlWidgets.buildTasbihViews(c)) }
    }
}

class ThemedIconWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, SahlWidgets.buildThemedIconViews(context, it)) }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { SahlThemeShortcuts.unbindWidgetId(context, it) }
    }
}

class ThemedIconConfigureActivity : SahlActivity() {
    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private val allApps = ArrayList<MainActivity.AppItem>()
    private lateinit var appsGrid: GridLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val pending = SahlThemeShortcuts.dequeuePendingIconConfig(this)
        if (pending != null) {
            completeConfig(
                pending.type, pending.pkg, pending.act, pending.label,
                pending.folderId, pending.showLabel, pending.styleMode, pending.shapeMode, pending.emblem
            )
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(col(R.color.bg))
        }
        root.addView(header(getString(R.string.sec_icon_styler), true))
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(16), px(8), px(16), px(28))
        }

        val ar = resources.configuration.locales[0].language == "ar"
        val curShowLbl = SahlThemeShortcuts.defaultShowLabel(this)
        val curStyle = SahlThemeShortcuts.defaultIconStyle(this)
        val curShape = SahlThemeShortcuts.defaultIconShape(this)

        val foldersCard = card()
        val allFolderTitle = if (ar) "تطبيقات سهل" else "Sahl Apps"
        foldersCard.addView(text("۞  $allFolderTitle", 16f, col(R.color.emerald), true).apply {
            setPadding(px(8), px(10), px(8), px(10))
            setOnClickListener {
                completeConfig("folder", "", "", allFolderTitle, "all_sahl", curShowLbl, curStyle, curShape, "۞")
            }
        }.press(12f))

        for (f in IslamicHomeData.folders(this)) {
            val fTitle = if (ar) f.nameAr else f.nameEn
            foldersCard.addView(text(fTitle, 15f, col(R.color.text), true).apply {
                setCompoundDrawablesRelativeWithIntrinsicBounds(SahlFolderIcons.drawable(f.emblem), 0, 0, 0)
                compoundDrawablePadding = px(8)
                compoundDrawableTintList = android.content.res.ColorStateList.valueOf(col(R.color.emerald))
                setPadding(px(8), px(10), px(8), px(10))
                setOnClickListener {
                    completeConfig("folder", "", "", fTitle, f.id, curShowLbl, curStyle, curShape, f.emblem)
                }
            }.press(12f))
        }
        col.addView(foldersCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(12) })

        val (sBox, _) = searchBox(getString(R.string.search_apps)) { q ->
            renderApps(q)
        }
        col.addView(sBox, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) })

        appsGrid = GridLayout(this).apply { columnCount = 4 }
        col.addView(appsGrid, LinearLayout.LayoutParams(-1, -2))
        root.addView(ScrollView(this).apply { addView(col) }, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)

        Thread {
            val pm = packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val apps = pm.queryIntentActivities(mainIntent, 0).mapNotNull { ri ->
                val ai = ri.activityInfo ?: return@mapNotNull null
                if (ai.packageName == packageName) return@mapNotNull null
                val lbl = ri.loadLabel(pm).toString()
                MainActivity.AppItem(lbl, Norm.text(lbl), ai.packageName, ai.name, ri.loadIcon(pm))
            }.sortedBy { it.normKey }
            runOnUiThread {
                allApps.clear()
                allApps.addAll(apps)
                renderApps("")
            }
        }.start()
    }

    private fun renderApps(q: String) {
        appsGrid.removeAllViews()
        val nq = Norm.text(q.trim())
        val shown = if (nq.isEmpty()) allApps else allApps.filter {
            it.normKey.contains(nq) || it.pkg.contains(nq)
        }
        val cellW = (resources.displayMetrics.widthPixels - px(48)) / 4
        val curStyle = SahlThemeShortcuts.defaultIconStyle(this)
        val curShape = SahlThemeShortcuts.defaultIconShape(this)
        val curShowLbl = SahlThemeShortcuts.defaultShowLabel(this)
        for (app in shown) {
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(px(4), px(8), px(4), px(8))
                layoutParams = GridLayout.LayoutParams().apply { width = cellW }
                val bmp = SahlThemeShortcuts.createSahlSealIconBitmap(app.icon, null, curStyle, curShape)
                addView(ImageView(this@ThemedIconConfigureActivity).apply {
                    setImageBitmap(bmp)
                }, LinearLayout.LayoutParams(px(54), px(54)))
                if (curShowLbl) {
                    addView(text(app.label, 11f, col(R.color.text), true).apply {
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                        gravity = Gravity.CENTER
                        setPadding(0, px(4), 0, 0)
                    })
                }
                setOnClickListener {
                    completeConfig("app", app.pkg, app.activity, app.label, "", curShowLbl, curStyle, curShape, "۞")
                }
            }.press(12f)
            appsGrid.addView(item)
        }
    }

    private fun completeConfig(
        type: String,
        pkg: String,
        act: String,
        label: String,
        folderId: String,
        showLabel: Boolean,
        styleMode: Int,
        shapeMode: Int,
        emblem: String
    ) {
        SahlThemeShortcuts.bindWidgetId(this, appWidgetId, type, pkg, act, label, folderId, showLabel, styleMode, shapeMode, emblem)
        val awm = AppWidgetManager.getInstance(this)
        awm.updateAppWidget(appWidgetId, SahlWidgets.buildThemedIconViews(this, appWidgetId))
        val res = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(RESULT_OK, res)
        finish()
    }
}

class SahlPopupActivity : SahlActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val folderId = intent.getStringExtra("folder") ?: "all_sahl"
        val ar = resources.configuration.locales[0].language == "ar"
        val folder = IslamicHomeData.folders(this).firstOrNull { it.id == folderId }
        if (folder == null) {
            showUnion()
            return
        }
        val titleStr = if (ar) folder.nameAr else folder.nameEn
        val targetPkgs = folder.packages

        val outer = FrameLayout(this).apply {
            setBackgroundColor(0x88000000.toInt())
            setOnClickListener { finish() }
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = round(if (night) 0xF212241F.toInt() else 0xF5F7F5EE.toInt(), 26f, 0xFFD4AF37.toInt())
            setPadding(px(18), px(16), px(18), px(18))
            isClickable = true
        }

        val hdr = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(4), 0, px(4), px(12))
        }
        hdr.addView(icon(SahlFolderIcons.drawable(folder.emblem), col(R.color.emerald), 24), LinearLayout.LayoutParams(px(24), px(24)).apply { marginEnd = px(8) })
        hdr.addView(text(titleStr, 18f, col(R.color.emerald), true), LinearLayout.LayoutParams(0, -2, 1f))
        hdr.addView(iconButton(R.drawable.ic_close, 0, col(R.color.sub), 34, 18) { finish() })
        card.addView(hdr)

        val grid = GridLayout(this).apply { columnCount = 4 }
        val pm = packageManager
        val cellW = (resources.displayMetrics.widthPixels - px(88)) / 4
        for (pkg in targetPkgs.distinct()) {
            val info = try { pm.getApplicationInfo(pkg, 0) } catch (_: Exception) { null } ?: continue
            val icon = pm.getApplicationIcon(info)
            val label = pm.getApplicationLabel(info).toString().removePrefix("Sahl ").removePrefix("سهل ")
            val badgeCount = BadgeListenerService.countFor(pkg)

            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(px(4), px(8), px(4), px(8))
                layoutParams = GridLayout.LayoutParams().apply { width = cellW }

                val iconFrame = FrameLayout(this@SahlPopupActivity).apply {
                    addView(ImageView(this@SahlPopupActivity).apply {
                        setImageDrawable(icon)
                    }, FrameLayout.LayoutParams(px(52), px(52), Gravity.CENTER))
                    if (badgeCount > 0) {
                        addView(TextView(this@SahlPopupActivity).apply {
                            text = if (badgeCount > 99) "99+" else badgeCount.toString()
                            textSize = 10f
                            setTextColor(0xFF072A22.toInt())
                            typeface = android.graphics.Typeface.create(font, android.graphics.Typeface.BOLD)
                            gravity = Gravity.CENTER
                            minWidth = px(18)
                            setPadding(px(4), 0, px(4), 0)
                            background = GradientDrawable().apply {
                                setColor(0xFFF5C84C.toInt())
                                cornerRadius = 9f * dp
                                setStroke(px(1), 0xFF072A22.toInt())
                            }
                        }, FrameLayout.LayoutParams(-2, px(18), Gravity.TOP or Gravity.END))
                    }
                }
                addView(iconFrame, LinearLayout.LayoutParams(px(58), px(54)))

                addView(text(label, 11.5f, col(R.color.text), true).apply {
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    gravity = Gravity.CENTER
                    setPadding(0, px(4), 0, 0)
                })
                setOnClickListener {
                    finish()
                    try { pm.getLaunchIntentForPackage(pkg)?.let { startActivity(it) } } catch (_: Exception) {}
                }
            }.press(14f)
            grid.addView(item)
        }
        card.addView(grid)

        outer.addView(card, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER
        ).apply {
            setMargins(px(20), px(20), px(20), px(20))
        })

        setContentView(outer)
    }

    private fun showUnion() {
        val union = SahlUnionCard(this, BadgeListenerService::countFor) { finish() }
        if (union.visibility == View.GONE) {
            toast(ThemeR.string.sahl_union_empty)
            finish()
            return
        }
        val backdrop = FrameLayout(this).apply {
            setBackgroundColor(0x88000000.toInt())
            setOnClickListener { finish() }
            union.isClickable = true
            addView(union, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER).apply {
                setMargins(px(20), px(20), px(20), px(20))
            })
        }
        setContentView(backdrop)
    }
}
