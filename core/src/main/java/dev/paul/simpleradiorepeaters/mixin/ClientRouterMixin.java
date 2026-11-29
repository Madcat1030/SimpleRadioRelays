package dev.paul.simpleradiorepeaters.mixin;

import com.codinglitch.simpleradio.client.ClientRadioManager;
import com.codinglitch.simpleradio.routers.Router;
import dev.paul.simpleradiorepeaters.radio.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.Map;

@Mixin(value = ClientRadioManager.class, remap = false)
public abstract class ClientRouterMixin {
    @Shadow @Final private static Map<Short, ClientRadioManager.PendingRouter<?>> PENDING_ROUTERS;
    @Inject(method = "removeRouter(Lcom/codinglitch/simpleradio/routers/Router;)Lcom/codinglitch/simpleradio/routers/Router;", at = @At("HEAD"))
    private void repeaters$cancelPending(Router router, CallbackInfoReturnable<Router> ci) {
        if (router instanceof ScannerReceiver || router instanceof ScannerSpeaker
                || router instanceof StationTransmitter || router instanceof StationLocalSpeaker)
            PENDING_ROUTERS.values().removeIf(pending -> pending.router == router);
    }
}
