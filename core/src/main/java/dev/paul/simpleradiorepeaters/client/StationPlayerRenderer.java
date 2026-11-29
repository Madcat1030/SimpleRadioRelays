package dev.paul.simpleradiorepeaters.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.paul.simpleradiorepeaters.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.item.ItemDisplayContext;

public final class StationPlayerRenderer implements BlockEntityRenderer<StationPlayerBlockEntity> {
    private final Font font;
    public StationPlayerRenderer(BlockEntityRendererProvider.Context context) { font = context.getFont(); }
    @Override public void render(StationPlayerBlockEntity deck, float tick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose(); DeviceRendering.face(pose, deck.getBlockState().getValue(StationPlayerBlock.FACING));
        DeviceRendering.text(font, "EJECT", 3, 3.8, -.2, 4, .004f, 0xffd9e6ea, pose, buffers);
        DeviceRendering.text(font, "PLAY", 8, 3.8, -.2, 4, .004f, 0xffd9e6ea, pose, buffers);
        DeviceRendering.text(font, deck.muted() ? "MUTED" : "LOCAL", 13, 3.8, -.2, 4, .004f, deck.muted() ? 0xffe89b46 : 0xffa5d96b, pose, buffers);
        if (!deck.disc().isEmpty()) {
            pose.pushPose(); pose.translate(.5, 5.1/16, .5); pose.mulPose(Axis.XP.rotationDegrees(90)); pose.scale(.55f, .55f, .55f);
            Minecraft.getInstance().getItemRenderer().renderStatic(deck.disc(), ItemDisplayContext.FIXED, light, overlay, pose, buffers, deck.getLevel(), 0); pose.popPose();
        }
        pose.popPose();
    }
}
