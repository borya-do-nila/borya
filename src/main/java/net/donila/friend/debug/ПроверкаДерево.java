package net.donila.friend.debug;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.task.Wood;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelPick;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;

final class ПроверкаДерево {
    static final BlockPos ДОМ = new BlockPos(4505, 0, -3052);
    static final int R = 3;
    static final int[][] РОЩА = new int[][]{
        {4478, -3058}, {4484, -3058}, {4490, -3058}, {4478, -3052}, {4484, -3052}, {4490, -3052}, {4478, -3046}, {4484, -3046}, {4490, -3046}
    };
    static final int У_РОЩИ_X = 4497;
    static final int У_РОЩИ_Z = -3052;
    static final int ПОЛЕ_X = 4498;
    static final int ПОЛЕ_Z = -3041;
    static final int ТОПОР_X = 4491;
    static final int ТОПОР_Z = -3010;
    private static final String[][] НАВЫКИ = new String[][]{{"borya", "добыча"}, {"borya", "и1"}, {"fight", "м1"}, {"mine", "к1"}};
    private static final String[][] ВЫШЕ = new String[][]{
        {"borya", "и2"},
        {"borya", "и3"},
        {"borya", "и4"},
        {"borya", "и5"},
        {"fight", "м2"},
        {"fight", "м3"},
        {"fight", "м4"},
        {"fight", "м5"},
        {"mine", "к2"},
        {"mine", "к3"},
        {"mine", "к4"},
        {"mine", "к5"}
    };
    static final List<Проверка.Пункт> ПУНКТЫ = List.of(
        new Проверка.Пункт(
            "Добыча: дома из сундука",
            "Ты в домике у входа. Боря спросит, где поставить верстак: нажми R и наведи на «Иди за мной». Потом «Ставь где хочешь» и снова R.",
            "На вопросе «Иди за мной» и просьбы в «Попросить…» серые: «Сначала ответь Боре». «Сейчас покажу» и «Ставь где хочешь» обычные. Ответил: кнопки сразу снова обычные, хоть он ещё глядит на тебя.",
            с -> дома(основа(с, true, 0), 8, true)
        ),
        new Проверка.Пункт(
            "Добыча: верстак, «Сейчас покажу»",
            "Ты в домике у входа. Боря спросит, где поставить верстак: R, «Сейчас покажу», снова R. Потом щёлкни правой по полу у стены напротив входа и снова R.",
            "Сразу после «Сейчас покажу» «Иди за мной» и просьбы в «Попросить…» серые: «Сначала покажи место». Щёлкнул: верстак встаёт там, кнопки снова обычные.",
            с -> дома(основа(с, true, 0), 8, true)
        ),
        new Проверка.Пункт(
            "Добыча: топор в лесу",
            "Сцена сама попросила «Добудь дерева». У Бори нет топора. Стой и смотри.",
            "Топор не просит. Рубит руками 3 бревна, ставит рядом верстак, говорит про топор, стучит, топор в лапе, верстак забирает. Дальше рубит топором и несёт тебе 16 брёвен.",
            с -> уРощи(основа(с, true, 2), безТопора())
        ),
        new Проверка.Пункт(
            "Добыча: «Руби руками»",
            "Сцена сама попросила «Добудь дерева». Боря попросит топор: R, «Руби руками».",
            "Отвечает по-новому, что сделает топор сам. Рубит руками 3 бревна, делает топор у верстака, верстак забирает, рубит топором.",
            с -> уРощи(основа(с, true, 1), безТопора())
        ),
        new Проверка.Пункт(
            "Добыча: без навыка просит топор",
            "Навыка «Добыча» нет. Сцена сама попросила «Добудь дерева». Боря попросит топор: R, «Руби руками».",
            "Как раньше: старая фраза «руками так руками», рубит руками, верстак не ставит, топор не делает.",
            с -> уРощи(основа(с, false, 0), безТопора())
        ),
        new Проверка.Пункт(
            "Добыча: поход за деревом себе",
            "Ты у домика, у западного окна. Открой H. Когда вернётся и спросит про верстак: R, «Ставь где хочешь».",
            "Через секунду-две бежит к роще и уже на бегу говорит, что сходит за деревом: не встаёт, к тебе не оборачивается. В H «Рубит себе дерево». В роще делает топор, рубит, несёт домой и там делает остальное.",
            с -> дома(основа(с, true, 0), 0, false)
        ),
        new Проверка.Пункт(
            "Добыча: ты кинул дерево",
            "Ты в домике у входа, в руке 20 брёвен. Как только Боря скажет, что идёт за деревом, кинь ему все брёвна (Ctrl+Q).",
            "Поднимает, говорит спасибо и в рощу не идёт: делает вещи дома из твоих брёвен. «Сделал …» говорит про ту вещь, что держит в лапе, и держит её, пока не договорит.",
            с -> дома(основа(с, true, 0), 0, true).через(1, б -> с.ты.getInventory().setItem(с.ты.getInventory().selected, new ItemStack(Items.OAK_LOG, 20)))
        ),
        new Проверка.Пункт(
            "Добыча: после твоих рубит себе",
            "У Бори деревянный топор, других вещей нет, дом рядом. Сцена сама попросила «Добудь дерева». Открой H.",
            "Рубит тебе 16 брёвен. Потом в H «Рубит себе дерево»: рубит ещё себе. Несёт тебе только твои, свои оставляет.",
            с -> {
                дома(основа(с, true, 0), 0, false);
                с.наМесте(new BlockPos(4497, земля(с.мир, 4497, -3052), -3052), 90.0F);
                BlockPos кровать = new BlockPos(ДОМ.getX() - 2, рельеф(с.мир, ДОМ.getX(), ДОМ.getZ()), ДОМ.getZ() - 2);
                с.потом(б -> {
                    мешок(б, вещь(Items.WOODEN_AXE));
                    поставить(б, 4495, -3051);
                    б.кровать().назначить(б, кровать);
                    попросить(с);
                });
            }
        ),
        new Проверка.Пункт(
            "Добыча: без дома, при тебе",
            "Дома нет. У Бори в инвентаре 8 брёвен, вещей нет. Стой рядом.",
            "Ставит верстак рядом с собой, делает вещи, верстак забирает с собой.",
            с -> {
                основа(с, true, 0);
                int y = земля(с.мир, 4498, -3041);
                с.наМесте(new BlockPos(4498, y, -3041), 90.0F);
                с.потом(б -> {
                    мешок(б, new ItemStack(Items.OAK_LOG, 8));
                    поставить(б, 4495, -3041);
                });
            }
        ),
        new Проверка.Пункт(
            "Добыча: рубил себе, ты «Добудь дерева»",
            "Открой H. Когда в H «Рубит себе дерево» и он срубит пару брёвен: R, «Попросить…», «Добудь дерева».",
            "Не говорит «я и так рублю». В H «Рубит дерево для тебя». Несёт тебе 16 брёвен, свои оставляет.",
            с -> дома(основа(с, true, 0), 0, false)
        ),
        new Проверка.Пункт(
            "Добыча: рубил себе, «Иди за мной»",
            "Открой H. Когда в H «Рубит себе дерево»: R, «Иди за мной», и отойди от рощи.",
            "Сразу бросает рубить и идёт за тобой. Брёвна, что успел, остаются у него.",
            с -> дома(основа(с, true, 0), 0, false)
        ),
        new Проверка.Пункт(
            "Добыча: без навыка дома",
            "Навыка «Добыча» нет. Ты в домике у входа, в сундуке 8 брёвен. Открой H и постой 20 секунд.",
            "В H в «Ему нужно» пять значков: меч, кирка, топор, лопата, мотыга. Сам ничего не делает: брёвна не берёт, верстак не ставит.",
            с -> дома(основа(с, false, 0), 8, true)
        ),
        new Проверка.Пункт(
            "Добыча: топор в поле, потом к роще",
            "Ты в поле, Боря перед тобой, за ним вдали роща. У него 3 бревна и нет инструментов. Стой и смотри.",
            "Ставит верстак, делает топор, показывает его в лапе. Потом бежит от тебя к роще: ты видишь его спину, он смотрит на дорогу. Лицом к тебе не бежит, голову назад не держит, на прыжках его не разворачивает.",
            с -> {
                дома(основа(с, true, 0), 0, false);
                с.наМесте(new BlockPos(4491, земля(с.мир, 4491, -3006), -3006), 180.0F);
                BlockPos кровать = new BlockPos(ДОМ.getX() - 2, рельеф(с.мир, ДОМ.getX(), ДОМ.getZ()), ДОМ.getZ() - 2);
                с.потом(б -> {
                    мешок(б, new ItemStack(Items.OAK_LOG, 3));
                    поставить(б, 4491, -3010);
                    б.кровать().назначить(б, кровать);
                });
            }
        ),
        new Проверка.Пункт(
            "Без кнопки: на бегу Борю к тебе не переносит",
            "Ровное поле, «Иди за мной» выключена, Боря у тебя за спиной и живёт сам. Беги прямо вперёд с прыжками 5 секунд и не оглядывайся. Потом остановись и оглянись.",
            "Боря далеко позади: там, где был, или бежит к тебе сам. За спиной у тебя он не появился. Раньше за эти секунды его уже перенесло бы к тебе, в 10–15 блоков за спину.",
            с -> {
                int x = 4712;
                int z = -3169;
                с.мир.getChunk(x >> 4, z >> 4);
                ПроверкаКирки.безСледовНаПолосе(с.мир);
                навыки(с.мир, false);
                с.наМесте(new BlockPos(x, земля(с.мир, x, z), z), -90.0F).потом(б -> {
                    мешок(б);
                    б.teleportTo(x - 2.5, земля(с.мир, x - 3, z), z + 0.5);
                });
            }
        )
    );

