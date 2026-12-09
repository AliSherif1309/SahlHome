package com.sahl.home

import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Sahl Wallpaper Engine:
 * Renders procedural 4K emerald & gold wallpapers at exact screen or 2160x3840 resolution,
 * applies them to Home/Lock screen via WallpaperManager, exports 4K PNGs, and drives
 * the Sahl Prayer Sky Live Wallpaper Service.
 */
object WallpaperEngine {
    const val STYLE_GIRIH = "girih"
    const val STYLE_DUSK = "dusk"
    const val STYLE_CREAM = "cream"
    const val STYLE_QIBLA = "qibla"
    const val STYLE_MIHRAB_LOCK = "mihrab_lock"
    const val STYLE_NOOR_LOCK = "noor_lock"
    const val STYLE_WA_DARK = "wa_dark"
    const val STYLE_WA_LIGHT = "wa_light"
    const val STYLE_PRAYER_SKY = "prayer_sky"

    const val PALETTE_EMERALD = "emerald"
    const val PALETTE_AMOLED = "amoled"
    const val PALETTE_SAPPHIRE = "sapphire"
    const val PALETTE_SAND = "sand"

    const val CALLIGRAPHY_NONE = ""
    const val CALLIGRAPHY_BISMILLAH = "bismillah"
    const val CALLIGRAPHY_AYAH = "ayah"
    const val CALLIGRAPHY_DHIKR = "dhikr"

    data class StyleInfo(val id: String, val titleRes: Int, val descRes: Int, val isLight: Boolean)

    data class WallpaperOptions(
        val palette: String = PALETTE_EMERALD,
        val patternSubtlety: Float = 1.0f,
        val lockSafeZone: Boolean = false,
        val calligraphy: String = CALLIGRAPHY_NONE,
        val parallax: Boolean = true
    )

    val styles = listOf(
        StyleInfo(STYLE_GIRIH, R.string.wp_girih, R.string.wp_girih_d, false),
        StyleInfo(STYLE_DUSK, R.string.wp_dusk, R.string.wp_dusk_d, false),
        StyleInfo(STYLE_CREAM, R.string.wp_cream, R.string.wp_cream_d, true),
        StyleInfo(STYLE_QIBLA, R.string.wp_qibla, R.string.wp_qibla_d, false),
        StyleInfo(STYLE_MIHRAB_LOCK, R.string.wp_mihrab_lock, R.string.wp_mihrab_lock_d, false),
        StyleInfo(STYLE_NOOR_LOCK, R.string.wp_noor_lock, R.string.wp_noor_lock_d, false),
        StyleInfo(STYLE_WA_DARK, R.string.wp_wa_dark, R.string.wp_wa_dark_d, false),
        StyleInfo(STYLE_WA_LIGHT, R.string.wp_wa_light, R.string.wp_wa_light_d, true)
    )

    fun currentStyle(c: Context): String = Sahl.prefs(c).getString("wp_style", STYLE_GIRIH) ?: STYLE_GIRIH
    fun setCurrentStyle(c: Context, styleId: String) = Sahl.prefs(c).edit().putString("wp_style", styleId).apply()

    fun options(c: Context): WallpaperOptions {
        val p = Sahl.prefs(c)
        return WallpaperOptions(
            palette = p.getString("wp_palette", PALETTE_EMERALD) ?: PALETTE_EMERALD,
            patternSubtlety = p.getFloat("wp_subtlety", 1.0f).coerceIn(0f, 1f),
            lockSafeZone = p.getBoolean("wp_lock_safe", false),
            calligraphy = p.getString("wp_calligraphy", CALLIGRAPHY_NONE) ?: CALLIGRAPHY_NONE,
            parallax = p.getBoolean("wp_parallax", true)
        )
    }

    fun saveOptions(c: Context, opts: WallpaperOptions) {
        Sahl.prefs(c).edit()
            .putString("wp_palette", opts.palette)
            .putFloat("wp_subtlety", opts.patternSubtlety.coerceIn(0f, 1f))
            .putBoolean("wp_lock_safe", opts.lockSafeZone)
            .putString("wp_calligraphy", opts.calligraphy)
            .putBoolean("wp_parallax", opts.parallax)
            .apply()
    }

