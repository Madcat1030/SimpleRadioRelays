package dev.paul.simpleradiorepeaters;

import dev.paul.simpleradiorepeaters.block.*;
import dev.paul.simpleradiorepeaters.item.FrequencyCardItem;
import dev.paul.simpleradiorepeaters.item.RelayAttachmentItem;
import dev.paul.simpleradiorepeaters.item.HandbookItem;
import dev.paul.simpleradiorepeaters.radio.RelayAttachment;
import dev.paul.simpleradiorepeaters.network.CatalystPackets;
import dev.paul.simpleradiorepeaters.network.TowerManager;
import dev.paul.simpleradiorepeaters.radio.RelayCatalysts;
import dev.paul.simpleradiorepeaters.radio.RelayDiagnostics;
import dev.paul.simpleradiorepeaters.radio.RelayPerformance;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import static net.minecraft.commands.Commands.literal;

public final class SimpleRadioRepeaters implements ModInitializer {
    public static final String ID = "simpleradio_repeaters";
    public static final Logger LOGGER = LoggerFactory.getLogger(ID);
    public static final RelayBlock RELAY = new RelayBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(3.5f).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK));
    public static final ChannelBankBlock CHANNEL_BANK = new ChannelBankBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(3.5f).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK));
    public static final TransponderBlock TRANSPONDER = new TransponderBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(3.5f).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK));
    public static final RelayMonitorBlock RELAY_MONITOR = new RelayMonitorBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(3.5f).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK));
    public static final RadioStationBlock RADIO_STATION = new RadioStationBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(3.5f).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK));
    public static final StationPlayerBlock STATION_PLAYER = new StationPlayerBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(2.5f).sound(SoundType.METAL).pushReaction(PushReaction.BLOCK));
    public static final dev.paul.simpleradiorepeaters.item.ScannerItem SCANNER = new dev.paul.simpleradiorepeaters.item.ScannerItem();
    public static BlockEntityType<RadioStationBlockEntity> RADIO_STATION_ENTITY;
    public static BlockEntityType<StationPlayerBlockEntity> STATION_PLAYER_ENTITY;
    public static final FrequencyCardItem CARD = new FrequencyCardItem(new Item.Properties().stacksTo(1));
    public static final HandbookItem HANDBOOK = new HandbookItem();
    public static final RelayAttachmentItem COPPER_AMPLIFIER = new RelayAttachmentItem(RelayAttachment.COPPER_AMPLIFIER);
    public static final RelayAttachmentItem REDSTONE_AMPLIFIER = new RelayAttachmentItem(RelayAttachment.REDSTONE_AMPLIFIER);
    public static final RelayAttachmentItem RELAY_AMPLIFIER = new RelayAttachmentItem(RelayAttachment.AMPLIFIER);
    public static BlockEntityType<RelayBlockEntity> RELAY_ENTITY;
    public static BlockEntityType<ChannelBankBlockEntity> CHANNEL_BANK_ENTITY;
    public static BlockEntityType<TransponderBlockEntity> TRANSPONDER_ENTITY;
    public static BlockEntityType<RelayMonitorBlockEntity> RELAY_MONITOR_ENTITY;

    public static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(ID, path); }
    private static void syncCatalysts(ServerPlayer player) {
        if (ServerPlayNetworking.canSend(player, CatalystPackets.Catalog.TYPE)) {
            ServerPlayNetworking.send(player, new CatalystPackets.Catalog(RelayCatalysts.items()));
        }
    }
    @Override public void onInitialize() {
        RepeatersConfig.load();
        dev.paul.simpleradiorepeaters.radio.RelayIntegrations.initialize();
        Registry.register(BuiltInRegistries.BLOCK, id("relay"), RELAY);
        Registry.register(BuiltInRegistries.ITEM, id("relay"), new BlockItem(RELAY, new Item.Properties()));
        Registry.register(BuiltInRegistries.BLOCK, id("channel_bank"), CHANNEL_BANK);
        Registry.register(BuiltInRegistries.ITEM, id("channel_bank"), new BlockItem(CHANNEL_BANK, new Item.Properties()));
        Registry.register(BuiltInRegistries.BLOCK, id("transponder"), TRANSPONDER);
        Registry.register(BuiltInRegistries.ITEM, id("transponder"), new BlockItem(TRANSPONDER, new Item.Properties()));
        Registry.register(BuiltInRegistries.BLOCK, id("relay_monitor"), RELAY_MONITOR);
        Registry.register(BuiltInRegistries.ITEM, id("relay_monitor"), new BlockItem(RELAY_MONITOR, new Item.Properties()));
        Registry.register(BuiltInRegistries.BLOCK, id("radio_station"), RADIO_STATION);
        Registry.register(BuiltInRegistries.ITEM, id("radio_station"), new BlockItem(RADIO_STATION, new Item.Properties()));
        Registry.register(BuiltInRegistries.BLOCK, id("station_player"), STATION_PLAYER);
        Registry.register(BuiltInRegistries.ITEM, id("station_player"), new BlockItem(STATION_PLAYER, new Item.Properties()));
        Registry.register(BuiltInRegistries.ITEM, id("scanner"), SCANNER);
        RADIO_STATION_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("radio_station"),
                FabricBlockEntityTypeBuilder.create(RadioStationBlockEntity::new, RADIO_STATION).build());
        STATION_PLAYER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("station_player"),
                FabricBlockEntityTypeBuilder.create(StationPlayerBlockEntity::new, STATION_PLAYER).build());
        Registry.register(BuiltInRegistries.SOUND_EVENT, id("scanner_static"), net.minecraft.sounds.SoundEvent.createVariableRangeEvent(id("scanner_static")));
        Registry.register(BuiltInRegistries.ITEM, id("frequency_card"), CARD);
        Registry.register(BuiltInRegistries.ITEM, id("handbook"), HANDBOOK);
        Registry.register(BuiltInRegistries.ITEM, id("copper_amplifier"), COPPER_AMPLIFIER);
        Registry.register(BuiltInRegistries.ITEM, id("redstone_amplifier"), REDSTONE_AMPLIFIER);
        Registry.register(BuiltInRegistries.ITEM, id("relay_amplifier"), RELAY_AMPLIFIER);
        RELAY_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("relay"),
                FabricBlockEntityTypeBuilder.create(RelayBlockEntity::new, RELAY).build());
        CHANNEL_BANK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("channel_bank"),
                FabricBlockEntityTypeBuilder.create(ChannelBankBlockEntity::new, CHANNEL_BANK).build());
        TRANSPONDER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("transponder"),
                FabricBlockEntityTypeBuilder.create(TransponderBlockEntity::new, TRANSPONDER).build());
        RELAY_MONITOR_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("relay_monitor"),
                FabricBlockEntityTypeBuilder.create(RelayMonitorBlockEntity::new, RELAY_MONITOR).build());
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("repeaters"), FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.simpleradio_repeaters"))
                .icon(() -> new ItemStack(RELAY))
                .displayItems((parameters, output) -> {
                    output.accept(RADIO_STATION); output.accept(STATION_PLAYER); output.accept(SCANNER);
                    output.accept(HANDBOOK); output.accept(RELAY); output.accept(CHANNEL_BANK); output.accept(TRANSPONDER); output.accept(RELAY_MONITOR); output.accept(CARD);
                    output.accept(COPPER_AMPLIFIER); output.accept(REDSTONE_AMPLIFIER); output.accept(RELAY_AMPLIFIER);
                }).build());
        ServerLifecycleEvents.SERVER_STARTED.register(dev.paul.simpleradiorepeaters.radio.StationManager::start);
        ServerLifecycleEvents.SERVER_STARTED.register(TowerManager::start);
        ServerLifecycleEvents.SERVER_STOPPING.register(dev.paul.simpleradiorepeaters.radio.ScannerSessions::stop);
        ServerLifecycleEvents.SERVER_STOPPING.register(dev.paul.simpleradiorepeaters.radio.StationManager::stop);
        ServerTickEvents.START_SERVER_TICK.register(dev.paul.simpleradiorepeaters.radio.ScannerSessions::startTick);
        ServerTickEvents.END_SERVER_TICK.register(dev.paul.simpleradiorepeaters.radio.StationManager::tick);
        ServerTickEvents.END_SERVER_TICK.register(dev.paul.simpleradiorepeaters.radio.ScannerSessions::endTick);
        ServerLifecycleEvents.SERVER_STOPPING.register(RelayPerformance::stopping);
        ServerLifecycleEvents.SERVER_STOPPED.register(TowerManager::stop);
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) {
                TowerManager.resourcesReloaded(server, "server_datapack_reload");
                server.getPlayerList().getPlayers().forEach(SimpleRadioRepeaters::syncCatalysts);
            }
        });
        PayloadTypeRegistry.playS2C().register(CatalystPackets.Catalog.TYPE, CatalystPackets.Catalog.CODEC);
        PayloadTypeRegistry.playC2S().register(CatalystPackets.Request.TYPE, CatalystPackets.Request.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CatalystPackets.Request.TYPE, (packet, context) -> {
            var player = context.player();
            if (context.server().getPlayerList().getPlayer(player.getUUID()) == player) {
                syncCatalysts(player);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(TowerManager::tick);
        ServerTickEvents.END_SERVER_TICK.register(RelayPerformance::tick);
        ServerChunkEvents.CHUNK_LOAD.register(TowerManager::chunkLoaded);
        ServerChunkEvents.CHUNK_UNLOAD.register(TowerManager::chunkUnloaded);
        ServerEntityEvents.ENTITY_LOAD.register(TowerManager::wireLoaded);
        ServerEntityEvents.ENTITY_UNLOAD.register(TowerManager::wireUnloaded);
        ServerEntityEvents.ENTITY_LOAD.register(dev.paul.simpleradiorepeaters.radio.StationManager::wireLoaded);
        ServerEntityEvents.ENTITY_UNLOAD.register(dev.paul.simpleradiorepeaters.radio.StationManager::wireUnloaded);
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> {
            dispatcher.register(literal("radiorepeaters")
                .then(RelayPerformance.commands())
                .then(dev.paul.simpleradiorepeaters.terrain.TerrainCommands.commands())
                .then(literal("status").executes(context -> {
                    TowerManager manager = TowerManager.get(context.getSource().getServer());
                    context.getSource().sendSuccess(() -> Component.literal(manager == null
                            ? "Repeater network is starting." : manager.summary()), false);
                    return 1;
                }))
                .then(literal("list").requires(source -> source.hasPermission(2)).executes(context -> {
                    TowerManager manager = TowerManager.get(context.getSource().getServer());
                    if (manager != null) for (String line : manager.describe())
                        context.getSource().sendSuccess(() -> Component.literal(line), false);
                    return 1;
                }))
                .then(literal("diagnose").requires(source -> source.hasPermission(2)).executes(context -> {
                    for (String line : RelayDiagnostics.describe(context.getSource().getPlayerOrException()))
                        LOGGER.info("[relay-diagnostic] {}", line);
                    context.getSource().sendSuccess(() -> Component.literal("Relay diagnostics written to logs/latest.log. No radios or relay settings were changed."), false);
                    return 1;
                }))
                .then(literal("refresh").requires(source -> source.hasPermission(2)).executes(context -> {
                    TowerManager manager = TowerManager.get(context.getSource().getServer());
                    if (manager != null) manager.refreshLoaded();
                    context.getSource().sendSuccess(() -> Component.literal("Checking saved relays and card banks in loaded chunks and refreshing loaded antennas."), false);
                    return 1;
                })));
        });
        LOGGER.info("Simple Radio Repeaters ready; persistent towers do not force-load chunks.");
    }
}
