# Release readiness — v0.4.15

A downloadable CI artifact is a development candidate, not a production release.

Automated gates: existing Rules and Atmosphere tests; CourseMath boundary tests; provider response-format probes; Android 35 emulator startup and navigation, optional password verifier, screenshot policy, day/night compass, map picker and audio-off smoke tests; news fixture rejection and deduplication.

Still requires physical Pixel testing: screenshot capture, real touch vibration, password setup/disable/back/lock lifecycle, real GPS and heading alignment outdoors, downloaded-map selection across populated packs, actual radio speech playback and authorized streams, network loss, source freshness and memory/battery performance.

Unresolved requested capabilities: automatic licensed scanner-feed provisioning; independently corroborated news and verified event geolocation; high-resolution worldwide basemap; encrypted peer communications; full visual match to design reference. Do not advertise these as complete. No live satellite surveillance or verified safe-route routing.

Provider approval for scanner catalog: https://bcfy.io/dev/

## v0.4.16 SOS
Verify fresh-fix gating, share chooser subject and body, cross-device map link opening, no QR requirement, no automatic data deletion, and no delivery claim. Manual reset cannot preserve data in app storage; a previously shared copy can remain available outside the app. Build #30 passed compilation and unit tests but GDELT returned HTTP 429; emulator was skipped. New gate retries rate limits once and runs runtime tests first.

## v0.4.17 news resilience
Build #31 passed Android emulator smoke and compilation; GDELT 429 prevented publication. New primary cooldown and independent UN RSS fallback; tests require a functioning news route, not GDELT specifically. Fallback coverage is limited and does not prove independent corroboration. Physical tests and prior unresolved capabilities still required.

## 0.4.18 field manual
Check offline navigation/search and readable diagrams, emergency action visibility, and source references. Physical display/readability and medical review are pending. No photo simulation.

## v0.4.19 map
Verify NASA reference asset, GDACS GeoRSS, source priority, event card and map controls. No fake locations. Still outstanding: global news incident corroboration and reliable geocoding, licensed scanner catalog, authenticated peer messaging, high-resolution worldwide street coverage, field/physical device validation. No production release claim.

## v0.4.20 monitoring
Verify permission opt-in, service start/stop/timeout, background scheduler and cancellation, notification tap, no default-location warning, duplicate and stale suppression, connectivity recovery, battery behavior. Emulator fixtures test source pacing and proximity; actual OS notification and sustained-service field testing remain required. Server-side push needs a deployed backend and push credentials.

## v0.4.21 physical feedback
Black satellite screenshots, repetitive diagrams, ambiguous location setup and Play Protect warning observed by user. Verify actual on-device satellite fallback, layout and manual improvements. Play Protect scan option cannot be restored programmatically; owner-controlled production signing and any Google appeal remain unresolved. Do not treat signature check as malware scan.

## 0.5.0 test checklist

- Use a cold start with no saved coordinates. Check the alert setup status and verify SOS and the field manual open.
- Open Map, search a country and a city, inspect the marker list, and return to World. The saved monitoring location should not change. Check foreground GPS separately outdoors.
- Compare Intel and Alerts. Test news topic, search and sort controls, then open a publisher report. Verify time labels and inspect the Sources panel. News alone must never create an alert or a pin.
- Recheck after losing network access, after airplane mode, and after service recovery. Test large text, touch targets and scrolling on a physical device.
- Measure memory, map redraw rate, data use and battery consumption with a dense set of agency observations. Device and sustained alert checks remain open.