    private ПроверкаДерево() {
    }

    static void безСледов(ServerLevel мир) {
        Path файл = файлНавыков(мир);
        if (Files.exists(файл)) {
            try {
                for (String строка : Files.readAllLines(файл)) {
                    String[] вк = строка.strip().split(" ");
                    if (вк.length == 3 && "+".equals(вк[0])) {
                        if (!OpenSkills.открыт(вк[1], вк[2])) {
                            OpenSkills.переключить(вк[1], вк[2]);
                        }
                    } else if (вк.length == 2 && OpenSkills.открыт(вк[0], вк[1])) {
                        OpenSkills.переключить(вк[0], вк[1]);
                    }
                }

                Files.delete(файл);
            } catch (IOException e) {
                McFriend.LOGGER.warn("ПРОВЕРКА | дерево: навыки не вернул", e);
            }
        }

        Wood.кубикСтенда = 0;

        for (int кx = 279; кx <= 282; кx++) {
            for (int кz = -192; кz <= -188; кz++) {
                мир.getChunk(кx, кz);
            }
        }

        int y = рельеф(мир, ДОМ.getX(), ДОМ.getZ());

        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 5; dz++) {
                BlockPos пол = new BlockPos(ДОМ.getX() + dx, y - 1, ДОМ.getZ() + dz);
                if (мир.getBlockState(пол).is(Blocks.COBBLESTONE)) {
                    мир.setBlock(пол, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                }

                for (int h = 0; h <= 5; h++) {
                    BlockPos где = пол.above(h + 1);
                    BlockState б = мир.getBlockState(где);
                    if (б.is(Blocks.OAK_PLANKS)
                        || б.is(Blocks.GLASS)
                        || б.is(Blocks.OAK_DOOR)
                        || б.is(Blocks.CHEST)
                        || б.is(Blocks.CRAFTING_TABLE)
                        || б.is(BlockTags.BEDS)) {
                        мир.setBlock(где, Blocks.AIR.defaultBlockState(), 18);
                    }
                }
            }
        }

