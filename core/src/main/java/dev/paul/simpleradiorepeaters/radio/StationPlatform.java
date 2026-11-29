package dev.paul.simpleradiorepeaters.radio;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/** The record API and item serialization differ between Minecraft 1.20.1 and 1.21.1. */
public final class StationPlatform {
    public record Disc(String sound, int ticks) {}
    private StationPlatform() {}
    public static Disc disc(ItemStack stack, Level level) {
        return stack.getItem() instanceof RecordItem record
                ? new Disc(record.getSound().getLocation().toString(), record.getLengthInTicks()) : null;
    }
    public static ItemStack readStack(CompoundTag tag, String key, Level level) {
        return tag.contains(key) ? ItemStack.of(tag.getCompound(key)) : ItemStack.EMPTY;
    }
    public static void writeStack(CompoundTag tag, String key, ItemStack stack, Level level) {
        if (!stack.isEmpty()) tag.put(key, stack.save(new CompoundTag()));
    }
}
