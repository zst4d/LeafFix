package zst4d.leaffix.hooks;

import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

public final class LeafFaceCulling {
    private LeafFaceCulling() {
    }

    /**
     * Suppresses the shared face on both sides of an adjacent leaf pair.
     * Exposed faces still use the block's original vanilla/Forge visibility
     * rules.
     */
    public static boolean shouldSideBeRendered(
        IBlockState state,
        IBlockAccess world,
        BlockPos pos,
        EnumFacing side
    ) {
        if (isLeaves(state, world, pos)) {
            // Reuse Minecraft's pooled mutable position for the neighbor
            // lookup, avoiding an immutable BlockPos allocation per face.
            BlockPos.PooledMutableBlockPos adjacentPos = BlockPos.PooledMutableBlockPos.retain(
                pos.getX() + side.getXOffset(),
                pos.getY() + side.getYOffset(),
                pos.getZ() + side.getZOffset()
            );

            try {
                IBlockState adjacentState = world.getBlockState(adjacentPos);
                if (isLeaves(adjacentState, world, adjacentPos)) {
                    // Cull the shared plane from both adjacent leaf blocks.
                    return false;
                }
            } finally {
                adjacentPos.release();
            }
        }

        // Keep the original block-specific visibility behavior for exposed
        // leaf faces and for every non-leaf block.
        return state.shouldSideBeRendered(world, pos, side);
    }

    /**
     * Forge's isLeaves hook is the primary compatibility path. Material.LEAVES
     * is a fallback for leaf blocks that use the correct material but omit
     * the Forge hook.
     */
    private static boolean isLeaves(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getMaterial() == Material.LEAVES
            || state.getBlock().isLeaves(state, world, pos);
    }
}
