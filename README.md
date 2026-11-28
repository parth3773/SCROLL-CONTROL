# Scroll Control AI

**Scroll Control AI** is a 100% free, privacy-first, offline-capable Android Digital Wellbeing, Social Media Scroll Tracker, App Locker, and Smart Focus Mode application built with Kotlin, Jetpack Compose, Material 3, Room Database, DataStore, UsageStatsManager, Foreground Services, and Android AccessibilityService.

No subscriptions. No ads. No accounts. No cloud uploads.

---

## Key Features

1. **Social Media Scroll Tracker (Color-Coded)**
   - **Instagram**: Reels (Red), Stories (Pink), Feed Posts (Purple)
   - **YouTube**: Shorts (Green), Videos (Blue)
   - **Facebook**: Reels (Cyan), Stories (Teal), Feed Posts (Orange), Videos (Indigo)
   - **Threads**: Posts (Violet)
   - **X / Twitter**: Posts (Sky Blue)
   - **Reddit**: Posts (Orange)
   - **Snapchat**: Stories (Yellow), Spotlight (Gold)
   - Uses `AccessibilityService` UI node inspection & content-signature deduplication (`Detected` vs `~Est.` badge when apps hide accessibility labels).

2. **Daily Content Limits & Full-Screen Lock**
   - Customizable daily limits per content category.
   - Immediately displays `LockScreenActivity` when a limit is exceeded, showing today's total count and a live countdown until midnight reset.

3. **Advanced App Locker**
   - Configure any installed launchable app with:
     1. Intended daily minutes
     2. Daily usage limit
     3. Hard lock after reaching limit
     4. Allowed schedule time window
   - Optional SHA-256 salted PIN protection to prevent impulsive edits.

4. **Smart Dashboard & Local Reports**
   - Today, Yesterday, Last 7 Days, Last 30 Days, and Monthly reports saved locally in Room SQLite (`scroll_control_ai.db`).
   - Most-used app, time wasted, daily improvement %, interactive Canvas donut & bar charts.

5. **Smart Focus Mode**
   - Study Mode, Work Mode, Sleep Mode, and Custom Focus Modes with automatic schedules, daily focus goals, and a mindful Emergency Unlock confirmation flow.

---

## How to Build the Debug APK

```bash
gradle :app:assembleDebug
```

The APK is generated at:
```
app/build/outputs/apk/debug/app-debug.apk
```

Run unit & Robolectric tests:
```bash
gradle :app:testDebugUnitTest
```

---

## How to Install the APK on Your Android Phone (Android 10+)

1. Copy `app/build/outputs/apk/debug/app-debug.apk` to your Android phone (USB, Drive, or email).
2. Tap the `.apk` file on your phone.
3. If prompted, enable **"Install unknown apps"** for your File Manager / Browser.
4. Tap **Install** and open **Scroll Control AI**.

---

## How to Enable Required Permissions

Open **Scroll Control AI** → tap the **Setup** banner (or **Settings → Permissions Onboarding**):

1. **Usage Access** *(Required for screen time & App Locker)*:
   - Tap **Grant Usage Access** → select **Scroll Control AI** → toggle **Permit usage access**.
2. **Accessibility Service** *(Required for Reels/Shorts/Posts detection & instant App/Category locking)*:
   - Tap **Enable Accessibility** → **Installed Apps** → **Scroll Control AI Monitor** → toggle **On**.
   - *Android 13+ note:* If Android shows "Restricted setting" on sideloaded APKs, open **Phone Settings → Apps → Scroll Control AI → ⋮ (top right) → Allow restricted settings**, then return to Accessibility to enable it.
3. **Notifications** *(Recommended)*:
   - Tap **Allow Notifications** so Focus timers and limit alerts stay visible.
4. **Display Over Other Apps** *(Optional)* & **Battery Optimization** *(Recommended)*:
   - Grant unrestricted battery usage on Xiaomi (MIUI/HyperOS), Samsung (One UI), Oppo/OnePlus, and Vivo devices so background focus timers are not killed.

---

## Android System Limitations (Transparency)

- **Content Detection**: When social apps expose accessibility node text/IDs, items are deduplicated (`Detected`). When apps obfuscate UI trees, scroll transitions are counted with cooldowns and clearly labeled `~Est.`.
- **Blocking Reliability**: Scroll Control AI uses the strongest legitimate standard Android APIs (`AccessibilityService` + `LockScreenActivity` + `HOME` fallback). Standard user apps cannot block manual uninstallation or "Force Stop" in System Settings without Enterprise Device Owner privileges.
