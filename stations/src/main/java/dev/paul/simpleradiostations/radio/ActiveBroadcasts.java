package dev.paul.simpleradiostations.radio;

import com.codinglitch.simpleradio.radio.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import java.util.*;

/** Metadata only: an idle station advertises here without allocating or routing audio frames. */
public final class ActiveBroadcasts {
    public record Emission(RadioTransmitter transmitter, RadioSource template, long expires) {}
    private static final Map<MinecraftServer, Map<UUID, Emission>> SERVERS = new WeakHashMap<>();
    private ActiveBroadcasts() {}
    public static void remember(RadioTransmitter tx, RadioSource source, int lifetime) {
        if (!tx.active || !tx.valid || tx.frequency == null || tx.getLocation() == null
                || !(tx.getLocation().level instanceof ServerLevel level)) return;
        RadioSource template = source.copy();
        template.data = null;
        if (template.sound == null) template.sound = "";
        ((BroadcastSourceState) template).repeaters$setFrame(null);
        SERVERS.computeIfAbsent(level.getServer(), k -> new HashMap<>()).put(tx.reference,
                new Emission(tx, template, level.getServer().overworld().getGameTime() + lifetime));
    }
    public static List<Emission> get(MinecraftServer server) {
        Map<UUID, Emission> map = SERVERS.get(server);
        if (map == null) return List.of();
        long now = server.overworld().getGameTime();
        map.values().removeIf(e -> e.expires() < now || !e.transmitter().valid || !e.transmitter().active);
        return List.copyOf(map.values());
    }
    public static void remove(MinecraftServer server, UUID id) {
        var map = SERVERS.get(server); if (map != null) map.remove(id);
    }
    public static void removeProgramme(MinecraftServer server, UUID id) {
        var map = SERVERS.get(server); if (map == null) return;
        var emission = map.get(id);
        if (emission != null && ((BroadcastSourceState) emission.template()).stations$getProgramme() != null) map.remove(id);
    }
    public static void stop(MinecraftServer server) { SERVERS.remove(server); }
}
