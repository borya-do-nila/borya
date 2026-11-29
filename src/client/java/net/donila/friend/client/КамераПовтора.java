package net.donila.friend.client;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Environment(EnvType.CLIENT)
public final class КамераПовтора {
    private static boolean вкл;
    private static double даль = 6.0;

    private КамераПовтора() {
    }

    public static void init() {
        ClientCommandRegistrationCallback.EVENT
            .register(
                (команды, среда) -> команды.register(
                    ClientCommandManager.literal("камера")
                        .executes(
                            с -> {
                                вкл = !вкл;
                                с.getSource()
                                    .sendFeedback(
                                        Component.literal(
                                            вкл
                                                ? "Камера за Ходоком: вкл, " + (int)даль + " бл. Режим наблюдателя: /gamemode spectator"
                                                : "Камера за Ходоком: выкл"
                                        )
                                    );
                                return 1;
                            }
                        )
                        .then(ClientCommandManager.argument("даль", DoubleArgumentType.doubleArg(2.0, 40.0)).executes(с -> {
                            даль = DoubleArgumentType.getDouble(с, "даль");
                            вкл = true;
                            с.getSource().sendFeedback(Component.literal("Камера за Ходоком: вкл, " + (int)даль + " бл"));
                            return 1;
                        }))
                )
            );
        ClientTickEvents.END_CLIENT_TICK.register(КамераПовтора::тик);
    }

    private static void тик(Minecraft mc) {
        if (вкл && mc.player != null && mc.level != null) {
            Entity актёр = null;
            double ближе = Double.MAX_VALUE;

            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof WalkerEntity && !(e instanceof BoryaEntity)) {
                    double д = e.distanceToSqr(mc.player);
                    if (д < ближе) {
                        ближе = д;
                        актёр = e;
                    }
                }
            }

            if (актёр != null) {
                Vec3 середина = актёр.position().add(0.0, актёр.getBbHeight() * 0.8, 0.0);
                Vec3 глаза = середина.subtract(mc.player.getLookAngle().scale(даль));
                mc.player.setPos(глаза.x, глаза.y - mc.player.getEyeHeight(), глаза.z);
                mc.player.setDeltaMovement(Vec3.ZERO);
            }
        }
    }
}
