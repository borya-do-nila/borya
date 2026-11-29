package net.donila.friend.client.okno;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexBuffer.Usage;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.okno.ОкноБориСостояние;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public final class КамераБори {
    static ShaderInstance шейдер;
    static final float ВПОЛОБОРОТА = 40.0F;
    static final float НАКЛОН = 15.0F;
    static final float НАКЛОН_МИН = -10.0F;
    static final float НАКЛОН_МАКС = 80.0F;
    static final float ДАЛЬ = 4.2F;
    static final float ОБЗОР = 50.0F;
    static final float ТУМАН_ОТ = 22.0F;
    static final float ТУМАН_ДО = 30.0F;
    static final float ВЫРЕЗ = 1.25F;
    static final float ВЫРЕЗ_НЕ_ДОХОДЯ = 0.45F;
    static final float ВЫРЕЗ_ВЫШЕ_НОГ = 1.05F;
    static final float[] ЗЕМЛЯ = new float[]{0.07F, 0.06F, 0.055F};
    static final float ПОДСВЕТКА = 0.25F;
    static final int СВЕТ_БОРИ = 11;
    static final int СВЕТ_ВЕЩЕЙ = 9;
    static final int СВЕТ_СУЩЕСТВ = 9;
    private static final ResourceLocation ДОЖДЬ = ResourceLocation.withDefaultNamespace("textures/environment/rain.png");
    private static final ResourceLocation СНЕГ = ResourceLocation.withDefaultNamespace("textures/environment/snow.png");
    static final int ОСАДКИ_ВОКРУГ = 10;
    private static final float[] СТРУЙКА_X = new float[1024];
    private static final float[] СТРУЙКА_Z = new float[1024];
    static final long СТРОИТЬ_НС = 5000000L;
    static final float МЫШЬ_ВБОК = 240.0F;
    static final float МЫШЬ_ВВЕРХ = 120.0F;
    private static final float ГРАД = (float) (Math.PI / 180.0);
    private static final Long2ObjectOpenHashMap<КамераБори.Сетка> СЕТКИ;
    private static ByteBufferBuilder[] буферы;
    private static TextureTarget картинка;
    private static TextureTarget маска;
    private static float база;
    private static float тянутоВбок;
    private static float тянутоВверх;
    private static boolean тянут;
    private static long было;
    private static float небо;
    private static float водаТиков;
    private static float водаОт;
    private static float водаДо;
    static final float ВОДА_ОТ = -8.0F;
    static final float ВОДА_ДО = 96.0F;
    private static final КамераБори.КамераЧастиц КАМЕРА_ЧАСТИЦ;

    private КамераБори() {
    }

    static boolean можно() {
        return шейдер != null;
    }

    static void взять() {
        тянут = true;
    }

    static void тянуть(double поШирине, double поВысоте) {
        тянутоВбок += (float)(поШирине * 240.0);
        тянутоВверх = Mth.clamp(тянутоВверх + (float)(поВысоте * 120.0), -25.0F, 65.0F);
    }

    static void отпустить() {
        тянут = false;
    }

    static void закрыть() {
        for (КамераБори.Сетка с : СЕТКИ.values()) {
            освободить(с);
        }

        СЕТКИ.clear();
        МирКопия.ОН.убранные.clear();
        if (буферы != null) {
            for (ByteBufferBuilder б : буферы) {
                б.close();
            }

            буферы = null;
        }

        if (картинка != null) {
            картинка.destroyBuffers();
            картинка = null;
        }

        if (маска != null) {
            маска.destroyBuffers();
            маска = null;
        }

        база = Float.NaN;
        небо = Float.NaN;
        водаТиков = 0.0F;
        водаДо = 0.0F;
        водаОт = 0.0F;
        тянутоВбок = 0.0F;
        тянутоВверх = 0.0F;
        тянут = false;
        было = 0L;
    }

    private static void освободить(КамераБори.Сетка с) {
        for (VertexBuffer vb : с.слои()) {
            if (vb != null) {
                vb.close();
            }
        }
    }

    static void рисовать(GuiGraphics g, LivingEntity кого, int x1, int y1, int x2, int y2, float доля) {
        Minecraft игра = Minecraft.getInstance();
        int w = x2 - x1;
        int h = y2 - y1;
        if (w > 0 && h > 0 && шейдер != null) {
            g.flush();
            long сейчас = Util.getMillis();
            float dt = было == 0L ? 0.0F : Math.min(0.1F, (float)(сейчас - было) / 1000.0F);
            было = сейчас;
            Vec3 он = кого.getPosition(доля);
            float цель = Mth.rotLerp(доля, кого.yBodyRotO, кого.yBodyRot) + 180.0F - 40.0F;
            база = Float.isNaN(база) ? цель : база + Mth.wrapDegrees(цель - база) * (1.0F - (float)Math.exp(-dt / 0.5F));
            if (!тянут) {
                float тает = (float)Math.exp(-dt / 0.25F);
                тянутоВбок *= тает;
                тянутоВверх *= тает;
            }

            float поворот = база + тянутоВбок;
            float наклон = Mth.clamp(15.0F + тянутоВверх, -10.0F, 80.0F);
            Vec3 середина = он.add(0.0, кого.getBbHeight() * 0.55F, 0.0);
            Vec3 камера = середина.subtract(Vec3.directionFromRotation(наклон, поворот).scale(4.2F));
            строить(камера);
            ОкноБориСостояние с = ОкноБориScreen.состояние;
            float солнце = с == null ? 0.0F : с.солнце();
            float дождь = с == null ? 0.0F : с.дождь();
            float гроза = с == null ? 0.0F : с.гроза();
            МирКопия мир = МирКопия.ОН;
            int надГоловой = мир.getBrightness(LightLayer.SKY, BlockPos.containing(он.x, он.y + кого.getEyeHeight(), он.z));
            небо = Float.isNaN(небо) ? надГоловой : небо + (надГоловой - небо) * (1.0F - (float)Math.exp(-dt / 0.6F));
            float[] вода = вода(мир, камера, dt);
            float[] фон = вода != null ? вода : фон(мир, он, солнце, дождь, гроза, небо / 15.0F);
            if (картинка == null) {
                картинка = new TextureTarget(w, h, true, Minecraft.ON_OSX);
                маска = new TextureTarget(w, h, false, Minecraft.ON_OSX);
            } else if (картинка.width != w || картинка.height != h) {
                картинка.resize(w, h, Minecraft.ON_OSX);
                маска.resize(w, h, Minecraft.ON_OSX);
            }

            картинка.setClearColor(фон[0], фон[1], фон[2], 1.0F);
            картинка.clear(Minecraft.ON_OSX);
            картинка.bindWrite(true);
            Matrix4f проекция = new Matrix4f().perspective(0.87266463F, (float)w / h, 0.05F, 128.0F);
            Matrix4f вид = new Matrix4f().rotateX(наклон * (float) (Math.PI / 180.0)).rotateY((поворот + 180.0F) * (float) (Math.PI / 180.0));
            мир(игра, проекция, вид, камера, середина, он, фон, солнце, дождь, гроза, w, h);
            вещиИБоря(игра, кого, проекция, вид, камера, середина, он, доля, поворот, наклон, фон);
            прозрачное(игра, проекция, вид, камера);
            частицы(игра, проекция, вид, камера, поворот, наклон, доля, фон);
            игра.getMainRenderTarget().bindWrite(true);
            вставить(g, игра, x1, y1, x2, y2);
        }
    }

    private static float[] фон(МирКопия мир, Vec3 он, float солнце, float дождь, float гроза, float открыто) {
        Biome место = мир.место(Mth.floor(он.x), Mth.floor(он.y), Mth.floor(он.z));
        int цвет = место != null ? место.getSkyColor() : 7907327;
        float яр = 0.18F + 0.82F * Mth.clamp(Mth.cos(солнце * (float) (Math.PI * 2)) * 2.0F + 0.5F, 0.0F, 1.0F);
        float r = (цвет >> 16 & 0xFF) / 255.0F * яр;
        float g = (цвет >> 8 & 0xFF) / 255.0F * яр;
        float b = (цвет & 0xFF) / 255.0F * яр;
        if (дождь > 0.0F) {
            float серый = (r * 0.3F + g * 0.59F + b * 0.11F) * 0.6F;
            float k = 1.0F - дождь * 0.75F;
            r = r * k + серый * (1.0F - k);
            g = g * k + серый * (1.0F - k);
            b = b * k + серый * (1.0F - k);
        }

        if (гроза > 0.0F) {
            float серый = (r * 0.3F + g * 0.59F + b * 0.11F) * 0.2F;
            float k = 1.0F - гроза * 0.75F;
            r = r * k + серый * (1.0F - k);
            g = g * k + серый * (1.0F - k);
            b = b * k + серый * (1.0F - k);
        }

        float пещера = 0.035F;
        return new float[]{Mth.lerp(открыто, пещера, r), Mth.lerp(открыто, пещера, g), Mth.lerp(открыто, пещера * 1.25F, b)};
    }

    private static float[] вода(МирКопия мир, Vec3 камера, float dt) {
        BlockPos где = BlockPos.containing(камера);
        FluidState в = мир.getFluidState(где);
        boolean вВоде = в.is(FluidTags.WATER) && камера.y < где.getY() + в.getHeight(мир, где);
        float тиков = dt * 20.0F;
        водаТиков = вВоде ? Math.min(600.0F, водаТиков + тиков) : Math.max(0.0F, водаТиков - 10.0F * тиков);
        if (!вВоде) {
            водаДо = 0.0F;
            водаОт = 0.0F;
            return null;
        }

        float зрение = водаТиков >= 600.0F
            ? 1.0F
            : Mth.clamp(водаТиков / 100.0F, 0.0F, 1.0F) * 0.6F
                + (водаТиков < 100.0F ? 0.0F : Mth.clamp((водаТиков - 100.0F) / 500.0F, 0.0F, 1.0F)) * 0.39999998F;
        водаОт = -8.0F;
        водаДо = 96.0F * Math.max(0.25F, зрение);
        Biome место = мир.место(где.getX(), где.getY(), где.getZ());
        int цвет = место != null ? место.getWaterFogColor() : 329011;
        float r = (цвет >> 16 & 0xFF) / 255.0F;
        float g = (цвет >> 8 & 0xFF) / 255.0F;
        float b = (цвет & 0xFF) / 255.0F;
        if (r > 0.0F && g > 0.0F && b > 0.0F) {
            float w = Math.min(1.0F / r, Math.min(1.0F / g, 1.0F / b));
            r = r * (1.0F - зрение) + r * w * зрение;
            g = g * (1.0F - зрение) + g * w * зрение;
            b = b * (1.0F - зрение) + b * w * зрение;
        }

        return new float[]{r, g, b};
    }

    private static float водаДоля(double отКамеры) {
        return водаДо > водаОт ? (float)зажать((отКамеры - водаОт) / (водаДо - водаОт), 0.0, 1.0) : 0.0F;
    }

    private static void строить(Vec3 камера) {
        МирКопия мир = МирКопия.ОН;

        for (long где : мир.убранные.toLongArray()) {
            КамераБори.Сетка с = СЕТКИ.remove(где);
            if (с != null) {
                освободить(с);
            }
        }

        мир.убранные.clear();
        long начало = System.nanoTime();

        while (!мир.грязные.isEmpty() && System.nanoTime() - начало < 5000000L) {
            long где = ближний(мир.грязные, камера);
            мир.грязные.remove(где);
            КамераБори.Сетка старая = СЕТКИ.remove(где);
            if (старая != null) {
                освободить(старая);
            }

            КамераБори.Сетка новая = построить(мир, где, камера);
            if (новая != null) {
                СЕТКИ.put(где, новая);
            }
        }
    }

    private static long ближний(LongOpenHashSet какие, Vec3 камера) {
        long лучший = 0L;
        double ближе = Double.MAX_VALUE;
        LongIterator it = какие.iterator();

        while (it.hasNext()) {
            long где = it.nextLong();
            double dx = SectionPos.sectionToBlockCoord(SectionPos.x(где)) + 8 - камера.x;
            double dy = SectionPos.sectionToBlockCoord(SectionPos.y(где)) + 8 - камера.y;
            double dz = SectionPos.sectionToBlockCoord(SectionPos.z(где)) + 8 - камера.z;
            double d = dx * dx + dy * dy + dz * dz;
            if (d < ближе) {
                ближе = d;
                лучший = где;
            }
        }

        return лучший;
    }

    private static КамераБори.Сетка построить(МирКопия мир, long где, Vec3 камера) {
        LevelChunkSection секция = мир.секция(где);
        if (секция != null && !секция.hasOnlyAir()) {
            Minecraft игра = Minecraft.getInstance();
            BlockRenderDispatcher блоки = игра.getBlockRenderer();
            List<RenderType> слои = RenderType.chunkBufferLayers();
            if (буферы == null) {
                буферы = new ByteBufferBuilder[слои.size()];

                for (int i = 0; i < слои.size(); i++) {
                    буферы[i] = new ByteBufferBuilder(слои.get(i).bufferSize());
                }
            }

            BufferBuilder[] строят = new BufferBuilder[слои.size()];
            PoseStack поза = new PoseStack();
            RandomSource случай = RandomSource.create();
            int ox = SectionPos.sectionToBlockCoord(SectionPos.x(где));
            int oy = SectionPos.sectionToBlockCoord(SectionPos.y(где));
            int oz = SectionPos.sectionToBlockCoord(SectionPos.z(где));
            MutableBlockPos p = new MutableBlockPos();
            List<BlockEntity> вещи = new ArrayList<>();
            ModelBlockRenderer.enableCaching();

            try {
                for (int y = 0; y < 16; y++) {
                    for (int z = 0; z < 16; z++) {
                        for (int x = 0; x < 16; x++) {
                            BlockState блок = секция.getBlockState(x, y, z);
                            if (!блок.isAir()) {
                                p.set(ox + x, oy + y, oz + z);
                                FluidState вода = блок.getFluidState();
                                if (!вода.isEmpty()) {
                                    int i = слой(слои, ItemBlockRenderTypes.getRenderLayer(вода));
                                    блоки.renderLiquid(p, мир, строитель(строят, i), блок, вода);
                                }

                                RenderShape форма = блок.getRenderShape();
                                if (форма == RenderShape.MODEL) {
                                    int i = слой(слои, ItemBlockRenderTypes.getChunkRenderType(блок));
                                    поза.pushPose();
                                    поза.translate(x, y, z);
                                    блоки.renderBatched(блок, p, мир, поза, строитель(строят, i), true, случай);
                                    поза.popPose();
                                } else if (форма == RenderShape.ENTITYBLOCK_ANIMATED && блок.getBlock() instanceof EntityBlock сущ) {
                                    BlockEntity вещь = сущ.newBlockEntity(p.immutable(), блок);
                                    if (вещь != null) {
                                        вещь.setLevel(игра.level);
                                        вещи.add(вещь);
                                    }
                                }
                            }
                        }
                    }
                }
            } finally {
                ModelBlockRenderer.clearCache();
            }

            VertexBuffer[] var28 = new VertexBuffer[слои.size()];

            for (int var29 = 0; var29 < слои.size(); var29++) {
                MeshData сетка = строят[var29] == null ? null : строят[var29].build();
                if (сетка != null) {
                    if (слои.get(var29) == RenderType.translucent()) {
                        сетка.sortQuads(буферы[var29], VertexSorting.byDistance((float)(камера.x - ox), (float)(камера.y - oy), (float)(камера.z - oz)));
                    }

                    VertexBuffer vb = new VertexBuffer(Usage.STATIC);
                    vb.bind();
                    vb.upload(сетка);
                    var28[var29] = vb;
                }
            }

            VertexBuffer.unbind();

            for (ByteBufferBuilder б : буферы) {
                б.clear();
            }

            return new КамераБори.Сетка(var28, вещи);
        } else {
            return null;
        }
    }

    private static BufferBuilder строитель(BufferBuilder[] строят, int i) {
        if (строят[i] == null) {
            строят[i] = new BufferBuilder(буферы[i], Mode.QUADS, DefaultVertexFormat.BLOCK);
        }

        return строят[i];
    }

    private static int слой(List<RenderType> слои, RenderType какой) {
        int i = слои.indexOf(какой);
        return i < 0 ? 0 : i;
    }

    private static void мир(
        Minecraft игра, Matrix4f проекция, Matrix4f вид, Vec3 камера, Vec3 середина, Vec3 он, float[] фон, float солнце, float дождь, float гроза, int w, int h
    ) {
        ShaderInstance sh = шейдер;
        List<RenderType> слои = RenderType.chunkBufferLayers();
        float д = 1.0F - Mth.clamp(1.0F - (Mth.cos(солнце * (float) (Math.PI * 2)) * 2.0F + 0.2F), 0.0F, 1.0F);
        д *= 1.0F - дождь * 5.0F / 16.0F;
        д *= 1.0F - гроза * 5.0F / 16.0F;
        float темнота = д * 0.8F + 0.2F;
        float оттенок = Mth.lerp(0.35F, темнота, 1.0F);
        Vec3 к = середина.subtract(камера);
        sh.safeGetUniform("SkyFactor").set(темнота * 0.95F + 0.05F);
        sh.safeGetUniform("SkyTint").set(оттенок, оттенок, 1.0F);
        sh.safeGetUniform("Gamma").set(1.0F);
        sh.safeGetUniform("Lift").set(0.25F);
        sh.safeGetUniform("CutTo").set((float)к.x, (float)к.y, (float)к.z);
        sh.safeGetUniform("CutRadius").set(1.25F);
        sh.safeGetUniform("CutEnd").set(1.0F - 0.45F / (float)к.length());
        sh.safeGetUniform("CutFeet").set((float)(он.y - камера.y) + 1.05F);
        sh.safeGetUniform("CapTint").set(ЗЕМЛЯ[0], ЗЕМЛЯ[1], ЗЕМЛЯ[2], 1.0F);
        sh.safeGetUniform("MaskSize").set((float)w, (float)h);
        sh.safeGetUniform("FogCenter").set((float)(он.x - камера.x), (float)(середина.y - камера.y), (float)(он.z - камера.z));
        sh.safeGetUniform("FogFrom").set(22.0F);
        sh.safeGetUniform("FogTo").set(30.0F);
        sh.safeGetUniform("FogTint").set(фон[0], фон[1], фон[2], 1.0F);
        sh.safeGetUniform("WaterFrom").set(водаОт);
        sh.safeGetUniform("WaterTo").set(водаДо);
        RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
        int атлас = игра.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS).getId();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        маска.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
        маска.clear(Minecraft.ON_OSX);
        маска.bindWrite(true);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);

        for (int i = 0; i < слои.size(); i++) {
            if (!сквозь(слои.get(i))) {
                нарисовать(игра, sh, слои, i, 1.0F, атлас, проекция, вид, камера);
            }
        }

        картинка.bindWrite(true);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(515);
        RenderSystem.depthMask(true);
        GL11.glCullFace(1028);
        нарисовать(игра, sh, слои, слои.indexOf(RenderType.solid()), 2.0F, маска.getColorTextureId(), проекция, вид, камера);
        GL11.glCullFace(1029);
        RenderSystem.disableBlend();

        for (int i = 0; i < слои.size(); i++) {
            if (!сквозь(слои.get(i))) {
                нарисовать(игра, sh, слои, i, 0.0F, атлас, проекция, вид, камера);
            }
        }

        VertexBuffer.unbind();
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private static void частицы(Minecraft игра, Matrix4f проекция, Matrix4f вид, Vec3 камера, float поворот, float наклон, float доля, float[] фон) {
        if (игра.level != null) {
            картинка.bindWrite(true);
            Matrix4f былаПроекция = new Matrix4f(RenderSystem.getProjectionMatrix());
            VertexSorting былаСортировка = RenderSystem.getVertexSorting();
            float туманОт = RenderSystem.getShaderFogStart();
            float туманДо = RenderSystem.getShaderFogEnd();
            float[] туманЦвет = (float[])RenderSystem.getShaderFogColor().clone();
            FogShape туманФорма = RenderSystem.getShaderFogShape();
            Matrix4fStack стек = RenderSystem.getModelViewStack();
            RenderSystem.setProjectionMatrix(проекция, VertexSorting.DISTANCE_TO_ORIGIN);
            стек.pushMatrix();
            стек.identity();
            стек.mul(вид);
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setShaderFogStart(водаДо > водаОт ? водаОт : 26.2F);
            RenderSystem.setShaderFogEnd(водаДо > водаОт ? Math.min(водаДо, 34.2F) : 34.2F);
            RenderSystem.setShaderFogColor(фон[0], фон[1], фон[2], 1.0F);
            RenderSystem.setShaderFogShape(FogShape.SPHERE);
            RenderSystem.enableDepthTest();
            КАМЕРА_ЧАСТИЦ.поставить(камера, поворот, наклон);

            try {
                игра.particleEngine.render(игра.gameRenderer.lightTexture(), КАМЕРА_ЧАСТИЦ, доля);
            } finally {
                стек.popMatrix();
                RenderSystem.applyModelViewMatrix();
                RenderSystem.setProjectionMatrix(былаПроекция, былаСортировка);
                RenderSystem.setShaderFogStart(туманОт);
                RenderSystem.setShaderFogEnd(туманДо);
                RenderSystem.setShaderFogColor(туманЦвет[0], туманЦвет[1], туманЦвет[2], туманЦвет[3]);
                RenderSystem.setShaderFogShape(туманФорма);
                RenderSystem.disableBlend();
                RenderSystem.defaultBlendFunc();
                RenderSystem.depthMask(true);
            }
        }
    }

    private static void прозрачное(Minecraft игра, Matrix4f проекция, Matrix4f вид, Vec3 камера) {
        ShaderInstance sh = шейдер;
        List<RenderType> слои = RenderType.chunkBufferLayers();
        картинка.bindWrite(true);
        RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
        int атлас = игра.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS).getId();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(515);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(770, 771, 1, 771);
        sh.safeGetUniform("CutRadius").set(0.0F);

        for (int i = 0; i < слои.size(); i++) {
            if (сквозь(слои.get(i))) {
                нарисовать(игра, sh, слои, i, 0.0F, атлас, проекция, вид, камера);
            }
        }

        sh.safeGetUniform("CutRadius").set(1.25F);
        VertexBuffer.unbind();
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private static boolean сквозь(RenderType слой) {
        return слой == RenderType.translucent() || слой == RenderType.tripwire();
    }

    private static void нарисовать(
        Minecraft игра, ShaderInstance sh, List<RenderType> слои, int i, float режим, int вМаске, Matrix4f проекция, Matrix4f вид, Vec3 камера
    ) {
        if (i >= 0) {
            RenderType слой = слои.get(i);
            игра.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS).setFilter(false, слой != RenderType.cutout());
            sh.setDefaultUniforms(Mode.QUADS, вид, проекция, игра.getWindow());
            sh.safeGetUniform("ColorModulator").set(1.0F, 1.0F, 1.0F, 1.0F);
            sh.safeGetUniform("AlphaCut")
                .set(слой == RenderType.cutoutMipped() ? 0.5F : (слой != RenderType.cutout() && слой != RenderType.tripwire() ? 0.0F : 0.1F));
            sh.safeGetUniform("Mode").set(режим);
            sh.setSampler("MaskSampler", вМаске);
            sh.apply();
            Uniform сдвиг = sh.CHUNK_OFFSET;

            for (Entry<КамераБори.Сетка> е : СЕТКИ.long2ObjectEntrySet()) {
                VertexBuffer vb = е.getValue().слои()[i];
                if (vb != null) {
                    long где = е.getLongKey();
                    if (сдвиг != null) {
                        сдвиг.set(
                            (float)(SectionPos.sectionToBlockCoord(SectionPos.x(где)) - камера.x),
                            (float)(SectionPos.sectionToBlockCoord(SectionPos.y(где)) - камера.y),
                            (float)(SectionPos.sectionToBlockCoord(SectionPos.z(где)) - камера.z)
                        );
                        сдвиг.upload();
                    }

                    vb.bind();
                    vb.draw();
                }
            }

            if (сдвиг != null) {
                сдвиг.set(0.0F, 0.0F, 0.0F);
            }

            sh.clear();
        }
    }

    private static float дымка(Vec3 т, Vec3 камера, Vec3 он, Vec3 середина) {
        double dx = т.x - (он.x - камера.x);
        double dy = т.y - (середина.y - камера.y);
        double dz = т.z - (он.z - камера.z);
        double d = Math.max(Math.sqrt(dx * dx + dz * dz), Math.abs(dy));
        double q = зажать((d - 22.0) / 8.0, 0.0, 1.0);
        return Math.max((float)(q * q * (3.0 - 2.0 * q)), водаДоля(т.length()));
    }

    private static double зажать(double x, double a, double b) {
        return Math.max(a, Math.min(b, x));
    }

    private static void вДымке(BufferSource буфер, float доля, float[] фон, Runnable что) {
        if (доля <= 0.001F) {
            что.run();
            буфер.endBatch();
        } else {
            float былоОт = RenderSystem.getShaderFogStart();
            float былоДо = RenderSystem.getShaderFogEnd();
            float[] былЦвет = (float[])RenderSystem.getShaderFogColor().clone();
            RenderSystem.setShaderFogStart(-1.0F);
            RenderSystem.setShaderFogEnd(0.0F);
            RenderSystem.setShaderFogColor(фон[0], фон[1], фон[2], доля);
            что.run();
            буфер.endBatch();
            RenderSystem.setShaderFogStart(былоОт);
            RenderSystem.setShaderFogEnd(былоДо);
            RenderSystem.setShaderFogColor(былЦвет[0], былЦвет[1], былЦвет[2], былЦвет[3]);
        }
    }

    private static void вещиИБоря(
        Minecraft игра,
        LivingEntity кого,
        Matrix4f проекция,
        Matrix4f вид,
        Vec3 камера,
        Vec3 середина,
        Vec3 он,
        float доля,
        float поворот,
        float наклон,
        float[] фон
    ) {
        Matrix4f былаПроекция = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting былаСортировка = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(проекция, VertexSorting.DISTANCE_TO_ORIGIN);
        Matrix4fStack стопка = RenderSystem.getModelViewStack();
        стопка.pushMatrix();
        стопка.set(вид);
        RenderSystem.applyModelViewMatrix();
        Lighting.setupLevel();
        BufferSource буфер = игра.renderBuffers().bufferSource();
        PoseStack поза = new PoseStack();
        МирКопия мир = МирКопия.ОН;
        Vec3 к = середина.subtract(камера);
        float ноги = (float)(он.y - камера.y);
        BlockEntityRenderDispatcher рисуетВещи = игра.getBlockEntityRenderDispatcher();

        for (КамераБори.Сетка с : СЕТКИ.values()) {
            for (BlockEntity вещь : с.вещи()) {
                BlockEntityRenderer<BlockEntity> р = рисуетВещи.getRenderer(вещь);
                BlockPos p = вещь.getBlockPos();
                float туман = дымка(p.getCenter().subtract(камера), камера, он, середина);
                if (р != null && !(туман >= 0.999F) && !вырезано(p.getCenter().subtract(камера), к, ноги)) {
                    поза.pushPose();
                    поза.translate(p.getX() - камера.x, p.getY() - камера.y, p.getZ() - камера.z);
                    вДымке(буфер, туман, фон, () -> {
                        try {
                            р.render(вещь, доля, поза, буфер, свет(мир, p, 9), OverlayTexture.NO_OVERLAY);
                        } catch (RuntimeException var8) {
                        }
                    });
                    поза.popPose();
                }
            }
        }

        EntityRenderDispatcher рисуетСуществ = игра.getEntityRenderDispatcher();
        рисуетСуществ.overrideCameraOrientation(
            new Quaternionf().rotationYXZ((float) Math.PI - поворот * (float) (Math.PI / 180.0), -наклон * (float) (Math.PI / 180.0), 0.0F)
        );
        рисуетСуществ.setRenderShadow(false);

        for (Entity кто : СуществаВОкне.кого()) {
            Vec3 где = кто.getPosition(доля);
            Vec3 серединаКто = где.add(0.0, кто.getBbHeight() * 0.5, 0.0).subtract(камера);
            float туман = дымка(серединаКто, камера, он, середина);
            BlockPos ногиКто = BlockPos.containing(где.x, где.y + 0.1, где.z);
            if (!(туман >= 0.999F) && !вырезано(серединаКто, к, ноги) && (!мир.есть(ногиКто) || !мир.getBlockState(ногиКто).isSolidRender(мир, ногиКто))) {
                int светКто = свет(мир, BlockPos.containing(где.x, где.y + кто.getEyeHeight(), где.z), 9);
                вДымке(
                    буфер,
                    туман,
                    фон,
                    () -> {
                        try {
                            RenderSystem.runAsFancy(
                                () -> рисуетСуществ.render(
                                    кто,
                                    где.x - камера.x,
                                    где.y - камера.y,
                                    где.z - камера.z,
                                    Mth.lerp(доля, кто.yRotO, кто.getYRot()),
                                    доля,
                                    поза,
                                    буфер,
                                    светКто
                                )
                            );
                        } catch (RuntimeException var9) {
                        }
                    }
                );
            }
        }

        int свет = свет(мир, BlockPos.containing(он.x, он.y + кого.getEyeHeight(), он.z), 11);
        RenderSystem.runAsFancy(
            () -> рисуетСуществ.render(
                кого, он.x - камера.x, он.y - камера.y, он.z - камера.z, Mth.lerp(доля, кого.yRotO, кого.getYRot()), доля, поза, буфер, свет
            )
        );
        буфер.endBatch();
        рисуетСуществ.setRenderShadow(true);
        осадки(игра, мир, камера, доля);
        Lighting.setupFor3DItems();
        стопка.popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(былаПроекция, былаСортировка);
    }

    private static void осадки(Minecraft игра, МирКопия мир, Vec3 камера, float доля) {
        ОкноБориСостояние с = ОкноБориScreen.состояние;
        float сила = с == null ? 0.0F : с.дождь();
        if (!(сила <= 0.0F)) {
            игра.gameRenderer.lightTexture().turnOnLightLayer();
            int i = Mth.floor(камера.x);
            int j = Mth.floor(камера.y);
            int k = Mth.floor(камера.z);
            int l = 10;
            int m = -1;
            long тики = Util.getMillis() / 50L;
            float g = (float)тики + доля;
            Tesselator т = Tesselator.getInstance();
            BufferBuilder б = null;
            RenderSystem.disableCull();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.setShader(GameRenderer::getParticleShader);
            MutableBlockPos p = new MutableBlockPos();

            for (int n = k - l; n <= k + l; n++) {
                for (int o = i - l; o <= i + l; o++) {
                    Biome место = мир.место(o, j, n);
                    int q = мир.верх(o, n);
                    if (место != null && место.hasPrecipitation() && q != Integer.MIN_VALUE) {
                        int по = (n - k + 16) * 32 + o - i + 16;
                        double d = СТРУЙКА_X[по] * 0.5;
                        double e = СТРУЙКА_Z[по] * 0.5;
                        int r = Math.max(j - l, q);
                        int s = Math.max(j + l, q);
                        int t = Math.max(q, j);
                        if (r != s) {
                            RandomSource случай = RandomSource.create(o * o * 3121 + o * 45238971 ^ n * n * 418711 + n * 13761);
                            p.set(o, r, n);
                            Precipitation что = место.getPrecipitationAt(p);
                            float x1 = (float)(o - камера.x - d + 0.5);
                            float z1 = (float)(n - камера.z - e + 0.5);
                            float x2 = (float)(o - камера.x + d + 0.5);
                            float z2 = (float)(n - камера.z + e + 0.5);
                            float верх = (float)(s - камера.y);
                            float низ = (float)(r - камера.y);
                            double dx = o + 0.5 - камера.x;
                            double dz = n + 0.5 - камера.z;
                            float даль = (float)Math.sqrt(dx * dx + dz * dz) / l;
                            p.set(o, t, n);
                            int свет = LevelRenderer.getLightColor(мир, p);
                            if (что == Precipitation.RAIN) {
                                if (m != 0) {
                                    if (m >= 0) {
                                        BufferUploader.drawWithShader(б.buildOrThrow());
                                    }

                                    m = 0;
                                    RenderSystem.setShaderTexture(0, ДОЖДЬ);
                                    б = т.begin(Mode.QUADS, DefaultVertexFormat.PARTICLE);
                                }

                                int u = (int)(тики & 131071L);
                                int v = o * o * 3121 + o * 45238971 + n * n * 418711 + n * 13761 & 0xFF;
                                float h = 3.0F + случай.nextFloat();
                                float сдвиг = -(u + v + доля) / 32.0F * h % 32.0F;
                                float а = ((1.0F - даль * даль) * 0.5F + 0.5F) * сила;
                                б.addVertex(x1, верх, z1).setUv(0.0F, r * 0.25F + сдвиг).setColor(1.0F, 1.0F, 1.0F, а).setLight(свет);
                                б.addVertex(x2, верх, z2).setUv(1.0F, r * 0.25F + сдвиг).setColor(1.0F, 1.0F, 1.0F, а).setLight(свет);
                                б.addVertex(x2, низ, z2).setUv(1.0F, s * 0.25F + сдвиг).setColor(1.0F, 1.0F, 1.0F, а).setLight(свет);
                                б.addVertex(x1, низ, z1).setUv(0.0F, s * 0.25F + сдвиг).setColor(1.0F, 1.0F, 1.0F, а).setLight(свет);
                            } else if (что == Precipitation.SNOW) {
                                if (m != 1) {
                                    if (m >= 0) {
                                        BufferUploader.drawWithShader(б.buildOrThrow());
                                    }

                                    m = 1;
                                    RenderSystem.setShaderTexture(0, СНЕГ);
                                    б = т.begin(Mode.QUADS, DefaultVertexFormat.PARTICLE);
                                }

                                float падает = -((float)(тики & 511L) + доля) / 512.0F;
                                float вбок = (float)(случай.nextDouble() + g * 0.01 * (float)случай.nextGaussian());
                                float вниз = (float)(случай.nextDouble() + g * (float)случай.nextGaussian() * 0.001);
                                float а = ((1.0F - даль * даль) * 0.3F + 0.5F) * сила;
                                int небо = ((свет >> 16 & 65535) * 3 + 240) / 4;
                                int факел = ((свет & 65535) * 3 + 240) / 4;
                                б.addVertex(x1, верх, z1).setUv(0.0F + вбок, r * 0.25F + падает + вниз).setColor(1.0F, 1.0F, 1.0F, а).setUv2(факел, небо);
                                б.addVertex(x2, верх, z2).setUv(1.0F + вбок, r * 0.25F + падает + вниз).setColor(1.0F, 1.0F, 1.0F, а).setUv2(факел, небо);
                                б.addVertex(x2, низ, z2).setUv(1.0F + вбок, s * 0.25F + падает + вниз).setColor(1.0F, 1.0F, 1.0F, а).setUv2(факел, небо);
                                б.addVertex(x1, низ, z1).setUv(0.0F + вбок, s * 0.25F + падает + вниз).setColor(1.0F, 1.0F, 1.0F, а).setUv2(факел, небо);
                            }
                        }
                    }
                }
            }

            if (m >= 0) {
                BufferUploader.drawWithShader(б.buildOrThrow());
            }

            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.depthMask(true);
            игра.gameRenderer.lightTexture().turnOffLightLayer();
        }
    }

    private static int свет(МирКопия мир, BlockPos p, int неТемнее) {
        return LightTexture.pack(Math.max(мир.getBrightness(LightLayer.BLOCK, p), неТемнее), мир.getBrightness(LightLayer.SKY, p));
    }

    private static boolean вырезано(Vec3 т, Vec3 к, float ноги) {
        double l2 = к.lengthSqr();
        if (!(l2 < 1.0E-4) && !(т.y <= ноги + 1.05F)) {
            double t = т.dot(к) / l2;
            return t > 0.0 && t < 1.0 - 0.45F / Math.sqrt(l2) && т.distanceTo(к.scale(t)) < 1.25;
        } else {
            return false;
        }
    }

    private static void вставить(GuiGraphics g, Minecraft игра, int x1, int y1, int x2, int y2) {
        float gs = (float)игра.getWindow().getGuiScale();
        float ax = x1 / gs;
        float ay = y1 / gs;
        float bx = x2 / gs;
        float by = y2 / gs;
        Matrix4f m = g.pose().last().pose();
        RenderSystem.disableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, картинка.getColorTextureId());
        BufferBuilder б = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        б.addVertex(m, ax, ay, 0.0F).setUv(0.0F, 1.0F);
        б.addVertex(m, ax, by, 0.0F).setUv(0.0F, 0.0F);
        б.addVertex(m, bx, by, 0.0F).setUv(1.0F, 0.0F);
        б.addVertex(m, bx, ay, 0.0F).setUv(1.0F, 1.0F);
        BufferUploader.drawWithShader(б.buildOrThrow());
        RenderSystem.enableDepthTest();
    }

    static {
        for (int i = 0; i < 32; i++) {
            for (int j = 0; j < 32; j++) {
                float f = j - 16;
                float g = i - 16;
                float h = Mth.sqrt(f * f + g * g);
                СТРУЙКА_X[i << 5 | j] = -g / h;
                СТРУЙКА_Z[i << 5 | j] = f / h;
            }
        }

        СЕТКИ = new Long2ObjectOpenHashMap<>();
        база = Float.NaN;
        небо = Float.NaN;
        КАМЕРА_ЧАСТИЦ = new КамераБори.КамераЧастиц();
    }

    @Environment(EnvType.CLIENT)
    private static final class КамераЧастиц extends Camera {
        void поставить(Vec3 где, float поворот, float наклон) {
            this.setPosition(где);
            this.setRotation(поворот, наклон);
        }
    }

    @Environment(EnvType.CLIENT)
    private record Сетка(VertexBuffer[] слои, List<BlockEntity> вещи) {
    }
}
