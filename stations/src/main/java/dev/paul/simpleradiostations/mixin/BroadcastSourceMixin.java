package dev.paul.simpleradiostations.mixin;

import com.codinglitch.simpleradio.radio.RadioSource;
import com.codinglitch.simpleradio.central.WorldlyPosition;
import dev.paul.simpleradiostations.radio.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.UUID;

@Mixin(value = RadioSource.class, remap = false)
public abstract class BroadcastSourceMixin implements BroadcastSourceState {
    @Unique private UUID stations$streamOwner;
    @Unique private UUID stations$programme;
    @Override public UUID stations$getStreamOwner() { return stations$streamOwner; }
    @Override public void stations$setStreamOwner(UUID value) { stations$streamOwner = value; }
    @Override public UUID stations$getProgramme() { return stations$programme; }
    @Override public void stations$setProgramme(UUID value) { stations$programme = value; }

    @Inject(method = "<init>(Ljava/util/UUID;Lcom/codinglitch/simpleradio/central/WorldlyPosition;[BF)V", at = @At("RETURN"))
    private void stations$voiceIdentity(UUID owner, WorldlyPosition location, byte[] data, float volume, CallbackInfo ci) {
        stations$streamOwner = owner;
        repeaters$setFrame(EmissionScope.current());
    }
    @Inject(method = "copy()Lcom/codinglitch/simpleradio/radio/RadioSource;", at = @At("RETURN"))
    private void stations$copy(CallbackInfoReturnable<RadioSource> cir) {
        var copy = (BroadcastSourceState) cir.getReturnValue();
        copy.stations$setStreamOwner(stations$streamOwner);
        copy.stations$setProgramme(stations$programme);
    }
}
