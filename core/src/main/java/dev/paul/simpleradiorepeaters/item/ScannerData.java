package dev.paul.simpleradiorepeaters.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** Version-specific item storage is kept outside reception logic. */
public final class ScannerData {
    private ScannerData() {}
    public static CompoundTag read(ItemStack stack) { return stack.hasTag() ? stack.getTag().copy() : new CompoundTag(); }
    public static void write(ItemStack stack, CompoundTag tag) { stack.setTag(tag); }
}
