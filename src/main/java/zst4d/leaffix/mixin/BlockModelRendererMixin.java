package zst4d.leaffix.mixin;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BlockModelRenderer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import zst4d.leaffix.hooks.LeafFaceCulling;

@Mixin(BlockModelRenderer.class)
public abstract class BlockModelRendererMixin {
    @Redirect(
        method = {"renderModelSmooth", "renderModelFlat"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/block/state/IBlockState;shouldSideBeRendered("
                + "Lnet/minecraft/world/IBlockAccess;"
                + "Lnet/minecraft/util/math/BlockPos;"
                + "Lnet/minecraft/util/EnumFacing;)Z"
        )
    )
    private boolean leaffix$redirectSideVisibility(
        IBlockState state,
        IBlockAccess world,
        BlockPos pos,
        EnumFacing side
    ) {
        return LeafFaceCulling.shouldSideBeRendered(state, world, pos, side);
    }
}
