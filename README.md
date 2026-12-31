# TV_Locker

An Android TV EMI enforcement and remote device-locking client application (**com.tvlocker.configuration.Configuration**) built with **Java**, **XML**, and **Firebase Cloud Messaging (FCM)**. Designed for consumer Android TVs and Google TV devices, it pairs with a retailer portal/backend to enforce remote lock, unlock, and release workflows using Accessibility Services, system overlays, and boot persistence.

---

## Features

* **D-Pad Friendly TV Setup UI:** Landscape, OLED-dark interface with focus-state selectors built specifically for Android TV remote navigation.
* **Guided Permission Onboarding:** Automatically checks and tracks **Location**, **Display Over Other Apps**, and **Accessibility Service** permissions before allowing activation.
* **Serial Number Activation:** Binds the TV's serial number, `ANDROID_ID`, and FCM token to your backend and hides the app icon (`LauncherAlias`) from the TV home screen after activation.
* **Un-Dismissible Lock Screen:** Renders a full-screen EMI lock overlay displaying the customer's **Secure Code**, **Serial Number**, and **Support Contact** using `TYPE_ACCESSIBILITY_OVERLAY` (with `TYPE_APPLICATION_OVERLAY` fallback for Android 14+ reboot resilience).
* **Remote Key & Anti-Tamper Guard:** Intercepts TV remote buttons while locked and blocks access to TV Settings, Uninstall, Force Stop, Accessibility settings, and Factory Reset after activation.
* **Instant Remote Commands (FCM):** Supports high-priority, data-only Firebase Cloud Messaging payloads for `LOCK`, `UNLOCK`, and `RELEASE`.
* **Reboot Persistence:** Automatically re-applies the lock overlay after a TV power cycle via `BootReceiver`.

---

## System Workflow

1. **Registration:** The retailer registers the customer and TV serial number on the backend/retailer app, generating a unique `secure_code`.
2. **Sideload & Setup:** The `Configuration` APK is installed on the Android TV. The installer grants Location, Overlay, and Accessibility permissions through `PermissionSetupActivity`.
3. **Activation:** Entering the TV serial number in `ActivationActivity` sends `{ serial_number, fcm_token, android_id }` to the backend, stores the device details in `LockPrefs`, and hides the launcher icon.
4. **Remote Control:** Sending high-priority FCM data messages toggles the lock screen (`LOCK` / `UNLOCK`) or clears local state and restores the app icon (`RELEASE`).

---

## Tech Stack

* **Language:** Java (Java 11)
* **UI:** Android XML Views (D-Pad focus selectors & Android TV Leanback manifest configuration)
* **Build System:** Gradle Kotlin DSL (`build.gradle.kts`)
* **Min SDK:** 24 (Android 7.0)
* **Cloud Messaging:** Firebase Cloud Messaging (FCM HTTP v1)
* **Core Android APIs:** `AccessibilityService`, `WindowManager`, `BroadcastReceiver`, `SharedPreferences`

---

## Project Structure

```text
app/src/main/
├── AndroidManifest.xml
├── java/com/tvlocker/configuration/
│   ├── Screen/
│   │   ├── PermissionSetupActivity.java     # D-Pad permission checklist & onboarding
│   │   └── ActivationActivity.java          # Serial number activation & FCM registration
│   ├── data/
│   │   └── LockPrefs.java                   # Local activation & lock state persistence
│   ├── receiver/
│   │   └── BootReceiver.java                # Re-applies lock overlay on TV reboot
│   └── service/
│       ├── LockOverlayManager.java          # Full-screen WindowManager lock UI
│       ├── TvGuardAccessibilityService.java # Tamper guard & remote key blocker
│       └── TvMessagingService.java          # FCM handler for LOCK / UNLOCK / RELEASE
└── res/
    ├── drawable/                            # D-Pad focus selectors, vector icons & TV banner
    ├── layout/
    │   ├── activity_permission_setup.xml
    │   ├── activity_activation.xml
    │   └── layout_tv_lock_screen.xml
    ├── values/
    │   └── colors.xml
    └── xml/
        └── accessibility_service_config.xml
```

