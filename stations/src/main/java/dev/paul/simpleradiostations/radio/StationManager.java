package dev.paul.simpleradiostations.radio;
import dev.paul.simpleradiostations.SimpleRadioStations;
import dev.paul.simpleradiorepeaters.radio.*;

import com.codinglitch.simpleradio.SimpleRadioApi;
import com.codinglitch.simpleradio.ServerSimpleRadioApi;
import com.codinglitch.simpleradio.central.*;
import com.codinglitch.simpleradio.radio.*;
import dev.paul.simpleradiostations.block.*;
import dev.paul.simpleradiorepeaters.network.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Persistent programmes advance without a chunk ticket, receiver, or continuous audio pipeline. */
public final class StationManager {
    private static final Map<MinecraftServer, StationManager> SERVERS = new WeakHashMap<>();
    private final MinecraftServer server;
    private final StationSavedData data;
    private final Map<UUID, StationTransmitter> transmitters = new HashMap<>();
    private final Map<UUID, RadioSpeaker> localSpeakers = new HashMap<>();
    private final Map<UUID, Long> audienceChecked = new HashMap<>();
    private final Map<UUID, Boolean> audiences = new HashMap<>();
    private final Map<RadioSpeaker, Map<Long, Long>> deliveries = new IdentityHashMap<>();
    private final Set<com.codinglitch.simpleradio.core.registry.entities.Wire> pendingWires = new HashSet<>();
    private StationManager(MinecraftServer server, StationSavedData data) { this.server = server; this.data = data; }
    public static StationManager get(MinecraftServer server) { return SERVERS.get(server); }
    public static void start(MinecraftServer server) {
        StationSavedData data = server.overworld().getDataStorage().computeIfAbsent(StationSavedData::load, StationSavedData::new, StationSavedData.NAME);
        StationManager manager = new StationManager(server, data); SERVERS.put(server, manager);
        for (StationRecord record : data.stations.values()) manager.transmitter(record);
    }
    public static void stop(MinecraftServer server) {
        StationManager manager = SERVERS.remove(server);
        if (manager != null) {
            manager.transmitters.values().forEach(tx -> RadioRouters.unregister(tx, false));
            manager.localSpeakers.values().forEach(speaker -> RadioRouters.unregister(speaker, false));
        }
    }
    public static UUID localId(UUID station) { return UUID.nameUUIDFromBytes((station + "/local").getBytes(StandardCharsets.UTF_8)); }
    public StationRecord record(UUID id) { return data.stations.get(id); }
    public static Collection<TowerRecord> towers(MinecraftServer server) {
        StationManager manager = get(server);
        return manager == null ? List.of() : manager.data.stations.values().stream().map(StationRecord::tower).toList();
    }
    public static void listenersChanged(MinecraftServer server) {
        StationManager manager = get(server); if (manager != null) manager.audienceChecked.clear();
    }
    public void publish(StationRecord record) {
        for (StationRecord old : List.copyOf(data.stations.values())) {
            if (!old.tower().id().equals(record.tower().id()) && old.tower().dimension().equals(record.tower().dimension())
                    && old.tower().position().equals(record.tower().position())) {
                ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.tryParse(old.tower().dimension())));
                if (level != null) remove(level, old.tower().position());
            }
        }
        if (!record.equals(data.stations.put(record.tower().id(), record))) {
            data.setDirty(); audienceChecked.remove(record.tower().id());
            transmitter(record);
        }
    }
    public void remove(ServerLevel level, BlockPos pos) {
        List<UUID> ids = data.stations.values().stream().filter(r -> r.tower().dimension().equals(level.dimension().location().toString())
                && r.tower().position().equals(pos)).map(r -> r.tower().id()).toList();
        for (UUID id : ids) {
            StationTransmitter tx = transmitters.remove(id);
            if (tx != null) RadioRouters.unregister(tx, false);
            RadioSpeaker local = localSpeakers.remove(id);
            if (local != null) RadioRouters.unregister(local, false);
            data.stations.remove(id); audienceChecked.remove(id); audiences.remove(id);
            ActiveBroadcasts.remove(server, id); data.setDirty();
        }
    }
    public StationTransmitter transmitter(StationRecord record) {
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.tryParse(record.tower().dimension())));
        if (level == null) return null;
        ChannelKey channel = record.tower().channels().stream().findFirst().orElse(new ChannelKey("000.00", "FM"));
        Frequency frequency = ServerSimpleRadioApi.getInstance().frequencies().getOrCreate(channel.frequency(), channel.mode());
        StationTransmitter tx = transmitters.get(record.tower().id());
        if (tx == null) {
            tx = new StationTransmitter(record, frequency,
                    WorldlyPosition.of(record.tower().antennaBase().getCenter().toVector3f(), level));
            SimpleRadioApi.registerRouterSided(tx, false, frequency);
            transmitters.put(record.tower().id(), tx);
        } else if (tx.frequency != frequency) {
            RadioRouters.retune(tx, frequency, false);
        }
        tx.update(record);
        tx.position = WorldlyPosition.of(record.tower().antennaBase().getCenter().toVector3f(), level);
        return tx;
    }
    public static void tick(MinecraftServer server) {
        StationManager manager = get(server); if (manager != null) manager.tick();
    }
    private void tick() {
        for (var wire : List.copyOf(pendingWires)) {
            pendingWires.remove(wire);
            if (wire.isValid() && wire.level() instanceof ServerLevel level) wireChanged(level, wire, false);
        }
        long now = server.overworld().getGameTime();
        if (now % 20 == 0) for (StationRecord record : List.copyOf(data.stations.values())) {
            ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.tryParse(record.tower().dimension())));
            if (level != null && level.hasChunkAt(record.tower().position())
                    && !level.getBlockState(record.tower().position()).is(dev.paul.simpleradiostations.SimpleRadioStations.RADIO_STATION))
                remove(level, record.tower().position());
        }
        if (now % 5 == 0) for (StationRecord record : List.copyOf(data.stations.values())) {
            StationTransmitter tx = transmitter(record);
            if (tx == null) continue;
            if (record.broadcasts(now)) {
                RadioSource programme = programme(record, tx.getLocation(), now);
                // Presence remains visible while there are zero receivers. No audio route is run here.
                ActiveBroadcasts.remember(tx, programme, 15);
                UUID id = record.tower().id();
                if (hasAudience(tx, programme, now)) tx.route(programme);
            } else ActiveBroadcasts.removeProgramme(server, record.tower().id());
            localPlayback(record, tx, now);
        }
        // Sound events continue client-side until stopped; losing RF, retuning, and mode changes must stop them too.
        for (var entry : deliveries.entrySet()) entry.getValue().entrySet().removeIf(delivery -> {
            if (now - delivery.getValue() <= 12) return false;
            RadioSource stop = new RadioSource(entry.getKey().reference, entry.getKey().getLocation(), "", 0);
            stop.seed = delivery.getKey(); entry.getKey().speak(stop); return true;
        });
        deliveries.entrySet().removeIf(entry -> entry.getValue().isEmpty());
    }
    private boolean hasAudience(StationTransmitter transmitter, RadioSource source, long now) {
        UUID id = transmitter.reference;
        if (now - audienceChecked.getOrDefault(id, Long.MIN_VALUE / 2) >= 20) {
            audiences.put(id, SignalPaths.hasOutput(transmitter, source)); audienceChecked.put(id, now);
        }
        return audiences.getOrDefault(id, false);
    }
    public static boolean microphoneAudience(StationTransmitter transmitter, RadioSource source) {
        if (!(transmitter.getLocation().level instanceof ServerLevel level)) return false;
        StationManager manager = get(level.getServer());
        if (manager == null) return false;
        ActiveBroadcasts.remember(transmitter, source, 10);
        return manager.hasAudience(transmitter, source, level.getServer().overworld().getGameTime());
    }
    private RadioSource programme(StationRecord record, WorldlyPosition origin, long now) {
        RadioSource source = new RadioSource(record.programme(), origin, record.sound(), 1);
        source.offset = record.clock().seconds(now); source.seed = record.programme().getLeastSignificantBits();
        source.activity = 1;
        BroadcastSourceState state = (BroadcastSourceState) source;
        state.stations$setProgramme(record.programme()); state.stations$setStreamOwner(record.programme());
        return source;
    }
    private void localPlayback(StationRecord record, StationTransmitter tx, long now) {
        if (!record.playing(now) || record.muted()) return;
        ServerLevel level = (ServerLevel) tx.getLocation().level;
        BlockPos playerPos = record.tower().position().above();
        if (!level.hasChunkAt(playerPos) || level.players().stream().noneMatch(p -> p.distanceToSqr(playerPos.getX(), playerPos.getY(), playerPos.getZ()) < 2500)) return;
        RadioSpeaker speaker = localSpeakers.computeIfAbsent(record.tower().id(), id -> {
            RadioSpeaker created = new StationLocalSpeaker(WorldlyPosition.of(playerPos.getCenter().toVector3f(), level), id);
            created.range = 16; return created;
        });
        speaker.speak(programme(record, speaker.getLocation(), now));
    }
    public static void delivered(RadioSpeaker speaker, RadioSource source) {
        if (source.data != null || source.sound == null || source.sound.isEmpty()
                || ((BroadcastSourceState) source).stations$getProgramme() == null
                || speaker.getLocation() == null || !(speaker.getLocation().level instanceof ServerLevel level)) return;
        StationManager manager = get(level.getServer());
        if (manager != null) manager.deliveries.computeIfAbsent(speaker, k -> new HashMap<>())
                .put(source.seed, level.getServer().overworld().getGameTime());
    }
    public static void blockChanged(ServerLevel level, BlockPos position) {
        StationManager manager = get(level.getServer()); if (manager == null) return;
        for (StationRecord record : List.copyOf(manager.data.stations.values())) {
            if (!record.tower().dimension().equals(level.dimension().location().toString())) continue;
            if (record.tower().footprint().contains(position.asLong())) {
                if (level.hasChunkAt(record.tower().position())
                        && level.getBlockEntity(record.tower().position()) instanceof RadioStationBlockEntity station) station.invalidateAntenna();
                else manager.publish(new StationRecord(record.tower().invalidate(), record.mode(), record.sound(), record.clock(), record.programme(), record.muted()));
            }
        }
    }
    public static void wireLoaded(net.minecraft.world.entity.Entity entity, ServerLevel level) {
        StationManager manager = get(level.getServer());
        if (manager != null && entity instanceof com.codinglitch.simpleradio.core.registry.entities.Wire wire)
            manager.pendingWires.add(wire);
    }
    public static void wireUnloaded(net.minecraft.world.entity.Entity entity, ServerLevel level) {
        StationManager manager = get(level.getServer());
        if (manager == null || !(entity instanceof com.codinglitch.simpleradio.core.registry.entities.Wire wire)) return;
        manager.pendingWires.remove(wire);
        if (wire.getRemovalReason() != null && wire.getRemovalReason().shouldDestroy()) manager.wireChanged(level, wire, true);
    }
    private void wireChanged(ServerLevel level, com.codinglitch.simpleradio.core.registry.entities.Wire wire, boolean broken) {
        Set<Long> endpoints = new HashSet<>();
        for (var router : new RadioRouter[]{wire.getFromRouter(), wire.getToRouter()})
            if (router != null && router.getLocation() != null && router.getLocation().level == level)
                endpoints.add(router.getLocation().blockPos().asLong());
        if (endpoints.isEmpty()) endpoints.add(wire.blockPosition().asLong());
        for (StationRecord record : List.copyOf(data.stations.values())) {
            if (!record.tower().dimension().equals(level.dimension().location().toString())
                    || Collections.disjoint(record.tower().footprint(), endpoints)) continue;
            if (level.hasChunkAt(record.tower().position())
                    && level.getBlockEntity(record.tower().position()) instanceof RadioStationBlockEntity station) {
                if (broken) station.invalidateAntenna(); else station.markDirty();
            }
            else if (broken) publish(new StationRecord(record.tower().invalidate(), record.mode(), record.sound(), record.clock(), record.programme(), record.muted()));
        }
    }
}
