package net.donila.friend.client.skills;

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
import com.mojang.math.Axis;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.skills.FightProgress;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.GuiSpriteManager;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling.Stretch;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public class FightScreen extends Screen {
    static final int ОШ = 370;
    static final int ОВ = 244;
    static final int F = 9;
    static final int ШП = 40;
    static final int КОЛ = 70;
    static final int ШАГ = 46;
    static final int IW = 352;
    static final int IH = 226;
    static final int ЗАПАС = 128;
    static final int ВЕРХ = 49;
    static final int ДХ = 10;
    static final int НИЗ = 235;
    static final int ТАБЛ_Ш = 72;
    static final int ТАБЛ_В = 26;
    static final int УГОЛОК = 26;
    static final int СЖАТО = 14;
    static final int ЦЕПЬ_ПОДНЯТА = 16;
    static final float CX = 185.0F;
    static final float CY = 122.0F;
    private static final Map<String, ResourceLocation> КАРТИНКИ = new HashMap<>();
    static final ResourceLocation РАМКА = т("frame");
    static final ResourceLocation РАМКА_ШИРЕ = т("frame_wide");
    static final ResourceLocation ТАБЛ = т("plaque");
    static final ResourceLocation ТАБЛ_БУКВЫ = т("plaque_letters");
    static final ResourceLocation ТАБЛ_ТЕНЬ = т("plaque_shadow");
    static final ResourceLocation ШАПКА = т("header");
    static final ResourceLocation СТУПЕНИ = т("steps");
    static final ResourceLocation ТЕНЬ_ОКНА = т("window_shadow");
    static final ResourceLocation ЦЕПЬ = т("chain");
    static final ResourceLocation ТРОЛЛЬ = т("troll");
    static final ResourceLocation ЗАТЕМНЕНИЕ = т("backdrop");
    static final ResourceLocation ЗАМОК_НОЛЬ = т("lock_wall_0");
    private static final ResourceLocation[] УГОЛКИ = new ResourceLocation[]{т("corner_tl"), т("corner_tr"), т("corner_bl"), т("corner_br")};
    private static final ResourceLocation ЗАМОК = ResourceLocation.withDefaultNamespace("container/cartography_table/locked");
    private static final ResourceLocation ТЕНЬ_КРУЖКА = McFriend.id("skills/branch_shadow");
    private static final ResourceLocation ОПЫТ_ФОН = ResourceLocation.withDefaultNamespace("hud/experience_bar_background");
    private static final ResourceLocation ОПЫТ = ResourceLocation.withDefaultNamespace("hud/experience_bar_progress");
    static final List<FightScreen.Узел> УЗЛЫ = List.of(
        меч(
            "м1",
            1,
            "wooden_sword",
            List.of(),
            "Деревянный меч",
            "Боря уже взрослый кот! Пора бы ему научиться пользоваться мечом! Пока игрушечным, но и им можно неплохо так отпинать врага!",
            "Боря научится пользоваться деревянным мечом."
        ),
        меч(
            "м2",
            2,
            "stone_sword",
            List.of(),
            "Каменный меч",
            "Деревянный был для тренировки. Каменный тяжелее и бьёт больнее. Пора драться по-взрослому!",
            "Боря научится пользоваться каменным мечом."
        ),
        меч(
            "м3",
            3,
            "iron_sword",
            List.of(new FightScreen.Веер("golden_sword", -32.0F)),
            "Железный и золотой меч",
            "Настоящее оружие! Железный надёжный, золотой красивый, но быстро ломается. Боря возьмёт тот, что найдётся.",
            "Боря научится пользоваться железным и золотым мечом."
        ),
        меч(
            "м4",
            4,
            "diamond_sword",
            List.of(),
            "Алмазный меч",
            "Острый, прочный и очень дорогой! Боря будет начищать его каждый вечер, чтобы блестел.",
            "Боря научится пользоваться алмазным мечом."
        ),
        меч(
            "м5",
            5,
            "netherite_sword",
            List.of(),
            "Незеритовый меч",
            "Самый крепкий меч на свете, его не берёт даже лава! Сам Боря такой никогда не скрафтит. Только если ты подаришь.",
            "Боря научится пользоваться незеритовым мечом."
        ),
        броня(
            "б1",
            1,
            "leather_chestplate",
            List.of(new FightScreen.Веер("chainmail_chestplate", 30.0F)),
            "Кожаная и кольчужная броня",
            "Первая броня Бори! Кожаная мягкая и тёплая, кольчужная звенит при каждом шаге. Уже не так страшно!",
            "Боря научится носить кожаную и кольчужную броню."
        ),
        броня(
            "б2",
            2,
            "iron_chestplate",
            List.of(new FightScreen.Веер("golden_chestplate", 30.0F)),
            "Железная и золотая броня",
            "Броня как у настоящего воина! Золотая, правда, больше для красоты.",
            "Боря научится носить железную и золотую броню."
        ),
        броня(
            "б3",
            3,
            "diamond_chestplate",
            List.of(),
            "Алмазная броня",
            "Крепкая и красивая! Мобам теперь придётся очень постараться, чтобы Боре было больно.",
            "Боря научится носить алмазную броню."
        ),
        броня(
            "б4",
            4,
            "netherite_chestplate",
            List.of(),
            "Незеритовая броня",
            "Самая прочная броня на свете! Сам Боря такую никогда не скрафтит. Только если ты подаришь.",
            "Боря научится носить незеритовую броню."
        ),
        new FightScreen.Узел(
            "лук",
            2,
            2,
            "bow",
            false,
            -1,
            -1,
            0.0F,
            13.0F,
            List.of(),
            32,
            null,
            "Лук",
            "Врага можно бить издалека и не подходить близко! Для Бори это просто мечта.",
            "Боря научится стрелять из лука."
        ),
        new FightScreen.Узел(
            "скелеты",
            2,
            3,
            "skeleton",
            true,
            0,
            0,
            0.0F,
            13.0F,
            List.of(),
            32,
            null,
            "Скелеты",
            "Скелеты целятся всю ночь, а попасть не могут. Боре их даже немного жалко.",
            "Боря научится уворачиваться от стрел."
        ),
        new FightScreen.Узел(
            "крипер",
            2,
            4,
            "creeper",
            true,
            0,
            0,
            0.0F,
            13.0F,
            List.of(),
            32,
            null,
            "Крипер",
            "Крипера Боря всё ещё боится. Зато придумал свою собственную технику, как победить его и не взорваться! Ну, или подсмотрел у кое-кого.",
            "Боря научится побеждать криперов."
        ),
        new FightScreen.Узел(
            "размах",
            3,
            2,
            "sword_sweep",
            false,
            0,
            0,
            -11.0F,
            13.0F,
            List.of(),
            32,
            "м1",
            "Размашистый удар",
            "Зачем бить по одному, если можно всех сразу? Зомби, которые пришли толпой, сильно пожалеют!",
            "Боря научится бить с размаху, задевая всех мобов рядом."
        ),
        new FightScreen.Узел(
            "щит",
            3,
            3,
            "shield",
            false,
            0,
            0,
            0.0F,
            13.0F,
            List.of(),
            32,
            null,
            "Щит",
            "Стрелы и удары зомби теперь достаются щиту! А Боря за ним цел и невредим.",
            "Боря научится закрываться щитом."
        ),
        new FightScreen.Узел(
            "прыжок",
            3,
            4,
            "sword_jump",
            false,
            0,
            0,
            0.0F,
            13.0F,
            List.of(),
            48,
            null,
            "Удар в прыжке",
            "Секретная техника Бори! Подпрыгнуть, замахнуться и ударить сверху. Только никому не рассказывай!",
            "Боря научится бить в прыжке. Такой удар сильнее обычного."
        )
    );
    private static final Set<Integer> БЕЗ_СВЯЗЕЙ = Set.of(2, 3);
    private final Set<Integer> показСтенки = new HashSet<>();
    private final Set<String> показУзлы = new HashSet<>();
    private static final double ФОН_МС = 300.0;
    private static final double УГОЛКИ_МС = 320.0;
    private static final double ПЕРЕЛЁТ = 1.4;
    private static final double ТАБЛ_С = 250.0;
    private static final double ТАБЛ_МС = 420.0;
    private static final double СТУП_С = 330.0;
    private static final double СТУП_МЕЖДУ = 70.0;
    private static final double СТУП_МС = 180.0;
    private static final double КРУЖКИ_С = 420.0;
    private static final double КРУЖКИ_МЕЖДУ = 80.0;
    private static final double РЯДЫ_МЕЖДУ = 30.0;
    private static final double КРУЖКИ_МС = 600.0;
    private static final double УПРУГОСТЬ = 1.25;
    private static final double ПЕРИОД = 0.8;
    private static final double ГРОМ_УГОЛКИ = 0.25;
    private static final double ГРОМ_ТАБЛ = 0.25;
    private static final double ГРОМ_КРУЖКИ = 0.1;
    private static final double ГРОМ_ЗАМОК = 0.25;
    private static final double ТРЯСКА_МС = 450.0;
    private static final double ТРЯСКА_СИЛА = 1.5;
    private static final double ЛОМКА_МС = 900.0;
    private static final double ПОДЪЁМ_МС = 900.0;
    private static final double ЦЕПЬ_РАЗГОН = 0.45;
    private static final double ЦЕПЬ_УПРУГОСТЬ = 1.0;
    private static final double ЦЕПЬ_ПЕРИОД = 0.45;
    private static final double СВЕТЛЕЕТ_МС = 400.0;
    private static final double ПОДЪЁМ_С = 530.0;
    private static final double СВЕТ_С = 750.0;
    private static final double УЗЛЫ_С = 1150.0;
    private static final double ТРЯСКА_УЗЛА = 250.0;
    private static final double МЕЖДУ_ЗАМКАМИ = 300.0;
    private static final double МЕЖДУ_ВЗЯТЫМ = 150.0;
    private static final double ТЯЖЕСТЬ = 900.0;
    private static final double[] ТЕМНЕЕ = new double[]{0.0, 0.45, 0.65, 0.8, 0.9};
    private static final double ВСПЫШКА_МС = 760.0;
    private static final String[] ЗАМОК_КЛЕТКИ = new String[]{".###.", "#####", "##.##", "#####", "#####", "#####", "#####"};
    private static final List<List<FightScreen.Осколок>> ОСКОЛКИ_СТЕНОК = new ArrayList<>();
    private static final List<List<FightScreen.Осколок>> ОСКОЛКИ_УЗЛА = new ArrayList<>();
    private final SkillsScreen родитель;
    private static final long НАЧАТЬ = Long.MIN_VALUE;
    private long откр = Long.MIN_VALUE;
    private final Set<String> былоОткр = new HashSet<>();
    private boolean назад;
    private FightScreen.Отпир отпир;
    private FightScreen.Взятие взятие;
    static final double ДОЛЯ_Ш = 0.6;
    static final double ДОЛЯ_В = 0.75;
    private float k = 1.0F;
    private float x0;
    private float y0;
    private double п = 1.0;
    private double мышьX = -1.0;
    private double мышьY = -1.0;
    private static final int ВЫЕЗД = 160;
    private static final int ВОЗВРАТ = 120;
    private static final int ПОДСКАЗКА_МС = 160;
    private final Map<String, FightScreen.Ход> ход = new HashMap<>();
    private FightScreen.Узел под;
    private long подсказкаС = -1L;
    private TextureTarget резкий;
    private static final double ВНУТРЬ = 0.015625;
    private final Deque<int[]> ножницы = new ArrayDeque<>();
    private static List<FightScreen.Связь> связиВсе;
    private static final double РОСТ_ЗНАЧКА = 0.12;
    static final String ПАСХАЛКА = "твое";
    static final String ПАСХАЛКА2 = ". Нагибайся";
    static final double ПАСХАЛКА_С = 6000.0;
    static final double ПАСХАЛКА_ШИРЕ = 300.0;
    static final double ПАСХАЛКА_МС = 2500.0;
    static final double ПАСХАЛКА2_С = 5000.0;
    static final double ПАСХАЛКА_НАЧАЛО2 = 7800.0;
    static final int КАРТИНКА_В = 12;
    static final int КАРТИНКА_Ш;
    private static final int ПЕРЕНОС = 190;

    private static ResourceLocation т(String имя) {
        return КАРТИНКИ.computeIfAbsent(имя, и -> McFriend.id("textures/gui/skills/fight/" + и + ".png"));
    }

    private static FightScreen.Узел меч(String id, int ст, String значок, List<FightScreen.Веер> веер, String имя, String шутка, String даёт) {
        return new FightScreen.Узел(id, 0, ст, значок, false, 0, 0, -11.0F, 13.0F, веер, 32, null, имя, шутка, даёт);
    }

    private static FightScreen.Узел броня(String id, int ст, String значок, List<FightScreen.Веер> веер, String имя, String шутка, String даёт) {
        return new FightScreen.Узел(id, 1, ст, значок, false, 0, 0, 0.0F, 13.0F, веер, 32, null, имя, шутка, даёт);
    }

    private static FightScreen.Узел узел(String id) {
        for (FightScreen.Узел n : УЗЛЫ) {
            if (n.id().equals(id)) {
                return n;
            }
        }

        return null;
    }

    private static FightScreen.Узел предыдущий(FightScreen.Узел n) {
        if (n.нужен() != null) {
            return узел(n.нужен());
        }

        if (БЕЗ_СВЯЗЕЙ.contains(n.ряд())) {
            return null;
        }

        for (FightScreen.Узел m : УЗЛЫ) {
            if (m.ряд() == n.ряд() && m.ст() == n.ст() - 1) {
                return m;
            }
        }

        return null;
    }

    private static boolean толькоСтенка(FightScreen.Узел n) {
        FightScreen.Узел п = предыдущий(n);
        return п == null || FightProgress.взят(п.id());
    }

    private static int взятоДо(int ст) {
        int k = 0;

        for (FightScreen.Узел n : УЗЛЫ) {
            if (n.ст() <= ст && FightProgress.взят(n.id())) {
                k++;
            }
        }

        return k;
    }

    private static int осталось(int после) {
        return Math.max(0, FightProgress.НУЖНО[после - 1] - взятоДо(после));
    }

    private static boolean стенкаОткрыта(int после) {
        return осталось(после) == 0;
    }

    private static boolean доступен(FightScreen.Узел n) {
        if (FightProgress.взят(n.id())) {
            return false;
        }

        for (int с = 1; с < n.ст(); с++) {
            if (!стенкаОткрыта(с)) {
                return false;
            }
        }

        return толькоСтенка(n);
    }

    private boolean закрыта(int после) {
        return !this.показСтенки.contains(после);
    }

    private boolean заСтенкой(int ст) {
        for (int с = 1; с < ст; с++) {
            if (this.закрыта(с)) {
                return true;
            }
        }

        return false;
    }

    private FightScreen.Вид вид(FightScreen.Узел n) {
        if (this.взятие != null && this.взятие.n == n && !this.взятие.вспыхнул) {
            return FightScreen.Вид.МОЖНО;
        } else if (FightProgress.взят(n.id())) {
            return FightScreen.Вид.ЕСТЬ;
        } else {
            return this.показУзлы.contains(n.id()) ? FightScreen.Вид.МОЖНО : FightScreen.Вид.НЕТ;
        }
    }

    private boolean открыт(FightScreen.Узел n) {
        return this.вид(n) != FightScreen.Вид.НЕТ;
    }

    private void запомнитьПоказ() {
        FightProgress.показать(new ArrayList<>(this.показСтенки), new ArrayList<>(this.показУзлы));
    }

    static double зажать(double x, double a, double b) {
        return Math.max(a, Math.min(b, x));
    }

    private static double сПерелётом(double t, double c1) {
        double c3 = c1 + 1.0;
        return 1.0 + c3 * Math.pow(t - 1.0, 3.0) + c1 * Math.pow(t - 1.0, 2.0);
    }

    private static double сПерелётом(double t) {
        return сПерелётом(t, 1.70158);
    }

    private static double плавно(double t) {
        return t * t * (3.0 - 2.0 * t);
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

    static double качание(double τ, double a, double k, double ω) {
        return a * Math.exp(-k * τ) * (Math.cos(ω * τ) + k / ω * Math.sin(ω * τ));
    }

    private static double ход(double t, double t0, double t1) {
        double p = зажать((t - t0) / Math.max(1.0, t1 - t0), 0.0, 1.0);
        return p >= 1.0 ? 1.0 : сПерелётом(p, 1.4);
    }

    private static double[] размерОкна(double t) {
        double ex = ход(t, 0.0, 192.0);
        double ey = ход(t, 128.0, 320.0);
        return new double[]{14.0 + 171.0 * ex, 14.0 + 108.0 * ey};
    }

    private static double началоКружка(int ст, int ряд) {
        return 420.0 + (ст - 1) * 80.0 + ряд * 30.0;
    }

    private static double конецОткрытия() {
        double t = Math.max(Math.max(300.0, 320.0), Math.max(670.0, 790.0));
        t = Math.max(t, 530.0);

        for (FightScreen.Узел n : УЗЛЫ) {
            t = Math.max(t, началоКружка(n.ст(), n.ряд()) + 600.0);
        }

        return t;
    }

    private static double цепьХод(double p) {
        if (p <= 0.0) {
            return 0.0;
        } else if (p >= 1.0) {
            return 1.0;
        } else {
            double a = зажать(0.45, 0.05, 0.95);
            if (p < a) {
                double q = p / a;
                return q * q;
            } else {
                double τ = (p - a) / (1.0 - a);
                double ω = (Math.PI * 2) / Math.max(0.05, 0.45);
                double v0 = 2.0 * (1.0 - a) / a;
                return 1.0 + 1.0 * v0 / ω * Math.exp(-5.0 * τ) * Math.sin(ω * τ);
            }
        }
    }

    private static List<FightScreen.Осколок> осколки(int кус, long зерно) {
        FightScreen.Случай с = new FightScreen.Случай(зерно);
        List<FightScreen.Осколок> out = new ArrayList<>();
        double Ш = 5 * кус;
        double В = 7 * кус;

        for (int j = 0; j < ЗАМОК_КЛЕТКИ.length; j++) {
            for (int i = 0; i < 5; i++) {
                if (ЗАМОК_КЛЕТКИ[j].charAt(i) == '#') {
                    double xx = i * кус;
                    double y = j * кус;
                    double dx = xx + кус / 2.0 - Ш / 2.0;
                    double dy = y + кус / 2.0 - В / 2.0;
                    double дл = Math.hypot(dx, dy);
                    if (дл == 0.0) {
                        дл = 1.0;
                    }

                    double ск = (кус == 4 ? 45 : 35) + 50.0 * с.next();
                    out.add(
                        new FightScreen.Осколок(
                            i * кус, j * кус, xx - Ш / 2.0, y - В / 2.0, dx / дл * ск + (с.next() - 0.5) * 30.0, dy / дл * ск * 0.5 - 90.0 - 60.0 * с.next()
                        )
                    );
                }
            }
        }

        return out;
    }

    private static List<FightScreen.Искра> искры(FightScreen.Узел n) {
        double h = 7.0;

        for (char c : n.id().toCharArray()) {
            h = (h * 31.0 + c) % 2.147483647E9;
        }

        FightScreen.Случай с = new FightScreen.Случай(h);
        int[] ЦВ = new int[]{-1, -7859, -3168};
        List<FightScreen.Искра> out = new ArrayList<>();

        for (int i = 0; i < 12; i++) {
            double у = (-200.0 + 220.0 * (i + с.next()) / 12.0) * Math.PI / 180.0;
            double ск = 55.0 + 50.0 * с.next();
            out.add(
                new FightScreen.Искра(
                    13.0 * Math.cos(у),
                    13.0 * Math.sin(у),
                    Math.cos(у) * ск,
                    Math.sin(у) * ск - 50.0 - 60.0 * с.next(),
                    520.0 + 240.0 * с.next(),
                    с.next() < 0.7 ? 2 : 1,
                    ЦВ[i % 3]
                )
            );
        }

        return out;
    }

    public FightScreen(SkillsScreen родитель) {
        super(Component.literal("Бой"));
        this.родитель = родитель;
        List<Integer> с = FightProgress.показСтенки();
        List<String> у = FightProgress.показУзлы();
        if (с != null && у != null) {
            this.показСтенки.addAll(с);
            this.показУзлы.addAll(у);
        } else {
            for (int i = 1; i <= 4; i++) {
                if (стенкаОткрыта(i)) {
                    this.показСтенки.add(i);
                }
            }

            for (FightScreen.Узел n : УЗЛЫ) {
                if (доступен(n)) {
                    this.показУзлы.add(n.id());
                }
            }

            this.запомнитьПоказ();
        }
    }

    @Override
    public void resize(Minecraft mc, int w, int h) {
        this.родитель.resize(mc, w, h);
        super.resize(mc, w, h);
    }

    @Override
    public void onClose() {
        this.назад = true;
        this.minecraft.setScreen(this.родитель);
    }

    @Override
    public void removed() {
        this.засчитатьВсё();
        if (this.резкий != null) {
            this.резкий.destroyBuffers();
            this.резкий = null;
        }

        if (!this.назад) {
            this.родитель.отпустить();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void засчитатьВсё() {
        for (int i = 1; i <= 4; i++) {
            if (стенкаОткрыта(i)) {
                this.показСтенки.add(i);
            }
        }

        for (FightScreen.Узел n : УЗЛЫ) {
            if (доступен(n) || FightProgress.взят(n.id())) {
                this.показУзлы.add(n.id());
            }
        }

        this.отпир = null;
        this.запомнитьПоказ();
    }

    static int пикселейНаТочку(Window окно, int ш, int в) {
        return (int)Math.max(1.0, Math.floor(Math.min(0.6 * окно.getWidth() / ш, 0.75 * окно.getHeight() / в)));
    }

    private void раскладка() {
        Window окно = this.minecraft.getWindow();
        int p = пикселейНаТочку(окно, 370, 244);
        double gs = окно.getGuiScale();
        this.k = (float)(p / gs);
        this.x0 = (float)(Math.floor((окно.getWidth() - 370 * p) / 2.0) / gs);
        this.y0 = (float)(Math.floor((окно.getHeight() - 244 * p) / 2.0 + 3 * p) / gs);
        this.п = p;
    }

    private double пкс(double v) {
        return Math.round(v * this.п) / this.п;
    }

    private FightScreen.Ход ход(FightScreen.Узел n) {
        return this.ход.computeIfAbsent(n.id(), id -> new FightScreen.Ход());
    }

    private static int рост(double v) {
        return v > 0.66 ? 2 : (v > 0.2 ? 1 : 0);
    }

    private void навести(FightScreen.Узел над, long now) {
        for (FightScreen.Узел n : УЗЛЫ) {
            FightScreen.Ход х = this.ход(n);
            int цель = n == над ? 1 : 0;
            if (х.цель != цель) {
                х.цель = цель;
                х.от = х.v;
                х.t0 = now;
                х.идёт = true;
            }
        }
    }

    private void шаг(long now) {
        for (FightScreen.Ход х : this.ход.values()) {
            if (х.идёт) {
                double t = Math.min(1.0, (double)(now - х.t0) / (х.цель == 1 ? 160 : 120));
                х.v = х.цель == 1 ? х.от + (1.0 - х.от) * сПерелётом(t) : х.от * (1.0 - плавно(t));
                х.идёт = t < 1.0;
            }
        }
    }

    private FightScreen.Узел найти() {
        if (this.откр == -1L && this.отпир == null) {
            if (this.под != null && Math.hypot(this.мышьX + 0.5 - this.под.cx(), this.мышьY + 0.5 - this.под.cy()) <= 19.0) {
                return this.под;
            }

            for (FightScreen.Узел n : УЗЛЫ) {
                if (Math.hypot(this.мышьX + 0.5 - n.cx(), this.мышьY + 0.5 - n.cy()) <= 16.0) {
                    return n;
                }
            }

            return null;
        } else {
            return null;
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int кнопка) {
        if (кнопка == 0) {
            this.раскладка();
            this.мышьX = Math.floor((mouseX - this.x0) / this.k);
            this.мышьY = Math.floor((mouseY - this.y0) / this.k);
            FightScreen.Узел n = this.найти();
            if (n != null) {
                this.взять(n);
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, кнопка);
    }

    private void взять(FightScreen.Узел n) {
        if (this.откр == -1L && this.отпир == null && this.взятие == null && this.вид(n) == FightScreen.Вид.МОЖНО) {
            if (!FightProgress.взять(n.id())) {
                з(SoundEvents.NOTE_BLOCK_BASS.value(), 0.35, 0.7);
            } else {
                this.взятие = new FightScreen.Взятие(n, Util.getMillis());
            }
        }
    }

    private void следующее() {
        if (this.откр == -1L && this.отпир == null) {
            int с = 0;

            for (int i = 1; i <= 4; i++) {
                if (this.закрыта(i) && стенкаОткрыта(i)) {
                    с = i;
                    break;
                }
            }

            List<FightScreen.Узел> кто = new ArrayList<>();

            for (FightScreen.Узел n : УЗЛЫ) {
                if (!this.показУзлы.contains(n.id()) && доступен(n) && (с > 0 ? n.ст() == с + 1 : !this.заСтенкой(n.ст()))) {
                    кто.add(n);
                }
            }

            if (с > 0) {
                кто.sort(Comparator.comparingInt(FightScreen.Узел::ряд));
            } else {
                if (кто.isEmpty()) {
                    return;
                }

                кто.sort(Comparator.comparingInt(FightScreen.Узел::ст).thenComparingInt(FightScreen.Узел::ряд));
            }

            List<FightScreen.Ломается> ломаются = new ArrayList<>();

            for (int j = 0; j < кто.size(); j++) {
                ломаются.add(new FightScreen.Ломается(кто.get(j), (с > 0 ? 1150.0 : 150.0) + j * 300.0));
            }

            this.под = null;
            this.навести(null, Util.getMillis());
            this.отпир = new FightScreen.Отпир(с, ломаются);
        }
    }

    private double конецОтпирания() {
        double t = this.отпир.с > 0 ? Math.max(1350.0, Math.max(1430.0, 1150.0)) : 0.0;

        for (FightScreen.Ломается л : this.отпир.ломаются) {
            t = Math.max(t, л.t() + 250.0 + 900.0);
        }

        return t;
    }

    private void отперто() {
        FightScreen.Отпир о = this.отпир;
        this.отпир = null;
        if (о.с > 0 && стенкаОткрыта(о.с)) {
            this.показСтенки.add(о.с);
        }

        for (FightScreen.Ломается л : о.ломаются) {
            if (доступен(л.n()) || FightProgress.взят(л.n().id())) {
                this.показУзлы.add(л.n().id());
            }
        }

        this.запомнитьПоказ();
        this.следующее();
    }

    private static void раз(Set<String> было, String ключ, double когда, double t, Runnable что) {
        if (t >= когда && было.add(ключ)) {
            что.run();
        }
    }

    private static void з(SoundEvent з, double громкость, double высота) {
        SkillSounds.звук(з, громкость, высота);
    }

    private static double разброс(double k) {
        return 1.0 + SkillSounds.разброс() * k;
    }

    private void звукЗахода() {
        з(SoundEvents.NOTE_BLOCK_HAT.value(), 0.15, 1.6 * разброс(0.05));
    }

    private void звукиОткрытия(double t) {
        раз(this.былоОткр, "уголки", 0.0, t, () -> з(SoundEvents.VAULT_OPEN_SHUTTER, 0.25, 1.0));
        раз(this.былоОткр, "табличка", 250.0, t, () -> з(SoundEvents.ITEM_PICKUP, 0.15, 0.8));

        for (int i = 0; i < 5; i++) {
            int ii = i;
            раз(this.былоОткр, "кружки" + i, 420.0 + i * 80.0, t, () -> з(SoundEvents.ITEM_PICKUP, 0.05, 1.0 + 0.1 * ii));
        }
    }

    private void звукиОтпирания(double тз) {
        FightScreen.Отпир о = this.отпир;
        if (о.с > 0) {
            раз(о.было, "тряска", 0.0, тз, () -> з(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.25, разброс(0.05)));
            раз(о.было, "поломка", 450.0, тз, () -> з(SoundEvents.ITEM_BREAK, 0.25, 0.9));
            раз(о.было, "цепь", 530.0, тз, () -> з(SoundEvents.VAULT_OPEN_SHUTTER, 0.25, 1.0));
        }

        for (int j = 0; j < о.ломаются.size(); j++) {
            FightScreen.Ломается л = о.ломаются.get(j);
            int jj = j;
            раз(о.было, "узел-тряска" + j, л.t(), тз, () -> з(SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.125, 1.25));
            раз(о.было, "узел-ломка" + j, л.t() + 250.0, тз, () -> з(SoundEvents.ITEM_BREAK, 0.15, 1.15 + 0.1 * jj));
        }
    }

    private void звукиВзятия(double т) {
        FightScreen.Взятие в = this.взятие;
        раз(в.было, "взял", 0.0, т, () -> з(SoundEvents.SMITHING_TABLE_USE, 0.4, разброс(0.05)));
        раз(в.было, "очко", 30.0, т, () -> з(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.22, 1.1));
    }

    private void часы(long now) {
        if (this.откр == Long.MIN_VALUE) {
            this.откр = now;
        }

        if (this.откр != -1L) {
            double t = now - this.откр;
            this.звукиОткрытия(t);
            if (t >= конецОткрытия()) {
                this.откр = -1L;
                this.следующее();
            }
        } else if (this.взятие != null) {
            double т = now - this.взятие.t0;
            this.звукиВзятия(т);
            this.взятие.вспыхнул = true;
            if (т >= 760.0) {
                this.взятие = null;
                this.следующее();
            }
        } else if (this.отпир != null) {
            if (this.отпир.t0 < 0L) {
                this.отпир.t0 = now;
            }

            double тз = now - this.отпир.t0;
            this.звукиОтпирания(тз);
            if (тз >= this.конецОтпирания()) {
                this.отперто();
            }
        }

        FightScreen.Узел н = this.найти();
        if (н != this.под) {
            this.под = н;
            this.навести(н, now);
            if (н != null) {
                this.звукЗахода();
                this.подсказкаС = now;
            }
        }

        this.шаг(now);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        this.раскладка();
        this.мышьX = Math.floor((mouseX - this.x0) / this.k);
        this.мышьY = Math.floor((mouseY - this.y0) / this.k);
        this.часы(now);
        double t = this.откр == -1L ? Double.POSITIVE_INFINITY : now - this.откр;
        double тз = this.отпир != null && this.отпир.t0 >= 0L ? now - this.отпир.t0 : -1.0;
        double аф = Double.isInfinite(t) ? 1.0 : плавно(зажать(t / 300.0, 0.0, 1.0));
        this.фон(g, partialTick, аф);
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(this.x0, this.y0, 0.0F);
        pose.scale(this.k, this.k, 1.0F);
        this.сцена(g, t, тз, now);
        if (Double.isInfinite(t) && this.отпир == null && this.под != null) {
            this.подсказка(g, this.под, now, (this.width - this.x0) / this.k);
        }

        pose.popPose();
        сброситьЦвет();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private void фон(GuiGraphics g, float partialTick, double аф) {
        this.родитель.render(g, -10000, -10000, partialTick);
        g.flush();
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
        } else if (this.резкий != null) {
            this.резкий.destroyBuffers();
            this.резкий = null;
        }

        this.minecraft.gameRenderer.processBlurEffect(partialTick);
        мир.bindWrite(false);
        картинка(g, ЗАТЕМНЕНИЕ, 0.0, 0.0, this.width, this.height, 0, 0, 512, 288, 512, 288);
        if (таять) {
            смешать();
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

    private static void смешать() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private static void кусок(
        GuiGraphics g, ResourceLocation tex, double x0, double y0, double x1, double y1, double u0, double v0, double u1, double v1, int tw, int th
    ) {
        if (!(x1 <= x0) && !(y1 <= y0)) {
            смешать();
            RenderSystem.setShaderTexture(0, tex);
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
            Matrix4f м = g.pose().last().pose();
            float a0 = (float)(u0 / tw);
            float a1 = (float)(u1 / tw);
            float b0 = (float)(v0 / th);
            float b1 = (float)(v1 / th);
            BufferBuilder bb = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            bb.addVertex(м, (float)x0, (float)y0, 0.0F).setUv(a0, b0);
            bb.addVertex(м, (float)x0, (float)y1, 0.0F).setUv(a0, b1);
            bb.addVertex(м, (float)x1, (float)y1, 0.0F).setUv(a1, b1);
            bb.addVertex(м, (float)x1, (float)y0, 0.0F).setUv(a1, b0);
            BufferUploader.drawWithShader(bb.buildOrThrow());
        }
    }

    static void картинка(GuiGraphics g, ResourceLocation tex, double x, double y, double w, double h, int u, int v, int uw, int vh, int tw, int th) {
        кусок(g, tex, x, y, x + w, y + h, u, v, u + uw, v + vh, tw, th);
    }

    private static void спрайт(GuiGraphics g, ResourceLocation s, int x, int y, int w, int h) {
        GuiSpriteManager атлас = Minecraft.getInstance().getGuiSprites();
        TextureAtlasSprite sp = атлас.getSprite(s);
        if (!(атлас.getSpriteScaling(sp) instanceof Stretch)) {
            смешать();
            g.blitSprite(s, x, y, w, h);
        } else {
            double du = (sp.getU1() - sp.getU0()) / sp.contents().width() * 0.015625;
            double dv = (sp.getV1() - sp.getV0()) / sp.contents().height() * 0.015625;
            кусок(g, sp.atlasLocation(), x, y, x + w, y + h, sp.getU0() + du, sp.getV0() + dv, sp.getU1() - du, sp.getV1() - dv, 1, 1);
        }
    }

    private static void спрайтСлева(GuiGraphics g, ResourceLocation s, int x, int y, int w, int h, int часть) {
        TextureAtlasSprite sp = Minecraft.getInstance().getGuiSprites().getSprite(s);
        double du = (sp.getU1() - sp.getU0()) / sp.contents().width() * 0.015625;
        double dv = (sp.getV1() - sp.getV0()) / sp.contents().height() * 0.015625;
        double u1 = часть >= w ? sp.getU1() - du : sp.getU0() + (sp.getU1() - sp.getU0()) * часть / w;
        кусок(g, sp.atlasLocation(), x, y, x + Math.min(часть, w), y + h, sp.getU0() + du, sp.getV0() + dv, u1, sp.getV1() - dv, 1, 1);
    }

    private static void заливка(GuiGraphics g, double x0, double y0, double x1, double y1, int argb) {
        if (!(x1 <= x0) && !(y1 <= y0)) {
            PoseStack pose = g.pose();
            pose.pushPose();
            pose.translate(x0, y0, 0.0);
            pose.scale((float)(x1 - x0), (float)(y1 - y0), 1.0F);
            g.fill(0, 0, 1, 1, argb);
            pose.popPose();
        }
    }

    static int сАльфой(int argb, double a) {
        int aa = (int)Math.round((argb >>> 24 & 0xFF) * зажать(a, 0.0, 1.0));
        return aa << 24 | argb & 16777215;
    }

    private static void цвет(double r, double gg, double b, double a) {
        RenderSystem.setShaderColor((float)r, (float)gg, (float)b, (float)a);
    }

    private static void сброситьЦвет() {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void ножницы(GuiGraphics g, double x0, double y0, double x1, double y1) {
        g.flush();
        Matrix4f м = g.pose().last().pose();
        Vector3f a = м.transformPosition((float)x0, (float)y0, 0.0F, new Vector3f());
        Vector3f b = м.transformPosition((float)x1, (float)y1, 0.0F, new Vector3f());
        double s = this.minecraft.getWindow().getGuiScale();
        int[] r = new int[]{
            (int)Math.round(Math.min(a.x, b.x) * s),
            (int)Math.round(Math.min(a.y, b.y) * s),
            (int)Math.round(Math.max(a.x, b.x) * s),
            (int)Math.round(Math.max(a.y, b.y) * s)
        };
        int[] над = this.ножницы.peek();
        if (над != null) {
            r = new int[]{Math.max(r[0], над[0]), Math.max(r[1], над[1]), Math.min(r[2], над[2]), Math.min(r[3], над[3])};
        }

        this.ножницы.push(r);
        this.ножницы(r);
    }

    private void безНожниц(GuiGraphics g) {
        g.flush();
        this.ножницы.pop();
        int[] над = this.ножницы.peek();
        if (над == null) {
            RenderSystem.disableScissor();
        } else {
            this.ножницы(над);
        }
    }

    private void ножницы(int[] r) {
        int H = this.minecraft.getWindow().getHeight();
        RenderSystem.enableScissor(r[0], H - r[3], Math.max(0, r[2] - r[0]), Math.max(0, r[3] - r[1]));
    }

    private void текст(GuiGraphics g, String s, double x, double y, int argb, boolean тень) {
        if (argb >>> 24 >= 4) {
            PoseStack pose = g.pose();
            pose.pushPose();
            pose.translate(x, y, 0.0);
            g.drawString(this.font, s, 0, 0, argb, тень);
            pose.popPose();
        }
    }

    private void обвести(GuiGraphics g, String s, double x, double y, int argb, double a) {
        int чёрный = сАльфой(-16777216, a);
        this.текст(g, s, x + 1.0, y, чёрный, false);
        this.текст(g, s, x - 1.0, y, чёрный, false);
        this.текст(g, s, x, y + 1.0, чёрный, false);
        this.текст(g, s, x, y - 1.0, чёрный, false);
        this.текст(g, s, x, y, сАльфой(argb, a), false);
    }

    private void сцена(GuiGraphics g, double t, double тз, long now) {
        boolean открыто = Double.isInfinite(t);
        double[] пол = открыто ? new double[]{185.0, 122.0} : размерОкна(t);
        double X = 185.0 - пол[0];
        double Y = 122.0 - пол[1];
        double w = 2.0 * пол[0];
        double h = 2.0 * пол[1];
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(185.0F, 122.0F, 0.0F);
        pose.scale((float)(пол[0] / 185.0), (float)(пол[1] / 122.0), 1.0F);
        картинка(g, ТЕНЬ_ОКНА, -205.0, -142.0, 410.0, 284.0, 0, 0, 820, 568, 820, 568);
        pose.popPose();
        double вx = X + 9.0;
        double вy = Y + 9.0;
        double вw = w - 18.0;
        double вh = h - 18.0;
        if (вw > 0.0 && вh > 0.0) {
            заливка(g, this.пкс(вx), this.пкс(вy), this.пкс(вx + вw), this.пкс(вy + вh), -15856624);
            this.ножницы(g, вx, вy, вx + вw, вy + вh);
            картинка(g, ШАПКА, -119.0, this.пкс(вy), 608.0, 40.0, 0, 0, 608, 40, 608, 40);

            for (int i = 0; i < 5; i++) {
                double а = плавно(зажать((t - 330.0 - i * 70.0) / 180.0, 0.0, 1.0));
                if (!(а <= 0.0)) {
                    int xa = i == 0 ? 0 : 1 + i * 70;
                    int xb = i == 4 ? 352 : 1 + (i + 1) * 70;
                    цвет(1.0, 1.0, 1.0, а);
                    картинка(g, СТУПЕНИ, 9 + xa, 49.0, xb - xa, 186.0, xa * 4, 0, (xb - xa) * 4, 744, 1408, 744);
                    сброситьЦвет();
                }
            }

            this.безНожниц(g);
        }

        if (w == 370.0 && h == 244.0) {
            картинка(g, РАМКА, this.пкс(X - 2.0), this.пкс(Y - 2.0), 374.0, 248.0, 0, 0, 374, 248, 374, 248);
        } else {
            double РШ = 626.0;
            double РВ = 500.0;
            double Б = 11.0;
            double дw = Math.min(w + 2.0, РШ + 2.0);
            double дh = Math.min(h + 2.0, РВ + 2.0);
            this.полоса(g, 1.0, 2.0 + РВ / 2.0 - дh / 2.0, Б, дh, X - 1.0, 122.0 - дh / 2.0);
            this.полоса(g, 2.0 + РШ - 9.0 - 1.0, 2.0 + РВ / 2.0 - дh / 2.0, Б, дh, X + w - 9.0 - 1.0, 122.0 - дh / 2.0);
            this.полоса(g, 2.0 + РШ / 2.0 - дw / 2.0, 1.0, дw, Б, 185.0 - дw / 2.0, Y - 1.0);
            this.полоса(g, 2.0 + РШ / 2.0 - дw / 2.0, 2.0 + РВ - 9.0 - 1.0, дw, Б, 185.0 - дw / 2.0, Y + h - 9.0 - 1.0);
        }

        this.уголок(g, 0, X - 2.0, Y - 2.0);
        this.уголок(g, 1, X + w + 2.0 - 26.0, Y - 2.0);
        this.уголок(g, 2, X - 2.0, Y + h + 2.0 - 26.0);
        this.уголок(g, 3, X + w + 2.0 - 26.0, Y + h + 2.0 - 26.0);
        double ао = плавно(зажать((t - 330.0) / 200.0, 0.0, 1.0));
        if (ао > 0.0) {
            this.опыт(g, ао);
        }

        this.связи(g, t);
        List<FightScreen.Узел> видны = new ArrayList<>();
        Map<FightScreen.Узел, double[]> мера = new HashMap<>();

        for (FightScreen.Узел n : УЗЛЫ) {
            double q = открыто ? 1.0 : (t - началоКружка(n.ст(), n.ряд())) / 600.0;
            double м = q <= 0.0 ? 0.0 : (q >= 1.0 ? 1.0 : упруго(q, 1.25, 0.8));
            if (Math.abs(м - 1.0) < 0.005) {
                м = 1.0;
            }

            if (м > 0.001) {
                видны.add(n);
                мера.put(n, new double[]{м, зажать(q * 4.0, 0.0, 1.0)});
            }
        }

        FightScreen.Узел берётся = this.взятие != null && открыто ? this.взятие.n : null;

        for (FightScreen.Узел n : видны) {
            if (n != берётся) {
                double[] ма = мера.get(n);
                pose.pushPose();
                pose.translate(n.cx(), n.cy() + 2.0F, 0.0F);
                pose.scale((float)ма[0], (float)ма[0], 1.0F);
                цвет(1.0, 1.0, 1.0, ма[1]);
                спрайт(g, ТЕНЬ_КРУЖКА, -26, -26, 52, 52);
                сброситьЦвет();
                pose.popPose();
            }
        }

        for (FightScreen.Узел n : видны) {
            if (n != берётся) {
                double м = мера.get(n)[0];
                pose.pushPose();
                pose.translate(n.cx(), n.cy(), 0.0F);
                pose.scale((float)м, (float)м, 1.0F);
                спрайт(g, this.кольцо(n, открыто ? рост(this.ход(n).v) : 0, false), -24, -24, 48, 48);
                pose.popPose();
            }
        }

        List<FightScreen.Узел> поПорядку = new ArrayList<>(видны);
        поПорядку.sort(Comparator.comparingDouble(nx -> this.ход(nx).v));
        int слой = 0;

        for (FightScreen.Узел n : поПорядку) {
            pose.pushPose();
            pose.translate(0.0F, 0.0F, 30 + 30 * слой++);
            double м = мера.get(n)[0];
            if (n == берётся) {
                this.взятиеКадр(g, n, now);
            } else if (м < 1.0) {
                pose.pushPose();
                pose.translate(n.cx(), n.cy(), 0.0F);
                pose.scale((float)м, (float)м, 1.0F);
                pose.translate(-n.cx(), -n.cy(), 0.0F);
                this.значокВПокое(g, n);
                this.замок(g, n, тз);
                pose.popPose();
            } else {
                this.инструменты(g, n, открыто ? this.ход(n).v : 0.0);
                this.замок(g, n, тз);
            }

            pose.popPose();
        }

        pose.pushPose();
        pose.translate(0.0F, 0.0F, 600.0F);
        this.завеса(g, t, тз, X, Y, w, h);
        double pt = открыто ? 1.0 : (t - 250.0) / 420.0;
        if (pt > 0.0) {
            double м = pt >= 1.0 ? 1.0 : упруго(pt, 1.25, 0.8);
            if (Math.abs(м - 1.0) < 0.005) {
                м = 1.0;
            }

            double тx = 149.0;
            double тy = Y - 7.0;
            if (м == 1.0) {
                this.табличка(g, this.пкс(тx), this.пкс(тy));
            } else if (м > 0.001) {
                pose.pushPose();
                pose.translate(тx + 36.0, тy + 13.0, 0.0);
                pose.scale((float)м, (float)м, 1.0F);
                this.табличка(g, -36.0, -13.0);
                pose.popPose();
            }
        }

        if (тз >= 0.0) {
            this.осколкиЗамка(g, тз);
        }

        pose.popPose();
    }

    private void полоса(GuiGraphics g, double sx, double sy, double sw, double sh, double dx, double dy) {
        if (sw > 0.0 && sh > 0.0) {
            кусок(g, РАМКА_ШИРЕ, this.пкс(dx), this.пкс(dy), this.пкс(dx + sw), this.пкс(dy + sh), sx, sy, sx + sw, sy + sh, 630, 504);
        }
    }

    private void уголок(GuiGraphics g, int i, double x, double y) {
        картинка(g, УГОЛКИ[i], this.пкс(x), this.пкс(y), 26.0, 26.0, 0, 0, 26, 26, 26, 26);
    }

    private void табличка(GuiGraphics g, double x, double y) {
        картинка(g, ТАБЛ, x, y, 72.0, 26.0, 0, 0, 72, 26, 72, 26);
        картинка(g, ТАБЛ_ТЕНЬ, x, y, 72.0, 26.0, 0, 0, 288, 104, 288, 104);
        картинка(g, ТАБЛ_БУКВЫ, x, y, 72.0, 26.0, 0, 0, 72, 26, 72, 26);
    }

    private void опыт(GuiGraphics g, double а) {
        int ox = 185;
        int oy = 40;
        цвет(1.0, 1.0, 1.0, а);
        спрайт(g, ОПЫТ_ФОН, ox - 91, oy, 182, 5);
        int пw = (int)Math.floor(182.0F * FightProgress.доля());
        if (пw > 0) {
            спрайтСлева(g, ОПЫТ, ox - 91, oy, 182, 5, пw);
        }

        сброситьЦвет();
        String ур = String.valueOf(FightProgress.уровень());
        this.обвести(g, ур, ox - this.font.width(ур) / 2 + 1, oy - 9, -8323296, а);
        int очки = FightProgress.очки();
        if (очки > 0) {
            String тк = "Очки: " + очки;
            this.текст(g, тк, 353 - this.font.width(тк), oy - 2, сАльфой(-8323296, а), true);
        }
    }

    private static List<int[]> точкиПути(int[][] p) {
        List<int[]> out = new ArrayList<>();

        for (int k = 1; k < p.length; k++) {
            int x0 = p[k - 1][0];
            int y0 = p[k - 1][1];
            int x1 = p[k][0];
            int y1 = p[k][1];
            int dx = Integer.signum(x1 - x0);
            int dy = Integer.signum(y1 - y0);
            int n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));

            for (int i = k == 1 ? 0 : 1; i <= n; i++) {
                out.add(new int[]{x0 + dx * i, y0 + dy * i});
            }
        }

        return out;
    }

    private static List<FightScreen.Связь> связи() {
        if (связиВсе != null) {
            return связиВсе;
        }

        List<FightScreen.Связь> все = new ArrayList<>();

        for (int r = 0; r < 4; r++) {
            if (!БЕЗ_СВЯЗЕЙ.contains(r)) {
                List<FightScreen.Узел> ряд = new ArrayList<>();

                for (FightScreen.Узел n : УЗЛЫ) {
                    if (n.ряд() == r) {
                        ряд.add(n);
                    }
                }

                ряд.sort(Comparator.comparingInt(FightScreen.Узел::ст));

                for (int k = 1; k < ряд.size(); k++) {
                    FightScreen.Узел a = ряд.get(k - 1);
                    FightScreen.Узел b = ряд.get(k);
                    все.add(new FightScreen.Связь(a, b, точкиПути(new int[][]{{(int)a.cx(), (int)a.cy()}, {(int)b.cx(), (int)b.cy()}})));
                }
            }
        }

        for (FightScreen.Узел n : УЗЛЫ) {
            if (n.нужен() != null) {
                FightScreen.Узел a = узел(n.нужен());
                int ax = (int)a.cx();
                int ay = (int)a.cy();
                int bx = (int)n.cx();
                int by = (int)n.cy();
                int d = 4;
                int x = ax - 26;
                int вн = by == ay ? 1 : Integer.signum(by - ay);
                все.add(new FightScreen.Связь(a, n, точкиПути(new int[][]{{ax, ay}, {x + d, ay}, {x, ay + вн * d}, {x, by - вн * d}, {x + d, by}, {bx, by}})));
            }
        }

        связиВсе = все;
        return все;
    }

    private void связи(GuiGraphics g, double t) {
        boolean открыто = Double.isInfinite(t);
        List<FightScreen.Связь> все = связи();
        int[] сколько = new int[все.size()];

        for (int i = 0; i < все.size(); i++) {
            FightScreen.Связь с = все.get(i);
            double доля = 1.0;
            if (!открыто) {
                double t0 = началоКружка(с.a().ст(), с.a().ряд()) + 150.0;
                double t1 = началоКружка(с.b().ст(), с.b().ряд()) + 150.0;
                доля = зажать((t - t0) / Math.max(1.0, t1 - t0), 0.0, 1.0);
            }

            сколько[i] = (int)Math.ceil(с.точки().size() * доля);
        }

        g.drawManaged(() -> {
            for (int ixx = 0; ixx < все.size(); ixx++) {
                for (int j = 0; j < сколько[ixx]; j++) {
                    int[] p = все.get(ixx).точки().get(j);
                    g.fill(p[0] - 1, p[1] - 1, p[0] + 2, p[1] + 2, -956301312);
                }
            }

            for (int ix = 0; ix < все.size(); ix++) {
                FightScreen.Связь сx = все.get(ix);
                int c = this.открыт(сx.a()) && this.открыт(сx.b()) ? -1 : -8224120;

                for (int j = 0; j < сколько[ix]; j++) {
                    int[] p = сx.точки().get(j);
                    g.fill(p[0], p[1], p[0] + 1, p[1] + 1, c);
                }
            }
        });
    }

    private ResourceLocation кольцо(FightScreen.Узел n, int рост, boolean белое) {
        return McFriend.id("skills/fight/ring_" + n.ст() + "_" + рост + (белое ? "_white" : (this.вид(n) == FightScreen.Вид.ЕСТЬ ? "" : "_dark")));
    }

    private void предмет(
        GuiGraphics g,
        String имя,
        boolean объём,
        int поле,
        float рукX,
        float рукY,
        double x,
        double y,
        double мас,
        double угол,
        boolean тёмный,
        double тень,
        double a
    ) {
        if (!(a <= 0.001)) {
            PoseStack pose = g.pose();
            pose.pushPose();
            double px = рукX * мас;
            double py = рукY * мас;
            pose.translate(x + px, y + py, 0.0);
            if (угол != 0.0) {
                pose.mulPose(Axis.ZP.rotationDegrees((float)угол));
            }

            pose.translate(-поле / 2.0 * мас - px, -поле / 2.0 * мас - py, 0.0);
            String тусклый = тёмный && тень <= 0.0 ? "_dark" : "";
            ResourceLocation tex;
            int ш;
            if (объём) {
                int N = (int)Math.max(1L, Math.min(8L, Math.round(this.п * мас)));
                ш = 32 * N;
                tex = т("icon_" + имя + "_" + N + тусклый);
            } else if (тень > 0.0 && имя.equals("sword_jump")) {
                ш = 192;
                tex = т("icon_sword_jump_shadow");
            } else {
                ш = поле == 48 ? 192 : 128;
                tex = т("icon_" + имя + тусклый);
            }

            if (тень > 0.0 && имя.equals("sword_jump")) {
                цвет(1.0, 1.0, 1.0, тень / 0.6 * a);
            } else if (тень > 0.0) {
                цвет(0.0, 0.0, 0.0, тень * a);
            } else {
                цвет(1.0, 1.0, 1.0, a);
            }

            картинка(g, tex, 0.0, 0.0, поле * мас, поле * мас, 0, 0, ш, ш, ш, ш);
            сброситьЦвет();
            pose.popPose();
        }
    }

    private void значокВПокое(GuiGraphics g, FightScreen.Узел n) {
        boolean тёмный = this.вид(n) != FightScreen.Вид.ЕСТЬ;
        double x = n.cx() + n.sx();
        double y = n.cy() + n.sy();
        this.предмет(g, n.значок(), n.объём(), n.поле(), n.рукX(), n.рукY(), x, y + 2.0, 1.0, 0.0, false, 0.6, 1.0);
        this.предмет(g, n.значок(), n.объём(), n.поле(), n.рукX(), n.рукY(), x, y, 1.0, 0.0, тёмный, 0.0, 1.0);
    }

    private void инструменты(GuiGraphics g, FightScreen.Узел n, double f) {
        if (f <= 0.001) {
            this.значокВПокое(g, n);
        } else {
            FightScreen.Вид в = this.вид(n);
            boolean тёмный = в != FightScreen.Вид.ЕСТЬ;
            double свет = в == FightScreen.Вид.МОЖНО ? Math.min(1.0, Math.max(0.0, f)) : 0.0;
            double cx = n.cx() + n.sx();
            double cy = n.cy() + n.sy() - f;
            double к = 1.0 + 0.12 * f;
            double кт = 1.0 + 0.04 * f;
            double сдв = 2.0 + f;
            double ал = Math.min(1.0, Math.max(0.0, f * 4.0));
            double тень = 0.6 - 0.1 * f;
            boolean пара = n.веер().size() == 1;
            double своё = пара ? -n.веер().get(0).угол() / 2.0F : 0.0;

            for (FightScreen.Веер вр : n.веер()) {
                double угол = (пара ? вр.угол() / 2.0F : вр.угол()) * f;
                this.предмет(g, вр.значок(), false, 32, n.рукX(), n.рукY(), cx, cy + сдв, кт, угол, false, тень, ал);
            }

            this.предмет(g, n.значок(), n.объём(), n.поле(), n.рукX(), n.рукY(), cx, cy + сдв, кт, своё * f, false, тень, 1.0);

            for (FightScreen.Веер вр : n.веер()) {
                double угол = (пара ? вр.угол() / 2.0F : вр.угол()) * f;
                this.предмет(g, вр.значок(), false, 32, n.рукX(), n.рукY(), cx, cy, к, угол, тёмный, 0.0, ал);
                if (свет > 0.0) {
                    this.предмет(g, вр.значок(), false, 32, n.рукX(), n.рукY(), cx, cy, к, угол, false, 0.0, ал * свет);
                }
            }

            this.предмет(g, n.значок(), n.объём(), n.поле(), n.рукX(), n.рукY(), cx, cy, к, своё * f, тёмный, 0.0, 1.0);
            if (свет > 0.0) {
                this.предмет(g, n.значок(), n.объём(), n.поле(), n.рукX(), n.рукY(), cx, cy, к, своё * f, false, 0.0, свет);
            }
        }
    }

    private void замок(GuiGraphics g, FightScreen.Узел n, double тз) {
        if (this.вид(n) == FightScreen.Вид.НЕТ) {
            double dx = 0.0;
            double dy = 0.0;
            if (this.отпир != null && тз >= 0.0) {
                for (FightScreen.Ломается л : this.отпир.ломаются) {
                    if (л.n() == n) {
                        if (тз >= л.t() + 250.0) {
                            return;
                        }

                        if (тз >= л.t()) {
                            double τ = тз - л.t();
                            dx = 0.8 * Math.sin(τ / 40.0 * 2.0 * Math.PI);
                            dy = 0.3 * Math.sin(τ / 33.0 * 2.0 * Math.PI);
                        }
                    }
                }
            }

            PoseStack pose = g.pose();
            pose.pushPose();
            pose.translate(n.cx() - 5.0F + dx, n.cy() - 7.0F + dy, 0.0);
            цвет(0.0, 0.0, 0.0, 0.7);
            спрайт(g, ЗАМОК, 1, 1, 10, 14);
            сброситьЦвет();
            спрайт(g, ЗАМОК, 0, 0, 10, 14);
            pose.popPose();
        }
    }

    private double тусклость(int ст, double тз) {
        int k = 0;
        boolean сОтпиром = false;

        for (int с = 1; с < ст; с++) {
            if (this.закрыта(с)) {
                k++;
                if (this.отпир != null && this.отпир.с == с) {
                    сОтпиром = true;
                }
            }
        }

        if (k == 0) {
            return 0.0;
        } else if (сОтпиром && тз >= 0.0) {
            double p = плавно(зажать((тз - 750.0) / 400.0, 0.0, 1.0));
            return ТЕМНЕЕ[k] + (ТЕМНЕЕ[k - 1] - ТЕМНЕЕ[k]) * p;
        } else {
            return ТЕМНЕЕ[k];
        }
    }

    private void завеса(GuiGraphics g, double t, double тз, double X, double Y, double w, double h) {
        boolean открыто = Double.isInfinite(t);
        double x0 = 9.0;
        double y0 = 9.0;
        double x1 = 361.0;
        double y1 = 235.0;
        if (!открыто) {
            x0 = Math.max(x0, X + 9.0);
            x1 = Math.max(x0, Math.min(x1, X + w - 9.0));
            y0 = Math.max(y0, Y + 9.0);
            y1 = Math.max(y0, Math.min(y1, Y + h - 9.0));
        }

        this.ножницы(g, x0, y0, x1, y1);

        for (int i = 1; i < 5; i++) {
            double тс = this.тусклость(i + 1, тз);
            if (!(тс <= 0.0)) {
                double а = открыто ? 1.0 : плавно(зажать((t - 330.0 - i * 70.0) / 180.0, 0.0, 1.0));
                if (!(а <= 0.0)) {
                    int xa = 1 + i * 70;
                    int xb = i == 4 ? 352 : 1 + (i + 1) * 70;
                    g.fill(9 + xa, 49, 9 + xb, 235, сАльфой(-16251382, тс));
                }
            }
        }

        this.стенки(g, t, тз);
        this.безНожниц(g);
        this.замкиСтенок(g, t, тз);
    }

    private void стенки(GuiGraphics g, double t, double тз) {
        boolean открыто = Double.isInfinite(t);
        int поднята = 65;
        int вц = (int)Math.ceil(19.5) * 12;

        for (int с = 1; с <= 4; с++) {
            double а = открыто ? 1.0 : плавно(зажать((t - 330.0 - с * 70.0) / 180.0, 0.0, 1.0));
            if (!(а <= 0.0)) {
                double конец = this.закрыта(с) ? 235.0 : поднята;
                if (this.отпир != null && тз >= 0.0 && this.отпир.с == с) {
                    конец = 235.0 - (235 - поднята) * цепьХод((тз - 530.0) / 900.0);
                }

                double вид = конец - 49.0;
                if (!(вид <= 0.0)) {
                    int шов = 10 + с * 70;
                    double ys = 49.0 - (вц - вид) % 12.0;

                    for (int тень = 1; тень >= 0; тень--) {
                        this.ножницы(g, шов - 3 + тень, 49 + тень, шов + 3 + тень, 49 + тень + вид);
                        if (тень == 1) {
                            цвет(0.0, 0.0, 0.0, 0.5 * а);
                        } else {
                            цвет(1.0, 1.0, 1.0, а);
                        }

                        for (double y = ys; y < 49.0 + вид; y += 12.0) {
                            картинка(g, ЦЕПЬ, шов - 3 + тень, y + тень, 6.0, 12.0, 0, 0, 6, 12, 6, 12);
                        }

                        сброситьЦвет();
                        this.безНожниц(g);
                    }
                }
            }
        }
    }

    private void замкиСтенок(GuiGraphics g, double t, double тз) {
        boolean открыто = Double.isInfinite(t);
        double сер = 142.0;
        PoseStack pose = g.pose();

        for (int с = 1; с <= 4; с++) {
            boolean отпир = this.отпир != null && тз >= 0.0 && this.отпир.с == с;
            if ((this.закрыта(с) || отпир) && (!отпир || !(тз >= 450.0))) {
                double q = открыто ? 1.0 : (t - началоКружка(с + 1, 0)) / 600.0;
                double м = q <= 0.0 ? 0.0 : (q >= 1.0 ? 1.0 : упруго(q, 1.25, 0.8));
                if (Math.abs(м - 1.0) < 0.005) {
                    м = 1.0;
                }

                if (!(м <= 0.001)) {
                    double dx = 0.0;
                    double dy = 0.0;
                    if (отпир) {
                        double сила = 1.5 * Math.min(1.0, 0.35 + тз / 450.0);
                        dx = сила * Math.sin(тз / 45.0 * 2.0 * Math.PI);
                        dy = 0.35 * сила * Math.sin(тз / 37.0 * 2.0 * Math.PI);
                    }

                    String число = String.valueOf(отпир ? 0 : осталось(с));
                    pose.pushPose();
                    pose.translate(10 + с * 70 + dx, сер + dy, 0.0);
                    pose.scale((float)м, (float)м, 1.0F);
                    pose.translate(-10.0F, -14.0F, 0.0F);
                    pose.pushPose();
                    pose.scale(2.0F, 2.0F, 1.0F);
                    цвет(0.0, 0.0, 0.0, 0.48999999999999994);
                    спрайт(g, ЗАМОК, 1, 1, 10, 14);
                    сброситьЦвет();
                    спрайт(g, ЗАМОК, 0, 0, 10, 14);
                    pose.popPose();
                    this.обвести(g, число, Math.round(10.0 - (this.font.width(число) - 1) / 2.0), 17.0, -1, 1.0);
                    pose.popPose();
                }
            }
        }
    }

    private void осколкиЗамка(GuiGraphics g, double тз) {
        if (this.отпир != null) {
            double T = 0.9;
            this.ножницы(g, 9.0, 9.0, 361.0, 235.0);
            if (this.отпир.с > 0) {
                this.груда(g, ОСКОЛКИ_СТЕНОК.get(this.отпир.с - 1), 10 + this.отпир.с * 70, 142.0, (тз - 450.0) / 1000.0, 4, T);
            }

            for (int j = 0; j < this.отпир.ломаются.size(); j++) {
                FightScreen.Ломается л = this.отпир.ломаются.get(j);
                this.груда(g, ОСКОЛКИ_УЗЛА.get(j % ОСКОЛКИ_УЗЛА.size()), л.n().cx(), л.n().cy(), (тз - л.t() - 250.0) / 1000.0, 2, T);
            }

            this.безНожниц(g);
        }
    }

    private void груда(GuiGraphics g, List<FightScreen.Осколок> куски, double x0, double y0, double τ, int кус, double T) {
        if (!(τ < 0.0) && !(τ > T)) {
            double а = τ < T * 0.66 ? 1.0 : Math.max(0.0, 1.0 - (τ - T * 0.66) / (T * 0.34));
            PoseStack pose = g.pose();
            цвет(1.0, 1.0, 1.0, а);

            for (FightScreen.Осколок о : куски) {
                double x = this.пкс(x0 + о.x0() + о.vx() * τ);
                double y = this.пкс(y0 + о.y0() + о.vy() * τ + 450.0 * τ * τ);
                if (кус == 4) {
                    картинка(g, ЗАМОК_НОЛЬ, x, y, 4.0, 4.0, о.u(), о.v(), 4, 4, 20, 28);
                } else {
                    pose.pushPose();
                    pose.translate(x, y, 0.0);
                    смешать();
                    g.blitSprite(ЗАМОК, 10, 14, о.u(), о.v(), 0, 0, 2, 2);
                    pose.popPose();
                }
            }

            сброситьЦвет();
        }
    }

    private void взятиеКадр(GuiGraphics g, FightScreen.Узел n, long now) {
        double т = now - this.взятие.t0;
        double s = т < 70.0 ? 1.0 + 0.16 * (1.0 - Math.pow(1.0 - т / 70.0, 2.0)) : 1.0 + качание((т - 70.0) / 1000.0, 0.16, 9.0, 24.1660973353061);
        if (Math.abs(s - 1.0) < 0.004) {
            s = 1.0;
        }

        double бел = т < 260.0 ? 0.9 * Math.pow(1.0 - т / 260.0, 2.0) : 0.0;
        double f = this.ход(n).v;
        int р = рост(f);
        float cx = n.cx();
        float cy = n.cy();
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(cx, cy, 0.0F);
        pose.scale((float)s, (float)s, 1.0F);
        pose.translate(-cx, -cy, 0.0F);
        спрайт(g, ТЕНЬ_КРУЖКА, (int)cx - 26, (int)cy - 24, 52, 52);
        спрайт(g, this.кольцо(n, р, false), (int)cx - 24, (int)cy - 24, 48, 48);
        if (бел > 0.0) {
            цвет(1.0, 1.0, 1.0, бел);
            спрайт(g, this.кольцо(n, р, true), (int)cx - 24, (int)cy - 24, 48, 48);
            сброситьЦвет();
        }

        this.инструменты(g, n, f);
        pose.popPose();
        this.ножницы(g, 9.0, 9.0, 361.0, 235.0);

        for (FightScreen.Искра и : this.взятие.искры) {
            if (!(т > и.жизнь())) {
                double τ = т / 1000.0;
                double q = т / и.жизнь();
                double x = this.пкс(cx + и.x0() + и.vx() * τ);
                double y = this.пкс(cy + и.y0() + и.vy() * τ + 450.0 * τ * τ);
                double а = q < 0.7 ? 1.0 : Math.max(0.0, 1.0 - (q - 0.7) / 0.3);
                заливка(g, x, y, x + и.р(), y + и.р(), сАльфой(и.цв(), а));
            }
        }

        this.безНожниц(g);
    }

    private List<String> перенос(String текст) {
        List<String> вышло = new ArrayList<>();
        String т = "";

        for (String слово : текст.split(" ")) {
            String н = т.isEmpty() ? слово : т + " " + слово;
            if (!т.isEmpty() && this.font.width(н) > 190) {
                вышло.add(т);
                т = слово;
            } else {
                т = н;
            }
        }

        if (!т.isEmpty()) {
            вышло.add(т);
        }

        return вышло;
    }

    private List<FightScreen.Строка> строки(FightScreen.Узел n) {
        List<FightScreen.Строка> стр = new ArrayList<>();
        стр.add(new FightScreen.Строка(n.имя(), 16777215));

        for (String s : this.перенос(n.шутка())) {
            стр.add(new FightScreen.Строка(s, 11184810));
        }

        for (String s : this.перенос(n.даёт())) {
            стр.add(new FightScreen.Строка(s, 5636095));
        }

        FightScreen.Вид в = this.вид(n);
        if (в != FightScreen.Вид.ЕСТЬ && (this.взятие == null || this.взятие.n != n)) {
            if (в == FightScreen.Вид.МОЖНО) {
                FightScreen.Строка s = new FightScreen.Строка("Можно взять — нужно очко", 16755200);
                s.хвост = "твое";
                s.хвост2 = ". Нагибайся";
                стр.add(s);
            } else {
                if (this.заСтенкой(n.ст())) {
                    стр.add(new FightScreen.Строка("Откроется позже", 9079434));
                }

                FightScreen.Узел п = предыдущий(n);
                if (п != null && !FightProgress.взят(п.id())) {
                    стр.add(new FightScreen.Строка("Требуется навык: «" + п.имя() + "»", 9079434));
                }
            }
        } else {
            стр.add(new FightScreen.Строка("Взято", 5635925));
        }

        return стр;
    }

    private int ширина(FightScreen.Строка s) {
        int w = this.font.width(s.t);
        if (s.хвост != null && s.шире > 0.0) {
            w += (int)Math.round((4 + this.font.width(s.хвост)) * s.шире);
        }

        if (s.хвост2 != null && s.шире2 > 0.0) {
            w += (int)Math.round((this.font.width(s.хвост2) + 4 + КАРТИНКА_Ш) * s.шире2);
        }

        return w;
    }

    private void подсказка(GuiGraphics g, FightScreen.Узел n, long now, float справа) {
        List<FightScreen.Строка> строки = this.строки(n);
        double τ = this.подсказкаС < 0L ? -1.0 : now - this.подсказкаС - 6000.0;

        for (FightScreen.Строка s : строки) {
            if (s.хвост != null) {
                s.шире = зажать(τ / 300.0, 0.0, 1.0);
                s.хвостА = плавно(зажать((τ - 300.0) / 2500.0, 0.0, 1.0));
                double τ2 = τ - 7800.0;
                s.шире2 = зажать(τ2 / 300.0, 0.0, 1.0);
                s.хвост2А = плавно(зажать((τ2 - 300.0) / 2500.0, 0.0, 1.0));
            }
        }

        int w = 0;

        for (FightScreen.Строка s : строки) {
            w = Math.max(w, this.ширина(s));
        }

        int h = строки.size() == 1 ? 8 : строки.size() * 10;
        int cx = (int)n.cx();
        int cy = (int)n.cy();
        int ay = cy - 12;
        boolean вправо = cx + 12 + w + 8 <= справа;
        int ox = вправо ? cx + 12 : cx - 12;
        int x = вправо ? ox + 4 : ox - w - 4;
        int y = ay - h - 4;
        double p = Math.min(1.0, (now - this.подсказкаС) / 160.0);
        double м = Math.max(0.0, сПерелётом(p));
        if (!(м <= 0.01)) {
            PoseStack pose = g.pose();
            pose.pushPose();
            pose.translate(ox, ay, 700.0F);
            pose.scale((float)м, (float)м, 1.0F);
            pose.translate(-ox, -ay, 0.0F);
            TooltipRenderUtil.renderTooltipBackground(g, x, y, w, h, 0);
            int yy = y;

            for (int i = 0; i < строки.size(); i++) {
                FightScreen.Строка s = строки.get(i);
                int c = 0xFF000000 | s.c;
                this.текст(g, s.t, x, yy, c, true);
                if (s.хвост != null) {
                    this.текст(g, s.хвост, x + this.font.width(s.t) + 4, yy, сАльфой(c, s.хвостА), true);
                }

                if (s.хвост2 != null && s.хвост2А > 0.0) {
                    int x2 = x + this.font.width(s.t) + 4 + this.font.width(s.хвост);
                    this.текст(g, s.хвост2, x2, yy, сАльфой(c, s.хвост2А), true);
                    цвет(1.0, 1.0, 1.0, s.хвост2А);
                    картинка(g, ТРОЛЛЬ, x2 + this.font.width(s.хвост2) + 4, yy + 4 - 6.0, КАРТИНКА_Ш, 12.0, 0, 0, 68, 64, 68, 64);
                    сброситьЦвет();
                }

                yy += 10 + (i == 0 ? 2 : 0);
            }

            pose.popPose();
        }
    }

    static {
        for (int i = 0; i < 4; i++) {
            ОСКОЛКИ_СТЕНОК.add(осколки(4, 7 + 13 * i));
            ОСКОЛКИ_УЗЛА.add(осколки(2, 101 + 17 * i));
        }

        КАРТИНКА_Ш = Math.round(12.75F);
    }

    @Environment(EnvType.CLIENT)
    record Веер(String значок, float угол) {
    }

    @Environment(EnvType.CLIENT)
    private static final class Взятие {
        final FightScreen.Узел n;
        final long t0;
        boolean вспыхнул;
        final Set<String> было = new HashSet<>();
        final List<FightScreen.Искра> искры;

        Взятие(FightScreen.Узел n, long t0) {
            this.n = n;
            this.t0 = t0;
            this.искры = FightScreen.искры(n);
        }
    }

    @Environment(EnvType.CLIENT)
    enum Вид {
        ЕСТЬ,
        МОЖНО,
        НЕТ;
    }

    @Environment(EnvType.CLIENT)
    private record Искра(double x0, double y0, double vx, double vy, double жизнь, int р, int цв) {
    }

    @Environment(EnvType.CLIENT)
    private record Ломается(FightScreen.Узел n, double t) {
    }

    @Environment(EnvType.CLIENT)
    private record Осколок(int u, int v, double x0, double y0, double vx, double vy) {
    }

    @Environment(EnvType.CLIENT)
    private static final class Отпир {
        final int с;
        final List<FightScreen.Ломается> ломаются;
        long t0 = -1L;
        final Set<String> было = new HashSet<>();

        Отпир(int с, List<FightScreen.Ломается> ломаются) {
            this.с = с;
            this.ломаются = ломаются;
        }
    }

    @Environment(EnvType.CLIENT)
    private record Связь(FightScreen.Узел a, FightScreen.Узел b, List<int[]> точки) {
    }

    @Environment(EnvType.CLIENT)
    static final class Случай {
        double сл;

        Случай(double зерно) {
            this.сл = зерно;
        }

        double next() {
            this.сл = (this.сл * 1.103515245E9 + 12345.0) % 2.1474836E9F;
            return this.сл / 2.1474836E9F;
        }
    }

    @Environment(EnvType.CLIENT)
    static final class Строка {
        final String t;
        final int c;
        String хвост;
        String хвост2;
        double шире;
        double хвостА;
        double шире2;
        double хвост2А;

        Строка(String t, int c) {
            this.t = t;
            this.c = c;
        }
    }

    @Environment(EnvType.CLIENT)
    record Узел(
        String id,
        int ряд,
        int ст,
        String значок,
        boolean объём,
        int sx,
        int sy,
        float рукX,
        float рукY,
        List<FightScreen.Веер> веер,
        int поле,
        String нужен,
        String имя,
        String шутка,
        String даёт
    ) {
        float cx() {
            return 10 + this.ст * 70 - 35.0F;
        }

        float cy() {
            return 72.0F + this.ряд * 46;
        }
    }

    @Environment(EnvType.CLIENT)
    private static final class Ход {
        int цель;
        double от;
        double v;
        long t0;
        boolean идёт;
    }
}
