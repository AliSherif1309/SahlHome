package com.sahl.home

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Sahl Wallpapers Studio:
 * Live preview of all Sahl procedural wallpapers, palette/subtlety/calligraphy customizer,
 * 1-tap apply to Home/Lock/Both, 4K (2160x3840) PNG export to Gallery, and Live Prayer Sky.
 */
class WallpaperActivity : SahlActivity() {
    private var selectedStyle = WallpaperEngine.STYLE_GIRIH
    private lateinit var previewView: WallpaperPreviewView
    private val styleButtons = HashMap<String, LinearLayout>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedStyle = WallpaperEngine.currentStyle(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(col(R.color.bg))
        }
        root.addView(header(getString(R.string.wallpapers_title), true))

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(16), px(6), px(16), px(32))
        }
        col.addView(text(getString(R.string.wallpapers_sub), 14f, col(R.color.sub)).apply {
            setPadding(px(4), 0, px(4), px(12))
        })

        // Interactive phone aspect-ratio live canvas preview
        val previewFrame = FrameLayout(this).apply {
            background = round(col(R.color.card), 26f, col(R.color.gold))
            setPadding(px(4), px(4), px(4), px(4))
            clipToOutline = true
        }
        previewView = WallpaperPreviewView(this).apply {
            style = selectedStyle
        }
        previewFrame.addView(previewView, FrameLayout.LayoutParams(-1, px(340)))
        col.addView(previewFrame, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(14) })

        // Studio Customizer Card
        col.addView(buildCustomizerCard(), LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(14) })

        // Style selector cards
        for (st in WallpaperEngine.styles) {
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(px(16), px(12), px(16), px(12))
                setOnClickListener {
                    selectedStyle = st.id
                    previewView.style = st.id
                    previewView.invalidate()
                    updateSelectionBorders()
                }
            }.press(18f)
            item.addView(text(getString(st.titleRes), 17f, col(R.color.text), true))
            item.addView(text(getString(st.descRes), 13f, col(R.color.sub)).apply { setPadding(0, px(2), 0, 0) })
            styleButtons[st.id] = item
            col.addView(item, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = px(10) })
        }
        updateSelectionBorders()

        // Action buttons: Apply Home, Lock, Both, or Save 4K PNG
        val actionsCard = card()
        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row1.addView(actionButton(getString(R.string.apply_home), true) {
            applyNow(WallpaperManager.FLAG_SYSTEM)
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(6) })
        row1.addView(actionButton(getString(R.string.apply_lock), false) {
            applyNow(WallpaperManager.FLAG_LOCK)
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = px(6) })
        actionsCard.addView(row1)

        val row2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, px(10), 0, 0)
        }
        row2.addView(actionButton(getString(R.string.apply_both), true) {
            applyNow(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = px(6) })
        row2.addView(actionButton(getString(R.string.save_4k), false) {
            save4KNow()
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = px(6) })
        actionsCard.addView(row2)
        col.addView(actionsCard, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(4); bottomMargin = px(14) })

        // Dynamic Live Wallpaper Card
        val liveCard = card()
        liveCard.addView(text(getString(R.string.live_wp_title), 17f, col(R.color.emerald), true))
        liveCard.addView(text(getString(R.string.live_wp_desc), 13f, col(R.color.sub)).apply {
            setPadding(0, px(4), 0, px(10))
        })
        liveCard.addView(actionButton(getString(R.string.enable_live_wp), true) {
            try {
                startActivity(
                    Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                        .putExtra(
                            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                            ComponentName(this, SahlLiveWallpaperService::class.java)
                        )
                )
            } catch (_: Exception) {
                try { startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) } catch (_: Exception) {}
            }
        })
        col.addView(liveCard, LinearLayout.LayoutParams(-1, -2))

        root.addView(ScrollView(this).apply { addView(col) }, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun buildCustomizerCard(): View {
        val c = card()
        val ar = resources.configuration.locales[0].language == "ar"
        c.addView(text(if (ar) "تخصيص الاستوديو" else "Studio Customizer", 15f, col(R.color.emerald), true))

        // Palette chips
        c.addView(text(if (ar) "لوحة الألوان" else "Palette", 12f, col(R.color.sub)).apply {
            setPadding(0, px(8), 0, px(4))
        })
        val palChips = HashMap<String, TextView>()
        val palRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val palettes = listOf(
            WallpaperEngine.PALETTE_EMERALD to (if (ar) "زمردي" else "Emerald"),
            WallpaperEngine.PALETTE_AMOLED to (if (ar) "AMOLED أسود" else "AMOLED Black"),
            WallpaperEngine.PALETTE_SAPPHIRE to (if (ar) "ياقوت ليلي" else "Sapphire"),
            WallpaperEngine.PALETTE_SAND to (if (ar) "رمال ذهبية" else "Desert Sand")
        )
        fun refreshCustomizer() {
            val opts = WallpaperEngine.options(this)
            for ((k, btn) in palChips) {
                val active = k == opts.palette
                btn.setTextColor(if (active) 0xFF072A22.toInt() else col(R.color.text))
                btn.background = round(if (active) 0xFFF5C84C.toInt() else col(R.color.tonal), 12f, if (active) col(R.color.gold) else col(R.color.line))
            }
        }
        for ((id, lbl) in palettes) {
            val chip = text(lbl, 11.5f, col(R.color.text), true).apply {
                setPadding(px(10), px(6), px(10), px(6))
                setOnClickListener {
                    val cur = WallpaperEngine.options(this@WallpaperActivity)
                    WallpaperEngine.saveOptions(this@WallpaperActivity, cur.copy(palette = id))
                    refreshCustomizer()
                    previewView.invalidate()
                }
            }.press(12f)
            palChips[id] = chip
            palRow.addView(chip, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = px(6) })
        }
        c.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(palRow)
        })

        // Pattern Subtlety chips
        c.addView(text(if (ar) "كثافة الزخرفة" else "Pattern Subtlety", 12f, col(R.color.sub)).apply {
            setPadding(0, px(10), 0, px(4))
        })
        val subChips = HashMap<Float, TextView>()
        val subRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val subtleties = listOf(
            1.0f to (if (ar) "كاملة" else "Full"),
            0.45f to (if (ar) "هادئة" else "Subtle"),
            0.0f to (if (ar) "صافية" else "Minimal")
        )
        fun refreshSubtlety() {
            val cur = WallpaperEngine.options(this).patternSubtlety
            for ((v, btn) in subChips) {
                val active = kotlin.math.abs(cur - v) < 0.1f
                btn.setTextColor(if (active) 0xFF072A22.toInt() else col(R.color.text))
                btn.background = round(if (active) 0xFFF5C84C.toInt() else col(R.color.tonal), 12f, if (active) col(R.color.gold) else col(R.color.line))
            }
        }
        for ((v, lbl) in subtleties) {
            val chip = text(lbl, 11.5f, col(R.color.text), true).apply {
                setPadding(px(10), px(6), px(10), px(6))
                setOnClickListener {
                    val cur = WallpaperEngine.options(this@WallpaperActivity)
                    WallpaperEngine.saveOptions(this@WallpaperActivity, cur.copy(patternSubtlety = v))
                    refreshSubtlety()
                    previewView.invalidate()
                }
            }.press(12f)
            subChips[v] = chip
            subRow.addView(chip, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = px(6) })
        }
        c.addView(subRow)

        // Calligraphy Watermark chips
        c.addView(text(if (ar) "توقيع خط عربي" else "Calligraphy Watermark", 12f, col(R.color.sub)).apply {
            setPadding(0, px(10), 0, px(4))
        })
        val calChips = HashMap<String, TextView>()
        val calRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val calOpts = listOf(
            WallpaperEngine.CALLIGRAPHY_NONE to (if (ar) "بدون" else "None"),
            WallpaperEngine.CALLIGRAPHY_BISMILLAH to (if (ar) "البسملة" else "Bismillah"),
            WallpaperEngine.CALLIGRAPHY_AYAH to (if (ar) "آية اليوم" else "Daily Ayah"),
            WallpaperEngine.CALLIGRAPHY_DHIKR to (if (ar) "الذكر" else "Dhikr")
        )
        fun refreshCal() {
            val cur = WallpaperEngine.options(this).calligraphy
            for ((k, btn) in calChips) {
                val active = k == cur
                btn.setTextColor(if (active) 0xFF072A22.toInt() else col(R.color.text))
                btn.background = round(if (active) 0xFFF5C84C.toInt() else col(R.color.tonal), 12f, if (active) col(R.color.gold) else col(R.color.line))
            }
        }
        for ((k, lbl) in calOpts) {
            val chip = text(lbl, 11.5f, col(R.color.text), true).apply {
                setPadding(px(10), px(6), px(10), px(6))
                setOnClickListener {
                    val cur = WallpaperEngine.options(this@WallpaperActivity)
                    WallpaperEngine.saveOptions(this@WallpaperActivity, cur.copy(calligraphy = k))
                    refreshCal()
                    previewView.invalidate()
                }
            }.press(12f)
            calChips[k] = chip
            calRow.addView(chip, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = px(6) })
        }
        c.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(calRow)
        })

        // Lock clock safe-zone switch
        val safeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, px(10), 0, 0)
        }
        safeRow.addView(text(if (ar) "منطقة أمان ساعة القفل" else "Lock Clock Safe Zone", 13f, col(R.color.text), true), LinearLayout.LayoutParams(0, -2, 1f))
        safeRow.addView(Switch(this).apply {
            isChecked = WallpaperEngine.options(this@WallpaperActivity).lockSafeZone
            setOnCheckedChangeListener { _, checked ->
                val cur = WallpaperEngine.options(this@WallpaperActivity)
                WallpaperEngine.saveOptions(this@WallpaperActivity, cur.copy(lockSafeZone = checked))
                previewView.invalidate()
            }
        })
        c.addView(safeRow)

        refreshCustomizer()
        refreshSubtlety()
        refreshCal()
        return c
    }

    private fun updateSelectionBorders() {
        for ((id, view) in styleButtons) {
            val active = id == selectedStyle
            view.background = round(
                col(if (active) R.color.tonal else R.color.card),
                18f,
                if (active) col(R.color.gold) else col(R.color.line)
            )
        }
    }

    private fun actionButton(label: String, primary: Boolean, onTap: () -> Unit): TextView =
        text(label, 14f, if (primary) 0xFFFFFFFF.toInt() else col(R.color.emerald), true).apply {
            gravity = Gravity.CENTER
            setPadding(px(12), px(12), px(12), px(12))
            background = round(if (primary) col(R.color.emerald) else col(R.color.tonal), 16f)
            setOnClickListener { onTap() }
        }.press(16f)

    private fun applyNow(which: Int) {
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
}

