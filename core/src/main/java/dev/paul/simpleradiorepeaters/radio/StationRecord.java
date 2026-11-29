package dev.paul.simpleradiorepeaters.radio;

import dev.paul.simpleradiorepeaters.network.TowerRecord;
import net.minecraft.nbt.CompoundTag;
import java.util.UUID;

/** Authoritative unloaded station state. It is deliberately absent from the forwarding graph. */
public record StationRecord(TowerRecord tower, int mode, String sound, ProgrammeClock clock,
                            UUID programme, boolean muted) {
    public boolean playing(long now) { return programme != null && !sound.isEmpty() && clock.playing(now); }
    public boolean broadcasts(long now) { return mode != 0 && tower.eligible() && playing(now); }
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag(); tag.put("Tower", tower.save()); tag.putInt("Mode", mode);
        tag.putString("Sound", sound); tag.putLong("Started", clock.startTick()); tag.putInt("Duration", clock.durationTicks());
        if (programme != null) tag.putUUID("Programme", programme);
        tag.putBoolean("Muted", muted); return tag;
    }
    public static StationRecord load(CompoundTag tag) {
        return new StationRecord(TowerRecord.load(tag.getCompound("Tower")), Math.max(0, Math.min(2, tag.getInt("Mode"))),
                tag.getString("Sound"), new ProgrammeClock(tag.getLong("Started"), Math.max(0, tag.getInt("Duration"))),
                tag.hasUUID("Programme") ? tag.getUUID("Programme") : null, tag.getBoolean("Muted"));
    }
}
