# Office Signal Helper (ஆபீஸ் சிக்னல் உதவியாளர்)

An honest, practical **Android utility app** built in Kotlin for diagnosing weak cellular/Wi-Fi coverage inside offices, finding stronger signal spots, testing real connection stability, and enabling real fixes like **Wi-Fi Calling (VoWiFi)**.

> **Important Note / உண்மைத் தகவல்:**  
> No software app can physically amplify cellular tower radio waves (RF). Fake "one-tap signal booster" apps do not work. Instead, this app gives you real tower dBm diagnostics, dead-zone mapping, speed/jitter testing, and direct shortcuts to real Android fixes.

---

## Features & Functions

### 1. Live Signal Monitor (நெட்வொர்க் நிலை)
- **Real Cellular Strength (`dBm` & Bars):** Uses Android `TelephonyCallback` / `PhoneStateListener` and `CellInfo` (5G NR, 4G LTE, 3G, 2G) to show live signal power, carrier name, and tower info (`PCI`, `TAC`).
- **Live Signal History Graph:** Custom real-time sparkline chart (`SignalSparklineView`) showing the last 30 samples against Good (`-85 dBm`) and Weak (`-105 dBm`) thresholds as you walk around the office.
- **Office Wi-Fi & VoWiFi Readiness:** Shows Wi-Fi SSID, RSSI (`dBm`), band (`2.4 GHz` / `5 GHz`), link speed (`Mbps`), and whether Wi-Fi Calling is ready.
- **Connection Event Log:** Tracks network drops, weak-signal dips (`< -112 dBm`), and transport switches (`Wi-Fi ↔ Cellular`).

### 2. Speed, Ping & Jitter Diagnostics (வேகம் & பிங்)
- **DNS Lookup Time (`ms`):** Measures real DNS resolution delay.
- **TCP Ping & Jitter (`ms`):** Runs 5 connection probes to `1.1.1.1:443` / `8.8.8.8:443` to report Min / Avg / Max latency, jitter, and reachability percentage.
- **HTTPS Download Speed (`Mbps`):** Streams a test payload over HTTPS to calculate real throughput and gives a clear voice/video call readiness verdict.

### 3. Office Dead-Zone Mapper & IT Report (ஆபீஸ் மேப்)
- **Spot Logging:** Quick preset chips (*My Desk*, *Window Side*, *Meeting Room*, *Reception*, *Cafeteria*, *Basement*) or custom zone names.
- **Ranked Coverage List:** Captures Cellular dBm, Network Type, Wi-Fi RSSI, and Ping at each spot, saving them locally and ranking from strongest signal to worst dead zone.
- **Share IT Report:** Generates a structured dead-zone summary report and shares it via WhatsApp, Email, or Slack so IT/management can deploy Wi-Fi APs, an Indoor Small Cell, or a hardware RF repeater.

### 4. Quick Fix Shortcuts & Guide (தீர்வுகள்)
- Direct Android system settings launchers (no fake animations):
  1. **Wi-Fi Calling (VoWiFi) Settings** — Use office Wi-Fi for clear calls & SMS even at 0 cellular bars.
  2. **Preferred Network Mode** — Switch `5G → 4G LTE` indoors to stop constant 5G/4G handoff call drops.
  3. **Airplane Mode Settings** — 5-second toggle to force cell tower re-registration.
  4. **Office Wi-Fi Settings** — Quick Wi-Fi panel/settings access.
- **Bilingual UI (English / தமிழ்):** Instant top-bar toggle switches the entire app between English and Tamil.

---

## Download & Install APK on Android

1. Open the **[Latest GitHub Release](../../releases/latest)** on your Android phone.
2. Download **`OfficeSignalHelper.apk`**.
3. Tap the downloaded APK and allow **"Install from this source / Install unknown apps"** when prompted.
4. Open **Office Signal Helper** and grant **Location** & **Phone** permissions (optional, used only on-device to read Cell Tower dBm, Cell ID, and Wi-Fi SSID).

---

## Permissions Used (On-Device Only)
- `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` — Active connection state, Wi-Fi info, and speed/ping diagnostics.
- `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` — Required by Android OS to read exact `CellInfo` dBm/IDs and Wi-Fi SSID.
- `READ_PHONE_STATE` — Required on some Android versions to read cellular network type (`5G NR` / `4G LTE`).

No analytics, no tracking, and no data leaves your phone unless you explicitly tap **Share IT Report**.

---

## Build Locally

- **Requirements:** Android SDK (API 35), JDK 17, Gradle 8.7+
- **Build Debug APK:**
  ```bash
  gradle assembleDebug
  ```
- Output APK: `app/build/outputs/apk/debug/app-debug.apk`
