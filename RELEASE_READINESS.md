# Release readiness — v0.4.15

A downloadable CI artifact is a development candidate, not a production release.

Automated gates: existing Rules and Atmosphere tests; CourseMath boundary tests; provider response-format probes; Android 35 emulator startup and navigation, optional password verifier, screenshot policy, day/night compass, map picker and audio-off smoke tests; news fixture rejection and deduplication.

Still requires physical Pixel testing: screenshot capture, real touch vibration, password setup/disable/back/lock lifecycle, real GPS and heading alignment outdoors, downloaded-map selection across populated packs, actual radio speech playback and authorized streams, network loss, source freshness and memory/battery performance.

Unresolved requested capabilities: automatic licensed scanner-feed provisioning; independently corroborated news and verified event geolocation; high-resolution worldwide basemap; encrypted peer communications; full visual match to design reference. Do not advertise these as complete. No live satellite surveillance or verified safe-route routing.

Provider approval for scanner catalog: https://bcfy.io/dev/
