package com.sahl.home

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Drawable
import android.media.RingtoneManager
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.sahl.theme.SahlUnionCard

/**
 * Sahl Theme, Widgets & 4K Wallpaper Studio v2:
 *  0. One-Tap Sahl Theme Presets
 *  1. Sahl 4K Procedural Wallpaper Engine + Studio Customizer + Live Prayer Sky Wallpaper
 *  2. Sahl Islamic Home Screen Widgets + Style/Glass Opacity + 5-Prayer Timetable + Tasbih + 60+ Sanctuary Browser
 *  3. Sahl Floating Folders + Custom Folder Builder (Emblems, Reorder, App Picker)
 *  4. Sahl Emerald & Gold Icon Styler Pro (Shapes, Styles, Batch Refresh)
 *  5. Sahl System Sound Pack & Ringtone Manager
 *  6. Sahl HeliBoard Keyboard Theme & Shortcuts
 *  7. Full Theme & Folders JSON Backup/Restore
 */
class MainActivity : SahlActivity() {
    data class AppItem(val label: String, val normKey: String, val pkg: String, val activity: String, val icon: Drawable)

    private data class ThemePreset(
        val id: String,
        val titleAr: String,
        val titleEn: String,
        val subAr: String,
        val subEn: String,
        val homeStyle: String,
        val lockStyle: String,
        val palette: String,
        val widgetTheme: String,
        val glassAlpha: Int,
        val iconStyle: Int,
        val swatchColor: Int
    )

    companion object {
        private const val REQ_EXPORT_BACKUP = 9101
        private const val REQ_IMPORT_BACKUP = 9102
    }

    private var selectedStyle = WallpaperEngine.STYLE_GIRIH
    private lateinit var previewView: WallpaperPreviewView
    private val styleCards = HashMap<String, LinearLayout>()
    private lateinit var stylerGrid: GridLayout
    private lateinit var showAllAppsBtn: TextView
    private var showAllAppsExpanded = false
    private lateinit var foldersCard: LinearLayout
    private lateinit var updateBar: TextView
    private lateinit var whisperStrip: LinearLayout
    private lateinit var whisperText: TextView
    private var prayerStateReceiver: android.content.BroadcastReceiver? = null
    private val whisperHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val whisperRefreshTask = object : Runnable {
        override fun run() {
            refreshWhisperStrip()
            whisperHandler.postDelayed(this, 60_000L)
        }
    }
    private var currentSearchQuery = ""
    private val installedApps = ArrayList<AppItem>()
    private val iconStyleButtons = HashMap<Int, TextView>()
    private val iconShapeButtons = HashMap<Int, TextView>()
    private val soundPlayButtons = HashMap<String, TextView>()
    private val soundChips = ArrayList<Triple<String, Int, TextView>>()
    private var restoreBox: LinearLayout? = null
    private val restoreChips = ArrayList<Pair<Int, TextView>>()
    private var pendingSoundAction: (() -> Unit)? = null

