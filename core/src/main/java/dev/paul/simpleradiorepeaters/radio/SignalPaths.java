package dev.paul.simpleradiorepeaters.radio;

import com.codinglitch.simpleradio.ServerSimpleRadioApi;
import com.codinglitch.simpleradio.central.*;
import com.codinglitch.simpleradio.core.registry.SimpleRadioFrequencing;
import com.codinglitch.simpleradio.radio.*;
import dev.paul.simpleradiorepeaters.RepeatersConfig;
import dev.paul.simpleradiorepeaters.network.*;
import dev.paul.simpleradiorepeaters.terrain.TerrainManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import java.util.*;

/** Passive RF queries. Uses the router's entrance solver, graph and native final-hop math. */
public final class SignalPaths {
    private SignalPaths() {}
    public record Reception(String emitter, RadioSpace.Site departure, RadioSource source,
                            double distance, double range, double severity) {}
    private record Paths(ChannelKey input, RadioSource prepared, TowerManager.Network network,
                         List<List<RelayGraph.Reach>> reachable) {}

    private static Paths paths(RadioTransmitter tx, RadioSource source) {
        if (!tx.active || !tx.valid || tx.frequency == null || tx.frequencingType == null
                || tx.getLocation() == null || !(tx.getLocation().level instanceof ServerLevel level)) return null;
        ChannelKey input = ChannelKey.from(tx.frequency);
        RadioSource prepared = RelayRouter.prepare(source, tx, input);
        TowerManager manager = TowerManager.get(level.getServer());
        if (manager == null) return new Paths(input, prepared, null, List.of());
        TowerManager.Network network = manager.network(level, input);
        RelaySourceState state = (RelaySourceState) source;
        if (network.ports().isEmpty() || state.repeaters$getRelayCount() >= RepeatersConfig.INSTANCE.maxRelayHops)
            return new Paths(input, prepared, network, Collections.nCopies(network.ports().size(), List.of()));
        var entrances = RelayRouter.entrances(prepared, RadioSpace.physical(level, new Vec3(tx.getLocation())),
                input, network, null, false, tx.reference);
        return new Paths(input, prepared, network, network.graph().alternatives(entrances,
                state.repeaters$getRelayCount(), state.repeaters$getDecayCount(), tx.routeCriteria == null));
    }

    public static Set<ChannelKey> channels(RadioTransmitter tx, RadioSource source) {
        Paths paths = paths(tx, source);
        if (paths == null) return Set.of();
        Set<ChannelKey> result = new TreeSet<>(); result.add(paths.input());
        if (paths.network() != null) for (int i = 0; i < paths.reachable().size(); i++)
            if (!paths.reachable().get(i).isEmpty()) result.add(paths.network().ports().get(i).output());
        return result;
    }

