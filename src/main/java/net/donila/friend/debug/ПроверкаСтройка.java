package net.donila.friend.debug;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;

public final class ПроверкаСтройка {
    private static final BlockPos ДОМИК = new BlockPos(4423, 0, -3103);
    private static final int X = 4650;
    private static final int Z = -3075;
    private static final int ЯМА_X = 4560;
    private static final int ЯМА_Z = -3100;
    private static final int ЛЕТ_X = 4520;
    private static final int ЛЕТ_Z = -3100;
    private static final int ЛАВА_X = 4480;
    private static final int ЛАВА_Z = -3075;
    private static final int СЛЕЗ_X = 4560;
    private static final int СЛЕЗ_Z = -3070;
    public static final List<Проверка.Пункт> ПУНКТЫ = List.of(
        new Проверка.Пункт(
            "Стройка: корова на крыше",
            "Он голоден. На крыше его домика корова. У него 16 булыжника и каменная кирка. Других зверей вокруг нет. Смотри. Если спросит еду: R, «Нет».",
            "Ставит столб у стены, залезает, бьёт корову, ест. Потом убирает свой столб снаружи, сквозь стену из дома не ломает. Булыжник снова у него.",
            с -> с.домик(ДОМИК).поле(ДОМИК.getX() + 14, ДОМИК.getZ(), 5).через(1, б -> {
                б.meters().set("сытость", 4.0);
                безЗверей(б, 160.0);
                б.bag().setItem(0, new ItemStack(Items.COBBLESTONE, 16));
                б.bag().setItem(1, new ItemStack(Items.STONE_PICKAXE));
                HomeMemory.Дом дом = б.дом().дом();
                if (дом != null) {
                    EntityType.COW.spawn((ServerLevel)б.level(), new BlockPos(ДОМИК.getX(), дом.верх() + 1, ДОМИК.getZ()), MobSpawnType.COMMAND);
                }
            })
        ),
        new Проверка.Пункт(
            "Стройка: ты на скале",
            "«Иди за мной» нажата. Ты на каменном столбе в 6 блоков, места рядом нет. У него 16 земли. Стой и смотри.",
            "Ставит столб из земли вплотную к твоему и поднимается к тебе раньше 15 секунд. Не переносится.",
            с -> с.поле(4650, -3075, 8).заТобой().через(1, б -> {
                ServerLevel мир = (ServerLevel)б.level();
                int y = мир.getChunkSource().getGenerator().getBaseHeight(4650, -3075, Types.OCEAN_FLOOR_WG, мир, мир.getChunkSource().randomState());

                for (int dx = -3; dx <= 3; dx++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        for (int h = 0; h <= 14; h++) {
                            мир.setBlock(new BlockPos(4650 + dx, y + h, -3075 + dz), Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }

                с.ты.teleportTo(мир, 4650.5, y + 6, -3074.5, 90.0F, 10.0F);
                с.ты.resetFallDistance();

                for (int h = 0; h < 6; h++) {
                    мир.setBlock(new BlockPos(4650, y + h, -3075), Blocks.STONE.defaultBlockState(), 2);
                }

                б.bag().setItem(0, new ItemStack(Items.DIRT, 16));
            })
        ),
        new Проверка.Пункт(
            "Стройка: у дома убирает",
            "У его домика два столба из булыжника по 4 блока. Ближний к дому поставил он, дальний твой. У него каменная кирка. Смотри.",
            "Подходит к своему столбу и разбирает его сверху вниз, булыжник забирает. Твой не трогает.",
            с -> с.домик(ДОМИК).поле(ДОМИК.getX() + 14, ДОМИК.getZ(), 5).через(1, б -> {
                ServerLevel мир = (ServerLevel)б.level();
                б.bag().setItem(0, new ItemStack(Items.STONE_PICKAXE));

                for (int dz : new int[]{0, 4}) {
                    int x = ДОМИК.getX() + 6;
                    int z = ДОМИК.getZ() + dz;
                    int y = мир.getChunkSource().getGenerator().getBaseHeight(x, z, Types.OCEAN_FLOOR_WG, мир, мир.getChunkSource().randomState());

                    for (int h = 0; h < 8; h++) {
                        BlockPos где = new BlockPos(x, y + h, z);
                        мир.setBlock(где, h < 4 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                        if (h < 4 && dz == 0) {
                            б.постройка().положил(где);
                        }
                    }
                }
            })
        ),
        new Проверка.Пункт(
            "Стройка: яма между вами",
            "«Иди за мной» нажата. Между вами глубокая яма в 3 блока шириной, обходить её далеко. У него 16 земли. Стой и смотри.",
            "Через яму не прыгает: кладёт мост и идёт по нему к тебе. Не падает.",
            с -> с.поле(4560, -3100, 9).заТобой().через(1, б -> {
                ServerLevel мир = (ServerLevel)б.level();
                расчистить(мир, 4555, -3100, 8);

                for (int x = 4554; x <= 4556; x++) {
                    for (int z = -3124; z <= -3076; z++) {
                        int y = земля(мир, x, z);

                        for (int h = -8; h <= 3; h++) {
                            мир.setBlock(new BlockPos(x, y + h, z), Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }

                б.bag().setItem(0, new ItemStack(Items.DIRT, 16));
            })
        ),
        new Проверка.Пункт(
            "Стройка: ты летаешь",
            "«Иди за мной» нажата, у него 16 земли. Ты в творческом режиме висишь в воздухе, на 6 блоков выше земли. Не двигайся 20 секунд.",
            "Башню к тебе не строит, землю не тратит: стоит под тобой.",
            с -> с.поле(4520, -3100, 6).заТобой().через(1, б -> {
                ServerLevel мир = (ServerLevel)б.level();
                int y = земля(мир, 4520, -3100);
                с.ты.setGameMode(GameType.CREATIVE);
                с.ты.getAbilities().flying = true;
                с.ты.onUpdateAbilities();
                с.ты.teleportTo(мир, 4520.5, y + 6, -3099.5, 90.0F, 10.0F);
                б.bag().setItem(0, new ItemStack(Items.DIRT, 16));
            })
        ),
        new Проверка.Пункт(
            "Стройка: лава у скалы",
            "«Иди за мной» нажата. Ты на каменной скале, вокруг неё ров с лавой. У него 16 земли. Стой и смотри.",
            "У лавы не строит и не горит. К тебе наверх попадает сам, в стороне от лавы, или через 15 секунд незаметно переносится.",
            с -> с.поле(4480, -3075, 10).заТобой().через(1, б -> {
                ServerLevel мир = (ServerLevel)б.level();
                расчистить(мир, 4480, -3075, 5);
                int y = земля(мир, 4480, -3075);
                с.ты.teleportTo(мир, 4480.5, y + 5, -3074.5, 90.0F, 10.0F);
                с.ты.resetFallDistance();

                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) == 2) {
                            мир.setBlock(new BlockPos(4480 + dx, y - 2, -3075 + dz), Blocks.STONE.defaultBlockState(), 2);
                            мир.setBlock(new BlockPos(4480 + dx, y - 1, -3075 + dz), Blocks.LAVA.defaultBlockState(), 2);
                        } else {
                            for (int h = 0; h < 5; h++) {
                                мир.setBlock(new BlockPos(4480 + dx, y + h, -3075 + dz), Blocks.STONE.defaultBlockState(), 2);
                            }
                        }
                    }
                }

                б.bag().setItem(0, new ItemStack(Items.DIRT, 16));
            })
        ),
        new Проверка.Пункт(
            "Стройка: слез со своего столба",
            "Он голоден, дома у него нет. На крыше домика из досок корова, других зверей нет. У него 16 булыжника и каменная кирка. Смотри. Если спросит еду: R, «Нет».",
            "Залезает столбом, добывает корову. Наверху не остаётся: слезает, разбирая свой столб под собой.",
            с -> с.поле(4574, -3070, 10)
                .через(
                    1,
                    б -> {
                        ServerLevel мир = (ServerLevel)б.level();
                        расчистить(мир, 4560, -3070, 5);
                        int y = земля(мир, 4560, -3070);

                        for (int dx = -2; dx <= 2; dx++) {
                            for (int dz = -2; dz <= 2; dz++) {
                                for (int h = 0; h < 5; h++) {
                                    boolean доска = h == 4 || Math.abs(dx) == 2 || Math.abs(dz) == 2;
                                    мир.setBlock(
                                        new BlockPos(4560 + dx, y + h, -3070 + dz),
                                        доска ? Blocks.OAK_PLANKS.defaultBlockState() : Blocks.AIR.defaultBlockState(),
                                        2
                                    );
                                }
                            }
                        }

                        б.meters().set("сытость", 4.0);
                        безЗверей(б, 160.0);
                        б.bag().setItem(0, new ItemStack(Items.COBBLESTONE, 16));
                        б.bag().setItem(1, new ItemStack(Items.STONE_PICKAXE));
                        EntityType.COW.spawn(мир, new BlockPos(4560, y + 5, -3070), MobSpawnType.COMMAND);
                    }
                )
        ),
        new Проверка.Пункт(
            "Стройка: спуск по своему столбу",
            "«Иди за мной» нажата. Он наверху своего столба из булыжника в 6 блоков, у него каменная кирка. Ты внизу в 6 блоках. Стой и смотри.",
            "Слезает, ломая столб под собой, блок за блоком; последние 2–3 блока может спрыгнуть. Не переносится и не ушибается.",
            с -> с.поле(4650, -3075, 6).заТобой().через(1, б -> {
                ServerLevel мир = (ServerLevel)б.level();
                расчистить(мир, 4647, -3075, 6);
                с.ты.teleportTo(мир, 4650.5, земля(мир, 4650, -3075), -3074.5, 90.0F, 10.0F);
                с.ты.resetFallDistance();
                int y = земля(мир, 4644, -3075);

                for (int h = 0; h < 6; h++) {
                    BlockPos где = new BlockPos(4644, y + h, -3075);
                    мир.setBlock(где, Blocks.COBBLESTONE.defaultBlockState(), 2);
                    б.постройка().положил(где);
                }

                б.teleportTo(4644.5, y + 6, -3074.5);
                б.resetFallDistance();
                б.bag().setItem(0, new ItemStack(Items.STONE_PICKAXE));
            })
        )
    );

    private ПроверкаСтройка() {
    }

    private static int земля(ServerLevel мир, int x, int z) {
        return мир.getChunkSource().getGenerator().getBaseHeight(x, z, Types.OCEAN_FLOOR_WG, мир, мир.getChunkSource().randomState());
    }

    private static void расчистить(ServerLevel мир, int x0, int z0, int r) {
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int y = земля(мир, x0 + dx, z0 + dz);

                for (int h = 0; h <= 14; h++) {
                    мир.setBlock(new BlockPos(x0 + dx, y + h, z0 + dz), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    private static void безЗверей(BoryaEntity б, double даль) {
        for (Animal зверь : б.level().getEntitiesOfClass(Animal.class, new AABB(б.blockPosition()).inflate(даль))) {
            зверь.discard();
        }
    }
}
