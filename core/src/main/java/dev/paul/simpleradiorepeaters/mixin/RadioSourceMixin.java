package dev.paul.simpleradiorepeaters.mixin;

import com.codinglitch.simpleradio.radio.RadioSource;
import dev.paul.simpleradiorepeaters.radio.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = RadioSource.class, remap = false)
public abstract class RadioSourceMixin implements RelaySourceState {
    @Unique private RelayFrame repeaters$frame;
    @Unique private double repeaters$inheritedSeverity;
    @Unique private int repeaters$relayCount;
    @Unique private int repeaters$decayCount = -1;
    @Unique private java.util.UUID repeaters$streamOwner;
    @Unique private java.util.UUID repeaters$programme;
    @Override public java.util.UUID repeaters$getStreamOwner() { return repeaters$streamOwner; }
    @Override public void repeaters$setStreamOwner(java.util.UUID value) { repeaters$streamOwner = value; }
    @Override public java.util.UUID repeaters$getProgramme() { return repeaters$programme; }
    @Override public void repeaters$setProgramme(java.util.UUID value) { repeaters$programme = value; }

    @Inject(method = "<init>(Ljava/util/UUID;Lcom/codinglitch/simpleradio/central/WorldlyPosition;[BF)V", at = @At("RETURN"))
    private void repeaters$voiceIdentity(java.util.UUID owner, com.codinglitch.simpleradio.central.WorldlyPosition location,
            byte[] data, float volume, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        repeaters$streamOwner = owner;
        repeaters$frame = EmissionScope.current();
    }
    @Override public RelayFrame repeaters$getFrame() { return repeaters$frame; }
    @Override public void repeaters$setFrame(RelayFrame value) { repeaters$frame = value; }
    @Override public double repeaters$getInheritedSeverity() { return repeaters$inheritedSeverity; }
    @Override public void repeaters$setInheritedSeverity(double value) { repeaters$inheritedSeverity = value; }
    @Override public int repeaters$getRelayCount() { return repeaters$relayCount; }
    @Override public void repeaters$setRelayCount(int value) { repeaters$relayCount = Math.max(0, value); }
    @Override public int repeaters$getDecayCount() { return repeaters$decayCount < 0 ? repeaters$relayCount : repeaters$decayCount; }
    @Override public void repeaters$setDecayCount(int value) { repeaters$decayCount = Math.max(0, value); }

    @Inject(method = "copy()Lcom/codinglitch/simpleradio/radio/RadioSource;", at = @At("RETURN"))
    private void repeaters$copy(CallbackInfoReturnable<RadioSource> cir) {
        RelaySourceState copy = (RelaySourceState) cir.getReturnValue();
        if (repeaters$frame == null) repeaters$frame = new RelayFrame();
        copy.repeaters$setFrame(repeaters$frame);
        copy.repeaters$setInheritedSeverity(repeaters$inheritedSeverity);
        copy.repeaters$setRelayCount(repeaters$relayCount);
        copy.repeaters$setDecayCount(repeaters$getDecayCount());
        copy.repeaters$setStreamOwner(repeaters$streamOwner);
        copy.repeaters$setProgramme(repeaters$programme);
        if (repeaters$frame.managed) cir.getReturnValue().activity = ((RadioSource) (Object) this).activity;
    }

    @Inject(method = "computeSeverity()D", at = @At("RETURN"), cancellable = true)
    private void repeaters$keepNoise(CallbackInfoReturnable<Double> cir) {
        if (repeaters$inheritedSeverity > cir.getReturnValue()) cir.setReturnValue(repeaters$inheritedSeverity);
    }
}
