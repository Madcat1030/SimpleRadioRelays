package dev.paul.simpleradiostations.radio;
import dev.paul.simpleradiostations.SimpleRadioStations;
import dev.paul.simpleradiorepeaters.radio.*;

import com.codinglitch.simpleradio.SimpleRadioApi;
import com.codinglitch.simpleradio.central.*;
import com.codinglitch.simpleradio.radio.*;
import dev.paul.simpleradiostations.item.ScannerData;
import dev.paul.simpleradiorepeaters.network.ChannelKey;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import java.util.*;

/** Server-thread reception, grouped by original input frame and resolved separately for every talker. */
public final class ScannerSessions {
    private static final Map<Level, Map<UUID, Session>> LEVELS = new WeakHashMap<>();
    private static final Map<MinecraftServer, Map<RelayFrame, Map<Session, List<SignalPaths.Reception>>>> PENDING = new WeakHashMap<>();
    private ScannerSessions() {}

    public static ItemStack heldStack(Entity entity) {
        if (!(entity instanceof Player player)) return ItemStack.EMPTY;
        if (player.getMainHandItem().is(SimpleRadioStations.SCANNER)) return player.getMainHandItem();
        return player.getOffhandItem().is(SimpleRadioStations.SCANNER) ? player.getOffhandItem() : ItemStack.EMPTY;
    }
    public static boolean held(Entity entity, UUID id) {
        ItemStack stack = heldStack(entity);
        CompoundTag tag = ScannerData.read(stack);
        return !stack.isEmpty() && tag.hasUUID("ScannerId") && id.equals(tag.getUUID("ScannerId"));
    }
    public static Session touch(Player player) {
        ItemStack stack = heldStack(player);
        if (stack.isEmpty()) return null;
        CompoundTag tag = ScannerData.read(stack);
        if (!tag.hasUUID("ScannerId")) {
            if (player.level().isClientSide) return null;
            tag.putUUID("ScannerId", UUID.randomUUID()); ScannerData.write(stack, tag);
        }
        UUID id = tag.getUUID("ScannerId");
        Map<UUID, Session> sessions = LEVELS.computeIfAbsent(player.level(), k -> new HashMap<>());
        Session session = sessions.get(id);
        // Creative copies and moving the item between owners must never share receiver identities.
        if (session != null && session.player != player) {
            if (player.level().isClientSide) return null;
            id = UUID.randomUUID(); tag.putUUID("ScannerId", id); ScannerData.write(stack, tag); session = null;
        }
        ChannelKey channel = ChannelKey.from(tag);
        if (channel == null) channel = zero(player.level());
        if (session == null) { session = new Session(player, id, channel); sessions.put(id, session); }
        else if (session.closed || !session.receiver.valid || !session.speaker.valid) {
            session.close(); session = new Session(player, id, channel); sessions.put(id, session);
        }
        else if (!channel.equals(session.channel)) session.tune(channel);
        return session;
    }
    private static ChannelKey zero(Level level) {
        var api = SimpleRadioApi.getInstance(level.isClientSide);
        return new ChannelKey(api.frequencies().defaultFrequency().replaceAll("[A-Za-z]+$", ""), "FM");
    }