        for (BlockPos p : BlockPos.betweenClosed(4470, y - 4, -3064, 4512, y + 10, -3036)) {
            if (мир.getBlockState(p).is(Blocks.CRAFTING_TABLE)) {
                мир.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
        }

        for (ItemEntity e : мир.getEntitiesOfClass(ItemEntity.class, new AABB(4466.0, y - 8, -3068.0, 4516.0, y + 20, -3032.0))) {
            e.discard();
        }

        int yПоля = рельеф(мир, 4491, -3010);

        for (BlockPos p : BlockPos.betweenClosed(4483, yПоля - 4, -3018, 4499, yПоля + 10, -3002)) {
            if (мир.getBlockState(p).is(Blocks.CRAFTING_TABLE)) {
                мир.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
        }

        for (ItemEntity e : мир.getEntitiesOfClass(ItemEntity.class, new AABB(4481.0, yПоля - 8, -3020.0, 4501.0, yПоля + 20, -3000.0))) {
            e.discard();
        }
    }

    private static Path файлНавыков(ServerLevel мир) {
        return мир.getServer().getWorldPath(LevelResource.ROOT).resolve("дерево-навыки.txt");
    }

    private static void навыки(ServerLevel мир, boolean добыча) {
        List<String> открыл = new ArrayList<>();

        for (String[] вк : НАВЫКИ) {
            boolean нужен = добыча || !"добыча".equals(вк[1]);
            if (нужен && !OpenSkills.открыт(вк[0], вк[1])) {
                OpenSkills.открыть(вк[0], вк[1]);
                открыл.add(вк[0] + " " + вк[1]);
            } else if (!нужен && OpenSkills.открыт(вк[0], вк[1])) {
                OpenSkills.переключить(вк[0], вк[1]);
            }
        }

        for (String[] вк : ВЫШЕ) {
            if (OpenSkills.открыт(вк[0], вк[1])) {
                OpenSkills.переключить(вк[0], вк[1]);
                открыл.add("+ " + вк[0] + " " + вк[1]);
            }
        }

        try {
            Files.write(файлНавыков(мир), открыл);
        } catch (IOException e) {
            McFriend.LOGGER.warn("ПРОВЕРКА | дерево: список навыков не записал", e);
        }
    }

    static int рельеф(ServerLevel мир, int x, int z) {
        return мир.getChunkSource().getGenerator().getBaseHeight(x, z, Types.OCEAN_FLOOR_WG, мир, мир.getChunkSource().randomState());
    }

    private static int земля(ServerLevel мир, int x, int z) {
        мир.getChunk(x >> 4, z >> 4);
        return мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    private static Проверка.Сцена основа(Проверка.Сцена с, boolean добыча, int кубик) {
        навыки(с.мир, добыча);
        Wood.кубикСтенда = кубик;

        for (int[] д : РОЩА) {
            с.деревоНаЗемле(д[0], д[1]);
        }

        return с;
    }

    private static void мешок(BoryaEntity б, ItemStack... вещи) {
        б.bag().clearContent();
        б.bag().setItem(35, new ItemStack(Items.DIRT, 64));
        б.bag().setItem(36, new ItemStack(Items.DIRT, 64));

        for (int i = 0; i < вещи.length; i++) {
            б.bag().setItem(i, вещи[i]);
        }

        б.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        б.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        б.flip("ходить за мной", false);
    }

    private static void поставить(BoryaEntity б, int x, int z) {
        ServerLevel мир = (ServerLevel)б.level();
        б.teleportTo(x + 0.5, земля(мир, x, z), z + 0.5);
    }

    private static Проверка.Сцена дома(Проверка.Сцена с, int брёвен, boolean внутри, ItemStack... вещи) {
        ServerLevel мир = с.мир;
        int x = ДОМ.getX();
        int z = ДОМ.getZ();
        int y = рельеф(мир, x, z);
        BlockPos сундук = new BlockPos(x + 2, y, z - 2);
        Placed.ставитНачал();

        try {
            с.домик(ДОМ, 3, true);
            мир.setBlock(new BlockPos(x, y + 1, z + 3), Blocks.GLASS.defaultBlockState(), 2);
            мир.setBlock(new BlockPos(x, y, z + 3), Blocks.OAK_PLANKS.defaultBlockState(), 2);
            мир.setBlock(new BlockPos(x - 3, y + 1, z), Blocks.AIR.defaultBlockState(), 2);
            мир.setBlock(new BlockPos(x - 3, y, z), Blocks.AIR.defaultBlockState(), 2);
            BlockState кровать = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
            мир.setBlock(new BlockPos(x - 2, y, z - 1), кровать.setValue(BedBlock.PART, BedPart.FOOT), 2);
            мир.setBlock(new BlockPos(x - 2, y, z - 2), кровать.setValue(BedBlock.PART, BedPart.HEAD), 2);
            мир.setBlock(сундук, Blocks.CHEST.defaultBlockState(), 2);
        } finally {
            Placed.ставитКончил();
        }

        Container ящик = Box.at(мир, сундук);
        if (ящик != null && брёвен > 0) {
            ящик.setItem(0, new ItemStack(Items.OAK_LOG, брёвен));
        }

        if (внутри) {
            с.наМесте(new BlockPos(x - 1, y, z + 1), -135.0F);
        } else {
            с.наМесте(new BlockPos(x - 3 - 5, земля(мир, x - 3 - 5, z), z), -90.0F);
        }

        BlockPos кроватьБори = new BlockPos(x - 2, y, z - 2);
        return с.потом(б -> {
            мешок(б, вещи);
            б.teleportTo(x + 0.5, y, z + 0.5);
            б.кровать().назначить(б, кроватьБори);
        });
    }

    private static Проверка.Сцена уРощи(Проверка.Сцена с, ItemStack... вещи) {
        int y = земля(с.мир, 4497, -3052);
        с.наМесте(new BlockPos(4497, y, -3052), 90.0F);
        return с.потом(б -> {
            мешок(б, вещи);
            поставить(б, 4495, -3051);
            попросить(с);
        });
    }

    private static void попросить(Проверка.Сцена с) {
        Wheel.выбрал(с.ты, new WheelPick("дерево", Long.MIN_VALUE));
    }

    private static ItemStack вещь(Item что) {
        return new ItemStack(что);
    }

    private static ItemStack[] безТопора() {
        return new ItemStack[]{вещь(Items.WOODEN_PICKAXE), вещь(Items.WOODEN_SHOVEL), вещь(Items.WOODEN_HOE), вещь(Items.WOODEN_SWORD)};
    }
}
