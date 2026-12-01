package com.sahl.home

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import org.json.JSONArray
import org.json.JSONObject

/**
 * Sahl Icon Styler Pro & Badgeless 1×1 Home Screen Icon Pinning:
 *  - Draws the gold border right on the outer edge of the chosen shape (Squircle / Circle / Rounded Square)
 *  - Offers 3 Icon Styles: Fill, Gold Glyph on Emerald, Emerald Seal
 *  - FIFO pending-pin queue (120s TTL) so back-to-back pins never collide
 *  - Custom folder emblems & batch refresh for all pinned 1×1 icons
 */
object SahlThemeShortcuts {

    const val ICON_STYLE_FILL = 0
    const val ICON_STYLE_SEAL = 1
    const val ICON_STYLE_GOLD_TINT = 2

    const val ICON_SHAPE_SQUIRCLE = 0
    const val ICON_SHAPE_CIRCLE = 1
    const val ICON_SHAPE_ROUNDED = 2

    private const val PENDING_TTL_MS = 120_000L

    data class PendingIconConfig(
        val type: String,
        val pkg: String,
        val act: String,
        val label: String,
        val folderId: String,
        val showLabel: Boolean,
        val styleMode: Int,
        val shapeMode: Int,
        val emblem: String
    )

    fun defaultShowLabel(c: Context): Boolean = Sahl.prefs(c).getBoolean("icon_show_label", true)
    fun setDefaultShowLabel(c: Context, show: Boolean) = Sahl.prefs(c).edit().putBoolean("icon_show_label", show).apply()

    fun defaultIconStyle(c: Context): Int = Sahl.prefs(c).getInt("icon_style_mode", ICON_STYLE_FILL)
    fun setDefaultIconStyle(c: Context, mode: Int) = Sahl.prefs(c).edit().putInt("icon_style_mode", mode).apply()

    fun defaultIconShape(c: Context): Int = Sahl.prefs(c).getInt("icon_shape", ICON_SHAPE_SQUIRCLE).coerceIn(0, 2)
    fun setDefaultIconShape(c: Context, shape: Int) = Sahl.prefs(c).edit().putInt("icon_shape", shape.coerceIn(0, 2)).apply()

    fun defaultDockableMode(c: Context): Boolean = Sahl.prefs(c).getBoolean("icon_dockable_mode", false)
    fun setDefaultDockableMode(c: Context, dockable: Boolean) = Sahl.prefs(c).edit().putBoolean("icon_dockable_mode", dockable).apply()

    private fun radiusForShape(shapeMode: Int): Float = when (shapeMode) {
        ICON_SHAPE_CIRCLE -> 92f
        ICON_SHAPE_ROUNDED -> 26f
        else -> 44f
    }

