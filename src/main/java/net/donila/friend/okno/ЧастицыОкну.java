package net.donila.friend.okno;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class ЧастицыОкну {
    static final double У_БОРИ = 30.0;
    static final double ИГРА_ЧАСТИЦЫ = 32.0;
    static final double ИГРА_СОБЫТИЯ = 64.0;

    private ЧастицыОкну() {
    }

    public static <T extends ParticleOptions> void частицы(
        ServerLevel мир, T что, double x, double y, double z, int сколько, double dx, double dy, double dz, double скорость
    ) {
        for (ServerPlayer игрок : мир.players()) {
            if (смотрит(игрок, мир, x, y, z, 32.0)) {
                игрок.connection.send(new ClientboundLevelParticlesPacket(что, true, x, y, z, (float)dx, (float)dy, (float)dz, (float)скорость, сколько));
            }
        }
    }

    public static void событие(ServerLevel мир, int вид, BlockPos где, int данные) {
        for (ServerPlayer игрок : мир.players()) {
            if (смотрит(игрок, мир, где.getX() + 0.5, где.getY() + 0.5, где.getZ() + 0.5, 64.0)) {
                игрок.connection.send(new ClientboundLevelEventPacket(вид, где, данные, false));
            }
        }
    }

    private static boolean смотрит(ServerPlayer игрок, ServerLevel мир, double x, double y, double z, double играШлёт) {
        return игрок.containerMenu instanceof ОкноБори окно && окно.чей() instanceof BoryaEntity боря && боря.level() == мир
            ? боря.distanceToSqr(x, y, z) <= 900.0 && игрок.distanceToSqr(x, y, z) > играШлёт * играШлёт && МирВокругБори.видноБоре(боря, x, y, z)
            : false;
    }
}