    fun currentPrayerPhase(c: Context? = null): Int = SahlPrayerData.currentSkyState(c).phase

    fun isLightStyle(styleId: String, phase: Int = currentPrayerPhase(), opts: WallpaperOptions = WallpaperOptions()): Boolean {
        if (opts.palette == PALETTE_AMOLED || opts.palette == PALETTE_SAPPHIRE) return false
        return when (styleId) {
            STYLE_CREAM, STYLE_WA_LIGHT -> true
            STYLE_PRAYER_SKY -> phase == 1 || phase == 2
            else -> false
        }
    }

    private fun skyPaletteForPhase(phase: Int): IntArray = when (phase) {
        0 -> intArrayOf(0xFF0B1D24.toInt(), 0xFF164A41.toInt(), 0xFF061411.toInt())
        1 -> intArrayOf(0xFFFAF8F2.toInt(), 0xFFE4EEE9.toInt(), 0xFFD8E6DF.toInt())
        2 -> intArrayOf(0xFFEFECE1.toInt(), 0xFFD5E5DC.toInt(), 0xFFC5DBD0.toInt())
        3 -> intArrayOf(0xFF091D18.toInt(), 0xFF12463A.toInt(), 0xFF061411.toInt())
        else -> intArrayOf(0xFF071210.toInt(), 0xFF0C2B24.toInt(), 0xFF050F0C.toInt())
    }

    private fun scaleAlpha(color: Int, factor: Float): Int {
        val a = (((color ushr 24) and 0xFF) * factor.coerceIn(0f, 1f)).toInt().coerceIn(0, 255)
        return (color and 0x00FFFFFF) or (a shl 24)
    }

    private fun blendArgb(from: Int, to: Int, fraction: Float): Int {
        val inverse = 1f - fraction
        fun blend(start: Int, end: Int) = (start * inverse + end * fraction).toInt()
        return Color.argb(
            blend(Color.alpha(from), Color.alpha(to)),
            blend(Color.red(from), Color.red(to)),
            blend(Color.green(from), Color.green(to)),
            blend(Color.blue(from), Color.blue(to))
        )
    }

