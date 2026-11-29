package dev.paul.simpleradiostations.client;
import dev.paul.simpleradiostations.SimpleRadioStations;
import dev.paul.simpleradiostations.radio.*;

import dev.paul.simpleradiostations.item.ScannerData;
import dev.paul.simpleradiostations.radio.ScannerSessions;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.renderer.item.ItemProperties;

public final class ScannerClient {
    private static net.minecraft.client.multiplayer.ClientLevel previousLevel;
    private ScannerClient() {}
    public static void initialize() {
        ItemProperties.register(SimpleRadioStations.SCANNER, SimpleRadioStations.contentId("signal"), (stack, level, entity, seed) -> {
            var tag = ScannerData.read(stack);
            if (tag.getBoolean("Near") && level != null && (level.getGameTime() / 6) % 2 == 0) return 0;
            return tag.getInt("Signal");
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (previousLevel != client.level) { ScannerSessions.clearClient(); previousLevel = client.level; }
            if (client.level != null) ScannerSessions.clientTick(client.level);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { ScannerSessions.clearClient(); previousLevel = null; });
    }
}
