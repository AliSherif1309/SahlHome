package com.sahl.home

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.concurrent.ConcurrentHashMap

/**
 * Live Notification Badges for Sahl 1×1 App Widgets & SahlPopupActivity:
 * Counts only real, clearable, non-summary, non-ongoing notifications per package,
 * debounces rapid notification bursts, and refreshes only ThemedIconWidget instances
 * whose bound package actually changed count.
 */
class BadgeListenerService : NotificationListenerService() {
    companion object {
        private val counts = ConcurrentHashMap<String, Int>()
        @Volatile
        private var instance: BadgeListenerService? = null

        fun countFor(pkg: String): Int = counts[pkg] ?: 0

        fun isEnabled(c: Context): Boolean {
            val flat = Settings.Secure.getString(c.contentResolver, "enabled_notification_listeners") ?: return false
            val cn = ComponentName(c, BadgeListenerService::class.java).flattenToString()
            return flat.contains(cn)
        }

        fun syncIfConnected(c: Context) {
            val inst = instance
            if (inst != null) {
                inst.scheduleRefresh(immediate = true)
            } else if (isEnabled(c)) {
                try {
                    requestRebind(ComponentName(c, BadgeListenerService::class.java))
                } catch (_: Exception) {}
            }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private val refreshRunnable = Runnable { refreshCounts() }

    private fun scheduleRefresh(immediate: Boolean = false) {
        handler.removeCallbacks(refreshRunnable)
        if (immediate) {
            handler.post(refreshRunnable)
        } else {
            handler.postDelayed(refreshRunnable, 400L)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        scheduleRefresh(immediate = true)
    }

    override fun onListenerDisconnected() {
        handler.removeCallbacks(refreshRunnable)
        instance = null
        val oldPkgs = counts.keys.toSet()
        counts.clear()
        if (oldPkgs.isNotEmpty()) {
            try { SahlWidgets.updateThemedIconsForPackages(applicationContext, oldPkgs) } catch (_: Exception) {}
        }
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        handler.removeCallbacks(refreshRunnable)
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        scheduleRefresh()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        scheduleRefresh()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?, rankingMap: RankingMap?, reason: Int) {
        scheduleRefresh()
    }

    private fun isRealUnreadNotification(sbn: StatusBarNotification, rankingMap: RankingMap?): Boolean {
        if (sbn.isOngoing || !sbn.isClearable) return false
        val n = sbn.notification ?: return false
        val ignoreFlags = Notification.FLAG_ONGOING_EVENT or
            Notification.FLAG_FOREGROUND_SERVICE or
            Notification.FLAG_NO_CLEAR or
            Notification.FLAG_GROUP_SUMMARY
        if ((n.flags and ignoreFlags) != 0) return false
        val cat = n.category
        if (cat == Notification.CATEGORY_PROGRESS ||
            cat == Notification.CATEGORY_SERVICE ||
            cat == Notification.CATEGORY_STATUS ||
            cat == Notification.CATEGORY_SYSTEM
        ) return false
        if (rankingMap != null) {
            val r = Ranking()
            if (rankingMap.getRanking(sbn.key, r)) {
                if (r.importance <= android.app.NotificationManager.IMPORTANCE_MIN) return false
            }
        }
        return true
    }

    fun refreshCounts() {
        try {
            val active = activeNotifications ?: emptyArray()
            val rankingMap = try { currentRanking } catch (_: Exception) { null }
            val newMap = HashMap<String, Int>()
            for (sbn in active) {
                if (!isRealUnreadNotification(sbn, rankingMap)) continue
                val n = sbn.notification ?: continue
                val num = if (n.number > 1) n.number else 1
                newMap[sbn.packageName] = (newMap[sbn.packageName] ?: 0) + num
            }

            val changed = HashSet<String>()
            val allKeys = HashSet<String>(counts.keys).apply { addAll(newMap.keys) }
            for (k in allKeys) {
                val oldVal = counts[k] ?: 0
                val newVal = newMap[k] ?: 0
                if (oldVal != newVal) changed.add(k)
            }

            if (changed.isNotEmpty()) {
                counts.clear()
                counts.putAll(newMap)
                SahlWidgets.updateThemedIconsForPackages(applicationContext, changed)
            }
        } catch (_: Exception) {
            val oldPkgs = counts.keys.toSet()
            counts.clear()
            if (oldPkgs.isNotEmpty()) {
                try { SahlWidgets.updateThemedIconsForPackages(applicationContext, oldPkgs) } catch (_: Exception) {}
            }
        }
    }
}
