package net.donila.friend.client;

import net.donila.friend.move.Breaking;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;

@Environment(EnvType.CLIENT)
public final class ChiselRenderer {
    private static boolean showing;

    private ChiselRenderer() {
    }

    public static void showing(boolean on) {
        showing = on;
    }

    public static void render(WorldRenderContext context) {
        if (showing) {
            Minecraft client = Minecraft.getInstance();
            if (client.level != null && client.player != null && client.hitResult instanceof BlockHitResult hit && client.hitResult.getType() == Type.BLOCK) {
                BlockPos pos = hit.getBlockPos();
                BlockState state = client.level.getBlockState(pos);
                if (!state.isAir()) {
                    double ticks = Breaking.ticks(client.level, pos, state, client.player);
                    String line = ticks >= 1000000.0 ? "не сломать" : String.format("%.1f тика · %.2f сек", ticks, ticks / 20.0);
                    double top = state.getShape(client.level, pos).isEmpty() ? 1.0 : state.getShape(client.level, pos).max(Axis.Y);
                    DebugRenderer.renderFloatingText(
                        context.matrixStack(), context.consumers(), line, pos.getX() + 0.5, pos.getY() + top + 0.55, pos.getZ() + 0.5, -1, 0.012F
                    );
                }
            }
        }
    }
}
