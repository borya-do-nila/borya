package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

public final class Breach {
    static final double РОСТ = 1.95;
    static final double ШИРИНА = 0.6;
    static final double ШАГ = 0.6;
    static final double ПРЫЖОК = 1.125;
    static final int УЛИЦА = 8;
    static final int КЛЕТОК = 20000;

    private Breach() {
    }

    public static Breach.Итог найти(ServerLevel мир, BlockPos боря, Set<BlockPos> дом, List<BlockPos> злые, int падение, Set<BlockPos> мимо) {
        if (дом.isEmpty()) {
            return new Breach.Итог(Breach.Вид.ЗАКРЫТО, null, null, 0);
        }

        int x0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int y0 = Integer.MAX_VALUE;
        int y1 = Integer.MIN_VALUE;
        int z0 = Integer.MAX_VALUE;
        int z1 = Integer.MIN_VALUE;

        for (BlockPos п : дом) {
            x0 = Math.min(x0, п.getX());
            x1 = Math.max(x1, п.getX());
            y0 = Math.min(y0, п.getY());
            y1 = Math.max(y1, п.getY());
            z0 = Math.min(z0, п.getZ());
            z1 = Math.max(z1, п.getZ());
        }

        int[] пределы = new int[]{x0 - 8, x1 + 8, y0 - 8, y1 + 8, z0 - 8, z1 + 8};
        Long2IntOpenHashMap цена = new Long2IntOpenHashMap();
        цена.defaultReturnValue(Integer.MAX_VALUE);
        Long2LongOpenHashMap откуда = new Long2LongOpenHashMap();
        Long2DoubleOpenHashMap ноги = new Long2DoubleOpenHashMap();
        LongOpenHashSet готово = new LongOpenHashSet();
        LongArrayFIFOQueue очередь = new LongArrayFIFOQueue();
        long старт = боря.asLong();
        цена.put(старт, 0);
        ноги.put(старт, Terrain.footHeight(мир, боря));
        очередь.enqueue(старт);

        while (!очередь.isEmpty()) {
            long к = очередь.dequeueLong();
            if (готово.add(к)) {
                BlockPos сюда = BlockPos.of(к);
                int ц = цена.get(к);
                if (готово.size() > 20000 || улица(мир, сюда, пределы, злые)) {
                    return итог(мир, к, ц, откуда, дом, готово.size(), цена);
                }

                double ногиСюда = ноги.get(к);

                for (Direction ход : Plane.HORIZONTAL) {
                    if (!дверьМешает(мир, сюда, ход, true)) {
                        BlockPos колонна = сюда.relative(ход.getOpposite());

                        for (int dy = -1; dy <= падение + 1 && (dy < 2 || Terrain.clearBand(мир, сюда, ногиСюда, сюда.getY() + dy + 1.95)); dy++) {
                            BlockPos оттуда = колонна.above(dy);
                            long о = оттуда.asLong();
                            if (!готово.contains(о) && !мимо.contains(оттуда)) {
                                double ногиОттуда;
                                if (ноги.containsKey(о)) {
                                    ногиОттуда = ноги.get(о);
                                } else {
                                    ногиОттуда = ноги(мир, оттуда);
                                    ноги.put(о, ногиОттуда);
                                }

                                if (!Double.isNaN(ногиОттуда)) {
                                    double h = ногиСюда - ногиОттуда;
                                    if (!(h > 1.125)
                                        && (!(h > 0.6) || Terrain.clearBand(мир, оттуда, ногиОттуда, ногиСюда + 1.95))
                                        && !(-h > падение)
                                        && (!(-h > 0.6) || Terrain.clearBand(мир, сюда, ногиСюда, ногиОттуда + 1.95))
                                        && !дверьМешает(мир, оттуда, ход, false)) {
                                        int новая = ц + (дверьДома(мир, оттуда, дом) ? 1 : 0);
                                        if (новая < цена.get(о)) {
                                            цена.put(о, новая);
                                            откуда.put(о, к);
                                            if (новая == ц) {
                                                очередь.enqueueFirst(о);
                                            } else {
                                                очередь.enqueue(о);
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        return new Breach.Итог(Breach.Вид.ЗАКРЫТО, null, null, готово.size());
    }

    private static Breach.Итог итог(ServerLevel мир, long конец, int цена, Long2LongOpenHashMap откуда, Set<BlockPos> дом, int клеток, Long2IntOpenHashMap цены) {
        if (цена == 0) {
            return new Breach.Итог(Breach.Вид.ДЫРЯВЫЙ, null, null, клеток);
        }

        long к = конец;

        while (откуда.containsKey(к)) {
            BlockPos где = BlockPos.of(к);
            BlockPos изнутри = дверьДома(мир, где, дом) ? изнутри(мир, где, дом, цены) : null;
            if (изнутри != null) {
                return new Breach.Итог(Breach.Вид.ДВЕРЬ, где, изнутри, клеток);
            }

            к = откуда.get(к);
        }

        return new Breach.Итог(Breach.Вид.ДЫРЯВЫЙ, null, null, клеток);
    }

    private static BlockPos изнутри(ServerLevel мир, BlockPos дверь, Set<BlockPos> дом, Long2IntOpenHashMap цены) {
        Direction вдоль = мир.getBlockState(дверь).getValue(DoorBlock.FACING);
        int своя = цены.get(дверь.asLong());
        BlockPos лучшая = null;
        int дешевле = своя;

        for (BlockPos рядом : new BlockPos[]{дверь.relative(вдоль), дверь.relative(вдоль.getOpposite())}) {
            int ц = цены.get(рядом.asLong());
            if (дом.contains(рядом) && ц < дешевле) {
                дешевле = ц;
                лучшая = рядом;
            }
        }

        return лучшая;
    }

    private static boolean улица(ServerLevel мир, BlockPos где, int[] пределы, List<BlockPos> злые) {
        int x = где.getX();
        int y = где.getY();
        int z = где.getZ();
        if (x >= пределы[0] && x <= пределы[1] && y >= пределы[2] && y <= пределы[3] && z >= пределы[4] && z <= пределы[5]) {
            for (BlockPos з : злые) {
                if (Math.abs(x - з.getX()) <= 1 && Math.abs(z - з.getZ()) <= 1 && Math.abs(y - з.getY()) <= 2) {
                    return true;
                }
            }

            for (Direction к : Plane.HORIZONTAL) {
                if (мир.getChunkSource().getChunkNow(x + к.getStepX() >> 4, z + к.getStepZ() >> 4) == null) {
                    return true;
                }
            }

            return false;
        } else {
            return true;
        }
    }

    private static double ноги(ServerLevel мир, BlockPos где) {
        BlockState s = мир.getBlockState(где);
        if (!закрытаяКалитка(s)
            && !закрытаяКалитка(мир.getBlockState(где.above()))
            && (!(s.getBlock() instanceof DoorBlock) || s.getValue(DoorBlock.HALF) != DoubleBlockHalf.UPPER)
            && !(мир.getBlockState(где.below()).getBlock() instanceof DoorBlock)) {
            boolean можно = Terrain.wet(s)
                ? !Terrain.wet(мир, где.above()) && Terrain.fits(мир, где, 1.95, s)
                : Terrain.fits(мир, где, 1.95, s) && Terrain.supported(мир, где, s);
            return можно ? Terrain.footHeight(мир, где, s) : Double.NaN;
        } else {
            return Double.NaN;
        }
    }

    private static boolean закрытаяКалитка(BlockState s) {
        return s.getBlock() instanceof FenceGateBlock && !s.getValue(FenceGateBlock.OPEN);
    }

    private static boolean дверьМешает(ServerLevel мир, BlockPos клетка, Direction ход, boolean входит) {
        return Terrain.doorBars(мир, клетка, ход, входит, 0.6) || Terrain.doorBars(мир, клетка.above(), ход, входит, 0.6);
    }

    static boolean дверьДома(ServerLevel мир, BlockPos где, Set<BlockPos> дом) {
        BlockState s = мир.getBlockState(где);
        if (Terrain.openableDoor(s) && s.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER && s.getValue(DoorBlock.OPEN)) {
            Direction вдоль = s.getValue(DoorBlock.FACING);
            return дом.contains(где.relative(вдоль)) || дом.contains(где.relative(вдоль.getOpposite()));
        } else {
            return false;
        }
    }

    public enum Вид {
        ЗАКРЫТО,
        ДЫРЯВЫЙ,
        ДВЕРЬ;
    }

    public record Итог(Breach.Вид вид, BlockPos дверь, BlockPos изнутри, int клеток) {
    }
}