    public static void startTick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) touch(player);
        for (var entry : List.copyOf(LEVELS.entrySet())) {
            if (entry.getKey().isClientSide || entry.getKey().getServer() != server) continue;
            entry.getValue().values().removeIf(session -> {
                if (session.player.level() != entry.getKey() || session.player.isRemoved() || !held(session.player, session.id)) {
                    session.close(); return true;
                }
                return false;
            });
        }
    }
    public static void clientTick(Level level) {
        for (Player player : level.players()) touch(player);
        Map<UUID, Session> sessions = LEVELS.get(level);
        if (sessions != null) sessions.values().removeIf(session -> {
            if (session.player.isRemoved() || !held(session.player, session.id)) { session.close(); return true; }
            return false;
        });
    }
    public static void clearClient() {
        for (Level level : List.copyOf(LEVELS.keySet())) if (level.isClientSide) {
            LEVELS.remove(level).values().forEach(Session::close);
        }
    }
    public static void scan(Player player, ItemStack stack, boolean down) {
        if (stack != heldStack(player)) return;
        Session session = touch(player);
        if (session == null || !(player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel)) return;
        TreeSet<ChannelKey> receivable = new TreeSet<>();
        var emissions = ActiveBroadcasts.get(serverLevel.getServer());
        for (var emission : emissions) for (ChannelKey channel : SignalPaths.channels(emission.transmitter(), emission.template()))
            if (!SignalPaths.find(emission.transmitter(), emission.template(), session.receiver, channel).isEmpty()) receivable.add(channel);
        ChannelKey zero = zero(player.level());
        ChannelKey next = down ? receivable.lower(session.channel) : receivable.higher(session.channel);
        if (down && session.channel.equals(zero)) next = receivable.isEmpty() ? null : receivable.last();
        if (next == null) next = zero;
        session.tune(next);
        CompoundTag tag = ScannerData.read(stack);
        tag.putString("frequency", next.frequency()); tag.putString("modulation", next.modulation());
        tag.putInt("Signal", 0); tag.putBoolean("Near", false); ScannerData.write(stack, tag);
        session.lastDetection = List.of();
        session.lastDetectionTick = Long.MIN_VALUE;
        session.stopSounds();
        StationManager.listenersChanged(serverLevel.getServer());
    }

    public static void transmission(RadioTransmitter transmitter, RadioSource source) {
        if (transmitter.getLocation() == null || !(transmitter.getLocation().level instanceof net.minecraft.server.level.ServerLevel level)
                || !level.getServer().isSameThread() || !source.isValid() || !transmitter.active) return;
        if (source.data == null && (source.sound == null || source.sound.isEmpty() || source.volume <= 0)) return;
        ActiveBroadcasts.remember(transmitter, source, source.data == null ? 15 : 10);
        BroadcastSourceState state = (BroadcastSourceState) source;
        RelayFrame frame = state.repeaters$getFrame();
        if (frame == null) { frame = new RelayFrame(); state.repeaters$setFrame(frame); }
        var pending = PENDING.computeIfAbsent(level.getServer(), k -> new LinkedHashMap<>())
                .computeIfAbsent(frame, k -> new HashMap<>());
        for (var entry : LEVELS.entrySet()) {
            if (entry.getKey().isClientSide || entry.getKey().getServer() != level.getServer()) continue;
            for (Session session : entry.getValue().values()) if (held(session.player, session.id)) {
                List<SignalPaths.Reception> receptions = SignalPaths.find(transmitter, source, session.receiver, session.channel);
                for (var reception : receptions) if (reception.departure().level() == session.player.level())
                    pending.computeIfAbsent(session, k -> new ArrayList<>()).add(reception);
            }
        }
    }

    public static void endTick(MinecraftServer server) {
        var pending = PENDING.remove(server);
        if (pending != null) for (var deliveries : pending.values()) for (var delivery : deliveries.entrySet())
            delivery.getKey().deliver(delivery.getValue());
        long now = server.overworld().getGameTime();
        if (now % 5 != 0) return;
        for (var entry : LEVELS.entrySet()) {
            if (entry.getKey().isClientSide || entry.getKey().getServer() != server) continue;
            for (Session session : entry.getValue().values()) session.detect(server, now);
        }
    }
    public static void stop(MinecraftServer server) {
        PENDING.remove(server); ActiveBroadcasts.stop(server);
        for (Level level : List.copyOf(LEVELS.keySet())) if (!level.isClientSide && level.getServer() == server)
            LEVELS.remove(level).values().forEach(Session::close);
    }

    public static final class Session {
        final Player player;
        final UUID id;
        ChannelKey channel;
        final ScannerReceiver receiver;
        final RadioSpeaker speaker;
        final Map<UUID, String> selected = new HashMap<>();
        final Set<Long> sounds = new HashSet<>();
        List<SignalPaths.Reception> lastDetection = List.of();
        long lastDetectionTick = Long.MIN_VALUE;
        boolean closed;
        Session(Player player, UUID id, ChannelKey channel) {
            this.player = player; this.id = id; this.channel = channel;
            Frequency frequency = SimpleRadioApi.getInstance(player.level().isClientSide).frequencies().getOrCreate(channel.frequency(), channel.mode());
            receiver = new ScannerReceiver(frequency, player, id);
            speaker = new ScannerSpeaker(player, UUID.nameUUIDFromBytes((id + "/speaker").getBytes(java.nio.charset.StandardCharsets.UTF_8)), id);
            receiver.routers.add(speaker);
            speaker.range = 4; speaker.category = CommonRadioPlugin.TRANSCEIVERS_CATEGORY;
        }
        void tune(ChannelKey value) {
            RadioRouters.retune(receiver, SimpleRadioApi.getInstance(player.level().isClientSide).frequencies().getOrCreate(value.frequency(), value.mode()), player.level().isClientSide);
            if (!player.level().isClientSide) {
                var pending = PENDING.get(player.level().getServer());
                if (pending != null) pending.values().forEach(deliveries -> deliveries.remove(this));
            }
            channel = value; selected.clear();
        }
        double angle(SignalPaths.Reception reception) {
            Vec3 delta = reception.departure().position().subtract(player.getEyePosition());
            if (delta.lengthSqr() < .01) return 0;
            return Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, player.getLookAngle().normalize().dot(delta.normalize())))));
        }
        SignalPaths.Reception choose(List<SignalPaths.Reception> options, UUID stream) {
            SignalPaths.Reception best = null, incumbent = null;
            double bestScore = -1, incumbentScore = -1;
            for (var option : options) {
                if (option.departure().level() != player.level()) continue;
                double score = ScannerMath.score(angle(option), option.severity());
                if (score > bestScore) { best = option; bestScore = score; }
                if (option.emitter().equals(selected.get(stream)) && score > incumbentScore) { incumbent = option; incumbentScore = score; }
            }
            if (incumbent != null && ScannerMath.retain(incumbentScore, bestScore)) best = incumbent;
            if (best != null) selected.put(stream, best.emitter());
            return best;
        }
        void deliver(List<SignalPaths.Reception> options) {
            if (closed || !held(player, id) || options.isEmpty()) return;
            RadioSource original = options.get(0).source();
            UUID stream = ((BroadcastSourceState) original).stations$getStreamOwner();
            if (stream == null) stream = original.getRealOwner();
            var best = choose(options, stream);
            if (best == null) return;
            RadioSource source = best.source().copy();
            source.owner = stream; source.originalOwner = stream;
            source.volume *= (float) ScannerMath.gain(angle(best));
            // Carrier origin is the local RF departure; original voice identity remains intact.
            source.origin = WorldlyPosition.of(best.departure().position().toVector3f(), player.level());
            speaker.speak(source);
            if (source.data == null) sounds.add(source.seed);
        }
        void detect(MinecraftServer server, long now) {
            if (!held(player, id)) return;
            List<SignalPaths.Reception> options = new ArrayList<>();
            for (var emission : ActiveBroadcasts.get(server))
                for (var path : SignalPaths.find(emission.transmitter(), emission.template(), receiver, channel))
                    if (path.departure().level() == player.level()) options.add(path);
            lastDetection = options; lastDetectionTick = now;
            Map<UUID, List<SignalPaths.Reception>> streams = new HashMap<>();
            for (var option : options) {
                UUID stream = ((BroadcastSourceState) option.source()).stations$getStreamOwner();
                if (stream == null) stream = option.source().getRealOwner();
                streams.computeIfAbsent(stream, k -> new ArrayList<>()).add(option);
            }
            List<SignalPaths.Reception> resolved = new ArrayList<>();
            streams.forEach((stream, paths) -> { var selected = choose(paths, stream); if (selected != null) resolved.add(selected); });
            if (selected.size() > 512) selected.keySet().retainAll(streams.keySet());
            var best = choose(resolved, id);
            int signal = best == null ? 0 : angle(best) <= 45 ? 2 : 1;
            boolean near = best != null && player.position().distanceTo(best.departure().position()) < 500;
            ItemStack stack = heldStack(player); CompoundTag tag = ScannerData.read(stack);
            if (tag.getInt("Signal") != signal || tag.getBoolean("Near") != near) {
                tag.putInt("Signal", signal); tag.putBoolean("Near", near); ScannerData.write(stack, tag);
            }
            if (best == null) { stopSounds(); return; }
            float noiseVolume = .002f;
            for (var path : resolved) {
                float noise = (float) ScannerMath.staticAmount(path.distance(), path.range());
                float gain = (float) ScannerMath.gain(angle(path));
                noiseVolume = Math.max(noiseVolume, .002f + noise * (.018f + .16f * gain));
            }
            // Noise from a weak second talker remains audible even alongside a clean nearby voice.
            RadioSource hiss = new RadioSource(id, speaker.getLocation(), "simpleradio_repeaters:scanner_static", noiseVolume);
            hiss.seed = Long.MIN_VALUE; hiss.transmissionPower = hiss.transmissionCap = 1000;
            hiss.frequencingType = com.codinglitch.simpleradio.core.registry.SimpleRadioFrequencing.TRANSCEIVER.id;
            speaker.speak(hiss); sounds.add(hiss.seed);
        }
        void stopSounds() {
            if (player.level().isClientSide) return;
            for (long seed : sounds) {
                RadioSource stop = new RadioSource(id, speaker.getLocation(), "", 0);
                stop.seed = seed; speaker.speak(stop);
            }
            sounds.clear();
        }
        void close() {
            if (closed) return;
            closed = true;
            stopSounds(); receiver.active = false; speaker.active = false;
            RadioRouters.unregister(receiver, player.level().isClientSide);
            RadioRouters.unregister(speaker, player.level().isClientSide);
        }
    }
}
