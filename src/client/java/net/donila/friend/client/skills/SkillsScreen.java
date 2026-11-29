package net.donila.friend.client.skills;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.face.Eyes;
import net.donila.friend.skills.BoryaProgress;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.SkillTiers;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

@Environment(EnvType.CLIENT)
public class SkillsScreen extends Screen {
    private static final int R1 = 15;
    private static final int S = 48;
    private static final int C = 24;
    private static final int РОСТ = 33;
    private static final int СГЛАЖ = 3;
    private static final ResourceLocation КНОПКА = ResourceLocation.withDefaultNamespace("widget/button");
    private static final ResourceLocation КНОПКА_НАД = ResourceLocation.withDefaultNamespace("widget/button_highlighted");
    private static final ResourceLocation КНОПКА_НЕЛЬЗЯ = ResourceLocation.withDefaultNamespace("widget/button_disabled");
    private static final float РОСТ_ЗНАЧКА = 0.3F;
    private static final float ВИГЛ_СДВИГ = 1.2F;
    private static final double ВИГЛ_ПОВОРОТ = Math.toRadians(6.0);
    private static final int ПОЛЕ = 8;
    private static final float[] ЗОЛОТОЙ_БЛЕСК = new float[]{1.25F, 1.05F, 0.5F};
    public static KeyMapping клавиша;
    private static boolean ждётОтпускания;
    private boolean клавишаОтпущена;
    public static volatile boolean шахтуСразу;
    private SkillArt арт;
    private SkillClip клип;
    private SkillUpgrades повышения;
    private SkillOpening появление;
    private final SkillGaze взгляд = new SkillGaze();
    private final Eyes.Кукла кукла = new Eyes.Кукла();
    private long открыт = Long.MIN_VALUE;
    private final Map<String, double[]> сдвиг = new HashMap<>();
    private final Map<String, SkillHover> наведение = new LinkedHashMap<>();
    private final Map<String, Boolean> над = new HashMap<>();
    private int W = 400;
    private int H = 260;
    private int s = 1;
    private double f = 1.0;
    private static final List<List<SkillsScreen.Точка>> КОЛЬЦА = List.of(кольцо(0), кольцо(1), кольцо(2));
    private static final long МУТНЕЕТ_МС = 300L;
    private TextureTarget резкий;
    private final Map<String, long[]> тряска = new HashMap<>();
    private final Map<String, Boolean> надЗапертой = new HashMap<>();
    private final Map<String, SkillArt.Картинка> мордочки = new HashMap<>();
    private SkillArt.Текстура живаяТ;
    private SkillArt.Текстура живаяК;
    private String живаяКлюч;
    private double значокДx;
    private double значокДy;
    private final Map<String, SkillArt.Текстура> трещины = new HashMap<>();
    private final Map<String, SkillArt.Текстура> трещиныКруга = new HashMap<>();
    private final Map<String, String> трещиныКлюч = new HashMap<>();
    private int[] текстураБлеска;
    private final Map<String, boolean[]> маски = new HashMap<>();
    private final Map<String, SkillArt.Текстура> блески = new HashMap<>();
    private final int[] пикселиБлеска = new int[1024];
    private int размерБлеска = 128;
    private static final ResourceLocation ЗАМОК = ResourceLocation.withDefaultNamespace("container/cartography_table/locked");
    private static final long ЛОМКА_МС = 900L;
    private final Map<String, SkillArt.Картинка> тусклые = new HashMap<>();
    private static final List<double[]> ОСКОЛКИ_ЗАМКА = new ArrayList<>();
    private static final List<double[]> ИСКРЫ_ЗАМКА = new ArrayList<>();
    private static final String[] ЗАМОК_КЛЕТКИ = new String[]{".###.", "#####", "##.##", "#####", "#####", "#####", "#####"};
    private BoryaEntity боря;
    private TextureTarget слой;
    private boolean позади;

    public SkillsScreen() {
        super(Component.translatable("screen.mcfriend.skills"));
        this.клавишаОтпущена = клавиша == null || !клавиша.isDown();
    }

    private static boolean клавишаНажата(Minecraft игра) {
        if (клавиша == null) {
            return false;
        }

        Key к = InputConstants.getKey(клавиша.saveString());
        return к.getType() == Type.KEYSYM && к.getValue() >= 0 && InputConstants.isKeyDown(игра.getWindow().getWindow(), к.getValue());
    }

    public void шахтуЕслиМожно() {
        if (шахтуСразу
            && this.minecraft != null
            && this.minecraft.screen == this
            && this.появление != null
            && this.появление.встали(Util.getMillis())
            && !this.заперто()) {
            шахтуСразу = false;
            this.позади = true;
            this.minecraft.setScreen(new MineScreen(this));
        }
    }

