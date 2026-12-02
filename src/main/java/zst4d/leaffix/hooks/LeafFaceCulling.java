package zst4d.leaffix.hooks;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

public final class LeafFaceCulling {
    private LeafFaceCulling() {
    }

    /**
     * Retains the block's normal side-visibility behavior, then removes a face
     * when both the current block and the adjacent block identify as leaves.
     */
    public static boolean shouldSideBeRendered(
        IBlockState state,
        IBlockAccess world,
        BlockPos pos,
        EnumFacing side
    ) {
        if (!state.shouldSideBeRendered(world, pos, side)) {
            return false;
        }

        if (!state.getBlock().isLeaves(state, world, pos)) {
            return true;
        }

        BlockPos adjacentPos = pos.offset(side);
        IBlockState adjacentState = world.getBlockState(adjacentPos);

        return !adjacentState.getBlock().isLeaves(adjacentState, world, adjacentPos);
    }
}
