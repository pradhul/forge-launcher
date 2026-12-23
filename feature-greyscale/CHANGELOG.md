# Forge Greyscale

Versioned independently of the launcher. Current: **1.0.0** (`BuildConfig.GREYSCALE_VERSION`).

## 1.0.0

Launchable **Greyscale** entry that toggles whole-phone greyscale and exits immediately. Intended for Pixel Quick Tap (Settings > System > Gestures > Quick tap > Open app).

- **Android 15+ (API 35):** An `AutomaticZenRule` with `ZenDeviceEffects.setShouldDisplayGrayscale(true)` and `INTERRUPTION_FILTER_ALL`, so calls, notifications, alarms, and media are not silenced. Needs Do Not Disturb access (system settings).
- **Older Android:** Not supported. The launcher entry is disabled. Colour-correction / `WRITE_SECURE_SETTINGS` is not used.
- First launch without access opens the Do Not Disturb access page with a short explanation. After access is granted, the next launch toggles.
- On/off follows the platform rule state (`getAutomaticZenRuleState`), not a saved flag. Snoozed, disabled, or deleted rules are recreated or cleared as needed.
