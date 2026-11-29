package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class ПоТоннелю {
    static final int ДАЛЬ = 12;
    static final int КЛЕТОК = 400;
    private final Level мир;
    private final double рост;
    private final BlockPos ты;
    private final Long2IntOpenHashMap шагов = new Long2IntOpenHashMap();
    private final Long2LongOpenHashMap откуда = new Long2LongOpenHashMap();
    private final LongOpenHashSet черезНего = new LongOpenHashSet();

    private ПоТоннелю(Level мир, BlockPos ты, double рост) {
        this.мир = мир;
        this.ты = ты;
        this.рост = рост;
        this.шагов.defaultReturnValue(-1);
    }

    static ПоТоннелю от(Level мир, BlockPos ты, BlockPos он, double рост) {
        ПоТоннелю д = new ПоТоннелю(мир, ты, рост);
        ArrayDeque<BlockPos> очередь = new ArrayDeque<>();
        д.шагов.put(ты.asLong(), 0);
        очередь.add(ты);
        if (ты.equals(он)) {
            д.черезНего.add(ты.asLong());
        }

        while (!очередь.isEmpty() && д.шагов.size() < 400) {
            BlockPos к = очередь.poll();
            long кл = к.asLong();
            int сколько = д.шагов.get(кл);
            if (сколько < 12) {
                for (BlockPos с : соседи(мир, к, рост)) {
                    long сл = с.asLong();
                    if (!д.шагов.containsKey(сл)) {
                        д.шагов.put(сл, сколько + 1);
                        д.откуда.put(сл, кл);
                        if (д.черезНего.contains(кл) || с.equals(он)) {
                            д.черезНего.add(сл);
                        }

                        очередь.add(с);
                    }
                }
            }
        }

        return д;
    }

    static BlockPos клетка(Level мир, BlockPos ноги, double рост) {
        for (BlockPos к : List.of(ноги, ноги.below(), ноги.above())) {
            if (Terrain.standable(мир, к, рост)) {
                return к;
            }
        }

        return null;
    }

    static List<BlockPos> соседи(Level мир, BlockPos к, double рост) {
        List<BlockPos> вот = new ArrayList<>(4);
        boolean надГоловой = Terrain.passable(мир, к.above(2));

        for (Direction сторона : Plane.HORIZONTAL) {
            BlockPos р = к.relative(сторона);
            if (Terrain.standable(мир, р, рост)) {
                вот.add(р);
            } else if (надГоловой && Terrain.standable(мир, р.above(), рост)) {
                вот.add(р.above());
            } else if (Terrain.passable(мир, р) && Terrain.passable(мир, р.above()) && Terrain.standable(мир, р.below(), рост)) {
                вот.add(р.below());
            }
        }

        return вот;
    }

    int шагов(BlockPos к) {
        return this.шагов.get(к.asLong());
    }

    List<BlockPos> путьМимо(Vec3 ход) {
        long лучшая = 0L;
        int дальше = -1;
        double поХоду = -Double.MAX_VALUE;
        Vec3 куда = ход.lengthSqr() < 1.0E-6 ? Vec3.ZERO : ход.normalize();

        for (long кл : this.черезНего) {
            int сколько = this.шагов.get(кл);
            BlockPos к = BlockPos.of(кл);
            double х = (к.getX() - this.ты.getX()) * куда.x + (к.getZ() - this.ты.getZ()) * куда.z;
            if (сколько > дальше || сколько == дальше && х > поХоду) {
                дальше = сколько;
                поХоду = х;
                лучшая = кл;
            }
        }

        if (дальше < 0) {
            return List.of();
        }

        LinkedList<BlockPos> путь = new LinkedList<>();
        long к = лучшая;

        for (int шаг = 0; к != this.ты.asLong() && шаг <= 13; шаг++) {
            путь.addFirst(BlockPos.of(к));
            к = this.откуда.get(к);
        }

        путь.addFirst(this.ты);
        return new ArrayList<>(путь);
    }

    BlockPos сбоку(List<BlockPos> путь, int он, int вперёд) {
        Set<BlockPos> наПути = new HashSet<>(путь);

        for (int j = он; j <= Math.min(он + вперёд, путь.size() - 1); j++) {
            for (BlockPos с : соседи(this.мир, путь.get(j), this.рост)) {
                if (!наПути.contains(с) && !Теснота.подСталактитом(this.мир, с)) {
                    return с;
                }
            }
        }

        return null;
    }
}
