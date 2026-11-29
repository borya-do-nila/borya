package net.donila.friend.home;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class HomeGuess {
    public static final double ОСНОВА = -2.74;
    public static final double ЗАПАС = 0.05;
    private static final int НУЖНО_КЛЕТОК = 2;
    private static final int ТЕСНО_ДО = 3;
    private static final int ОКРЕСТ = 5;
    private static final int ВЫХОД_ЗА = 3;
    private static final int ПОТОЛОК = 3;
    public static final double ПРИРОДНЫЕ = -0.33;
    public static final double ОБЖИТО_ВЕС = 1.2;
    public static final double ОБЖИТО_ЗА = 1200.0;
    private static final int ОБЖИТО_ЗАПАС = 2;
    private static final int ДОРАСТИТЬ_ДО = 32768;
    private static final int МЕСТ_ДО = 16384;
    private static final int ОБХОД_ДО = 4096;
    private static final int ПРЫЖОК = 3;

    private HomeGuess() {
    }

    public static HomeGuess.Ступень ступень(double p) {
        HomeGuess.Ступень итог = HomeGuess.Ступень.ПОСТРОЙКА;

        for (HomeGuess.Ступень с : HomeGuess.Ступень.values()) {
            if (p >= с.от) {
                итог = с;
            }
        }

        return итог;
    }

    public static HomeGuess.Ступень ступень(double p, HomeGuess.Ступень было) {
        if (было == null) {
            return ступень(p);
        }

        HomeGuess.Ступень[] все = HomeGuess.Ступень.values();
        int i = было.ordinal();

        while (i + 1 < все.length && p >= все[i + 1].от + 0.05) {
            i++;
        }

        while (i > 0 && p < все[i].от - 0.05) {
            i--;
        }

        return все[i];
    }

    public static String словами(int улики) {
        StringBuilder s = new StringBuilder();

        for (HomeGuess.Улика у : HomeGuess.Улика.values()) {
            if ((улики & у.бит()) != 0) {
                s.append(s.isEmpty() ? "" : ", ").append(у.слово);
            }
        }

        return s.toString();
    }

    public static String материалом(float[] доли) {
        List<HomeGuess.Материал> порядок = new ArrayList<>(List.of(HomeGuess.Материал.values()));
        порядок.sort(Comparator.<HomeGuess.Материал>comparingDouble(мx -> доли[мx.ordinal()]).reversed());
        StringBuilder s = new StringBuilder();

        for (HomeGuess.Материал м : порядок) {
            if (доли[м.ordinal()] >= 0.05F) {
                s.append(s.isEmpty() ? "" : ", ").append(String.format(Locale.ROOT, "%s %.0f%%", м.слово, доли[м.ordinal()] * 100.0F));
            }
        }

        return s.toString();
    }

    public static double вероятность(HomeGuess.Признаки п) {
        double сумма = -2.74;

        for (HomeGuess.Улика у : HomeGuess.Улика.values()) {
            if (п.есть(у)) {
                сумма += у.вес;
            }
        }

        for (HomeGuess.Материал м : HomeGuess.Материал.values()) {
            сумма += м.вес * п.доля(м);
        }

        сумма += -0.33 * п.природные();
        сумма += 1.2 * п.обжито();
        return 1.0 / (1.0 + Math.exp(-сумма));
    }

    public static List<HomeGuess.Оценка> оценить(ServerLevel level, BlockPos центр, int радиус) {
        return оценить(level, центр, радиус, null);
    }

    public static List<HomeGuess.Оценка> оценить(ServerLevel level, BlockPos центр, int радиус, ServerPlayer игрок) {
        LongOpenHashSet клетки = клетки(level, центр, радиус);
        List<HomeGuess.Оценка> все = new ArrayList<>();

        for (Zones.Зона зона : Zones.зоны(клетки)) {
            HomeGuess.Признаки п = признаки(level, зона, клетки, игрок);
            все.add(new HomeGuess.Оценка(зона, п, вероятность(п)));
        }

        все.sort(Comparator.comparingDouble(HomeGuess.Оценка::вероятность).reversed());
        return все;
    }

    public static Optional<HomeGuess.Оценка> дом(ServerLevel level, BlockPos центр, int радиус) {
        return дом(level, центр, радиус, null);
    }

    public static Optional<HomeGuess.Оценка> дом(ServerLevel level, BlockPos центр, int радиус, ServerPlayer игрок) {
        List<HomeGuess.Оценка> все = оценить(level, центр, радиус, игрок);
        return !все.isEmpty() && все.get(0).дом() ? Optional.of(все.get(0)) : Optional.empty();
    }

    private static LongOpenHashSet клетки(ServerLevel level, BlockPos центр, int радиус) {
        Placed отметки = Placed.of(level);
        LongOpenHashSet клетки = new LongOpenHashSet(отметки.рядом(центр, радиус));
        LongArrayList очередь = new LongArrayList();

        for (long к : клетки) {
            if (Math.abs(BlockPos.getX(к) - центр.getX()) == радиус
                || Math.abs(BlockPos.getY(к) - центр.getY()) == радиус
                || Math.abs(BlockPos.getZ(к) - центр.getZ()) == радиус) {
                очередь.add(к);
            }
        }

        MutableBlockPos сосед = new MutableBlockPos();

        while (!очередь.isEmpty() && клетки.size() < 32768) {
            long к = очередь.removeLong(очередь.size() - 1);
            int x = BlockPos.getX(к);
            int y = BlockPos.getY(к);
            int z = BlockPos.getZ(к);

            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        long с = BlockPos.asLong(x + dx, y + dy, z + dz);
                        if (!клетки.contains(с) && отметки.есть(сосед.set(x + dx, y + dy, z + dz))) {
                            клетки.add(с);
                            очередь.add(с);
                        }
                    }
                }
            }
        }

        return клетки;
    }

    public static HomeGuess.Признаки признаки(ServerLevel level, Zones.Зона зона, LongOpenHashSet клетки) {
        return признаки(level, зона, клетки, null);
    }

    public static HomeGuess.Признаки признаки(ServerLevel level, Zones.Зона зона, LongOpenHashSet клетки, ServerPlayer игрок) {
        int улики = HomeGuess.Улика.СТЕНЫ.бит();
        int[] материал = new int[HomeGuess.Материал.values().length];
        int x0 = (int)Math.floor(мин(зона.x()));
        int x1 = (int)Math.ceil(макс(зона.x())) - 1;
        int z0 = (int)Math.floor(мин(зона.z()));
        int z1 = (int)Math.ceil(макс(зона.z())) - 1;
        MutableBlockPos pos = new MutableBlockPos();

        for (long к : клетки) {
            int x = BlockPos.getX(к);
            int y = BlockPos.getY(к);
            int z = BlockPos.getZ(к);
            if (y >= зона.низ() && y < зона.верх() && внутри(зона, x + 0.5, z + 0.5)) {
                LevelChunk кусок = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
                if (кусок != null) {
                    pos.set(x, y, z);
                    BlockState state = кусок.getBlockState(pos);
                    Block блок = state.getBlock();
                    if (блок instanceof DoorBlock) {
                        улики |= HomeGuess.Улика.ДВЕРЬ.бит();
                    } else if (блок instanceof BedBlock) {
                        улики |= HomeGuess.Улика.КРОВАТЬ.бит();
                    } else if (блок instanceof ChestBlock || блок instanceof BarrelBlock) {
                        улики |= HomeGuess.Улика.СУНДУКИ.бит();
                        if (кусок.getBlockEntity(pos) instanceof Container ящик && !ящик.isEmpty()) {
                            улики |= HomeGuess.Улика.ВЕЩИ.бит();
                        }
                    } else if (печь(state)) {
                        улики |= HomeGuess.Улика.ПЕЧЬ.бит();
                    } else if (рабочий(state)) {
                        улики |= HomeGuess.Улика.ВЕРСТАК.бит();
                    } else if (state.getLightEmission() > 0) {
                        улики |= HomeGuess.Улика.СВЕТ.бит();
                    } else if (блок instanceof TransparentBlock || блок instanceof IronBarsBlock) {
                        улики |= HomeGuess.Улика.ОКНА.бит();
                    } else if (декор(state)) {
                        улики |= HomeGuess.Улика.ДЕКОР.бит();
                    } else if (!state.getCollisionShape(кусок, pos).isEmpty()) {
                        материал[материал(state).ordinal()]++;
                    }
                }
            }
        }

        if ((улики & HomeGuess.Улика.ДЕКОР.бит()) == 0
            && !level.getEntitiesOfClass(
                    HangingEntity.class, new AABB(x0, зона.низ(), z0, x1 + 1, зона.верх(), z1 + 1), вещь -> внутри(зона, вещь.getX(), вещь.getZ())
                )
                .isEmpty()) {
            улики |= HomeGuess.Улика.ДЕКОР.бит();
        }

        int коробка = 0;
        int подКрышей = 0;
        int площадь = 0;
        int природных = 0;
        int чужих = 0;
        boolean выход = false;
        LongOpenHashSet обошли = new LongOpenHashSet();
        int ex0 = x0 - 5;
        int ex1 = x1 + 5;
        int ez0 = z0 - 5;
        int ez1 = z1 + 5;
        int ширина = ez1 - ez0 + 1;
        boolean[] колонки = new boolean[Math.max(0, (ex1 - ex0 + 1) * ширина)];
        MutableBlockPos ноги = new MutableBlockPos();
        MutableBlockPos голова = new MutableBlockPos();
        int верхНог = Math.max(зона.верх() - 2, зона.низ());
        LongOpenHashSet смотрели = new LongOpenHashSet();
        LongArrayFIFOQueue очередь = new LongArrayFIFOQueue();
        double середX = 0.0;
        double середZ = 0.0;

        for (int i = 0; i < зона.x().length; i++) {
            середX += зона.x()[i] / зона.x().length;
            середZ += зона.z()[i] / зона.z().length;
        }

        boolean дырявая = Structures.естьЧасть(level, BlockPos.containing(середX, зона.низ(), середZ));

        for (int y = зона.низ(); y <= верхНог; y++) {
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    if (внутри(зона, x + 0.5, z + 0.5)) {
                        long к = BlockPos.asLong(x, y, z);
                        смотрели.add(к);
                        очередь.enqueue(к);
                    }
                }
            }
        }

        while (!очередь.isEmpty()) {
            long к = очередь.dequeueLong();
            int x = BlockPos.getX(к);
            int y = BlockPos.getY(к);
            int z = BlockPos.getZ(к);
            голова.set(x, y + 1, z);
            if (форма(level, голова).isEmpty()) {
                boolean подСводом = свод(level, голова);
                int удары = окружена(level, зона, голова, клетки, дырявая && подСводом ? 1 : 0);
                if (удары >= 0 || подСводом) {
                    for (Direction вбок : Plane.HORIZONTAL) {
                        int nx = x + вбок.getStepX();
                        int nz = z + вбок.getStepZ();
                        if (рядом(зона, nx + 0.5, nz + 0.5, 5)) {
                            for (int ny = Math.max(зона.низ(), y - 1); ny <= Math.min(верхНог, y + 1); ny++) {
                                long сосед = BlockPos.asLong(nx, ny, nz);
                                if (смотрели.add(сосед)) {
                                    очередь.enqueue(сосед);
                                }
                            }
                        }
                    }

                    if (удары >= 0) {
                        int колонка = (x - ex0) * ширина + (z - ez0);
                        if (колонка >= 0 && колонка < колонки.length && !колонки[колонка]) {
                            колонки[колонка] = true;
                            площадь++;
                        }

                        ноги.set(x, y, z);
                        boolean стоять = встать(level, ноги);
                        if (стоять || мебель(level.getBlockState(ноги))) {
                            коробка++;
                            природных += удары & 7;
                            чужих += удары >> 3;
                            if (крыша(level, зона, голова, клетки)) {
                                подКрышей++;
                            }

                            if (!выход && стоять && !обошли.contains(ноги.asLong()) && пройти(level, ноги, голова)) {
                                выход = выйти(level, зона, ноги, обошли);
                            }

                            if (коробка >= 2 && подКрышей >= 2 && площадь > 3 && выход) {
                                break;
                            }
                        }
                    }
                }
            }
        }

        if (коробка >= 2) {
            улики |= HomeGuess.Улика.КОРОБКА.бит();
            if (площадь <= 3) {
                улики |= HomeGuess.Улика.ТЕСНО.бит();
            }

            if (!выход) {
                улики |= HomeGuess.Улика.ЗАМУРОВАНО.бит();
            }
        }

        if (подКрышей >= 2) {
            улики |= HomeGuess.Улика.КРЫША.бит();
        }

        int всего = 0;

        for (int n : материал) {
            всего += n;
        }

        float[] доли = new float[материал.length];

        for (int i = 0; i < материал.length && всего > 0; i++) {
            доли[i] = (float)материал[i] / всего;
        }

        float природные = коробка >= 2 ? природных / (4.0F * коробка) : 0.0F;
        float чужие = коробка >= 2 ? чужих / (4.0F * коробка) : 0.0F;
        float обжито = 0.0F;
        if (игрок != null) {
            BlockPos кровать = игрок.getRespawnPosition();
            if (кровать != null
                && игрок.getRespawnDimension() == level.dimension()
                && кровать.getY() >= зона.низ() - 1
                && кровать.getY() <= зона.верх()
                && рядом(зона, кровать.getX() + 0.5, кровать.getZ() + 0.5, 1)) {
                улики |= HomeGuess.Улика.НОЧУЕТ.бит();
            }

            double секунд = Presence.of(level).сколько(игрок.getUUID(), зона, 2, level.getGameTime());
            обжито = (float)(1.0 - Math.exp(-секунд / 1200.0));
        }

        return new HomeGuess.Признаки(улики, доли, площадь, природные, обжито, чужие);
    }

    public static HomeGuess.Материал материал(BlockState state) {
        if (state.is(BlockTags.MINEABLE_WITH_SHOVEL) || state.is(Blocks.NETHERRACK)) {
            return HomeGuess.Материал.ПОДРУЧНОЕ;
        } else if (state.is(BlockTags.BASE_STONE_OVERWORLD)
            || state.is(BlockTags.BASE_STONE_NETHER)
            || state.is(Blocks.COBBLESTONE)
            || state.is(Blocks.MOSSY_COBBLESTONE)
            || state.is(Blocks.COBBLED_DEEPSLATE)) {
            return HomeGuess.Материал.КАМЕНЬ;
        } else {
            return !state.is(BlockTags.LOGS)
                    && !state.is(BlockTags.PLANKS)
                    && !state.is(BlockTags.WOODEN_SLABS)
                    && !state.is(BlockTags.WOODEN_STAIRS)
                    && !state.is(BlockTags.WOODEN_FENCES)
                ? HomeGuess.Материал.ОБРАБОТАННОЕ
                : HomeGuess.Материал.ДЕРЕВО;
        }
    }

    public static boolean мебель(BlockState state) {
        Block блок = state.getBlock();
        return блок instanceof BedBlock || блок instanceof ChestBlock || блок instanceof BarrelBlock || рабочий(state) || декор(state);
    }

    private static boolean декор(BlockState state) {
        return state.is(BlockTags.WOOL_CARPETS)
            || state.is(BlockTags.FLOWER_POTS)
            || state.is(BlockTags.BANNERS)
            || state.is(BlockTags.CANDLES)
            || state.is(BlockTags.ALL_SIGNS)
            || state.is(Blocks.BOOKSHELF)
            || state.is(Blocks.CHISELED_BOOKSHELF)
            || state.is(Blocks.DECORATED_POT)
            || state.is(Blocks.LECTERN)
            || state.is(Blocks.JUKEBOX)
            || state.is(Blocks.CAKE)
            || state.getBlock() instanceof AbstractSkullBlock;
    }

    public static List<BlockPos> места(ServerLevel level, Zones.Зона зона, double рост) {
        int x0 = (int)Math.floor(мин(зона.x()));
        int x1 = (int)Math.ceil(макс(зона.x())) - 1;
        int z0 = (int)Math.floor(мин(зона.z()));
        int z1 = (int)Math.ceil(макс(зона.z())) - 1;
        int верхНог = Math.max(зона.верх() - 2, зона.низ());
        double середX = 0.0;
        double середZ = 0.0;

        for (int i = 0; i < зона.x().length; i++) {
            середX += зона.x()[i] / зона.x().length;
            середZ += зона.z()[i] / зона.z().length;
        }

        boolean дырявая = Structures.естьЧасть(level, BlockPos.containing(середX, зона.низ(), середZ));
        LongOpenHashSet ничьи = new LongOpenHashSet();
        LongOpenHashSet смотрели = new LongOpenHashSet();
        LongArrayFIFOQueue очередь = new LongArrayFIFOQueue();
        List<BlockPos> места = new ArrayList<>();
        List<BlockPos> проходы = new ArrayList<>();
        MutableBlockPos голова = new MutableBlockPos();

        for (int y = зона.низ(); y <= верхНог; y++) {
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    if (внутри(зона, x + 0.5, z + 0.5)) {
                        long к = BlockPos.asLong(x, y, z);
                        смотрели.add(к);
                        очередь.enqueue(к);
                    }
                }
            }
        }

        while (!очередь.isEmpty() && смотрели.size() < 16384) {
            long к = очередь.dequeueLong();
            int x = BlockPos.getX(к);
            int y = BlockPos.getY(к);
            int z = BlockPos.getZ(к);
            if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) != null) {
                голова.set(x, y + 1, z);
                if (форма(level, голова).isEmpty()) {
                    boolean подСводом = свод(level, голова);
                    int удары = окружена(level, зона, голова, ничьи, дырявая && подСводом ? 1 : 0);
                    if (удары >= 0 || подСводом) {
                        for (Direction вбок : Plane.HORIZONTAL) {
                            int nx = x + вбок.getStepX();
                            int nz = z + вбок.getStepZ();
                            if (рядом(зона, nx + 0.5, nz + 0.5, 5)) {
                                for (int ny = Math.max(зона.низ(), y - 1); ny <= Math.min(верхНог, y + 1); ny++) {
                                    long сосед = BlockPos.asLong(nx, ny, nz);
                                    if (смотрели.add(сосед)) {
                                        очередь.enqueue(сосед);
                                    }
                                }
                            }
                        }

                        BlockPos ноги = new BlockPos(x, y, z);
                        BlockState state = блок(level, ноги);
                        if (встать(level, ноги) && !Terrain.wet(state) && Terrain.standable(level, ноги, рост, state)) {
                            (удары < 0 ? проходы : места).add(ноги);
                        }
                    }
                }
            }
        }

        if (!места.isEmpty() && !проходы.isEmpty()) {
            int мx0 = Integer.MAX_VALUE;
            int мx1 = Integer.MIN_VALUE;
            int мy0 = Integer.MAX_VALUE;
            int мy1 = Integer.MIN_VALUE;
            int мz0 = Integer.MAX_VALUE;
            int мz1 = Integer.MIN_VALUE;

            for (BlockPos p : места) {
                мx0 = Math.min(мx0, p.getX());
                мx1 = Math.max(мx1, p.getX());
                мy0 = Math.min(мy0, p.getY());
                мy1 = Math.max(мy1, p.getY());
                мz0 = Math.min(мz0, p.getZ());
                мz1 = Math.max(мz1, p.getZ());
            }

            for (BlockPos p : проходы) {
                if (p.getX() >= мx0 && p.getX() <= мx1 && p.getY() >= мy0 && p.getY() <= мy1 && p.getZ() >= мz0 && p.getZ() <= мz1) {
                    места.add(p);
                }
            }

            return места;
        } else {
            return места;
        }
    }

    private static boolean выйти(ServerLevel level, Zones.Зона зона, BlockPos откуда, LongOpenHashSet обошли) {
        LongArrayList очередь = new LongArrayList();
        очередь.add(откуда.asLong());
        обошли.add(откуда.asLong());
        MutableBlockPos ноги = new MutableBlockPos();
        MutableBlockPos голова = new MutableBlockPos();
        int обойдено = 0;

        while (!очередь.isEmpty()) {
            if (++обойдено > 4096) {
                return true;
            }

            long к = очередь.removeLong(очередь.size() - 1);
            int x = BlockPos.getX(к);
            int y = BlockPos.getY(к);
            int z = BlockPos.getZ(к);

            for (Direction сторона : Plane.HORIZONTAL) {
                int nx = x + сторона.getStepX();
                int nz = z + сторона.getStepZ();
                boolean снаружи = !рядом(зона, nx + 0.5, nz + 0.5, 3);

                for (int dy = -1; dy <= 1; dy++) {
                    int ny = y + dy;
                    ноги.set(nx, ny, nz);
                    голова.set(nx, ny + 1, nz);
                    if (снаружи) {
                        if (пройти(level, ноги, голова)) {
                            return true;
                        }
                    } else {
                        long с = ноги.asLong();
                        if (ny >= зона.низ() - 1 - 3 && ny <= зона.верх() && !обошли.contains(с) && пройти(level, ноги, голова)) {
                            обошли.add(с);
                            очередь.add(с);
                        }
                    }
                }

                ноги.set(nx, y, nz);
                голова.set(nx, y + 1, nz);
                if (форма(level, ноги).isEmpty() && форма(level, голова).isEmpty()) {
                    for (int k = 2; k <= 3; k++) {
                        int ny = y - k;
                        ноги.set(nx, ny, nz);
                        голова.set(nx, ny + 1, nz);
                        if (!форма(level, голова).isEmpty()) {
                            break;
                        }

                        if (пройти(level, ноги, голова)) {
                            if (снаружи) {
                                return true;
                            }

                            long с = ноги.asLong();
                            if (ny >= зона.низ() - 1 - 3 && обошли.add(с)) {
                                очередь.add(с);
                            }
                            break;
                        }
                    }
                }
            }
        }

        return false;
    }

    private static boolean пройти(ServerLevel level, BlockPos ноги, BlockPos голова) {
        Block н = блок(level, ноги).getBlock();
        Block г = блок(level, голова).getBlock();
        boolean головаДа = г instanceof DoorBlock || форма(level, голова).isEmpty();
        if (!(н instanceof DoorBlock) && !(н instanceof FenceGateBlock)) {
            VoxelShape низ = форма(level, ноги);
            return !низ.isEmpty() ? низ.max(Axis.Y) <= 0.5 && головаДа : !форма(level, ноги.below()).isEmpty() && головаДа;
        } else {
            return головаДа;
        }
    }

    private static boolean встать(ServerLevel level, BlockPos ноги) {
        VoxelShape низ = форма(level, ноги);
        return низ.isEmpty() || низ.max(Axis.Y) <= 0.5;
    }

    private static int окружена(ServerLevel level, Zones.Зона зона, BlockPos клетка, LongOpenHashSet клетки, int допуск) {
        int природных = 0;
        int чужих = 0;
        int мимо = 0;

        for (Direction сторона : Plane.HORIZONTAL) {
            MutableBlockPos луч = клетка.mutable();
            boolean упёрся = false;

            for (int шаг = 0; шаг < 256; шаг++) {
                луч.move(сторона);
                if (!рядом(зона, луч.getX() + 0.5, луч.getZ() + 0.5, 5)) {
                    break;
                }

                if (твёрдое(level, луч)) {
                    упёрся = true;
                    if (!клетки.contains(луч.asLong())) {
                        природных++;
                        if (!природа(блок(level, луч))) {
                            чужих++;
                        }
                    }
                    break;
                }
            }

            if (!упёрся) {
                if (++мимо > допуск) {
                    return -1;
                }
            }
        }

        return природных + 8 * чужих;
    }

    public static boolean природа(BlockState state) {
        return state.is(BlockTags.BASE_STONE_OVERWORLD)
            || state.is(BlockTags.BASE_STONE_NETHER)
            || state.is(BlockTags.MINEABLE_WITH_SHOVEL)
            || state.is(BlockTags.COAL_ORES)
            || state.is(BlockTags.IRON_ORES)
            || state.is(BlockTags.COPPER_ORES)
            || state.is(BlockTags.GOLD_ORES)
            || state.is(BlockTags.REDSTONE_ORES)
            || state.is(BlockTags.LAPIS_ORES)
            || state.is(BlockTags.DIAMOND_ORES)
            || state.is(BlockTags.EMERALD_ORES)
            || state.is(Blocks.SANDSTONE)
            || state.is(Blocks.RED_SANDSTONE)
            || state.is(Blocks.OBSIDIAN)
            || state.is(Blocks.BEDROCK)
            || state.is(Blocks.CALCITE)
            || state.is(Blocks.DRIPSTONE_BLOCK)
            || state.is(Blocks.AMETHYST_BLOCK)
            || state.is(Blocks.MOSS_BLOCK)
            || state.is(Blocks.ICE)
            || state.is(Blocks.PACKED_ICE)
            || state.is(Blocks.BLUE_ICE);
    }

    private static boolean крыша(ServerLevel level, Zones.Зона зона, BlockPos голова, LongOpenHashSet клетки) {
        MutableBlockPos луч = голова.mutable();
        int доСвода = голова.getY() + 3;

        for (int y = голова.getY() + 1; y <= Math.max(зона.верх(), доСвода); y++) {
            луч.setY(y);
            if (твёрдое(level, луч) && (y <= зона.верх() || !клетки.contains(луч.asLong()) && y <= доСвода)) {
                return true;
            }
        }

        return false;
    }

    static boolean рядом(Zones.Зона зона, double px, double pz, int радиус) {
        if (внутри(зона, px, pz)) {
            return true;
        }

        double[] x = зона.x();
        double[] z = зона.z();
        int n = x.length;
        double ближе = Double.MAX_VALUE;

        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double dx = x[j] - x[i];
            double dz = z[j] - z[i];
            double длина = dx * dx + dz * dz;
            double t = длина == 0.0 ? 0.0 : Math.max(0.0, Math.min(1.0, ((px - x[i]) * dx + (pz - z[i]) * dz) / длина));
            double qx = x[i] + t * dx - px;
            double qz = z[i] + t * dz - pz;
            ближе = Math.min(ближе, qx * qx + qz * qz);
        }

        return ближе <= радиус * радиус;
    }

    private static BlockState блок(ServerLevel level, BlockPos pos) {
        LevelChunk кусок = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        return кусок == null ? Blocks.AIR.defaultBlockState() : кусок.getBlockState(pos);
    }

    private static VoxelShape форма(ServerLevel level, BlockPos pos) {
        return блок(level, pos).getCollisionShape(level, pos);
    }

    private static boolean твёрдое(ServerLevel level, BlockPos pos) {
        return !форма(level, pos).isEmpty();
    }

    private static boolean свод(ServerLevel level, BlockPos голова) {
        MutableBlockPos луч = голова.mutable();

        for (int i = 1; i <= 3; i++) {
            луч.setY(голова.getY() + i);
            if (твёрдое(level, луч)) {
                return true;
            }
        }

        return false;
    }

    static boolean печь(BlockState state) {
        return state.getBlock() instanceof AbstractFurnaceBlock;
    }

    static boolean рабочий(BlockState state) {
        return state.is(Blocks.CRAFTING_TABLE)
            || state.getBlock() instanceof AbstractFurnaceBlock
            || state.is(Blocks.ANVIL)
            || state.is(Blocks.CHIPPED_ANVIL)
            || state.is(Blocks.DAMAGED_ANVIL)
            || state.is(Blocks.SMITHING_TABLE)
            || state.is(Blocks.STONECUTTER)
            || state.is(Blocks.LOOM)
            || state.is(Blocks.CARTOGRAPHY_TABLE)
            || state.is(Blocks.FLETCHING_TABLE)
            || state.is(Blocks.BREWING_STAND)
            || state.is(Blocks.ENCHANTING_TABLE)
            || state.is(Blocks.GRINDSTONE);
    }

    public static boolean внутри(Zones.Зона зона, double px, double pz) {
        double[] x = зона.x();
        double[] z = зона.z();
        int n = x.length;

        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            if ((x[j] - x[i]) * (pz - z[i]) - (z[j] - z[i]) * (px - x[i]) < -1.0E-9) {
                return false;
            }
        }

        return true;
    }

    private static double мин(double[] a) {
        double m = Double.MAX_VALUE;

        for (double v : a) {
            m = Math.min(m, v);
        }

        return m;
    }

    private static double макс(double[] a) {
        double m = -Double.MAX_VALUE;

        for (double v : a) {
            m = Math.max(m, v);
        }

        return m;
    }

    public enum Материал {
        ПОДРУЧНОЕ("подручное", -0.74),
        КАМЕНЬ("камень", -0.08),
        ДЕРЕВО("дерево", 0.0),
        ОБРАБОТАННОЕ("обработанное", 0.53);

        public final String слово;
        public final double вес;

        Материал(String слово, double вес) {
            this.слово = слово;
            this.вес = вес;
        }
    }

    public record Оценка(Zones.Зона зона, HomeGuess.Признаки признаки, double вероятность) {
        public int улики() {
            return this.признаки.улики();
        }

        public HomeGuess.Ступень ступень() {
            return HomeGuess.ступень(this.вероятность);
        }

        public boolean дом() {
            return this.ступень() == HomeGuess.Ступень.ДОМ;
        }

        public boolean есть(HomeGuess.Улика у) {
            return this.признаки.есть(у);
        }

        public String словами() {
            return HomeGuess.словами(this.улики());
        }

        public String материалом() {
            return HomeGuess.материалом(this.признаки.доли());
        }
    }

    public record Признаки(int улики, float[] доли, int площадь, float природные, float обжито, float чужие) {
        public boolean есть(HomeGuess.Улика у) {
            return (this.улики & у.бит()) != 0;
        }

        public float доля(HomeGuess.Материал м) {
            return this.доли[м.ordinal()];
        }
    }

    public enum Ступень {
        ПОСТРОЙКА("просто постройка", 0.0),
        ВРЕМЯНКА("времянка", 0.2),
        ПОЧТИ_ДОМ("почти дом", 0.5),
        ДОМ("дом", 0.8);

        public final String слово;
        public final double от;

        Ступень(String слово, double от) {
            this.слово = слово;
            this.от = от;
        }
    }

    public enum Улика {
        СТЕНЫ("стены", 0.0),
        КОРОБКА("коробка", 0.69),
        КРЫША("крыша", 0.62),
        ДВЕРЬ("дверь", 0.45),
        ОКНА("окна", 0.52),
        КРОВАТЬ("кровать", 1.0),
        СУНДУКИ("сундуки", 0.79),
        ВЕЩИ("вещи в сундуках", 0.06),
        ВЕРСТАК("верстак", 0.515),
        ПЕЧЬ("печь", 0.515),
        СВЕТ("свет", 0.26),
        ДЕКОР("декор", 0.72),
        ТЕСНО("тесно", -0.31),
        ЗАМУРОВАНО("замуровано", -0.83),
        НОЧУЕТ("ночует тут", 1.5);

        public final String слово;
        public final double вес;

        Улика(String слово, double вес) {
            this.слово = слово;
            this.вес = вес;
        }

        public int бит() {
            return 1 << this.ordinal();
        }
    }
}
