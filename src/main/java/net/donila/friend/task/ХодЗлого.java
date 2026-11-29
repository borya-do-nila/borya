package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Set;
import net.donila.friend.diary.Where;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class ХодЗлого {
    static final int ДАЛЬ = 24;
    static final int КЛЕТОК = 8000;
    public static final int КАМНЯ = 2;
    private final Long2IntOpenHashMap шаги = new Long2IntOpenHashMap();
    private boolean общий;
    private LongOpenHashSet столбцы;

    private ХодЗлого() {
        this.шаги.defaultReturnValue(-1);
    }

    static boolean открыта(ServerLevel мир, BlockPos к) {
        return мир.isLoaded(к) && мир.getBlockState(к).getCollisionShape(мир, к).isEmpty();
    }

    public static ХодЗлого от(ServerLevel мир, BlockPos откуда, BlockPos боря) {
        ХодЗлого ход = new ХодЗлого();
        LongArrayFIFOQueue очередь = new LongArrayFIFOQueue();
        MutableBlockPos к = new MutableBlockPos();
        long ноги = боря.asLong();
        long голова = боря.above().asLong();

        for (int dy = 0; dy <= 1; dy++) {
            к.set(откуда.getX(), откуда.getY() + dy, откуда.getZ());
            if (открыта(мир, к) && подКрышей(мир, к)) {
                ход.шаги.put(к.asLong(), 0);
                очередь.enqueue(к.asLong());
            }
        }

        while (!очередь.isEmpty() && ход.шаги.size() < 8000) {
            long тут = очередь.dequeueLong();
            int шагов = ход.шаги.get(тут);
            int x = BlockPos.getX(тут);
            int y = BlockPos.getY(тут);
            int z = BlockPos.getZ(тут);
            if (тут == ноги || тут == голова) {
                ход.общий = true;
            }

            for (Direction d : Direction.values()) {
                int nx = x + d.getStepX();
                int ny = y + d.getStepY();
                int nz = z + d.getStepZ();
                if (Math.abs(nx - откуда.getX()) <= 24 && Math.abs(ny - откуда.getY()) <= 24 && Math.abs(nz - откуда.getZ()) <= 24) {
                    long туда = BlockPos.asLong(nx, ny, nz);
                    if (!ход.шаги.containsKey(туда)) {
                        к.set(nx, ny, nz);
                        if (открыта(мир, к) && подКрышей(мир, к)) {
                            ход.шаги.put(туда, шагов + 1);
                            очередь.enqueue(туда);
                        }
                    }
                }
            }
        }

        return ход;
    }

    private static boolean подКрышей(ServerLevel мир, BlockPos к) {
        return к.getY() < мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, к.getX(), к.getZ())
            || к.getY() < Where.рельеф(мир, к.getX(), к.getZ(), Types.OCEAN_FLOOR_WG);
    }

    public boolean пуст() {
        return this.шаги.isEmpty();
    }

    public int клеток() {
        return this.шаги.size();
    }

    public boolean общий() {
        return this.общий;
    }

    public boolean есть(BlockPos к) {
        return this.шаги.containsKey(к.asLong());
    }

    public double доХода(int x, int z) {
        if (this.столбцы == null) {
            this.столбцы = new LongOpenHashSet();

            for (long к : this.шаги.keySet()) {
                this.столбцы.add((long)BlockPos.getX(к) << 32 | BlockPos.getZ(к) & 4294967295L);
            }
        }

        double ближе = Double.MAX_VALUE;

        for (long с : this.столбцы) {
            double dx = (int)(с >> 32) - x;
            double dz = (int)с - z;
            ближе = Math.min(ближе, dx * dx + dz * dz);
        }

        return Math.sqrt(ближе);
    }

    public double доКлетки(int x, int y, int z) {
        double ближе = Double.MAX_VALUE;
        LongIterator все = this.шаги.keySet().iterator();

        while (все.hasNext()) {
            long к = все.nextLong();
            double dx = BlockPos.getX(к) - x;
            double dy = BlockPos.getY(к) - y;
            double dz = BlockPos.getZ(к) - z;
            ближе = Math.min(ближе, dx * dx + dy * dy + dz * dz);
        }

        return Math.sqrt(ближе);
    }

    public int шагов(BlockPos к) {
        return this.шаги.get(к.asLong());
    }

    public void стенки(ServerLevel мир, int камня, Set<BlockPos> куда) {
        Long2IntOpenHashMap слой = new Long2IntOpenHashMap();
        слой.defaultReturnValue(-1);
        LongArrayFIFOQueue очередь = new LongArrayFIFOQueue();
        MutableBlockPos к = new MutableBlockPos();

        for (long клетка : this.шаги.keySet()) {
            очередь.enqueue(клетка);
            слой.put(клетка, 0);
        }

        while (!очередь.isEmpty()) {
            long тут = очередь.dequeueLong();
            int глубина = слой.get(тут);
            if (глубина < камня) {
                int x = BlockPos.getX(тут);
                int y = BlockPos.getY(тут);
                int z = BlockPos.getZ(тут);

                for (Direction d : Direction.values()) {
                    long туда = BlockPos.asLong(x + d.getStepX(), y + d.getStepY(), z + d.getStepZ());
                    if (!слой.containsKey(туда)) {
                        к.set(x + d.getStepX(), y + d.getStepY(), z + d.getStepZ());
                        if (!открыта(мир, к)) {
                            слой.put(туда, глубина + 1);
                            очередь.enqueue(туда);
                            куда.add(к.immutable());
                        }
                    }
                }
            }
        }
    }
}
