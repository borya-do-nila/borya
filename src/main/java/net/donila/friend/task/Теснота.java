package net.donila.friend.task;

import net.donila.friend.diary.Where;
import net.donila.friend.move.Terrain;
import net.donila.friend.skills.OpenSkills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class Теснота {
    static final int ПРОХОДОВ = 3;
    static final int ПОТОЛОК = 4;
    static final int СТАЛАКТИТ_ВЫШЕ = 12;

    private Теснота() {
    }

    public static boolean узко(Level мир, BlockPos ноги) {
        int проходов = 0;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx != 0 || dz != 0) {
                    BlockPos к = ноги.offset(dx, 0, dz);
                    if (Terrain.passable(мир, к) && Terrain.passable(мир, к.above())) {
                        if (++проходов > 3) {
                            return false;
                        }
                    }
                }
            }
        }

        for (int h = 2; h <= 4; h++) {
            if (!Terrain.passable(мир, ноги.above(h))) {
                return true;
            }
        }

        return false;
    }

    public static boolean подСталактитом(Level мир, BlockPos ноги) {
        for (int h = 2; h <= 12; h++) {
            BlockState что = мир.getBlockState(ноги.above(h));
            if (!что.isAir()) {
                return что.is(Blocks.POINTED_DRIPSTONE) && что.getValue(PointedDripstoneBlock.TIP_DIRECTION) == Direction.DOWN;
            }
        }

        return false;
    }

    public static boolean подЗемлёй(Level мир, BlockPos ноги) {
        return !OpenSkills.шахта() ? false : мир instanceof ServerLevel сервер && Where.подЗемлёй(сервер, ноги);
    }
}
