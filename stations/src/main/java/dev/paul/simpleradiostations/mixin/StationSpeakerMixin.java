package dev.paul.simpleradiostations.mixin;
import dev.paul.simpleradiostations.radio.*;

import com.codinglitch.simpleradio.radio.*;
import dev.paul.simpleradiostations.radio.StationManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RadioSpeaker.class, remap = false)
public abstract class StationSpeakerMixin {
    @Inject(method = "speak(Lcom/codinglitch/simpleradio/radio/Source;)V", at = @At("HEAD"))
    private void repeaters$programmeLease(Source source, CallbackInfo ci) {
        if (source instanceof RadioSource radio) StationManager.delivered((RadioSpeaker) (Object) this, radio);
    }
}
