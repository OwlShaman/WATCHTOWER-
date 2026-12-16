# WATCHTOWER

**Disaster intelligence · Emergency preparedness · Offline field tools**

WATCHTOWER is an Android application designed to help households and civilians stay informed, prepare for emergencies and make informed decisions when infrastructure or communications are disrupted.

> **Development preview:** WATCHTOWER is not a replacement for official emergency alerts, responders, medical professionals or verified navigation. The current project is under active development, not a production-certified emergency service.

## Current development

**This branch:** `watchtower/intel-coverage` contains an Android 0.11.11 development variant for intelligence coverage. It does not include the opt-in STRIX Advanced runtime. The active development branch below is the reference for current capabilities.

The [world-safety-atlas branch](https://github.com/OwlShaman/WATCHTOWER-/tree/watchtower/world-safety-atlas) is the active development branch (Android version **0.11.11**). The capabilities below describe that branch, including its optional STRIX Advanced development build. Older branches and previously installed APKs may not contain every feature.

## Capabilities

| Area | Available in the active development branch |
| --- | --- |
| Disaster monitoring | Source-based weather warnings, earthquakes, wildfires, volcanic activity, storms, floods and other reported hazards, with configurable monitoring and local notifications for eligible reports. |
| Safety intelligence | A world news ticker, searchable safety-related media reports, agency notices, source links and coverage indicators. Media reports are not independently verified emergency alerts. |
| World atlas | Interactive global map, hazard-report markers, geographic search, static Earth reference imagery and supported online detail layers. |
| Weather and atmosphere | Forecasts, wind, radar, smoke, wildfire perimeters, lunar information and a ten-year weather comparison when data is available. |
| Offline navigation | Downloadable regional topographic and optional aerial map snapshots, GPS position, waypoint distance and bearing, foreground breadcrumb recording, retracing and a digital compass. |
| Field kit | Household supply and water planning, inventory, food and garden tools, offline reference guides, journal, check-ins and regional mapping. |
| STRIX Advanced | Experimental local AI for natural-language survival questions, conversation context, civilian emergency reasoning, resource calculations and photograph-based assistance. |
| Emergency location | User-controlled GPS SOS location sharing, map links and access to the phone's emergency dialer. |
| Audio | Official-alert speech and user-configured authorized internet audio, with links to public radio directories. |
| App controls | Optional local access lock, haptic feedback, source filters, notification preferences and local data-management controls. |

## Using WATCHTOWER

- **Home:** weather, local monitoring, safety reports and quick access to emergency tools.
- **Map:** explore source-reported hazards and available geographic and weather layers.
- **Alerts and Intel:** read warnings, agency notices and media reports; follow the original sources.
- **Field kit and saved maps:** prepare supplies and download relevant maps before losing connectivity.
- **Ask STRIX:** use the compatible Advanced development build, install its model once (approximately 3.65 GB), and ask questions offline. See the [STRIX Advanced guide](https://github.com/OwlShaman/WATCHTOWER-/blob/watchtower/world-safety-atlas/STRIX.md) for device requirements, usage and limitations.

## Offline and connectivity boundaries

GPS and compass functions depend on the device and available sensors. Saved maps, local reference material, resource tools and installed STRIX Advanced can be used without ordinary internet access. Initial downloads, current provider reports, map-layer updates and internet audio require connectivity. Monitoring, alerts and source availability are subject to device permissions, Android scheduling, provider limits, network conditions and coverage.

Saved or cached information may be outdated. Map bearings, route sketches and geographic layers do not establish safe passage, current access, potable water, structural integrity or actual conditions. Satellite reference imagery is not live surveillance. News and weather comparisons are not independently verified event detection or predictions.

## Privacy and emergency communications

WATCHTOWER provides user-controlled location sharing and local preparedness records. Location-based provider queries can transmit coordinates; shared SOS messages and exported records can disclose sensitive information. An access lock does not guarantee that all local data is encrypted. Keep backups and shared records private.

SOS sharing uses available external services and does not guarantee transmission, delivery, dispatch or continuous tracking. Limited-connectivity and supported satellite-data functions are experimental and depend on device and carrier support. Authenticated peer-to-peer and mesh communications remain planned; no independent encrypted mesh or satellite SOS service is claimed.


## Planned communications upgrades

Optional Meshtastic and MeshCore radio plugins are planned, including dedicated network map layers and a combined map view using available, authorized position reports. Bramble-based trusted-contact messaging is also planned. Compatibility between these communication systems will be evaluated; they are separate protocols and interoperability is not yet implemented or guaranteed. Compatible radio hardware may be required. Location sharing will remain user-controlled.

## Development and validation

The application is an engineering preview. Debug builds and automated checks are not production release approval. STRIX's emergency reasoning, medical guidance, context retention, arithmetic and response performance remain under evaluation. Independent clinical review, field testing, security validation and the applicable production release gates remain outstanding.

Install only trusted builds. Keep device security protections and official emergency alerts enabled. Source coverage and provider access vary; an empty report list is not an all-clear.

## Sources and licensing

Public data and reference materials come from their respective providers, including NWS/NOAA, USGS, NASA, GDACS, Open-Meteo, US Forest Service, US Census and OpenStreetMap contributors. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for source-specific attribution and license terms, including OpenStreetMap/ODbL, mapping imagery and upstream software and model licenses. No agency endorsement is implied.

**License:** WATCHTOWER and STRIX are proprietary, source-available projects. Copyright © 2026 OwlShaman, to the extent of applicable rights. See [LICENSE](LICENSE). Public viewing or GitHub forking does not grant broader reuse or commercialization rights. Third-party licenses remain unaffected.

Earlier feature notes and release history remain in the repository's Git history.

*When civilization goes silent, intelligence survives.*
