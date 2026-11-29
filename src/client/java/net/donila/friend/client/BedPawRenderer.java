package net.donila.friend.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.donila.friend.McFriend;
import net.donila.friend.home.BoryaBeds;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;

@Environment(EnvType.CLIENT)
public final class BedPawRenderer {
    private static final ResourceLocation ЛАПКА = McFriend.id("textures/block/borya_paw.png");
    private static final float ПИКСЕЛЬ = 0.015625F;
    static final float ШИРЕ = 0.375F;
    static final float ДЛИНЕ = 0.328125F;
    static final float ОТ_ИЗГОЛОВЬЯ = 0.1015625F;
    static final float ВЫСОТА = 0.5665F;
    private static final double ВИДНО = 48.0;
    private static long[] кровати = new long[0];

    private BedPawRenderer() {
    }

    public static void accept(BoryaBeds пакет) {
        кровати = пакет.heads();
    }

    public static void forget() {
        кровати = new long[0];
    }

    static float[][] углы(Direction смотрит) {
        float кИзголовьюX = смотрит.getStepX();
        float кИзголовьюZ = смотрит.getStepZ();
        float поперёкX = -кИзголовьюZ;
        float поперёкZ = кИзголовьюX;
        float[][] текстура = new float[][]{{0.0F, 0.0F}, {1.0F, 0.0F}, {1.0F, 1.0F}, {0.0F, 1.0F}};
        float[][] углы = new float[4][];

        for (int i = 0; i < 4; i++) {
            float поперёк = (текстура[i][0] - 0.5F) * 0.375F;
            float отИзголовья = 0.1015625F + текстура[i][1] * 0.328125F;
            float x = 0.5F + кИзголовьюX * (0.5F - отИзголовья) + поперёкX * поперёк;
            float z = 0.5F + кИзголовьюZ * (0.5F - отИзголовья) + поперёкZ * поперёк;
            углы[i] = new float[]{x, z, текстура[i][0], текстура[i][1]};
        }

        return углы;
    }

    public static void render(WorldRenderContext context) {
        if (кровати.length != 0) {
            ClientLevel мир = context.world();
            MultiBufferSource буферы = context.consumers();
            if (мир != null && буферы != null) {
                Vec3 камера = context.camera().getPosition();
                PoseStack стопка = context.matrixStack();
                VertexConsumer кисть = null;

                for (long к : кровати) {
                    BlockPos где = BlockPos.of(к);
                    if (!(где.distToCenterSqr(камера) > 2304.0)) {
                        BlockState s = мир.getBlockState(где);
                        if (s.getBlock() instanceof BedBlock && s.getValue(BedBlock.PART) == BedPart.HEAD) {
                            if (кисть == null) {
                                кисть = буферы.getBuffer(RenderType.entityCutoutNoCull(ЛАПКА));
                            }

                            int свет = LevelRenderer.getLightColor(мир, где);
                            стопка.pushPose();
                            стопка.translate(где.getX() - камера.x, где.getY() - камера.y, где.getZ() - камера.z);
                            Pose поза = стопка.last();

                            for (float[] у : углы(s.getValue(BedBlock.FACING))) {
                                кисть.addVertex(поза, у[0], 0.5665F, у[1])
                                    .setColor(255, 255, 255, 255)
                                    .setUv(у[2], у[3])
                                    .setOverlay(OverlayTexture.NO_OVERLAY)
                                    .setLight(свет)
                                    .setNormal(поза, 0.0F, 1.0F, 0.0F);
                            }

                            стопка.popPose();
                        }
                    }
                }
            }
        }
    }
}
