package com.sahl.theme

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.view.View
import android.widget.RemoteViews

/** Shared notification templates. Callers own channels, permission, IDs and actions. */
object SahlNotificationKit {
    const val EMERALD = 0xFF0B5D4B.toInt()
    const val GOLD = 0xFFF5C84C.toInt()

    enum class Urgency { NORMAL, HIGHLIGHT, URGENT }
    enum class Status { TODAY, HABIT, OVERDUE }
    data class Action(val label: CharSequence, val intent: PendingIntent)
    data class Item(val text: CharSequence, val status: Status)
    data class Content(
        val title: CharSequence,
        val text: CharSequence,
        val status: CharSequence = "",
        val urgency: Urgency = Urgency.NORMAL,
        val fallbackTitle: CharSequence = title,
        val fallbackText: CharSequence = text
    ) {
        init { require(title.isNotBlank() && fallbackTitle.isNotBlank()) }
    }

    sealed class LiveState {
        /** Base is elapsedRealtime milliseconds, not wall-clock time. */
        data class Timer(val base: Long, val countDown: Boolean = true, val running: Boolean = true) : LiveState()
        data class Progress(val value: Int, val max: Int = 100, val indeterminate: Boolean = false) : LiveState() {
            init { require(max > 0 && value in 0..max) }
        }
    }

    internal fun validateActions(count: Int, live: Boolean = false) {
        require(count in 0..(if (live) 2 else 3))
    }
    internal fun visibleRows(total: Int): Int = total.coerceAtMost(5)
    internal fun overflow(total: Int): Int = (total - visibleRows(total)).coerceAtLeast(0)
    internal fun usesChronometer(state: LiveState): Boolean = state is LiveState.Timer

    private val rowIds = intArrayOf(R.id.sahl_notif_row_1, R.id.sahl_notif_row_2, R.id.sahl_notif_row_3, R.id.sahl_notif_row_4, R.id.sahl_notif_row_5)
    private val dotIds = intArrayOf(R.id.sahl_notif_dot_1, R.id.sahl_notif_dot_2, R.id.sahl_notif_dot_3, R.id.sahl_notif_dot_4, R.id.sahl_notif_dot_5)
    private val itemIds = intArrayOf(R.id.sahl_notif_item_1, R.id.sahl_notif_item_2, R.id.sahl_notif_item_3, R.id.sahl_notif_item_4, R.id.sahl_notif_item_5)

    private fun optional(view: RemoteViews, id: Int, text: CharSequence) {
        view.setTextViewText(id, text)
        view.setViewVisibility(id, if (text.isBlank()) View.GONE else View.VISIBLE)
    }

    private fun accent(content: Content): Int = when (content.urgency) {
        Urgency.NORMAL -> 0xFFE1F0E9.toInt()
        Urgency.HIGHLIGHT -> GOLD
        Urgency.URGENT -> 0xFFF18D95.toInt()
    }

    private fun header(context: Context, layout: Int, content: Content): RemoteViews =
        RemoteViews(context.packageName, layout).apply {
            setTextViewText(R.id.sahl_notif_title, content.title)
            optional(this, R.id.sahl_notif_subtitle, content.text)
            optional(this, R.id.sahl_notif_status, content.status)
            setTextColor(R.id.sahl_notif_status, accent(content))
        }

    private fun builder(
        context: Context,
        channelId: String,
        smallIcon: Int,
        content: Content,
        expanded: RemoteViews,
        actions: List<Action>
    ): Notification.Builder =
        Notification.Builder(context, channelId)
            .setSmallIcon(smallIcon)
            .setColor(GOLD)
            .setContentTitle(content.fallbackTitle)
            .setContentText(content.fallbackText)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setStyle(Notification.DecoratedCustomViewStyle())
            .setCustomContentView(header(context, R.layout.sahl_notif_collapsed, content))
            .setCustomBigContentView(expanded)
            .apply {
                for (action in actions) {
                    addAction(Notification.Action.Builder(null, action.label, action.intent).build())
                }
            }

    fun buildAlert(context: Context, channelId: String, smallIcon: Int, content: Content,
                   highlight: CharSequence = "", detail: CharSequence = "", actions: List<Action> = emptyList()): Notification.Builder {
        validateActions(actions.size)
        val view = header(context, R.layout.sahl_notif_expanded_alert, content)
        optional(view, R.id.sahl_notif_highlight, highlight)
        if (content.urgency == Urgency.URGENT) view.setTextColor(R.id.sahl_notif_highlight, accent(content))
        optional(view, R.id.sahl_notif_detail, detail)
        return builder(context, channelId, smallIcon, content, view, actions)
    }

    fun buildBriefing(context: Context, channelId: String, smallIcon: Int, content: Content,
                      items: List<Item>, actions: List<Action> = emptyList()): Notification.Builder {
        validateActions(actions.size)
        val view = header(context, R.layout.sahl_notif_expanded_briefing, content)
        for (i in rowIds.indices) {
            val item = items.getOrNull(i)
            view.setViewVisibility(rowIds[i], if (item == null) View.GONE else View.VISIBLE)
            if (item != null) {
                view.setTextViewText(itemIds[i], item.text)
                view.setImageViewResource(dotIds[i], when (item.status) {
                    Status.TODAY -> R.drawable.dot_sahl_emerald
                    Status.HABIT -> R.drawable.dot_sahl_gold
                    Status.OVERDUE -> R.drawable.dot_sahl_coral
                })
            }
        }
        val extra = overflow(items.size)
        optional(view, R.id.sahl_notif_overflow, if (extra > 0) context.getString(R.string.sahl_notif_overflow, extra) else "")
        return builder(context, channelId, smallIcon, content, view, actions)
    }

    fun buildLive(context: Context, channelId: String, smallIcon: Int, content: Content,
                  state: LiveState, detail: CharSequence = "", actions: List<Action> = emptyList()): Notification.Builder {
        validateActions(actions.size, true)
        val view = header(context, R.layout.sahl_notif_expanded_live, content)
        view.setViewVisibility(R.id.sahl_notif_chronometer, if (usesChronometer(state)) View.VISIBLE else View.GONE)
        view.setViewVisibility(R.id.sahl_notif_progress, if (usesChronometer(state)) View.GONE else View.VISIBLE)
        when (state) {
            is LiveState.Timer -> {
                view.setChronometer(R.id.sahl_notif_chronometer, state.base, null, state.running)
                view.setChronometerCountDown(R.id.sahl_notif_chronometer, state.countDown)
            }
            is LiveState.Progress -> view.setProgressBar(R.id.sahl_notif_progress, state.max, state.value, state.indeterminate)
        }
        optional(view, R.id.sahl_notif_detail, detail)
        return builder(context, channelId, smallIcon, content, view, actions).setOnlyAlertOnce(true).setOngoing(true)
    }
}
