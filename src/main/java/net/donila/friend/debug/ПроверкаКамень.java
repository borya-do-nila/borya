package net.donila.friend.debug;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.task.КопаетКамень;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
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

final class ПроверкаКамень {
    static final BlockPos ДОМ = ПроверкаДерево.ДОМ;
    static final int R = 3;
    static final int ПОЛЕ_X = 4491;
    static final int ПОЛЕ_Z = -3002;
    private static final Map<BlockPos, BlockState> ВЫКОПАЛ = new LinkedHashMap<>();
    private static final String[][] ВСЕ = new String[][]{
        {"borya", "добыча"},
        {"borya", "и1"},
        {"borya", "и2"},
        {"fight", "м1"},
        {"fight", "м2"},
        {"mine", "к1"},
        {"mine", "к2"},
        {"mine", "к3"},
        {"mine", "к4"},
        {"mine", "к5"}
    };
    static final List<Проверка.Пункт> ПУНКТЫ = List.of(
        new Проверка.Пункт(
            "Камень: из сундука",
            "Ты в домике у входа. Открой H. Все навыки на каменные открыты, у Бори все пять деревянных, в сундуке булыжник. Стой и смотри.",
            "В H «Берёт булыжник из сундука», потом у верстака делает каменные меч, кирку, топор, лопату, мотыгу, в H значок каменной вещи. «Сделал» говорит один раз. Деревянные остаются у него в инвентаре, в запасных ячейках.",
            с -> дома(
                основа(с, "добыча", "и1", "и2", "м1", "м2", "к1", "к2"),
                8,
                16,
                вещь(Items.WOODEN_SWORD),
                вещь(Items.WOODEN_PICKAXE),
                вещь(Items.WOODEN_AXE),
                вещь(Items.WOODEN_SHOVEL),
                вещь(Items.WOODEN_HOE)
            )
        ),
        new Проверка.Пункт(
            "Камень: инструменты есть, кирки и боя нет",
            "Ты в домике у входа, в руке 6 булыжников. Открой H. Открыты «Добыча» и каменные инструменты, кирки и боя нет. Когда Боря попросит булыжник, кинь ему все (Ctrl+Q).",
            "Делает деревянные топор, лопату и мотыгу. Кирку и меч не делает, в H их значков нет. Просит булыжник один раз. Ты кинул: говорит спасибо и делает каменные топор, лопату, мотыгу.",
            с -> дома(основа(с, "добыча", "и1", "и2"), 8, 0)
                .через(1, б -> с.ты.getInventory().setItem(с.ты.getInventory().selected, new ItemStack(Items.COBBLESTONE, 6)))
        ),
        new Проверка.Пункт(
            "Камень: копает сам",
            "Ты в домике у входа. Открой H. У Бори деревянные кирка, топор, лопата, мотыга; в сундуке камня нет. Стой, потом выйди и смотри, куда он ушёл.",
            "Уходит, уже на бегу говорит, что идёт за камнем. В H «Идёт за камнем», потом «Копает себе камень»: на своём месте за домом копает лесенку вниз до камня, неглубоко. Возвращается и делает каменные топор, лопату, мотыгу.",
            с -> дома(
                основа(с, "добыча", "и1", "и2", "к1"),
                8,
                0,
                вещь(Items.WOODEN_PICKAXE),
                вещь(Items.WOODEN_AXE),
                вещь(Items.WOODEN_SHOVEL),
                вещь(Items.WOODEN_HOE)
            )
        ),
        new Проверка.Пункт(
            "Камень: без дома, рядом с тобой",
            "Дома нет, «Иди за мной» нажата. У Бори деревянные кирка, топор, лопата, мотыга и 8 брёвен. Стой рядом. Когда он начнёт копать, походи рядом с ямой и подойди к ней посмотреть. Потом отойди на 15 блоков и снова стой.",
            "Постоял ты: говорит, что накопает камня, копает рядом лесенку вниз. Ходишь рядом, подходишь к яме: копает дальше. Ты ушёл на 15: бросает, говорит своё и идёт за тобой, ямка остаётся. Ты встал: копает снова рядом, потом ставит верстак, делает каменные вещи и забирает верстак.",
            с -> {
                основа(с, "добыча", "и1", "и2", "к1");
                int y = земля(с.мир, 4491, -3002);
                с.наМесте(new BlockPos(4491, y, -3002), 0.0F);
                с.заТобой();
                с.потом(
                    б -> {
                        инвентарь(
                            б,
                            вещь(Items.WOODEN_PICKAXE),
                            вещь(Items.WOODEN_AXE),
                            вещь(Items.WOODEN_SHOVEL),
                            вещь(Items.WOODEN_HOE),
                            new ItemStack(Items.OAK_LOG, 8)
                        );
                        б.teleportTo(4493.5, земля(с.мир, 4493, -3002), -3001.5);
                    }
                );
            }
        ),
        new Проверка.Пункт(
            "Камень: кирка сломалась",
            "У Бори деревянная кирка, ей осталось 5 ударов, верстак и палки с собой, камня нет, навык «Шахта» открыт. Открой H, иди за ним и стой у его лесенки, пока он копает камень.",
            "Пятый камень ломает кирку. Ставит верстак рядом, говорит про кирку, делает новую каменную, верстак забирает и копает дальше. Ты стоишь у лесенки: он копает, к тебе туда-сюда не ходит. Потом дома делает каменные топор, лопату, мотыгу.",
            с -> {
                дома(
                    основа(с, "добыча", "и1", "и2", "к1", "к2"),
                    8,
                    0,
                    кирка(Items.WOODEN_PICKAXE, 5),
                    вещь(Items.WOODEN_AXE),
                    вещь(Items.WOODEN_SHOVEL),
                    вещь(Items.WOODEN_HOE),
                    вещь(Items.CRAFTING_TABLE),
                    new ItemStack(Items.STICK, 2)
                );
                открытьЕщё(с.мир, "borya", "шахта");
            }
        ),
        new Проверка.Пункт(
            "Камень: с нуля",
            "Ты в домике у входа. Открой H. Все навыки на каменные открыты, у Бори нет ни одной вещи, сундук пуст. Иди за ним и смотри.",
            "Уходит в рощу и рубит руками, топор там не делает. Дома делает одну деревянную кирку. Уходит за камнем, копает его и дома делает каменные меч, кирку, топор, лопату, мотыгу. Деревянных меча, топора, лопаты и мотыги не делает. Сделал каменную кирку: в H в ячейке кирки сразу она, не деревянная.",
            с -> {
                for (int[] д : ПроверкаДерево.РОЩА) {
                    с.деревоНаЗемле(д[0], д[1]);
                }

                дома(основа(с, "добыча", "и1", "и2", "м1", "м2", "к1", "к2"), 0, 0);
            }
        )
    );

