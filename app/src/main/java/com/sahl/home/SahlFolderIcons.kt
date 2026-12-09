package com.sahl.home

/** Preserve existing stored identifiers for backwards-compatible folder backups. */
internal object SahlFolderIcons {
    val entries = listOf(
        Triple("۞", R.drawable.ic_apps, R.string.legacy_emblem_apps),
        Triple("🕌", R.drawable.ic_sahl_mosque, R.string.legacy_emblem_prayer),
        Triple("📖", R.drawable.ic_sahl_book, R.string.legacy_emblem_book),
        Triple("📞", R.drawable.ic_call, R.string.legacy_emblem_phone),
        Triple("📷", R.drawable.ic_photo, R.string.legacy_emblem_media),
        Triple("🛠️", R.drawable.ic_tune, R.string.legacy_emblem_tools),
        Triple("⭐", R.drawable.ic_star, R.string.legacy_emblem_star),
        Triple("🌙", R.drawable.ic_sahl_moon, R.string.legacy_emblem_moon)
    )
    fun drawable(value: String?): Int = entries.firstOrNull { it.first == value }?.second ?: R.drawable.ic_apps
}
