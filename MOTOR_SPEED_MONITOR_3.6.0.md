# VutaRide 3.6.0 – Motorcycle speed monitor

- Added a dedicated “Xe máy” destination.
- Uses the existing foreground GPS ride service to show live speed in km/h.
- User-configurable speed threshold (20–120 km/h) and tolerance (0–20 km/h).
- Speed warning is handled by the foreground GPS service, so it continues when switching app tabs.
- User can choose an audio file through Android's document picker, preview it, or return to the default tone.
- Warning is re-armed after speed falls below the configured limit by 2 km/h to reduce repeated alerts caused by GPS jitter.

Limitations: speed limits are manually configured by the rider. This release does not automatically recognize roadside signs or determine the legal speed limit from map data. GPS readings can be inaccurate in tunnels, dense urban areas, and weak-signal conditions. The user must follow posted road signs and local rules.
