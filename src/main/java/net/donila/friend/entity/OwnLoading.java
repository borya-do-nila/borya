package net.donila.friend.entity;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.donila.friend.McFriend;
import net.donila.friend.mind.Settings;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;

public final class OwnLoading extends SavedData {
    private static final String ИМЯ = "mcfriend_own_loading";
    public static final Factory<OwnLoading> FACTORY = new Factory<>(OwnLoading::new, OwnLoading::load, null);
    public static final TicketType<ChunkPos> БИЛЕТ = TicketType.create("mcfriend_borya", Comparator.comparingLong(ChunkPos::toLong));
    private static final int БУДИТЬ = 1200;
    public static final TicketType<ChunkPos> БУДИЛЬНИК = TicketType.create("mcfriend_borya_wake", Comparator.comparingLong(ChunkPos::toLong), 1200);
    private final Map<UUID, Long> где = new HashMap<>();

    public static OwnLoading of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "mcfriend_own_loading");
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(OwnLoading::разбудить);
    }

    private static void разбудить(MinecraftServer server) {
        int радиус = Settings.get().ownLoading();

        for (ServerLevel level : server.getAllLevels()) {
            for (Entry<UUID, Long> е : of(level).где.entrySet()) {
                ChunkPos кусок = new ChunkPos(е.getValue());
                level.getChunkSource().addRegionTicket(БУДИЛЬНИК, кусок, радиус, кусок);
                McFriend.LOGGER.info("Своя прогрузка: бужу место Бори {} в {}, кусок {}", е.getKey(), level.dimension().location(), кусок);
            }
        }
    }

    static void держать(BoryaEntity боря) {
        ServerLevel level = (ServerLevel)боря.level();
        ChunkPos здесь = боря.chunkPosition();
        int радиус = Settings.get().ownLoading();
        if (!здесь.equals(боря.билетГде) || радиус != боря.билетРадиус) {
            ServerChunkCache куски = level.getChunkSource();
            куски.addRegionTicket(БИЛЕТ, здесь, радиус, здесь);
            if (боря.билетГде != null) {
                куски.removeRegionTicket(БИЛЕТ, боря.билетГде, боря.билетРадиус, боря.билетГде);
            }

            боря.билетГде = здесь;
            боря.билетРадиус = радиус;
            OwnLoading данные = of(level);
            данные.где.put(боря.getUUID(), здесь.toLong());
            данные.setDirty();
        }
    }

    static void отпустить(BoryaEntity боря, RemovalReason почему) {
        ServerLevel level = (ServerLevel)боря.level();
        if (боря.билетГде != null) {
            level.getChunkSource().removeRegionTicket(БИЛЕТ, боря.билетГде, боря.билетРадиус, боря.билетГде);
            боря.билетГде = null;
        }

        if (почему != RemovalReason.UNLOADED_TO_CHUNK && почему != RemovalReason.UNLOADED_WITH_PLAYER) {
            OwnLoading данные = of(level);
            if (данные.где.remove(боря.getUUID()) != null) {
                данные.setDirty();
            }
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, Provider registries) {
        CompoundTag все = new CompoundTag();

        for (Entry<UUID, Long> е : this.где.entrySet()) {
            все.putLong(е.getKey().toString(), е.getValue());
        }

        tag.put("borya", все);
        return tag;
    }

    public static OwnLoading load(CompoundTag tag, Provider registries) {
        OwnLoading данные = new OwnLoading();
        CompoundTag все = tag.getCompound("borya");

        for (String ключ : все.getAllKeys()) {
            try {
                данные.где.put(UUID.fromString(ключ), все.getLong(ключ));
            } catch (IllegalArgumentException var7) {
            }
        }

        return данные;
    }
}
