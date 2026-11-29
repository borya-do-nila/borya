package net.donila.friend.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

@Environment(EnvType.CLIENT)
public final class ВерстакПризрак {
    private static final int АЛЬФА = 120;
    private static boolean ждёт;
    private static boolean печка;

    private ВерстакПризрак() {
    }

    public static void показ(boolean on, boolean печь) {
        ждёт = on;
        печка = печь;
    }

    public static void forget() {
        ждёт = false;
    }

    public static void render(WorldRenderContext context) {
        if (ждёт) {
            Minecraft mc = Minecraft.getInstance();
            ClientLevel мир = context.world();
            MultiBufferSource буферы = context.consumers();
            if (мир != null && буферы != null && mc.player != null && mc.hitResult instanceof BlockHitResult прицел && прицел.getType() == Type.BLOCK) {
                BlockPos клетка = мир.getBlockState(прицел.getBlockPos()).canBeReplaced()
                    ? прицел.getBlockPos()
                    : прицел.getBlockPos().relative(прицел.getDirection());
                BlockState верстак = (печка ? Blocks.FURNACE : Blocks.CRAFTING_TABLE).defaultBlockState();
                BakedModel модель = mc.getBlockRenderer().getBlockModel(верстак);
                Vec3 камера = context.camera().getPosition();
                PoseStack стопка = context.matrixStack();
                стопка.pushPose();
                стопка.translate(клетка.getX() - камера.x, клетка.getY() - камера.y, клетка.getZ() - камера.z);
                стопка.translate(0.5F, 0.5F, 0.5F);
                стопка.scale(0.996F, 0.996F, 0.996F);
                стопка.translate(-0.5F, -0.5F, -0.5F);
                VertexConsumer кисть = new ВерстакПризрак.Прозрачно(буферы.getBuffer(Sheets.translucentCullBlockSheet()), можно(мир, клетка));
                mc.getBlockRenderer()
                    .getModelRenderer()
                    .renderModel(стопка.last(), кисть, верстак, модель, 1.0F, 1.0F, 1.0F, LevelRenderer.getLightColor(мир, клетка), OverlayTexture.NO_OVERLAY);
                стопка.popPose();
            }
        }
    }

    private static boolean можно(ClientLevel мир, BlockPos p) {
        BlockState там = мир.getBlockState(p);
        return там.canBeReplaced() && там.getFluidState().isEmpty() && мир.getBlockState(p.below()).isFaceSturdy(мир, p.below(), Direction.UP)
            ? мир.getEntitiesOfClass(LivingEntity.class, new AABB(p), e -> e instanceof Player || e instanceof BoryaEntity).isEmpty()
            : false;
    }

    @Environment(EnvType.CLIENT)
    private record Прозрачно(VertexConsumer кисть, boolean можно) implements VertexConsumer {
        private int цвет(int a, int r, int g, int b) {
            int альфа = a * 120 / 255;
            return this.можно ? альфа << 24 | r << 16 | g << 8 | b : альфа << 24 | r << 16 | g * 2 / 5 << 8 | b * 2 / 5;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.кисть.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            int ц = this.цвет(a, r, g, b);
            this.кисть.setColor(ц >> 16 & 0xFF, ц >> 8 & 0xFF, ц & 0xFF, ц >>> 24);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.кисть.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            this.кисть.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            this.кисть.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            this.кисть.setNormal(x, y, z);
            return this;
        }

        @Override
        public void addVertex(float x, float y, float z, int цвет, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            this.кисть.addVertex(x, y, z, this.цвет(цвет >>> 24, цвет >> 16 & 0xFF, цвет >> 8 & 0xFF, цвет & 0xFF), u, v, overlay, light, nx, ny, nz);
        }
    }
}