    public static boolean можноОткрыть(Minecraft игра) {
        if (ждётОтпускания && !клавишаНажата(игра)) {
            ждётОтпускания = false;
        }

        return !ждётОтпускания;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (клавиша != null && клавиша.matches(keyCode, scanCode)) {
            if (this.клавишаОтпущена && !this.заперто()) {
                ждётОтпускания = true;
                this.onClose();
            }

            return true;
        } else {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (клавиша != null && клавиша.matches(keyCode, scanCode)) {
            this.клавишаОтпущена = true;
        }

        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return this.повышения != null && this.повышения.занят();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return !this.заперто();
    }

    private boolean заперто() {
        return this.повышения != null && this.повышения.занят();
    }

    @Override
    protected void init() {
        if (this.арт == null) {
            this.арт = new SkillArt();
            this.клип = SkillClip.загрузить(this.minecraft.getResourceManager());

            for (SkillBranches.Ветка в : SkillBranches.ВСЕ) {
                this.наведение.put(в.id(), new SkillHover(в));
            }

            this.повышения = new SkillUpgrades(this.наведение.values());
            this.появление = new SkillOpening(SkillBranches.ВСЕ);
            this.заготовить();
        }
    }

    private void заготовить() {
        for (SkillBranches.Ветка в : SkillBranches.ВСЕ) {
            for (int ступень = SkillTiers.показано(в.id()); ступень <= SkillTiers.ступень(в.id()); ступень++) {
                SkillBranches.Ступень с = в.ступени().get(ступень - 1);
                String ключ = в.id() + ступень;
                SkillArt.Картинка к = this.картинкаЗначка(с, ступень);
                this.значокПоТочкам(ключ, к);
                this.значокКрупно(ключ, к);

                for (SkillBranches.Доля д : с.лут()) {
                    if (!д.что().equals("шерсть")) {
                        this.предмет(д.что());
                    }
                }

                if (в.id().equals("borya") && ступень >= 2) {
                    this.ошейник(ступень);
                }
            }
        }

        if (SkillTiers.ступень("borya") > SkillTiers.показано("borya")) {
            this.значокКрупно("borya1", this.мордочка(1, false));
        }

        for (int i = 0; i < 10; i++) {
            this.стадия(i);
        }

        this.белая();
        this.вспышка();
        this.предмет("poisonous_potato");

        for (String шерсть : new String[]{"white_wool", "light_gray_wool", "gray_wool", "black_wool", "brown_wool", "pink_wool"}) {
            this.кубик(шерсть);
        }

        if (this.клип != null) {
            for (int i = 0; i < this.клип.кадров; i++) {
                if (this.клип.эффект[i]) {
                    this.слеш(i);
                }
            }
        }

        this.частицаИгры("heart");
        this.частицаИгры("critical_hit");
    }

    private SkillArt.Текстура предмет(String имя) {
        return this.арт.текстура("пр_" + имя, this.арт.картинка(ResourceLocation.withDefaultNamespace("textures/item/" + имя + ".png")), 1, 0, false);
    }

    private SkillArt.Текстура кубик(String имя) {
        return this.арт.текстура("куб_" + имя, this.арт.картинка(McFriend.id("textures/gui/skills/cube_" + имя + ".png")), 1, 0, true);
    }

    private SkillArt.Текстура слеш(int i) {
        return this.арт.текстура("slash_" + i, this.арт.картинка(McFriend.id("textures/gui/skills/slash_" + i + ".png")), 1, 0, true);
    }

    private SkillArt.Картинка стадия(int i) {
        return this.арт.картинка(ResourceLocation.withDefaultNamespace("textures/block/destroy_stage_" + i + ".png"));
    }

    private SkillArt.Текстура белая() {
        return this.арт.текстура("белая", new SkillArt.Картинка(1, 1, new int[]{-1}), 1, 0, false);
    }

    private SkillArt.Текстура вспышка() {
        return this.арт.текстура("вспышка", SkillArt.круг(64), 1, 2, true);
    }

    private SkillArt.Текстура ошейник(int ступень) {
        return this.арт.текстура("ошейник" + ступень, this.мордочка(ступень, true), 2, 8, true);
    }

    private SkillArt.Текстура частицаИгры(String имя) {
        return this.арт.текстура("ч_" + имя, this.арт.картинка(ResourceLocation.withDefaultNamespace("textures/particle/" + имя + ".png")), 1, 0, false);
    }

    private void масштаб() {
        Window окно = this.minecraft.getWindow();
        int PW = окно.getWidth();
        int PH = окно.getHeight();
        int s = 1;

        while (PW / (s + 1) >= 420 && PH / (s + 1) >= 300) {
            s++;
        }

        this.s = s;
        this.W = PW / s;
        this.H = PH / s;
        this.f = s / окно.getGuiScale();
    }

    private double[] мышь() {
        if (this.позади) {
            return new double[]{-10000.0, -10000.0};
        }

        Window окно = this.minecraft.getWindow();
        double px = this.minecraft.mouseHandler.xpos() * окно.getWidth() / Math.max(1, окно.getScreenWidth());
        double py = this.minecraft.mouseHandler.ypos() * окно.getHeight() / Math.max(1, окно.getScreenHeight());
        return new double[]{Math.floor(px / this.s), Math.floor(py / this.s)};
    }

    private float поТочкам(double v) {
        return (float)(Math.floor(v * this.s + 0.5) / this.s);
    }

    private SkillsScreen.Раскладка раскладка() {
        double yT = 46.0;
        double yB = this.H - 63;
        double cx = Math.floor(this.W / 2.0);
        double cy = (yT + yB) / 2.0;
        double ry = Math.min((yB - yT) / 2.0, (Math.floor(this.W / 2.0) - 58.0) / Math.sin(Math.PI / 3));
        double rx = ry;
        double сверху = cy - ry + 15.0 + 16.0;
        double снизу = cy + ry - 15.0 - 8.0;
        double K = Math.max(1.5, Math.min((снизу - сверху) / 33.0, (rx * Math.sin(Math.PI / 3) - 15.0 - 12.0) / 7.0));
        int footY = (int)Math.round((сверху + снизу) / 2.0 + 16.0 * K);
        List<SkillsScreen.Место> места = new ArrayList<>();

        for (SkillBranches.Ветка в : SkillBranches.ВСЕ) {
            double a = Math.toRadians(в.угол());
            места.add(new SkillsScreen.Место(в, (int)Math.round(cx + rx * Math.sin(a)), (int)Math.round(cy - ry * Math.cos(a))));
        }

        return new SkillsScreen.Раскладка(K, (int)cx, footY, места);
    }

    private boolean надВеткой(SkillsScreen.Место м, SkillHover h, double мx, double мy) {
        int з = h.былНад ? 3 : 0;
        double пол = Math.max(this.font.width(м.ветка().название()) / 2.0 + 2.0, 10.5) + з;
        return Math.hypot(мx - м.x(), мy - м.y()) <= 19 + з || Math.abs(мx - м.x()) <= пол && мy >= м.y() && мy <= м.y() + 15 + 16 + з;
    }

    private static List<SkillsScreen.Точка> кольцо(int рост) {
        SkillsScreen.Круг обводка = new SkillsScreen.Круг(15.5 + рост);
        SkillsScreen.Круг край = new SkillsScreen.Круг(18 + рост);
        List<SkillsScreen.Точка> список = new ArrayList<>();

        for (int py = 0; py < 48; py++) {
            for (int px = 0; px < 48; px++) {
                boolean наКраю = край.на(px, py);
                boolean шкала = край.внутри(px, py) && !обводка.на(px, py) && !обводка.внутри(px, py);
                if (наКраю || шкала) {
                    double угол = Math.atan2(px + 0.5 - 24.0, -(py + 0.5 - 24.0));
                    if (угол < 0.0) {
                        угол += Math.PI * 2;
                    }

                    список.add(new SkillsScreen.Точка(px, py, (float)(угол / (Math.PI * 2)), наКраю));
                }
            }
        }

        return список;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        double q = this.открыт == Long.MIN_VALUE ? 1.0 : SkillHover.плавно(Math.max(0.0, Math.min(1.0, (Util.getMillis() - this.открыт) / 300.0)));
        if (!(q >= 1.0) && this.minecraft.level != null) {
            RenderTarget мир = this.minecraft.getMainRenderTarget();
            if (this.резкий == null || this.резкий.width != мир.width || this.резкий.height != мир.height) {
                if (this.резкий != null) {
                    this.резкий.destroyBuffers();
                }

                this.резкий = new TextureTarget(мир.width, мир.height, false, Minecraft.ON_OSX);
            }

            g.flush();
            GlStateManager._glBindFramebuffer(36008, мир.frameBufferId);
            GlStateManager._glBindFramebuffer(36009, this.резкий.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, мир.width, мир.height, 0, 0, мир.width, мир.height, 16384, 9728);
            this.резкий.bindWrite(false);
            RenderSystem.colorMask(false, false, false, true);
            RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 1.0F);
            RenderSystem.clear(16384, Minecraft.ON_OSX);
            RenderSystem.colorMask(true, true, true, true);
            this.minecraft.gameRenderer.processBlurEffect(partialTick);
            мир.bindWrite(false);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, this.резкий.getColorTextureId());
            Matrix4f м = g.pose().last().pose();
            float a = (float)(1.0 - q);
            BufferBuilder bb = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            bb.addVertex(м, 0.0F, 0.0F, 0.0F).setUv(0.0F, 1.0F).setColor(1.0F, 1.0F, 1.0F, a);
            bb.addVertex(м, 0.0F, this.height, 0.0F).setUv(0.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, a);
            bb.addVertex(м, this.width, this.height, 0.0F).setUv(1.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, a);
            bb.addVertex(м, this.width, 0.0F, 0.0F).setUv(1.0F, 1.0F).setColor(1.0F, 1.0F, 1.0F, a);
            BufferUploader.drawWithShader(bb.buildOrThrow());
            g.setColor(1.0F, 1.0F, 1.0F, (float)q);
            this.renderMenuBackground(g);
            g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        } else {
            if (this.резкий != null) {
                this.резкий.destroyBuffers();
                this.резкий = null;
            }

            super.renderBackground(g, mouseX, mouseY, partialTick);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        if (this.открыт == Long.MIN_VALUE) {
            this.открыт = now;
        }

        this.renderBackground(g, mouseX, mouseY, partialTick);
        this.масштаб();
        SkillsScreen.Раскладка L = this.раскладка();
        double[] мышь = this.мышь();
        this.появление.кадр(now);
        double ростБори = this.появление.боря(now);

        for (SkillsScreen.Место м : L.места()) {
            this.сдвиг.put(м.ветка().id(), this.появление.кружок(м.ветка().id(), now, м.x(), м.y(), L.cx(), L.footY(), L.K() * ростБори, this.взгляд.тело()));
        }

        if (!this.позади) {
            this.повышения.кадр(now, this::старыйЗначок);
        }

        this.замокБоя(now);

        for (SkillsScreen.Место м : L.места()) {
            SkillHover h = this.наведение.get(м.ветка().id());
            boolean над = !this.скрыт(м) && this.надВеткой(м, h, мышь[0], мышь[1]);
            if (заперта(м.ветка().id())) {
                if (над && !Boolean.TRUE.equals(this.надЗапертой.get(м.ветка().id()))) {
                    h.дёрг = now;
                    SkillSounds.звук(SoundEvents.CHEST_LOCKED, 0.35, 1.0);
                }

                this.надЗапертой.put(м.ветка().id(), над);
                над = false;
            }

            this.над.put(м.ветка().id(), над);
            h.кадр(над, now, this.клип);
        }

        this.взгляд.кадр(now, мышь[0], мышь[1], L.cx(), L.footY(), L.K(), this.наведение.values(), this.кукла);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.scale((float)this.f, (float)this.f, 1.0F);
        int свет = (int)Math.round(46.0 * L.K());
        g.blitSprite(McFriend.id("skills/glow"), L.cx() - свет, (int)Math.round(L.footY() - 14.0 * L.K()) - свет, 2 * свет, 2 * свет);
        int тw = (int)Math.round(20.0 * L.K() * ростБори);
        int тh = Math.max(2, (int)Math.round(4.4 * L.K() * ростБори));
        if (тw >= 2) {
            g.blitSprite(McFriend.id("skills/shadow"), L.cx() - тw / 2, L.footY() - тh / 2, тw, тh);
        }

        for (SkillsScreen.Место м : L.места()) {
            this.частицы(pose, м, now);
        }

        for (SkillsScreen.Место м : L.места()) {
            this.кружок(g, м, now);
        }

        g.flush();

        for (SkillsScreen.Место м : L.места()) {
            this.значок(pose, м, now, мышь);
        }

        for (SkillsScreen.Место м : L.места()) {
            this.замокНаКружке(g, м, now);
        }

        for (SkillsScreen.Место м : L.места()) {
            this.сердцаИЗвёзды(pose, м, now);
        }

        pose.pushPose();
        pose.translate(0.0F, 0.0F, 300.0F);

        for (SkillsScreen.Место м : L.места()) {
            this.надписи(g, м, now);
        }

        g.drawCenteredString(this.font, this.title, this.W / 2, 6, 16777215);
        int bx = (this.W - 200) / 2;
        int by = this.H - 27;
        boolean наКнопке = мышь[0] >= bx && мышь[0] < bx + 200 && мышь[1] >= by && мышь[1] < by + 20;
        boolean заперто = this.заперто();
        g.blitSprite(заперто ? КНОПКА_НЕЛЬЗЯ : (наКнопке ? КНОПКА_НАД : КНОПКА), bx, by, 200, 20);
        g.drawCenteredString(this.font, CommonComponents.GUI_DONE, bx + 100, by + 6, заперто ? 10526880 : 16777215);
        pose.popPose();
        pose.popPose();
        this.боря(g, L, ростБори);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int кнопка) {
        if (кнопка == 0) {
            this.масштаб();
            double[] мышь = this.мышь();
            int bx = (this.W - 200) / 2;
            int by = this.H - 27;
            if (мышь[0] >= bx && мышь[0] < bx + 200 && мышь[1] >= by && мышь[1] < by + 20) {
                if (this.заперто()) {
                    return true;
                }

                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                this.onClose();
                return true;
            }

            if (!this.заперто()) {
                if (Boolean.TRUE.equals(this.над.get("fight")) && OpenSkills.бой() && !this.тёмный(this.наведение.get("fight"))) {
                    this.позади = true;
                    this.minecraft.setScreen(new FightScreen(this));
                    return true;
                }

                if (Boolean.TRUE.equals(this.над.get("mine")) && !заперта("mine") && !this.тёмный(this.наведение.get("mine"))) {
                    this.позади = true;
                    this.minecraft.setScreen(new MineScreen(this));
                    return true;
                }

                Branches.Ветка окно = Boolean.TRUE.equals(this.над.get("borya")) ? Branches.БОРЯ : null;
                if (окно != null) {
                    this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    this.minecraft.setScreen(new BranchScreen(this, окно));
                    return true;
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, кнопка);
    }

    private long[] тряска(SkillHover h, long now) {
        long[] т = this.тряска.computeIfAbsent(h.ветка.id(), k -> new long[3]);
        if (now >= h.тряскаДо) {
            т[0] = т[1] = 0L;
        } else if (now >= т[2] || т[2] - now > 17L) {
            т[0] = Math.round(SkillSounds.случ(-1.0, 1.0));
            т[1] = Math.round(SkillSounds.случ(-1.0, 1.0));
            т[2] = now + 17L;
        }

        return т;
    }

    private boolean скрыт(SkillsScreen.Место м) {
        double[] д = this.сдвиг.get(м.ветка().id());
        return д != null && д[2] != 0.0;
    }

    private void кружок(GuiGraphics g, SkillsScreen.Место м, long now) {
        if (!this.скрыт(м)) {
            double[] д = this.сдвиг.get(м.ветка().id());
            g.pose().pushPose();
            g.pose().translate(this.поТочкам(м.x() + д[0]) - м.x(), this.поТочкам(м.y() + д[1]) - м.y(), 0.0F);
            this.кружокНаМесте(g, м, now);
            g.pose().popPose();
        }
    }

    private void кружокНаМесте(GuiGraphics g, SkillsScreen.Место м, long now) {
        SkillBranches.Ветка в = м.ветка();
        SkillHover h = this.наведение.get(в.id());
        boolean над = this.над.get(в.id());
        int рост = h.рост(над);
        long[] т = this.тряска(h, now);
        int x0 = м.x() - 24 + (int)т[0];
        int y0 = м.y() - 24 + (int)т[1];

        for (SkillsScreen.Точка т2 : КОЛЬЦА.get(рост)) {
            int цвет = т2.край() ? (над ? -1 : -1728053248) : (т2.доля() < опыт(в) ? 0xFF000000 | в.цвет() : 1795162112);
            g.fill(x0 + т2.x(), y0 + т2.y(), x0 + т2.x() + 1, y0 + т2.y() + 1, цвет);
        }

        boolean тёмный = this.тёмный(h);
        String медальон = в.id() + "_" + h.видимая() + "_" + рост;
        if (!тёмный && !this.ломка(h, now)) {
            g.blitSprite(McFriend.id("skills/" + медальон), x0, y0, 48, 48);
        } else {
            this.медальонБоя(g, медальон, x0, y0, тёмный, поп(h, now), бел(h, now));
        }

        if (h.пов != null && !h.пов.разбит && now - h.пов.t0 < 690L) {
            SkillArt.Текстура тр = this.трещиныКруга(в.id(), h.пов.старая, рост, стадияТрещин(now - h.пов.t0));
            if (тр != null) {
                SkillArt.квадУмножить(g.pose().last().pose(), тр, x0, y0, x0 + 48, y0 + 48);
            }
        }

        g.drawCenteredString(this.font, в.название(), м.x(), м.y() + 15 + 7, над ? 16777045 : (тёмный ? 9079434 : 16777215));
        if (заперта(в.id()) && Boolean.TRUE.equals(this.надЗапертой.get(в.id()))) {
            g.drawCenteredString(this.font, "Откроется позже", м.x(), м.y() + 15 + 18, 11184810);
        }
    }

    private void надписи(GuiGraphics g, SkillsScreen.Место м, long now) {
        if (!this.скрыт(м)) {
            double[] д = this.сдвиг.get(м.ветка().id());
            g.pose().pushPose();
            g.pose().translate(this.поТочкам(м.x() + д[0]) - м.x(), this.поТочкам(м.y() + д[1]) - м.y(), 0.0F);
            this.надписиНаМесте(g, м, now);
            g.pose().popPose();
        }
    }

    private void надписиНаМесте(GuiGraphics g, SkillsScreen.Место м, long now) {
        SkillBranches.Ветка в = м.ветка();
        SkillHover h = this.наведение.get(в.id());
        if (!заперта(в.id())) {
            String ls = String.valueOf(уровень(в));
            int bw = this.font.width(ls) + 5;
            int bx = м.x() + 5;
            int by = м.y() + 6;
            g.fill(bx - 1, by - 1, bx + bw + 1, by + 11, 0xFF000000 | в.цвет());
            g.fill(bx, by, bx + bw, by + 10, -15987698);
            g.drawString(this.font, ls, bx + 3, by + 1, 8453920, true);
            if (очки(в) > 0) {
                int прыг = Math.sin(now / 260.0) > 0.0 ? -1 : 0;
                g.blitSprite(McFriend.id("skills/plus"), м.x() - 4, м.y() - 15 - 13 - h.рост(this.над.get(в.id())) + прыг, 8, 8);
            }
        }
    }

    static boolean заперта(String id) {
        return switch (id) {
            case "mine" -> !OpenSkills.шахта();
            case "herd", "garden", "friend" -> true;
            default -> false;
        };
    }

    private static int уровень(SkillBranches.Ветка в) {
        return switch (в.id()) {
            case "fight" -> FightProgress.уровень();
            case "mine" -> MineProgress.уровень();
            case "borya" -> BoryaProgress.заработано();
            default -> 0;
        };
    }

    private static float опыт(SkillBranches.Ветка в) {
        return switch (в.id()) {
            case "fight" -> FightProgress.доля();
            case "mine" -> MineProgress.доля();
            case "borya" -> BoryaProgress.доля();
            default -> 0.0F;
        };
    }

    private static int очки(SkillBranches.Ветка в) {
        return switch (в.id()) {
            case "fight" -> FightProgress.очки();
            case "mine" -> MineProgress.очки();
            case "borya" -> BoryaProgress.очки();
            default -> 0;
        };
    }

    private SkillArt.Картинка картинкаЗначка(SkillBranches.Ступень с, int ступень) {
        if (!с.спрайт()) {
            return this.арт.картинка(ResourceLocation.withDefaultNamespace("textures/item/" + с.текстура() + ".png"));
        } else {
            return с.значок().startsWith("face_")
                ? this.мордочка(ступень, false)
                : this.арт.картинка(McFriend.id("textures/gui/sprites/skills/" + с.значок() + ".png"));
        }
    }

    private SkillArt.Картинка мордочка(int ступень, boolean толькоОшейник) {
        return this.мордочки
            .computeIfAbsent(
                ступень + (толькоОшейник ? "о" : ""),
                k -> {
                    SkillArt.Картинка шкура = this.арт.картинка(McFriend.id("textures/entity/borya2.png"));
                    return шкура == null
                        ? null
                        : new SkillArt.Картинка(64, 64, BoryaFace.нарисовать(шкура.p(), шкура.w(), ступень, new double[2][2], 0.0, толькоОшейник));
                }
            );
    }

    private SkillArt.Текстура значокПоТочкам(String ключ, SkillArt.Картинка к) {
        return к == null ? null : this.арт.текстура(ключ + "|т", к, 1, 0, false);
    }

    private SkillArt.Текстура значокКрупно(String ключ, SkillArt.Картинка к) {
        return к == null ? null : this.арт.текстура(ключ + "|к", к, Math.max(1, 128 / к.w()), 8, true);
    }

    private void значок(PoseStack pose, SkillsScreen.Место м, long now, double[] мышь) {
        if (!this.скрыт(м)) {
            double[] д = this.сдвиг.get(м.ветка().id());
            this.значокДx = д[0];
            this.значокДy = д[1];
            pose.pushPose();
            pose.translate((float)д[0], (float)д[1], 0.0F);
            double поп = поп(this.наведение.get(м.ветка().id()), now);
            if (поп != 1.0) {
                pose.translate(м.x(), м.y(), 0.0F);
                pose.scale((float)поп, (float)поп, 1.0F);
                pose.translate(-м.x(), -м.y(), 0.0F);
            }

            this.значокНаМесте(pose, м, now, мышь);
            pose.popPose();
        }
    }

    private void значокНаМесте(PoseStack pose, SkillsScreen.Место м, long now, double[] мышь) {
        SkillBranches.Ветка в = м.ветка();
        SkillHover h = this.наведение.get(в.id());
        boolean над = this.над.get(в.id());
        int ступень = h.видимая();
        SkillBranches.Ступень с = в.ступени().get(ступень - 1);
        double f = h.f(над);
        SkillHover.Повышение пов = h.пов;
        long tп = пов == null ? 2305843009213693951L : now - пов.t0;
        if (h.бой && this.клип != null && пов == null && this.мечКлипом(pose, м, h, с, ступень, над, now)) {
            this.осколкиИВспышка(pose, м, h, now);
        } else {
            boolean трещит = пов != null && tп < 690L;
            double появ = пов != null && !трещит ? Math.min(1.0, (tп - 690L) / 420.0) : 1.0;
            boolean мордаПов = h.мордочка && пов != null && (трещит || появ < 1.0);
            double мас = мордаПов
                ? (трещит ? 1.0 : 1.0 - 0.25 * Math.pow(1.0 - появ, 3.0) + 0.3 * Math.sin(Math.PI * появ) * (1.0 - появ))
                : (появ < 1.0 ? Math.max(0.0, SkillHover.сПерелётом(появ)) : 1.0);
            double дрожь = трещит ? 1.6 * tп / 690.0 : 0.0;
            double векоПов = !мордаПов ? 0.0 : (трещит ? 0.6 * SkillHover.плавно(tп / 690.0) : (появ < 0.3 ? 1.0 : 0.0));
            double sx0 = с.dx();
            double sy0 = с.dy();
            if (мордаПов && !трещит) {
                SkillBranches.Ступень было = в.ступени().get(пов.старая - 1);
                double q = SkillHover.плавно(появ);
                sx0 = было.dx() + (sx0 - было.dx()) * q;
                sy0 = было.dy() + (sy0 - было.dy()) * q;
            }

            double sx = дрожь > 0.0 ? sx0 + SkillSounds.случ(-дрожь, дрожь) : sx0;
            double sy = дрожь > 0.0 ? sy0 + SkillSounds.случ(-дрожь, дрожь) : sy0;
            double пр = h.протяжка(над, now);
            double бт = h.биение(над, now);
            double кк = (1.0 + h.н.протяжка() * пр) * (1.0 + 0.16 * бт);
            double cx = м.x() + sx;
            double cy = м.y() + sy - 1.5 * f + 1.5 * пр;
            double z = 32.0 * (1.0 + 0.3F * f) * мас * кк;
            double zт = 32.0 * (1.0 + 0.1 * f) * мас;
            double сдв = 2.0 + 2.0 * f;
            double сек = now / 1000.0 * h.н.скоростьВигла();
            double сила = h.н.силаВигла() * f;
            double wx = 1.2F * сила * SkillHover.шум(сек, 1.37);
            double wy = 1.2F * сила * SkillHover.шум(сек, 2.71);
            double dt = h.значокБыло == Long.MIN_VALUE ? 0.0 : Math.min(100L, now - h.значокБыло);
            h.значокБыло = now;
            h.уголКирки = над ? h.уголУдара(now) : h.уголКирки * Math.pow(0.8, dt * 60.0 / 1000.0);
            double wr = ВИГЛ_ПОВОРОТ * сила * SkillHover.шум(сек, 5.19) + h.уголКирки;
            double р = 1.0 + 0.3F * f;
            double ox = !h.удар && !h.бой ? 0.0 : -10.0 * р;
            double oy = !h.удар && !h.бой ? 0.0 : 13.0 * р;
            boolean гладко = f > 0.001 || Math.abs(h.уголКирки) > 0.001 || бт > 0.001 || пов != null;
            SkillArt.Текстура т;
            SkillArt.Текстура тк;
            SkillArt.Текстура тень;
            if (трещит && !мордаПов) {
                SkillBranches.Ступень было = в.ступени().get(пов.старая - 1);
                SkillArt.Картинка старый = this.картинкаЗначка(было, пов.старая);
                т = тк = this.трещиныЗначка(в.id(), в.id() + пов.старая, старый, стадияТрещин(tп));
                тень = this.значокКрупно(в.id() + пов.старая, старый);
            } else if (h.мордочка) {
                int лицо = мордаПов ? 1 : ступень;
                double веко = Math.max(h.живаяМордочка(над, мышь[0], мышь[1], м.x() + this.значокДx + sx, м.y() + this.значокДy + sy, f, now), векоПов);
                boolean живая = веко != 0.0 || h.мзр[0][0] != 0.0 || h.мзр[0][1] != 0.0 || h.мзр[1][0] != 0.0 || h.мзр[1][1] != 0.0;
                if (живая && this.живаяМордочка(лицо, h.мзр, веко)) {
                    т = this.живаяТ;
                    тк = this.живаяК;
                } else {
                    т = this.значокПоТочкам("borya" + лицо, this.мордочка(лицо, false));
                    тк = this.значокКрупно("borya" + лицо, this.мордочка(лицо, false));
                }

                тень = this.значокКрупно("borya" + лицо, this.мордочка(лицо, false));
            } else {
                boolean тёмный = this.тёмный(h);
                String ключ = в.id() + ступень + (тёмный ? "|тёмный" : "");
                SkillArt.Картинка к = тёмный ? this.тёмныйЗначок(с, ступень) : this.картинкаЗначка(с, ступень);
                т = this.значокПоТочкам(ключ, к);
                тк = тень = this.значокКрупно(ключ, к);
            }

            if (т != null && тк != null && тень != null) {
                if (!гладко) {
                    float X = this.поТочкам(cx);
                    float Y = this.поТочкам(cy);
                    float Xт = this.поТочкам(м.x() + sx + 2.0);
                    float Yт = this.поТочкам(м.y() + sy + 2.0);
                    Matrix4f база = pose.last().pose();
                    SkillArt.квад(база, т, Xт - 16.0F, Yт - 16.0F, Xт + 16.0F, Yт + 16.0F, 0.0F, 0.0F, 0.0F, 0.6F, false);
                    SkillArt.квад(база, т, X - 16.0F, Y - 16.0F, X + 16.0F, Y + 16.0F, 1.0F, 1.0F, 1.0F, 1.0F, false);
                    if (с.блеск() && !this.тёмный(h)) {
                        this.блеск(база, h, с, ступень, X - 16.0F, Y - 16.0F, X + 16.0F, Y + 16.0F, now);
                    }

                    this.осколкиИВспышка(pose, м, h, now);
                } else {
                    float тн = (float)(0.6 - 0.15 * f);
                    this.повёрнутый(
                        pose,
                        тень,
                        м.x() + sx + wx + сдв,
                        м.y() + sy + wy + сдв,
                        zт,
                        wr,
                        ox * zт / Math.max(z, 1.0E-6),
                        oy * zт / Math.max(z, 1.0E-6),
                        0.0F,
                        0.0F,
                        0.0F,
                        тн
                    );
                    double X = cx + wx;
                    double Y = cy + wy;
                    if (z > 0.0) {
                        this.повёрнутый(pose, тк, X, Y, z, wr, ox, oy, 1.0F, 1.0F, 1.0F, 1.0F);
                        if (мордаПов) {
                            this.ошейникПовышения(pose, h, tп, X, Y, z, wr);
                        } else if (с.блеск() && !трещит && !this.тёмный(h)) {
                            pose.pushPose();
                            pose.translate((float)(X + ox), (float)(Y + oy), 0.0F);
                            pose.mulPose(Axis.ZP.rotation((float)wr));
                            this.блеск(
                                pose.last().pose(),
                                h,
                                с,
                                ступень,
                                (float)(-z / 2.0 - ox),
                                (float)(-z / 2.0 - oy),
                                (float)(z / 2.0 - ox),
                                (float)(z / 2.0 - oy),
                                now
                            );
                            pose.popPose();
                        }
                    }

                    this.осколкиИВспышка(pose, м, h, now);
                }
            }
        }
    }

    private static int стадияТрещин(long tп) {
        return (int)Math.max(0.0, Math.min(9.0, Math.floor(10.0 * tп / 690.0)));
    }

    private SkillArt.Картинка старыйЗначок(SkillHover h) {
        int старая = h.пов.старая;
        return h.мордочка ? this.мордочка(старая, true) : this.картинкаЗначка(h.ветка.ступени().get(старая - 1), старая);
    }

    private SkillArt.Текстура трещиныЗначка(String id, String ключ, SkillArt.Картинка значок, int стадия) {
        SkillArt.Картинка ст = this.стадия(стадия);
        if (значок != null && ст != null) {
            String к = ключ + "|" + стадия;
            SkillArt.Текстура т = this.трещины.get(id);
            int крупно = Math.max(1, 128 / значок.w());
            if (т == null) {
                т = this.арт.новая(SkillArt.трещины(значок, ст), крупно, 8, true);
                this.трещины.put(id, т);
            } else if (!к.equals(this.трещиныКлюч.get("з" + id))) {
                this.арт.залить(т, SkillArt.трещины(значок, ст), крупно, 8, true);
            }

            this.трещиныКлюч.put("з" + id, к);
            return т;
        } else {
            return null;
        }
    }

    private SkillArt.Текстура трещиныКруга(String id, int старая, int рост, int стадия) {
        SkillArt.Картинка ст = this.стадия(стадия);
        SkillArt.Картинка медальон = this.арт.картинка(McFriend.id("textures/gui/sprites/skills/" + id + "_" + старая + "_" + рост + ".png"));
        if (ст != null && медальон != null) {
            String к = старая + "|" + рост + "|" + стадия;
            SkillArt.Текстура т = this.трещиныКруга.get(id);
            if (т == null) {
                т = this.арт.новая(SkillArt.трещиныКруга(ст, медальон), 1, 0, false);
                this.трещиныКруга.put(id, т);
            } else if (!к.equals(this.трещиныКлюч.get("к" + id))) {
                this.арт.залить(т, SkillArt.трещиныКруга(ст, медальон), 1, 0, false);
            }

            this.трещиныКлюч.put("к" + id, к);
            return т;
        } else {
            return null;
        }
    }

    private void ошейникПовышения(PoseStack pose, SkillHover h, long tп, double X, double Y, double z, double wr) {
        SkillHover.Повышение п = h.пов;
        double мас = 1.0;
        SkillArt.Текстура т;
        if (tп < 690L) {
            if (п.старая < 2) {
                return;
            }

            т = this.трещиныЗначка("borya", "ошейник" + п.старая, this.мордочка(п.старая, true), стадияТрещин(tп));
        } else {
            т = this.ошейник(п.в);
            мас = Math.max(0.0, SkillHover.сПерелётом(Math.min(1.0, (tп - 690L) / 420.0)));
        }

        if (т != null) {
            double ox = 0.0 * z;
            double oy = 0.359375 * z;
            pose.pushPose();
            pose.translate((float)X, (float)Y, 0.0F);
            pose.mulPose(Axis.ZP.rotation((float)wr));
            pose.translate((float)ox, (float)oy, 0.0F);
            pose.scale((float)мас, (float)мас, 1.0F);
            SkillArt.квад(
                pose.last().pose(),
                т,
                (float)(-z / 2.0 - ox),
                (float)(-z / 2.0 - oy),
                (float)(z / 2.0 - ox),
                (float)(z / 2.0 - oy),
                1.0F,
                1.0F,
                1.0F,
                1.0F,
                false
            );
            pose.popPose();
        }
    }

    private void осколкиИВспышка(PoseStack pose, SkillsScreen.Место м, SkillHover h, long now) {
        Matrix4f база = pose.last().pose();
        if (h.пов != null && h.пов.разбит) {
            double t = now - h.пов.t0 - 690L;
            SkillArt.Текстура в = this.вспышка();
            if (t >= 0.0 && t < 260.0 && в != null) {
                float a = (float)(0.8 * (1.0 - t / 260.0));
                float r = 18.5F;
                SkillArt.квад(база, в, м.x() - r, м.y() - r, м.x() + r, м.y() + r, a, a, a, a, false);
            }
        }

        List<double[]> осколки = h.осколкиКадр(now);
        SkillArt.Текстура белая = осколки.isEmpty() ? null : this.белая();

        for (double[] о : осколки) {
            float a = (float)о[2];
            int c = (int)((long)о[3]);
            float x = this.поТочкам(м.x() + о[0]);
            float y = this.поТочкам(м.y() + о[1]);
            SkillArt.квад(база, белая, x, y, x + 2.0F, y + 2.0F, (c >> 16 & 0xFF) / 255.0F * a, (c >> 8 & 0xFF) / 255.0F * a, (c & 0xFF) / 255.0F * a, a, false);
        }
    }

    private void повёрнутый(
        PoseStack pose, SkillArt.Текстура т, double x, double y, double z, double угол, double ox, double oy, float r, float g, float b, float a
    ) {
        pose.pushPose();
        pose.translate((float)(x + ox), (float)(y + oy), 0.0F);
        pose.mulPose(Axis.ZP.rotation((float)угол));
        float h = (float)(z / 2.0);
        SkillArt.квад(pose.last().pose(), т, (float)(-h - ox), (float)(-h - oy), (float)(h - ox), (float)(h - oy), r * a, g * a, b * a, a, false);
        pose.popPose();
    }

    private boolean живаяМордочка(int ступень, double[][] зр, double веко) {
        String ключ = BoryaFace.ключ(ступень, зр, веко);
        if (!ключ.equals(this.живаяКлюч)) {
            SkillArt.Картинка шкура = this.арт.картинка(McFriend.id("textures/entity/borya2.png"));
            if (шкура == null) {
                return false;
            }

            SkillArt.Картинка к = new SkillArt.Картинка(64, 64, BoryaFace.нарисовать(шкура.p(), шкура.w(), ступень, зр, веко, false));
            if (this.живаяТ == null) {
                this.живаяТ = this.арт.новая(к, 1, 0, false);
                this.живаяК = this.арт.новая(к, 2, 8, true);
            } else {
                this.арт.залить(this.живаяТ, к, 1, 0, false);
                this.арт.залить(this.живаяК, к, 2, 8, true);
            }

            this.живаяКлюч = ключ;
        }

        return true;
    }

    private void блеск(Matrix4f м, SkillHover h, SkillBranches.Ступень с, int ступень, float x0, float y0, float x1, float y1, long now) {
        if (this.текстураБлеска == null) {
            SkillArt.Картинка т = this.арт.картинка(ResourceLocation.withDefaultNamespace("textures/misc/enchanted_glint_item.png"));
            if (т == null || т.w() != т.h()) {
                return;
            }

            this.текстураБлеска = SkillArt.подготовитьБлеск(т);
            this.размерБлеска = т.w();
        }

        String ключ = h.ветка.id() + ступень;
        boolean[] маска = this.маски.computeIfAbsent(ключ, k -> {
            SkillArt.Картинка к = h.мордочка ? this.мордочка(ступень, true) : this.картинкаЗначка(с, ступень);
            return к == null ? null : SkillArt.маска32(к);
        });
        if (маска != null) {
            SkillArt.блеск(this.текстураБлеска, this.размерБлеска, маска, с.золото() ? ЗОЛОТОЙ_БЛЕСК : null, now, this.пикселиБлеска);
            SkillArt.Картинка кадр = new SkillArt.Картинка(32, 32, this.пикселиБлеска);
            SkillArt.Текстура т = this.блески.get(h.ветка.id());
            if (т == null) {
                т = this.арт.новая(кадр, 1, 0, false);
                this.блески.put(h.ветка.id(), т);
            } else {
                this.арт.залить(т, кадр, 1, 0, false);
            }

            SkillArt.квад(м, т, x0, y0, x1, y1, 1.0F, 1.0F, 1.0F, 1.0F, true);
        }
    }

    private static double[] покойМеча(SkillsScreen.Место м, SkillBranches.Ступень с) {
        double x = м.x() + с.dx();
        double y = м.y() + с.dy();
        return new double[]{x - 16.0, y - 16.0, x + 16.0, y - 16.0, x - 16.0, y + 16.0};
    }

    private static Matrix4f поУглам(Matrix4f база, double[] т, double dx, double dy) {
        return new Matrix4f(база)
            .mul(
                new Matrix4f(
                    (float)(т[2] - т[0]),
                    (float)(т[3] - т[1]),
                    0.0F,
                    0.0F,
                    (float)(т[4] - т[0]),
                    (float)(т[5] - т[1]),
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    1.0F,
                    0.0F,
                    (float)(т[0] + dx),
                    (float)(т[1] + dy),
                    0.0F,
                    1.0F
                )
            );
    }

    private boolean мечКлипом(PoseStack pose, SkillsScreen.Место м, SkillHover h, SkillBranches.Ступень с, int ступень, boolean над, long now) {
        SkillClip к = this.клип;
        SkillHover.МечКадр мк = h.мечКадр(над, now, к, м.x(), м.y(), покойМеча(м, с));
        if (мк == null) {
            return false;
        }

        double[] т = мк.т();
        boolean тёмный = this.тёмный(h);
        String ключ = h.ветка.id() + ступень + (тёмный ? "|тёмный" : "");
        SkillArt.Текстура тк = this.значокКрупно(ключ, тёмный ? this.тёмныйЗначок(с, ступень) : this.картинкаЗначка(с, ступень));
        if (тк == null) {
            return false;
        }

        double tн = мк.tн();
        double сд = 2.0 + 2.0 * tн;
        Matrix4f база = pose.last().pose();
        float тень = (float)((0.6 - 0.15 * tн) * мк.прозр());
        float п = (float)мк.прозр();
        SkillArt.квад(поУглам(база, т, сд, сд), тк, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F, тень, false);
        if (к.под) {
            this.эффектКлипа(база, м, h, now);
        }

        Matrix4f мм = поУглам(база, т, 0.0, 0.0);
        SkillArt.квад(мм, тк, 0.0F, 0.0F, 1.0F, 1.0F, п, п, п, п, false);
        if (с.блеск() && !тёмный) {
            this.блеск(мм, h, с, ступень, 0.0F, 0.0F, 1.0F, 1.0F, now);
        }

        return true;
    }

    private void эффектКлипа(Matrix4f база, SkillsScreen.Место м, SkillHover h, long now) {
        if (h.клипНачало != Long.MIN_VALUE && !h.клипНазад && h.слеш) {
            SkillClip к = this.клип;
            int i = h.кадрКлипа(now, к);
            if (i >= 0 && i < к.кадров && к.эффект[i]) {
                SkillArt.Текстура т = this.слеш(i);
                if (т != null) {
                    SkillArt.квад(база, т, м.x() + к.эx, м.y() + к.эy, м.x() + к.эx + к.эw, м.y() + к.эy + к.эh, 1.0F, 1.0F, 1.0F, 1.0F, false);
                }

                h.эффектКадр = now;
            }
        }
    }

    private void замокБоя(long now) {
        SkillHover h = this.наведение.get("fight");
        if (h != null) {
            if (!OpenSkills.бой()) {
                FightProgress.замокСломан(false);
                h.замок = SkillHover.Замок.ЗАПЕРТ;
                h.сломан = Long.MIN_VALUE;
            } else {
                if (h.сломан != Long.MIN_VALUE && !FightProgress.замокСломан()) {
                    FightProgress.замокСломан(true);
                }

                if (FightProgress.замокСломан()) {
                    h.замок = SkillHover.Замок.НЕТ;
                } else {
                    h.замок = SkillHover.Замок.ЛОМАЕТСЯ;
                    if (!h.сам
                        && h.клипНачало == Long.MIN_VALUE
                        && !h.клипНазад
                        && h.пов == null
                        && this.клип != null
                        && !this.повышения.занят()
                        && this.появление.встали(now)) {
                        h.клипСам(now);
                    }
                }
            }
        }
    }

    private boolean тёмный(SkillHover h) {
        return h.бой && h.замок != SkillHover.Замок.НЕТ && h.сломан == Long.MIN_VALUE || заперта(h.ветка.id());
    }

    private boolean ломка(SkillHover h, long now) {
        return h.бой && h.сломан != Long.MIN_VALUE && now - h.сломан < 900L;
    }

    private static double поп(SkillHover h, long now) {
        if (h != null && h.бой && h.сломан != Long.MIN_VALUE) {
            double τ = now - h.сломан;
            double п = τ < 70.0
                ? 1.0 + 0.16 * (1.0 - Math.pow(1.0 - τ / 70.0, 2.0))
                : 1.0 + FightScreen.качание((τ - 70.0) / 1000.0, 0.16, 9.0, 24.1660973353061);
            return Math.abs(п - 1.0) < 0.004 ? 1.0 : п;
        } else {
            return 1.0;
        }
    }

    private static double бел(SkillHover h, long now) {
        if (h != null && h.бой && h.сломан != Long.MIN_VALUE) {
            double τ = now - h.сломан;
            return τ < 260.0 ? 0.9 * Math.pow(1.0 - τ / 260.0, 2.0) : 0.0;
        } else {
            return 0.0;
        }
    }

    private void медальонБоя(GuiGraphics g, String имя, int x0, int y0, boolean тёмный, double поп, double бел) {
        SkillArt.Картинка к = this.арт.картинка(McFriend.id("textures/gui/sprites/skills/" + имя + ".png"));
        if (к != null) {
            SkillArt.Текстура т = тёмный
                ? this.арт.текстура(имя + "|тёмный", this.тусклые.computeIfAbsent(имя, и -> SkillArt.тусклее(к, 0.45, 0.35)), 1, 0, false)
                : this.арт.текстура(имя + "|т", к, 1, 0, false);
            PoseStack pose = g.pose();
            pose.pushPose();
            float cx = x0 + 24.0F;
            float cy = y0 + 24.0F;
            pose.translate(cx, cy, 0.0F);
            pose.scale((float)поп, (float)поп, 1.0F);
            pose.translate(-cx, -cy, 0.0F);
            SkillArt.квад(pose.last().pose(), т, x0, y0, x0 + 48, y0 + 48, 1.0F, 1.0F, 1.0F, 1.0F, false);
            if (бел > 0.0) {
                SkillArt.Текстура б = this.арт.текстура(имя + "|белый", SkillArt.белая(к), 1, 0, false);
                float a = (float)бел;
                SkillArt.квад(pose.last().pose(), б, x0, y0, x0 + 48, y0 + 48, a, a, a, a, false);
            }

            pose.popPose();
        }
    }

    private SkillArt.Картинка тёмныйЗначок(SkillBranches.Ступень с, int ступень) {
        SkillArt.Картинка к = this.картинкаЗначка(с, ступень);
        return к == null ? null : this.тусклые.computeIfAbsent("значок" + с.значок() + ступень, и -> SkillArt.тусклее(к, 0.45, 0.45));
    }

    private void замокНаКружке(GuiGraphics g, SkillsScreen.Место м, long now) {
        SkillHover h = this.наведение.get(м.ветка().id());
        boolean замок = this.тёмный(h);
        boolean ломка = this.ломка(h, now);
        if ((замок || ломка) && !this.скрыт(м)) {
            double[] д = this.сдвиг.get(м.ветка().id());
            PoseStack pose = g.pose();
            pose.pushPose();
            pose.translate(this.поТочкам(м.x() + д[0]) - м.x(), this.поТочкам(м.y() + д[1]) - м.y(), 0.0F);
            int cx = м.x();
            int cy = м.y();
            g.flush();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            if (замок) {
                int dx = 0;
                int dy = 0;
                if (h.дёрг != Long.MIN_VALUE && now - h.дёрг < 300L) {
                    double тд = now - h.дёрг;
                    double a = 1.5 * (1.0 - тд / 300.0);
                    dx = (int)Math.round(a * Math.sin(тд * 0.11));
                    dy = (int)Math.round(a * 0.6 * Math.cos(тд * 0.17));
                }

                RenderSystem.setShaderColor(0.0F, 0.0F, 0.0F, 0.7F);
                g.blitSprite(ЗАМОК, cx - 4 + dx, cy - 6 + dy, 10, 14);
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                g.blitSprite(ЗАМОК, cx - 5 + dx, cy - 7 + dy, 10, 14);
            }

            if (ломка) {
                double τв = now - h.сломан;
                double τ = τв / 1000.0;
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, (float)(τв < 600.0 ? 1.0 : Math.max(0.0, 1.0 - (τв - 600.0) / 300.0)));

                for (double[] о : ОСКОЛКИ_ЗАМКА) {
                    pose.pushPose();
                    pose.translate(this.поТочкам(cx + о[2] + о[4] * τ), this.поТочкам(cy + о[3] + о[5] * τ + 450.0 * τ * τ), 0.0F);
                    g.blitSprite(ЗАМОК, 10, 14, (int)о[0], (int)о[1], 0, 0, 2, 2);
                    pose.popPose();
                }

                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                SkillArt.Текстура белая = this.белая();

                for (double[] и : ИСКРЫ_ЗАМКА) {
                    if (!(τв > и[4])) {
                        double q = τв / и[4];
                        float a = (float)(q < 0.7 ? 1.0 : Math.max(0.0, 1.0 - (q - 0.7) / 0.3));
                        float x = this.поТочкам(cx + и[0] + и[2] * τ);
                        float y = this.поТочкам(cy + и[1] + и[3] * τ + 450.0 * τ * τ);
                        int c = (int)и[6];
                        SkillArt.квад(
                            pose.last().pose(),
                            белая,
                            x,
                            y,
                            x + (float)и[5],
                            y + (float)и[5],
                            (c >> 16 & 0xFF) / 255.0F * a,
                            (c >> 8 & 0xFF) / 255.0F * a,
                            (c & 0xFF) / 255.0F * a,
                            a,
                            false
                        );
                    }
                }
            }

            pose.popPose();
        }
    }

    private void частицы(PoseStack pose, SkillsScreen.Место м, long now) {
        SkillHover h = this.наведение.get(м.ветка().id());
        Matrix4f база = pose.last().pose();

        for (SkillHover.Видна в : h.частицыКадр(now)) {
            SkillHover.Частица ч = в.ч();
            float a = (float)в.a();
            SkillArt.Текстура т = ч.куб ? this.кубик(ч.имя) : this.предмет(ч.имя);
            float x = this.поТочкам(м.x() + в.x() - 8.0);
            float y = this.поТочкам(м.y() + в.y() - 8.0);
            if (т != null) {
                SkillArt.квад(база, т, x, y, x + 16.0F, y + 16.0F, a, a, a, a, false);
            }
        }
    }

    private void сердцаИЗвёзды(PoseStack pose, SkillsScreen.Место м, long now) {
        SkillHover h = this.наведение.get(м.ветка().id());
        Matrix4f база = pose.last().pose();
        List<double[]> сердца = h.сердцаКадр(now);
        if (!сердца.isEmpty()) {
            SkillArt.Текстура т = this.частицаИгры("heart");

            for (double[] с : сердца) {
                float a = (float)с[2];
                float x = this.поТочкам(м.x() + с[0] - 4.0);
                float y = this.поТочкам(м.y() + с[1] - 4.0);
                if (т != null) {
                    SkillArt.квад(база, т, x, y, x + 8.0F, y + 8.0F, a, a, a, a, false);
                }
            }
        }

        if (h.бой && this.клип != null && h.клипНачало != Long.MIN_VALUE && h.эффектКадр != now) {
            this.эффектКлипа(база, м, h, now);
        }

        List<double[]> звёзды = h.звёздыКадр(now);
        if (!звёзды.isEmpty()) {
            SkillArt.Текстура т = this.частицаИгры("critical_hit");

            for (double[] з : звёзды) {
                float a = (float)з[2];
                float x = this.поТочкам(м.x() + з[0] - 4.0);
                float y = this.поТочкам(м.y() + з[1] - 4.0);
                if (т != null) {
                    SkillArt.квад(база, т, x, y, x + 8.0F, y + 8.0F, a, a, a, a, false);
                }
            }
        }
    }

    private BoryaEntity свойБоря() {
        if (this.боря == null && this.minecraft.level != null) {
            this.боря = ModEntities.BORYA.create(this.minecraft.level);
            if (this.боря != null) {
                this.боря.eyes().кукла(this.кукла);
            }
        }

        if (this.боря != null) {
            this.боря.tickCount = (int)(Util.getMillis() / 50L);
            float тело = (float)(180.0 - this.взгляд.тело());
            float голова = (float)(180.0 - this.взгляд.голова());
            float наклон = (float)(-this.взгляд.наклон());
            this.боря.yBodyRot = this.боря.yBodyRotO = тело;
            this.боря.setYRot(тело);
            this.боря.yRotO = тело;
            this.боря.yHeadRot = this.боря.yHeadRotO = голова;
            this.боря.setXRot(наклон);
            this.боря.xRotO = наклон;
        }

        return this.боря;
    }

    private void боря(GuiGraphics g, SkillsScreen.Раскладка L, double рост) {
        BoryaEntity боря = this.свойБоря();
        if (боря != null && !(L.K() * рост * this.s < 0.05)) {
            float K = (float)L.K();
            float x0 = (float)((L.cx() - 13.0F * K) * this.f);
            float x1 = (float)((L.cx() + 13.0F * K) * this.f);
            float y0 = (float)((L.footY() - 37.0F * K) * this.f);
            float y1 = (float)((L.footY() + 3.0F * K) * this.f);
            double масштабИгры = this.minecraft.getWindow().getGuiScale();
            int tw = Math.max(1, (int)Math.ceil((x1 - x0) * масштабИгры * 3.0));
            int th = Math.max(1, (int)Math.ceil((y1 - y0) * масштабИгры * 3.0));
            if (this.слой == null || this.слой.width != tw || this.слой.height != th) {
                if (this.слой != null) {
                    this.слой.destroyBuffers();
                }

                this.слой = new TextureTarget(tw, th, true, Minecraft.ON_OSX);
            }

            g.flush();
            Matrix4f проекция = new Matrix4f(RenderSystem.getProjectionMatrix());
            VertexSorting сортировка = RenderSystem.getVertexSorting();
            this.слой.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            this.слой.clear(Minecraft.ON_OSX);
            this.слой.bindWrite(true);
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(x0, x1, y1, y0, 1000.0F, 21000.0F), VertexSorting.ORTHOGRAPHIC_Z);
            RenderSystem.defaultBlendFunc();

            try {
                g.pose().pushPose();
                g.pose().scale((float)this.f, (float)this.f, 1.0F);
                InventoryScreen.renderEntityInInventory(
                    g, L.cx(), L.footY(), (float)(16.0F * K * рост), new Vector3f(), new Quaternionf().rotateZ((float) Math.PI), new Quaternionf(), боря
                );
                g.pose().popPose();
            } finally {
                this.minecraft.getMainRenderTarget().bindWrite(true);
                RenderSystem.setProjectionMatrix(проекция, сортировка);
            }

            RenderSystem.bindTexture(this.слой.getColorTextureId());
            GL30.glGenerateMipmap(3553);
            GL11.glTexParameteri(3553, 10241, 9987);
            GL11.glTexParameteri(3553, 10240, 9729);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            RenderSystem.setShaderTexture(0, this.слой.getColorTextureId());
            g.pose().pushPose();
            g.pose().translate(0.0F, 0.0F, 400.0F);
            Matrix4f м = g.pose().last().pose();
            BufferBuilder bb = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            bb.addVertex(м, x0, y0, 0.0F).setUv(0.0F, 1.0F);
            bb.addVertex(м, x0, y1, 0.0F).setUv(0.0F, 0.0F);
            bb.addVertex(м, x1, y1, 0.0F).setUv(1.0F, 0.0F);
            bb.addVertex(м, x1, y0, 0.0F).setUv(1.0F, 1.0F);
            BufferUploader.drawWithShader(bb.buildOrThrow());
            g.pose().popPose();
            RenderSystem.defaultBlendFunc();
        }
    }

