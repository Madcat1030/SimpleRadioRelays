package dev.paul.simpleradiorepeaters.item;

import com.codinglitch.simpleradio.SimpleRadioApi;
import com.codinglitch.simpleradio.central.Frequency;
import com.codinglitch.simpleradio.central.Frequencing;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import java.util.List;

public final class FrequencyCardItem extends Item implements Frequencing {
    public FrequencyCardItem(Properties properties) { super(properties); }
    public static boolean isTuned(ItemStack stack) {
        return CardState.readTuning(stack).channel() != null;
    }
    @Override public Frequency getFrequency(ItemStack stack) {
        // The native bench dereferences this value even for an untuned item.
        var api = SimpleRadioApi.getInstance();
        var channel = CardState.readTuning(stack).channel();
        if (channel != null && api.frequencies().check(channel.frequency())) {
            return api.frequencies().getOrCreate(channel.frequency(), channel.mode());
        }
        return api.frequencies().getOrCreate(api.frequencies().defaultFrequency(), api.frequencies().defaultModulation());
    }
    @Override public void setFrequency(ItemStack stack, String frequency, Frequency.Modulation modulation) {
        if (modulation != null && SimpleRadioApi.getInstance().frequencies().check(frequency)) {
            Frequencing.super.setFrequency(stack, frequency, modulation);
        }
    }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        var channel = CardState.readTuning(stack).channel();
        if (channel != null) lines.add(Component.literal(channel.toString()).withStyle(ChatFormatting.AQUA));
        else lines.add(Component.translatable("tooltip.simpleradio_repeaters.untuned").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.simpleradio_repeaters.card").withStyle(ChatFormatting.DARK_GRAY));
    }
}
