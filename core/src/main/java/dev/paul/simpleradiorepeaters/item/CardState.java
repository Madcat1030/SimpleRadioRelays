package dev.paul.simpleradiorepeaters.item;

import com.codinglitch.simpleradio.core.SimpleRadioComponents;
import dev.paul.simpleradiorepeaters.SimpleRadioRepeaters;
import dev.paul.simpleradiorepeaters.network.ChannelKey;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Immutable tuning snapshot; detects in-place NBT edits without treating empty clicks as changes. */
public record CardState(boolean present, String frequency, String modulation) {
    public static final CardState EMPTY = new CardState(false, "", "");
    public static CardState of(ItemStack stack) {
        if (!stack.is(SimpleRadioRepeaters.CARD)) return EMPTY;
        return readTuning(stack);
    }
    public static CardState readTuning(ItemStack stack) {
        var frequency = stack.get(SimpleRadioComponents.FREQUENCY);
        var modulation = stack.get(SimpleRadioComponents.MODULATION);
        if (frequency != null && modulation != null) {
            return new CardState(true, frequency, modulation.shorthand);
        }
        CompoundTag legacy = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return new CardState(true, legacy.getString("frequency"), legacy.getString("modulation"));
    }
    public ChannelKey channel() { return present ? ChannelKey.from(save()) : null; }
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag(); tag.putBoolean("Present", present);
        tag.putString("frequency", frequency); tag.putString("modulation", modulation); return tag;
    }
    public static CardState load(CompoundTag tag) { return new CardState(tag.getBoolean("Present"), tag.getString("frequency"), tag.getString("modulation")); }
}
