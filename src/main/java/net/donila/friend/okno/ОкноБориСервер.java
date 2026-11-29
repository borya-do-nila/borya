package net.donila.friend.okno;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.task.Task;
import net.donila.friend.task.Вернуть;
import net.donila.friend.task.ДругойМир;
import net.donila.friend.task.Получил;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.Items;

public final class ОкноБориСервер {
    static final int ЧАСТО = 10;
    static final int МИР = 5;

    private ОкноБориСервер() {
    }

    public static void register() {
        ОкноБори.ТИП.getClass();
        PayloadTypeRegistry.playC2S().register(ОкноБориОткрыть.TYPE, ОкноБориОткрыть.CODEC);
        PayloadTypeRegistry.playS2C().register(ОкноБориСостояние.TYPE, ОкноБориСостояние.CODEC);
        PayloadTypeRegistry.playS2C().register(ОкноБориФигура.TYPE, ОкноБориФигура.CODEC);
        PayloadTypeRegistry.playS2C().register(ОкноБориМир.TYPE, ОкноБориМир.CODEC);
        PayloadTypeRegistry.playS2C().register(ОкноБориСущества.TYPE, ОкноБориСущества.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ОкноБориОткрыть.TYPE, (просьба, context) -> context.server().execute(() -> открыть(context.player())));
        ServerTickEvents.END_SERVER_TICK.register(ОкноБориСервер::тик);
    }

    public static BoryaEntity чей(ServerPlayer игрок) {
        BoryaEntity тут = игрок.serverLevel()
            .getEntities(ModEntities.BORYA, б -> б.isAlive())
            .stream()
            .min(Comparator.comparingDouble(игрок::distanceToSqr))
            .orElse(null);
        if (тут == null && !ДругойМир.верхний(игрок.serverLevel())) {
            for (ServerLevel мир : игрок.server.getAllLevels()) {
                if (тут == null && ДругойМир.верхний(мир)) {
                    тут = мир.getEntities(ModEntities.BORYA, б -> б.isAlive()).stream().findFirst().orElse(null);
                }
            }
        }

        return тут;
    }

    static void открыть(ServerPlayer игрок) {
        BoryaEntity боря = чей(игрок);
        if (боря == null) {
            игрок.displayClientMessage(Component.literal("Бори в этом мире нет"), true);
        } else {
            игрок.openMenu(new SimpleMenuProvider((id, твой, кто) -> new ОкноБори(id, твой, боря), Component.literal("Боря")));
            ServerPlayNetworking.send(игрок, ОкноБориСостояние.из(боря));
            ServerPlayNetworking.send(игрок, ОкноБориФигура.из(боря));
            ServerPlayNetworking.send(игрок, ОкноБориСущества.из(боря));
            if (игрок.containerMenu instanceof ОкноБори окно) {
                послатьМир(игрок, окно);
            }
        }
    }

    static void послатьМир(ServerPlayer игрок, ОкноБори окно) {
        ОкноБориМир мир = окно.чей() == null ? null : МирВокругБори.что(окно.мир, окно.чей());
        if (мир != null) {
            ServerPlayNetworking.send(игрок, мир);
        }
    }

    static Set<Integer> вРуках(BoryaEntity боря) {
        Set<Integer> заняты = new HashSet<>();
        int правая = МешокБори.своя(боря.getMainHandItem());
        if (правая >= 0 && правая != 35) {
            заняты.add(правая);
        }

        Task дело = боря.tasks().current();
        if (боря.getOffhandItem().is(Items.SHIELD) && !(дело instanceof Получил) && !(дело instanceof Вернуть)) {
            заняты.add(34);
        }

        return заняты;
    }

    static void тик(MinecraftServer сервер) {
        for (ServerPlayer игрок : сервер.getPlayerList().getPlayers()) {
            if (игрок.containerMenu instanceof ОкноБори окно && окно.чей() != null) {
                ServerPlayNetworking.send(игрок, ОкноБориФигура.из(окно.чей()));
                ServerPlayNetworking.send(игрок, ОкноБориСущества.из(окно.чей()));
            }
        }

        if (сервер.getTickCount() % 5 == 0) {
            for (ServerPlayer игрок : сервер.getPlayerList().getPlayers()) {
                if (игрок.containerMenu instanceof ОкноБори окно) {
                    послатьМир(игрок, окно);
                }
            }
        }

        if (сервер.getTickCount() % 10 == 0) {
            for (ServerLevel мир : сервер.getAllLevels()) {
                for (BoryaEntity боря : мир.getEntities(ModEntities.BORYA, б -> б.isAlive())) {
                    if (боря.bag() instanceof МешокБори мешок) {
                        мешок.прибрать(вРуках(боря));
                    }
                }
            }

            for (ServerPlayer игрок : сервер.getPlayerList().getPlayers()) {
                if (игрок.containerMenu instanceof ОкноБори окно && окно.чей() != null) {
                    ServerPlayNetworking.send(игрок, ОкноБориСостояние.из(окно.чей()));
                }
            }
        }
    }
}
