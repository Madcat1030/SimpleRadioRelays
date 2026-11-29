package dev.paul.simpleradiostations.block;
import dev.paul.simpleradiostations.SimpleRadioStations;
import dev.paul.simpleradiostations.radio.*;
import dev.paul.simpleradiorepeaters.radio.*;

import com.codinglitch.simpleradio.SimpleRadioApi;
import com.codinglitch.simpleradio.central.*;
import dev.paul.simpleradiorepeaters.SimpleRadioRepeaters;
import dev.paul.simpleradiorepeaters.item.CardState;
import dev.paul.simpleradiorepeaters.network.*;
import dev.paul.simpleradiorepeaters.radio.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;

public final class RadioStationBlockEntity extends AuditoryBlockEntity implements Transmitting {
    private ItemStack catalyst = ItemStack.EMPTY, card = ItemStack.EMPTY;
    private TowerRecord antenna;
    private boolean dirty = true, firstTick = true;
    private long nextScan;
    private StationRecord lastRecord;
    public RadioStationBlockEntity(BlockPos pos, BlockState state) { super(SimpleRadioStations.RADIO_STATION_ENTITY, pos, state); }
    public ItemStack catalyst() { return catalyst; }
    public ItemStack card() { return card; }
    public int mode() { return getBlockState().getValue(RadioStationBlock.MODE); }
    public int antennaScore() { return antenna == null ? 0 : antenna.antennaScore(); }
    public BlockPos corePos() { return worldPosition.relative(getBlockState().getValue(RadioStationBlock.FACING).getOpposite()); }
    @Override public int getAntennaPower() { return antennaScore(); }
    @Override public void markDirty() { if (!dirty) { dirty = true; nextScan = 0; } }
    @Override public boolean canConnect() { return getRouter() != null; }
    public void invalidateAntenna() {
        if (antenna != null) antenna = antenna.invalidate();
        markDirty(); changed();
    }
    public boolean insert(ItemStack held, boolean creative) {
        if (held.is(SimpleRadioRepeaters.CARD)) {
            if (!card.isEmpty() || CardState.of(held).channel() == null) return false;
            card = held.copyWithCount(1);
        } else {
            if (!catalyst.isEmpty() || !RelayCatalysts.accepts(held)) return false;
            catalyst = held.copyWithCount(1);
        }
        if (!creative) held.shrink(1); changed(); return true;
    }
    public ItemStack extract(boolean frequencyCard) {
        ItemStack result = frequencyCard ? card : catalyst;
        if (frequencyCard) card = ItemStack.EMPTY; else catalyst = ItemStack.EMPTY;
        changed(); return result;
    }
    public void changed() {
        setChanged(); lastRecord = null;
        if (level != null && !level.isClientSide) {
            publish(); level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }
    private void publish() {
        if (!(level instanceof ServerLevel server) || id == null) return;
        StationManager manager = StationManager.get(server.getServer()); if (manager == null) return;
        StationRecord saved = manager.record(id);
        if (antenna == null && saved != null) antenna = saved.tower();
        Set<ChannelKey> channels = CardState.of(card).channel() == null ? Set.of() : Set.of(CardState.of(card).channel());
        TowerRecord tower = new TowerRecord(id, server.dimension().location().toString(), worldPosition, channels,
                true, RelayCatalysts.item(catalyst), antenna != null && antenna.verified(), antennaScore(),
                antenna == null ? Set.of(worldPosition.asLong(), corePos().asLong()) : antenna.footprint(),
                null, RelayAttachment.NONE, null, antenna == null ? corePos() : antenna.antennaBase(),
                antenna == null ? null : antenna.antennaTip());
        StationPlayerBlockEntity player = level.hasChunkAt(worldPosition.above())
                && level.getBlockEntity(worldPosition.above()) instanceof StationPlayerBlockEntity deck ? deck : null;
        StationRecord record = new StationRecord(tower, mode(), player == null ? "" : player.sound(),
                player == null ? new ProgrammeClock(0, 0) : player.clock(), player == null ? null : player.programme(),
                player != null && player.muted());
        if (!record.equals(lastRecord)) {
            manager.publish(record); lastRecord = record;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        transmitter = manager.transmitter(record);
        frequency = transmitter == null ? null : transmitter.getFrequency();
        if (player != null) player.bind(id);
        boolean ready = tower.eligible();
        if (getBlockState().getValue(RadioStationBlock.ACTIVE) != ready)
            level.setBlock(worldPosition, getBlockState().setValue(RadioStationBlock.ACTIVE, ready), Block.UPDATE_CLIENTS);
    }
    public static void tick(Level level, BlockPos pos, BlockState state, RadioStationBlockEntity station) {
        if (level.isClientSide) {
            if (station.id != null && station.transmitter == null) {
                var api = SimpleRadioApi.getInstance(true); ChannelKey channel = CardState.of(station.card).channel();
                Frequency frequency = api.frequencies().getOrCreate(channel == null ? "000.00" : channel.frequency(), channel == null ? Frequency.Modulation.FREQUENCY : channel.mode());
                TowerRecord tower = station.antenna == null ? new TowerRecord(station.id, level.dimension().location().toString(), pos, Set.of(), true,
                        null, false, 0, Set.of()) : station.antenna;
                station.transmitter = new StationTransmitter(new StationRecord(tower, station.mode(), "", new ProgrammeClock(0, 0), null, false),
                        frequency, WorldlyPosition.of(pos.getCenter().toVector3f(), level));
                station.transmitter.frequencingType(com.codinglitch.simpleradio.core.registry.SimpleRadioFrequencing.TRANSMITTER);
                SimpleRadioApi.registerRouterSided(station.transmitter, true, frequency);
            }
            return;
        }
        if (station.firstTick) {
            StationManager manager = StationManager.get(level.getServer());
            if (manager != null) {
                StationRecord saved = manager.record(station.id);
                if (saved != null) station.antenna = saved.tower();
                station.firstTick = false;
            }
        }
        if ((station.dirty && level.getGameTime() >= station.nextScan) || level.getGameTime() % 200 == 0) {
            var scan = AntennaScanner.scan((ServerLevel) level, pos, station.corePos());
            station.nextScan = level.getGameTime() + 20;
            if (scan.complete()) {
                station.antenna = new TowerRecord(station.id, level.dimension().location().toString(), pos, Set.of(), true,
                        RelayCatalysts.item(station.catalyst), true, scan.score(), scan.footprint(), null,
                        RelayAttachment.NONE, null, scan.antennaBase(), scan.antennaTip());
                station.dirty = false; station.setChanged(); station.lastRecord = null;
            }
        }
        if (station.lastRecord == null || level.getGameTime() % 20 == 0) station.publish();
    }
    @Override public void deactivate() {
        // The server's persisted transmitter deliberately outlives its block entity.
        if (level != null && level.isClientSide && transmitter != null) RadioRouters.unregister(transmitter, true);
        transmitter = null; active = false;
    }
    @Override public void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.hasUUID("StationId")) id = tag.getUUID("StationId");
        catalyst = StationPlatform.readStack(tag, "StationCatalyst", registries);
        card = StationPlatform.readStack(tag, "StationCard", registries);
        if (tag.contains("StationAntenna")) antenna = TowerRecord.load(tag.getCompound("StationAntenna"));
        dirty = true; firstTick = true; lastRecord = null;
    }
    @Override protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (id != null) tag.putUUID("StationId", id);
        StationPlatform.writeStack(tag, "StationCatalyst", catalyst, registries);
        StationPlatform.writeStack(tag, "StationCard", card, registries);
        if (antenna != null) tag.put("StationAntenna", antenna.save());
    }
}
