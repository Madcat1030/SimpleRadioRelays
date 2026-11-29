package dev.paul.simpleradiorepeaters.radio;

import com.codinglitch.simpleradio.radio.*;
import dev.paul.simpleradiorepeaters.api.BroadcastIntegration;
import dev.paul.simpleradiorepeaters.network.TowerRecord;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import java.util.*;

/** An empty extension list leaves Repeaters independent of optional broadcasting addons. */
public final class BroadcastIntegrations {
    private static List<BroadcastIntegration> extensions = List.of();
    private BroadcastIntegrations() {}
    public static void initialize() {
        extensions = List.copyOf(FabricLoader.getInstance().getEntrypoints(
                "simpleradio_repeaters:broadcast", BroadcastIntegration.class));
    }
    public static void serverStarted(MinecraftServer server) { extensions.forEach(e -> e.serverStarted(server)); }
    public static void transmitting(RadioTransmitter transmitter, RadioSource source) {
        extensions.forEach(e -> e.transmitting(transmitter, source));
    }
    public static boolean routesWithoutRelays(RadioTransmitter transmitter) {
        return extensions.stream().anyMatch(e -> e.routesWithoutRelays(transmitter));
    }
    public static boolean ownsReceiver(RadioReceiver receiver) {
        return extensions.stream().anyMatch(e -> e.ownsReceiver(receiver));
    }
    public static Collection<TowerRecord> towers(MinecraftServer server) {
        return extensions.stream().flatMap(e -> e.towers(server).stream()).toList();
    }
    public static TowerRecord tower(MinecraftServer server, UUID id) {
        for (var extension : extensions) { var tower = extension.tower(server, id); if (tower != null) return tower; }
        return null;
    }
    public static void blockChanged(ServerLevel level, BlockPos position) {
        extensions.forEach(e -> e.blockChanged(level, position));
    }
}
