package dev.paul.simpleradiorepeaters.radio;

import com.codinglitch.simpleradio.central.WorldlyPosition;
import com.codinglitch.simpleradio.radio.RadioSpeaker;
import java.util.UUID;

public final class StationLocalSpeaker extends RadioSpeaker {
    public StationLocalSpeaker(WorldlyPosition position, UUID station) { super(position, StationManager.localId(station)); range = 16; }
    @Override public boolean validate() { return valid; }
}
