package com.dimensional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

public class PortalUtil {
    public static final int RADIUS = 8;

    public static BlockPos findPortal(Level level, BlockPos center) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -RADIUS; dx <= RADIUS; dx++)
            for (int dy = -RADIUS; dy <= RADIUS; dy++)
                for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                    m.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (level.getBlockState(m).is(Blocks.NETHER_PORTAL)) return m.immutable();
                }
        return null;
    }

    /** All connected vanilla nether portal blocks (the whole lit frame interior). */
    public static List<BlockPos> flood(Level level, BlockPos start) {
        BlockState s = level.getBlockState(start);
        Direction.Axis axis = s.getValue(NetherPortalBlock.AXIS);
        Direction side = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        Direction[] dirs = {side, side.getOpposite(), Direction.UP, Direction.DOWN};
        List<BlockPos> out = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> q = new ArrayDeque<>();
        q.add(start);
        seen.add(start);
        while (!q.isEmpty() && out.size() < 400) {
            BlockPos p = q.poll();
            out.add(p);
            for (Direction d : dirs) {
                BlockPos n = p.relative(d);
                if (seen.add(n) && level.getBlockState(n).is(Blocks.NETHER_PORTAL)) q.add(n);
            }
        }
        return out;
    }
}
