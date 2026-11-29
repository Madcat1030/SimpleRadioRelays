package dev.paul.simpleradiostations.radio;
import dev.paul.simpleradiostations.SimpleRadioStations;
import dev.paul.simpleradiorepeaters.radio.*;

import com.codinglitch.simpleradio.SimpleRadioApi;
import com.codinglitch.simpleradio.ServerSimpleRadioApi;
import com.codinglitch.simpleradio.central.*;
import com.codinglitch.simpleradio.core.registry.SimpleRadioBlocks;
import com.codinglitch.simpleradio.core.registry.SimpleRadioFrequencing;
import com.codinglitch.simpleradio.radio.*;
import dev.paul.simpleradiorepeaters.SimpleRadioRepeaters;
import dev.paul.simpleradiostations.block.*;
import dev.paul.simpleradiorepeaters.network.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;
import java.util.*;

public class StationScannerGameTests implements FabricGameTest {
    private static void check(boolean value, String message) { if (!value) throw new GameTestAssertException(message); }
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "station_scanner")
    public void alphaOneSavedStationAndRegistryIdsRemainCompatible(GameTestHelper helper) {
        var world = helper.getLevel();
        var tower = new TowerRecord(UUID.randomUUID(), world.dimension().location().toString(),
                new BlockPos(100, 80, 100), Set.of(CHANNEL), true, RelayCatalysts.GILDED, true, 32, Set.of());
        var record = new StationRecord(tower, 2, "minecraft:music_disc.cat", new ProgrammeClock(120, 4000), UUID.randomUUID(), true);
        var data = new StationSavedData(); data.stations.put(tower.id(), record);
        var encoded = data.save(new net.minecraft.nbt.CompoundTag());
        check(StationSavedData.NAME.equals("simpleradio_repeaters_stations_v1"), "Keep the alpha.1 saved data filename");
        var restored = StationSavedData.load(encoded).stations.get(tower.id());
        check(restored != null && restored.save().equals(record.save()), "Keep programme, clock, catalyst, card and mast state");
        check(restored.clock().seconds(520) == 20, "Restored playback must retain elapsed time");
        check(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(SimpleRadioStations.SCANNER)
                .equals(SimpleRadioRepeaters.id("scanner")), "Keep existing scanner stacks and resource pack IDs");
        check(StationManager.get(world.getServer()) != null, "Addon lifecycle must restore saved stations");
        helper.succeed();
    }

    private static final ChannelKey CHANNEL = new ChannelKey("101.23", "FM");
    private static RadioSource sound(ServerLevel level, UUID stream, Vec3 position) {
        RadioSource source = new RadioSource(stream, WorldlyPosition.of(position.toVector3f(), level), "minecraft:music_disc.cat", 1);
        ((BroadcastSourceState) source).stations$setStreamOwner(stream); return source;
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "station_scanner")
    public void voicesResolveIndependentlyAndRearRelayDoesNotCaptureTheScanner(GameTestHelper helper) {
        var level = helper.getLevel(); Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new Vec3(2, 2, 2))); player.setYRot(0); player.setXRot(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SimpleRadioStations.SCANNER));
        var session = ScannerSessions.touch(player);
        UUID alice = UUID.randomUUID(), bob = UUID.randomUUID();
        Vec3 origin = player.getEyePosition(), relay = origin.add(0, 0, -24), distant = origin.add(0, 0, 600);
        var localA = new SignalPaths.Reception("relay", RadioSpace.physical(level, relay), sound(level, alice, relay), 24, 1200, 0);
        var remoteA = new SignalPaths.Reception("alice", RadioSpace.physical(level, distant), sound(level, alice, distant), 600, 650, 95);
        var localB = new SignalPaths.Reception("relay", RadioSpace.physical(level, relay), sound(level, bob, relay), 24, 1200, 0);
        check(session.choose(List.of(localA, remoteA), alice) == remoteA, "Facing Alice must resolve her weak direct source over a clear rear relay");
        check(session.choose(List.of(localB), bob) == localB && ScannerMath.gain(session.angle(localB)) < .001,
                "Bob's relay-only audio must remain independently almost inaudible");
        player.setYRot(180);
        check(session.choose(List.of(localA, remoteA), alice) == localA && session.choose(List.of(localB), bob) == localB,
                "Facing the relay must resolve both speakers through that relay");
        session.close(); player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); helper.succeed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "station_scanner")
    public void originalSpeakerAndEmissionIdentitySurviveMicrophonesAndCopies(GameTestHelper helper) {
        UUID alice = UUID.randomUUID(); var location = WorldlyPosition.of(helper.absolutePos(BlockPos.ZERO), helper.getLevel());
        EmissionScope.begin();
        RadioSource first, second;
        try {
            first = new RadioSource(alice, location, new byte[]{1}, 1);
            second = new RadioSource(alice, location, new byte[]{2}, 1);
        } finally { EmissionScope.end(); }
        first.delegate(UUID.randomUUID());
        var copied = (BroadcastSourceState) first.copy();
        check(copied.stations$getStreamOwner().equals(alice), "Wired delegation must preserve the original talker");
        check(copied.repeaters$getFrame() == ((BroadcastSourceState) second).repeaters$getFrame(),
                "Several microphones capturing one voice event must share one reception selection");
        RadioSource later = new RadioSource(alice, location, new byte[]{1}, 1); later.copy();
        check(((BroadcastSourceState) later).repeaters$getFrame() != copied.repeaters$getFrame(),
                "A later packet with identical bytes must not be discarded as a duplicate"); helper.succeed();
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 100, batch = "station_scanner")
    public void unloadedStationAdvertisesWithoutListenersAndLateReceiverJoinsAtCurrentOffset(GameTestHelper helper) {
        var world = helper.getLevel(); var manager = StationManager.get(world.getServer());
        BlockPos position = new BlockPos(5_000_000, 80, -5_000_000); UUID id = UUID.randomUUID();
        var tower = new TowerRecord(id, world.dimension().location().toString(), position, Set.of(CHANNEL),
                true, RelayCatalysts.GILDED, true, 32, Set.of(position.asLong()));
        long start = world.getServer().overworld().getGameTime() - 400;
        var record = new StationRecord(tower, 1, "minecraft:music_disc.cat", new ProgrammeClock(start, 4000), UUID.randomUUID(), true);
        manager.publish(record);
        helper.runAfterDelay(10, () -> {
            check(!world.hasChunkAt(position), "Station ticking and advertising must not load its chunk");
            check(ActiveBroadcasts.get(world.getServer()).stream().anyMatch(e -> e.transmitter().reference.equals(id)),
                    "An audience-free playing station must remain discoverable");
            check(TowerManager.get(world.getServer()).network(world, CHANNEL).towers().stream().noneMatch(t -> t.id().equals(id)),
                    "The station must not become a forwarding relay");
            Player listener = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL); listener.setPos(position.getCenter().add(20, 0, 0));
            listener.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SimpleRadioStations.SCANNER));
            listener.setYRot(-90); // face away from the station; discovery must remain omnidirectional
            var scanner = ScannerSessions.touch(listener);
            int attempts = ActiveBroadcasts.get(world.getServer()).size() + 2;
            while (!scanner.channel.equals(CHANNEL) && attempts-- > 0)
                ScannerSessions.scan(listener, listener.getMainHandItem(), false);
            check(scanner.channel.equals(CHANNEL), "The scanner must find a station that has no other listener, including while facing away");
            check(SignalPaths.hasOutput(manager.transmitter(record), sound(world, record.programme(), position.getCenter())),
                    "A tuned scanner must be a real output that wakes station audio delivery");
            var frequency = ServerSimpleRadioApi.getInstance().frequencies().getOrCreate(CHANNEL.frequency(), CHANNEL.mode());
            var output = new RadioReceiver(frequency, listener) {
                @Override public boolean validate() { return valid; }
            }.frequencingType(SimpleRadioFrequencing.TRANSCEIVER);
            var speaker = new CaptureSpeaker(listener); output.routers.add(speaker);
            StationManager.listenersChanged(world.getServer());
            helper.runAfterDelay(10, () -> {
                try {
                    check(speaker.last != null && speaker.last.offset >= 20,
                            "The first receiver must join the current programme instead of restarting it: last=" + (speaker.last == null ? "null" : speaker.last.offset)
                                    + ", station=" + (manager.record(id) != null) + ", sourceChunk=" + world.hasChunkAt(position)
                                    + ", receiver=" + output.valid + "/" + output.active + ", registered=" + (ServerSimpleRadioApi.getInstance().getRouter(output.reference) == output));
                    check(record.equals(StationRecord.load(record.save())), "Unloaded programme state must round-trip exactly");
                    check(!world.hasChunkAt(position), "Remote audio delivery must not load the source chunk");
                    helper.succeed();
                } finally {
                    RadioRouters.unregister(output, false); RadioRouters.unregister(speaker, false);
                    scanner.close(); listener.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    manager.remove(world, position);
                }
            });
        });
    }
    private static final class CaptureSpeaker extends RadioSpeaker {
        RadioSource last;
        CaptureSpeaker(Player owner) { super(owner); }
        @Override public void speak(Source source) { last = ((RadioSource) source).copy(); }
        @Override public boolean validate() { return true; }
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 120, batch = "station_hardware")
    public void stationUsesItsOwnCardCatalystAndMastAndDeckMutePreservesTheClock(GameTestHelper helper) {
        var world = helper.getLevel(); BlockPos core = helper.absolutePos(new BlockPos(2, 2, 2)), pos = core.north();
        world.setBlock(core, Blocks.IRON_BLOCK.defaultBlockState(), 3);
        for (int y = 1; y <= 3; y++) world.setBlock(core.above(y), SimpleRadioBlocks.ANTENNA.defaultBlockState(), 3);
        world.setBlock(pos, SimpleRadioStations.RADIO_STATION.defaultBlockState(), 3);
        world.setBlock(pos.above(), SimpleRadioStations.STATION_PLAYER.defaultBlockState(), 3);
        var station = (RadioStationBlockEntity) world.getBlockEntity(pos);
        var deck = (StationPlayerBlockEntity) world.getBlockEntity(pos.above());
        ItemStack card = new ItemStack(SimpleRadioRepeaters.CARD);
        SimpleRadioRepeaters.CARD.setFrequency(card, CHANNEL.frequency(), CHANNEL.mode());
        station.insert(card, true); station.insert(new ItemStack(Items.GILDED_BLACKSTONE), true);
        deck.insert(new ItemStack(Items.MUSIC_DISC_CAT), true);
        var before = deck.clock(); deck.toggleMute();
        helper.runAfterDelay(25, () -> {
            try {
                var manager = StationManager.get(world.getServer()); var saved = manager.record(station.id);
                check(station.antennaScore() > 0 && saved.tower().eligible(), "A station must use the existing physical mast scanner and catalyst registry");
                check(deck.muted() && before.equals(deck.clock()) && saved.playing(world.getServer().overworld().getGameTime()),
                        "Local mute must not pause the record clock");
                check(!saved.broadcasts(world.getServer().overworld().getGameTime()), "Mic mode must exclude disc RF");
                world.setBlock(pos, station.getBlockState().setValue(RadioStationBlock.MODE, 1), 3); station.changed();
                check(manager.record(station.id).broadcasts(world.getServer().overworld().getGameTime()), "Disc mode must enable the existing current programme");
                check(deck.eject().is(Items.MUSIC_DISC_CAT) && manager.record(station.id).programme() == null,
                        "Ejection must immediately clear the persisted programme");
                helper.succeed();
            } finally { world.destroyBlock(pos.above(), false); world.destroyBlock(pos, false); }
        });
    }
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 120, batch = "station_microphone")
    public void wiredMicrophoneIsAcceptedOnlyInMicAndMixedModes(GameTestHelper helper) {
        var world = helper.getLevel(); BlockPos core = helper.absolutePos(new BlockPos(2, 2, 2)), pos = core.north(), micPos = pos.west(2);
        world.setBlock(core, Blocks.IRON_BLOCK.defaultBlockState(), 3);
        world.setBlock(core.above(), SimpleRadioBlocks.ANTENNA.defaultBlockState(), 3);
        world.setBlock(pos, SimpleRadioStations.RADIO_STATION.defaultBlockState(), 3);
        world.setBlock(micPos, SimpleRadioBlocks.MICROPHONE.defaultBlockState(), 3);
        var station = (RadioStationBlockEntity) world.getBlockEntity(pos);
        ItemStack card = new ItemStack(SimpleRadioRepeaters.CARD);
        SimpleRadioRepeaters.CARD.setFrequency(card, CHANNEL.frequency(), CHANNEL.mode());
        station.insert(card, true); station.insert(new ItemStack(Items.GILDED_BLACKSTONE), true);
        helper.runAfterDelay(25, () -> {
            var microphone = (com.codinglitch.simpleradio.core.registry.blocks.MicrophoneBlockEntity) world.getBlockEntity(micPos);
            var wire = com.codinglitch.simpleradio.core.registry.entities.Wire.connect(microphone, station, world);
            check(wire != null && microphone.listener != null, "The fixture must connect a real native microphone socket");
            var tx = StationManager.get(world.getServer()).transmitter(StationManager.get(world.getServer()).record(station.id));
            var output = new CaptureReceiver(tx.frequency, WorldlyPosition.of(pos.offset(5, 0, 0), world));
            var terminal = new CaptureSpeaker(helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL));
            try {
                RadioSource idle = new RadioSource(UUID.randomUUID(), microphone.listener.getLocation(), new byte[]{1}, 1);
                idle.delegate(microphone.id); idle.wireMedium = wire; tx.take(idle);
                check(output.count == 0, "A station must not route voice audio when a receiving chain has no output device");
                check(ActiveBroadcasts.get(world.getServer()).stream().anyMatch(emission -> emission.transmitter().reference.equals(station.id)),
                        "An audience-free microphone station must remain discoverable");
                output.routers.add(terminal); StationManager.listenersChanged(world.getServer());
                for (int mode : new int[]{0, 1, 2}) {
                    world.setBlock(pos, station.getBlockState().setValue(RadioStationBlock.MODE, mode), 3); station.changed();
                    RadioSource input = new RadioSource(UUID.randomUUID(), microphone.listener.getLocation(), new byte[]{1}, 1);
                    input.delegate(microphone.id); input.wireMedium = wire;
                    int before = output.count; tx.take(input);
                    check(output.count == before + (mode == 1 ? 0 : 1), "Only MIC and MIX may transmit the wired microphone");
                }
                RadioSource unwired = new RadioSource(UUID.randomUUID(), microphone.listener.getLocation(), new byte[]{1}, 1);
                unwired.delegate(microphone.id); int before = output.count; tx.take(unwired);
                check(output.count == before, "A station must not capture unrelated unwired voice input");
                helper.succeed();
            } finally {
                RadioRouters.unregister(output, false); RadioRouters.unregister(terminal, false); wire.discard();
                world.destroyBlock(micPos, false); world.destroyBlock(pos, false);
            }
        });
    }
    private static final class CaptureReceiver extends RadioReceiver {
        int count;
        CaptureReceiver(Frequency frequency, WorldlyPosition position) {
            super(frequency, position); frequencingType(SimpleRadioFrequencing.TRANSCEIVER);
            SimpleRadioApi.registerRouterSided(this, false, frequency);
        }
        @Override public void take(Source source) { count++; }
        @Override public boolean validate() { return true; }
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "scanner_relay_bearings")
    public void realRelayPathsAllowFollowingTheUpstreamTransmitterWithoutLoadingEitherTower(GameTestHelper helper) {
        var level = helper.getLevel(); var manager = TowerManager.get(level.getServer());
        ChannelKey channel = new ChannelKey("103.47", "FM");
        BlockPos upstream = new BlockPos(6_000_000, 80, -6_000_000), relayPos = upstream.east(1000);
        var tower = new TowerRecord(UUID.randomUUID(), level.dimension().location().toString(), relayPos, Set.of(channel),
                true, RelayCatalysts.GILDED, true, 32, Set.of(relayPos.asLong()));
        manager.updateSnapshot(tower);
        Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL); player.setPos(relayPos.west(24).getCenter()); player.setYRot(90); player.setXRot(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SimpleRadioStations.SCANNER));
        var session = ScannerSessions.touch(player); session.tune(channel);
        var tx = new RadioTransmitter(session.receiver.frequency, WorldlyPosition.of(upstream, level));
        tx.frequencingType(SimpleRadioFrequencing.TRANSMITTER); tx.antennaPower = 32;
        UUID alice = UUID.randomUUID(); RadioSource voice = new RadioSource(alice, tx.getLocation(), new byte[]{1}, 1);
        try {
            var paths = SignalPaths.find(tx, voice, session.receiver, channel);
            check(paths.stream().anyMatch(path -> path.emitter().equals(tx.reference.toString()))
                            && paths.stream().anyMatch(path -> path.emitter().startsWith(tower.id().toString())),
                    "The real graph must expose both the original transmitter and the nearby relay departure");
            check(session.choose(paths, alice).emitter().equals(tx.reference.toString()),
                    "Standing between the towers and facing upstream must resolve the original transmitter");
            player.setYRot(-90);
            check(session.choose(paths, alice).emitter().startsWith(tower.id().toString()),
                    "Turning back toward the local relay must resolve its rebroadcast");
            check(!level.hasChunkAt(upstream) && !level.hasChunkAt(relayPos), "Scanner reception queries must never load either source chunk");
            helper.succeed();
        } finally {
            session.close(); player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            manager.removeAt(tower.dimension(), tower.position());
        }
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 80, batch = "station_reconcile")
    public void aLoadedMissingStationCannotRemainAsAPersistedBroadcast(GameTestHelper helper) {
        var level = helper.getLevel(); var manager = StationManager.get(level.getServer());
        BlockPos position = helper.absolutePos(new BlockPos(1, 2, 1));
        var tower = new TowerRecord(UUID.randomUUID(), level.dimension().location().toString(), position, Set.of(CHANNEL),
                true, RelayCatalysts.GILDED, true, 32, Set.of(position.asLong()));
        var record = new StationRecord(tower, 1, "minecraft:music_disc.cat",
                new ProgrammeClock(level.getServer().overworld().getGameTime(), 4000), UUID.randomUUID(), true);
        manager.publish(record);
        helper.runAfterDelay(25, () -> {
            check(manager.record(tower.id()) == null, "Loading an empty source position must retire the saved station and its virtual transmitter");
            check(ActiveBroadcasts.get(level.getServer()).stream().noneMatch(e -> e.transmitter().reference.equals(tower.id())),
                    "Removed saved stations must disappear from scanner discovery too");
            helper.succeed();
        });
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE, batch = "scanner_lifecycle")
    public void retuningAndClosingCannotLeaveStaleMembershipOrReclaimAnotherDeviceIdentifier(GameTestHelper helper) {
        var level = helper.getLevel(); Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL); player.setPos(helper.absolutePos(new BlockPos(2, 2, 2)).getCenter());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SimpleRadioStations.SCANNER));
        var session = ScannerSessions.touch(player); var api = ServerSimpleRadioApi.getInstance();
        session.tune(session.channel); session.tune(session.channel);
        check(api.frequencies().get(session.channel.frequency(), session.channel.mode()) == session.receiver.frequency,
                "Scanning to zero again must retain a registered channel instead of orphaning the receiver");
        List<Frequency> visited = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            visited.add(session.receiver.frequency);
            session.tune(new ChannelKey("104." + String.format(java.util.Locale.ROOT, "%02d", i), "FM"));
            check(api.getRouters().stream().filter(router -> router == session.receiver).count() == 1,
                    "Retuning must retain exactly one global receiver registration");
            check(visited.stream().noneMatch(frequency -> frequency.getReceivers().contains(session.receiver)),
                    "Old channels must not retain scanner receiver membership");
        }
        session.close(); session.close(); player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        check(api.frequencies().get().stream().noneMatch(frequency -> frequency.getReceivers().contains(session.receiver))
                        && !api.speakers().get().contains(session.speaker),
                "Closing must remove channel and speaker membership as well as global registrations");
        var sentinel = new RadioRouter(WorldlyPosition.of(helper.absolutePos(new BlockPos(2, 2, 2)), level)) {
            @Override public boolean validate() { return valid; }
        };
        api.registerRouter(sentinel);
        try {
            RadioManager.garbageCollect();
            check(api.getRouters().contains(sentinel), "Garbage collecting an old scanner must not delete an unrelated newly registered router");
            helper.succeed();
        } finally { RadioRouters.unregister(sentinel, false); }
    }

}
