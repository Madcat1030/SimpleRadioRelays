package dev.paul.simpleradiostations.mixin;
import dev.paul.simpleradiostations.radio.*;

import com.codinglitch.simpleradio.radio.RadioManager;
import com.codinglitch.simpleradio.central.WorldlyPosition;
import dev.paul.simpleradiostations.radio.EmissionScope;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.UUID;

@Mixin(value = RadioManager.class, remap = false)
public abstract class VoiceEmissionMixin {
    @Inject(method = "sendAudio(Lcom/codinglitch/simpleradio/central/WorldlyPosition;Ljava/util/UUID;[B)V", at = @At("HEAD"))
    private void repeaters$begin(WorldlyPosition pos, UUID owner, byte[] data, CallbackInfo ci) { EmissionScope.begin(); }
    @Inject(method = "sendAudio(Lcom/codinglitch/simpleradio/central/WorldlyPosition;Ljava/util/UUID;[B)V", at = @At("RETURN"))
    private void repeaters$end(WorldlyPosition pos, UUID owner, byte[] data, CallbackInfo ci) { EmissionScope.end(); }
}
