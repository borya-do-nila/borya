package net.donila.friend.debug;

import java.lang.reflect.Field;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.OwnLoading;
import net.donila.friend.mind.Settings;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ПроверкаДвенадцатое {
    static final int ПОЛЕ_X = 4780;
    static final int ПОЛЕ_Z = -3100;
    static final int СУША_X = 4604;
    static final int СУША_Z = -2876;
    static final int ДАЛЬ_X = 4366;
    static final int ДАЛЬ_Z = -2888;
    static final int У_МОРЯ_X = 1785;
    static final int У_МОРЯ_Z = -626;
    static final int ОЗЕРО_X = 4600;
    static final int ОЗЕРО_Z = -3150;
    static final BlockPos ДЕРЕВО = new BlockPos(1803, 70, -835);
    public static final List<Проверка.Пункт> ПУНКТЫ = List.of(
        new Проверка.Пункт(
            "Проверка: еда от тебя, пока ищет зверя",
            "Боря голоден и ищет зверя, зверей вокруг нет. У тебя 4 жареные курицы. Подойди к Боре, пока он ищет, и кинь ему одну (Q), глядя на него, хоть на бегу.",
            "Бросает искать, идёт к курице и сразу берёт её, благодарит и ест. Пока ты не кинул, ходит по округе, ищет зверя.",
            с -> ПроверкаГолод.голодный(с, 4.0, б -> тебе(с, new ItemStack(Items.COOKED_CHICKEN, 4)))
        ),
        new Проверка.Пункт(
            "Проверка: долго шёл к тебе",
            "Боря в 70 блоках к западу от тебя и будто уже 10 минут идёт к тебе. «Иди за мной» включена. Стой на месте и жди, пока он дойдёт.",
            "Идёт к тебе (может незаметно появиться поближе). Подойдя, радостно говорит, что долго шёл, например «Наконец-то мы вместе! Я так скучал.». Один раз.",
            с -> с.поле(4780, -3100, 70).заТобой().через(5, б -> б.разлука().врозь(12040L))
        ),
        new Проверка.Пункт(
            "Проверка: под деревом после дождя",
            "Боря под тем самым деревом из игры, на острове. Ты на берегу в 210 блоках к югу. Идёт дождь, «Иди за мной» включена. Через 15 секунд дождь кончится. Открой окно на H и смотри.",
            "Кончился дождь, и Боря сразу выходит из-под дерева и идёт к тебе, дальше плывёт: в окне «Где он: в N блоках от тебя», и N становится меньше. На месте не стоит.",
            ПроверкаДвенадцатое::подДеревом
        ),
        new Проверка.Пункт(
            "Проверка: окно H, Боря издалека",
            "Боря в 240 блоках к западу и идёт к тебе, «Иди за мной» включена. Открой окно на H и смотри минуту.",
            "Боря в окне идёт ровно, без рывков. Голова смотрит туда, куда он идёт, а не в твою сторону. В рамке «Где он: в N блоках от тебя», N становится меньше.",
            с -> далеко(с).заТобой().через(3, ПроверкаДвенадцатое::неБылРядом)
        ),
        new Проверка.Пункт(
            "Проверка: окно H, Боря под водой",
            "Боря нырнул в озеро прямо у тебя. Сразу открой окно на H. Пока он глубоко, камера окна под водой; у поверхности опусти её мышью.",
            "Камера окна под водой: всё в синей дымке цвета воды, как в игре, видно ближе, неба нет. Сперва темнее и гуще, через несколько секунд светлее, как у тебя, когда ныряешь. Борю видно. Камера над водой: Борю видно сквозь воду, круглой дыры в воде нет.",
            с -> с.уОзера(4600, -3150).через(10, б -> {
                int y = рельеф(с.мир, 4600, -3150);
                б.teleportTo(4600.5, y - 4, -3155.5);
            })
        ),
        new Проверка.Пункт(
            "Проверка: окно H, вещи рядом с Борей",
            "Боря рядом и ждёт. Вокруг него вещи на земле, стрела, лодка, вагонетка и шарики опыта. Открой окно на H, покрути камеру мышью.",
            "В окне видно и вещи на земле (крутятся), и стрелу, и лодку, и вагонетку, и шарики опыта. Мир в окне виден дальше, чем раньше: до 30 блоков от Бори, потом дымка.",
            с -> рядом(с, 6).подождиМеня().через(20, ПроверкаДвенадцатое::вещиВокруг)
        ),
        new Проверка.Пункт(
            "Проверка: окно H, вещи у Бори издалека",
            "Боря в 240 блоках к западу, ждёт на месте, вокруг него вещи на земле, стрела, лодка, вагонетка и шарики опыта. Открой окно на H.",
            "Всё то же видно и издалека: вещи на земле, стрела, лодка, вагонетка, шарики опыта; Боря стоит ровно, без рывков.",
            с -> далеко(с).подождиМеня().через(40, ПроверкаДвенадцатое::вещиВокруг)
        ),
        new Проверка.Пункт(
            "Проверка: окно H, частицы рядом",
            "Боря рядом и ждёт, в двух шагах от него горит костёр. В руке у тебя лопата. Открой окно на H, посмотри на дым, потом закрой окно, вскопай пару блоков земли рядом с Борей и снова открой окно.",
            "В окне виден дым костра. Когда копаешь рядом с Борей, в окне видно, как летят крошки земли (открой окно сразу после удара).",
            с -> рядом(с, 4).подождиМеня().вРуку(Items.IRON_SHOVEL).через(20, ПроверкаДвенадцатое::костёр)
        ),
        new Проверка.Пункт(
            "Проверка: окно H, частицы у Бори издалека",
            "Боря в 240 блоках к западу, ты будто отпустил его там кнопкой «Можешь не ходить за мной». У него мало земли, дома нет: он копает себе землю тут же. Открой окно на H и смотри, пока копает.",
            "Видно, как от его лопаты летят крошки земли, и они не чёрные. Пузыри и брызги в воде издалека пока не видны: их игра делает у себя, сервер про них не знает.",
            с -> рядом(с, 6).потом(б -> {
                вдаль(с.мир, б, 4366, -2888);
                ПроверкаВторой.блоки(б, 5);
                б.запасБлоков().отпустил();
                неБылРядом(б);
                б.запасБлоков().тик(б);
            })
        )
    );

    private ПроверкаДвенадцатое() {
    }

    static void костёр(BoryaEntity б) {
        if (б.level() instanceof ServerLevel мир) {
            BlockPos var3 = BlockPos.containing(б.getX() + 2.0, б.getY(), б.getZ());
            мир.setBlock(var3, Blocks.CAMPFIRE.defaultBlockState(), 3);
        }
    }

    private static Проверка.Сцена далеко(Проверка.Сцена с) {
        return рядом(с, 6).потом(б -> вдаль(с.мир, б, 4366, -2888));
    }

    private static Проверка.Сцена рядом(Проверка.Сцена с, int даль) {
        прибрать(с.мир, 4601, -2876);
        прибрать(с.мир, 4366, -2888);
        return с.поле(4604, -2876, даль);
    }

    static void прибрать(ServerLevel мир, int x, int z) {
        мир.getChunk(x >> 4, z >> 4);
        AABB вокруг = new AABB(x - 12, мир.getMinBuildHeight(), z - 12, x + 12, мир.getMaxBuildHeight(), z + 12);

        for (Entity е : мир.getEntitiesOfClass(
            Entity.class,
            вокруг,
            еx -> еx instanceof ItemEntity || еx instanceof Arrow || еx instanceof Boat || еx instanceof AbstractMinecart || еx instanceof ExperienceOrb
        )) {
            е.discard();
        }

        for (int dx = -10; dx <= 10; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                int cx = x + dx;
                int cz = z + dz;
                int было = мир.getChunkSource().getGenerator().getBaseHeight(cx, cz, Types.OCEAN_FLOOR_WG, мир, мир.getChunkSource().randomState());
                int стало = рельеф(мир, cx, cz);

                for (int y = стало - 1; y <= стало + 1; y++) {
                    BlockPos p = new BlockPos(cx, y, cz);
                    if (мир.getBlockState(p).is(Blocks.CAMPFIRE)) {
                        мир.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                    }
                }

                for (int y = рельеф(мир, cx, cz); y < было; y++) {
                    мир.setBlock(new BlockPos(cx, y, cz), y == было - 1 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.DIRT.defaultBlockState(), 3);
                }
            }
        }
    }

    static void вдаль(ServerLevel мир, BoryaEntity б, int x, int z) {
        мир.getChunk(x >> 4, z >> 4);
        б.teleportTo(x + 0.5, рельеф(мир, x, z), z + 0.5);
        б.setDeltaMovement(Vec3.ZERO);
        разбудить(мир, б);
    }

    static void разбудить(ServerLevel мир, BoryaEntity б) {
        ChunkPos кусок = б.chunkPosition();

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                мир.getChunk(кусок.x + dx, кусок.z + dz);
            }
        }

        мир.getChunkSource().addRegionTicket(OwnLoading.БУДИЛЬНИК, кусок, Settings.get().ownLoading(), кусок);
    }

    private static void подДеревом(Проверка.Сцена с) {
        ServerLevel мир = с.мир;
        мир.getChunk(ДЕРЕВО.getX() >> 4, ДЕРЕВО.getZ() >> 4);
        мир.getChunk(111, -40);
        с.наМесте(new BlockPos(1785, рельеф(мир, 1785, -626), -626), 180.0F);
        мир.setWeatherParameters(0, 300, true, false);
        с.заТобой().потом(б -> {
            б.teleportTo(ДЕРЕВО.getX() + 0.5, ДЕРЕВО.getY(), ДЕРЕВО.getZ() + 0.5);
            неБылРядом(б);
            разбудить(мир, б);
        });
    }

    static void вещиВокруг(BoryaEntity б) {
        if (б.level() instanceof ServerLevel мир) {
            double var12 = б.getX();
            double z = б.getZ();
            int y = рельеф(мир, (int)Math.floor(var12), (int)Math.floor(z));
            ItemStack[] вещи = new ItemStack[]{
                new ItemStack(Items.COOKED_BEEF, 3), new ItemStack(Items.IRON_INGOT, 2), new ItemStack(Items.ROTTEN_FLESH), new ItemStack(Items.BONE, 2)
            };

            for (int стрела = 0; стрела < вещи.length; стрела++) {
                double угол = стрела * Math.PI / 2.0;
                ItemEntity вещь = new ItemEntity(мир, var12 + 3.0 * Math.cos(угол), y + 0.5, z + 3.0 * Math.sin(угол), вещи[стрела], 0.0, 0.1, 0.0);
                вещь.setPickUpDelay(12000);
                мир.addFreshEntity(вещь);
            }

            Arrow стрела = new Arrow(EntityType.ARROW, мир);
            стрела.setPos(var12 - 4.0, y + 3.0, z + 1.0);
            стрела.setDeltaMovement(0.0, -1.0, 0.0);
            мир.addFreshEntity(стрела);
            Boat лодка = EntityType.BOAT.create(мир);
            if (лодка != null) {
                лодка.moveTo(var12 + 5.0, y, z - 3.0, 30.0F, 0.0F);
                мир.addFreshEntity(лодка);
            }

            Minecart вагонетка = EntityType.MINECART.create(мир);
            if (вагонетка != null) {
                вагонетка.moveTo(var12 - 5.0, y, z - 3.0, 0.0F, 0.0F);
                мир.addFreshEntity(вагонетка);
            }

            for (int i = 0; i < 4; i++) {
                мир.addFreshEntity(new ExperienceOrb(мир, var12 + 1.5 - i, y + 0.3, z + 4.0, 3 + i * 5));
            }
        }
    }

    static void неБылРядом(BoryaEntity б) {
        try {
            Field поле = BoryaEntity.class.getDeclaredField("былРядом");
            поле.setAccessible(true);
            поле.setBoolean(б, false);
        } catch (ReflectiveOperationException e) {
            McFriend.LOGGER.warn("ПРОВЕРКА | былРядом не снять: {}", e.toString());
        }
    }

    private static void тебе(Проверка.Сцена с, ItemStack что) {
        с.ты.getInventory().add(что);
    }

    private static int рельеф(ServerLevel мир, int x, int z) {
        return мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }
}
