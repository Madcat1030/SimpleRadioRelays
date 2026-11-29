# Simple Radio Stations

An optional Fabric addon for Simple Radio Repeaters: Radio Station, Station Disc Player and handheld Scanner. This module produces its own `simple-radio-stations-fabric-<minecraft>-1.0.0-alpha.2.jar`.

Install **Repeaters 1.0.0-alpha.2+**, this addon, Simple Radio 4.5.7.9 and their dependencies on server and clients. Use the exact Minecraft build for each JAR. Foci and Directional are optional. Devices appear in the **Simple Radio Stations** creative tab and contribute their chapters to the shared handbook.

See [operation and reception](../docs/Radio-Station-and-Scanner.md) for controls, station modes, unloaded playback and directional scanner behaviour.

## Existing alpha.1 worlds

Replace the bundled alpha.1 Repeaters JAR with alpha.2 and add Stations before opening the world. Content registry/resource IDs intentionally stay `simpleradio_repeaters:radio_station`, `simpleradio_repeaters:station_player` and `simpleradio_repeaters:scanner`. The saved data filename, NBT keys, programme identities and wire router simple names stay unchanged. Existing stations retain their settings and playback clock. The Java implementation moves to `dev.paul.simpleradiostations`; it is never bundled into Repeaters.

## Building and testing

```sh
./gradlew :stations:build :stations:prototypeJar
./gradlew :core:runGameTest
./gradlew :stations:runGameTest
./gradlew :stations:runGameTest -PwithFoci -PwithDirectional
```

The core-only run checks that station content is absent. Addon tests check retained registry/save IDs, playback, unloaded discovery, scanner wake-up and per-speaker selection. The combined run also executes Foci and Directional fixtures. Development fixtures are excluded from production JARs.
