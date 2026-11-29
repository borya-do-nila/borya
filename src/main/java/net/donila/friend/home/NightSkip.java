package net.donila.friend.home;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Sleep;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.entity.EntityTypeTest;

public final class NightSkip {
    static final int НАДПИСЬ_КАЖДЫЕ = 20;
    public static final String ИДЁТ = "mcfriend.sleep.borya_going";
    public static final String ЗАСЫПАЕТ = "mcfriend.sleep.borya_falling_asleep";
    public static final String ЗЛИТСЯ = "mcfriend.sleep.borya_angry";
    public static final String НЕ_НАШЁЛ = "mcfriend.sleep.borya_no_bed";
    public static volatile String надпись;
    public static volatile long надписьКогда = -1L;

    private NightSkip() {
    }

    public static boolean можно(ServerLevel мир) {
        List<? extends BoryaEntity> бори = мир.getEntities(EntityTypeTest.forClass(BoryaEntity.class), LivingEntity::isAlive);
        if (бори.isEmpty()) {
            return true;
        }

        boolean спятВсе = true;

        for (BoryaEntity боря : бори) {
            if (!Sleep.спитДолго(боря) && !боря.вОбмороке()) {
                спятВсе = false;
            }
        }

        if (спятВсе) {
            return true;
        }

        if (мир.getGameTime() % 20L == 0L) {
            boolean ненашёл = false;
            boolean идёт = false;
            boolean злится = false;

            for (BoryaEntity боря : бори) {
                if (!Sleep.спитДолго(боря) && !боря.isSleeping() && !боря.вОбмороке()) {
                    if (мир.getGameTime() < боря.обиделсяДо()) {
                        злится = true;
                    } else {
                        боря.кровать().проверить(боря);
                        if (Sleep.идётСпать(боря)) {
                            идёт = true;
                        } else {
                            ненашёл = true;
                        }
                    }
                }
            }

            String ключ = злится
                ? "mcfriend.sleep.borya_angry"
                : (ненашёл ? "mcfriend.sleep.borya_no_bed" : (идёт ? "mcfriend.sleep.borya_going" : "mcfriend.sleep.borya_falling_asleep"));
            Component текст = Component.translatable(ключ);

            for (ServerPlayer игрок : мир.players()) {
                if (игрок.isSleeping()) {
                    игрок.displayClientMessage(текст, true);
                }
            }

            надпись = ключ;
            надписьКогда = мир.getGameTime();
        }

        return false;
    }
}
