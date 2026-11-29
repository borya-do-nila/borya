package net.donila.friend.task;

import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;
import net.minecraft.world.phys.Vec3;

public final class Уход extends SavedData {
    public static final boolean ВКЛЮЧЁН = true;
    static final int ЧАСТИЦ = 320;
    private static final String ИМЯ = "mcfriend_borya_left";
    private static final Factory<Уход> FACTORY = new Factory<>(Уход::new, Уход::load, null);
    private boolean ушёл;

    private Уход() {
    }

    private static Уход load(CompoundTag тег, Provider реестры) {
        Уход у = new Уход();
        у.ушёл = тег.getBoolean("ушёл");
        return у;
    }

    @Override
    public CompoundTag save(CompoundTag тег, Provider реестры) {
        тег.putBoolean("ушёл", this.ушёл);
        return тег;
    }

    private static Уход of(MinecraftServer сервер) {
        return сервер.overworld().getDataStorage().computeIfAbsent(FACTORY, "mcfriend_borya_left");
    }

    public static boolean ушёл(Level мир) {
        return мир instanceof ServerLevel с && of(с.getServer()).ушёл;
    }

    public static void забытьДляПроверки(ServerLevel мир) {
        Уход у = of(мир.getServer());
        у.ушёл = false;
        у.setDirty();
    }

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((сущность, мир) -> {
            if (сущность instanceof BoryaEntity && ушёл(мир)) {
                McFriend.LOGGER.info("Боря: он ушёл из этого мира навсегда — не появляется");
                сущность.discard();
            }
        });
    }

    static void предупредить(BoryaEntity who, Player ты) {
        McFriend.LOGGER.info("Боря: замуровал — ты снова заложил проход: предупреждаю");
        who.bubble().замолчать();
        if (ты != null) {
            who.ворчать(Lines.ЗАМУРОВАН_ПРЕДУПРЕЖДАЮ, Set.of(), ты);
            ты.sendSystemMessage(Component.translatable("mcfriend.walled.warn").withStyle(ChatFormatting.RED));
        } else {
            who.ворчатьНеГлядя(Lines.ЗАМУРОВАН_ПРЕДУПРЕЖДАЮ);
        }
    }

    static void сказатьПрощай(BoryaEntity who, Player ты) {
        who.bubble().замолчать();
        if (ты != null) {
            who.ворчать(Lines.ЗАМУРОВАН_УХОЖУ, Set.of(), ты);
        } else {
            who.ворчатьНеГлядя(Lines.ЗАМУРОВАН_УХОЖУ);
        }
    }

    static void уйти(BoryaEntity who, ServerLevel мир) {
        if (!who.isRemoved()) {
            Vec3 где = who.position();
            мир.sendParticles(ParticleTypes.PORTAL, где.x, где.y + who.getBbHeight() * 0.5, где.z, 320, 0.6, who.getBbHeight() * 0.5, 0.6, 0.8);
            мир.playSound(null, где.x, где.y, где.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 1.0F, 1.0F);
            LightningBolt молния = EntityType.LIGHTNING_BOLT.create(мир);
            if (молния != null) {
                молния.moveTo(где.x, где.y, где.z);
                мир.addFreshEntity(молния);
            }

            for (ServerPlayer игрок : мир.getServer().getPlayerList().getPlayers()) {
                игрок.sendSystemMessage(Component.translatable("mcfriend.walled.left").withStyle(ChatFormatting.RED));
            }

            Уход у = of(мир.getServer());
            у.ушёл = true;
            у.setDirty();
            McFriend.LOGGER.info("Боря: ушёл из этого мира навсегда, у {} {} {}", Math.round(где.x), Math.round(где.y), Math.round(где.z));
            who.discard();
        }
    }
}
