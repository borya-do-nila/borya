package net.donila.friend.debug;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.OpenSkills;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap.Types;

final class ПроверкаБета21 {
    static final BlockPos ДОМИК = new BlockPos(4423, 0, -3103);
    static final List<Проверка.Пункт> ЗМ = List.of(
        new Проверка.Пункт(
            "Земля: в доме, места нет",
            "Ты в домике, Боря рядом. Земли у него нет, своего места для ямы он ещё не знает. Стой и смотри.",
            "Через несколько секунд говорит, что идёт за землёй, и сам выходит в дверь, не дожидаясь, пока случайно побредёт к ней. Идёт дальше 32 блоков от домика и копает там яму.",
            с -> вДоме(с, false)
        ),
        new Проверка.Пункт(
            "Земля: в доме, идёт дождь",
            "Ты в домике, Боря рядом. Земли у него нет, своего места он не знает. Идёт дождь, через 30 секунд кончится сам. Стой и смотри.",
            "Пока льёт, Боря в домике, за землёй не идёт. Дождь кончился: через несколько секунд говорит, что идёт за землёй, и выходит в дверь.",
            с -> вДоме(с, true)
        )
    );
    static final List<Проверка.Пункт> МЧ = List.of(
        new Проверка.Пункт(
            "Меч: с «Иди за мной» подошёл и кинул",
            "Нажата «Иди за мной», Боря стоит рядом. У тебя в руке каменный меч, а каменным Боря не умеет. Подойди к нему поближе и сразу кинь меч (Q).",
            "Берёт меч в левую руку, вытягивает руку и глядит на меч. Говорит, что таким не умеет, и на слове «Держи» кидает меч тебе. В чате: «Боря пока не умеет этим мечом».",
            с -> меч(с)
        )
    );
    static final List<Проверка.Пункт> НЕ = List.of(
        new Проверка.Пункт(
            "Найди еды: чуть голоден, своё не влезает",
            "Боря чуть голоден, в мешке у него жареная свинина, как у тебя в игре. Нажми R, «Попросить», «Найди еды». Смотри.",
            "Отвечает, что сходит, и сразу несёт тебе свинину из мешка: «держи, принёс.» На месте не стоит. Сам свинину не ест: она в него целиком не влезает.",
            с -> ПроверкаГолод.голодный(с, 6.4, б -> {
                силы(б, 10.0);
                б.bag().setItem(0, new ItemStack(Items.COOKED_PORKCHOP, 8));
            })
        ),
        new Проверка.Пункт(
            "Найди еды: без сил",
            "Боря сыт, но очень устал. Вокруг коровы. Нажми R, «Попросить», «Найди еды». Через минуту сцена вернёт ему силы, будто он отдохнул: открой колесо снова и нажми «Найди еды» ещё раз.",
            "Первый раз отказывает: сил нет (фраза про усталость, лицо грустное), и никуда не идёт. В колесе «Найди еды» серая: «Боря устал». Через минуту кнопка снова белая; нажал — отвечает, что сходит, и идёт охотиться.",
            с -> ПроверкаГолод.голодный(с, 8.0, б -> {
                силы(б, 2.0);
                коровы(б);
                Проверка.через(1200, б2 -> {
                    силы(б2, 5.0);
                    McFriend.LOGGER.info("ПРОВЕРКА | б21: силы вернул, 5 — будто отдохнул");
                });
            })
        )
    );

    private ПроверкаБета21() {
    }

    private static Проверка.Сцена вДоме(Проверка.Сцена с, boolean дождь) {
        ServerLevel мир = с.мир;
        int x = ДОМИК.getX();
        int z = ДОМИК.getZ();
        int y = ПроверкаРоща.рельеф(мир, x, z);
        с.домик(ДОМИК);
        с.наМесте(new BlockPos(x - 1, y, z + 1), -135.0F);
        if (дождь) {
            погода(мир, true);
        }

        return с.потом(б -> {
            ПроверкаВторой.блоки(б, 0);
            ПроверкаГолод.сытость(б, 10.0);
            б.teleportTo(x + 1.5, y, z - 0.5);
            if (дождь) {
                Проверка.через(600, б2 -> погода((ServerLevel)б2.level(), false));
            }

            McFriend.LOGGER.info("ПРОВЕРКА | б21: Боря в домике {} {} {}, земли нет{}", x + 1, y, z - 1, дождь ? ", дождь 30 с" : "");
        });
    }

    private static Проверка.Сцена меч(Проверка.Сцена с) {
        if (OpenSkills.открыт("fight", "м2")) {
            OpenSkills.переключить("fight", "м2");
            McFriend.LOGGER.info("ПРОВЕРКА | б21: навык каменного меча (м2) закрыл");
        }

        с.ты.getInventory().setItem(с.ты.getInventory().selected, new ItemStack(Items.STONE_SWORD));
        return ПроверкаГолод.голодный(с, 10.0, б -> силы(б, 10.0)).заТобой();
    }

    private static void силы(BoryaEntity б, double сколько) {
        б.meters().set("энергия", сколько);
    }

    private static void коровы(BoryaEntity б) {
        ServerLevel мир = (ServerLevel)б.level();
        int[][] где = new int[][]{{-10, 2}, {-12, -4}, {-14, 6}, {-9, -8}, {-16, 0}};

        for (int[] к : где) {
            int x = б.getBlockX() + к[0];
            int z = б.getBlockZ() + к[1];
            int y = мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            EntityType.COW.spawn(мир, new BlockPos(x, y, z), MobSpawnType.COMMAND);
        }
    }

    private static void погода(ServerLevel мир, boolean льёт) {
        ServerLevel верх = мир.getServer().overworld();
        if (льёт) {
            верх.setWeatherParameters(0, 24000, true, false);
        } else {
            верх.setWeatherParameters(24000, 0, false, false);
            верх.setRainLevel(0.0F);
        }

        Проверка.погодаТебе(мир.getServer(), льёт);
        McFriend.LOGGER.info("ПРОВЕРКА | б21: дождь {}", льёт ? "пошёл" : "кончился");
    }
}