    /**
     * Renders a 192x192 Bitmap where the gold border is on the exact outer edge of the chosen shape.
     */
    fun createSahlSealIconBitmap(
        inner: Drawable?,
        glyphText: String? = null,
        styleMode: Int = ICON_STYLE_FILL,
        shapeMode: Int = ICON_SHAPE_SQUIRCLE
    ): Bitmap {
        val size = 192
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val margin = 4f
        val radius = radiusForShape(shapeMode)
        val shapeRect = RectF(margin, margin, size - margin, size - margin)
        val clipPath = Path().apply {
            addRoundRect(shapeRect, radius, radius, Path.Direction.CW)
        }

        // 1. Deep Emerald Radial Background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                size * 0.5f, size * 0.35f, size * 0.78f,
                0xFF136E56.toInt(), 0xFF07352A.toInt(), Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(shapeRect, radius, radius, bgPaint)

        // 2. Draw inner app icon or folder glyph
        if (inner != null) {
            when (styleMode) {
                ICON_STYLE_FILL -> {
                    val save = canvas.save()
                    canvas.clipPath(clipPath)
                    if (inner is AdaptiveIconDrawable) {
                        val expand = (size * 0.18f).toInt()
                        inner.background?.let { bg ->
                            bg.setBounds(-expand, -expand, size + expand, size + expand)
                            bg.draw(canvas)
                        }
                        inner.foreground?.let { fg ->
                            fg.setBounds(-expand, -expand, size + expand, size + expand)
                            fg.draw(canvas)
                        }
                    } else {
                        inner.setBounds(4, 4, size - 4, size - 4)
                        inner.draw(canvas)
                    }
                    canvas.restoreToCount(save)
                }
                ICON_STYLE_GOLD_TINT -> {
                    val layer = canvas.saveLayer(shapeRect, null)
                    if (inner is AdaptiveIconDrawable && inner.foreground != null) {
                        val fg = inner.foreground
                        val expand = (size * 0.12f).toInt()
                        fg.setBounds(-expand, -expand, size + expand, size + expand)
                        fg.draw(canvas)
                    } else {
                        val pad = 34
                        inner.setBounds(pad, pad, size - pad, size - pad)
                        inner.draw(canvas)
                    }
                    val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = 0xFFF5C84C.toInt()
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
                    }
                    canvas.drawRect(shapeRect, tintPaint)
                    canvas.restoreToCount(layer)
                }
                else -> {
                    val save = canvas.save()
                    val innerRect = RectF(30f, 30f, size - 30f, size - 30f)
                    val innerR = if (shapeMode == ICON_SHAPE_CIRCLE) 66f else 28f
                    val innerClip = Path().apply { addRoundRect(innerRect, innerR, innerR, Path.Direction.CW) }
                    canvas.clipPath(innerClip)
                    inner.setBounds(30, 30, size - 30, size - 30)
                    inner.draw(canvas)
                    canvas.restoreToCount(save)
                }
            }
        } else if (!glyphText.isNullOrEmpty()) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFF5C84C.toInt()
                textSize = if (glyphText.length > 1) 64f else 76f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
            val y = size * 0.5f - (textPaint.descent() + textPaint.ascent()) * 0.5f
            canvas.drawText(glyphText, size * 0.5f, y, textPaint)
        }

        // 3. Signature Gold Border on the outer edge
        val borderInset = 6.5f
        val borderRect = RectF(borderInset, borderInset, size - borderInset, size - borderInset)
        val borderRadius = if (shapeMode == ICON_SHAPE_CIRCLE) 89.5f else (radius - 2f).coerceAtLeast(16f)
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 6f
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                intArrayOf(0xFFF7D36A.toInt(), 0xFFD4AF37.toInt(), 0xFFB88922.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(borderRect, borderRadius, borderRadius, goldPaint)

        // Top Gold Crown Dot
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.FILL
            color = 0xFFF7D36A.toInt()
        }
        canvas.drawCircle(size * 0.5f, borderInset, 5.5f, dotPaint)

        return bmp
    }

    /** Enqueues a Pending configuration in FIFO order (120s TTL) so concurrent pins never collide. */
    @Synchronized
    fun enqueuePendingIconConfig(c: Context, cfg: PendingIconConfig) {
        val p = Sahl.prefs(c)
        val now = System.currentTimeMillis()
        val raw = p.getString("pending_icon_queue", "[]") ?: "[]"
        val oldArr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        val newArr = JSONArray()
        for (i in 0 until oldArr.length()) {
            val o = oldArr.optJSONObject(i) ?: continue
            if (now - o.optLong("ts", 0L) < PENDING_TTL_MS) {
                newArr.put(o)
            }
        }
        newArr.put(JSONObject().apply {
            put("type", cfg.type)
            put("pkg", cfg.pkg)
            put("act", cfg.act)
            put("label", cfg.label)
            put("folder", cfg.folderId)
            put("showLabel", cfg.showLabel)
            put("styleMode", cfg.styleMode)
            put("shapeMode", cfg.shapeMode)
            put("emblem", cfg.emblem)
            put("ts", now)
        })
        p.edit().putString("pending_icon_queue", newArr.toString()).commit()
    }

    @Synchronized
    fun dequeuePendingIconConfig(c: Context): PendingIconConfig? {
        val p = Sahl.prefs(c)
        val now = System.currentTimeMillis()
        val raw = p.getString("pending_icon_queue", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { return null }
        var match: PendingIconConfig? = null
        val remaining = JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (now - o.optLong("ts", 0L) >= PENDING_TTL_MS) continue
            if (match == null) {
                match = PendingIconConfig(
                    type = o.optString("type", "folder"),
                    pkg = o.optString("pkg", ""),
                    act = o.optString("act", ""),
                    label = o.optString("label", "Sahl"),
                    folderId = o.optString("folder", "all_sahl"),
                    showLabel = o.optBoolean("showLabel", defaultShowLabel(c)),
                    styleMode = o.optInt("styleMode", defaultIconStyle(c)),
                    shapeMode = o.optInt("shapeMode", defaultIconShape(c)),
                    emblem = o.optString("emblem", "۞").ifBlank { "۞" }
                )
            } else {
                remaining.put(o)
            }
        }
        p.edit().putString("pending_icon_queue", remaining.toString()).commit()
        return match
    }

    /** Binds a specific appWidgetId to the given app or folder and its display preferences. */
    fun bindWidgetId(
        c: Context,
        appWidgetId: Int,
        type: String,
        pkg: String,
        activity: String,
        label: String,
        folderId: String,
        showLabel: Boolean,
        styleMode: Int,
        shapeMode: Int = defaultIconShape(c),
        emblem: String = "۞"
    ) {
        Sahl.prefs(c).edit()
            .putString("ti_${appWidgetId}_type", type)
            .putString("ti_${appWidgetId}_pkg", pkg)
            .putString("ti_${appWidgetId}_act", activity)
            .putString("ti_${appWidgetId}_label", label)
            .putString("ti_${appWidgetId}_folder", folderId)
            .putBoolean("ti_${appWidgetId}_show_label", showLabel)
            .putInt("ti_${appWidgetId}_style_mode", styleMode)
            .putInt("ti_${appWidgetId}_shape", shapeMode)
            .putString("ti_${appWidgetId}_emblem", emblem.ifBlank { "۞" })
            .commit()
    }

    /** Removes all orphaned preferences when a 1×1 ThemedIconWidget is deleted from the home screen. */
    fun unbindWidgetId(c: Context, appWidgetId: Int) {
        val prefix = "ti_${appWidgetId}_"
        val p = Sahl.prefs(c)
        val ed = p.edit()
        for (k in p.all.keys) {
            if (k.startsWith(prefix)) ed.remove(k)
        }
        ed.apply()
    }

    /** Updates all pinned ThemedIconWidgets with the current global style, shape, and label visibility. */
    fun refreshAllPinnedIcons(c: Context) {
        val showLbl = defaultShowLabel(c)
        val style = defaultIconStyle(c)
        val shape = defaultIconShape(c)
        val awm = AppWidgetManager.getInstance(c)
        val ids = awm.getAppWidgetIds(ComponentName(c, ThemedIconWidget::class.java))
        val ed = Sahl.prefs(c).edit()
        for (id in ids) {
            ed.putBoolean("ti_${id}_show_label", showLbl)
            ed.putInt("ti_${id}_style_mode", style)
            ed.putInt("ti_${id}_shape", shape)
        }
        ed.commit()
        SahlWidgets.updateThemedIconsOnly(c)
    }

    fun pinThemedAppIconNoBadge(c: Context, pkg: String, activity: String, label: String): Boolean {
        val showLbl = defaultShowLabel(c)
        val style = defaultIconStyle(c)
        val shape = defaultIconShape(c)
        if (defaultDockableMode(c)) {
            val sm = c.getSystemService(android.content.pm.ShortcutManager::class.java) ?: return false
            if (!sm.isRequestPinShortcutSupported) return false
            val appIcon = try { c.packageManager.getApplicationIcon(pkg) } catch (_: Exception) { null }
            val bmp = createSahlSealIconBitmap(appIcon, if (appIcon == null) "۞" else null, style, shape)
            val launchIntent = Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(ComponentName(pkg, activity))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val info = android.content.pm.ShortcutInfo.Builder(c, "sahl_dock_${pkg}_${System.currentTimeMillis()}")
                .setShortLabel(if (showLbl) label.take(18) else " ")
                .setLongLabel(label)
                .setIcon(android.graphics.drawable.Icon.createWithBitmap(bmp))
                .setIntent(launchIntent)
                .build()
            return sm.requestPinShortcut(info, null)
        }
        enqueuePendingIconConfig(
            c,
            PendingIconConfig("app", pkg, activity, label, "", showLbl, style, shape, "۞")
        )
        return try {
            val awm = AppWidgetManager.getInstance(c)
            if (awm.isRequestPinAppWidgetSupported) {
                awm.requestPinAppWidget(ComponentName(c, ThemedIconWidget::class.java), Bundle(), null)
            } else false
        } catch (_: Exception) {
            false
        }
    }

    fun pinFolderIconNoBadge(c: Context, folderId: String, title: String): Boolean {
        val showLbl = defaultShowLabel(c)
        val style = defaultIconStyle(c)
        val shape = defaultIconShape(c)
        val emblem = IslamicHomeData.folders(c).firstOrNull { it.id == folderId }?.emblem ?: "۞"
        if (defaultDockableMode(c)) {
            val sm = c.getSystemService(android.content.pm.ShortcutManager::class.java) ?: return false
            if (!sm.isRequestPinShortcutSupported) return false
            val bmp = createSahlSealIconBitmap(null, emblem, style, shape)
            val popupIntent = Intent(c, SahlPopupActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                putExtra("folder", folderId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val info = android.content.pm.ShortcutInfo.Builder(c, "sahl_dfolder_${folderId}_${System.currentTimeMillis()}")
                .setShortLabel(if (showLbl) title.take(18) else " ")
                .setLongLabel(title)
                .setIcon(android.graphics.drawable.Icon.createWithBitmap(bmp))
                .setIntent(popupIntent)
                .build()
            return sm.requestPinShortcut(info, null)
        }
        enqueuePendingIconConfig(
            c,
            PendingIconConfig("folder", "", "", title, folderId, showLbl, style, shape, emblem)
        )
        return try {
            val awm = AppWidgetManager.getInstance(c)
            if (awm.isRequestPinAppWidgetSupported) {
                awm.requestPinAppWidget(ComponentName(c, ThemedIconWidget::class.java), Bundle(), null)
            } else false
        } catch (_: Exception) {
            false
        }
    }

    fun requestPinWidget(c: Context, providerClass: Class<*>): Boolean = try {
        val awm = AppWidgetManager.getInstance(c)
        if (awm.isRequestPinAppWidgetSupported) {
            awm.requestPinAppWidget(ComponentName(c, providerClass), null, null)
        } else {
            false
        }
    } catch (_: Exception) {
        false
    }
}
