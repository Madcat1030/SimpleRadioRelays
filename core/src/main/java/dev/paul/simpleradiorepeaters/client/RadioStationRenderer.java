package dev.paul.simpleradiorepeaters.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.paul.simpleradiorepeaters.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.item.ItemDisplayContext;

public final class RadioStationRenderer implements BlockEntityRenderer<RadioStationBlockEntity> {
    private final Font font;
    public RadioStationRenderer(BlockEntityRendererProvider.Context context) { font = context.getFont(); }
    @Override public void render(RadioStationBlockEntity station, float tick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose(); DeviceRendering.face(pose, station.getBlockState().getValue(RadioStationBlock.FACING));
        DeviceRendering.text(font, "RADIO STATION", 8, 14.6, -.15, 13, .006f, 0xffd9e6ea, pose, buffers);
        DeviceRendering.text(font, new String[]{"MIC", "DISC", "MIX"}[station.mode()], 8, 8.3, -.15, 5, .006f, 0xffb5d994, pose, buffers);
        String status = station.catalyst().isEmpty() ? "NO CAT" : station.card().isEmpty() ? "NO CARD" : station.antennaScore() <= 0 ? "NO ANT" : !station.getBlockState().getValue(RadioStationBlock.ACTIVE) ? "CHECK" : "READY";
        DeviceRendering.text(font, status, 8, 5.7, -.15, 5, .004f, 0xffb5d994, pose, buffers);
        DeviceRendering.text(font, "ANT " + station.antennaScore(), 8, 4.7, -.15, 5, .004f, 0xffb5d994, pose, buffers);
        if (!station.catalyst().isEmpty()) {
            pose.pushPose(); pose.translate(3d/16, 4d/16, -.5/16); pose.scale(.2f, .2f, .2f);
            Minecraft.getInstance().getItemRenderer().renderStatic(station.catalyst(), ItemDisplayContext.FIXED, light, overlay, pose, buffers, station.getLevel(), 0); pose.popPose();
        }
        if (!station.card().isEmpty()) {
            pose.pushPose(); pose.translate(13d/16, 4d/16, -.5/16); pose.scale(.22f, .22f, .22f);
            Minecraft.getInstance().getItemRenderer().renderStatic(station.card(), ItemDisplayContext.FIXED, light, overlay, pose, buffers, station.getLevel(), 0); pose.popPose();
        }
        pose.popPose();
    }
}
