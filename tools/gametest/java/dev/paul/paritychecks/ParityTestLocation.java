package dev.paul.paritychecks;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = GameTestServer.class, remap = false)
public abstract class ParityTestLocation {
    @ModifyArg(method = "startTests", index = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/gametest/framework/StructureGridSpawner;<init>(Lnet/minecraft/core/BlockPos;IZ)V"))
    private BlockPos startNearOrigin(BlockPos original) {
        // Keep half-block distances representable as floats in Simple Radio's native positions.
        return new BlockPos(0, original.getY(), 0);
    }
}
