# Focus Reminders on Pixel Watch

Focus Reminders is a **phone app only** (no Wear OS module today). On a paired Pixel Watch, alerts show up through **notification mirroring** from your phone—not from a separate watch app.

## What works today (no extra install on the watch)

When your Pixel phone and Pixel Watch are paired and notification sync is on:

1. At the scheduled time, the **phone** runs `ReminderScheduler` → `ReminderAlarmReceiver` → `ReminderAlertService`.
2. The phone plays the **loud looping alarm** (up to ~30 seconds), vibrates, shows a **full-screen** `ReminderAlertActivity`, and posts a **high-importance** alarm-category notification with a **Dismiss** action.
3. That notification is **bridged to the watch** (if allowed in settings). On the watch you typically get:
   - A card with title **Reminder** and the reminder text (`BigTextStyle` for longer titles)
   - **Dismiss** on the notification (watch or phone shade) stops the **foreground alert** on the phone; it does **not** mark the reminder done in the database (only **Dismiss** on the phone’s full-screen UI marks it done—today’s behavior)
   - Tap the card → opens the alert UI **on the phone** (`contentIntent` + Wearable hint intent)

You only install Focus Reminders on the **phone** (Play Store, release APK, or debug sideload via `adb` on the phone). **You do not sideload this APK onto the watch** for the default experience—the watch mirrors phone notifications.

## What does *not* happen on the watch (limitations)

| Phone behavior | On Pixel Watch |
|----------------|----------------|
| Full-screen alarm UI (`ReminderAlertActivity`, turn screen on) | **No** full-screen alarm activity on the watch |
| 30s alarm sound via `MediaPlayer` + `USAGE_ALARM` | Sound is on the **phone**; watch may **vibrate** and show the notification only (depends on watch sound settings) |
| Channel `setBypassDnd(true)` on phone | Watch **Do Not Disturb** / bedtime is separate; you can still silence mirrored notifications |
| `AlarmManager.setExactAndAllowWhileIdle` on phone | **No** independent exact alarms on the watch; alert timing follows the **phone** (phone off, dead battery, or aggressive battery kill can delay or miss alerts) |
| Foreground service + wake lock on phone | Mirroring requires Bluetooth/link to phone during the alert |

Treat the watch as a **remote display and Dismiss control** for the phone’s alert, not a standalone alarm clock.

## Pixel Watch & phone settings (recommended)

### On the phone

1. **Focus Reminders**
   - Allow **Notifications** (Android 13+).
   - Allow **Alarms & reminders** (exact alarm).
   - **Settings → Apps → Focus Reminders → Notifications → Reminders** — keep **High** / allow sound and vibration.
   - Avoid restricting the app in **Battery** (unrestricted or standard, not forced deep sleep during reminders).

2. **Pixel / Android**
   - If you use full-screen alerts over the lock screen: **Settings → Apps → Focus Reminders →** allow **Display over other apps** / **Full screen intents** if prompted (Android 14+).

### On the watch

1. **Google Pixel Watch app** on the phone → **Notifications**:
   - Turn on mirroring for the paired watch.
   - Ensure **Focus Reminders** is **allowed** (not blocked).

2. **On the watch**: **Settings → Apps & notifications → App notifications** — confirm Focus Reminders is allowed.

3. **Sound & vibration**: If you want a haptic nudge on the wrist, enable vibration for notifications; watch speaker alarm volume does not replace the phone’s 30s alarm loop.

4. **DND / Bedtime**: If reminders must break through, allow the mirrored notification category or disable DND during test windows (phone DND bypass does not fully control watch DND).

### Quick test

1. On the phone, create a reminder **2–3 minutes** ahead.
2. Lock the phone (watch connected).
3. When it fires, confirm: phone full-screen + sound; watch shows the mirrored card; **Dismiss** on either device stops the phone alert.

## Distribution: Play Store vs sideload

| Install target | What to do |
|----------------|------------|
| **Pixel phone** | Play Store (when published), release APK, or `adb install` debug build on the phone |
| **Pixel Watch** | **Nothing** for mirroring-only — no Focus Reminders watch APK exists |
| **Future Wear companion** | Would be a **separate** watch APK (Play Store watch listing or `adb install` to watch) — not required today |

## Architecture options (developer roadmap)

### Phase 0 — Zero extra code (current + notification polish)

**Status:** Phone notifications use alarm category, high-importance channel, DND bypass on the channel, public lock-screen visibility, **Dismiss** action, `contentIntent`, and `WearableExtender` hint intent for watch tap-to-open-on-phone.

**Your work:** Settings above + optional Play Store release on phone only.

**Outcome:** Reliable mirrored reminders; alarm strength stays on the phone.

### Phase 1 — Richer bridged UX (phone-only changes)

Small follow-ups without a `:wear` module:

- Optional second action **Open on phone** (explicit label for watch users).
- `MessagingStyle` only if you add threaded replies—usually unnecessary for one-shot reminders.
- Ensure notification icon is **white silhouette** on alpha (better on round displays).

**Effort:** Hours. **Watch install:** still phone only.

### Phase 2 — Wear OS companion module

Add `wear/` with **Wear OS 3+** app:

- **Data Layer** (`WearableListenerService`): sync upcoming `Reminder` ids, titles, `triggerAtMillis` from phone Room DB.
- **Complication** or **Tile**: next reminder countdown.
- **Optional** standalone scheduling on watch for “glance + buzz” (still weaker than phone alarm unless you invest in watch-side `AlarmManager` + haptics).

**Effort:** Days to weeks. **Distribution:** phone APK + **separate** watch APK on Play (same applicationId with wear variant) or sideload watch debug build.

### Phase 3 — Hybrid (best UX for power users)

- Phone remains source of truth for loud alerts and persistence.
- Watch shows synced list + “Fire now” / **Dismiss** sync via Data Layer.
- Tapping a watch item triggers **open full alert on phone** (`RemoteActivityHelper` / `DataLayer` message) when the phone is reachable.

**Effort:** Largest; best when you want wrist list + phone alarm combo.

## Implementation reference (phone)

| Piece | Role |
|-------|------|
| `ReminderNotifications` | Channel `reminder_alarms`, `IMPORTANCE_HIGH`, alarm sound, bypass DND |
| `ReminderAlertService` | Foreground notification, sound, vibration, 30s cap, watch-bridge metadata |
| `ReminderAlertActivity` | Phone-only full-screen dismiss UI |
| `ReminderScheduler` | Exact alarms on phone only |

For questions or Phase 2 scaffolding, track in the main [README](../README.md).