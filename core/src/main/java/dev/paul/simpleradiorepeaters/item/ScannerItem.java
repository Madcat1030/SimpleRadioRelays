package dev.paul.simpleradiorepeaters.item;

import dev.paul.simpleradiorepeaters.radio.ScannerSessions;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/** Receive-only. It intentionally implements neither Frequencing nor Transmitting. */
public final class ScannerItem extends Item {
    public ScannerItem() { super(new Item.Properties().stacksTo(1)); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) ScannerSessions.scan(player, stack, player.isShiftKeyDown());
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.simpleradio_repeaters.scanner"));
    }
}
