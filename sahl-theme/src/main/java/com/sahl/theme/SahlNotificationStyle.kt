package com.sahl.theme

import android.app.Notification
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.LruCache
import kotlin.math.roundToInt

/** Applies the Sahl frame and tint while leaving the builder's channel and content alone. */
object SahlNotificationStyle {
    private data class IconKey(val pkg: String, val glyph: Int, val config: Configuration)
    private val largeIcons = LruCache<IconKey, Bitmap>(16)

    @JvmStatic
    @JvmOverloads
    fun apply(
        context: Context,
        builder: Notification.Builder,
        smallIcon: Int = R.drawable.sahl_notification_small
    ): Notification.Builder = builder
        .setColor(context.getColor(R.color.sahl_emerald))
        .setSmallIcon(smallIcon)
        .setLargeIcon(largeIcon(context, smallIcon))

    @JvmStatic
    @JvmOverloads
    @Synchronized
    fun largeIcon(context: Context, glyph: Int = R.drawable.sahl_notification_small): Bitmap {
        val key = IconKey(context.packageName, glyph, Configuration(context.resources.configuration))
        largeIcons.get(key)?.let { return it }

        val size = (64 * context.resources.displayMetrics.density).roundToInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap).apply { scale(size / 64f, size / 64f) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = context.getColor(R.color.sahl_deep_emerald)
        }
        val frame = RectF(1.5f, 1.5f, 62.5f, 62.5f)
        canvas.drawRoundRect(frame, 16f, 16f, paint)
        paint.color = context.getColor(R.color.sahl_warm_gold)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        canvas.drawRoundRect(frame, 16f, 16f, paint)

        context.getDrawable(glyph)?.mutate()?.apply {
            setTint(Color.WHITE)
            setBounds(14, 14, 50, 50)
            draw(canvas)
        }
        largeIcons.put(key, bitmap)
        return bitmap
    }
}
