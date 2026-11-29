package dev.paul.simpleradiostations.client;

import dev.paul.simpleradiostations.SimpleRadioStations;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public final class StationsClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        ScannerClient.initialize();
        BlockEntityRenderers.register(SimpleRadioStations.RADIO_STATION_ENTITY, RadioStationRenderer::new);
        BlockEntityRenderers.register(SimpleRadioStations.STATION_PLAYER_ENTITY, StationPlayerRenderer::new);
    }
}
