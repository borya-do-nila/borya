package net.donila.friend.debug;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.task.Блоки;
import net.donila.friend.task.Замурован;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class ПроверкаВторой {
    private static final BlockPos ДОМИК = new BlockPos(4423, 0, -3103);
    private static final BlockPos ПЕЩЕРА = new BlockPos(4373, 58, -3113);
    private static final int ЗАБОР = 16;
    public static final List<Проверка.Пункт> ПУНКТЫ = вместе(
        вместе(вместе(вместе(вместе(ПроверкаСам.ПУНКТЫ, ПроверкаПостройки.ПУНКТЫ), ПроверкаШахта.ПУНКТЫ), ПроверкаДвенадцатое.ПУНКТЫ), ПроверкаКирки.ПУНКТЫ),
        List.of(
            new Проверка.Пункт(
                "Блоки: уходит копать",
                "Ты у домика, Боря рядом. У него 10 блоков земли. Открой окно на H и смотри.",
                "Говорит, что уходит за землёй, и идёт дальше 32 блоков от домика. Копает в одном месте ровной ямой, не глубже двух блоков. В окне: «Копает себе землю» и «Ему нужно: Блоки» с полоской, она растёт. Набрал два стака: строка «Ему нужно» пропала.",
                с -> уДомика(с).через(1, б -> {
                    блоки(б, 10);
                    сундук(б, 0);
                })
            ),
            new Проверка.Пункт(
                "Блоки: берёт из сундука",
                "Ты у домика, Боря рядом. У него 40 блоков земли, в сундуке в домике 100. Смотри.",
                "Идёт в домик к сундуку, открывает, молча берёт землю, сколько не хватает до двух стаков (в сундуке остаётся 12). В окне на H: «Берёт блоки из сундука».",
                с -> уДомика(с).через(1, б -> {
                    блоки(б, 40);
                    сундук(б, 100);
                })
            ),
            new Проверка.Пункт(
                "Блоки: кидаешь землю",
                "У Бори 40 блоков земли, у тебя 4 стака. Кидай ему по стаку (Q), каждый раз дождись, пока подберёт. Смотри на его лицо.",
                "На первый и второй стак говорит спасибо и радуется. На третий молчит: ячейки уже полные. На четвёртый говорит, что блоков у него и так много, и смотрит вопросительно. Расширенных зрачков нет.",
                с -> ПроверкаГолод.голодный(с, 10.0, б -> {
                    блоки(б, 40);
                    тебе(б, new ItemStack(Items.DIRT, 64), 4);
                })
            ),
            new Проверка.Пункт(
                "Блоки: копает рядом в походе",
                "Дома нет, у Бори 5 блоков. Стой на месте и смотри. Когда начнёт копать, отойди шагов на десять.",
                "Через пару секунд говорит, что накопает земли, и копает рядом с тобой, от тебя не отходит, у тебя под ногами не копает. Ты отошёл: бросает копать, просит подождать и идёт за тобой.",
                с -> ПроверкаГолод.голодный(с, 10.0, б -> блоки(б, 5))
            ),
            new Проверка.Пункт(
                "Блоки: лишнее в сундук",
                "Ты у домика, Боря рядом. У него два стака земли в ячейке блоков и ещё целый стак в мешке, сундук в домике пустой. Открой окно на H и смотри.",
                "Идёт в домик к сундуку и молча кладёт туда лишний стак. В окне на H: «Кладёт лишние блоки в сундук» со значком сундука. Лишнего меньше стака к сундуку не носит, держит при себе.",
                с -> уДомика(с).через(1, б -> {
                    блоки(б, 192);
                    сундук(б, 0);
                })
            ),
            new Проверка.Пункт(
                "Блоки: копать негде",
                "Вокруг домика стеклянный забор: за ним Боре земли не достать, будто кругом вода. У Бори 5 блоков, у тебя стак земли. Стой рядом и смотри. Когда попросит, кинь ему землю (Q).",
                "Через пару секунд прямо просит у тебя землю. Больше не просит. Кинул: говорит спасибо. Забор пропадёт сам через 3 минуты.",
                с -> уДомика(с).через(1, б -> {
                    блоки(б, 5);
                    забор(б);
                    тебе(б, new ItemStack(Items.DIRT, 64), 1);
                    Проверка.через(3600, ПроверкаВторой::безЗабора);
                })
            ),
            new Проверка.Пункт(
                "Блоки: дом подрос",
                "Ты у домика, Боря рядом. У него 10 блоков. Он помнит своё старое место копать в 20 блоках от домика: будто ты пристроил к дому, и место оказалось близко. Смотри.",
                "Уходя, говорит, что место теперь у дома и копать будет дальше. Старое место не трогает: копает дальше 32 блоков от домика.",
                с -> уДомика(с).через(1, б -> {
                    блоки(б, 10);
                    сундук(б, 0);
                    староеМесто(б);
                })
            ),
            new Проверка.Пункт(
                "Блоки: отпустил вдали от дома",
                "Ты у домика, у Бори 10 блоков, он уйдёт копать. Когда начнёт копать, нажми R, «Иди за мной». Уведи его от домика блоков на 50 и встань: он начнёт копать рядом с тобой. Тогда нажми R, «Можешь не ходить за мной», и уходи от него, хоть на 50 блоков.",
                "Бросает копать и идёт за тобой. Ты встал: копает рядом. Отпустил: копает там же, молча. Ты ушёл: «подожди» не говорит, за тобой не бежит, копает дальше, пока не наберёт два стака.",
                с -> уДомика(с).через(1, б -> {
                    блоки(б, 10);
                    сундук(б, 0);
                })
            ),
            new Проверка.Пункт(
                "Блоки: враг, пока копает",
                "Ты у домика, у Бори 10 блоков, он уйдёт копать. Смотри: когда начнёт копать, рядом с ним появится кадавр.",
                "Бросает копать и ведёт себя с врагом, как всегда (без навыка драки прячется или бежит к тебе). Кадавр пропадёт через 20 секунд: возвращается на то же место и докапывает.",
                с -> уДомика(с).через(1, б -> {
                    блоки(б, 10);
                    сундук(б, 0);
                }).когда(ПроверкаВторой::копает, ПроверкаВторой::кадавр)
            ),
            new Проверка.Пункт(
                "Блоки: ночь",
                "Ты у домика, в домике кровати. У Бори 10 блоков, скоро вечер. Он уйдёт копать. Когда стемнеет, ложись в свою кровать (левая).",
                "На закате бросает копать и идёт домой, ночью ложится в свою кровать. Утром возвращается на своё место и докапывает до двух стаков.",
                с -> уДомика(с.домик(ДОМИК).кровати(), false).через(1, б -> {
                    блоки(б, 10);
                    сундук(б, 0);
                    int y = б.level().getHeight(Types.MOTION_BLOCKING_NO_LEAVES, ДОМИК.getX() - 1, ДОМИК.getZ() + 4);
                    б.teleportTo(ДОМИК.getX() - 1 + 0.5, y, ДОМИК.getZ() + 4 + 0.5);
                    б.level().getServer().overworld().setDayTime(106700L);
                    BoryaProgress.часыСдвинули(б.level().getServer().overworld());
                })
            ),
            new Проверка.Пункт(
                "Блоки: ждёт у входа в шахту",
                "Ты у входа в пещеру, вход на запад. Дома нет, у Бори 5 блоков. Спустись в пещеру шагов на 32 и побудь внизу минуты две. Открой окно на H и смотри, что он делает.",
                "Вниз за тобой не идёт. Находит землю у входа или подальше и копает ямой, как на своём месте: в окне «Копает себе землю», полоска «Ему нужно: Блоки» растёт. Поднялся: бросает копать и идёт к тебе.",
                с -> с.наМесте(ПЕЩЕРА, 90.0F).через(1, б -> {
                    ПроверкаГолод.сытость(б, 10.0);
                    блоки(б, 5);
                })
            ),
            new Проверка.Пункт(
                "Нора: прячется от кадавров",
                "День, ровное поле, дома рядом нет. Боря в 40 блоках перед тобой, у него два стака земли, к нему идут три кадавра. Ближе 32 блоков к нему не подходи, иначе он побежит к тебе. Открой окно на H и смотри.",
                "Окапывается землёй в коробку. Внутри сидит в приседе, голова смотрит то вправо, то влево, по 2–5 секунд, иногда чуть вверх. Лицо испуганное, пока сидит. Через полторы минуты кадавры пропадут, и он вылезет.",
                ПроверкаВторой::нораОтКадавров
            )
        )
    );
    static final List<Проверка.ВКруге> СЕЙЧАС = List.of(
        new Проверка.ВКруге("СШ1", "Сам в шахту: первый поход"),
        new Проверка.ВКруге("СШ2", "Сам в шахту: второй поход"),
        new Проверка.ВКруге("СШ3", "Сам в шахту: зовёшь посреди похода"),
        new Проверка.ВКруге("СШ4", "Сам в шахту: ты пришёл и уходишь"),
        new Проверка.ВКруге("СШ5", "Сам в шахту: тебя нет рядом"),
        new Проверка.ВКруге("СШ6", "Сам в шахту: вышел из мира посреди похода"),
        new Проверка.ВКруге("СШ7", "Сам в шахту: дождь"),
        new Проверка.ВКруге("СШ8", "Сам в шахту: нет кирки"),
        new Проверка.ВКруге("СШ9", "Сам в шахту: навыка нет"),
        new Проверка.ВКруге("СШ10", "Сам в шахту: ночью"),
        new Проверка.ВКруге("СШ12", "Кирки: уголь высоко"),
        new Проверка.ВКруге("СШ13", "Сам в шахту: жила под лестницей")
    );
    private static final int НОРА_X = 4500;
    private static final int НОРА_Z = -3400;
    private static final int НОРА_ТЫ = 40;
    private static final int НОРА_КАДАВРЫ = 1800;

    private ПроверкаВторой() {
    }

    private static List<Проверка.Пункт> вместе(List<Проверка.Пункт> ещё, List<Проверка.Пункт> свои) {
        List<Проверка.Пункт> все = new ArrayList<>(свои);
        все.addAll(ещё);
        return List.copyOf(все);
    }

    private static Проверка.Сцена уДомика(Проверка.Сцена с) {
        return уДомика(с, true);
    }

    private static Проверка.Сцена уДомика(Проверка.Сцена с, boolean строить) {
        безЗабора(с.ты);
        Проверка.Сцена сДомом = строить ? с.домик(ДОМИК) : с;
        return сДомом.поле(ДОМИК.getX() + 1, ДОМИК.getZ() + 4, 2).через(1, б -> ПроверкаГолод.сытость(б, 10.0));
    }

    static void блоки(BoryaEntity б, int сколько) {
        б.meters().set("энергия", 10.0);
        Container м = б.bag();

        for (int i = 0; i < м.getContainerSize(); i++) {
            if (м.getItem(i).is(Items.DIRT) || м.getItem(i).is(Items.COBBLESTONE)) {
                м.setItem(i, ItemStack.EMPTY);
            }
        }

        int[] куда = new int[]{35, 36, 0, 1, 2, 3};

        for (int i = 0; i < куда.length && сколько > 0; i++) {
            int n = Math.min(64, сколько);
            м.setItem(куда[i], new ItemStack(Items.DIRT, n));
            сколько -= n;
        }
    }

    private static void сундук(BoryaEntity б, int земли) {
        ServerLevel мир = (ServerLevel)б.level();
        HomeMemory.Дом дом = б.дом().дом();
        if (дом != null) {
            BlockPos где = new BlockPos(ДОМИК.getX() + 1, дом.низ(), ДОМИК.getZ() - 1);
            мир.setBlock(где, Blocks.CHEST.defaultBlockState(), 3);
            Container ящик = Box.at(мир, где);
            if (ящик != null) {
                ящик.clearContent();

                for (int i = 0; земли > 0; i++) {
                    int n = Math.min(64, земли);
                    ящик.setItem(i, new ItemStack(Items.DIRT, n));
                    земли -= n;
                }
            }
        }
    }

    private static void тебе(BoryaEntity б, ItemStack что, int раз) {
        Player ты = б.level().getNearestPlayer(б, 32.0);

        for (int i = 0; ты != null && i < раз; i++) {
            ты.getInventory().add(что.copy());
        }
    }

    private static void забор(BoryaEntity б) {
        ServerLevel мир = (ServerLevel)б.level();

        for (BlockPos к : столбыЗабора()) {
            int y = мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, к.getX(), к.getZ());

            for (int h = 0; h < 3; h++) {
                мир.setBlock(new BlockPos(к.getX(), y + h, к.getZ()), Blocks.GLASS.defaultBlockState(), 2);
            }
        }
    }

    private static void безЗабора(Entity кто) {
        if (кто.level() instanceof ServerLevel мир) {
            for (BlockPos к : столбыЗабора()) {
                int y = мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, к.getX(), к.getZ());

                for (int h = y - 1; h >= y - 6; h--) {
                    BlockPos п = new BlockPos(к.getX(), h, к.getZ());
                    if (!мир.getBlockState(п).is(Blocks.GLASS)) {
                        break;
                    }

                    мир.setBlock(п, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    private static List<BlockPos> столбыЗабора() {
        List<BlockPos> столбы = new ArrayList<>();

        for (int i = -16; i <= 16; i++) {
            столбы.add(new BlockPos(ДОМИК.getX() + i, 0, ДОМИК.getZ() - 16));
            столбы.add(new BlockPos(ДОМИК.getX() + i, 0, ДОМИК.getZ() + 16));
            if (i != -16 && i != 16) {
                столбы.add(new BlockPos(ДОМИК.getX() - 16, 0, ДОМИК.getZ() + i));
                столбы.add(new BlockPos(ДОМИК.getX() + 16, 0, ДОМИК.getZ() + i));
            }
        }

        return столбы;
    }

    private static void староеМесто(BoryaEntity б) {
        ServerLevel мир = (ServerLevel)б.level();
        int x = ДОМИК.getX() + 23;
        int z = ДОМИК.getZ();
        int n = 17;
        int[] верх = new int[n * n];

        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                верх[(dx + 8) * n + dz + 8] = мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz) - 1;
            }
        }

        CompoundTag т = new CompoundTag();
        т.putBoolean("БлокиНужда", true);
        т.putLong("БлокиМесто", new BlockPos(x, верх[8 * n + 8], z).asLong());
        т.put("БлокиВерх", new IntArrayTag(верх));
        т.putInt("БлокиРадиус", 2);
        б.запасБлоков().прочитать(т);
    }

    private static boolean копает(BoryaEntity б) {
        return б.tasks().current() instanceof Блоки д && д.doing().startsWith("копает ");
    }

    private static void кадавр(BoryaEntity б) {
        ServerLevel мир = (ServerLevel)б.level();
        Husk кадавр = EntityType.HUSK.create(мир);
        if (кадавр != null) {
            int x = б.getBlockX() + 6;
            int z = б.getBlockZ();
            кадавр.moveTo(x + 0.5, мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5, 0.0F, 0.0F);
            кадавр.setTarget(б);
            мир.addFreshEntity(кадавр);
            Проверка.через(400, кто -> кадавр.discard());
        }
    }

    private static void нораОтКадавров(Проверка.Сцена с) {
        с.поле(4500, -3400, 40).потом(б -> {
            Замурован.держать(б);
            int y = площадкаНоры(с);
            б.moveTo(4460.5, y, -3399.5, 90.0F, 0.0F);
            б.setYHeadRot(90.0F);
            б.yBodyRot = 90.0F;
            б.addTag("mcfriend.без_драки");
            ПроверкаГолод.сытость(б, 10.0);
            блоки(б, 128);

            for (int dz = -3; dz <= 3; dz += 3) {
                кадаврНаНего(б, -14, dz, 1800);
            }
        });
    }

    private static int площадкаНоры(Проверка.Сцена с) {
        int y = с.ты.getBlockY();

        for (int x = 4436; x <= 4504; x++) {
            for (int z = -3410; z <= -3390; z++) {
                for (int h = y - 4; h <= y - 2; h++) {
                    с.мир.setBlock(new BlockPos(x, h, z), Blocks.DIRT.defaultBlockState(), 2);
                }

                с.мир.setBlock(new BlockPos(x, y - 1, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);

                for (int h = y; h <= y + 16; h++) {
                    с.мир.setBlock(new BlockPos(x, h, z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }

        return y;
    }

    private static void кадаврНаНего(BoryaEntity б, int dx, int dz, int живёт) {
        ServerLevel мир = (ServerLevel)б.level();
        Husk кадавр = EntityType.HUSK.create(мир);
        if (кадавр != null) {
            int x = б.getBlockX() + dx;
            int z = б.getBlockZ() + dz;
            кадавр.moveTo(x + 0.5, мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5, -90.0F, 0.0F);
            кадавр.setPersistenceRequired();
            кадавр.setTarget(б);
            мир.addFreshEntity(кадавр);
            Проверка.через(живёт, кто -> кадавр.discard());
        }
    }
}
