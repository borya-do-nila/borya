package net.donila.friend.client.okno;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Random;
import net.donila.friend.McFriend;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.okno.КуклаБори;
import net.donila.friend.okno.ОкноБори;
import net.donila.friend.okno.ОкноБориСостояние;
import net.donila.friend.okno.ОкноБориФигура;
import net.donila.friend.task.ДеревянныеВещи;
import net.donila.friend.task.ДругойМир;
import net.donila.friend.task.ЖелезныеВещи;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class ОкноБориScreen extends Screen implements MenuAccess<ОкноБори> {
    static volatile ОкноБориСостояние состояние;
    private static КуклаБори кукла;
    private static int куклаЧья;
    private static final ArrayDeque<ОкноБориФигура> ждутКукле = new ArrayDeque<>();
    static final int КУКЛЕ_ЗАПАС = 3;
    private static final int ШИР = 370;
    private static final int ВЫС = 244;
    private static final int КАРТ_Ш = 374;
    private static final int КАРТ_В = 253;
    private static final ResourceLocation РАМКА = McFriend.id("textures/gui/okno/borya_window_frame.png");
    private static final ResourceLocation ТАБЛИЧКА = McFriend.id("textures/gui/okno/borya_window_plaque.png");
    private static final int ТАБЛ_Ш = 84;
    private static final int ТАБЛ_В = 26;
    private static final int ТАБЛ_X = 143;
    private static final int РАМКА_Ш = 374;
    private static final int РАМКА_В = 248;
    private static final int ПОЛОСА = 12;
    private static final int ПОЛОСА_НИЗ = 13;
    private static final int УГОЛОК = 26;
    private static final int ШАГ_РИСУНКА = 16;
    private static final int ЦX = 185;
    private static final int ЦY = 122;
    private static final int СЖАТО = 14;
    private static final double ФОН_МС = 150.0;
    private static final double УГОЛКИ_МС = 160.0;
    private static final double ПЕРЕЛЁТ = 1.4;
    private static final double ТАБЛ_С = 125.0;
    private static final double ТАБЛ_МС = 210.0;
    private static final double ВНУТРИ_С = 165.0;
    private static final double ВНУТРИ_МС = 150.0;
    private static final double УПРУГОСТЬ = 1.25;
    private static final double ПЕРИОД = 0.8;
    private static final double КОНЕЦ = Math.max(335.0, 315.0);
    private static final int ТЁМНЫЙ = -15527149;
    private static final long НАЧАТЬ = Long.MIN_VALUE;
    private long откр = Long.MIN_VALUE;
    private long закр = -1L;
    private double закрОт;
    private boolean звукТаблички;
    private TextureTarget резкий;
    private static final ResourceLocation СЕРДЦЕ = ResourceLocation.withDefaultNamespace("hud/heart/full");
    private static final ResourceLocation ЕДА = ResourceLocation.withDefaultNamespace("hud/food_full");
    private static final ResourceLocation МОЛНИЯ = McFriend.id("okno/energy");
    private static final int БРОНЯ_X = 17;
    private static final int БРОНЯ_Y = 30;
    private static final int БРОНЯ_Я = 32;
    private static final int БРОНЯ_ШАГ = 38;
    private static final int БОРЯ_X1 = 53;
    private static final int БОРЯ_Y1 = 30;
    private static final int БОРЯ_X2 = 197;
    private static final int БОРЯ_Y2 = 176;
    private static final int ИНСТР_X = 17;
    private static final int ИНСТР_Y = 184;
    private static final int ИНСТР_Я = 22;
    private static final int ЩИТ_X = 175;
    private static final int П_X1 = 203;
    private static final int П_X2 = 353;
    private static final int ГДЕ_Y1 = 30;
    private static final int ГДЕ_Y2 = 58;
    private static final int ДЕЛО_Y1 = 62;
    private static final int ДЕЛО_Y2 = 104;
    private static final int ПОЛОСЫ_Y1 = 108;
    private static final int ПОЛОСЫ_Y2 = 170;
    private static final int НУЖНО_Y1 = 174;
    private static final int НУЖНО_Y2 = 206;
    private static final int ЧАСТЕЙ = 10;
    private static final int ЧАСТЬ = 12;
    private static final int ПОДПИСЬ = -4934476;
    private static final int БЕЛЫЙ = -1;
    private static final int РУКА = -1522361;
    private static final ResourceLocation[] СИЛУЭТ = new ResourceLocation[]{
        InventoryMenu.EMPTY_ARMOR_SLOT_HELMET,
        InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE,
        InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS,
        InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS
    };
    private final ОкноБори menu;
    private float k = 1.0F;
    private float x0;
    private float y0;
    private boolean тянем;

    static void фигура(ОкноБориФигура ф) {
        Minecraft игра = Minecraft.getInstance();
        if (игра.level != null && игра.screen instanceof ОкноБориScreen) {
            if (кукла == null || кукла.level() != игра.level || куклаЧья != ф.боря()) {
                кукла = new КуклаБори(игра.level);
                куклаЧья = ф.боря();
            }

            ждутКукле.add(ф);

            while (ждутКукле.size() > 3) {
                ждутКукле.poll();
            }
        }
    }

    static void забытьКуклу() {
        ждутКукле.clear();
    }

    public ОкноБориScreen(ОкноБори menu, Inventory твой, Component title) {
        super(title);
        this.menu = menu;
        МирКопия.ОН.очистить();
        СуществаВОкне.очистить();
    }

    public ОкноБори getMenu() {
        return this.menu;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void раскладка() {
        Window окно = this.minecraft.getWindow();
        int p = (int)Math.max(1.0, Math.floor(Math.min(0.6 * окно.getWidth() / 370.0, 0.75 * окно.getHeight() / 244.0)));
        double gs = окно.getGuiScale();
        this.k = (float)(p / gs);
        this.x0 = (float)(Math.floor((окно.getWidth() - 370 * p) / 2.0) / gs);
        this.y0 = (float)(Math.floor((окно.getHeight() - 244 * p) / 2.0 + 3 * p) / gs);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        double t = this.миг();
        if (this.закр < 0L || !(t <= 0.0)) {
            this.фон(g, mouseX, mouseY, partialTick, плавно(зажать(t / 150.0, 0.0, 1.0)));
            this.раскладка();
            ОкноБориСостояние с = состояние;
            boolean раскрыта = t >= 160.0;
            PoseStack pose = g.pose();
            pose.pushPose();
            pose.translate(this.x0, this.y0, 0.0F);
            pose.scale(this.k, this.k, 1.0F);
            RenderSystem.enableBlend();
            if (раскрыта) {
                g.blit(РАМКА, -2, -7, 0.0F, 0.0F, 374, 253, 374, 253);
                this.ящик(g, 53, 30, 197, 176);
                this.броня(g);
                this.инструменты(g, с);
                this.справа(g, с);
            } else {
                this.рамка(g, t);
            }

            pose.popPose();
            if (раскрыта) {
                this.боря(g, с, mouseX, mouseY);
                double а = 1.0 - плавно(зажать((t - 165.0) / 150.0, 0.0, 1.0));
                if (а > 0.002) {
                    pose.pushPose();
                    pose.translate(this.x0, this.y0, 400.0F);
                    pose.scale(this.k, this.k, 1.0F);
                    g.fill(10, 10, 360, 233, (int)Math.round(а * 255.0) << 24 | 1250067);
                    pose.popPose();
                }
            }

            this.табличка(g, t);
            if (t >= КОНЕЦ && this.закр < 0L) {
                this.подсказка(g, mouseX, mouseY);
            }
        }
    }

    private double миг() {
        long сейчас = Util.getMillis();
        if (this.откр == Long.MIN_VALUE) {
            this.откр = сейчас;
            звук(SoundEvents.VAULT_OPEN_SHUTTER, 0.25, 1.0);
        }

        double t = Math.min(сейчас - this.откр, КОНЕЦ);
        if (this.закр >= 0L) {
            return Math.max(0.0, this.закрОт - (сейчас - this.закр));
        }

        if (!this.звукТаблички && t >= 125.0) {
            this.звукТаблички = true;
            звук(SoundEvents.ITEM_PICKUP, 0.15, 0.8);
        }

        return t;
    }

    private static void звук(SoundEvent з, double громкость, double высота) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(з, (float)высота, (float)громкость));
    }

    static double зажать(double x, double a, double b) {
        return Math.max(a, Math.min(b, x));
    }

    private static double плавно(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    private static double сПерелётом(double t, double c1) {
        double c3 = c1 + 1.0;
        return 1.0 + c3 * Math.pow(t - 1.0, 3.0) + c1 * Math.pow(t - 1.0, 2.0);
    }

    private static double упруго(double t, double a, double п) {
        if (t <= 0.0) {
            return 0.0;
        }

        if (t >= 1.0) {
            return 1.0;
        }

        a = Math.max(1.0, a);
        double s = п / (Math.PI * 2) * Math.asin(1.0 / a);
        return a * Math.pow(2.0, -10.0 * t) * Math.sin((t - s) * 2.0 * Math.PI / п) + 1.0;
    }

    private static double ход(double t, double t0, double t1) {
        double p = зажать((t - t0) / Math.max(1.0, t1 - t0), 0.0, 1.0);
        return p >= 1.0 ? 1.0 : сПерелётом(p, 1.4);
    }

    private static int[] размер(double t) {
        double ex = ход(t, 0.0, 96.0);
        double ey = ход(t, 64.0, 160.0);
        return new int[]{(int)Math.round(14.0 + 173.0 * ex), (int)Math.round(14.0 + 110.0 * ey)};
    }

    private void рамка(GuiGraphics g, double t) {
        int[] пол = размер(t);
        int x = 185 - пол[0];
        int y = 122 - пол[1];
        int w = 2 * пол[0];
        int h = 2 * пол[1];
        if (w > 24 && h > 25) {
            g.fill(x + 12, y + 12, x + w - 12, y + h - 13, -15527149);
        }

        this.вдоль(g, x, y, w, 5, 12);
        this.вдоль(g, x, y + h - 13, w, 240, 13);
        this.поперёк(g, x, y, h, 0, 12);
        this.поперёк(g, x + w - 12, y, h, 362, 12);
        g.blit(РАМКА, x, y, 0.0F, 5.0F, 26, 26, 374, 253);
        g.blit(РАМКА, x + w - 26, y, 348.0F, 5.0F, 26, 26, 374, 253);
        g.blit(РАМКА, x, y + h - 26, 0.0F, 227.0F, 26, 26, 374, 253);
        g.blit(РАМКА, x + w - 26, y + h - 26, 348.0F, 227.0F, 26, 26, 374, 253);
    }

    private void вдоль(GuiGraphics g, int x, int y, int w, int v, int tt) {
        int d = x;

        while (d < x + w) {
            int s = d + 2;

            while (s < 26) {
                s += 16;
            }

            while (s >= 348) {
                s -= 16;
            }

            int n = Math.min(x + w - d, 348 - s);
            g.blit(РАМКА, d, y, s, v, n, tt, 374, 253);
            d += n;
        }
    }

    private void поперёк(GuiGraphics g, int x, int y, int h, int u, int tt) {
        int d = y;

        while (d < y + h) {
            int s = d + 7;

            while (s < 31) {
                s += 16;
            }

            while (s >= 227) {
                s -= 16;
            }

            int n = Math.min(y + h - d, 227 - s);
            g.blit(РАМКА, x, d, u, s, tt, n, 374, 253);
            d += n;
        }
    }

    private void табличка(GuiGraphics g, double t) {
        double pt = (t - 125.0) / 210.0;
        if (!(pt <= 0.0)) {
            double м = pt >= 1.0 ? 1.0 : упруго(pt, 1.25, 0.8);
            if (Math.abs(м - 1.0) < 0.005) {
                м = 1.0;
            }

            if (!(м <= 0.001)) {
                int верх = t >= 160.0 ? -2 : 122 - размер(t)[1];
                int тy = верх - 5;
                PoseStack pose = g.pose();
                pose.pushPose();
                pose.translate(this.x0, this.y0, 500.0F);
                pose.scale(this.k, this.k, 1.0F);
                RenderSystem.enableBlend();
                if (м == 1.0) {
                    g.blit(ТАБЛИЧКА, 143, тy, 0.0F, 0.0F, 84, 26, 84, 26);
                } else {
                    pose.translate(185.0, тy + 13.0, 0.0);
                    pose.scale((float)м, (float)м, 1.0F);
                    g.blit(ТАБЛИЧКА, -42, -13, 0.0F, 0.0F, 84, 26, 84, 26);
                }

                pose.popPose();
            }
        }
    }

    private void фон(GuiGraphics g, int mouseX, int mouseY, float доля, double аф) {
        RenderTarget мир = this.minecraft.getMainRenderTarget();
        boolean таять = аф < 1.0;
        if (таять) {
            if (this.резкий == null || this.резкий.width != мир.width || this.резкий.height != мир.height) {
                if (this.резкий != null) {
                    this.резкий.destroyBuffers();
                }

                this.резкий = new TextureTarget(мир.width, мир.height, false, Minecraft.ON_OSX);
            }

            GlStateManager._glBindFramebuffer(36008, мир.frameBufferId);
            GlStateManager._glBindFramebuffer(36009, this.резкий.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, мир.width, мир.height, 0, 0, мир.width, мир.height, 16384, 9728);
            this.резкий.bindWrite(false);
            RenderSystem.colorMask(false, false, false, true);
            RenderSystem.clearColor(0.0F, 0.0F, 0.0F, 1.0F);
            RenderSystem.clear(16384, Minecraft.ON_OSX);
            RenderSystem.colorMask(true, true, true, true);
            мир.bindWrite(false);
        } else if (this.резкий != null) {
            this.резкий.destroyBuffers();
            this.резкий = null;
        }

        this.renderBackground(g, mouseX, mouseY, доля);
        g.flush();
        if (таять) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, this.резкий.getColorTextureId());
            Matrix4f м = g.pose().last().pose();
            float a = (float)(1.0 - аф);
            BufferBuilder bb = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            bb.addVertex(м, 0.0F, 0.0F, 0.0F).setUv(0.0F, 1.0F).setColor(1.0F, 1.0F, 1.0F, a);
            bb.addVertex(м, 0.0F, this.height, 0.0F).setUv(0.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, a);
            bb.addVertex(м, this.width, this.height, 0.0F).setUv(1.0F, 0.0F).setColor(1.0F, 1.0F, 1.0F, a);
            bb.addVertex(м, this.width, 0.0F, 0.0F).setUv(1.0F, 1.0F).setColor(1.0F, 1.0F, 1.0F, a);
            BufferUploader.drawWithShader(bb.buildOrThrow());
        }
    }

    @Override
    public void tick() {
        super.tick();
        СуществаВОкне.тик();
        ОкноБориФигура ф = ждутКукле.poll();
        if (ф != null && кукла != null && кукла.level() == this.minecraft.level) {
            кукла.принять(ф);
        }

        if (this.закр >= 0L && this.миг() <= 0.0 && this.minecraft.player != null) {
            this.minecraft.player.closeContainer();
        }
    }

    private void даль(GuiGraphics g, ОкноБориСостояние с, int x, int y) {
        if (this.minecraft.player != null) {
            double dx = с.x() + 0.5 - this.minecraft.player.getX();
            double dy = с.y() - this.minecraft.player.getY();
            double dz = с.z() + 0.5 - this.minecraft.player.getZ();
            String слова = далью(Math.sqrt(dx * dx + dy * dy + dz * dz));
            int влезет = 348 - x;
            int ширина = this.font.width(слова);
            if (ширина <= влезет) {
                g.drawString(this.font, слова, x, y, -1, true);
            } else {
                float мельче = (float)влезет / ширина;
                g.pose().pushPose();
                g.pose().translate(x, y + (1.0F - мельче) * 9.0F / 2.0F, 0.0F);
                g.pose().scale(мельче, мельче, 1.0F);
                g.drawString(this.font, слова, 0, 0, -1, true);
                g.pose().popPose();
            }
        }
    }

    private boolean вКрае() {
        return this.minecraft.level != null && ДругойМир.Мир.какой(this.minecraft.level) == ДругойМир.Мир.КРАЙ;
    }

    private boolean вДругомМире() {
        return this.minecraft.level != null && !ДругойМир.верхний(this.minecraft.level);
    }

    private void шум(GuiGraphics g, int x1, int y1, int x2, int y2) {
        g.fill(x1, y1, x2, y2, -15198184);
        int шаг = Math.max(2, Math.round(this.k));
        Random жребий = new Random(Util.getMillis() / 50L);

        for (int y = y1; y < y2; y += шаг) {
            for (int x = x1; x < x2; x += шаг) {
                int v = 40 + жребий.nextInt(200);
                g.fill(x, y, Math.min(x + шаг, x2), Math.min(y + шаг, y2), 0xFF000000 | v << 16 | v << 8 | v);
            }
        }
    }

    static String далью(double блоков) {
        long n = Math.round(блоков);
        if (блоков < 1.0) {
            return "рядом с тобой";
        }

        boolean одном = n % 10L == 1L && n % 100L != 11L;
        return "в " + n + (одном ? " блоке" : " блоках") + " от тебя";
    }

    private void ящик(GuiGraphics g, int x1, int y1, int x2, int y2) {
        g.fill(x1, y1, x2, y2, -10855846);
        g.fill(x1, y1, x2 - 1, y2 - 1, -16053493);
        g.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, -1072557550);
    }

    private void ячейка(GuiGraphics g, int x, int y, int я) {
        g.fill(x, y, x + я, y + я, -9539986);
        g.fill(x, y, x + я - 1, y + я - 1, -15066598);
        g.fill(x + 1, y + 1, x + я - 1, y + я - 1, -13750738);
    }

    private void вещь(GuiGraphics g, ItemStack что, int x, int y, float мас) {
        if (!что.isEmpty()) {
            PoseStack pose = g.pose();
            pose.pushPose();
            pose.translate(x, y, 0.0F);
            pose.scale(мас, мас, 1.0F);
            g.renderItem(что, 0, 0);
            g.renderItemDecorations(this.font, что, 0, 0);
            pose.popPose();
        }
    }

    private void броня(GuiGraphics g) {
        for (int i = 0; i < 4; i++) {
            int x = 17;
            int y = 30 + i * 38;
            ItemStack что = this.menu.getSlot(8 + i).getItem();
            this.ячейка(g, x, y, 32);
            if (что.isEmpty()) {
                RenderSystem.enableBlend();
                g.blit(x + 4, y + 4, 0, 24, 24, this.minecraft.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(СИЛУЭТ[i]));
            } else {
                this.вещь(g, что, x + 4, y + 4, 1.5F);
            }
        }
    }

    private static int инструментX(int i) {
        return i < 7 ? 17 + i * 22 : 175;
    }

    private void инструменты(GuiGraphics g, ОкноБориСостояние с) {
        for (int i = 0; i < МешокБори.В_ОКНЕ.length; i++) {
            int x = инструментX(i);
            int y = 184;
            ItemStack что = this.menu.getSlot(i).getItem();
            this.ячейка(g, x, y, 22);
            if (!что.isEmpty()) {
                this.вещь(g, что, x + 3, y + 3, 1.0F);
            } else {
                ItemStack вРуке = с == null ? ItemStack.EMPTY : вРукеДля(с, МешокБори.В_ОКНЕ[i]);
                if (!вРуке.isEmpty()) {
                    g.renderOutline(x + 1, y + 1, 20, 20, -1522361);
                    this.вещь(g, вРуке, x + 3, y + 3, 1.0F);
                } else {
                    RenderSystem.enableBlend();
                    g.blit(x + 3, y + 3, 0, 16, 16, this.minecraft.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(МешокБори.контур(МешокБори.В_ОКНЕ[i])));
                }
            }
        }
    }

    private static ItemStack вРукеДля(ОкноБориСостояние с, int ячейка) {
        for (ItemStack что : new ItemStack[]{с.вРуке(), с.вЛевой()}) {
            int своя = МешокБори.своя(что);
            if (своя == ячейка && своя != 35) {
                return что;
            }
        }

        return ItemStack.EMPTY;
    }

    private void справа(GuiGraphics g, ОкноБориСостояние с) {
        int x = 208;
        this.ящик(g, 203, 30, 353, 58);
        g.drawString(this.font, "Где он:", x, 35, -4934476, true);
        this.ящик(g, 203, 62, 353, 104);
        g.drawString(this.font, "Что делает:", x, 67, -4934476, true);
        this.ящик(g, 203, 108, 353, 170);
        this.ящик(g, 203, 174, 353, 206);
        g.drawString(this.font, "Ему нужно:", x, 179, -4934476, true);
        if (с != null) {
            if (this.вКрае()) {
                g.drawString(this.font, "X: ?   Y: ?   Z: ?", x, 47, -1, true);
            } else {
                g.drawString(this.font, "X: " + с.x() + "   Y: " + с.y() + "   Z: " + с.z(), x, 47, -1, true);
            }

            if (!this.вДругомМире()) {
                this.даль(g, с, x + this.font.width("Где он: "), 35);
            }

            int ty = 80;
            int тx = x + 20;
            this.значокДела(g, с, x, ty);
            List<FormattedCharSequence> строки = this.font.split(Component.literal(с.дело()), 348 - тx);
            if (строки.size() == 1) {
                g.drawString(this.font, строки.get(0), тx, ty + 4, -1, true);
            } else {
                for (int i = 0; i < Math.min(2, строки.size()); i++) {
                    g.drawString(this.font, строки.get(i), тx, ty + i * 10, -1, true);
                }
            }

            this.полоса(g, СЕРДЦЕ, 112, доля(с.здоровье(), с.здоровьеИз()), -2086872, -38310, -7466992);
            this.полоса(g, ЕДА, 131, доля(с.сытость(), с.сытостьИз()), -1010146, -15254, -6663672);
            this.полоса(g, МОЛНИЯ, 150, доля(с.силы(), с.силыИз()), -13719312, -7415553, -15442278);
            if (с.блоки() >= 0.0F) {
                int ny = 188;
                this.вещь(g, new ItemStack(Items.DIRT), x, ny, 1.0F);
                g.drawString(this.font, "Блоки", x + 20, ny + 4, -1, true);
                int полных = с.блоки() <= 0.0F ? 0 : Math.max(1, Math.round(с.блоки() * 10.0F));
                int px = x + 22 + this.font.width("Блоки") + 6;
                int py = ny + 3;
                int часть = Math.max(4, Math.min(12, (348 - px) / 10));

                for (int i = 0; i < 10; i++) {
                    int x1 = px + i * часть;
                    int x2 = x1 + часть - 1;
                    g.fill(x1, py, x2, py + 10, -16119286);
                    if (i < полных) {
                        g.fill(x1 + 1, py + 1, x2 - 1, py + 9, -7644629);
                        g.fill(x1 + 1, py + 1, x2 - 1, py + 3, -4617643);
                        g.fill(x1 + 1, py + 7, x2 - 1, py + 9, -10864616);
                    } else {
                        g.fill(x1 + 1, py + 1, x2 - 1, py + 9, -14277082);
                    }
                }
            }

            if (с.вещи() != 0) {
                boolean мелко = с.блоки() >= 0.0F;
                float мас = мелко ? 0.75F : 1.0F;
                int шаг = мелко ? 13 : 18;
                int vx = мелко ? x + this.font.width("Ему нужно:") + 6 : x;
                int vy = мелко ? 176 : 188;

                for (ДеревянныеВещи.Вещь в : ДеревянныеВещи.Вещь.values()) {
                    for (ДеревянныеВещи.Ступень ст : ДеревянныеВещи.Ступень.values()) {
                        ДеревянныеВещи.Заказ з = new ДеревянныеВещи.Заказ(в, ст);
                        if ((с.вещи() & з.бит()) != 0 && vx + шаг <= 351) {
                            this.вещь(g, new ItemStack(з.предмет()), vx, vy, мас);
                            vx += шаг;
                        }
                    }
                }

                for (ЖелезныеВещи.Доспех д : ЖелезныеВещи.Доспех.values()) {
                    if ((с.вещи() & д.бит()) != 0 && vx + шаг <= 351) {
                        this.вещь(g, new ItemStack(д.предмет()), vx, vy, мас);
                        vx += шаг;
                    }
                }
            }
        }
    }

    private void значокДела(GuiGraphics g, ОкноБориСостояние с, int x, int y) {
        if (с.значокОсобый() != 1 && с.значокОсобый() != 2) {
            this.вещь(g, с.значок(), x, y, 1.0F);
        } else {
            RenderSystem.enableBlend();
            g.blitSprite(с.значокОсобый() == 1 ? СЕРДЦЕ : МОЛНИЯ, x - 1, y - 1, 18, 18);
        }
    }

    private static float доля(float сколько, float из) {
        return из <= 0.0F ? 0.0F : Math.max(0.0F, Math.min(1.0F, сколько / из));
    }

    private void полоса(GuiGraphics g, ResourceLocation значок, int y, float доля, int цвет, int свет, int тень) {
        int x = 208;
        RenderSystem.enableBlend();
        g.blitSprite(значок, x, y, 18, 18);
        int полных = доля <= 0.0F ? 0 : Math.max(1, Math.round(доля * 10.0F));
        int px = x + 24;
        int py = y + 4;

        for (int i = 0; i < 10; i++) {
            int x1 = px + i * 12;
            int x2 = x1 + 12 - 1;
            g.fill(x1, py, x2, py + 10, -16119286);
            if (i < полных) {
                g.fill(x1 + 1, py + 1, x2 - 1, py + 9, цвет);
                g.fill(x1 + 1, py + 1, x2 - 1, py + 3, свет);
                g.fill(x1 + 1, py + 7, x2 - 1, py + 9, тень);
            } else {
                g.fill(x1 + 1, py + 1, x2 - 1, py + 9, -14277082);
            }
        }
    }

    private void боря(GuiGraphics g, ОкноБориСостояние с, int mouseX, int mouseY) {
        КуклаБори копия = кукла;
        int чей = с != null ? с.боря() : (копия != null ? куклаЧья : -1);
        LivingEntity кого = (чей >= 0 && this.minecraft.level != null ? this.minecraft.level.getEntity(чей) : null) instanceof LivingEntity живой
            ? живой
            : копия;
        if (this.вКрае()) {
            this.шум(
                g,
                Math.round(this.x0 + 54.0F * this.k),
                Math.round(this.y0 + 31.0F * this.k),
                Math.round(this.x0 + 196.0F * this.k),
                Math.round(this.y0 + 175.0F * this.k)
            );
        } else if (кого != null) {
            if (КамераБори.можно()) {
                double gs = this.minecraft.getWindow().getGuiScale();
                КамераБори.рисовать(
                    g,
                    кого,
                    (int)Math.round((this.x0 + 54.0F * this.k) * gs),
                    (int)Math.round((this.y0 + 31.0F * this.k) * gs),
                    (int)Math.round((this.x0 + 196.0F * this.k) * gs),
                    (int)Math.round((this.y0 + 175.0F * this.k) * gs),
                    this.minecraft.getTimer().getGameTimeDeltaPartialTick(false)
                );
            } else {
                int x1 = Math.round(this.x0 + 55.0F * this.k);
                int y1 = Math.round(this.y0 + 32.0F * this.k);
                int x2 = Math.round(this.x0 + 195.0F * this.k);
                int y2 = Math.round(this.y0 + 174.0F * this.k);
                int мас = Math.round((y2 - y1) * 0.42F);
                InventoryScreen.renderEntityInInventoryFollowsMouse(g, x1, y1, x2, y2, мас, 0.0625F, mouseX, mouseY, кого);
            }
        }
    }

    private void подсказка(GuiGraphics g, int mouseX, int mouseY) {
        float mx = (mouseX - this.x0) / this.k;
        float my = (mouseY - this.y0) / this.k;
        ItemStack над = ItemStack.EMPTY;

        for (int i = 0; i < 4; i++) {
            int x = 17;
            int y = 30 + i * 38;
            if (mx >= x && mx < x + 32 && my >= y && my < y + 32) {
                над = this.menu.getSlot(8 + i).getItem();
            }
        }

        for (int i = 0; i < МешокБори.В_ОКНЕ.length; i++) {
            int x = инструментX(i);
            if (mx >= x && mx < x + 22 && my >= 184.0F && my < 206.0F) {
                над = this.menu.getSlot(i).getItem();
                ОкноБориСостояние с = состояние;
                if (над.isEmpty() && с != null) {
                    над = вРукеДля(с, МешокБори.В_ОКНЕ[i]);
                }
            }
        }

        if (!над.isEmpty()) {
            g.renderTooltip(this.font, над, mouseX, mouseY);
        }
    }

    private boolean вКамере(double mouseX, double mouseY) {
        double mx = (mouseX - this.x0) / this.k;
        double my = (mouseY - this.y0) / this.k;
        return mx >= 54.0 && mx < 196.0 && my >= 31.0 && my < 175.0;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int кнопка) {
        if (this.закр >= 0L) {
            return true;
        } else if (кнопка == 0 && КамераБори.можно() && this.вКамере(mouseX, mouseY)) {
            this.тянем = true;
            КамераБори.взять();
            return true;
        } else {
            return super.mouseClicked(mouseX, mouseY, кнопка);
        }
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int кнопка, double dx, double dy) {
        if (this.тянем) {
            КамераБори.тянуть(dx / (144.0F * this.k), dy / (146.0F * this.k));
            return true;
        } else {
            return super.mouseDragged(mouseX, mouseY, кнопка, dx, dy);
        }
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int кнопка) {
        if (кнопка == 0 && this.тянем) {
            this.тянем = false;
            КамераБори.отпустить();
            return true;
        } else {
            return super.mouseReleased(mouseX, mouseY, кнопка);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.закр >= 0L) {
            return true;
        }

        if (ОкноБориКлиент.клавиша != null && ОкноБориКлиент.клавиша.matches(keyCode, scanCode)) {
            if (!ОкноБориКлиент.зажатаБыла) {
                this.onClose();
            }

            return true;
        } else if (this.minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        } else {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
    }

    @Override
    public void onClose() {
        if (this.закр < 0L) {
            if (this.откр == Long.MIN_VALUE) {
                this.minecraft.player.closeContainer();
            } else {
                this.закр = Util.getMillis();
                this.закрОт = Math.min(this.закр - this.откр, КОНЕЦ);
                this.тянем = false;
                КамераБори.отпустить();
                звук(SoundEvents.VAULT_CLOSE_SHUTTER, 0.25, 1.0);
            }
        }
    }

    @Override
    public void removed() {
        if (this.minecraft.player != null) {
            this.menu.removed(this.minecraft.player);
        }

        кукла = null;
        МирКопия.ОН.очистить();
        СуществаВОкне.очистить();
        КамераБори.закрыть();
        if (this.резкий != null) {
            this.резкий.destroyBuffers();
            this.резкий = null;
        }
    }
}
