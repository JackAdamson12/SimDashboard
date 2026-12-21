# SimDash telemetry fields

The existing dashboard and waiting MP4 are retained. The WebSocket serializer now emits JSON null for unavailable data.

- ACC: graphics block based on ACC Shared Memory v1.8.12 (Windows UTF-16 strings, 4-byte alignment).
  https://www.scribd.com/document/829667458/ACCSharedMemoryDocumentationV1-8-12
- AC EVO: community description of the 2026 graphics struct, aligned to 4 bytes; electronics levels are signed 8-bit values.
  https://github.com/albertowd/live-telemetry-evo/blob/develop/src/live_telemetry_evo/sources/ac_evo.py
  https://docs.rs/crate/acevo-shared-memory/latest

TC, MAP, ABS, lap time, delta, coolant temperature, fuel per lap and fuel used have mappings for both games. Oil temperature has a graphics mapping in EVO only. Gearbox temperature, EPS, APS and S12 have no confirmed field in these layouts and are deliberately null. Some cars may not report all mapped values. A dash means unavailable while racing; 0 is the initial/waiting value. Lap times/deltas are milliseconds in the Java record; the browser formats them. Fuel figures are in liters, temperatures in Celsius.

Speed is rounded in JavaScript. The browser hides out-of-range readings (outside 0–600 km/h) instead of displaying huge numbers; this does not repair incorrectly decoded memory. Verify those readings in the actual game.

AC EVO's layout is version-dependent; the mappings are based on the referenced community struct, not live verification. Java compile and Windows simulator testing still need to be done on the target machine.
