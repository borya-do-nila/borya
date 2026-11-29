package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

final class Дорога {
    private static final int[] К_ТЕБЕ = new int[]{0, -1, 1, 2, 3};
    private static final int[] ОТ_НЕГО = new int[]{0, 1, -1, -2, -3};
    private static final int ПРОСТОР = 512;
    private static final int[][] СТОРОНЫ = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private Дорога() {
    }

    static Дорога.Ответ спросить(BoryaEntity who, Player ты) {
        Level мир = who.level();
        double рост = who.getBbHeight();
        BlockPos твои = Terrain.footing(мир, ты.blockPosition(), рост);
        BlockPos его = Terrain.footing(мир, who.blockPosition(), рост);
        if (Terrain.standable(мир, твои, рост) && Terrain.standable(мир, его, рост)) {
            Дорога.Итог оттуда = обойти(мир, твои, рост, К_ТЕБЕ, 512, true, клетка -> true, клетка -> рядом(клетка, его));
            if (оттуда == Дорога.Итог.ЗАКРЫТО) {
                return Дорога.Ответ.НЕТ;
            } else if (оттуда == Дорога.Итог.ДОШЁЛ) {
                return Дорога.Ответ.ЕСТЬ;
            } else {
                return обойти(мир, его, рост, ОТ_НЕГО, 512, true, клетка -> true, клетка -> рядом(клетка, твои)) == Дорога.Итог.ЗАКРЫТО
                    ? Дорога.Ответ.НЕТ
                    : Дорога.Ответ.ЕСТЬ;
            }
        } else {
            return Дорога.Ответ.НЕ_ПОНЯТЬ;
        }
    }

    private static boolean рядом(BlockPos клетка, BlockPos цель) {
        return клетка.getX() == цель.getX() && клетка.getZ() == цель.getZ() && Math.abs(клетка.getY() - цель.getY()) <= 1;
    }

    static Дорога.Итог обойти(Level мир, BlockPos от, double рост, int[] шаги, int предел, boolean вода, Predicate<BlockPos> можно, Predicate<BlockPos> цель) {
        Spots.Columns колонны = Spots.of(мир);
        ArrayDeque<BlockPos> очередь = new ArrayDeque<>(List.of(от));
        Set<BlockPos> были = new HashSet<>(List.of(от));

        while (!очередь.isEmpty()) {
            BlockPos здесь = очередь.poll();

            for (int[] с : СТОРОНЫ) {
                int x = здесь.getX() + с[0];
                int z = здесь.getZ() + с[1];
                if (можно.test(new BlockPos(x, здесь.getY(), z))) {
                    if (!колонны.loaded(x, z)) {
                        return Дорога.Итог.ОТКРЫТО;
                    }

                    for (int dy : шаги) {
                        BlockPos туда = new BlockPos(x, здесь.getY() + dy, z);
                        if (годится(мир, туда, рост, вода) && были.add(туда)) {
                            if (цель.test(туда)) {
                                return Дорога.Итог.ДОШЁЛ;
                            }

                            очередь.add(туда);
                        }
                    }
                }
            }

            for (BlockPos туда : List.of(здесь.above(), здесь.below())) {
                if ((Terrain.climbable(мир, здесь) || Terrain.climbable(мир, туда)) && годится(мир, туда, рост, вода) && были.add(туда)) {
                    if (цель.test(туда)) {
                        return Дорога.Итог.ДОШЁЛ;
                    }

                    очередь.add(туда);
                }
            }

            if (были.size() >= предел) {
                return Дорога.Итог.ОТКРЫТО;
            }
        }

        return Дорога.Итог.ЗАКРЫТО;
    }

    private static boolean годится(Level мир, BlockPos где, double рост, boolean вода) {
        BlockState там = мир.getBlockState(где);
        return !вода && Terrain.wet(там) ? false : Terrain.standable(мир, где, рост, там) || Terrain.shutGate(мир, где);
    }

    enum Итог {
        ДОШЁЛ,
        ЗАКРЫТО,
        ОТКРЫТО;
    }

    enum Ответ {
        НЕТ,
        ЕСТЬ,
        НЕ_ПОНЯТЬ;
    }
}