    private val presets = listOf(
        ThemePreset(
            "emerald_night", "ليلة الزمرد", "Emerald Night", "زمردي عميق · ودجات داكنة", "Deep emerald · Dark glass",
            WallpaperEngine.STYLE_GIRIH, WallpaperEngine.STYLE_MIHRAB_LOCK, WallpaperEngine.PALETTE_EMERALD,
            "dark", 92, SahlThemeShortcuts.ICON_STYLE_FILL, 0xFF0B5D4B.toInt()
        ),
        ThemePreset(
            "doha_dusk", "غسق الدوحة", "Doha Dusk", "كثبان وهلال · أيقونات ذهبية", "Dunes & crescent · Gold tint",
            WallpaperEngine.STYLE_DUSK, WallpaperEngine.STYLE_NOOR_LOCK, WallpaperEngine.PALETTE_EMERALD,
            "dark", 88, SahlThemeShortcuts.ICON_STYLE_GOLD_TINT, 0xFF15493D.toInt()
        ),
        ThemePreset(
            "daylight_cream", "محراب النهار", "Daylight Cream", "عاجي دافئ · ودجات فاتحة", "Warm parchment · Light glass",
            WallpaperEngine.STYLE_CREAM, WallpaperEngine.STYLE_CREAM, WallpaperEngine.PALETTE_EMERALD,
            "light", 94, SahlThemeShortcuts.ICON_STYLE_SEAL, 0xFFE4EEE9.toInt()
        ),
        ThemePreset(
            "ramadan_noor", "نور رمضان", "Ramadan Noor", "قمر الهجرة · ختم زمردي", "Lunar sky · Emerald seal",
            WallpaperEngine.STYLE_NOOR_LOCK, WallpaperEngine.STYLE_NOOR_LOCK, WallpaperEngine.PALETTE_SAPPHIRE,
            "dark", 85, SahlThemeShortcuts.ICON_STYLE_GOLD_TINT, 0xFF0B1F42.toInt()
        ),
        ThemePreset(
            "amoled_minimal", "AMOLED بسيط", "AMOLED Minimal", "أسود نقي · ذهب صافي", "Pure black · Crisp gold",
            WallpaperEngine.STYLE_GIRIH, WallpaperEngine.STYLE_MIHRAB_LOCK, WallpaperEngine.PALETTE_AMOLED,
            "dark", 78, SahlThemeShortcuts.ICON_STYLE_GOLD_TINT, 0xFF000000.toInt()
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedStyle = WallpaperEngine.currentStyle(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(col(R.color.bg))
        }

        root.addView(
            header(
                "۞  " + getString(R.string.app_name),
                false,
                listOf(R.drawable.ic_tune to { showSettingsSheet() })
            )
        )

        whisperText = text("", 12.5f, col(R.color.whisper_text), true).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER_VERTICAL
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        }
        whisperStrip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = round(col(R.color.whisper_bg), 14f, col(R.color.whisper_stroke))
            setPaddingRelative(px(12), px(8), px(12), px(8))
            minimumHeight = px(36)
            visibility = View.GONE
            addView(View(this@MainActivity).apply {
                background = oval(col(R.color.whisper_accent))
            }, LinearLayout.LayoutParams(px(6), px(6)).apply { marginEnd = px(8) })
            addView(whisperText, LinearLayout.LayoutParams(0, -2, 1f))
            setOnClickListener { SahlPrayerStateClient.openTargetApp(this@MainActivity) }
        }.press(14f)
        root.addView(whisperStrip, LinearLayout.LayoutParams(-1, -2).apply {
            marginStart = px(16)
            marginEnd = px(16)
            topMargin = px(2)
            bottomMargin = px(6)
        })
        refreshWhisperStrip()

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(16), px(4), px(16), px(36))
        }

        col.addView(text(getString(R.string.tagline), 14f, col(R.color.sub)).apply {
            setPadding(px(4), 0, px(4), px(12))
        })

        updateBar = text("", 13f, col(R.color.legacy_on_selected), true).apply {
            visibility = View.GONE
            background = round(col(R.color.legacy_selected), 14f)
            setPadding(px(14), px(10), px(14), px(10))
            gravity = Gravity.CENTER
        }
        col.addView(updateBar, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(12) })

        val ar = resources.configuration.locales[0].language == "ar"

        // ────────────────── SECTION 0: ONE-TAP SAHL THEME PRESETS ──────────────────
        col.addView(sectionHeader(getString(R.string.sec_presets), getString(R.string.sec_presets_sub)))
        col.addView(buildPresetsStrip(ar), LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(18) })

        // ────────────────── SECTION 1: 4K WALLPAPER STUDIO & LIVE PRAYER SKY ──────────────────
        col.addView(sectionHeader(getString(R.string.wallpapers_title), getString(R.string.wallpapers_sub)))

        val previewFrame = FrameLayout(this).apply {
            background = round(col(R.color.card), 24f, col(R.color.gold))
            setPadding(px(4), px(4), px(4), px(4))
            clipToOutline = true
        }
        previewView = WallpaperPreviewView(this).apply {
            style = selectedStyle
            showLockClock = selectedStyle == WallpaperEngine.STYLE_MIHRAB_LOCK || selectedStyle == WallpaperEngine.STYLE_NOOR_LOCK
        }
        previewFrame.addView(previewView, FrameLayout.LayoutParams(-1, px(240)))
        col.addView(previewFrame, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(8) })

        val lockPreviewChip = text("", 12f, col(R.color.text), true).apply {
            gravity = Gravity.CENTER
            setPadding(px(12), px(7), px(12), px(7))
        }.press(12f)
        fun refreshLockChip() {
            val on = previewView.showLockClock
            lockPreviewChip.text = (if (on) "✓  " else "👁  ") + getString(R.string.wp_lock_preview)
            lockPreviewChip.setTextColor(if (on) col(R.color.legacy_on_selected) else col(R.color.text))
            lockPreviewChip.background = round(
                if (on) col(R.color.legacy_selected) else col(R.color.tonal),
                12f,
                if (on) col(R.color.gold) else col(R.color.line)
            )
        }
        refreshLockChip()
        lockPreviewChip.setOnClickListener {
            previewView.showLockClock = !previewView.showLockClock
            previewView.invalidate()
            refreshLockChip()
        }
        col.addView(lockPreviewChip, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) })

        // Studio Customizer Card
        col.addView(buildWallpaperCustomizerCard(ar), LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) })

        val wpGrid = GridLayout(this).apply { columnCount = 2 }
        val wpCellW = (resources.displayMetrics.widthPixels - px(44)) / 2
        for (st in WallpaperEngine.styles) {
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                minimumHeight = px(48)
                setPadding(px(12), px(10), px(12), px(10))
                layoutParams = GridLayout.LayoutParams().apply {
                    width = wpCellW
                    setMargins(px(3), px(3), px(3), px(3))
                }
                setOnClickListener {
                    selectedStyle = st.id
                    previewView.style = st.id
                    if (st.id == WallpaperEngine.STYLE_MIHRAB_LOCK || st.id == WallpaperEngine.STYLE_NOOR_LOCK) {
                        previewView.showLockClock = true
                        refreshLockChip()
                    }
                    previewView.invalidate()
                    updateWallpaperSelectionBorders()
                }
            }.press(16f)
            item.addView(text(getString(st.titleRes), 15f, col(R.color.text), true))
            item.addView(text(getString(st.descRes), 11.5f, col(R.color.sub)).apply {
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setPadding(0, px(2), 0, 0)
            })
            styleCards[st.id] = item
            wpGrid.addView(item)
        }
        updateWallpaperSelectionBorders()
        col.addView(wpGrid, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) })

        val wpActionsCard = card()
        val r1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        r1.addView(pillButton(getString(R.string.apply_home), true) {
            applyWallpaperNow(WallpaperManager.FLAG_SYSTEM)
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(5) })
        r1.addView(pillButton(getString(R.string.apply_lock), false) {
            applyWallpaperNow(WallpaperManager.FLAG_LOCK)
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = px(5) })
        wpActionsCard.addView(r1)

        val r2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, px(8), 0, px(8))
        }
        r2.addView(pillButton(getString(R.string.apply_both), true) {
            applyWallpaperNow(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(5) })
        r2.addView(pillButton(getString(R.string.save_4k), false) {
            save4KNow()
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = px(5) })
        wpActionsCard.addView(r2)

        wpActionsCard.addView(pillButton("🌙  " + getString(R.string.enable_live_wp), false) {
            try {
                startActivity(
                    Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
                        WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                        ComponentName(this, SahlLiveWallpaperService::class.java)
                    )
                )
            } catch (_: Exception) {
                try { startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) } catch (_: Exception) {}
            }
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(8) })
        wpActionsCard.addView(pillButton(getString(R.string.wa_save_both), false) {
            Thread {
                val ok1 = WallpaperEngine.save4KToGallery(this, WallpaperEngine.STYLE_WA_DARK)
                val ok2 = WallpaperEngine.save4KToGallery(this, WallpaperEngine.STYLE_WA_LIGHT)
                runOnUiThread {
                    Toast.makeText(this, if (ok1 || ok2) R.string.wa_saved else R.string.sound_failed, Toast.LENGTH_LONG).show()
                }
            }.start()
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(8) })
        wpActionsCard.addView(text(getString(R.string.wa_bubble_tip), 11.5f, col(R.color.sub)))
        col.addView(wpActionsCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(18) })

        // ────────────────── SECTION 2: SAHL ISLAMIC HOME SCREEN WIDGETS ──────────────────
        col.addView(sectionHeader(getString(R.string.sec_widgets), getString(R.string.sec_widgets_sub)))
        col.addView(buildWidgetStyleCard(), LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) })

        // Widget 0: Sahl Analog Clock (2x2)
        col.addView(
            buildWidgetGalleryCard(
                "🕰️  " + getString(R.string.w_aclock_title),
                getString(R.string.w_aclock_desc),
                AnalogClockWidget::class.java,
                listOf(
                    Triple("w_aclock_digital", getString(R.string.opt_clock) + " (24h)", true),
                    Triple("w_aclock_hijri", getString(R.string.opt_hijri), true)
                )
            ),
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) }
        )

        // Widget 1: Sahl Islamic Clock (4x2)
        col.addView(
            buildWidgetGalleryCard(
                "🕰️  " + getString(R.string.w_clock_title),
                getString(R.string.w_clock_desc),
                ClockWidget::class.java,
                listOf(
                    Triple("w_clock_hijri", getString(R.string.opt_hijri), true),
                    Triple("w_clock_greg", getString(R.string.opt_greg), true),
                    Triple("w_clock_prayer", getString(R.string.opt_prayer), true)
                )
            ),
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) }
        )

        // Widget 6 (New): 5-Prayer Timetable (4x2)
        col.addView(
            buildWidgetGalleryCard(
                "🗓️  " + getString(R.string.w_timetable_title),
                getString(R.string.w_timetable_desc),
                PrayerTimetableWidget::class.java,
                emptyList()
            ),
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) }
        )

        // Widget 7 (New): Home Screen Tasbih (2x1)
        col.addView(
            buildWidgetGalleryCard(
                "📿  " + getString(R.string.w_tasbih_title),
                getString(R.string.w_tasbih_desc),
                TasbihWidget::class.java,
                emptyList()
            ),
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) }
        )

        // Widget 2: Sahl Islamic Sanctuary (4x2) + Browse 60+ Library
        col.addView(
            buildWidgetGalleryCard(
                "۞  " + getString(R.string.w_sanctuary_title),
                getString(R.string.w_sanctuary_desc),
                SanctuaryWidget::class.java,
                listOf(
                    Triple("w_sanc_hijri", getString(R.string.opt_hijri), true),
                    Triple("w_sanc_ref", getString(R.string.opt_ref), true),
                    Triple("w_sanc_trans", getString(R.string.opt_trans), !ar),
                    Triple("w_sanc_dhikr", getString(R.string.opt_dhikr), true)
                ),
                extraAction = getString(R.string.browse_sanctuary) to { showSanctuaryBrowserDialog(ar) }
            ),
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) }
        )

        // Widget 3: Sahl Union Hub (4x2)
        col.addView(
            buildWidgetGalleryCard(
                "🕌  " + getString(R.string.w_hub_title),
                getString(R.string.w_hub_desc),
                UnionHubWidget::class.java,
                listOf(
                    Triple("w_hub_clock", getString(R.string.opt_clock), true),
                    Triple("w_hub_hijri", getString(R.string.opt_hijri), true),
                    Triple("w_hub_prayer", getString(R.string.opt_prayer), true),
                    Triple("w_hub_buttons", getString(R.string.opt_buttons), true)
                )
            ),
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) }
        )

        // Widget 4: Sahl Apps Dock Bar (4x1)
        col.addView(
            buildWidgetGalleryCard(
                "📞  " + getString(R.string.w_bar_title),
                getString(R.string.w_bar_desc),
                SahlBarWidget::class.java,
                emptyList()
            ),
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) }
        )

        // Widget 4b: Sahl Ambient Glance Pill (Home & Lock Screen 4x1)
        col.addView(
            buildWidgetGalleryCard(
                "🌙  " + getString(R.string.w_amb_title),
                getString(R.string.w_amb_desc),
                AmbientPillWidget::class.java,
                listOf(
                    Triple("w_amb_prayer", getString(R.string.opt_prayer), true),
                    Triple("w_amb_dhikr", getString(R.string.opt_dhikr), true),
                    Triple("w_amb_hijri", getString(R.string.opt_hijri), true)
                )
            ),
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(18) }
        )

        // ────────────────── SECTION 3: SAHL FLOATING FOLDERS & CUSTOM BUILDER ──────────────────
        col.addView(sectionHeader(getString(R.string.sec_folders), getString(R.string.sec_folders_sub)))
        foldersCard = card()
        rebuildFoldersCard()
        col.addView(foldersCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(18) })

        // ────────────────── SECTION 5: SAHL SYSTEM SOUND PACK & RINGTONE MANAGER ──────────────────
        col.addView(sectionHeader(getString(R.string.sec_sounds), getString(R.string.sec_sounds_sub)))
        col.addView(buildSoundsSection(), LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(18) })

        // ────────────────── SECTION 6: SAHL HELIBOARD KEYBOARD THEME & SHORTCUTS ──────────────────
        col.addView(sectionHeader(getString(R.string.sec_heliboard), getString(R.string.sec_heliboard_sub)))
        col.addView(buildHeliBoardSection(), LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(18) })

        // ────────────────── SECTION 4: SAHL EMERALD & GOLD ICON STYLER PRO ──────────────────
        col.addView(sectionHeader(getString(R.string.sec_icon_styler), getString(R.string.sec_icon_styler_sub)))
        val stylerCard = card()

        val labelToggleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(4), px(2), px(4), px(10))
        }
        val labelToggle = sahlToggle(getString(R.string.icon_label_toggle), SahlThemeShortcuts.defaultShowLabel(this)) { checked ->
            SahlThemeShortcuts.setDefaultShowLabel(this, checked)
            SahlThemeShortcuts.refreshAllPinnedIcons(this)
            renderStylerApps(currentSearchQuery)
        }
        labelToggleRow.addView(labelToggle, LinearLayout.LayoutParams(-1, -2))
        stylerCard.addView(labelToggleRow)

        val dockableRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(4), 0, px(4), px(10))
        }
        val dockableToggle = sahlToggle(getString(R.string.icon_dockable_toggle), SahlThemeShortcuts.defaultDockableMode(this)) { checked ->
            SahlThemeShortcuts.setDefaultDockableMode(this, checked)
        }
        dockableRow.addView(dockableToggle, LinearLayout.LayoutParams(-1, -2))
        stylerCard.addView(dockableRow)

        val badgeBtn = pillButton(
            if (BadgeListenerService.isEnabled(this)) getString(R.string.badges_enabled) else getString(R.string.enable_badges),
            !BadgeListenerService.isEnabled(this)
        ) {
            try {
                startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            } catch (_: Exception) {}
        }
        stylerCard.addView(badgeBtn, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) })

        // 3 Icon Border Styles
        val styleModesRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, px(8))
        }
        val modeOptions = listOf(
            SahlThemeShortcuts.ICON_STYLE_FILL to getString(R.string.style_fill),
            SahlThemeShortcuts.ICON_STYLE_GOLD_TINT to getString(R.string.style_tint),
            SahlThemeShortcuts.ICON_STYLE_SEAL to getString(R.string.style_seal)
        )
        for ((modeId, modeTitle) in modeOptions) {
            val btn = text(modeTitle, 11.5f, col(R.color.text), true).apply {
                gravity = Gravity.CENTER
                setPadding(px(8), px(8), px(8), px(8))
                setOnClickListener {
                    SahlThemeShortcuts.setDefaultIconStyle(this@MainActivity, modeId)
                    SahlThemeShortcuts.refreshAllPinnedIcons(this@MainActivity)
                    updateIconStyleButtons()
                    renderStylerApps(currentSearchQuery)
                }
            }.press(12f)
            iconStyleButtons[modeId] = btn
            styleModesRow.addView(btn, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(4) })
        }
        updateIconStyleButtons()
        stylerCard.addView(styleModesRow)

        // 3 Icon Shapes (Squircle / Circle / Rounded)
        val shapeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, px(10))
        }
        val shapeOptions = listOf(
            SahlThemeShortcuts.ICON_SHAPE_SQUIRCLE to getString(R.string.shape_squircle),
            SahlThemeShortcuts.ICON_SHAPE_CIRCLE to getString(R.string.shape_circle),
            SahlThemeShortcuts.ICON_SHAPE_ROUNDED to getString(R.string.shape_rounded)
        )
        for ((shapeId, shapeTitle) in shapeOptions) {
            val btn = text(shapeTitle, 11.5f, col(R.color.text), true).apply {
                gravity = Gravity.CENTER
                setPadding(px(8), px(8), px(8), px(8))
                setOnClickListener {
                    SahlThemeShortcuts.setDefaultIconShape(this@MainActivity, shapeId)
                    SahlThemeShortcuts.refreshAllPinnedIcons(this@MainActivity)
                    updateIconShapeButtons()
                    renderStylerApps(currentSearchQuery)
                }
            }.press(12f)
            iconShapeButtons[shapeId] = btn
            shapeRow.addView(btn, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(4) })
        }
        updateIconShapeButtons()
        stylerCard.addView(shapeRow)

        // Batch Refresh All Pinned Icons button
        stylerCard.addView(pillButton(getString(R.string.refresh_icons_btn), false) {
            SahlThemeShortcuts.refreshAllPinnedIcons(this)
            Toast.makeText(this, R.string.icons_refreshed, Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) })

        val (sBox, _) = searchBox(getString(R.string.search_apps)) { q ->
            currentSearchQuery = q
            renderStylerApps(q)
        }
        stylerCard.addView(sBox, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) })
        stylerGrid = GridLayout(this).apply { columnCount = 4 }
        stylerCard.addView(stylerGrid, LinearLayout.LayoutParams(-1, -2))
        showAllAppsBtn = pillButton(if (ar) "عرض جميع التطبيقات" else "Show All Apps", false) {
            showAllAppsExpanded = true
            renderStylerApps(currentSearchQuery)
        }.apply { visibility = View.GONE }
        stylerCard.addView(showAllAppsBtn, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(8) })
        col.addView(stylerCard, LinearLayout.LayoutParams(-1, -2))

        root.addView(ScrollView(this).apply { addView(col) }, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)

        loadAppsForStyler()
        BadgeListenerService.syncIfConnected(this)
        SahlWidgets.updateAll(this)
        Updater.scheduleDaily(this)
        checkUpdate(false)
    }

    private fun buildPresetsStrip(ar: Boolean): View {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (p in presets) {
            val cardBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = round(col(R.color.card), 18f, col(R.color.gold))
                setPadding(px(14), px(12), px(14), px(12))
                setOnClickListener { showApplyPresetDialog(p, ar) }
            }.press(18f)

            val top = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            top.addView(View(this).apply {
                background = round(p.swatchColor, 10f, col(R.color.gold))
            }, LinearLayout.LayoutParams(px(20), px(20)).apply { marginEnd = px(8) })
            top.addView(text(if (ar) p.titleAr else p.titleEn, 14f, col(R.color.text), true))
            cardBox.addView(top)
            cardBox.addView(text(if (ar) p.subAr else p.subEn, 11f, col(R.color.sub)).apply {
                setPadding(0, px(4), 0, 0)
            })
            row.addView(cardBox, LinearLayout.LayoutParams(px(176), -2).apply { marginEnd = px(8) })
        }
        return HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        }
    }

    private fun showApplyPresetDialog(preset: ThemePreset, ar: Boolean) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(20), px(12), px(20), px(8))
        }
        container.addView(text(if (ar) preset.subAr else preset.subEn, 13.5f, col(R.color.sub)))
        var includeSounds = false
        container.addView(sahlToggle(getString(R.string.preset_with_sounds), false) { includeSounds = it })
        confirmPanel(if (ar) preset.titleAr else preset.titleEn, container) {
                val curOpts = WallpaperEngine.options(this)
                WallpaperEngine.saveOptions(this, curOpts.copy(palette = preset.palette))
                selectedStyle = preset.homeStyle
                previewView.style = preset.homeStyle
                previewView.invalidate()
                updateWallpaperSelectionBorders()

                SahlWidgets.setWidgetThemeMode(this, preset.widgetTheme)
                SahlWidgets.setWidgetGlassAlpha(this, preset.glassAlpha)
                SahlThemeShortcuts.setDefaultIconStyle(this, preset.iconStyle)
                SahlThemeShortcuts.refreshAllPinnedIcons(this)
                updateIconStyleButtons()
                renderStylerApps(currentSearchQuery)

                if (includeSounds) {
                    runWithWriteSettings {
                        SahlSounds.applyFullPack(this)
                        refreshSoundUi()
                    }
                }

                Thread {
                    WallpaperEngine.applyWallpaper(this, preset.homeStyle, WallpaperManager.FLAG_SYSTEM)
                    WallpaperEngine.applyWallpaper(this, preset.lockStyle, WallpaperManager.FLAG_LOCK)
                    runOnUiThread {
                        Toast.makeText(this, R.string.preset_applied, Toast.LENGTH_SHORT).show()
                    }
                }.start()
        }
    }

    private fun buildWallpaperCustomizerCard(ar: Boolean): View {
        val c = card()
        c.addView(text(if (ar) "تخصيص الاستوديو" else "Studio Customizer", 14.5f, col(R.color.emerald), true))

        val palChips = HashMap<String, TextView>()
        val palRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, px(6), 0, px(6))
        }
        val palettes = listOf(
            WallpaperEngine.PALETTE_EMERALD to (if (ar) "زمردي" else "Emerald"),
            WallpaperEngine.PALETTE_AMOLED to (if (ar) "AMOLED أسود" else "AMOLED Black"),
            WallpaperEngine.PALETTE_SAPPHIRE to (if (ar) "ياقوت ليلي" else "Sapphire"),
            WallpaperEngine.PALETTE_SAND to (if (ar) "رمال ذهبية" else "Desert Sand")
        )
        fun refreshPal() {
            val cur = WallpaperEngine.options(this).palette
            for ((k, btn) in palChips) {
                val active = k == cur
                btn.setTextColor(if (active) col(R.color.legacy_on_selected) else col(R.color.text))
                btn.background = round(if (active) col(R.color.legacy_selected) else col(R.color.tonal), 11f, if (active) col(R.color.gold) else col(R.color.line))
            }
        }
        for ((id, lbl) in palettes) {
            val chip = text(lbl, 11.5f, col(R.color.text), true).apply {
                setPadding(px(10), px(5), px(10), px(5))
                setOnClickListener {
                    val cur = WallpaperEngine.options(this@MainActivity)
                    WallpaperEngine.saveOptions(this@MainActivity, cur.copy(palette = id))
                    refreshPal()
                    previewView.invalidate()
                }
            }.press(11f)
            palChips[id] = chip
            palRow.addView(chip, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = px(6) })
        }
        c.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(palRow) })

        val calChips = HashMap<String, TextView>()
        val calRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, px(4), 0, px(6))
        }
        val calOpts = listOf(
            WallpaperEngine.CALLIGRAPHY_NONE to (if (ar) "بدون خط" else "No Calligraphy"),
            WallpaperEngine.CALLIGRAPHY_BISMILLAH to (if (ar) "البسملة" else "Bismillah"),
            WallpaperEngine.CALLIGRAPHY_AYAH to (if (ar) "آية اليوم" else "Daily Ayah"),
            WallpaperEngine.CALLIGRAPHY_DHIKR to (if (ar) "الذكر" else "Dhikr")
        )
        fun refreshCal() {
            val cur = WallpaperEngine.options(this).calligraphy
            for ((k, btn) in calChips) {
                val active = k == cur
                btn.setTextColor(if (active) col(R.color.legacy_on_selected) else col(R.color.text))
                btn.background = round(if (active) col(R.color.legacy_selected) else col(R.color.tonal), 11f, if (active) col(R.color.gold) else col(R.color.line))
            }
        }
        for ((k, lbl) in calOpts) {
            val chip = text(lbl, 11.5f, col(R.color.text), true).apply {
                setPadding(px(10), px(5), px(10), px(5))
                setOnClickListener {
                    val cur = WallpaperEngine.options(this@MainActivity)
                    WallpaperEngine.saveOptions(this@MainActivity, cur.copy(calligraphy = k))
                    refreshCal()
                    previewView.invalidate()
                }
            }.press(11f)
            calChips[k] = chip
            calRow.addView(chip, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = px(6) })
        }
        c.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(calRow) })

        val subRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, px(4), 0, 0)
        }
        val safeBtn = text("", 11.5f, col(R.color.text), true).apply {
            setPadding(px(10), px(5), px(10), px(5))
        }.press(11f)
        val parBtn = text("", 11.5f, col(R.color.text), true).apply {
            setPadding(px(10), px(5), px(10), px(5))
        }.press(11f)
        fun refreshToggles() {
            val opts = WallpaperEngine.options(this)
            safeBtn.text = (if (opts.lockSafeZone) "✓ " else "") + (if (ar) "أمان ساعة القفل" else "Lock Safe Zone")
            safeBtn.setTextColor(if (opts.lockSafeZone) col(R.color.legacy_on_selected) else col(R.color.text))
            safeBtn.background = round(if (opts.lockSafeZone) col(R.color.legacy_selected) else col(R.color.tonal), 11f)
            parBtn.text = (if (opts.parallax) "✓ " else "") + (if (ar) "تأثير العمق الحي" else "Live Parallax")
            parBtn.setTextColor(if (opts.parallax) col(R.color.legacy_on_selected) else col(R.color.text))
            parBtn.background = round(if (opts.parallax) col(R.color.legacy_selected) else col(R.color.tonal), 11f)
        }
        safeBtn.setOnClickListener {
            val cur = WallpaperEngine.options(this)
            WallpaperEngine.saveOptions(this, cur.copy(lockSafeZone = !cur.lockSafeZone))
            refreshToggles()
            previewView.invalidate()
        }
        parBtn.setOnClickListener {
            val cur = WallpaperEngine.options(this)
            WallpaperEngine.saveOptions(this, cur.copy(parallax = !cur.parallax))
            refreshToggles()
        }
        subRow.addView(safeBtn, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = px(8) })
        subRow.addView(parBtn)
        c.addView(subRow)

        refreshPal()
        refreshCal()
        refreshToggles()
        return c
    }

    private fun buildWidgetStyleCard(): View {
        val c = card()
        c.addView(text(getString(R.string.w_style_title), 15f, col(R.color.emerald), true))

        val themeChips = HashMap<String, TextView>()
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, px(8), 0, px(10))
        }
        val themes = listOf(
            "dark" to getString(R.string.w_theme_dark),
            "light" to getString(R.string.w_theme_light),
            "auto" to getString(R.string.w_theme_auto)
        )
        fun refreshThemeChips() {
            val cur = SahlWidgets.widgetThemeMode(this)
            for ((k, btn) in themeChips) {
                val active = k == cur
                btn.setTextColor(if (active) col(R.color.legacy_on_selected) else col(R.color.text))
                btn.background = round(if (active) col(R.color.legacy_selected) else col(R.color.tonal), 12f, if (active) col(R.color.gold) else col(R.color.line))
            }
        }
        for ((k, lbl) in themes) {
            val chip = text(lbl, 12f, col(R.color.text), true).apply {
                gravity = Gravity.CENTER
                setPadding(px(10), px(7), px(10), px(7))
                setOnClickListener {
                    SahlWidgets.setWidgetThemeMode(this@MainActivity, k)
                    refreshThemeChips()
                }
            }.press(12f)
            themeChips[k] = chip
            row.addView(chip, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(6) })
        }
        refreshThemeChips()
        c.addView(row)

        val alphaLabel = text(getString(R.string.w_glass_opacity), 12.5f, col(R.color.sub), true)
        c.addView(alphaLabel)
        var opacity = SahlWidgets.widgetGlassAlpha(this).coerceIn(0, 100)
        val stepper = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val value = text("", 16f, col(R.color.text), true).apply { gravity = Gravity.CENTER }
        fun renderOpacity() {
            value.text = java.text.NumberFormat.getPercentInstance(resources.configuration.locales[0]).format(opacity / 100.0)
        }
        fun adjust(delta: Int) {
            opacity = (opacity + delta).coerceIn(0, 100)
            renderOpacity()
            SahlWidgets.setWidgetGlassAlpha(this, opacity)
        }
        stepper.addView(iconButton(R.drawable.ic_sahl_minus, sizeDp = 48) { adjust(-1) }.apply { contentDescription = getString(R.string.legacy_decrease) })
        stepper.addView(value, LinearLayout.LayoutParams(0, -2, 1f))
        stepper.addView(iconButton(R.drawable.ic_add, sizeDp = 48) { adjust(1) }.apply { contentDescription = getString(R.string.legacy_increase) })
        renderOpacity()
        c.addView(stepper)
        return c
    }

    private fun showSanctuaryBrowserDialog(ar: Boolean) {
        val d = android.app.Dialog(this)
        d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = round(col(R.color.bg), 22f, col(R.color.gold))
            setPadding(px(16), px(16), px(16), px(16))
        }
        box.addView(text(getString(R.string.sanctuary_browser_title), 18f, col(R.color.emerald), true).apply {
            setPadding(0, 0, 0, px(8))
        })

        var selectedCat = IslamicHomeData.sanctuaryCategory(this)
        val catChips = HashMap<String, TextView>()
        val catRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        fun renderList() {
            listBox.removeAllViews()
            val favs = IslamicHomeData.favoriteAyahIds(this)
            val pinnedId = IslamicHomeData.pinnedAyahId(this)
            val ayahs = IslamicHomeData.ayahsForCategory(selectedCat)
            for (a in ayahs) {
                val item = card().apply {
                    setPadding(px(12), px(10), px(12), px(10))
                }
                item.addView(text(a.ar, 15.5f, col(R.color.text), true))
                item.addView(text(a.en, 12f, col(R.color.sub)).apply { setPadding(0, px(3), 0, px(3)) })
                val footer = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                footer.addView(text(if (ar) a.refAr else a.refEn, 11.5f, col(R.color.emerald), true), LinearLayout.LayoutParams(0, -2, 1f))
                val isFav = favs.contains(a.id)
                val favBtn = text(if (isFav) "★" else "☆", 16f, col(R.color.gold), true).apply {
                    setPadding(px(10), px(4), px(10), px(4))
                    setOnClickListener {
                        IslamicHomeData.toggleFavoriteAyah(this@MainActivity, a.id)
                        renderList()
                    }
                }.press(10f)
                val isPin = pinnedId == a.id
                val pinBtn = text(if (isPin) "📌 " + (if (ar) "مثبتة" else "Pinned") else "📌", 12f, if (isPin) col(R.color.legacy_on_selected) else col(R.color.text), true).apply {
                    background = round(if (isPin) col(R.color.legacy_selected) else col(R.color.tonal), 10f)
                    setPadding(px(8), px(4), px(8), px(4))
                    setOnClickListener {
                        IslamicHomeData.setPinnedAyahId(this@MainActivity, if (isPin) null else a.id)
                        SahlWidgets.updateAll(this@MainActivity)
                        renderList()
                    }
                }.press(10f)
                footer.addView(favBtn)
                footer.addView(pinBtn)
                item.addView(footer)
                listBox.addView(item, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(8) })
            }
        }

        fun refreshCatChips() {
            for ((cat, btn) in catChips) {
                val active = cat == selectedCat
                btn.setTextColor(if (active) col(R.color.legacy_on_selected) else col(R.color.text))
                btn.background = round(if (active) col(R.color.legacy_selected) else col(R.color.tonal), 12f)
            }
        }

        for ((cat, _) in IslamicHomeData.categories) {
            val chip = text(IslamicHomeData.categoryLabel(cat, ar), 12f, col(R.color.text), true).apply {
                setPadding(px(10), px(6), px(10), px(6))
                setOnClickListener {
                    selectedCat = cat
                    IslamicHomeData.setSanctuaryCategory(this@MainActivity, cat)
                    SahlWidgets.updateAll(this@MainActivity)
                    refreshCatChips()
                    renderList()
                }
            }.press(12f)
            catChips[cat] = chip
            catRow.addView(chip, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = px(6) })
        }
        refreshCatChips()
        renderList()

        box.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(catRow)
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) })
        box.addView(ScrollView(this).apply { addView(listBox) }, LinearLayout.LayoutParams(-1, px(420)))
        d.setContentView(box)
        d.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout(-1, -2)
        }
        d.show()
    }

    private fun rebuildFoldersCard() {
        foldersCard.removeAllViews()
        val ar = resources.configuration.locales[0].language == "ar"
        foldersCard.addView(
            buildFolderPinRow(
                "all_sahl",
                getString(com.sahl.theme.R.string.sahl_union_title),
                null,
                0,
                0
            )
        )

        val list = IslamicHomeData.folders(this)
        list.forEachIndexed { idx, f ->
            foldersCard.addView(View(this).apply { setBackgroundColor(col(R.color.line)) },
                LinearLayout.LayoutParams(-1, 1).apply { topMargin = px(8); bottomMargin = px(8) })
            foldersCard.addView(
                buildFolderPinRow(
                    f.id,
                    if (ar) f.nameAr else f.nameEn,
                    f,
                    idx,
                    list.size
                )
            )
        }

        foldersCard.addView(pillButton(getString(R.string.create_folder_btn), true) {
            showFolderEditorDialog(null)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(12) })
    }

    private fun buildFolderPinRow(
        folderId: String,
        title: String,
        folder: IslamicHomeData.Folder?,
        idx: Int,
        total: Int
    ): View {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(icon(SahlFolderIcons.drawable(folder?.emblem), col(R.color.emerald), 24), LinearLayout.LayoutParams(px(24), px(24)).apply { marginEnd = px(8) })
        row.addView(text(title, 15f, col(R.color.text), true), LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(pillButton(getString(R.string.preview_folder_btn), false) {
            startActivity(Intent(this, SahlPopupActivity::class.java).putExtra("folder", folderId))
        }, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = px(6) })
        row.addView(pillButton(getString(R.string.pin_folder_btn), true) {
            val cleanTitle = title.trim()
            if (SahlThemeShortcuts.pinFolderIconNoBadge(this, folderId, cleanTitle)) {
                Toast.makeText(this, R.string.shortcut_pinned, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, R.string.widget_pin_guide, Toast.LENGTH_LONG).show()
            }
        })
        box.addView(row)

        if (folder != null) {
            val ar = resources.configuration.locales[0].language == "ar"
            val ctrl = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, px(6), 0, 0)
            }
            ctrl.addView(text(if (ar) "تعديل" else "Edit", 11.5f, col(R.color.emerald), true).apply {
                setPadding(px(8), px(4), px(8), px(4))
                background = round(col(R.color.tonal), 8f)
                setOnClickListener { showFolderEditorDialog(folder) }
            }.press(8f), LinearLayout.LayoutParams(-2, -2).apply { marginEnd = px(6) })

            if (idx > 0) {
                ctrl.addView(text("↑", 12f, col(R.color.text), true).apply {
                    setPadding(px(8), px(4), px(8), px(4))
                    background = round(col(R.color.tonal), 8f)
                    setOnClickListener {
                        val list = IslamicHomeData.folders(this@MainActivity)
                        val tmp = list[idx - 1]; list[idx - 1] = list[idx]; list[idx] = tmp
                        IslamicHomeData.saveFolders(this@MainActivity, list)
                        rebuildFoldersCard()
                    }
                }.press(8f), LinearLayout.LayoutParams(-2, -2).apply { marginEnd = px(6) })
            }
            if (idx < total - 1) {
                ctrl.addView(text("↓", 12f, col(R.color.text), true).apply {
                    setPadding(px(8), px(4), px(8), px(4))
                    background = round(col(R.color.tonal), 8f)
                    setOnClickListener {
                        val list = IslamicHomeData.folders(this@MainActivity)
                        val tmp = list[idx + 1]; list[idx + 1] = list[idx]; list[idx] = tmp
                        IslamicHomeData.saveFolders(this@MainActivity, list)
                        rebuildFoldersCard()
                    }
                }.press(8f), LinearLayout.LayoutParams(-2, -2).apply { marginEnd = px(6) })
            }
            ctrl.addView(text(if (ar) "حذف" else "Delete", 11.5f, col(R.color.danger), true).apply {
                setPadding(px(8), px(4), px(8), px(4))
                background = round(col(R.color.tonal), 8f)
                setOnClickListener {
                    val list = IslamicHomeData.folders(this@MainActivity).filter { it.id != folder.id }
                    IslamicHomeData.saveFolders(this@MainActivity, list)
                    rebuildFoldersCard()
                }
            }.press(8f))
            box.addView(ctrl)
        }
        return box
    }

    private fun showFolderEditorDialog(existing: IslamicHomeData.Folder?) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(16), px(12), px(16), px(8))
        }
        val etAr = EditText(this).apply {
            hint = getString(R.string.legacy_folder_ar)
            typeface = font
            minHeight = px(48)
            setText(existing?.nameAr ?: "")
        }
        val etEn = EditText(this).apply {
            hint = getString(R.string.legacy_folder_en)
            typeface = font
            minHeight = px(48)
            setText(existing?.nameEn ?: "")
        }
        box.addView(etAr)
        box.addView(etEn)

        var chosenEmblem = existing?.emblem ?: "۞"
        val emblems = SahlFolderIcons.entries
        val embBtns = HashMap<String, ImageView>()
        val embRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, px(8), 0, px(8))
        }
        fun refreshEmblems() {
            for ((e, b) in embBtns) {
                val active = e == chosenEmblem
                b.isSelected = active
                b.imageTintList = android.content.res.ColorStateList.valueOf(col(if (active) R.color.legacy_on_selected else R.color.emerald))
                b.background = round(if (active) col(R.color.legacy_selected) else col(R.color.tonal), 10f)
            }
        }
        for ((e, res, label) in emblems) {
            val b = icon(res, col(R.color.emerald), 24).apply {
                contentDescription = getString(label)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                setPadding(px(12), px(12), px(12), px(12))
                setOnClickListener { chosenEmblem = e; refreshEmblems() }
            }.press(10f)
            embBtns[e] = b
            embRow.addView(b, LinearLayout.LayoutParams(px(48), px(48)).apply { marginEnd = px(4) })
        }
        refreshEmblems()
        box.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(embRow) })

        val selectedPkgs = LinkedHashSet<String>(existing?.packages ?: emptyList())
        val appListBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun renderPickList(q: String) {
            appListBox.removeAllViews()
            val nq = Norm.text(q.trim())
            val filtered = if (nq.isEmpty()) installedApps else installedApps.filter {
                it.normKey.contains(nq) || it.pkg.contains(nq)
            }
            for (app in filtered) {
                val cb = sahlToggle(app.label, selectedPkgs.contains(app.pkg)) { checked ->
                    if (checked) selectedPkgs.add(app.pkg) else selectedPkgs.remove(app.pkg)
                }
                appListBox.addView(cb)
            }
        }
        val (sBox, _) = searchBox(getString(R.string.search_apps)) { q -> renderPickList(q) }
        box.addView(sBox, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(6) })
        renderPickList("")
        box.addView(ScrollView(this).apply { addView(appListBox) }, LinearLayout.LayoutParams(-1, px(240)))

        confirmPanel(getString(if (existing == null) R.string.legacy_new_folder else R.string.legacy_edit_folder), box) {
                val list = IslamicHomeData.folders(this)
                val nameAr = etAr.text.toString().trim().ifEmpty { "مجلد" }
                val nameEn = etEn.text.toString().trim().ifEmpty { "Folder" }
                if (existing == null) {
                    list.add(
                        IslamicHomeData.Folder(
                            id = "custom_${System.currentTimeMillis()}",
                            nameAr = nameAr,
                            nameEn = nameEn,
                            packages = selectedPkgs.toMutableList(),
                            emblem = chosenEmblem
                        )
                    )
                } else {
                    list.firstOrNull { it.id == existing.id }?.apply {
                        this.nameAr = nameAr
                        this.nameEn = nameEn
                        this.emblem = chosenEmblem
                        this.packages.clear()
                        this.packages.addAll(selectedPkgs)
                    }
                }
                IslamicHomeData.saveFolders(this, list)
                SahlWidgets.updateThemedIconsOnly(this)
                rebuildFoldersCard()
        }
    }

    private fun updateIconStyleButtons() {
        val cur = SahlThemeShortcuts.defaultIconStyle(this)
        for ((id, btn) in iconStyleButtons) {
            val active = id == cur
            btn.setTextColor(if (active) col(R.color.legacy_on_selected) else col(R.color.text))
            btn.background = round(
                if (active) col(R.color.legacy_selected) else col(R.color.tonal),
                12f,
                if (active) col(R.color.gold) else col(R.color.line)
            )
        }
    }

    private fun updateIconShapeButtons() {
        val cur = SahlThemeShortcuts.defaultIconShape(this)
        for ((id, btn) in iconShapeButtons) {
            val active = id == cur
            btn.setTextColor(if (active) col(R.color.legacy_on_selected) else col(R.color.text))
            btn.background = round(
                if (active) col(R.color.legacy_selected) else col(R.color.tonal),
                12f,
                if (active) col(R.color.gold) else col(R.color.line)
            )
        }
    }

    private fun sectionHeader(title: String, subtitle: String): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(px(4), px(4), px(4), px(10))
        addView(text(title, 18f, col(R.color.emerald), true))
        addView(text(subtitle, 12.5f, col(R.color.sub)).apply { setPadding(0, px(2), 0, 0) })
    }

    private fun buildWidgetGalleryCard(
        title: String,
        desc: String,
        cls: Class<*>,
        toggles: List<Triple<String, String, Boolean>>,
        extraAction: Pair<String, () -> Unit>? = null
    ): View {
        val c = card()
        c.addView(text(title, 16f, col(R.color.text), true))
        c.addView(text(desc, 12.5f, col(R.color.sub)).apply { setPadding(0, px(4), 0, px(8)) })

        if (toggles.isNotEmpty()) {
            val chipsRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 0, 0, px(10))
            }
            for ((prefKey, labelText, defVal) in toggles) {
                val chip = text("", 11.5f, col(R.color.text), true).apply {
                    setPadding(px(10), px(6), px(10), px(6))
                }.press(12f)

                fun refreshChip() {
                    val on = SahlWidgets.opt(this, prefKey, defVal)
                    chip.text = (if (on) "✓  " else "✕  ") + labelText
                    chip.setTextColor(if (on) col(R.color.legacy_on_selected) else col(R.color.sub))
                    chip.background = round(
                        if (on) col(R.color.legacy_selected) else col(R.color.tonal),
                        12f,
                        if (on) col(R.color.gold) else col(R.color.line)
                    )
                }
                refreshChip()
                chip.setOnClickListener {
                    val next = !SahlWidgets.opt(this, prefKey, defVal)
                    SahlWidgets.setOpt(this, prefKey, next)
                    refreshChip()
                }
                chipsRow.addView(chip, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = px(6) })
            }
            c.addView(HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                addView(chipsRow)
            })
        }

        if (extraAction != null) {
            c.addView(pillButton(extraAction.first, false, extraAction.second),
                LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(8) })
        }

        c.addView(pillButton(getString(R.string.pin_widget_btn), true) {
            if (!SahlThemeShortcuts.requestPinWidget(this, cls)) {
                Toast.makeText(this, R.string.widget_pin_guide, Toast.LENGTH_LONG).show()
            }
        })
        return c
    }

    private fun loadAppsForStyler() {
        Thread {
            val pm = packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val list = pm.queryIntentActivities(mainIntent, 0).mapNotNull { ri ->
                val ai = ri.activityInfo ?: return@mapNotNull null
                if (ai.packageName == packageName) return@mapNotNull null
                val lbl = ri.loadLabel(pm).toString()
                AppItem(lbl, Norm.text(lbl), ai.packageName, ai.name, ri.loadIcon(pm))
            }.sortedBy { it.normKey }
            runOnUiThread {
                installedApps.clear()
                installedApps.addAll(list)
                renderStylerApps(currentSearchQuery)
            }
        }.start()
    }

    private fun renderStylerApps(q: String) {
        stylerGrid.removeAllViews()
        val nq = Norm.text(q.trim())
        val shown = if (nq.isEmpty()) installedApps else installedApps.filter {
            it.normKey.contains(nq) || it.pkg.contains(nq)
        }
        val displayList = if (nq.isEmpty() && !showAllAppsExpanded) shown.take(48) else shown
        showAllAppsBtn.visibility = if (nq.isEmpty() && !showAllAppsExpanded && shown.size > 48) View.VISIBLE else View.GONE

        val cellW = (resources.displayMetrics.widthPixels - px(68)) / 4
        val curStyle = SahlThemeShortcuts.defaultIconStyle(this)
        val curShape = SahlThemeShortcuts.defaultIconShape(this)
        val showLbl = SahlThemeShortcuts.defaultShowLabel(this)

        for (app in displayList) {
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(px(4), px(8), px(4), px(8))
                layoutParams = GridLayout.LayoutParams().apply { width = cellW }

                val bmp = SahlThemeShortcuts.createSahlSealIconBitmap(app.icon, null, curStyle, curShape)
                addView(ImageView(this@MainActivity).apply {
                    setImageBitmap(bmp)
                }, LinearLayout.LayoutParams(px(54), px(54)))

                if (showLbl) {
                    addView(text(app.label, 11f, col(R.color.text), true).apply {
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                        gravity = Gravity.CENTER
                        setPadding(0, px(4), 0, 0)
                    })
                }
                setOnClickListener {
                    if (SahlThemeShortcuts.pinThemedAppIconNoBadge(this@MainActivity, app.pkg, app.activity, app.label)) {
                        Toast.makeText(this@MainActivity, R.string.shortcut_pinned, Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@MainActivity, R.string.widget_pin_guide, Toast.LENGTH_LONG).show()
                    }
                }
            }.press(14f)
            stylerGrid.addView(item)
        }
    }

    private fun updateWallpaperSelectionBorders() {
        for ((id, view) in styleCards) {
            val active = id == selectedStyle
            view.background = round(
                col(if (active) R.color.tonal else R.color.card),
                16f,
                if (active) col(R.color.gold) else col(R.color.line)
            )
        }
    }

    private fun pillButton(label: String, primary: Boolean, onTap: () -> Unit): TextView =
        text(label, 12.5f, if (primary) col(R.color.legacy_on_primary) else col(R.color.emerald), true).apply {
            gravity = Gravity.CENTER
            setPadding(px(12), px(10), px(12), px(10))
            background = round(if (primary) col(R.color.emerald) else col(R.color.tonal), 14f)
            setOnClickListener { onTap() }
        }.press(14f)

    private fun applyWallpaperNow(which: Int) {
        val style = selectedStyle
        Thread {
            val ok = WallpaperEngine.applyWallpaper(this, style, which)
            runOnUiThread {
                if (ok) Toast.makeText(this, R.string.wp_applied, Toast.LENGTH_SHORT).show()
            }
        }.start()
    }

    private fun save4KNow() {
        val style = selectedStyle
        Thread {
            val ok = WallpaperEngine.save4KToGallery(this, style)
            runOnUiThread {
                if (ok) Toast.makeText(this, R.string.wp_saved, Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    private fun showSettingsSheet() {
        val p = Sahl.prefs(this)
        val curLang = p.getString("lang", "system") ?: "system"
        val curTheme = p.getString("theme", "system") ?: "system"
        sheet(
            getString(R.string.settings_title),
            listOf(
                Triple(R.drawable.ic_tune, "${getString(R.string.lang_label)}: $curLang") {
                    val next = when (curLang) { "en" -> "ar"; "ar" -> "system"; else -> "en" }
                    p.edit().putString("lang", next).apply()
                    SahlWidgets.updateAll(this)
                    recreate()
                },
                Triple(R.drawable.ic_light, "${getString(R.string.theme_label)}: $curTheme") {
                    val next = when (curTheme) { "dark" -> "light"; "light" -> "system"; else -> "dark" }
                    p.edit().putString("theme", next).apply()
                    recreate()
                },
                Triple(R.drawable.ic_save, getString(R.string.backup_export)) {
                    val i = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "application/json"
                        putExtra(Intent.EXTRA_TITLE, "SahlHome_Backup.json")
                    }
                    try { startActivityForResult(i, REQ_EXPORT_BACKUP) } catch (_: Exception) {}
                },
                Triple(R.drawable.ic_history, getString(R.string.backup_restore)) {
                    val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "*/*"
                    }
                    try { startActivityForResult(i, REQ_IMPORT_BACKUP) } catch (_: Exception) {}
                },
                Triple(R.drawable.ic_check, getString(R.string.check_updates) + " · v" + BuildConfig.VERSION_NAME) {
                    checkUpdate(true)
                }
            ),
            footer = notificationPreviewSection()
        )
    }

    private var pendingNotificationPreview: Int? = null

    private fun notificationPreviewSection(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        val gentleWrap = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            setPaddingRelative(px(8), px(6), px(8), px(10))
        }
        gentleWrap.addView(
            sahlToggle(
                getString(R.string.gentle_remembrance_title),
                SahlPrayerStateClient.isLocallyEnabled(this@MainActivity)
            ) { checked ->
                SahlPrayerStateClient.setLocallyEnabled(this@MainActivity, checked)
                refreshWhisperStrip()
            },
            LinearLayout.LayoutParams(-1, -2)
        )
        gentleWrap.addView(
            text(getString(R.string.gentle_remembrance_sub), 12f, col(R.color.sub)).apply {
                setPaddingRelative(px(4), px(4), px(4), 0)
            }
        )
        addView(gentleWrap)
        addView(text(getString(R.string.notif_preview_section), 16f, col(R.color.emerald), true).apply {
            setPaddingRelative(px(16), px(8), px(16), px(8))
        })
        listOf(R.string.notif_preview_alert, R.string.notif_preview_briefing, R.string.notif_preview_live).forEachIndexed { index, label ->
            addView(pillButton(getString(label), false) { showNotificationPreview(index) },
                LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(4) })
        }
        addView(SahlUnionCard(this@MainActivity))
    }

    private fun showNotificationPreview(index: Int) {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            pendingNotificationPreview = index
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 831)
            return
        }
        val manager = getSystemService(android.app.NotificationManager::class.java) ?: return
        if (!manager.areNotificationsEnabled()) { toast(R.string.notif_preview_permission); return }
        val channel = "signature_previews"
        manager.createNotificationChannel(android.app.NotificationChannel(channel,
            getString(R.string.notif_preview_section), android.app.NotificationManager.IMPORTANCE_DEFAULT))
        val open = android.app.PendingIntent.getActivity(this, 830,
            Intent(this, MainActivity::class.java), android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
        val glyph = com.sahl.theme.R.drawable.sahl_notification_small
        val content = com.sahl.theme.SahlNotificationKit.Content(
            getString(listOf(R.string.notif_preview_alert, R.string.notif_preview_briefing, R.string.notif_preview_live)[index]),
            getString(R.string.notif_preview_subtitle),
            getString(R.string.notif_preview_status),
            com.sahl.theme.SahlNotificationKit.Urgency.HIGHLIGHT)
        val action = com.sahl.theme.SahlNotificationKit.Action(getString(R.string.notif_preview_open), open)
        val builder = when (index) {
            0 -> com.sahl.theme.SahlNotificationKit.buildAlert(this, channel, glyph, content,
                getString(R.string.notif_preview_highlight), actions = listOf(action))
            1 -> com.sahl.theme.SahlNotificationKit.buildBriefing(this, channel, glyph, content,
                listOf(
                    com.sahl.theme.SahlNotificationKit.Item(getString(R.string.notif_preview_today), com.sahl.theme.SahlNotificationKit.Status.TODAY),
                    com.sahl.theme.SahlNotificationKit.Item(getString(R.string.notif_preview_overdue), com.sahl.theme.SahlNotificationKit.Status.OVERDUE),
                    com.sahl.theme.SahlNotificationKit.Item(getString(R.string.notif_preview_habit), com.sahl.theme.SahlNotificationKit.Status.HABIT)),
                listOf(action))
            else -> com.sahl.theme.SahlNotificationKit.buildLive(this, channel, glyph, content,
                com.sahl.theme.SahlNotificationKit.LiveState.Timer(android.os.SystemClock.elapsedRealtime() + 60_000),
                actions = listOf(action)).setOngoing(false).setTimeoutAfter(60_000)
        }
        try {
            manager.notify(8310 + index, builder.setContentIntent(open).setAutoCancel(true).build())
        } catch (_: SecurityException) { toast(R.string.notif_preview_permission) }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 831) {
            val index = pendingNotificationPreview
            pendingNotificationPreview = null
            if (index != null && grantResults.firstOrNull() == android.content.pm.PackageManager.PERMISSION_GRANTED)
                showNotificationPreview(index)
            else toast(R.string.notif_preview_permission)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data?.data == null) return
        val uri = data.data ?: return
        when (requestCode) {
            REQ_EXPORT_BACKUP -> {
                val json = IslamicHomeData.exportBackupJson(this)
                val ok = try {
                    contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                    true
                } catch (_: Exception) { false }
                Toast.makeText(this, if (ok) R.string.backup_exported else R.string.backup_failed, Toast.LENGTH_SHORT).show()
            }
            REQ_IMPORT_BACKUP -> {
                val text = try {
                    contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                } catch (_: Exception) { null }
                val ok = text != null && IslamicHomeData.importBackupJson(this, text)
                Toast.makeText(this, if (ok) R.string.backup_restored else R.string.backup_failed, Toast.LENGTH_SHORT).show()
                if (ok) {
                    SahlThemeShortcuts.refreshAllPinnedIcons(this)
                    SahlWidgets.updateAll(this)
                    recreate()
                }
            }
        }
    }

    private fun checkUpdate(manual: Boolean) {
        if (manual) {
            updateBar.text = Updater.checkingText(this)
            updateBar.visibility = View.VISIBLE
        }
        Thread {
            val r = Updater.fetchNewer()
            runOnUiThread {
                if (r == null) {
                    if (manual) {
                        updateBar.visibility = View.GONE
                        Toast.makeText(this, Updater.upToDateText(this), Toast.LENGTH_SHORT).show()
                    }
                    return@runOnUiThread
                }
                updateBar.text = Updater.availableText(this, r) + "  ·  " + Updater.updateNowText(this)
                updateBar.visibility = View.VISIBLE
                updateBar.setOnClickListener {
                    Updater.downloadAndInstall(this, r)
                    Toast.makeText(this, Updater.downloadingText(this), Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    private fun buildSoundsSection(): View {
        val c = card()
        c.addView(pillButton("🔔  " + getString(R.string.apply_sound_pack), true) {
            runWithWriteSettings {
                if (SahlSounds.applyFullPack(this)) {
                    refreshSoundUi()
                    Toast.makeText(this, R.string.sound_pack_applied, Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this, R.string.sound_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(8) })

        val exportRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        exportRow.addView(pillButton("💾  " + getString(R.string.export_sound_pack), false) {
            val n = SahlSounds.exportAllToDevice(this)
            Toast.makeText(this, if (n > 0) getString(R.string.sound_pack_exported) else getString(R.string.sound_failed), Toast.LENGTH_LONG).show()
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(5) })
        exportRow.addView(pillButton("📤  " + getString(R.string.share_sound_pack), false) {
            if (!SahlSounds.sharePackZip(this)) {
                Toast.makeText(this, R.string.sound_failed, Toast.LENGTH_SHORT).show()
            }
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = px(5) })
        c.addView(exportRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) })

        val typeOptions = listOf(
            RingtoneManager.TYPE_RINGTONE to R.string.set_ringtone,
            RingtoneManager.TYPE_NOTIFICATION to R.string.set_notification,
            RingtoneManager.TYPE_ALARM to R.string.set_alarm
        )

        val rBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = round(col(R.color.tonal), 14f, col(R.color.line))
            setPadding(px(12), px(10), px(12), px(10))
        }
        rBox.addView(text(getString(R.string.restore_prev_title), 12f, col(R.color.sub), true).apply {
            setPadding(0, 0, 0, px(6))
        })
        val rRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((rType, labelRes) in typeOptions) {
            val chip = text("↩  " + getString(labelRes), 11.5f, col(R.color.text), true).apply {
                gravity = Gravity.CENTER
                background = round(col(R.color.card), 10f, col(R.color.gold))
                setPadding(px(10), px(6), px(10), px(6))
                setOnClickListener {
                    runWithWriteSettings {
                        if (SahlSounds.restorePrevious(this@MainActivity, rType)) {
                            refreshSoundUi()
                            Toast.makeText(this@MainActivity, R.string.sound_restored, Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this@MainActivity, R.string.sound_failed, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }.press(10f)
            restoreChips.add(rType to chip)
            rRow.addView(chip, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(6) })
        }
        rBox.addView(rRow)
        restoreBox = rBox
        c.addView(rBox, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(12) })

        SahlSounds.items.forEachIndexed { idx, item ->
            if (idx > 0) {
                c.addView(
                    View(this).apply { setBackgroundColor(col(R.color.line)) },
                    LinearLayout.LayoutParams(-1, 1).apply { topMargin = px(10); bottomMargin = px(10) }
                )
            }

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val playBtn = text("▶", 14f, col(R.color.legacy_on_selected), true).apply {
                gravity = Gravity.CENTER
                background = round(col(R.color.legacy_selected), 18f, col(R.color.gold))
                setOnClickListener {
                    SahlSounds.playPreview(this@MainActivity, item) {
                        runOnUiThread { refreshSoundUi() }
                    }
                    refreshSoundUi()
                }
            }.press(18f)
            soundPlayButtons[item.id] = playBtn
            row.addView(playBtn, LinearLayout.LayoutParams(px(36), px(36)).apply { marginEnd = px(10) })

            val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            info.addView(text(getString(item.titleRes), 14.5f, col(R.color.text), true))
            info.addView(text(getString(item.descRes), 11.5f, col(R.color.sub)).apply {
                setPadding(0, px(2), 0, 0)
            })
            row.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
            c.addView(row)

            val chips = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(px(46), px(8), 0, 0)
            }
            for ((rType, labelRes) in typeOptions) {
                val chip = text(getString(labelRes), 11f, col(R.color.text), true).apply {
                    setPadding(px(10), px(5), px(10), px(5))
                    setOnClickListener {
                        runWithWriteSettings {
                            if (SahlSounds.installAndSetDefault(this@MainActivity, item, rType)) {
                                refreshSoundUi()
                                Toast.makeText(this@MainActivity, R.string.sound_applied, Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(this@MainActivity, R.string.sound_failed, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }.press(10f)
                soundChips.add(Triple(item.id, rType, chip))
                chips.addView(chip, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = px(6) })
            }
            c.addView(chips)
        }

        refreshSoundUi()
        return c
    }

    private fun refreshSoundUi() {
        val playing = SahlSounds.playingId
        for ((id, btn) in soundPlayButtons) {
            val isPlaying = id == playing
            btn.text = if (isPlaying) "■" else "▶"
            btn.setTextColor(if (isPlaying) col(R.color.legacy_on_primary) else col(R.color.legacy_on_selected))
            btn.background = round(
                if (isPlaying) col(R.color.emerald) else col(R.color.legacy_selected),
                18f,
                col(R.color.gold)
            )
        }

        val activeRing = SahlSounds.activeId(this, RingtoneManager.TYPE_RINGTONE)
        val activeNotif = SahlSounds.activeId(this, RingtoneManager.TYPE_NOTIFICATION)
        val activeAlarm = SahlSounds.activeId(this, RingtoneManager.TYPE_ALARM)

        for ((id, rType, chip) in soundChips) {
            val active = when (rType) {
                RingtoneManager.TYPE_RINGTONE -> id == activeRing
                RingtoneManager.TYPE_ALARM -> id == activeAlarm
                else -> id == activeNotif
            }
            val labelRes = when (rType) {
                RingtoneManager.TYPE_RINGTONE -> R.string.set_ringtone
                RingtoneManager.TYPE_ALARM -> R.string.set_alarm
                else -> R.string.set_notification
            }
            chip.text = (if (active) "✓  " else "") + getString(labelRes)
            chip.setTextColor(if (active) col(R.color.legacy_on_selected) else col(R.color.text))
            chip.background = round(
                if (active) col(R.color.legacy_selected) else col(R.color.tonal),
                10f,
                if (active) col(R.color.gold) else col(R.color.line)
            )
        }

        var anyRestore = false
        for ((rType, chip) in restoreChips) {
            val hasPrev = SahlSounds.hasPrevious(this, rType)
            chip.visibility = if (hasPrev) View.VISIBLE else View.GONE
            if (hasPrev) anyRestore = true
        }
        restoreBox?.visibility = if (anyRestore) View.VISIBLE else View.GONE
    }

    private fun runWithWriteSettings(action: () -> Unit) {
        if (SahlSounds.canWriteSettings(this)) {
            action()
        } else {
            pendingSoundAction = action
            Toast.makeText(this, R.string.sound_perm_prompt, Toast.LENGTH_LONG).show()
            SahlSounds.openWriteSettings(this)
        }
    }

    private fun refreshWhisperStrip() {
        if (!::whisperStrip.isInitialized) return
        val localEnabled = SahlPrayerStateClient.isLocallyEnabled(this)
        val nowMs = System.currentTimeMillis()
        val dayOfYear = java.util.Calendar.getInstance().apply { timeInMillis = nowMs }.get(java.util.Calendar.DAY_OF_YEAR)
        val snapshot = SahlPrayerStateClient.readState(this, nowMs)
        val selection = SahlPrayerStateClient.selectWhisper(snapshot, nowMs, dayOfYear, localEnabled)
        if (selection == null) {
            whisperStrip.visibility = View.GONE
            return
        }
        val formatted = SahlPrayerStateClient.formatWhisper(this, selection)
        if (whisperText.text.toString() != formatted) {
            whisperText.text = formatted
        }
        whisperStrip.contentDescription = "${getString(R.string.whisper_label)}: $formatted"
        whisperStrip.visibility = View.VISIBLE
    }

    override fun onResume() {
        super.onResume()
        val pending = pendingSoundAction
        if (pending != null && SahlSounds.canWriteSettings(this)) {
            pendingSoundAction = null
            pending()
        }
        refreshWhisperStrip()
        if (prayerStateReceiver == null) {
            prayerStateReceiver = SahlPrayerStateClient.registerForegroundListener(this) {
                runOnUiThread { refreshWhisperStrip() }
            }
        }
        whisperHandler.removeCallbacks(whisperRefreshTask)
        whisperHandler.postDelayed(whisperRefreshTask, 60_000L)
    }

    override fun onPause() {
        whisperHandler.removeCallbacks(whisperRefreshTask)
        SahlPrayerStateClient.unregisterForegroundListener(this, prayerStateReceiver)
        prayerStateReceiver = null
        super.onPause()
        SahlSounds.stopPreview()
        refreshSoundUi()
    }

    override fun onDestroy() {
        SahlSounds.stopPreview()
        super.onDestroy()
    }

    private fun buildHeliBoardSection(): View {
        val c = card()
        val themeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        themeRow.addView(pillButton("🌙  " + getString(R.string.hb_copy_dark), true) {
            SahlHeliBoard.copyToClipboard(this, "Sahl Emerald Night", SahlHeliBoard.darkThemeJson())
            Toast.makeText(this, R.string.hb_copied, Toast.LENGTH_LONG).show()
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(5) })
        themeRow.addView(pillButton("☀️  " + getString(R.string.hb_copy_light), false) {
            SahlHeliBoard.copyToClipboard(this, "Sahl Daylight Cream", SahlHeliBoard.lightThemeJson())
            Toast.makeText(this, R.string.hb_copied, Toast.LENGTH_LONG).show()
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = px(5) })
        c.addView(themeRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(8) })

        val fileRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fileRow.addView(pillButton("💾  " + getString(R.string.hb_export), false) {
            val n = SahlHeliBoard.exportPackToDownloads(this)
            Toast.makeText(this, if (n > 0) getString(R.string.hb_exported) else getString(R.string.sound_failed), Toast.LENGTH_LONG).show()
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(5) })
        fileRow.addView(pillButton("📤  " + getString(R.string.hb_share), false) {
            if (!SahlHeliBoard.sharePackZip(this)) {
                Toast.makeText(this, R.string.sound_failed, Toast.LENGTH_SHORT).show()
            }
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = px(5) })
        c.addView(fileRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) })

        c.addView(pillButton("📅  " + getString(R.string.hb_copy_hijri) + "  ·  " + SahlHeliBoard.todayHijriString(this), false) {
            SahlHeliBoard.copyToClipboard(this, "Hijri Date", SahlHeliBoard.todayHijriString(this))
            Toast.makeText(this, R.string.hb_hijri_copied, Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) })

        val honorRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (sym in listOf("ﷺ", "ﷻ", "ؓ", "﷽", "۞", "َ", "ُ", "ِ", "ْ", "ّ")) {
            val chip = text(sym, 16f, col(R.color.text), true).apply {
                gravity = Gravity.CENTER
                background = round(col(R.color.tonal), 10f, col(R.color.gold))
                setPadding(px(12), px(6), px(12), px(6))
                setOnClickListener {
                    SahlHeliBoard.copyToClipboard(this@MainActivity, sym, sym)
                    Toast.makeText(this@MainActivity, sym, Toast.LENGTH_SHORT).show()
                }
            }.press(10f)
            honorRow.addView(chip, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = px(6) })
        }
        c.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(honorRow)
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) })

        c.addView(text(getString(R.string.hb_guide), 11.5f, col(R.color.sub)))
        return c
    }
}
