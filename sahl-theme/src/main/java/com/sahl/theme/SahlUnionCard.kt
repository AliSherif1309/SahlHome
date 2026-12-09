package com.sahl.theme

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.text.NumberFormat
import kotlin.math.roundToInt

/** Refresh when presenting a settings screen so newly installed apps appear immediately. */
class SahlUnionCard @JvmOverloads constructor(
    context: Context,
    private val badgeCount: (String) -> Int = { 0 },
    private val onLaunched: () -> Unit = {}
) : LinearLayout(context) {
    private val emerald = context.getColor(R.color.sahl_deep_emerald)
    private val gold = context.getColor(R.color.sahl_warm_gold)
    private val typeface = Typeface.create(resources.getFont(R.font.thmanyah), Typeface.BOLD)
    private val numberFormat = NumberFormat.getIntegerInstance(resources.configuration.locales[0])
    private val row = LinearLayout(context).apply {
        gravity = Gravity.START or Gravity.TOP
        orientation = HORIZONTAL
    }

    init {
        orientation = VERTICAL
        layoutDirection = resources.configuration.layoutDirection
        background = shape(context.getColor(R.color.sahl_union_surface), 22f)
        setPaddingRelative(dp(12f), dp(12f), dp(12f), dp(12f))
        addView(TextView(context).apply {
            text = context.getString(R.string.sahl_union_title)
            textSize = 16f
            setTextColor(gold)
            typeface = this@SahlUnionCard.typeface
            background = shape(emerald, 12f)
            setPaddingRelative(dp(10f), dp(4f), dp(10f), dp(4f))
            accessibilityHeading()
        }, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.START
            bottomMargin = dp(8f)
        })
        addView(HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(row, FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        }, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        refresh()
    }

    fun refresh() {
        val apps = SahlUnionDiscovery.discoverInstalledSahlApps(context)
        row.removeAllViews()
        visibility = if (apps.isEmpty()) GONE else VISIBLE
        apps.forEach { row.addView(tile(it)) }
    }

    private fun tile(app: SahlUnionApp): View = LinearLayout(context).apply {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        minimumWidth = dp(68f)
        setPaddingRelative(dp(6f), dp(4f), dp(6f), dp(4f))
        isFocusable = true
        foreground = RippleDrawable(ColorStateList.valueOf(0x220D9488), null, shape(Color.WHITE, 14f))
        val count = badgeCount(app.packageName)
        val countText = numberFormat.format(count)
        contentDescription = if (count > 0) {
            context.getString(R.string.sahl_union_badge_description, app.label, countText)
        } else app.label

        val frame = FrameLayout(context).apply {
            background = shape(emerald, 14f, gold)
            val glyphSize = dp(if (app.hasBadgeGlyph) 30f else 36f)
            addView(ImageView(context).apply {
                importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
                scaleType = ImageView.ScaleType.FIT_CENTER
                val icon = app.icon
                if (icon == null) {
                    setImageResource(R.drawable.sahl_notification_small)
                } else {
                    setImageDrawable(icon)
                    if (app.hasBadgeGlyph) imageTintList = ColorStateList.valueOf(Color.WHITE)
                }
            }, FrameLayout.LayoutParams(glyphSize, glyphSize, Gravity.CENTER))
            if (count > 0) {
                addView(TextView(context).apply {
                    importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
                    text = if (count > 99) numberFormat.format(99) + "+" else countText
                    textSize = 10f
                    typeface = this@SahlUnionCard.typeface
                    background = shape(gold, 8f)
                    setTextColor(emerald)
                    setPaddingRelative(dp(4f), 0, dp(4f), 0)
                }, FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END))
            }
        }
        addView(frame, LayoutParams(dp(56f), dp(56f)))
        addView(TextView(context).apply {
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            text = app.label
            textSize = 13f
            typeface = this@SahlUnionCard.typeface
            setTextColor(context.getColor(R.color.sahl_union_text))
            isSingleLine = true
            ellipsize = null
            gravity = Gravity.CENTER
            setPadding(0, dp(4f), 0, 0)
        }, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        setOnClickListener {
            if (SahlUnionDiscovery.launch(context, app.packageName)) {
                onLaunched()
            } else {
                Toast.makeText(context, context.getString(R.string.sahl_union_launch_failed, app.label), Toast.LENGTH_SHORT).show()
                refresh()
            }
        }
    }

    private fun TextView.accessibilityHeading() {
        if (android.os.Build.VERSION.SDK_INT >= 28) isAccessibilityHeading = true
    }

    private fun dp(value: Float) = (resources.displayMetrics.density * value).roundToInt()

    private fun shape(fill: Int, radius: Float, stroke: Int = 0) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = resources.displayMetrics.density * radius
        if (stroke != 0) setStroke(dp(1.5f).coerceAtLeast(1), stroke)
    }
}
