package dev.paul.simpleradiostations;

import dev.paul.simpleradiostations.block.*;
import dev.paul.simpleradiostations.item.ScannerItem;
import dev.paul.simpleradiostations.radio.*;
import dev.paul.simpleradiorepeaters.SimpleRadioRepeaters;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Separate addon; legacy content IDs intentionally preserve alpha.1 saves and resource packs. */
public final class SimpleRadioStations implements ModInitializer {
    public static final String ID = "simpleradio_stations";
    public static final Logger LOGGER = LoggerFactory.getLogger(ID);
    public static final RadioStationBlock RADIO_STATION = new RadioStationBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(3.5f).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK));
    public static final StationPlayerBlock STATION_PLAYER = new StationPlayerBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL).strength(2.5f).sound(SoundType.METAL).pushReaction(PushReaction.BLOCK));
    public static final ScannerItem SCANNER = new ScannerItem();
    public static BlockEntityType<RadioStationBlockEntity> RADIO_STATION_ENTITY;
    public static BlockEntityType<StationPlayerBlockEntity> STATION_PLAYER_ENTITY;
    public static ResourceLocation contentId(String path) { return SimpleRadioRepeaters.id(path); }
    public static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(ID, path); }

    @Override public void onInitialize() {
        Registry.register(BuiltInRegistries.BLOCK, contentId("radio_station"), RADIO_STATION);
        Registry.register(BuiltInRegistries.ITEM, contentId("radio_station"), new BlockItem(RADIO_STATION, new Item.Properties()));
        Registry.register(BuiltInRegistries.BLOCK, contentId("station_player"), STATION_PLAYER);
        Registry.register(BuiltInRegistries.ITEM, contentId("station_player"), new BlockItem(STATION_PLAYER, new Item.Properties()));
        Registry.register(BuiltInRegistries.ITEM, contentId("scanner"), SCANNER);
        RADIO_STATION_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, contentId("radio_station"),
                FabricBlockEntityTypeBuilder.create(RadioStationBlockEntity::new, RADIO_STATION).build());
        STATION_PLAYER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, contentId("station_player"),
                FabricBlockEntityTypeBuilder.create(StationPlayerBlockEntity::new, STATION_PLAYER).build());
        Registry.register(BuiltInRegistries.SOUND_EVENT, contentId("scanner_static"),
                net.minecraft.sounds.SoundEvent.createVariableRangeEvent(contentId("scanner_static")));
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("stations"), FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.simpleradio_stations"))
                .icon(() -> new ItemStack(RADIO_STATION))
                .displayItems((parameters, output) -> {
                    output.accept(RADIO_STATION); output.accept(STATION_PLAYER); output.accept(SCANNER);
                }).build());
        // Saved stations are restored by StationsIntegration before Repeaters restores tower links.
        ServerLifecycleEvents.SERVER_STOPPING.register(ScannerSessions::stop);
        ServerLifecycleEvents.SERVER_STOPPING.register(StationManager::stop);
        ServerTickEvents.START_SERVER_TICK.register(ScannerSessions::startTick);
        ServerTickEvents.END_SERVER_TICK.register(StationManager::tick);
        ServerTickEvents.END_SERVER_TICK.register(ScannerSessions::endTick);
        ServerEntityEvents.ENTITY_LOAD.register(StationManager::wireLoaded);
        ServerEntityEvents.ENTITY_UNLOAD.register(StationManager::wireUnloaded);
        LOGGER.info("Simple Radio Stations ready; stations, disc players and scanners use persistent tower routing.");
    }
}
