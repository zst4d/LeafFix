package zst4d.leaffix.mixin;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.client.model.pipeline.ForgeBlockModelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import zst4d.leaffix.hooks.LeafFaceCulling;

@Mixin(ForgeBlockModelRenderer.class)
public abstract class ForgeBlockModelRendererMixin {
    @Redirect(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/block/state/IBlockState;shouldSideBeRendered("
                + "Lnet/minecraft/world/IBlockAccess;"
                + "Lnet/minecraft/util/math/BlockPos;"
                + "Lnet/minecraft/util/EnumFacing;)Z"
        )
    )
    private static boolean leaffix$redirectSideVisibility(
        IBlockState state,
        IBlockAccess world,
        BlockPos pos,
        EnumFacing side
    ) {
        return LeafFaceCulling.shouldSideBeRendered(state, world, pos, side);
    }
}
