# Radio Station and Scanner — 1.0.0-alpha.2

Implemented for Fabric Minecraft 1.20.1 and 1.21.1, targeting the existing Simple Radio 4.5.7.9 dependency. Existing Foci and Directional addons retain their release versions and Foci API 1.

## Separate addon

Install Simple Radio Stations alongside Repeaters 1.0.0-alpha.2 or newer, on server and clients, using the same Minecraft version. Repeaters alone does not register the station, player or scanner. Stations owns their implementation, models, recipes, handbook chapters, sounds and client hooks. Its own mod ID is `simpleradio_stations`; legacy content IDs and `simpleradio_repeaters_stations_v1` SavedData are preserved for bundled alpha.1 worlds. Upgrade the two JARs together before loading an existing world. Foci and Directional remain optional.

## Radio Station

Craft a Radio Station and mount it against an antenna core, with the core behind the station. Install a native catalyst and a tuned Frequency Card using its front slots. It originates audio and is never registered as a relay/forwarding port.

Click the physical three-position slide switch on the upper front (or exposed top) to select MIC, DISC, or MIX. MIC accepts the connected Simple Radio microphone's wired voice audio. DISC accepts the mounted player. MIX permits both. Click the lower-left catalyst or lower-right card slot with an empty hand to extract the insert.

Place a Station Disc Player directly above the station and insert a music disc. EJECT removes the disc; PLAY restarts it; LOCAL mutes/unmutes only nearby playback. Sneak-click also ejects. A record plays once and stops at its end. Its world-time start, duration, programme identity and sound ID are saved separately from the loaded block entity. Unloading, empty audiences and receiver changes do not pause the track. Server shutdown pauses world time.

The station reuses antenna scanning, antenna-dependent base power, catalyst efficiency, terrain/elevation integration and the existing relay graph/hop limits. A metadata advertisement remains active while the track plays. At most once per second it checks for reachable output chains, including scanners; expensive audio routing runs only for a qualifying audience. Scanning onto a station invalidates the audience check immediately. Remote audio and advertising do not acquire chunk tickets. Sound leases stop client-side records after reception, mode or player state changes.

The custom deck reads Minecraft's native record metadata on each version and sends offsets in seconds. It does not depend on the differing upstream vanilla-jukebox timing hooks.

## Scanner

Hold a scanner in the main hand or offhand. Right-click scans upward; sneak-right-click scans downward. It stops on an active receivable channel or zero. Scanning uses actual active emissions and programme advertisements; no card or frequency tooltip is provided. AM and FM remain distinct in the channel order.

Reception power is 1.15 times the native transceiver reception power. Discovery is omnidirectional. Programme volume is full inside 15 degrees, falls smoothly to a very quiet rear response at 165 degrees, and remains almost inaudible behind the player. Static begins at 200 blocks and scales toward the selected final hop's reception limit, with a faint indication hiss when a carrier is detected away from the forward direction.

The lamp is off without a signal, orange with a signal, and green within 45 degrees of the resolved signal. Its current colour flashes within 500 blocks. Bearings and distances refer to the physical transmitter or final local transmitting mast. A frequency-changing relay can be followed by scanning onto its upstream channel.

Reception candidates are collected per original voice-chat input event, across microphones, native transmitters and relay departures. Each voice is selected independently after directional weighting, with switching tolerance. Duplicate copies of one input event are played once, and later packets with identical data are kept. The scanner's voice decoder uses the original talker identity. A nearby rear relay cannot monopolize selection when a weaker forward transmitter is receivable. Sources available only through the same relay share that relay's bearing.

## Validation

Unit checks cover the directional response, weak-forward/strong-rear case, linear static and saved-clock offsets. Dedicated-server fixtures cover per-speaker selection, microphone delegation/frame identity, listener-free/unloaded station discovery, scanner wake-up and late joining, record persistence and mounted hardware/mute behaviour. Existing core GameTests remain enabled. Build and server fixtures do not establish live microphone listening quality; the first build is an alpha for in-game evaluation.
