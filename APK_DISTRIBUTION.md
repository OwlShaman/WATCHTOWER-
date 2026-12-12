# APK distribution and Play Protect

The test APK is debug-signed. It is not a Google Play approved release. The app cannot choose whether Google offers a preinstallation scan, blocks, or displays a warning. Do not disable Play Protect to install.

Before distribution, CI verifies the APK signature and publishes a SHA-256 checksum and signing certificate fingerprints alongside the APK. These checks establish integrity and signing identity, not malware-free status or Play Protect approval.

Production signing requires an owner-controlled private release key stored outside source control, secure CI signing credentials and consistent signing across future builds. A different signing certificate may prevent installation over an existing debug build; plan for data backup/migration before replacing it. Do not publish keys or passwords. If Google flags the APK, submit the exact artifact through the official developer appeal process. No external scan or appeal has been submitted by this build.

References:
https://developer.android.com/studio/publish/app-signing
https://support.google.com/googleplay/answer/2812853/

## v0.4.22 review
Emulator screenshots are published separately as WATCHTOWER-screen-previews so reviewers can assess the real UI before downloading the APK. These are screenshots of a clean offline test installation, not a scan result. APK signature and checksum validation remain required. Production signing must not use a key generated or exposed in chat; the owner must provision the release key securely before changing signing identity. No Play Protect result is claimed.
