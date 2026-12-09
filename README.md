<div align="center">

<img src="docs/banner.svg" alt="Sahl Theme · ثيم وخلفيات سهل" width="100%"/>

<br/><br/>

[![Download APK](https://img.shields.io/github/v/release/AliSherif1309/SahlHome?label=Download%20APK&color=0B5D4B&style=for-the-badge)](https://github.com/AliSherif1309/SahlHome/releases/latest)
[![Build Status](https://img.shields.io/github/actions/workflow/status/AliSherif1309/SahlHome/build.yml?label=Build&color=1E8A70&style=for-the-badge)](https://github.com/AliSherif1309/SahlHome/actions)
![Bilingual](https://img.shields.io/badge/Language-Arabic%20%26%20English-D4AF37?style=for-the-badge)
![Privacy](https://img.shields.io/badge/Privacy-Offline%20%26%20Ad-Free-073D32?style=for-the-badge)

</div>

---

## ✨ Highlights

| Feature | What it gives you |
|---|---|
| 🎨 **4K Sahl Wallpapers** | Four procedural emerald & gold themes (Emerald Girih, Doha Dusk, Daylight Cream, Qibla Horizon) plus a Prayer Sky Live Wallpaper. |
| 🕰️ **Analog & Digital Clocks** | Classic 2×2 emerald & gold analog clock with 24h digital dial, plus a 4×2 digital clock with Hijri & Gregorian dates. |
| 🕌 **Islamic Sanctuary & Union Hub** | Daily Quranic Ayah, Morning & Evening Adhkar, and live Next Prayer countdown right on your home screen. |
| ✨ **Badgeless Icons & Popups** | Wrap any app in Sahl's emerald & gold seal without corner badges, or pin floating Sahl App folders with live notification counts. |

---

## 📲 Install in Seconds

1. Tap **[Download Latest APK](https://github.com/AliSherif1309/SahlHome/releases/latest)** above.
2. Open the downloaded `.apk` file on your Android phone to install.
3. **Sahl Theme** checks for new versions automatically so you stay up to date in one tap.

---

## 🌿 The Sahl Apps Family · عائلة تطبيقات سهل

A calm, ad-free, bilingual (**Arabic & English**) suite of everyday Android apps crafted in **Emerald & Gold**:

[🕌 Sahl Adhan](https://github.com/AliSherif1309/SahlAdhan) · [🧭 Sahl Qibla](https://github.com/AliSherif1309/SahlQibla) · [📞 Sahl Phone](https://github.com/AliSherif1309/SahlPhone) · [👤 Sahl Contacts](https://github.com/AliSherif1309/SahlContacts) · [💬 Sahl Messages](https://github.com/AliSherif1309/SahlMessages) · [📷 Sahl Camera](https://github.com/AliSherif1309/SahlCamera) · [🖼️ Sahl Gallery](https://github.com/AliSherif1309/SahlGallery) · [📁 Sahl Files](https://github.com/AliSherif1309/SahlFiles) · [📄 Sahl PDF](https://github.com/AliSherif1309/SahlPDF) · [🛠️ Sahl Tools](https://github.com/AliSherif1309/SahlTools) · [☁️ Sahl Sync](https://github.com/AliSherif1309/SahlSync) · [📺 Sahl TV](https://github.com/AliSherif1309/SahlTV-Launcher)

## Sahl Union onboarding

1. Add the shared `:sahl-theme` Android library to the app.
2. Declare Union visibility and register the exported launcher activity.
3. Localize the app’s short label in `values` and `values-ar`.
4. Add `SahlUnionCard` to Settings and call `SahlNotificationStyle.apply` in the notification builder.
5. Record the app in [union-catalog.json](union-catalog.json) for the family inventory.

Point Gradle at the `sahl-theme` directory in a SahlHome source checkout. Keep the root
`union-catalog.json` beside that directory because the module packages it for legacy discovery.
Declare the `com.android.library` plugin in the root build with the same version as
`com.android.application`. The module uses Kotlin, Java 17, and Android API 26+.

```kotlin
// settings.gradle.kts
include(":sahl-theme")
project(":sahl-theme").projectDir = file("../SahlHome/sahl-theme")

// app/build.gradle.kts
dependencies {
    implementation(project(":sahl-theme"))
}
```

Add the query at manifest level. The library includes the same query and launcher visibility
in its manifest, so both entries merge into consuming apps.

```xml
<queries>
    <intent>
        <action android:name="com.sahl.action.UNION_APP" />
    </intent>
</queries>
```

Add the following inside the app’s existing exported launcher activity, alongside its
`MAIN` / `LAUNCHER` filter. Use `android:resource` for localized strings. The order defaults to
`100` and equal priorities sort alphabetically in the displaying app’s language. Omitting the
badge uses the app’s launcher icon. Omitting the short label uses the localized activity label.

```xml
<intent-filter>
    <action android:name="com.sahl.action.UNION_APP" />
</intent-filter>
<meta-data android:name="com.sahl.union.short_label"
    android:resource="@string/union_short_label" />
<meta-data android:name="com.sahl.union.order"
    android:value="100" />
<meta-data android:name="com.sahl.union.badge_icon"
    android:resource="@drawable/ic_notification_small" />
```

For example, use `Phone` and `الهاتف` in `union_short_label`. Keep the short label as the
standalone app noun. Add the card inside the settings container using the activity’s localized
context. If the settings view stays alive across installs, call `unionCard.refresh()` in `onResume`.

```kotlin
import com.sahl.theme.SahlUnionCard

val unionCard = SahlUnionCard(this)
settingsContainer.addView(unionCard)
```

In `NotificationHelper`, apply the style to the builder after choosing a notification channel.
Use your app’s white vector or omit the last argument to use the included Sahl glyph.

```kotlin
import com.sahl.theme.SahlNotificationStyle

val builder = SahlNotificationStyle.apply(
    context, Notification.Builder(context, channelId), R.drawable.ic_notification_small
)
```

Copy the [24 dp white-on-transparent vector](sahl-theme/src/main/res/drawable/sahl_notification_small.xml)
as the pattern for status-bar glyphs. The helper uses the same glyph in the framed notification
bitmap. The [adaptive icon reference](sahl-theme/src/main/res/mipmap-anydpi-v26/sahl_adaptive_icon.xml)
shows the deep-emerald background, framed foreground, and monochrome launcher layer.

Once an app ships this consumer once, it discovers future installed apps through the intent
filter without an update. Older releases without the consumer still need that first update.
Legacy catalog aliases cover the rollout for apps that have yet to register. Union discovery
controls what appears in the launcher row. Access to shared app data continues to use the
existing signature permission.

Run the pull request checks locally with Gradle 8.9, Java 17, and Android SDK 35.

```sh
gradle :sahl-theme:testDebugUnitTest :sahl-theme:lintDebug :app:lintDebug :app:assembleDebug
```


## Signature notifications

Create a notification channel and request notification permission when required before posting.
The shared kit returns a platform builder. Use a white monochrome drawable and localized text.
The caller owns notification IDs, content intents, action PendingIntents, timer lifecycle, and cancellation.
RemoteViews use native system typography.

```kotlin
import com.sahl.theme.SahlNotificationKit
import com.sahl.theme.SahlNotificationKit.Content
import com.sahl.theme.SahlNotificationKit.Item
import com.sahl.theme.SahlNotificationKit.Status
import com.sahl.theme.SahlNotificationKit.LiveState

 // SahlTasks: daily briefing
val tasks = SahlNotificationKit.buildBriefing(context, channelId, smallIcon,
    Content("Today", "Your daily tasks", "2 tasks"),
    listOf(Item("Review report", Status.TODAY), Item("Pay bill", Status.OVERDUE)))
// SahlAdhan: countdown (elapsedRealtime, not wall-clock)
val adhan = SahlNotificationKit.buildLive(context, channelId, smallIcon,
    Content("Next prayer", "Maghrib"),
    LiveState.Timer(android.os.SystemClock.elapsedRealtime() + 60_000))
// SahlVoice: completion alert
val voice = SahlNotificationKit.buildAlert(context, channelId, smallIcon,
    Content("Dictation", "Transcription complete"), highlight = "Ready")
```

Import nested types explicitly (Content, Item, Status, LiveState) if needed.
Set a content intent and post the built notification using NotificationManager.
The compact view is 56dp; expanded content is subject to the system shade's size limits.
