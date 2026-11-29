package net.donila.friend.client;

import net.donila.friend.entity.МирЗагружен;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

@Environment(EnvType.CLIENT)
public final class МирЗагруженКлиент {
    private static Object сказано;

    private МирЗагруженКлиент() {
    }

    public static void тик(Minecraft игра) {
        if (игра.player == null || игра.level == null) {
            сказано = null;
        } else if (сказано != игра.level && игра.screen == null && ClientPlayNetworking.canSend(МирЗагружен.TYPE)) {
            сказано = игра.level;
            ClientPlayNetworking.send(new МирЗагружен());
        }
    }
}