---

## Setup & Installation

### 1. Clone the Repository
```bash
git clone [https://github.com/vatsaldhariya/TV_Locker.git](https://github.com/vatsaldhariya/TV_Locker.git)
```
Open the project in **Android Studio** and allow Gradle sync to complete.

### 2. Configure Firebase
1. Create or open a project in the [Firebase Console](https://console.firebase.google.com/).
2. Register an Android app with package name:
   ```text
   com.tvlocker.configuration
   ```
3. Download `google-services.json` and place it inside the `app/` directory (alongside `app/build.gradle.kts`).
4. Sync Gradle. *(If testing on emulators or older TVs with outdated Play Services, keep `firebase-bom:33.12.0` in `app/build.gradle.kts`.)*

### 3. Configure Backend Endpoint
Open `ActivationActivity.java`:
* For **production**, set `LOCAL_TEST_MODE = false` and update `ACTIVATE_API_URL` to your backend endpoint:
  ```java
  private static final boolean LOCAL_TEST_MODE = false;
  private static final String ACTIVATE_API_URL = "[https://your-backend-domain.com/api/tv/activate](https://your-backend-domain.com/api/tv/activate)";
  ```
* For **local FCM testing without a backend**, leave `LOCAL_TEST_MODE = true` to activate with any serial number and print the device's `FCM_TOKEN` in Logcat under tag `TV_ACTIVATE`.

---

## Remote FCM Commands

Send **data-only** FCM HTTP v1 messages (without a `notification` block) with `priority: "high"` so `TvMessagingService.onMessageReceived()` executes even when the app is in the background.

| Command | Effect on TV |
| :--- | :--- |
| `LOCK` | Saves locked state, displays full-screen EMI lock overlay, and blocks remote navigation keys. |
| `UNLOCK` | Clears locked state, dismisses the overlay, and restores normal TV usage. |
| `RELEASE` | Clears all local activation data, removes any active lock overlay, and restores the TV launcher icon. |

### Example FCM HTTP v1 Payload
```json
{
  "message": {
    "token": "<TV_FCM_TOKEN>",
    "android": {
      "priority": "high"
    },
    "data": {
      "command": "LOCK"
    }
  }
}
```

### Quick Test Script (Node.js + `firebase-admin`)
```javascript
const { initializeApp, cert } = require("firebase-admin/app");
const { getMessaging } = require("firebase-admin/messaging");
const serviceAccount = require("./serviceAccountKey.json");

initializeApp({ credential: cert(serviceAccount) });

const TV_TOKEN = "<TV_FCM_TOKEN>";
const COMMAND = process.argv[2] || "LOCK";

getMessaging().send({
  token: TV_TOKEN,
  android: { priority: "high" },
  data: { command: COMMAND },
})
  .then((res) => console.log("Sent", COMMAND, "->", res))
  .catch((err) => console.error("Send failed:", err));
```

Run via terminal:
```bash
node test-lock.js LOCK
node test-lock.js UNLOCK
node test-lock.js RELEASE
```

---

## Testing & ADB Commands

Run the app on an **Android TV / Google TV Emulator (with Google Play Services)** or connect to a physical Smart TV over ADB (`adb connect <TV_IP>:5555`).

* **Allow Restricted Settings for Accessibility (Android 13/14+):**
  ```bash
  adb shell appops set com.tvlocker.configuration ACCESS_RESTRICTED_SETTINGS allow
  ```
* **Test Reboot Persistence:**
  ```bash
  adb reboot
  ```
* **Development Emergency Unlock / Reset:**
  ```bash
  adb shell pm clear com.tvlocker.configuration
  ```

---

## Security & Deployment Notes

* `android:allowBackup="false"` is enforced in `AndroidManifest.xml` to prevent activation-state tampering via backup/restore.
* Never commit `google-services.json` or Firebase Admin `serviceAccountKey.json` private keys to public repositories (keep them listed in `.gitignore`).
* Intended strictly for authorized device financing / MDM deployments with explicit customer consent.