    @Override
    public void added() {
        this.позади = false;
    }

    void отпустить() {
        this.позади = false;
        this.removed();
    }

    @Override
    public void removed() {
        if (!this.позади) {
            if (this.слой != null) {
                this.слой.destroyBuffers();
                this.слой = null;
            }

            if (this.резкий != null) {
                this.резкий.destroyBuffers();
                this.резкий = null;
            }

            if (this.арт != null) {
                this.арт.close();
                this.арт = null;
            }

            this.живаяТ = this.живаяК = null;
            this.живаяКлюч = null;
            this.блески.clear();
            this.трещины.clear();
            this.трещиныКруга.clear();
            this.трещиныКлюч.clear();
            super.removed();
        }
    }

    static {
        FightScreen.Случай с = new FightScreen.Случай(12345.0);

        for (int j = 0; j < 7; j++) {
            for (int i = 0; i < 5; i++) {
                if (ЗАМОК_КЛЕТКИ[j].charAt(i) == '#') {
                    double xx = 2 * i;
                    double y = 2 * j;
                    double dx = xx + 1.0 - 5.0;
                    double dy = y + 1.0 - 7.0;
                    double дл = Math.hypot(dx, dy);
                    double ск = 40.0 + 50.0 * с.next();
                    дл = дл == 0.0 ? 1.0 : дл;
                    ОСКОЛКИ_ЗАМКА.add(
                        new double[]{xx, y, xx - 5.0, y - 7.0, dx / дл * ск + 25.0 + (с.next() - 0.5) * 30.0, dy / дл * ск * 0.5 - 90.0 - 60.0 * с.next()}
                    );
                }
            }
        }

        int[] ЦВ = new int[]{-1, -7859, -3168};

        for (int i = 0; i < 12; i++) {
            double у = (-200.0 + 220.0 * (i + с.next()) / 12.0) * Math.PI / 180.0;
            double ск = 55.0 + 50.0 * с.next();
            ИСКРЫ_ЗАМКА.add(
                new double[]{
                    13.0 * Math.cos(у),
                    13.0 * Math.sin(у),
                    Math.cos(у) * ск,
                    Math.sin(у) * ск - 50.0 - 60.0 * с.next(),
                    520.0 + 240.0 * с.next(),
                    с.next() < 0.7 ? 2.0 : 1.0,
                    ЦВ[i % 3]
                }
            );
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class Круг {
        private final Set<Long> на = new HashSet<>();
        private final Map<Integer, int[]> ряды = new HashMap<>();

        Круг(double ρ) {
            int x = 0;

            while (true) {
                int y = (int)Math.round(Math.sqrt(Math.max(0.0, ρ * ρ - (x + 0.5) * (x + 0.5))) - 0.5);
                if (x > y) {
                    return;
                }

                for (int[] ab : new int[][]{{x, y}, {y, x}}) {
                    this.точка(24 + ab[0], 24 + ab[1]);
                    this.точка(23 - ab[0], 24 + ab[1]);
                    this.точка(24 + ab[0], 23 - ab[1]);
                    this.точка(23 - ab[0], 23 - ab[1]);
                }

                x++;
            }
        }

        private static long ключ(int x, int y) {
            return (long)x << 32 ^ y & 4294967295L;
        }

        private void точка(int x, int y) {
            this.на.add(ключ(x, y));
            int[] r = this.ряды.computeIfAbsent(y, k -> new int[]{x, x});
            r[0] = Math.min(r[0], x);
            r[1] = Math.max(r[1], x);
        }

        boolean на(int x, int y) {
            return this.на.contains(ключ(x, y));
        }

        boolean внутри(int x, int y) {
            int[] r = this.ряды.get(y);
            return r != null && x > r[0] && x < r[1] && !this.на(x, y);
        }
    }

    @Environment(EnvType.CLIENT)
    private record Место(SkillBranches.Ветка ветка, int x, int y) {
    }

    @Environment(EnvType.CLIENT)
    private record Раскладка(double K, int cx, int footY, List<SkillsScreen.Место> места) {
    }

    @Environment(EnvType.CLIENT)
    private record Точка(int x, int y, float доля, boolean край) {
    }
}
