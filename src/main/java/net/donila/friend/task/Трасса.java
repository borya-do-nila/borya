package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

final class Трасса {
    static final int КОРОБКА = 40;
    static final int ПОВОРОТ = 300;
    static final int ПОДЛОЖИТЬ = 30;
    static final int ПЛОЩАДКА = 30;
    static final int ПЕЩЕРА = 30;
    static final int ВЕС = 110;
    static final int УЗЛОВ = 120000;
    private static final int[][] СТОРОНЫ = new int[][]{{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
    private static final int НЕЛЬЗЯ = -1;
    private final ServerLevel мир;
    private final BoryaEntity who;
    private final СвояШахта шахта;
    private final BlockPos старт;
    private final int цельY;
    private final Heat жар;
    private final Placed твоё;
    private final PriorityQueue<Трасса.Узел> очередь = new PriorityQueue<>();
    private final Map<Long, Integer> лучшее = new HashMap<>();
    private final Map<Long, Long> откуда = new HashMap<>();
    private final Map<Long, Integer> колонки = new HashMap<>();
    private final MutableBlockPos клетка = new MutableBlockPos();
    private int номер;
    private int узлов;
    private boolean готово;
    private List<BlockPos> путь;
    private long глубокий = -1L;
    private int глубокийY;
    private boolean доЦели;

    Трасса(ServerLevel мир, BoryaEntity who, СвояШахта шахта, BlockPos старт, int напр, int цельY) {
        this.мир = мир;
        this.who = who;
        this.шахта = шахта;
        this.старт = старт.immutable();
        this.цельY = цельY;
        this.жар = Heat.of(мир);
        this.твоё = Placed.of(мир);
        this.глубокийY = старт.getY();

        for (int d = 0; d < 4; d++) {
            if (напр < 0 || d != (напр + 2) % 4) {
                long ключ = this.ключ(старт.getX(), старт.getY(), старт.getZ(), d, 0);
                int цена = напр >= 0 && d != напр ? 300 : 0;
                this.лучшее.put(ключ, цена);
                this.очередь.add(new Трасса.Узел(цена + (старт.getY() - цельY) * 110, цена, ключ, this.номер++));
            }
        }

        if (старт.getY() <= цельY) {
            this.готово = true;
            this.путь = new ArrayList<>();
        }
    }

    static int сторона(BlockPos от, BlockPos к) {
        for (int d = 0; d < 4; d++) {
            if (к.getX() - от.getX() == СТОРОНЫ[d][0] && к.getZ() - от.getZ() == СТОРОНЫ[d][1]) {
                return d;
            }
        }

        return -1;
    }

    boolean готово() {
        return this.готово;
    }

    List<BlockPos> путь() {
        return this.путь;
    }

    int узлов() {
        return this.узлов;
    }

    boolean доЦели() {
        return this.доЦели;
    }

    boolean шаг(int бюджет) {
        for (int i = 0; i < бюджет && !this.готово; i++) {
            Трасса.Узел у = this.очередь.poll();
            if (у == null || this.узлов++ > 120000) {
                if (this.глубокий >= 0L && this.глубокийY <= this.старт.getY() - 4) {
                    this.собрать(this.глубокий);
                } else {
                    this.готово = true;
                    this.путь = null;
                }

                return true;
            }

            if (this.лучшее.getOrDefault(у.ключ, Integer.MAX_VALUE) >= у.цена) {
                int x = this.x(у.ключ);
                int y = this.y(у.ключ);
                int z = this.z(у.ключ);
                int d = (int)(у.ключ >> 2 & 3L);
                int ровно = (int)(у.ключ & 3L);
                if (y <= this.цельY) {
                    this.доЦели = true;
                    this.собрать(у.ключ);
                    return true;
                }

                if (y < this.глубокийY) {
                    this.глубокийY = y;
                    this.глубокий = у.ключ;
                }

                for (int поворот = 0; поворот < 3; поворот++) {
                    int nd = поворот == 0 ? d : (поворот == 1 ? (d + 1) % 4 : (d + 3) % 4);
                    int nx = x + СТОРОНЫ[nd][0];
                    int nz = z + СТОРОНЫ[nd][1];
                    if (Math.abs(nx - this.старт.getX()) <= 40 && Math.abs(nz - this.старт.getZ()) <= 40) {
                        int сверх = поворот == 0 ? 0 : 300;
                        int опасноНиже = this.шахта.ценаОпасности(nx, y - 1, nz, this.старт);
                        int вниз = опасноНиже < 0 ? -1 : this.колонка(nx, y - 1, nz, 3);
                        if (вниз != -1) {
                            this.открыть(у, this.ключ(nx, y - 1, nz, nd, 0), у.цена + вниз + 6 + сверх + опасноНиже, y - 1);
                        }

                        if (ровно < 3) {
                            int опасноТут = this.шахта.ценаОпасности(nx, y, nz, this.старт);
                            int прямо = опасноТут < 0 ? -1 : this.колонка(nx, y, nz, 2);
                            if (прямо != -1) {
                                this.открыть(у, this.ключ(nx, y, nz, nd, ровно + 1), у.цена + прямо + 30 + сверх + опасноТут, y);
                            }
                        }
                    }
                }
            }
        }

        return this.готово;
    }

    private void открыть(Трасса.Узел от, long ключ, int цена, int y) {
        if (цена < this.лучшее.getOrDefault(ключ, Integer.MAX_VALUE)) {
            this.лучшее.put(ключ, цена);
            this.откуда.put(ключ, от.ключ);
            this.очередь.add(new Трасса.Узел(цена + Math.max(0, y - this.цельY) * 110, цена, ключ, this.номер++));
        }
    }

    private void собрать(long ключ) {
        List<BlockPos> путь = new ArrayList<>();
        Long к = ключ;

        while (к != null && this.откуда.containsKey(к)) {
            путь.add(new BlockPos(this.x(к), this.y(к), this.z(к)));
            к = this.откуда.get(к);
        }

        Collections.reverse(путь);
        this.готово = true;
        this.путь = this.наложилась(путь) ? null : путь;
    }

    private boolean наложилась(List<BlockPos> путь) {
        Map<Long, List<Integer>> столбы = new HashMap<>();

        for (BlockPos с : путь) {
            столбы.computeIfAbsent((long)с.getX() << 32 ^ с.getZ() & 4294967295L, к -> new ArrayList<>()).add(с.getY());
        }

        for (List<Integer> высоты : столбы.values()) {
            Collections.sort(высоты);

            for (int i = 1; i < высоты.size(); i++) {
                if (высоты.get(i) - высоты.get(i - 1) < 5) {
                    return true;
                }
            }
        }

        return false;
    }

    private long ключ(int x, int y, int z, int d, int ровно) {
        long dx = x - this.старт.getX() + 64;
        long dz = z - this.старт.getZ() + 64;
        long dy = y + 128;
        return dx << 24 | dz << 16 | dy << 4 | (long)d << 2 | ровно;
    }

    private int x(long ключ) {
        return (int)(ключ >> 24 & 255L) - 64 + this.старт.getX();
    }

    private int z(long ключ) {
        return (int)(ключ >> 16 & 255L) - 64 + this.старт.getZ();
    }

    private int y(long ключ) {
        return (int)(ключ >> 4 & 4095L) - 128;
    }

    private int колонка(int x, int y, int z, int высота) {
        long ключ = (long)(x - this.старт.getX() + 64) << 24 | (long)(z - this.старт.getZ() + 64) << 16 | (long)(y + 128) << 4 | высота;
        Integer было = this.колонки.get(ключ);
        if (было != null) {
            return было;
        }

        int цена = this.считать(x, y, z, высота);
        this.колонки.put(ключ, цена);
        return цена;
    }

    private int считать(int x, int y, int z, int высота) {
        MutableBlockPos p = this.клетка;
        p.set(x, y, z);
        if (y - 1 > this.мир.getMinBuildHeight() && this.мир.isLoaded(p)) {
            int цена = 0;

            for (int yy = y + высота - 1; yy >= y; yy--) {
                p.set(x, yy, z);
                BlockState s = this.мир.getBlockState(p);
                if (!s.getFluidState().isEmpty()) {
                    return -1;
                }

                if (пусто(this.мир, p, s)) {
                    if (вредит(s)) {
                        return -1;
                    }

                    цена += 30;
                } else {
                    if (!ломается(this.мир, this.who, this.шахта, this.твоё, p, s)) {
                        return -1;
                    }

                    цена += 6 + (int)(s.getDestroySpeed(this.мир, p) * 8.0F);
                }
            }

            p.set(x, y + высота, z);

            for (int i = 0; i < 12 && this.мир.getBlockState(p).getBlock() instanceof FallingBlock; i++) {
                цена += 18;
                p.move(Direction.UP);
            }

            p.set(x, y - 1, z);
            BlockState пол = this.мир.getBlockState(p);
            if (пол.getFluidState().isEmpty() && !пол.is(Blocks.MAGMA_BLOCK) && !this.шахта.своя(p)) {
                if (!пол.isFaceSturdy(this.мир, p, Direction.UP)) {
                    if (!пусто(this.мир, p, пол)) {
                        return -1;
                    }

                    цена += 30;
                }

                for (int yy = y; yy <= y + 1; yy++) {
                    p.set(x, yy, z);
                    if (жарПосле(this.мир, this.жар, p) <= 3) {
                        return -1;
                    }
                }

                return цена;
            } else {
                return -1;
            }
        } else {
            return -1;
        }
    }

    static int жарПосле(ServerLevel мир, Heat жар, BlockPos клетка) {
        BlockState s = мир.getBlockState(клетка);
        if (s.getFluidState().isEmpty() && пусто(мир, клетка, s)) {
            return жар.at(клетка);
        }

        int лучший = 6;
        MutableBlockPos сосед = new MutableBlockPos();

        for (Direction d : Direction.values()) {
            сосед.setWithOffset(клетка, d);
            BlockState с = мир.getBlockState(сосед);
            if (с.getFluidState().is(FluidTags.LAVA)) {
                return 1;
            }

            if (с.getFluidState().isEmpty() && пусто(мир, сосед, с)) {
                лучший = Math.min(лучший, жар.at(сосед) + 1);
            }
        }

        return лучший;
    }

    static boolean пусто(ServerLevel мир, BlockPos p, BlockState s) {
        return s.isAir() || s.getCollisionShape(мир, p).isEmpty();
    }

    static boolean вредит(BlockState s) {
        return s.is(BlockTags.FIRE) || s.is(Blocks.COBWEB) || s.is(Blocks.SWEET_BERRY_BUSH) || s.is(Blocks.WITHER_ROSE) || s.is(Blocks.POWDER_SNOW);
    }

    static boolean ломается(ServerLevel мир, BoryaEntity who, СвояШахта шахта, Placed твоё, BlockPos p, BlockState s) {
        return ломается(мир, who, шахта, твоё, p, s, false);
    }

    static boolean ломается(ServerLevel мир, BoryaEntity who, СвояШахта шахта, Placed твоё, BlockPos p, BlockState s, boolean свойПол) {
        if (s.getDestroySpeed(мир, p) < 0.0F || !свойПол && шахта.пол(p) || твоё.есть(p) || шахта.неКопать().contains(p) || Terrain.leaky(мир, p, s)) {
            return false;
        } else {
            return ПодЗемлёй.руда(s) != null
                ? Кирка.поНавыку(s) && Кирка.естьЧем(who, s)
                : Terrain.natural(s)
                    || s.is(BlockTags.COPPER_ORES)
                    || s.is(Blocks.CALCITE)
                    || s.is(Blocks.DRIPSTONE_BLOCK)
                    || s.is(Blocks.SMOOTH_BASALT)
                    || s.is(Blocks.AMETHYST_BLOCK)
                    || s.is(BlockTags.TERRACOTTA)
                    || s.is(Blocks.SANDSTONE)
                    || s.is(Blocks.RED_SANDSTONE)
                    || s.is(Blocks.COBBLESTONE)
                    || s.is(Blocks.COBBLED_DEEPSLATE)
                    || s.is(Blocks.RAW_COPPER_BLOCK)
                    || s.is(Blocks.RAW_IRON_BLOCK);
        }
    }

    private record Узел(int оценка, int цена, long ключ, int номер) implements Comparable<Трасса.Узел> {
        public int compareTo(Трасса.Узел другой) {
            return this.оценка != другой.оценка ? Integer.compare(this.оценка, другой.оценка) : Integer.compare(this.номер, другой.номер);
        }
    }
}