    private ПроверкаКамень() {
    }

    static void безСледов(ServerLevel мир) {
        Path файл = файлНавыков(мир);
        if (Files.exists(файл)) {
            try {
                for (String строка : Files.readAllLines(файл)) {
                    String[] вк = строка.strip().split(" ");
                    if (вк.length == 2 && OpenSkills.открыт(вк[0], вк[1])) {
                        OpenSkills.переключить(вк[0], вк[1]);
                    }
                }

                Files.delete(файл);
            } catch (IOException e) {
                McFriend.LOGGER.warn("ПРОВЕРКА | камень: навыки не вернул", e);
            }
        }

        КопаетКамень.копнул = null;
        List<Entry<BlockPos, BlockState>> было = new ArrayList<>(ВЫКОПАЛ.entrySet());
        Collections.reverse(было);

        for (Entry<BlockPos, BlockState> к : было) {
            мир.getChunk(к.getKey());
            мир.setBlock(к.getKey(), к.getValue(), 18);
        }

        for (BlockPos p : ВЫКОПАЛ.keySet()) {
            for (ItemEntity e : мир.getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(4.0))) {
                e.discard();
            }

            for (BlockPos в : BlockPos.betweenClosed(p.offset(-3, -2, -3), p.offset(3, 3, 3))) {
                if (мир.getBlockState(в).is(Blocks.CRAFTING_TABLE)) {
                    мир.setBlock(в, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }

        if (!ВЫКОПАЛ.isEmpty()) {
            McFriend.LOGGER.info("ПРОВЕРКА | камень: засыпал {} клеток лесенки", ВЫКОПАЛ.size());
        }

        ВЫКОПАЛ.clear();
        int y = ПроверкаДерево.рельеф(мир, 4491, -3002);

        for (BlockPos p : BlockPos.betweenClosed(4467, y - 4, -3026, 4515, y + 10, -2978)) {
            if (мир.getBlockState(p).is(Blocks.CRAFTING_TABLE)) {
                мир.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
        }

        for (ItemEntity e : мир.getEntitiesOfClass(ItemEntity.class, new AABB(4465.0, y - 8, -3028.0, 4517.0, y + 20, -2976.0))) {
            e.discard();
        }
    }

    private static Path файлНавыков(ServerLevel мир) {
        return мир.getServer().getWorldPath(LevelResource.ROOT).resolve("камень-навыки.txt");
    }

    private static void открытьЕщё(ServerLevel мир, String ветка, String узел) {
        if (!OpenSkills.открыт(ветка, узел)) {
            OpenSkills.открыть(ветка, узел);

            try {
                Files.write(файлНавыков(мир), List.of(ветка + " " + узел), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException e) {
                McFriend.LOGGER.warn("ПРОВЕРКА | камень: навык {} не записал", узел, e);
            }
        }
    }

    private static void навыки(ServerLevel мир, String... ид) {
        List<String> открыл = new ArrayList<>();
        List<String> нужны = List.of(ид);

        for (String[] вк : ВСЕ) {
            boolean нужен = нужны.contains(вк[1]);
            if (нужен && !OpenSkills.открыт(вк[0], вк[1])) {
                OpenSkills.открыть(вк[0], вк[1]);
                открыл.add(вк[0] + " " + вк[1]);
            } else if (!нужен && OpenSkills.открыт(вк[0], вк[1])) {
                OpenSkills.переключить(вк[0], вк[1]);
            }
        }

        try {
            Files.write(файлНавыков(мир), открыл);
        } catch (IOException e) {
            McFriend.LOGGER.warn("ПРОВЕРКА | камень: список навыков не записал", e);
        }
    }

    private static int земля(ServerLevel мир, int x, int z) {
        мир.getChunk(x >> 4, z >> 4);
        return мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    private static Проверка.Сцена основа(Проверка.Сцена с, String... навыки) {
        навыки(с.мир, навыки);
        КопаетКамень.копнул = (где, что) -> ВЫКОПАЛ.putIfAbsent(где, что);
        return с;
    }

    private static void инвентарь(BoryaEntity б, ItemStack... вещи) {
        б.bag().clearContent();
        б.bag().setItem(35, new ItemStack(Items.DIRT, 64));
        б.bag().setItem(36, new ItemStack(Items.DIRT, 64));

        for (ItemStack s : вещи) {
            ItemStack остаток = б.stow(s);
            if (!остаток.isEmpty()) {
                McFriend.LOGGER.warn("ПРОВЕРКА | камень: в инвентарь не влезло {}", остаток);
            }
        }

        б.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        б.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        б.flip("ходить за мной", false);
    }

    private static Проверка.Сцена дома(Проверка.Сцена с, int брёвен, int камня, ItemStack... вещи) {
        ServerLevel мир = с.мир;
        int x = ДОМ.getX();
        int z = ДОМ.getZ();
        int y = ПроверкаДерево.рельеф(мир, x, z);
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
            мир.setBlock(new BlockPos(x + 2, y, z + 2), Blocks.CRAFTING_TABLE.defaultBlockState(), 2);
        } finally {
            Placed.ставитКончил();
        }

        Container ящик = Box.at(мир, сундук);
        if (ящик != null) {
            if (брёвен > 0) {
                ящик.setItem(0, new ItemStack(Items.OAK_LOG, брёвен));
            }

            if (камня > 0) {
                ящик.setItem(1, new ItemStack(Items.COBBLESTONE, камня));
            }
        }

        с.наМесте(new BlockPos(x - 1, y, z + 1), -135.0F);
        BlockPos кроватьБори = new BlockPos(x - 2, y, z - 2);
        return с.потом(б -> {
            инвентарь(б, вещи);
            б.teleportTo(x + 0.5, y, z + 0.5);
            б.кровать().назначить(б, кроватьБори);
        });
    }

    private static ItemStack вещь(Item что) {
        return new ItemStack(что);
    }

    private static ItemStack кирка(Item какая, int ударов) {
        ItemStack к = new ItemStack(какая);
        к.setDamageValue(к.getMaxDamage() - ударов);
        return к;
    }
}
