# Vehicle routing architecture – 4.2.0

| Mode | Engine | Behavior |
|---|---|---|
| Bicycle | BRouter | Existing Trekking / MTB / E-bike profile selection retained |
| Motorcycle | OSRM `driving` | General motor-vehicle route baseline; restrictions are not motorcycle-specific |
| Car | OSRM `driving` | General motor-vehicle route baseline; dimensions and access restrictions are not modeled |

The selected mode is persisted locally. OSRM's returned duration is used for motorized modes. When the provider does not return a duration, the UI falls back to a clearly marked estimate. A mode change invalidates the previous route and ETA.

Next engineering milestone: integrate a routing provider that exposes distinct motorcycle and car profiles and vehicle restriction attributes, add route-step instruction parsing, cache geocoding/route responses, and test representative routes in Vietnam before advertising full turn-by-turn support.
