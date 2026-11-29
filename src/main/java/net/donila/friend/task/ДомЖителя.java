package net.donila.friend.task;

import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Structures;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class ДомЖителя {
    static final int ДАЛЬ_С_КНОПКОЙ = 32;
    static final int ДАЛЬ = 64;
    static final int ВЫШЕ_НИЖЕ = 4;
    static final double ЗЛЫЕ = 24.0;
    static final int ДОЙТИ = 300;
    static final int ВЕСЬ_С_КНОПКОЙ = 600;
    static final long НЕ_ИДТИ = 6000L;
    static final double К_ТЕБЕ_БЕГОМ = 32.0;

    private ДомЖителя() {
    }

    static boolean погода(ServerLevel мир) {
        return мир.isDay() && !Sleep.ночь(мир) && !мир.isRaining() && !мир.isThundering();
    }

    static boolean злыеРядом(ServerLevel мир, Vec3 где) {
        return !мир.getEntitiesOfClass(Mob.class, new AABB(где, где).inflate(24.0), м -> Enemies.злой(м) && м.distanceToSqr(где) <= 576.0).isEmpty();
    }

    static ДомЖителя.Сундук найти(BoryaEntity who, ServerLevel мир, boolean кнопка, Map<Long, Long> недостать, long сейчас) {
        if (погода(мир) && !злыеРядом(мир, who.position())) {
            недостать.values().removeIf(до -> до < сейчас);
            int даль = кнопка ? 32 : 64;
            HomeMemory.Дом дом = who.дом().дом();
            BlockPos я = who.blockPosition();
            Placed поставлено = Placed.of(мир);
            ДомЖителя.Сундук лучший = null;
            double ближе = (double)даль * даль;

            for (int cx = я.getX() - даль >> 4; cx <= я.getX() + даль >> 4; cx++) {
                for (int cz = я.getZ() - даль >> 4; cz <= я.getZ() + даль >> 4; cz++) {
                    LevelChunk кусок = мир.getChunkSource().getChunkNow(cx, cz);
                    if (кусок != null) {
                        for (BlockEntity ящикВМире : кусок.getBlockEntities().values()) {
                            if (ящикВМире instanceof ChestBlockEntity) {
                                BlockPos p = ящикВМире.getBlockPos();
                                double d = who.distanceToSqr(Vec3.atCenterOf(p));
                                if (Math.abs(p.getY() - я.getY()) <= 4
                                    && !(d > ближе)
                                    && !недостать.containsKey(p.asLong())
                                    && !Box.trapped(мир, p)
                                    && (дом == null || !BoryaBed.вДоме(дом, p))
                                    && who.шахта().можноТуда(who, p)
                                    && Structures.естьЧасть(мир, p)) {
                                    Structures.Постройка чья = Structures.какая(мир, p);
                                    if (чья != null && "деревня".equals(чья.группа()) && !злыеРядом(мир, Vec3.atCenterOf(p))) {
                                        if (ящикВМире instanceof RandomizableContainer добыча) {
                                            добыча.unpackLootTable(null);
                                        }

                                        Container ящик = Box.at(мир, p);
                                        if (ящик != null && Box.has(ящик, Поесть::можноСамому)) {
                                            лучший = new ДомЖителя.Сундук(p.immutable(), поставлено.есть(p));
                                            ближе = d;
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            return лучший;
        } else {
            return null;
        }
    }

    static void кТебе(BoryaEntity who) {
        Player ты = who.level().getNearestPlayer(who.getX(), who.getY(), who.getZ(), -1.0, кто -> EntitySelector.NO_SPECTATORS.test(кто) && кто.isAlive());
        if (ты != null && who.distanceTo(ты) > 32.0 && Teleport.поближе(who, ты)) {
            McFriend.LOGGER.info("Боря: в деревне злой, а ты далеко — к тебе, незаметно");
        }
    }

    record Сундук(BlockPos где, boolean твой) {
    }
}
