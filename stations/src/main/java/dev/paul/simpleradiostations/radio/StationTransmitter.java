package dev.paul.simpleradiostations.radio;
import dev.paul.simpleradiorepeaters.radio.*;

import com.codinglitch.simpleradio.central.*;
import com.codinglitch.simpleradio.core.registry.SimpleRadioFrequencing;
import com.codinglitch.simpleradio.radio.*;
import dev.paul.simpleradiorepeaters.network.TowerRecord;
import net.minecraft.world.phys.Vec3;

/** A station originates programmes and wired microphone audio; it never receives/repeats RF. */
public final class StationTransmitter extends RadioTransmitter {
    private StationRecord station;
    public StationTransmitter(StationRecord record, Frequency frequency, WorldlyPosition position) {
        super(frequency, position, record.tower().id());
        frequencingType(SimpleRadioFrequencing.TRANSMITTER); update(record);
    }
    public void update(StationRecord record) {
        station = record; antennaPower = record.tower().antennaScore();
        active = record.tower().eligible();
    }
    public TowerRecord tower() { return station.tower(); }
    @Override public float getPower(Frequency.Modulation mode) {
        return (float) (NativeRadioAdapter.towerPower(station.tower(),
                new dev.paul.simpleradiorepeaters.network.ChannelKey(frequency.getFrequency(), mode.shorthand)) * station.tower().efficiency());
    }
    @Override public Vec3 getConnectionPosition() { return station.tower().position().getCenter(); }
    @Override public boolean validate() { return valid; } // The persisted manager owns lifecycle, including chunk unload.
    @Override public void take(Source input) {
        if (!active || station.mode() == 1 || !(input instanceof RadioSource source)
                || source.data == null || source.wireMedium == null || source.frequencyMedium != null) return;
        var microphone = com.codinglitch.simpleradio.ServerSimpleRadioApi.getInstance().listeners().get(source.owner);
        if (microphone == null || microphone.getOwner() != null || microphone.getLocation() == null
                || !microphone.getLocation().level.hasChunkAt(microphone.getLocation().blockPos())
                || !(microphone.getLocation().level.getBlockEntity(microphone.getLocation().blockPos())
                        instanceof com.codinglitch.simpleradio.core.registry.blocks.MicrophoneBlockEntity)) return;
        // Only a wired microphone path enters here. Programme audio is injected separately.
        RadioSource mic = source.copy();
        mic.frequencingType = -1; mic.transmissionPower = mic.transmissionCap = getPower(frequency.getModulation());
        mic.origin = getLocation();
        if (StationManager.microphoneAudience(this, mic)) super.take(mic);
    }
}
