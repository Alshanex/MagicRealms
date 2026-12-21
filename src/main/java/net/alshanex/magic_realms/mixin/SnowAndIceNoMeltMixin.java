package net.alshanex.magic_realms.mixin;

import net.alshanex.magic_realms.world.dimension.MRDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents snow layers and ice blocks from melting in Marcus's Sanctuary.
 */
@Mixin({SnowLayerBlock.class, IceBlock.class})
public class SnowAndIceNoMeltMixin {

    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void magic_realms$preventMeltInSanctuary(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (level.dimension().equals(MRDimensions.MARCUS_SANCTUARY)) {
            ci.cancel();
        }
    }
}
