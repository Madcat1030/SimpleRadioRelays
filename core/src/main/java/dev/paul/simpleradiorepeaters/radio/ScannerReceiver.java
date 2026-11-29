package dev.paul.simpleradiorepeaters.radio;

import com.codinglitch.simpleradio.central.Frequency;
import com.codinglitch.simpleradio.core.registry.SimpleRadioFrequencing;
import com.codinglitch.simpleradio.radio.*;
import net.minecraft.world.entity.Entity;
import java.util.UUID;

/** Registered as a real output for station wake-up; directional deliveries bypass native selection. */
public final class ScannerReceiver extends RadioReceiver {
    public static final float RECEPTION_BOOST = 1.15f;
    public ScannerReceiver(Frequency frequency, Entity owner, UUID id) {
        super(frequency, owner, id);
        frequencingType(SimpleRadioFrequencing.TRANSCEIVER);
    }
    @Override public float getPower() { return super.getPower() * RECEPTION_BOOST; }
    @Override public void take(Source source) { /* ScannerSessions selects one copy per input event. */ }
    @Override public boolean validate() { return valid && !owner.isRemoved() && ScannerSessions.held(owner, reference); }
}
