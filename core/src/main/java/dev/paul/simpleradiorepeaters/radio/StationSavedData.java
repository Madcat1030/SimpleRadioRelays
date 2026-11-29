package dev.paul.simpleradiorepeaters.radio;

import dev.paul.simpleradiorepeaters.SimpleRadioRepeaters;
import net.minecraft.nbt.*;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;

public final class StationSavedData extends SavedData {
    public static final Factory<StationSavedData> TYPE = new Factory<>(StationSavedData::new, (tag, registries) -> load(tag), null);
    public static final String NAME = "simpleradio_repeaters_stations_v1";
    public final Map<UUID, StationRecord> stations = new HashMap<>();
    public static StationSavedData load(CompoundTag tag) {
        StationSavedData data = new StationSavedData(); ListTag list = tag.getList("Stations", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) try {
            StationRecord record = StationRecord.load(list.getCompound(i)); data.stations.put(record.tower().id(), record);
        } catch (RuntimeException e) { SimpleRadioRepeaters.LOGGER.warn("Skipping damaged radio station record", e); }
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) { return save(tag); }
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag(); stations.values().stream().sorted(Comparator.comparing(s -> s.tower().id()))
                .forEach(s -> list.add(s.save())); tag.put("Stations", list); return tag;
    }
}
