package dev.paul.simpleradiorepeaters.radio;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/** The record API and item serialization differ between Minecraft 1.20.1 and 1.21.1. */
public final class StationPlatform {
    public record Disc(String sound, int ticks) {}
    private StationPlatform() {}
    public static Disc disc(ItemStack stack, Level level) {
        var song = JukeboxSong.fromStack(level.registryAccess(), stack);
        return song.map(holder -> new Disc(holder.value().soundEvent().value().getLocation().toString(),
                (int) (holder.value().lengthInSeconds() * 20))).orElse(null);
    }
    public static ItemStack readStack(CompoundTag tag, String key, net.minecraft.core.HolderLookup.Provider registries) {
        return tag.contains(key) ? ItemStack.parseOptional(registries, tag.getCompound(key)) : ItemStack.EMPTY;
    }
    public static void writeStack(CompoundTag tag, String key, ItemStack stack, net.minecraft.core.HolderLookup.Provider registries) {
        if (!stack.isEmpty()) tag.put(key, stack.save(registries));
    }
}
