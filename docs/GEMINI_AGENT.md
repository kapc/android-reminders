# Gemini agent control (AppFunctions)

Focus Reminders exposes **on-device AppFunctions** so **Gemini on Android** can add **reminders** (with alarms) and **notes** (no alarms) without driving the UI.

## What you need

| Requirement | Why |
|-------------|-----|
| **Android 16+** (API 36+) on the phone | AppFunctions run on-device only on supported OS builds (e.g. recent Pixel with latest system image). |
| **Focus Reminders 1.2.0+** installed | Ships `addReminder` and `addNote` AppFunctions. |
| **Connected Apps developer preview** (for Gemini in production) | Google registers your app with Gemini via [Connected Console](https://developers.google.com/connected-apps). Personal sideload builds can still be verified with `adb` below. |
| **Exact alarms** allowed for the app | Agent-created reminders use the same scheduler as manual ones. |

Gemini can also **use the app UI** on some devices without any integration (system UI automation). AppFunctions are the structured, reliable path: same Room database and alarm pipeline as the Compose UI.

## Functions exposed to agents

| Function | Use when |
|----------|----------|
| `addReminder(title, triggerAtEpochMillis?)` | User wants a **notification at a time**. Title required. Omit time or pass `0` → ~30 minutes from now. |
| `addNote(title?, details?)` | User wants **text only**. At least one of title or details. Multiline details are OK. |

App-level behavior for models is in `app/src/main/res/xml/app_metadata.xml`.

## Try it without Gemini (adb)

On a device or emulator running **API 36+**, install a release or debug APK, then:

```bash
adb shell cmd app_function list-app-functions --package com.focusreminders
```

Execute (IDs come from `list`; format is `package.BaseClass#methodName`):

```bash
adb shell cmd app_function execute-app-function \
  --package com.focusreminders \
  --function 'com.focusreminders.agent.BaseFocusAgentAppFunctionService#addNote' \
  --parameters '{"title":"Groceries","details":"- milk\n- eggs"}' \
  --brief-yaml

adb shell cmd app_function execute-app-function \
  --package com.focusreminders \
  --function 'com.focusreminders.agent.BaseFocusAgentAppFunctionService#addReminder' \
  --parameters '{"title":"Stretch","triggerAtEpochMillis":0}' \
  --brief-yaml
```

## Hook up Gemini on your phone

1. **Apply** for the [Connected Apps Platform developer preview](https://developers.google.com/connected-apps) if you want Gemini to discover the app in chat (not required for `adb` testing).
2. In **Google Connected Console**, create an **Android MCP** connected app and link it to your Play listing (or a test listing).
3. Upload an **AAB** built from this project (`./gradlew :app:bundleRelease`) and complete app details (capabilities + example prompts).
4. On the phone, connect the app in **Gemini** settings when the preview is enabled for your account.

Example prompts to publish in Connected Console:

- `@Focus Reminders remind me to take vitamins tomorrow at 8am`
- `@Focus Reminders add a note titled Packing list with bullets for charger and passport`
- `Save a note in Focus Reminders: call dentist Monday`

## Implementation map

| Piece | Location |
|-------|----------|
| Agent writes (DB + alarms) | `app/src/main/java/com/focusreminders/agent/AgentDataGateway.kt` |
| AppFunctions service | `app/src/main/java/com/focusreminders/agent/BaseFocusAgentAppFunctionService.kt` |
| Manifest service | `FocusAgentAppFunctionService` (KSP-generated) in `AndroidManifest.xml` |

When Gemini support is not available on your OS build, use the app normally or ask Gemini to **open Focus Reminders** and complete the task via UI automation (device-dependent).