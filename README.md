# WATCHTOWER-
Native Android disaster intelligence prototype 0.1. Supplemental monitoring only; keep official emergency alerts enabled. No Termux or mandatory cloud server. Android 8+; scheduled background refresh may be delayed. Default monitoring point Eugene, Oregon, editable. Coordinates sent to NWS and Open-Meteo; cache is app-private, not separately encrypted.

Implemented in source: NWS local active alerts, USGS earthquakes, NASA EONET natural event observations, NOAA Kp observations, ten-year seasonal weather comparison, local cache, notifications, JobScheduler. Historical comparison is not a calibrated prediction. Dedicated terrorism and mass-shooting feeds, broader historical datasets, Briar Bluetooth/Wi-Fi/Tor messaging and secure storage remain unimplemented. No guarantee of real-time delivery. CI builds debug APK, not a production signed or security-audited release. Stable release signing is required for future production updates.

Build: Java 17, Gradle 8.9, Android SDK 35, gradle :app:assembleDebug. Run bash tests/run.sh for 11 independent rule checks. Network and device testing still required.
