package net.donila.friend.client.wheel;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.wheel.WheelPick;
import net.donila.friend.wheel.WheelShow;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public class WheelScreen extends Screen {
    private static final int ВЫСОТА = 20;
    private static final int ПОЛЕ = 10;
    private static final int МИН = 64;
    private static final int МАКС = 200;
    private static final float ВОПРОС = 1.3333334F;
    private static final int СТРОКА = 15;
    private static final int ВОПРОС_МАКС = 150;
    private static final int КОЛЬЦО = 6;
    private static final int ЩЕЛЬ = 5;
    private static final int ОТ_ЦЕНТРА = 24;
    private static final int Р_МИН = 52;
    private static final int Р_МАКС = 700;
    private static final float ОВАЛ = 1.3F;
    private static final float ПОДРАСТАЕТ = 0.06F;
    private static final int ЗАТЕМНЕНИЕ = 1073741824;
    private static final int НАЗАД = 10;
    private static final float НАЗАД_ШРИФТ = 0.8888889F;
    private static final String НАЗАД_ТЕКСТ = "‹ назад";
    private static final int СМЕНА_УХОД = 140;
    private static final int СМЕНА_ВЫХОД = 120;
    private static final ResourceLocation КНОПКА = ResourceLocation.withDefaultNamespace("widget/button");
    private static final ResourceLocation КНОПКА_НАД = ResourceLocation.withDefaultNamespace("widget/button_highlighted");
    private static final ResourceLocation КНОПКА_НЕЛЬЗЯ = ResourceLocation.withDefaultNamespace("widget/button_disabled");
    public static KeyMapping клавиша;
    private static boolean ждётОтпускания;
    private boolean клавишаОтпущена;
    private static final int ВЫХОД = 0;
    private static final int ВХОД = 1;
    private final WheelShow колесо;
    private final List<WheelScreen.Кнопка> кнопки = new ArrayList<>();
    private String папка = "";
    private final List<WheelScreen.Кнопка> уходят = new ArrayList<>();
    private long сменаВ = -1L;
    private boolean назадВидно;
    private boolean начато;
    private final WheelScreen.Тело вопрос = new WheelScreen.Тело();
    private List<String> строкиВопроса = List.of();
    private float центрW;
    private float центрH;
    private float радиус;
    private float доля = 1.0F;
    private float cx;
    private float cy;
    private boolean уходит;
    private long выбранВ = -1L;

    public static boolean можноОткрыть(Minecraft игра) {
        if (ждётОтпускания && !клавишаНажата(игра)) {
            ждётОтпускания = false;
        }

        return !ждётОтпускания;
    }

    private static boolean клавишаНажата(Minecraft игра) {
        if (клавиша == null) {
            return false;
        }

        Key к = InputConstants.getKey(клавиша.saveString());
        return к.getType() == Type.KEYSYM && к.getValue() >= 0 && InputConstants.isKeyDown(игра.getWindow().getWindow(), к.getValue());
    }

    private static float изогнуть(int изгиб, float p) {
        if (изгиб == 0) {
            float c1 = 1.35F;
            float c3 = c1 + 1.0F;
            return 1.0F + c3 * (float)Math.pow(p - 1.0F, 3.0) + c1 * (float)Math.pow(p - 1.0F, 2.0);
        } else {
            return p * p * p;
        }
    }

    public WheelScreen(WheelShow колесо) {
        super(Component.literal(колесо.вопрос()));
        this.колесо = колесо;
        this.клавишаОтпущена = клавиша == null || !клавиша.isDown();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        boolean впервые = !this.начато;
        this.начато = true;
        this.cx = this.width / 2.0F;
        this.cy = this.height / 2.0F;
        long сейчас = Util.getMillis();
        if (this.сменаВ >= 0L) {
            this.расставитьПапку(сейчас);
        } else {
            this.разложить();
            if (впервые) {
                for (WheelShow.Ответ о : WheelShow.вПапке(this.колесо.ответы(), this.папка)) {
                    this.кнопки.add(new WheelScreen.Кнопка(о));
                }

                this.разложить();
                this.вопрос.x = this.cx;
                this.вопрос.y = this.cy;
                this.вопрос.o = 0.0F;
                this.вопрос.m = 0.85F;
                this.вопрос.повести(this.cx, this.cy, 1.0F, 1.0F, 180, 0, 0, сейчас);

                for (int i = 0; i < this.кнопки.size(); i++) {
                    WheelScreen.Кнопка к = this.кнопки.get(i);
                    к.тело.x = this.cx;
                    к.тело.y = this.cy;
                    к.тело.o = 0.0F;
                    к.тело.m = 0.55F;
                    к.тело.повести(к.местоX, к.местоY, 1.0F, 1.0F, 260, i * 32, 0, сейчас);
                }
            } else {
                this.вопрос.x = this.cx;
                this.вопрос.y = this.cy;

                for (WheelScreen.Кнопка к : this.кнопки) {
                    к.тело.x = к.местоX;
                    к.тело.y = к.местоY;
                }
            }
        }
    }

    private void разложить() {
        this.назадВидно = !this.папка.isEmpty();
        this.строкиВопроса = this.перенести(this.назадВидно ? WheelShow.имяПапки(this.папка) : this.колесо.вопрос());
        this.центрW = this.назадВидно ? this.font.width("‹ назад") * 0.8888889F : 0.0F;

        for (String с : this.строкиВопроса) {
            this.центрW = Math.max(this.центрW, this.font.width(с) * 1.3333334F);
        }

        this.центрH = this.строкиВопроса.size() * 15 + (this.назадВидно ? 10 : 0);
        this.радиус = Math.max(this.центрW, this.центрH) / 2.0F + 6.0F;
        float запрет = 2.0F * this.радиус;
        int n = this.кнопки.size();
        float[] x = new float[n];
        float[] y = new float[n];
        int[] w = new int[n];

        for (int i = 0; i < n; i++) {
            WheelScreen.Кнопка к = this.кнопки.get(i);
            к.w = Math.min(200, Math.max(64, this.font.width(к.ответ.текст()) + 20));
            w[i] = к.w;
        }

        for (int r = 52; r <= 700; r += 2) {
            for (int i = 0; i < n; i++) {
                double θ = (Math.PI * 2) * i / n;
                x[i] = (float)(1.3F * r * Math.sin(θ));
                y[i] = (float)(-r * Math.cos(θ));
            }

            if (!пересеклись(x, y, w, запрет)) {
                break;
            }
        }

        float шир = запрет / 2.0F;
        float выс = запрет / 2.0F;

        for (int i = 0; i < n; i++) {
            шир = Math.max(шир, Math.abs(x[i]) + w[i] / 2.0F);
            выс = Math.max(выс, Math.abs(y[i]) + 10.0F);
        }

        this.доля = Math.max(0.35F, Math.min(1.0F, Math.min((this.width / 2.0F - 12.0F) / (шир + 6.0F), (this.height / 2.0F - 12.0F) / (выс + 6.0F))));

        for (int i = 0; i < n; i++) {
            WheelScreen.Кнопка к = this.кнопки.get(i);
            к.местоX = this.cx + x[i] * this.доля;
            к.местоY = this.cy + y[i] * this.доля;
        }
    }

    private static boolean пересеклись(float[] x, float[] y, int[] w, float запрет) {
        for (int i = 0; i < x.length; i++) {
            if (Math.abs(x[i]) < (w[i] + запрет) / 2.0F + 24.0F && Math.abs(y[i]) < (20.0F + запрет) / 2.0F + 24.0F) {
                return true;
            }

            for (int j = i + 1; j < x.length; j++) {
                if (Math.abs(x[i] - x[j]) < (w[i] + w[j]) / 2.0F + 5.0F && Math.abs(y[i] - y[j]) < 25.0F) {
                    return true;
                }
            }
        }

        return false;
    }

    private List<String> перенести(String текст) {
        List<String> строки = new ArrayList<>();
        String сейчас = "";

        for (String слово : текст.trim().split("\\s+")) {
            String проба = сейчас.isEmpty() ? слово : сейчас + " " + слово;
            if (!сейчас.isEmpty() && !(this.font.width(проба) * 1.3333334F <= 150.0F)) {
                строки.add(сейчас);
                сейчас = слово;
            } else {
                сейчас = проба;
            }
        }

        строки.add(сейчас);
        return строки;
    }

    @Override
    public void renderBackground(GuiGraphics g, int мышьX, int мышьY, float доляКадра) {
        g.fill(0, 0, this.width, this.height, 1073741824);
    }

    @Override
    public void render(GuiGraphics g, int мышьX, int мышьY, float доляКадра) {
        long сейчас = Util.getMillis();
        if (this.сменаВ >= 0L && сейчас >= this.сменаВ) {
            this.расставитьПапку(сейчас);
        }

        this.вопрос.шаг(сейчас);

        for (WheelScreen.Кнопка к : this.уходят) {
            к.тело.шаг(сейчас);
            this.навести(к, false, сейчас);
            this.шагНаведения(к, сейчас);
        }

        this.уходят.removeIf(кx -> кx.тело.изгиб < 0 && кx.тело.o <= 0.01F);

        for (WheelScreen.Кнопка к : this.кнопки) {
            к.тело.шаг(сейчас);
            boolean над = !this.уходит && this.сменаВ < 0L && this.под(к, мышьX, мышьY);
            this.навести(к, над || к.нажата, сейчас);
            this.шагНаведения(к, сейчас);
        }

        this.renderBackground(g, мышьX, мышьY, доляКадра);
        this.рисоватьЛинии(g);

        for (WheelScreen.Кнопка к : this.уходят) {
            this.рисоватьКнопку(g, к);
        }

        for (WheelScreen.Кнопка к : this.кнопки) {
            this.рисоватьКнопку(g, к);
        }

        this.рисоватьВопрос(g);
        if (!this.уходит) {
            for (WheelScreen.Кнопка к : this.кнопки) {
                if (!к.ответ.можно() && !к.ответ.почему().isEmpty() && this.под(к, мышьX, мышьY)) {
                    g.renderTooltip(this.font, Component.literal(к.ответ.почему()), мышьX, мышьY);
                }
            }
        }
    }

    private boolean под(WheelScreen.Кнопка к, double мышьX, double мышьY) {
        float s = к.рост() * this.доля;
        return к.тело.o > 0.5F && Math.abs(мышьX - к.тело.x) <= к.w * s / 2.0F && Math.abs(мышьY - к.тело.y) <= 20.0F * s / 2.0F;
    }

    private void навести(WheelScreen.Кнопка к, boolean над, long сейчас) {
        float цель = над ? 1.0F : 0.0F;
        if (цель != к.нДо || к.нНачало < 0L) {
            к.нОт = к.н;
            к.нДо = цель;
            к.нНачало = сейчас;
        }
    }

    private void шагНаведения(WheelScreen.Кнопка к, long сейчас) {
        if (к.нНачало >= 0L) {
            float p = Math.min(1.0F, (float)(сейчас - к.нНачало) / 150.0F);
            к.н = к.нОт + (к.нДо - к.нОт) * (1.0F - (float)Math.pow(1.0F - p, 3.0));
        }
    }

    private void рисоватьКнопку(GuiGraphics g, WheelScreen.Кнопка к) {
        float o = Math.max(0.0F, Math.min(1.0F, к.тело.o));
        if (!(o < 0.02F)) {
            float s = к.рост() * this.доля;
            int w = к.w;
            int h = 20;
            boolean можно = к.ответ.можно();
            boolean наведена = можно && к.н > 0.5F;
            g.pose().pushPose();
            g.pose().translate(к.тело.x, к.тело.y, 0.0F);
            g.pose().scale(s, s, 1.0F);
            int сдвиг = наведена ? 3 : 2;
            g.fill(-w / 2 + сдвиг, -h / 2 + сдвиг, w - w / 2 + сдвиг, h - h / 2 + сдвиг, argb(0.55F * o, 0.0F, 0.0F, 0.0F));
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            g.setColor(1.0F, 1.0F, 1.0F, o);
            g.blitSprite(!можно ? КНОПКА_НЕЛЬЗЯ : (наведена ? КНОПКА_НАД : КНОПКА), -w / 2, -h / 2, w, h);
            g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            if (o > 0.1F) {
                String текст = к.ответ.текст();
                int цвет = можно ? 16777215 : 10526880;
                g.drawString(this.font, текст, -this.font.width(текст) / 2, -4, argbЦвет(o, цвет), true);
            }

            g.pose().popPose();
        }
    }

    private void рисоватьВопрос(GuiGraphics g) {
        float o = Math.max(0.0F, Math.min(1.0F, this.вопрос.o));
        if (!(o < 0.1F)) {
            float подъём = this.назадВидно ? 5.0F * this.вопрос.m * this.доля : 0.0F;
            float s = 1.3333334F * this.вопрос.m * this.доля;
            g.pose().pushPose();
            g.pose().translate(this.cx, this.cy - подъём, 0.0F);
            g.pose().scale(s, s, 1.0F);
            float всего = this.строкиВопроса.size() * 15 / 1.3333334F;

            for (int i = 0; i < this.строкиВопроса.size(); i++) {
                String с = this.строкиВопроса.get(i);
                int y = Math.round(-всего / 2.0F + i * 15 / 1.3333334F + 1.625F);
                g.drawString(this.font, с, -this.font.width(с) / 2, y, argbЦвет(o, 16777215), true);
            }

            g.pose().popPose();
            if (this.назадВидно) {
                float sн = 0.8888889F * this.вопрос.m * this.доля;
                float низ = this.строкиВопроса.size() * 15 / 2.0F * this.вопрос.m * this.доля - подъём;
                g.pose().pushPose();
                g.pose().translate(this.cx, this.cy + низ + 5.0F * this.вопрос.m * this.доля, 0.0F);
                g.pose().scale(sн, sн, 1.0F);
                g.drawString(this.font, "‹ назад", -this.font.width("‹ назад") / 2, -4, argbЦвет(o, 10526880), true);
                g.pose().popPose();
            }
        }
    }

    private void рисоватьЛинии(GuiGraphics g) {
        float qo = Math.max(0.0F, Math.min(1.0F, this.вопрос.o));
        float R = this.радиус * this.вопрос.m * this.доля;
        Matrix4f м = g.pose().last().pose();
        VertexConsumer кисть = g.bufferSource().getBuffer(RenderType.gui());
        if (qo > 0.03F) {
            float r0 = Math.max(R, (float)Math.hypot(this.центрW * this.доля / 2.0F + 4.0F, this.центрH * this.доля / 2.0F + 4.0F)) * 1.8F;
            пятно(кисть, м, this.cx, this.cy, r0, 0.34F * qo);
        }

        List<float[]> лучи = new ArrayList<>();
        List<WheelScreen.Кнопка> чьи = new ArrayList<>();
        List<WheelScreen.Кнопка> все = new ArrayList<>(this.уходят);
        все.addAll(this.кнопки);

        for (WheelScreen.Кнопка к : все) {
            if (!(к.тело.o < 0.03F)) {
                float dx = к.тело.x - this.cx;
                float dy = к.тело.y - this.cy;
                float d = (float)Math.hypot(dx, dy);
                if (!(d < 1.0F)) {
                    float ux = dx / d;
                    float uy = dy / d;
                    float s = к.рост() * this.доля;
                    float hw = к.w * s / 2.0F;
                    float hh = 20.0F * s / 2.0F;
                    float t1 = d - Math.min(ux != 0.0F ? hw / Math.abs(ux) : Float.MAX_VALUE, uy != 0.0F ? hh / Math.abs(uy) : Float.MAX_VALUE) - 3.0F;
                    if (t1 - R >= 2.0F) {
                        лучи.add(new float[]{ux, uy, R, t1});
                        чьи.add(к);
                    }
                }
            }
        }

        List<float[]> дуги = qo > 0.03F ? this.дугиКольца(лучи, чьи, R) : List.of();

        for (int проход = 0; проход < 3; проход++) {
            float сдвиг = проход == 0 ? 1.5F : 0.0F;

            for (float[] дуга : дуги) {
                float толщина = проход == 1 ? 3.0F : 1.0F;
                int цвет = проход == 0
                    ? argb(0.6F * qo, 0.0F, 0.0F, 0.0F)
                    : (проход == 1 ? argb(0.38F * qo, 0.0F, 0.0F, 0.0F) : argb(0.62F * qo, 1.0F, 1.0F, 1.0F));
                дуга(кисть, м, this.cx + сдвиг, this.cy + сдвиг, R, дуга[0], дуга[1], толщина, цвет);
            }

            for (int i = 0; i < лучи.size(); i++) {
                float[] л = лучи.get(i);
                WheelScreen.Кнопка к = чьи.get(i);
                float o = Math.min(1.0F, к.тело.o);
                float светло = 0.62F + 0.38F * к.н;
                float толщина = проход == 1 ? 3.0F : 1.0F + 0.6F * к.н;
                int цвет = проход == 0
                    ? argb(0.6F * o, 0.0F, 0.0F, 0.0F)
                    : (проход == 1 ? argb(0.38F * o, 0.0F, 0.0F, 0.0F) : argb(светло * o, 1.0F, 1.0F, 1.0F));
                линия(
                    кисть,
                    м,
                    this.cx + л[0] * л[2] + сдвиг,
                    this.cy + л[1] * л[2] + сдвиг,
                    this.cx + л[0] * л[3] + сдвиг,
                    this.cy + л[1] * л[3] + сдвиг,
                    толщина,
                    цвет
                );
            }
        }

        g.flush();
    }

    private List<float[]> дугиКольца(List<float[]> лучи, List<WheelScreen.Кнопка> чьи, float R) {
        List<float[]> разрывы = new ArrayList<>();

        for (int i = 0; i < лучи.size(); i++) {
            float[] л = лучи.get(i);
            WheelScreen.Кнопка к = чьи.get(i);
            float пол = 4.0F * (1.0F + 0.5F * к.н) * Math.min(1.0F, к.тело.o) / Math.max(1.0F, R);
            float φ = (float)Math.atan2(л[1], л[0]);
            разрывы.add(new float[]{φ - пол, φ + пол});
        }

        разрывы.sort((а, б) -> Float.compare(а[0], б[0]));
        List<float[]> слитые = new ArrayList<>();

        for (float[] р : разрывы) {
            float[] последний = слитые.isEmpty() ? null : слитые.get(слитые.size() - 1);
            if (последний != null && р[0] <= последний[1]) {
                последний[1] = Math.max(последний[1], р[1]);
            } else {
                слитые.add(new float[]{р[0], р[1]});
            }
        }

        float круг = (float) (Math.PI * 2);
        if (слитые.size() > 1 && слитые.get(слитые.size() - 1)[1] >= слитые.get(0)[0] + круг) {
            слитые.get(0)[0] = слитые.remove(слитые.size() - 1)[0] - круг;
        }

        List<float[]> дуги = new ArrayList<>();
        if (слитые.isEmpty()) {
            дуги.add(new float[]{0.0F, круг});
            return дуги;
        }

        for (int i = 0; i < слитые.size(); i++) {
            float от = слитые.get(i)[1];
            float до = i + 1 < слитые.size() ? слитые.get(i + 1)[0] : слитые.get(0)[0] + круг;
            if (до > от) {
                дуги.add(new float[]{от, до});
            }
        }

        return дуги;
    }

    private static void линия(VertexConsumer кисть, Matrix4f м, float x0, float y0, float x1, float y1, float толщина, int цвет) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float d = (float)Math.hypot(dx, dy);
        if (!(d < 0.01F)) {
            float nx = -dy / d * толщина / 2.0F;
            float ny = dx / d * толщина / 2.0F;
            кисть.addVertex(м, x0 + nx, y0 + ny, 0.0F).setColor(цвет);
            кисть.addVertex(м, x0 - nx, y0 - ny, 0.0F).setColor(цвет);
            кисть.addVertex(м, x1 - nx, y1 - ny, 0.0F).setColor(цвет);
            кисть.addVertex(м, x1 + nx, y1 + ny, 0.0F).setColor(цвет);
        }
    }

    private static void дуга(VertexConsumer кисть, Matrix4f м, float cx, float cy, float R, float от, float до, float толщина, int цвет) {
        int кусков = Math.max(1, (int)Math.ceil((до - от) / Math.toRadians(4.0)));
        float шаг = (до - от) / кусков;

        for (int i = 0; i < кусков; i++) {
            float а = от + i * шаг;
            float б = а + шаг;
            линия(
                кисть,
                м,
                cx + R * (float)Math.cos(а - 0.002F),
                cy + R * (float)Math.sin(а - 0.002F),
                cx + R * (float)Math.cos(б + 0.002F),
                cy + R * (float)Math.sin(б + 0.002F),
                толщина,
                цвет
            );
        }
    }

    private static void пятно(VertexConsumer кисть, Matrix4f м, float cx, float cy, float r, float альфа) {
        int кусков = 48;
        int середина = argb(альфа, 0.0F, 0.0F, 0.0F);
        int край = argb(0.0F, 0.0F, 0.0F, 0.0F);

        for (int i = 0; i < кусков; i++) {
            double а = (Math.PI * 2) * i / кусков;
            double б = (Math.PI * 2) * (i + 1) / кусков;
            кисть.addVertex(м, cx, cy, 0.0F).setColor(середина);
            кисть.addVertex(м, cx + r * (float)Math.cos(а), cy + r * (float)Math.sin(а), 0.0F).setColor(край);
            кисть.addVertex(м, cx + r * (float)Math.cos(б), cy + r * (float)Math.sin(б), 0.0F).setColor(край);
            кисть.addVertex(м, cx, cy, 0.0F).setColor(середина);
        }
    }

    private static int argb(float a, float r, float g, float b) {
        return (int)(Math.max(0.0F, Math.min(1.0F, a)) * 255.0F) << 24 | (int)(r * 255.0F) << 16 | (int)(g * 255.0F) << 8 | (int)(b * 255.0F);
    }

    private static int argbЦвет(float a, int rgb) {
        return Math.max(4, (int)(Math.max(0.0F, Math.min(1.0F, a)) * 255.0F)) << 24 | rgb;
    }

    @Override
    public boolean mouseClicked(double мышьX, double мышьY, int кнопкаМыши) {
        if (!this.уходит && this.выбранВ < 0L && this.сменаВ < 0L) {
            if (кнопкаМыши == 1) {
                if (!this.папка.isEmpty()) {
                    this.открытьПапку(WheelShow.выше(this.папка));
                }

                return true;
            } else {
                if (кнопкаМыши != 0) {
                    return true;
                }

                for (WheelScreen.Кнопка к : this.кнопки) {
                    if (this.под(к, мышьX, мышьY) && к.ответ.можно()) {
                        if (к.ответ.папкаЛи()) {
                            this.открытьПапку(к.ответ.открывает());
                        } else {
                            this.выбрать(к);
                        }

                        return true;
                    }
                }

                if (!this.папка.isEmpty() && Math.hypot(мышьX - this.cx, мышьY - this.cy) <= this.радиус * this.доля) {
                    this.открытьПапку(WheelShow.выше(this.папка));
                }

                return true;
            }
        } else {
            return true;
        }
    }

    private void открытьПапку(String путь) {
        long сейчас = Util.getMillis();
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));

        for (WheelScreen.Кнопка к : this.кнопки) {
            к.тело.повести(this.cx, this.cy, 0.0F, 0.55F, 140, 0, 1, сейчас);
            this.уходят.add(к);
        }

        this.кнопки.clear();
        this.вопрос.повести(this.cx, this.cy, 0.0F, 0.85F, 120, 0, 1, сейчас);
        this.папка = путь;

        for (WheelShow.Ответ о : WheelShow.вПапке(this.колесо.ответы(), путь)) {
            WheelScreen.Кнопка к = new WheelScreen.Кнопка(о);
            к.тело.x = this.cx;
            к.тело.y = this.cy;
            к.тело.o = 0.0F;
            к.тело.m = 0.55F;
            this.кнопки.add(к);
        }

        this.сменаВ = сейчас + 120L;
    }

    private void расставитьПапку(long сейчас) {
        this.сменаВ = -1L;
        this.разложить();
        this.вопрос.x = this.cx;
        this.вопрос.y = this.cy;
        this.вопрос.o = 0.0F;
        this.вопрос.m = 0.85F;
        this.вопрос.повести(this.cx, this.cy, 1.0F, 1.0F, 180, 0, 0, сейчас);

        for (int i = 0; i < this.кнопки.size(); i++) {
            WheelScreen.Кнопка к = this.кнопки.get(i);
            к.тело.x = this.cx;
            к.тело.y = this.cy;
            к.тело.o = 0.0F;
            к.тело.m = 0.55F;
            к.тело.повести(к.местоX, к.местоY, 1.0F, 1.0F, 260, i * 32, 0, сейчас);
        }
    }

    private void выбрать(WheelScreen.Кнопка к) {
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        к.нажата = true;
        this.выбранВ = Util.getMillis();
        ClientPlayNetworking.send(new WheelPick(к.ответ.id(), this.колесо.кровать()));
        if (this.minecraft.player != null) {
            this.minecraft.player.displayClientMessage(Component.literal("Выбрано: " + к.ответ.текст()), true);
        }
    }

    @Override
    public void tick() {
        long сейчас = Util.getMillis();
        if (this.выбранВ >= 0L && !this.уходит && сейчас - this.выбранВ >= 140L) {
            this.уйти();
        }

        if (this.уходит
            && this.вопрос.изгиб < 0
            && this.кнопки.stream().allMatch(к -> к.тело.изгиб < 0)
            && this.уходят.stream().allMatch(к -> к.тело.изгиб < 0)) {
            this.minecraft.setScreen(null);
        }
    }

    private void уйти() {
        if (!this.уходит) {
            this.уходит = true;
            this.сменаВ = -1L;
            long сейчас = Util.getMillis();
            this.вопрос.повести(this.cx, this.cy, 0.0F, 0.85F, 150, 0, 1, сейчас);

            for (WheelScreen.Кнопка к : this.кнопки) {
                к.тело.повести(this.cx, this.cy, 0.0F, 0.55F, 150, 0, 1, сейчас);
            }
        }
    }

    @Override
    public void onClose() {
        this.уйти();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (клавиша != null && клавиша.matches(keyCode, scanCode)) {
            if (this.клавишаОтпущена) {
                ждётОтпускания = true;
                this.уйти();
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

    @Environment(EnvType.CLIENT)
    private static final class Кнопка {
        final WheelShow.Ответ ответ;
        final WheelScreen.Тело тело = new WheelScreen.Тело();
        int w;
        float местоX;
        float местоY;
        float н;
        float нОт;
        float нДо;
        long нНачало = -1L;
        boolean нажата;

        Кнопка(WheelShow.Ответ ответ) {
            this.ответ = ответ;
        }

        float рост() {
            return this.тело.m * (1.0F + 0.06F * this.н);
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class Тело {
        float x;
        float y;
        float o;
        float m;
        float отX;
        float отY;
        float отO;
        float отM;
        float доX;
        float доY;
        float доO;
        float доM;
        long начало;
        int длина;
        int задержка;
        int изгиб = -1;

        void повести(float x, float y, float o, float m, int длина, int задержка, int изгиб, long сейчас) {
            this.отX = this.x;
            this.отY = this.y;
            this.отO = this.o;
            this.отM = this.m;
            this.доX = x;
            this.доY = y;
            this.доO = o;
            this.доM = m;
            this.длина = длина;
            this.задержка = задержка;
            this.изгиб = изгиб;
            this.начало = сейчас;
        }

        boolean шаг(long сейчас) {
            if (this.изгиб < 0) {
                return false;
            } else {
                float p = this.длина <= 0 ? 1.0F : Math.min(1.0F, Math.max(0.0F, (float)(сейчас - this.начало - this.задержка) / this.длина));
                float e = WheelScreen.изогнуть(this.изгиб, p);
                this.x = this.отX + (this.доX - this.отX) * e;
                this.y = this.отY + (this.доY - this.отY) * e;
                this.m = this.отM + (this.доM - this.отM) * e;
                float q = this.доO > this.отO ? Math.min(1.0F, p * 1.7F) : p;
                this.o = this.отO + (this.доO - this.отO) * q;
                if (p >= 1.0F) {
                    this.изгиб = -1;
                    return false;
                } else {
                    return true;
                }
            }
        }
    }
}
