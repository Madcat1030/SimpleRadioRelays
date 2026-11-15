package dev.paul.simpleradiorepeaters.item;

import com.mojang.serialization.Dynamic;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.item.ItemStack;

public final class RadioItemStacks {
    private static final int MINECRAFT_1_20_1_DATA_VERSION = 3465;

    private RadioItemStacks() {}

    public static ItemStack load(HolderLookup.Provider registries, CompoundTag saved) {
        // The vanilla chunk fixer does not know where these custom block entities keep stacks.
        if (saved.contains("Count", Tag.TAG_ANY_NUMERIC)) {
            var upgraded = DataFixers.getDataFixer().update(References.ITEM_STACK,
                    new Dynamic<>(NbtOps.INSTANCE, saved), MINECRAFT_1_20_1_DATA_VERSION,
                    SharedConstants.getCurrentVersion().getDataVersion().getVersion());
            if (upgraded.getValue() instanceof CompoundTag tag) {
                saved = tag;
            }
        }
        return ItemStack.parseOptional(registries, saved);
    }

    public static void loadSlots(HolderLookup.Provider registries, CompoundTag saved, NonNullList<ItemStack> items) {
        var slots = saved.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < slots.size(); i++) {
            CompoundTag stack = slots.getCompound(i);
            int slot = Byte.toUnsignedInt(stack.getByte("Slot"));
            if (slot < items.size()) {
                items.set(slot, load(registries, stack));
            }
        }
    }
}
