package dev.paul.simpleradiorepeaters.api;

import com.codinglitch.simpleradio.radio.*;
import dev.paul.simpleradiorepeaters.network.TowerRecord;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Optional broadcast endpoints. Core owns RF math; addons own content, playback and receivers. */
public interface BroadcastIntegration {
    default void serverStarted(MinecraftServer server) {}
    default void transmitting(RadioTransmitter transmitter, RadioSource source) {}
    default boolean routesWithoutRelays(RadioTransmitter transmitter) { return false; }
    default boolean ownsReceiver(RadioReceiver receiver) { return false; }
    default Collection<TowerRecord> towers(MinecraftServer server) { return List.of(); }
    default TowerRecord tower(MinecraftServer server, UUID id) { return null; }
    default void blockChanged(ServerLevel level, BlockPos position) {}
}
