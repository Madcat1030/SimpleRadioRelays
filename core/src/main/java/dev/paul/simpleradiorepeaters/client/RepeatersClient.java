package dev.paul.simpleradiorepeaters.client;
import dev.paul.simpleradiorepeaters.SimpleRadioRepeaters;
import dev.paul.simpleradiorepeaters.radio.RelayCatalysts;
import net.fabricmc.fabric.api.client.networking.v1.*;
import dev.paul.simpleradiorepeaters.network.CatalystPackets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
public final class RepeatersClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        ScannerClient.initialize();
        BlockEntityRendererRegistry.register(SimpleRadioRepeaters.RADIO_STATION_ENTITY, RadioStationRenderer::new);
        BlockEntityRendererRegistry.register(SimpleRadioRepeaters.STATION_PLAYER_ENTITY, StationPlayerRenderer::new);
        SimpleRadioRepeaters.HANDBOOK.setReader(HandbookBook::open);
        BlockEntityRendererRegistry.register(SimpleRadioRepeaters.RELAY_ENTITY, RelayRenderer::new);
        BlockEntityRendererRegistry.register(SimpleRadioRepeaters.CHANNEL_BANK_ENTITY, ChannelBankRenderer::new);
        BlockEntityRendererRegistry.register(SimpleRadioRepeaters.TRANSPONDER_ENTITY, TransponderRenderer::new);
        BlockEntityRendererRegistry.register(SimpleRadioRepeaters.RELAY_MONITOR_ENTITY, RelayMonitorRenderer::new);
        ModelLoadingPlugin.register(context -> {
            context.addModels(ChannelBankRenderer.CARDS);
            context.addModels(TransponderRenderer.CARDS);
            context.addModels(RelayMonitorRenderer.CARD);
        });
        ClientPlayNetworking.registerGlobalReceiver(CatalystPackets.Catalog.TYPE, (packet, context) -> {
            var handler = context.player().connection;
            if (context.client().getConnection() == handler) {
                RelayCatalysts.updateClient(handler, packet.items());
            }
        });
        ClientPlayConnectionEvents.INIT.register((handler, client) -> RelayCatalysts.beginClient(handler));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (ClientPlayNetworking.canSend(CatalystPackets.Request.TYPE)) {
                ClientPlayNetworking.send(CatalystPackets.Request.INSTANCE);
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> RelayCatalysts.endClient(handler));
    }
}
