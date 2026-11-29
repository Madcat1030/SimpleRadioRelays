package dev.paul.simpleradiostations.mixin;
import dev.paul.simpleradiostations.radio.*;

import com.codinglitch.simpleradio.client.ClientRadioManager;
import dev.paul.simpleradiostations.radio.ScannerSpeaker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.UUID;

/** Native sound streams latch their initial OpenAL gain; scanner gain must follow every turn. */
@Mixin(value = ClientRadioManager.class, remap = false)
public abstract class ScannerSoundMixin {
    @Inject(method = "speakSound(Ljava/util/UUID;Ljava/lang/String;FFFFJ)V", at = @At("RETURN"))
    private static void repeaters$directionalGain(UUID router, String sound, float volume, float pitch,
            float severity, float offset, long seed, CallbackInfo ci) {
        var wrapper = ClientRadioManager.INSTANCE.getWrapper(router);
        if (wrapper == null || !(wrapper.router instanceof ScannerSpeaker)) return;
        var handle = wrapper.getChannel(seed);
        if (handle == null) return;
        // Apply volume once, at the channel, so a quiet late join can later become clear.
        if (handle.effect != null) handle.effect.volume = 1;
        handle.execute(channel -> channel.setVolume(volume));
    }
}