    /** Renders the given Sahl wallpaper onto any Canvas of size (w x h). */
    fun draw(
        canvas: Canvas,
        w: Float,
        h: Float,
        styleId: String,
        prayerPhase: Int = currentPrayerPhase(),
        context: Context? = null,
        skyState: SahlPrayerData.SkyPhaseState = SahlPrayerData.SkyPhaseState(prayerPhase, prayerPhase, 0f),
        opts: WallpaperOptions = if (context != null) options(context) else WallpaperOptions(),
        parallaxOffset: Float = 0.5f,
        hijriDay: Int = SahlPrayerData.hijriDayOfMonth()
    ) {
        val effectivePhase = skyState.phase
        val light = isLightStyle(styleId, effectivePhase, opts)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val pxShift = if (opts.parallax) (parallaxOffset - 0.5f) * w else 0f

        // 1. Background gradient (respecting palette preset & smooth Prayer Sky blending)
        if (opts.palette == PALETTE_AMOLED && styleId != STYLE_PRAYER_SKY) {
            bgPaint.shader = LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(0xFF000000.toInt(), 0xFF060606.toInt(), 0xFF000000.toInt()),
                floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
            )
        } else if (opts.palette == PALETTE_SAPPHIRE && styleId != STYLE_PRAYER_SKY) {
            bgPaint.shader = LinearGradient(
                0f, 0f, 0f, h,
                intArrayOf(0xFF040A18.toInt(), 0xFF0B1F42.toInt(), 0xFF050D1E.toInt()),
                floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
            )
        } else if (opts.palette == PALETTE_SAND && styleId != STYLE_PRAYER_SKY) {
            val cols = if (styleId == STYLE_CREAM || styleId == STYLE_WA_LIGHT) {
                intArrayOf(0xFFFAF4E8.toInt(), 0xFFF1E5CE.toInt(), 0xFFE5D4B5.toInt())
            } else {
                intArrayOf(0xFF1A140E.toInt(), 0xFF2D2218.toInt(), 0xFF140F0B.toInt())
            }
            bgPaint.shader = LinearGradient(0f, 0f, 0f, h, cols, floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        } else {
            when (styleId) {
                STYLE_PRAYER_SKY -> {
                    val c1 = skyPaletteForPhase(skyState.phase)
                    val c2 = skyPaletteForPhase(skyState.nextPhase)
                    val blended = IntArray(3) { idx ->
                        blendArgb(c1[idx], c2[idx], skyState.blend)
                    }
                    bgPaint.shader = LinearGradient(0f, 0f, 0f, h, blended, floatArrayOf(0f, 0.65f, 1f), Shader.TileMode.CLAMP)
                }
                STYLE_GIRIH -> {
                    bgPaint.shader = RadialGradient(
                        w * 0.5f, h * 0.42f, max(w, h) * 0.75f,
                        intArrayOf(0xFF144E40.toInt(), 0xFF0B352B.toInt(), 0xFF061A15.toInt()),
                        floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                    )
                }
                STYLE_DUSK -> {
                    bgPaint.shader = LinearGradient(
                        0f, 0f, 0f, h,
                        intArrayOf(0xFF071412.toInt(), 0xFF0D2F27.toInt(), 0xFF15493D.toInt(), 0xFF081B16.toInt()),
                        floatArrayOf(0f, 0.45f, 0.75f, 1f), Shader.TileMode.CLAMP
                    )
                }
                STYLE_CREAM -> {
                    bgPaint.shader = LinearGradient(
                        0f, 0f, 0f, h,
                        intArrayOf(0xFFFAF8F2.toInt(), 0xFFF4F1E6.toInt(), 0xFFE4EEE9.toInt()),
                        floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP
                    )
                }
                STYLE_QIBLA -> {
                    bgPaint.shader = RadialGradient(
                        w * 0.5f, h * 0.65f, max(w, h) * 0.75f,
                        intArrayOf(0xFF1B5E4D.toInt(), 0xFF0C2D25.toInt(), 0xFF071310.toInt()),
                        floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
                    )
                }
                STYLE_MIHRAB_LOCK -> {
                    bgPaint.shader = LinearGradient(
                        0f, 0f, 0f, h,
                        intArrayOf(0xFF04100D.toInt(), 0xFF08241D.toInt(), 0xFF114639.toInt(), 0xFF071814.toInt()),
                        floatArrayOf(0f, 0.34f, 0.68f, 1f), Shader.TileMode.CLAMP
                    )
                }
                STYLE_NOOR_LOCK -> {
                    bgPaint.shader = LinearGradient(
                        0f, 0f, 0f, h,
                        intArrayOf(0xFF040D11.toInt(), 0xFF082026.toInt(), 0xFF0E3934.toInt(), 0xFF061613.toInt()),
                        floatArrayOf(0f, 0.36f, 0.72f, 1f), Shader.TileMode.CLAMP
                    )
                }
                STYLE_WA_DARK -> {
                    bgPaint.shader = LinearGradient(
                        0f, 0f, 0f, h,
                        intArrayOf(0xFF061712.toInt(), 0xFF0A261E.toInt(), 0xFF071C16.toInt()),
                        floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
                    )
                }
                STYLE_WA_LIGHT -> {
                    bgPaint.shader = LinearGradient(
                        0f, 0f, 0f, h,
                        intArrayOf(0xFFF4F1E6.toInt(), 0xFFEBEFE9.toInt(), 0xFFE4EEE9.toInt()),
                        floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                    )
                }
            }
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        val baseStrokeGold = if (light) 0x290B5D4B else 0x38D4AF37
        val strokeGold = scaleAlpha(baseStrokeGold, opts.patternSubtlety)
        val accentGold = if (light) 0x52B88922 else 0x62F5C84C

        // 2. Islamic 12-fold Girih Rosette
        if (opts.patternSubtlety > 0.02f && styleId != STYLE_NOOR_LOCK && styleId != STYLE_WA_DARK && styleId != STYLE_WA_LIGHT) {
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                color = strokeGold
                strokeWidth = max(1.5f, w / 360f)
            }
            val cx = w * 0.5f + pxShift * 0.04f
            val cy = when {
                styleId == STYLE_MIHRAB_LOCK -> h * 0.63f
                opts.lockSafeZone -> h * 0.56f
                styleId == STYLE_DUSK -> h * 0.30f
                else -> h * 0.44f
            }
            val baseR = if (styleId == STYLE_MIHRAB_LOCK || opts.lockSafeZone) w * 0.34f else w * 0.42f
            val folds = 12

            for (ring in 1..3) {
                val r = baseR * (ring * 0.33f)
                canvas.drawCircle(cx, cy, r, linePaint)
                val path = Path()
                for (i in 0 until folds) {
                    val a1 = (i * 2.0 * Math.PI) / folds
                    val a2 = ((i + 2) * 2.0 * Math.PI) / folds
                    val a3 = ((i + 0.5) * 2.0 * Math.PI) / folds
                    val x1 = cx + (cos(a1) * r * 0.65f).toFloat()
                    val y1 = cy + (sin(a1) * r * 0.65f).toFloat()
                    val x3 = cx + (cos(a3) * r).toFloat()
                    val y3 = cy + (sin(a3) * r).toFloat()
                    val x2 = cx + (cos(a2) * r * 0.65f).toFloat()
                    val y2 = cy + (sin(a2) * r * 0.65f).toFloat()
                    path.moveTo(x1, y1)
                    path.lineTo(x3, y3)
                    path.lineTo(x2, y2)
                }
                canvas.drawPath(path, linePaint)
            }
        }

        // 3. Desert Dusk Dunes & Real Lunar Phase Moon
        if (styleId == STYLE_DUSK || styleId == STYLE_PRAYER_SKY) {
            val mx = w * 0.5f + pxShift * 0.06f
            val my = if (opts.lockSafeZone) h * 0.44f else h * 0.28f
            val mr = w * 0.055f
            val moonColor = if (light) 0xFFD4AF37.toInt() else 0xFFF5C84C.toInt()
            drawLunarMoon(canvas, mx, my, mr, hijriDay, moonColor)

            val duneY = floatArrayOf(h * 0.68f, h * 0.77f, h * 0.86f)
            val duneAmp = floatArrayOf(h * 0.04f, h * 0.05f, h * 0.035f)
            val duneCol = when {
                opts.palette == PALETTE_AMOLED -> intArrayOf(0xFF0A0A0A.toInt(), 0xFF060606.toInt(), 0xFF020202.toInt())
                opts.palette == PALETTE_SAPPHIRE -> intArrayOf(0xFF0D2348.toInt(), 0xFF091936.toInt(), 0xFF050E20.toInt())
                opts.palette == PALETTE_SAND && !light -> intArrayOf(0xFF3A2B1D.toInt(), 0xFF281D13.toInt(), 0xFF18110B.toInt())
                light -> intArrayOf(0xFFD5E5DC.toInt(), 0xFFC2DBD0.toInt(), 0xFF0B5D4B.toInt())
                else -> intArrayOf(0xFF0E392F.toInt(), 0xFF0A2922.toInt(), 0xFF061814.toInt())
            }
            val duneFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.FILL }
            val duneEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                color = accentGold
                strokeWidth = max(2f, w / 280f)
            }
            for (i in 0..2) {
                val y = duneY[i]
                val amp = duneAmp[i]
                val layerShift = pxShift * (0.04f * (i + 1))
                val p = Path().apply {
                    moveTo(-w * 0.1f, y)
                    cubicTo(w * 0.32f + layerShift, y - amp, w * 0.68f + layerShift, y + amp, w * 1.1f, y - amp * 0.5f)
                    lineTo(w * 1.1f, h)
                    lineTo(-w * 0.1f, h)
                    close()
                }
                duneFill.color = duneCol[i]
                canvas.drawPath(p, duneFill)

                val edge = Path().apply {
                    moveTo(-w * 0.1f, y)
                    cubicTo(w * 0.32f + layerShift, y - amp, w * 0.68f + layerShift, y + amp, w * 1.1f, y - amp * 0.5f)
                }
                canvas.drawPath(edge, duneEdge)
            }
        }

        // 4. Mihrab Arch Frame (skipped on lock-screen depth and WhatsApp chat styles)
        if (styleId != STYLE_MIHRAB_LOCK && styleId != STYLE_NOOR_LOCK && styleId != STYLE_WA_DARK && styleId != STYLE_WA_LIGHT) {
            val archPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                color = accentGold
                strokeWidth = max(2f, w / 250f)
            }
            val archW = w * 0.78f
            val archLeft = (w - archW) * 0.5f
            val archRight = archLeft + archW
            val archTop = if (opts.lockSafeZone) h * 0.35f else h * 0.075f
            val archShoulder = archTop + h * 0.135f
            val archPath = Path().apply {
                moveTo(archLeft, h * 0.92f)
                lineTo(archLeft, archShoulder)
                quadTo(archLeft, archTop + (archShoulder - archTop) * 0.38f, w * 0.5f, archTop)
                quadTo(archRight, archTop + (archShoulder - archTop) * 0.38f, archRight, archShoulder)
                lineTo(archRight, h * 0.92f)
            }
            canvas.drawPath(archPath, archPaint)
        }

        // 5. Qibla Horizon Compass Motif (uses real Qibla bearing from SahlAdhan / location)
        if (styleId == STYLE_QIBLA) {
            val qx = w * 0.5f
            val qy = h * 0.65f
            val qr = w * 0.24f
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                color = 0x99F5C84C.toInt()
                strokeWidth = max(2f, w / 240f)
            }
            canvas.drawCircle(qx, qy, qr, ringPaint)

            // Cardinal tick marks (N/E/S/W)
            for (deg in listOf(0f, 90f, 180f, 270f)) {
                val rad = Math.toRadians(deg.toDouble() - 90.0)
                val ix = qx + (cos(rad) * qr * 0.90f).toFloat()
                val iy = qy + (sin(rad) * qr * 0.90f).toFloat()
                val ox = qx + (cos(rad) * qr * 1.04f).toFloat()
                val oy = qy + (sin(rad) * qr * 1.04f).toFloat()
                canvas.drawLine(ix, iy, ox, oy, ringPaint)
            }

            val qiblaDeg = SahlPrayerData.qiblaBearingDegrees(context)
            canvas.save()
            canvas.translate(qx, qy)
            canvas.rotate(qiblaDeg)
            val arrow = Path().apply {
                moveTo(0f, -qr * 0.92f)
                lineTo(w * 0.035f, -qr * 0.50f)
                lineTo(0f, -qr * 0.62f)
                lineTo(-w * 0.035f, -qr * 0.50f)
                close()
            }
            val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.FILL
                color = 0xFFF5C84C.toInt()
            }
            canvas.drawPath(arrow, arrowPaint)
            canvas.restore()
        }

        // 6. Mihrab Depth Lock (Clean upper 34% for lock clock + glowing lower Mihrab arch & fanous lantern)
        if (styleId == STYLE_MIHRAB_LOCK) {
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w * 0.5f, h * 0.54f, w * 0.48f,
                    intArrayOf(0x38F5C84C, 0x12D4AF37, 0x00000000),
                    floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(w * 0.5f, h * 0.54f, w * 0.48f, glowPaint)

            val outerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                color = 0x99F5C84C.toInt()
                strokeWidth = max(2.5f, w / 210f)
            }
            val innerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                color = 0x48D4AF37
                strokeWidth = max(1.5f, w / 340f)
            }
            for ((scale, p) in listOf(0.76f to outerStroke, 0.66f to innerStroke)) {
                val aw = w * scale
                val al = (w - aw) * 0.5f
                val ar = al + aw
                val aTop = if (scale > 0.7f) h * 0.35f else h * 0.385f
                val aShoulder = aTop + h * 0.12f
                val path = Path().apply {
                    moveTo(al, h * 0.94f)
                    lineTo(al, aShoulder)
                    quadTo(al, aTop + (aShoulder - aTop) * 0.36f, w * 0.5f, aTop)
                    quadTo(ar, aTop + (aShoulder - aTop) * 0.36f, ar, aShoulder)
                    lineTo(ar, h * 0.94f)
                }
                canvas.drawPath(path, p)
            }

            // Hanging Fanous lantern from apex
            val lx = w * 0.5f
            val lTop = h * 0.35f
            val lBodyTop = h * 0.44f
            val lBodyBot = h * 0.505f
            canvas.drawLine(lx, lTop, lx, lBodyTop, outerStroke)
            val lantern = Path().apply {
                moveTo(lx, lBodyTop)
                lineTo(lx + w * 0.036f, lBodyTop + h * 0.02f)
                lineTo(lx + w * 0.028f, lBodyBot)
                lineTo(lx - w * 0.028f, lBodyBot)
                lineTo(lx - w * 0.036f, lBodyTop + h * 0.02f)
                close()
            }
            val lanternFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.FILL
                color = 0xCCF5C84C.toInt()
            }
            canvas.drawPath(lantern, lanternFill)
        }

        // 7. Noor Crescent Lock (Clean upper 32% for lock clock + starfield, real lunar phase & dunes)
        if (styleId == STYLE_NOOR_LOCK) {
            val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.FILL
                color = 0x77F5C84C
            }
            val stars = arrayOf(
                0.15f to 0.12f, 0.84f to 0.14f, 0.24f to 0.38f, 0.77f to 0.36f,
                0.12f to 0.54f, 0.88f to 0.52f, 0.34f to 0.46f, 0.68f to 0.44f,
                0.20f to 0.65f, 0.80f to 0.63f
            )
            for ((sx, sy) in stars) {
                canvas.drawCircle(w * sx + pxShift * 0.03f, h * sy, max(1.5f, w / 280f), starPaint)
            }

            drawLunarMoon(canvas, w * 0.5f + pxShift * 0.06f, h * 0.50f, w * 0.11f, hijriDay, 0xFFF5C84C.toInt())

            val duneY = floatArrayOf(h * 0.74f, h * 0.82f, h * 0.90f)
            val duneAmp = floatArrayOf(h * 0.035f, h * 0.045f, h * 0.03f)
            val duneCol = when (opts.palette) {
                PALETTE_AMOLED -> intArrayOf(0xFF0A0A0A.toInt(), 0xFF060606.toInt(), 0xFF020202.toInt())
                PALETTE_SAPPHIRE -> intArrayOf(0xFF0D2348.toInt(), 0xFF091936.toInt(), 0xFF050E20.toInt())
                else -> intArrayOf(0xFF0C342C.toInt(), 0xFF08251F.toInt(), 0xFF051512.toInt())
            }
            val duneFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.FILL }
            val duneEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                color = 0x66F5C84C
                strokeWidth = max(2f, w / 260f)
            }
            for (i in 0..2) {
                val y = duneY[i]
                val amp = duneAmp[i]
                val p = Path().apply {
                    moveTo(0f, y)
                    cubicTo(w * 0.30f, y - amp, w * 0.70f, y + amp, w, y - amp * 0.4f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                duneFill.color = duneCol[i]
                canvas.drawPath(p, duneFill)
                val edge = Path().apply {
                    moveTo(0f, y)
                    cubicTo(w * 0.30f, y - amp, w * 0.70f, y + amp, w, y - amp * 0.4f)
                }
                canvas.drawPath(edge, duneEdge)
            }
        }

        // 8. Sahl WhatsApp Chat Doodle Pattern (delicate 8-fold Islamic stars, diamonds & crescents)
        if ((styleId == STYLE_WA_DARK || styleId == STYLE_WA_LIGHT) && opts.patternSubtlety > 0.02f) {
            val isDarkWa = styleId == STYLE_WA_DARK
            val patPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                color = scaleAlpha(if (isDarkWa) 0x1AF5C84C else 0x160B5D4B, opts.patternSubtlety)
                strokeWidth = max(1.4f, w / 420f)
            }
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.FILL
                color = scaleAlpha(if (isDarkWa) 0x1CD4AF37 else 0x140B5D4B, opts.patternSubtlety)
            }
            val step = w / 5.5f
            val rStar = step * 0.20f
            var row = 0
            var y = step * 0.5f
            while (y < h + step) {
                val xOffset = if (row % 2 == 1) step * 0.5f else 0f
                var col = 0
                var x = -step * 0.25f + xOffset
                while (x < w + step) {
                    if ((row + col) % 2 == 0) {
                        val s = rStar
                        canvas.drawRect(x - s, y - s, x + s, y + s, patPaint)
                        canvas.save()
                        canvas.translate(x, y)
                        canvas.rotate(45f)
                        canvas.drawRect(-s, -s, s, s, patPaint)
                        canvas.restore()
                        canvas.drawCircle(x, y, s * 0.22f, dotPaint)
                    } else {
                        val s = rStar * 0.72f
                        val p = Path().apply {
                            moveTo(x, y - s)
                            lineTo(x + s, y)
                            lineTo(x, y + s)
                            lineTo(x - s, y)
                            close()
                        }
                        canvas.drawPath(p, patPaint)
                    }
                    x += step
                    col++
                }
                y += step * 0.92f
                row++
            }
        }

        // 9. Optional Subtle Arabic Calligraphy Watermark
        if (opts.calligraphy.isNotEmpty() && styleId != STYLE_WA_DARK && styleId != STYLE_WA_LIGHT) {
            val phrase = when (opts.calligraphy) {
                CALLIGRAPHY_BISMILLAH -> "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
                CALLIGRAPHY_AYAH -> IslamicHomeData.todayAyah().ar
                CALLIGRAPHY_DHIKR -> IslamicHomeData.currentDhikr().ar
                else -> ""
            }
            if (phrase.isNotEmpty()) {
                val calPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textAlign = Paint.Align.CENTER
                    color = if (light) 0x550B5D4B else 0x66F5C84C
                    textSize = if (phrase.length > 35) w * 0.036f else w * 0.048f
                    if (context != null) {
                        typeface = try {
                            Typeface.create(context.resources.getFont(com.sahl.theme.R.font.thmanyah), Typeface.BOLD)
                        } catch (_: Exception) {
                            Typeface.DEFAULT_BOLD
                        }
                    }
                }
                val wy = when (styleId) {
                    STYLE_DUSK, STYLE_PRAYER_SKY, STYLE_NOOR_LOCK -> h * 0.62f
                    else -> h * 0.80f
                }
                canvas.drawText(phrase, w * 0.5f, wy, calPaint)
            }
        }
    }

    /** Draws the moon reflecting the true Hijri lunar day (1..30). */
    private fun drawLunarMoon(canvas: Canvas, mx: Float, my: Float, mr: Float, hijriDay: Int, color: Int) {
        val day = hijriDay.coerceIn(1, 30)
        // Full moon window (13..16): soft radial glow + full disc
        if (day in 13..16) {
            val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    mx, my, mr * 1.9f,
                    intArrayOf(scaleAlpha(color, 0.35f), scaleAlpha(color, 0.08f), 0x00000000),
                    floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(mx, my, mr * 1.9f, glow)
            val fullPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                this.color = color
            }
            canvas.drawCircle(mx, my, mr, fullPaint)
            return
        }

        val moonLayer = canvas.saveLayer(mx - mr * 1.4f, my - mr * 1.4f, mx + mr * 1.4f, my + mr * 1.4f, null)
        val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = color
        }
        canvas.drawCircle(mx, my, mr, moonPaint)
        moonPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)

        // Waxing (1..12): cutout shifts from slight offset (thin hilal) to far left (gibbous)
        // Waning (17..30): cutout shifts from far right (gibbous) to slight right offset (thin waning hilal)
        val (dx, dy, cutR) = if (day < 13) {
            val t = (day - 1) / 12f // 0 on day 1 -> 1 on day 13
            val shift = mr * (0.28f + t * 1.25f)
            Triple(-shift, -mr * (0.18f - t * 0.12f), mr * (0.94f - t * 0.08f))
        } else {
            val t = (30 - day) / 14f // 1 on day 17 -> 0 on day 30
            val shift = mr * (0.28f + t * 1.25f)
            Triple(shift, -mr * (0.18f - t * 0.12f), mr * (0.94f - t * 0.08f))
        }
        canvas.drawCircle(mx + dx, my + dy, cutR, moonPaint)
        moonPaint.xfermode = null
        canvas.restoreToCount(moonLayer)
    }

    /** Creates a Bitmap of the requested Sahl wallpaper style. */
    fun renderBitmap(width: Int, height: Int, styleId: String, context: Context? = null): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val sky = SahlPrayerData.currentSkyState(context)
        val opts = if (context != null) options(context) else WallpaperOptions()
        draw(
            canvas = canvas,
            w = width.toFloat(),
            h = height.toFloat(),
            styleId = styleId,
            prayerPhase = sky.phase,
            context = context,
            skyState = sky,
            opts = opts
        )
        return bmp
    }

    /** Applies the Sahl wallpaper to Home Screen, Lock Screen, or Both. */
    fun applyWallpaper(c: Context, styleId: String, which: Int): Boolean {
        val dm = c.resources.displayMetrics
        val w = max(1080, dm.widthPixels)
        val h = max(2400, dm.heightPixels)
        val bmp = renderBitmap(w, h, styleId, c)
        return try {
            val wm = WallpaperManager.getInstance(c)
            wm.setBitmap(bmp, null, true, which)
            setCurrentStyle(c, styleId)
            true
        } catch (_: Exception) {
            false
        } finally {
            if (!bmp.isRecycled) bmp.recycle()
        }
    }

    /** Exports a 2160x3840 4K PNG wallpaper into Pictures/SahlWallpapers. */
    fun save4KToGallery(c: Context, styleId: String): Boolean {
        val bmp = renderBitmap(2160, 3840, styleId, c)
        return try {
            val name = "Sahl_Wallpaper_${styleId}_4K_${System.currentTimeMillis()}.png"
            val cv = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= 29) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/SahlWallpapers")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = c.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv) ?: return false
            c.contentResolver.openOutputStream(uri)?.use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (Build.VERSION.SDK_INT >= 29) {
                cv.clear()
                cv.put(MediaStore.Images.Media.IS_PENDING, 0)
                c.contentResolver.update(uri, cv, null, null)
            }
            true
        } catch (_: Exception) {
            false
        } finally {
            if (!bmp.isRecycled) bmp.recycle()
        }
    }
}