    public static List<Reception> find(RadioTransmitter tx, RadioSource original, RadioReceiver receiver, ChannelKey output) {
        if (receiver.getLocation() == null || receiver.frequencingType == null || !receiver.active || !receiver.valid
                || !(receiver.getLocation().level instanceof ServerLevel destination)) return List.of();
        Paths paths = paths(tx, original);
        if (paths == null) return List.of();
        List<Reception> result = new ArrayList<>();
        if (paths.input().equals(output) && (tx.getLocation().level == destination || RadioSpace.nativeCrossDimensional())) {
            RadioSource direct = paths.prepared().copy();
            if (tx.shouldRouteTo(direct, receiver)) {
                direct = tx.prepareSource(direct, receiver);
                if (direct.transmissionPower > 0 && direct.computeSeverity() < 100
                        && (tx.routeCriteria == null || tx.routeCriteria.test(direct, receiver))) {
                    ServerLevel level = (ServerLevel) tx.getLocation().level;
                    var site = RadioSpace.physical(level, new Vec3(tx.getLocation()));
                    double rfDistance = tx.getLocation().distance(receiver.getLocation());
                    double distance = site.position().distanceTo(new Vec3(receiver.getLocation()));
                    double extra = RepeatersConfig.INSTANCE.terrain.mode.pointToPoint()
                            ? TerrainManager.nativeLoss(tx, receiver, paths.prepared(), -1) : 0;
                    result.add(new Reception(tx.reference.toString(), site, direct, distance,
                            physicalRange(range(paths.prepared().transmissionPower, receiver, tx.frequencingType, 0), rfDistance, distance, extra), direct.computeSeverity()));
                }
            }
        }
        var network = paths.network();
        if (network == null) return result;
        var target = RadioSpace.physical(destination, new Vec3(receiver.getLocation()));
        Frequency frequency = ServerSimpleRadioApi.getInstance().frequencies().getOrCreate(output.frequency(), output.mode());
        for (int i = 0; i < network.ports().size(); i++) {
            RelayPort port = network.ports().get(i);
            if (!port.output().equals(output)) continue;
            for (var site : port.sites()) {
                var leg = RadioSpace.between(site, target, network.nativeCrossDimensional());
                if (leg == null) continue;
                for (var path : paths.reachable().get(i)) {
                    float power = NativeRadioAdapter.departurePower(port.tower(), output, path.decay());
                    var received = NativeRadioAdapter.receiveAtReceiver(leg, power, power,
                            SimpleRadioFrequencing.TRANSMITTER, receiver, output);
                    double extra = 0;
                    if (received != null && RepeatersConfig.INSTANCE.terrain.mode.pointToPoint()) {
                        extra = TerrainManager.egressLoss(leg, port.tower(), receiver);
                        if (extra > 0) received = NativeRadioAdapter.receiveAtReceiver(leg, power, power,
                                SimpleRadioFrequencing.TRANSMITTER, receiver, output, extra);
                    }
                    if (received == null) continue;
                    double severity = Math.max(path.severity(), received.severity());
                    RadioSource repeated = paths.prepared().copy();
                    repeated.frequencingType = SimpleRadioFrequencing.TRANSMITTER.id;
                    repeated.transmissionCap = power; repeated.transmissionPower = (float) received.power();
                    repeated.frequencyMedium = frequency;
                    RelaySourceState state = (RelaySourceState) repeated;
                    state.repeaters$setInheritedSeverity(severity);
                    state.repeaters$setRelayCount(path.hops()); state.repeaters$setDecayCount(path.decay());
                    if (!network.nativeCrossDimensional() && repeated.origin.level != site.level())
                        repeated.origin = WorldlyPosition.of(site.position().toVector3f(), site.level());
                    if (tx.routeCriteria != null && !tx.routeCriteria.test(repeated, receiver)) continue;
                    result.add(new Reception(port.tower().id() + "/" + site.level().dimension().location(),
                            site, repeated, site.position().distanceTo(target.position()),
                            physicalRange(range(power, receiver, SimpleRadioFrequencing.TRANSMITTER, 0), leg.distance(),
                                    site.position().distanceTo(target.position()), extra), severity));
                }
            }
        }
        return result;
    }

    private static double physicalRange(double range, double rfDistance, double physicalDistance, double extra) {
        if (rfDistance <= 0 || physicalDistance <= 0) return range;
        return range * physicalDistance / (rfDistance + Math.max(0, extra));
    }

    private static double range(double power, RadioReceiver receiver, FrequencingType type, double terrain) {
        double loss = type.transmissionDiminishment;
        return loss > 0 ? Math.max(0, (power + receiver.getPower()) / loss - terrain) : Double.MAX_VALUE;
    }

    public static boolean hasOutput(RadioTransmitter tx, RadioSource source) {
        for (ChannelKey channel : channels(tx, source)) {
            Frequency frequency = ServerSimpleRadioApi.getInstance().frequencies().get(channel.frequency(), channel.mode());
            if (frequency == null) continue;
            for (var recipient : List.copyOf(frequency.getReceivers())) {
                if (!(recipient instanceof RadioReceiver receiver) || !receiver.active || !receiver.valid) continue;
                if (receiver.owner == null && (receiver.position == null
                        || !(receiver.position.level instanceof ServerLevel level)
                        || !level.hasChunkAt(receiver.position.realLocation()))) continue;
                if (hasSpeaker(receiver, new HashSet<>()) && !find(tx, source, receiver, channel).isEmpty()) return true;
            }
        }
        return false;
    }

    private static boolean hasSpeaker(RadioRouter router, Set<UUID> visited) {
        if (!router.active || !router.valid) return false;
        if (router instanceof RadioReceiver receiver && BroadcastIntegrations.ownsReceiver(receiver) || router instanceof RadioSpeaker) return true;
        if (!visited.add(router.reference)) return false;
        for (var child : List.copyOf(router.routers))
            if (child instanceof RadioRouter next && hasSpeaker(next, visited)) return true;
        for (var wire : List.copyOf(router.wires)) {
            var other = wire.transport(router);
            if (wire.isValid() && other instanceof RadioRouter next && hasSpeaker(next, visited)) return true;
        }
        return false;
    }
}
