package zst4d.leaffix.hooks;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

public final class LeafFaceCulling {
    private LeafFaceCulling() {
    }

    /**
     * Preserves vanilla/Forge visibility rules, then removes one of the two
     * coincident faces between adjacent leaves. Keeping one face is important
     * for cutout leaf textures: removing both can create a clear sightline
     * through stacked leaves.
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
        if (!adjacentState.getBlock().isLeaves(adjacentState, world, adjacentPos)) {
            return true;
        }

        // Stable ownership: exactly one block in each adjacent pair renders
        // the shared plane, independent of render order.
        return isBefore(pos, adjacentPos);
    }

    private static boolean isBefore(BlockPos first, BlockPos second) {
        int x = first.getX();
        int otherX = second.getX();
        if (x != otherX) {
            return x < otherX;
        }

        int y = first.getY();
        int otherY = second.getY();
        if (y != otherY) {
            return y < otherY;
        }

        return first.getZ() < second.getZ();
    }
}