/**
 * Android Live Wallpaper Service:
 * Automatically shifts the phone wallpaper palette across the user's real 5 daily prayer windows
 * with smooth transitions, real Hijri lunar phase, and subtle home-screen scroll parallax.
 */
class SahlLiveWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = PrayerSkyEngine()

    private inner class PrayerSkyEngine : Engine() {
        private var visible = false
        private var xOffset = 0.5f
        private var tickRegistered = false

        private val timeTickReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (visible) drawFrame()
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (visible) {
                registerTick()
                drawFrame()
            } else {
                unregisterTick()
            }
        }

        override fun onOffsetsChanged(
            xOffset: Float,
            yOffset: Float,
            xOffsetStep: Float,
            yOffsetStep: Float,
            xPixelOffset: Int,
            yPixelOffset: Int
        ) {
            super.onOffsetsChanged(xOffset, yOffset, xOffsetStep, yOffsetStep, xPixelOffset, yPixelOffset)
            if (this.xOffset != xOffset) {
                this.xOffset = xOffset
                if (visible && WallpaperEngine.options(applicationContext).parallax) {
                    drawFrame()
                }
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            drawFrame()
        }

        override fun onSurfaceRedrawNeeded(holder: SurfaceHolder) {
            super.onSurfaceRedrawNeeded(holder)
            drawFrame()
        }

        override fun onDestroy() {
            unregisterTick()
            super.onDestroy()
        }

        private fun registerTick() {
            if (tickRegistered) return
            try {
                val filter = IntentFilter(Intent.ACTION_TIME_TICK)
                if (Build.VERSION.SDK_INT >= 33) {
                    registerReceiver(timeTickReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    registerReceiver(timeTickReceiver, filter)
                }
                tickRegistered = true
            } catch (_: Exception) {
            }
        }

        private fun unregisterTick() {
            if (!tickRegistered) return
            try {
                unregisterReceiver(timeTickReceiver)
            } catch (_: Exception) {
            }
            tickRegistered = false
        }

        private fun drawFrame() {
            val holder = surfaceHolder ?: return
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) {
                    val ctx = applicationContext
                    val sky = SahlPrayerData.currentSkyState(ctx)
                    val opts = WallpaperEngine.options(ctx)
                    WallpaperEngine.draw(
                        canvas = canvas,
                        w = canvas.width.toFloat(),
                        h = canvas.height.toFloat(),
                        styleId = WallpaperEngine.STYLE_PRAYER_SKY,
                        prayerPhase = sky.phase,
                        context = ctx,
                        skyState = sky,
                        opts = opts,
                        parallaxOffset = xOffset
                    )
                }
            } catch (_: Exception) {
            } finally {
                if (canvas != null) {
                    try { holder.unlockCanvasAndPost(canvas) } catch (_: Exception) {}
                }
            }
        }
    }
}
