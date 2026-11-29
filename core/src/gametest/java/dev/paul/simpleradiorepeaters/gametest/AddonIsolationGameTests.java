package dev.paul.simpleradiorepeaters.gametest;

import dev.paul.simpleradiorepeaters.SimpleRadioRepeaters;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;

public final class AddonIsolationGameTests implements FabricGameTest {
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void stationContentExistsOnlyWhenAddonIsInstalled(GameTestHelper helper) {
        boolean installed = FabricLoader.getInstance().isModLoaded("simpleradio_stations");
        for (String path : new String[]{"radio_station", "station_player", "scanner"}) {
            if (BuiltInRegistries.ITEM.containsKey(SimpleRadioRepeaters.id(path)) != installed)
                throw new GameTestAssertException("Stations alone must own item " + path);
        }
        for (String path : new String[]{"radio_station", "station_player"}) {
            if (BuiltInRegistries.BLOCK.containsKey(SimpleRadioRepeaters.id(path)) != installed
                    || BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(SimpleRadioRepeaters.id(path)) != installed)
                throw new GameTestAssertException("Stations alone must own block and block entity " + path);
        }
        if (BuiltInRegistries.SOUND_EVENT.containsKey(SimpleRadioRepeaters.id("scanner_static")) != installed)
            throw new GameTestAssertException("Stations alone must own scanner audio");
        helper.succeed();
    }
}
