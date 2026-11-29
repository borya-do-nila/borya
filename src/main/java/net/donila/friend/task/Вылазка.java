package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

final class Вылазка {
    static final double КРОШКА = 4.0;
    static final int ОБХОД = 10;
    static final int КЛЕТОК = 700;
    static final double ПОВОДОК = 48.0;
    static final int НЕ_ДОЛЬШЕ = 3600;
    static final int ПРОХОД = 8;
    private static final int[][] СТОРОНЫ = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    final BlockPos окно;
    final List<BlockPos> путь = new ArrayList<>();
    final int начал;
    boolean назад;

    Вылазка(BlockPos окно, int тик) {
        this.окно = окно.immutable();
        this.начал = тик;
    }

    double длина() {
        double длина = 0.0;
        BlockPos прошлая = this.окно;

        for (BlockPos точка : this.путь) {
            длина += Math.sqrt(точка.distSqr(прошлая));
            прошлая = точка;
        }

        return длина;
    }

    static BlockPos дальше(ServerLevel мир, BoryaEntity who, СвояШахта ш, BlockPos от, Set<BlockPos> дошёл, boolean начало) {
        дошёл.clear();
        double рост = who.getBbHeight();
        Heat жар = Heat.of(мир);
        Map<BlockPos, Integer> шаги = new HashMap<>();
        ArrayDeque<BlockPos> очередь = new ArrayDeque<>();
        BlockPos старт = от.immutable();
        шаги.put(старт, 0);
        очередь.add(старт);
        дошёл.add(старт);
        BlockPos лучшая = null;
        boolean проход = !начало;

        while (!очередь.isEmpty() && шаги.size() < 700) {
            BlockPos здесь = очередь.poll();
            int шаг = шаги.get(здесь);
            if ((лучшая == null && шаг >= 3 || !проход && шаг >= 8)
                && !ш.место(здесь)
                && !ш.былТут(здесь, 4.0)
                && !ш.опасноБлиже(здесь, 12.0)
                && !рядомСШахтой(ш, здесь)
                && Where.подЗемлёй(мир, здесь)) {
                if (лучшая == null) {
                    лучшая = здесь;
                }

                проход |= шаг >= 8;
            }

            if (шаг < 10) {
                for (int[] с : СТОРОНЫ) {
                    for (int dy = -1; dy <= 1; dy++) {
                        BlockPos туда = здесь.offset(с[0], dy, с[1]);
                        if (!шаги.containsKey(туда) && мир.isLoaded(туда) && встанет(мир, жар, здесь, туда, dy, рост)) {
                            шаги.put(туда, шаг + 1);
                            очередь.add(туда);
                            дошёл.add(туда);
                        }
                    }
                }
            }
        }

        return !проход && шаги.size() < 700 ? null : лучшая;
    }

    private static boolean встанет(ServerLevel мир, Heat жар, BlockPos здесь, BlockPos туда, int dy, double рост) {
        if (Terrain.standable(мир, туда, рост) && мир.getFluidState(туда).isEmpty() && мир.getFluidState(туда.above()).isEmpty()) {
            BlockPos надГоловой = dy > 0 ? здесь.above(2) : (dy < 0 ? туда.above(2) : null);
            return надГоловой != null && !мир.getBlockState(надГоловой).getCollisionShape(мир, надГоловой).isEmpty()
                ? false
                : жар.body(туда) > 3 && !Теснота.подСталактитом(мир, туда);
        } else {
            return false;
        }
    }

    private static boolean рядомСШахтой(СвояШахта ш, BlockPos где) {
        for (BlockPos к : BlockPos.betweenClosed(где.offset(-2, -1, -2), где.offset(2, 1, 2))) {
            if (ш.место(к)) {
                return true;
            }
        }

        return false;
    }
}
