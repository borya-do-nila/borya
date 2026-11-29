package net.donila.friend.debug;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class CavePlots {
    public static final int РЯД = 6;
    private static final int X0 = 4;
    private static final int X1 = 16;
    private static final int Z0 = 1;
    private static final int СКЛОН = 11;
    private static final int ВЫСОТА = 6;
    private static final int ВХОД = 10;
    private static final CavePlots.Вид[] ЯКОРЯ = new CavePlots.Вид[]{
        CavePlots.Вид.НОРА_ДВЕРЬ, CavePlots.Вид.НОРА_ПРОЁМ, CavePlots.Вид.ОТКРЫТАЯ, CavePlots.Вид.ШАХТА, CavePlots.Вид.ЗАМУРОВАНА, CavePlots.Вид.ПОЛУ_ВРЫТЫЙ
    };
    private static final Object[][] ОСТАЛЬНЫЕ = new Object[][]{
        {CavePlots.Вид.НОРА_ДВЕРЬ, 7},
        {CavePlots.Вид.НОРА_ПРОЁМ, 5},
        {CavePlots.Вид.НОРА_СТЕНА, 4},
        {CavePlots.Вид.ПОЛУ_ВРЫТЫЙ, 3},
        {CavePlots.Вид.ОТКРЫТАЯ, 3},
        {CavePlots.Вид.ШАХТА, 2},
        {CavePlots.Вид.КАРМАН, 3},
        {CavePlots.Вид.ЗАМУРОВАНА, 1},
        {CavePlots.Вид.ЛЮК, 2}
    };

    private CavePlots() {
    }

    public static CavePlots.Вид вид(long зерно, int номер) {
        if (номер <= ЯКОРЯ.length) {
            return ЯКОРЯ[номер - 1];
        }

        List<CavePlots.Вид> все = new ArrayList<>();

        for (Object[] сколько : ОСТАЛЬНЫЕ) {
            for (int i = 0; i < (Integer)сколько[1]; i++) {
                все.add((CavePlots.Вид)сколько[0]);
            }
        }

        Collections.shuffle(все, new Random(зерно * 7919L + 17L));
        return все.get((номер - ЯКОРЯ.length - 1) % все.size());
    }

    public static HomePlots.Участок построить(ServerLevel мир, BlockPos угол, int номер, long зерно) {
        Random r = new Random(зерно * 1000033L + номер * 31L);
        CavePlots.Вид вид = вид(зерно, номер);
        HomePlots.Стройка с = new HomePlots.Стройка(мир, угол);
        HomePlots.Проект п = обстановка(r, номер);
        boolean земля = r.nextDouble() < 0.25;
        холм(мир, угол, земля ? Blocks.DIRT : Blocks.STONE);
        String порода = земля ? "в земле" : "в камне";

        String что = switch (вид) {
            case НОРА_ДВЕРЬ, НОРА_ПРОЁМ, НОРА_СТЕНА, ЗАМУРОВАНА, ЛЮК, КАРМАН -> нора(мир, с, п, r, вид, порода);
            case ОТКРЫТАЯ -> открытая(мир, с, п, порода);
            case ШАХТА -> шахта(мир, с, п, порода);
            case ПОЛУ_ВРЫТЫЙ -> полуврытый(мир, с, п, r, порода);
        };
        HomePlots.сомкнуть(мир, с.свои);

        for (BlockPos p : с.свои) {
            if (мир.getBlockState(p).isAir()) {
                с.неВстало++;
            }
        }

        String обстановка = String.join(", ", с.обстановка);
        return new HomePlots.Участок(номер, с.свои.size(), с.неВстало, что + (обстановка.isEmpty() ? "" : "; " + обстановка));
    }

    private static HomePlots.Проект обстановка(Random r, int номер) {
        HomePlots.Проект п = new HomePlots.Проект();
        п.цвет = r.nextInt(6);
        п.фонарь = r.nextBoolean();
        switch (номер) {
            case 1:
                п.кровать = true;
                п.сундук = 1;
                п.свет = true;
                break;
            case 2:
            case 5:
                п.кровать = true;
                break;
            case 3:
                п.кровать = true;
                п.сундук = 1;
                break;
            case 4:
                п.сундук = 1;
                break;
            case 6:
                п.кровать = true;
                п.сундук = 1;
                п.верстак = true;
                break;
            default:
                п.кровать = r.nextDouble() < 0.6;
                double сн = r.nextDouble();
                п.сундук = сн < 0.35 ? -1 : (сн < 0.55 ? 0 : 1);
                п.верстак = r.nextDouble() < 0.35;
                п.печь = r.nextDouble() < 0.3;
                п.свет = r.nextDouble() < 0.65;
                п.ковры = r.nextDouble() < 0.25;
                п.горшки = r.nextDouble() < 0.15;
                п.полки = r.nextDouble() < 0.1;
                п.свечи = r.nextDouble() < 0.1;
                п.пол = r.nextDouble() < 0.2 ? Blocks.OAK_PLANKS : null;
        }

        return п;
    }

    private static void холм(ServerLevel мир, BlockPos угол, Block порода) {
        for (int x = 4; x <= 16; x++) {
            for (int z = 1; z <= 11; z++) {
                for (int y = 0; y < 6; y++) {
                    природа(мир, угол, x, y, z, y == 5 ? Blocks.GRASS_BLOCK : порода);
                }
            }
        }
    }

    private static String нора(ServerLevel мир, HomePlots.Стройка с, HomePlots.Проект п, Random r, CavePlots.Вид вид, String порода) {
        int ш = вид == CavePlots.Вид.КАРМАН ? 2 : (вид != CavePlots.Вид.НОРА_СТЕНА && !r.nextBoolean() ? 3 : 5);
        int г = вид == CavePlots.Вид.КАРМАН ? 2 : (r.nextBoolean() ? 3 : 2);
        int в = вид == CavePlots.Вид.КАРМАН ? 2 : (r.nextBoolean() ? 3 : 2);
        int x0 = 10 - ш / 2;
        int x1 = x0 + ш - 1;
        int z1 = 10;
        int z0 = z1 - г + 1;
        вырыть(мир, с.угол, x0, x1, 0, в - 1, z0, z1);
        if (п.пол != null) {
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    с.блок(x, -1, z, п.пол.defaultBlockState());
                }
            }
        }
        String var15 = switch (вид) {
            case НОРА_ДВЕРЬ -> {
                вырыть(мир, с.угол, 10, 10, 0, 1, 11, 11);
                HomePlots.дверь(с, 10, 11, Blocks.OAK_DOOR);
                yield "дверь";
            }
            default -> {
                вырыть(мир, с.угол, 10, 10, 0, 1, 11, 11);
                yield "проём";
            }
            case НОРА_СТЕНА -> {
                вырыть(мир, с.угол, 9, 11, 0, 1, 11, 11);

                for (int y = 0; y <= 1; y++) {
                    с.блок(9, y, 11, Blocks.OAK_PLANKS.defaultBlockState());
                    с.блок(11, y, 11, Blocks.OAK_PLANKS.defaultBlockState());
                }

                HomePlots.дверь(с, 10, 11, Blocks.OAK_DOOR);
                yield "стена из досок с дверью";
            }
            case ЗАМУРОВАНА -> {
                вырыть(мир, с.угол, 10, 10, 0, 1, 11, 11);
                с.блок(10, 0, 11, Blocks.COBBLESTONE.defaultBlockState());
                с.блок(10, 1, 11, Blocks.COBBLESTONE.defaultBlockState());
                yield "заложен булыжником";
            }
            case ЛЮК -> {
                вырыть(мир, с.угол, x0, x0, в, 4, z0, z0);

                for (int y = 0; y <= 4; y++) {
                    с.блок(x0, y, z0, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
                }

                с.блок(x0, 5, z0, Blocks.OAK_TRAPDOOR.defaultBlockState());
                с.занять(x0, z0);
                yield "люк сверху";
            }
        };
        if (вид != CavePlots.Вид.ЗАМУРОВАНА && вид != CavePlots.Вид.ЛЮК) {
            с.проход(10, z1);
        }

        HomePlots.обставить(с, п, x0, z0, x1, z1);
        return String.format(
            Locale.ROOT,
            "%s %s %d×%d×%d; вход: %s%s",
            вид == CavePlots.Вид.КАРМАН ? "карман" : "нора",
            порода,
            ш,
            г,
            в,
            var15,
            п.пол == null ? "" : "; пол " + HomePlots.имя(п.пол)
        );
    }

    private static String открытая(ServerLevel мир, HomePlots.Стройка с, HomePlots.Проект п, String порода) {
        вырыть(мир, с.угол, 5, 15, 0, 2, 4, 10);
        вырыть(мир, с.угол, 5, 15, 0, 2, 11, 11);
        HomePlots.обставить(с, п, 9, 6, 11, 8);
        return "большая пещера " + порода + " 11×7×3, открыта на юг во всю ширину";
    }

    private static String шахта(ServerLevel мир, HomePlots.Стройка с, HomePlots.Проект п, String порода) {
        вырыть(мир, с.угол, 10, 10, 0, 1, 2, 11);

        for (int z = 3; z <= 9; z += 3) {
            с.блок(10, 1, z, Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.EAST));
        }

        if (п.сундук >= 0) {
            HomePlots.сундук(с, 10, 2, п.сундук > 0);
        }

        return "шахта " + порода + ": ход 1×2 длиной 10, факелы на стене";
    }

    private static String полуврытый(ServerLevel мир, HomePlots.Стройка с, HomePlots.Проект п, Random r, String порода) {
        int x0 = 7;
        int x1 = 13;
        вырыть(мир, с.угол, x0, x1, 0, 2, 9, 11);

        for (int y = 0; y <= 2; y++) {
            for (int z = 11; z <= 14; z++) {
                с.блок(x0 - 1, y, z, Blocks.OAK_PLANKS.defaultBlockState());
                с.блок(x1 + 1, y, z, Blocks.OAK_PLANKS.defaultBlockState());
            }

            for (int x = x0; x <= x1; x++) {
                if (x != 10 || y > 1) {
                    с.блок(x, y, 14, Blocks.OAK_PLANKS.defaultBlockState());
                }
            }
        }

        HomePlots.дверь(с, 10, 14, Blocks.OAK_DOOR);

        for (int x = x0 - 1; x <= x1 + 1; x++) {
            for (int z = 11; z <= 14; z++) {
                с.блок(x, 3, z, Blocks.OAK_PLANKS.defaultBlockState());
            }
        }

        с.проход(10, 13);
        HomePlots.обставить(с, п, x0, 9, x1, 13);
        return "дом наполовину " + порода + ": сзади вырыто, спереди доски, дверь";
    }

    private static void природа(ServerLevel мир, BlockPos угол, int x, int y, int z, Block б) {
        BlockState state = б.defaultBlockState();
        мир.setBlock(угол.offset(x, y, z), state, 18);
    }

    private static void вырыть(ServerLevel мир, BlockPos угол, int x0, int x1, int y0, int y1, int z0, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    мир.setBlock(угол.offset(x, y, z), Blocks.AIR.defaultBlockState(), 18);
                }
            }
        }
    }

    public enum Вид {
        НОРА_ДВЕРЬ,
        НОРА_ПРОЁМ,
        НОРА_СТЕНА,
        ЗАМУРОВАНА,
        ЛЮК,
        КАРМАН,
        ОТКРЫТАЯ,
        ШАХТА,
        ПОЛУ_ВРЫТЫЙ;
    }
}