class WallpaperPreviewView(c: Context) : View(c) {
    var style: String = WallpaperEngine.STYLE_GIRIH
    var showLockClock: Boolean = false

    private val thmanyahBase: Typeface = try {
        resources.getFont(com.sahl.theme.R.font.thmanyah)
    } catch (_: Exception) {
        Typeface.DEFAULT
    }
    private val thmanyahBold: Typeface = Typeface.create(thmanyahBase, Typeface.BOLD)
    private val clockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = thmanyahBold
    }
    private val bubbleInPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bubbleOutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0B5D4B.toInt() }
    private val bubbleTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = thmanyahBase }
    private val inRect = RectF()
    private val outRect = RectF()
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val nowDate = Date()

    private var cachedDay = -1
    private var cachedHijri = ""

    private fun todayHijri(): String {
        val day = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        if (day != cachedDay || cachedHijri.isEmpty()) {
            cachedDay = day
            cachedHijri = SahlHeliBoard.todayHijriString(context)
        }
        return cachedHijri
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val opts = WallpaperEngine.options(context)
        val sky = SahlPrayerData.currentSkyState(context)
        WallpaperEngine.draw(
            canvas = canvas,
            w = w,
            h = h,
            styleId = style,
            prayerPhase = sky.phase,
            context = context,
            skyState = sky,
            opts = opts
        )
        if (showLockClock) {
            val light = WallpaperEngine.isLightStyle(style, sky.phase, opts)
            val ink = if (light) 0xFF1B2A26.toInt() else 0xFFF5F2E9.toInt()
            val gold = if (light) 0xFF0B5D4B.toInt() else 0xFFF5C84C.toInt()
            clockPaint.color = ink
            clockPaint.textSize = h * 0.19f
            nowDate.time = System.currentTimeMillis()
            canvas.drawText(timeFormat.format(nowDate), w * 0.5f, h * 0.24f, clockPaint)
            clockPaint.color = gold
            clockPaint.textSize = h * 0.055f
            canvas.drawText("۞  ${todayHijri()}", w * 0.5f, h * 0.305f, clockPaint)
        }
        if (style == WallpaperEngine.STYLE_WA_DARK || style == WallpaperEngine.STYLE_WA_LIGHT) {
            val isDark = style == WallpaperEngine.STYLE_WA_DARK
            val density = resources.displayMetrics.density
            bubbleInPaint.color = if (isDark) 0xFF0E2B24.toInt() else 0xFFFFFFFF.toInt()
            val r = 14f * density
            inRect.set(w * 0.08f, h * 0.24f, w * 0.66f, h * 0.44f)
            outRect.set(w * 0.32f, h * 0.52f, w * 0.92f, h * 0.74f)
            canvas.drawRoundRect(inRect, r, r, bubbleInPaint)
            canvas.drawRoundRect(outRect, r, r, bubbleOutPaint)

            bubbleTextPaint.textSize = 12f * density
            bubbleTextPaint.color = if (isDark) 0xFFF5F2E9.toInt() else 0xFF1B2A26.toInt()
            val ar = resources.configuration.locales[0].language == "ar"
            canvas.drawText(if (ar) "السلام عليكم ۞" else "As-salamu alaykum ۞", inRect.left + 12f * density, inRect.centerY() + 4f * density, bubbleTextPaint)
            bubbleTextPaint.color = 0xFFFFFFFF.toInt()
            canvas.drawText(if (ar) "وعليكم السلام ورحمة الله" else "Wa alaykum as-salam!", outRect.left + 12f * density, outRect.centerY() + 4f * density, bubbleTextPaint)
        }
    }
}
