package com.sahl.theme

import android.app.Notification
import android.content.Context

/** Applies the Sahl small icon and emerald accent while leaving the builder's channel and content alone. */
object SahlNotificationStyle {
    const val EMERALD = 0xFF0B5D4B.toInt()
    const val GOLD = 0xFFF5C84C.toInt()

    @JvmStatic
    @JvmOverloads
    fun apply(
        @Suppress("UNUSED_PARAMETER") context: Context,
        builder: Notification.Builder,
        smallIcon: Int = R.drawable.sahl_notification_small
    ): Notification.Builder = builder
        .setSmallIcon(smallIcon)
        .setColor(EMERALD)
}
