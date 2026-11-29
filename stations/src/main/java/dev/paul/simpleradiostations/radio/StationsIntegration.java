package dev.paul.simpleradiostations.radio;

import com.codinglitch.simpleradio.radio.*;
import dev.paul.simpleradiorepeaters.api.BroadcastIntegration;
import dev.paul.simpleradiorepeaters.network.TowerRecord;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import java.util.Collection;
import java.util.UUID;

/** Narrow extension point: Repeaters never loads or refers to addon implementation classes. */
public final class StationsIntegration implements BroadcastIntegration {
    @Override public void serverStarted(MinecraftServer server) { StationManager.start(server); }
    @Override public void transmitting(RadioTransmitter transmitter, RadioSource source) { ScannerSessions.transmission(transmitter, source); }
    @Override public boolean routesWithoutRelays(RadioTransmitter transmitter) { return transmitter instanceof StationTransmitter; }
    @Override public boolean ownsReceiver(RadioReceiver receiver) { return receiver instanceof ScannerReceiver; }
    @Override public Collection<TowerRecord> towers(MinecraftServer server) { return StationManager.towers(server); }
    @Override public TowerRecord tower(MinecraftServer server, UUID id) {
        var manager = StationManager.get(server);
        var record = manager == null ? null : manager.record(id);
        return record == null ? null : record.tower();
    }
    @Override public void blockChanged(ServerLevel level, BlockPos position) { StationManager.blockChanged(level, position); }
}
