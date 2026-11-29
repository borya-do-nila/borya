package net.donila.friend.entity;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Teleport;
import net.donila.friend.task.Уход;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.minecraft.world.phys.Vec3;

public final class Появление extends SavedData {
    private static final String ИМЯ = "mcfriend_borya_appeared";
    private static final Factory<Появление> FACTORY = new Factory<>(Появление::new, Появление::load, null);
    private static final long ПЕРВЫЕ_ДНИ = 1L;
    public static boolean первыеДниНаСтенде;
    private static final boolean СТЕНД = System.getProperty("fabric-api.gametest") != null;
    private static final long НОВЫЙ_МИР = 1200L;
    private boolean решено;
    private static final Set<UUID> ЗАГРУЖЕНЫ = ConcurrentHashMap.newKeySet();

    public static boolean первыеДни(Level мир) {
        return (!СТЕНД || первыеДниНаСтенде) && мир.getDayTime() / 24000L < 1L;
    }

    private Появление() {
    }

    private static Появление load(CompoundTag тег, Provider реестры) {
        Появление память = new Появление();
        память.решено = тег.getBoolean("решено");
        return память;
    }

    @Override
    public CompoundTag save(CompoundTag тег, Provider реестры) {
        тег.putBoolean("решено", this.решено);
        return тег;
    }

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((связь, отправитель, сервер) -> вошёл(связь.getPlayer(), сервер));
        ServerPlayConnectionEvents.DISCONNECT.register((связь, сервер) -> ЗАГРУЖЕНЫ.remove(связь.getPlayer().getUUID()));
        PayloadTypeRegistry.playC2S().register(МирЗагружен.TYPE, МирЗагружен.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(МирЗагружен.TYPE, (знак, context) -> context.server().execute(() -> загрузился(context.player())));
    }

    public static void загрузился(ServerPlayer игрок) {
        if (игрок != null) {
            ЗАГРУЖЕНЫ.add(игрок.getUUID());
        }
    }

    static boolean загружен(Player игрок) {
        return ЗАГРУЖЕНЫ.contains(игрок.getUUID());
    }

    public static void поздороваться(BoryaEntity боря) {
        if (!Lines.знаем(Lines.ПЕРВАЯ_ФРАЗА)) {
            боря.поздороваться(false);
        } else {
            for (Player игрок : боря.level().players()) {
                if (игрок.isAlive()
                    && !игрок.isSpectator()
                    && загружен(игрок)
                    && Teleport.наЭкране(игрок, боря)
                    && Remark.сказать(боря, Lines.ПЕРВАЯ_ФРАЗА, null)) {
                    боря.поздороваться(false);
                    McFriend.LOGGER.info("Боря: новый мир — ты меня увидел, первая фраза");
                    return;
                }
            }
        }
    }

    private static void вошёл(ServerPlayer игрок, MinecraftServer сервер) {
        ЗАГРУЖЕНЫ.remove(игрок.getUUID());
        if (System.getProperty("fabric-api.gametest") == null) {
            ServerLevel мир = сервер.overworld();
            Появление память = мир.getDataStorage().computeIfAbsent(FACTORY, "mcfriend_borya_appeared");
            if (!память.решено) {
                память.решено = true;
                память.setDirty();
                if (мир.getGameTime() < 1200L && игрок.serverLevel() == мир) {
                    BoryaEntity боря = появиться(игрок);
                    if (боря != null) {
                        боря.поздороваться(true);
                    }
                }
            }
        }
    }

    public static BoryaEntity появиться(ServerPlayer игрок) {
        ServerLevel мир = игрок.serverLevel();
        if (Уход.ушёл(мир)) {
            McFriend.LOGGER.info("Боря: ушёл из этого мира навсегда — не появляюсь");
            return null;
        }

        BoryaEntity боря = ModEntities.BORYA.create(мир);
        if (боря == null) {
            return null;
        }

        боря.bag().setItem(35, new ItemStack(Items.DIRT, 64));
        боря.bag().setItem(36, new ItemStack(Items.DIRT, 64));
        боря.bag().setItem(27, КиркаХозяйки.новая());
        BlockPos я = игрок.blockPosition();
        BlockPos место = Spots.near(мир, Spots.of(мир), я, 2, 4, 4, 3, я, боря.getBbHeight());
        Vec3 где = Vec3.atBottomCenterOf(место != null ? место : я);
        float поворот = (float)(Math.atan2(игрок.getZ() - где.z, игрок.getX() - где.x) * 180.0 / Math.PI) - 90.0F;
        боря.moveTo(где.x, где.y, где.z, поворот, 0.0F);
        боря.setYHeadRot(поворот);
        боря.finalizeSpawn(мир, мир.getCurrentDifficultyAt(боря.blockPosition()), MobSpawnType.COMMAND, null);
        мир.addFreshEntity(боря);
        McFriend.LOGGER.info("Боря: новый мир — появился рядом с тобой, {}", боря.blockPosition().toShortString());
        return боря;
    }
}
