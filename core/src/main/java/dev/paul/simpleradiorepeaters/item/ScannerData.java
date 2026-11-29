package dev.paul.simpleradiorepeaters.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** Version-specific item storage is kept outside reception logic. */
public final class ScannerData {
    private ScannerData() {}
    public static CompoundTag read(ItemStack stack) { return stack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag(); }
    public static void write(ItemStack stack, CompoundTag tag) { stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag)); }
}
