package dev.paul.simpleradiostations.radio;

import dev.paul.simpleradiorepeaters.radio.RelaySourceState;
import java.util.UUID;

/** Programme and voice identity belong to Stations; generic relay frames remain in Repeaters. */
public interface BroadcastSourceState extends RelaySourceState {
    UUID stations$getStreamOwner();
    void stations$setStreamOwner(UUID value);
    UUID stations$getProgramme();
    void stations$setProgramme(UUID value);
}
