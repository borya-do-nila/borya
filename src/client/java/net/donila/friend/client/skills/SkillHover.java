package net.donila.friend.client.skills;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.donila.friend.skills.SkillTiers;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

@Environment(EnvType.CLIENT)
final class SkillHover {
    static final long НЕТ = Long.MIN_VALUE;
    final SkillBranches.Ветка ветка;
    final SkillHover.Настр н;
    final boolean мордочка;
    final boolean добыча;
    final boolean удар;
    final boolean корм;
    final boolean урожай;
    final boolean бой;
    final boolean дружба;
    static final double ВХОД = 160.0;
    static final double ВЫХОД = 120.0;
    double нав;
    boolean былНад;
    private long былоКадр = Long.MIN_VALUE;
    final List<SkillHover.Частица> частицы = new ArrayList<>();
    final List<SkillHover.Сердце> сердца = new ArrayList<>();
    final List<SkillHover.Звезда> звёзды = new ArrayList<>();
    long конецВсплеска;
    boolean естьАлмаз;
    boolean естьКурица;
    long ударНачало = Long.MIN_VALUE;
    long тряскаДо;
    boolean ударБыл;
    long кормНачало = Long.MIN_VALUE;
    long добычаС;
    long следСердце;
    boolean кормБыл;
    long биениеНачало = Long.MIN_VALUE;
    long мурНачало;
    long моргНачало = Long.MIN_VALUE;
    int ударовСердца;
    double мышьX;
    double мышьY;
    long внизДо;
    long следВниз;
    long следМорг;
    long моргС = Long.MIN_VALUE;
    long голосБыл = Long.MIN_VALUE;
    long мордаБыло = Long.MIN_VALUE;
    final double[][] мзр = new double[2][2];
    double уголКирки;
    long значокБыло = Long.MIN_VALUE;
    long клипНачало = Long.MIN_VALUE;
    long эффектКадр = Long.MIN_VALUE;
    double клипНазадT0;
    double клипНазадОт;
    boolean клипНазад;
    boolean клипДоиграть;
    double[] клипТочки;
    SkillClip.Разбор клипУходОт;
    SkillClip.Разбор клипСмесьОт;
    long клипУходT0;
    long клипСмесьT0;
    boolean клипУход;
    boolean клипСмесь;
    boolean клипСмесьНаведение;
    boolean клипЖдёт;
    double клипУходПрозр;
    double клипПрозр = 1.0;
    SkillHover.Замок замок = SkillHover.Замок.НЕТ;
    boolean сам;
    boolean слеш = true;
    long дёрг = Long.MIN_VALUE;
    long сломан = Long.MIN_VALUE;
    private static final Set<String> КУРИНОЕ = Set.of("chicken", "feather", "egg");
    static final Set<String> САМОЦВЕТЫ = Set.of("diamond", "emerald", "amethyst_shard", "lapis_lazuli");
    private static final List<SkillBranches.Доля> ШЕРСТЬ = List.of(
        new SkillBranches.Доля("white_wool", 81.836),
        new SkillBranches.Доля("light_gray_wool", 5.0),
        new SkillBranches.Доля("gray_wool", 5.0),
        new SkillBranches.Доля("black_wool", 5.0),
        new SkillBranches.Доля("brown_wool", 3.0),
        new SkillBranches.Доля("pink_wool", 0.164)
    );
    private static final double КУРИЦА_ШАНС = 0.25;
    static final long КОРМ_ЖДАТЬ = 120L;
    static final long КОРМ_ВПЕРЁД = 130L;
    static final long КОРМ_НАЗАД = 260L;
    static final long КОРМ_ДОБЫЧА = 250L;
    static final long БИЕНИЕ_МС = 860L;
    static final double РУКОЯТЬ_X = -10.0;
    static final double РУКОЯТЬ_Y = 13.0;
    private static final double ЗАМАХ_МС = 140.0;
    private static final double УДАР_МС = 70.0;
    static final long МОРДА_ЖДЁТ = 1000L;
    private static final double МОРДА_СКОРОСТЬ = 9.0;
    private static final double[][] МОРДА_ГЛАЗА = new double[][]{{1.375, 5.0}, {6.625, 5.0}};
    private static final double[][] МОРДА_ХОД = new double[][]{{-1.04, 0.4}, {-0.4, 1.04}};
    private static final long БЛИК = 233L;
    private static final double НАЗАД_БЫСТРЕЕ = 1.5;
    static final long УХОД_МС = 150L;
    static final long ТРЕСК_МС = 690L;
    static final long ПОЯВЛ_МС = 420L;
    static final long ХВОСТ_МС = 300L;
    private static final double ГРОМКОСТЬ_РАЙЗЕРА = 0.15;
    SkillHover.Повышение пов;
    final List<SkillHover.Осколок> осколки = new ArrayList<>();
    private final List<SkillHover.Отложенный> отложено = new ArrayList<>();

    private static SkillHover.Настр настр(String id) {
        return switch (id) {
            case "garden" -> new SkillHover.Настр(false, 200.0, 1.0, 0.5, 0.0, 1.0, 0.0, 0.5, 0.25);
            case "mine" -> new SkillHover.Настр(true, 200.0, 0.6, 0.5, 35.0, 0.75, 0.0, 0.25, 0.35);
            case "herd" -> new SkillHover.Настр(false, 200.0, 0.6, 0.5, 0.0, 1.0, 0.29, 0.55, 0.4);
            case "fight" -> new SkillHover.Настр(false, 200.0, 0.6, 0.5, 40.0, 0.9, 0.0, 0.3, 0.35);
            case "friend" -> new SkillHover.Настр(false, 200.0, 0.4, 0.5, 0.0, 1.0, 0.0, 0.0, 0.2);
            default -> new SkillHover.Настр(false, 200.0, 0.4, 0.5, 0.0, 1.0, 0.0, 0.4, 0.5);
        };
    }

    SkillHover(SkillBranches.Ветка ветка) {
        this.ветка = ветка;
        this.н = настр(ветка.id());
        String id = ветка.id();
        this.мордочка = id.equals("borya");
        this.добыча = this.удар = id.equals("mine");
        this.корм = id.equals("herd");
        this.урожай = id.equals("garden");
        this.бой = id.equals("fight");
        this.дружба = id.equals("friend");
    }

    int видимая() {
        if (this.пов != null) {
            return this.пов.разбит ? this.пов.в : this.пов.старая;
        } else {
            return SkillTiers.показано(this.ветка.id());
        }
    }

    SkillBranches.Ступень ступень() {
        return this.ветка.ступени().get(this.видимая() - 1);
    }

    static double сПерелётом(double t) {
        double c1 = 1.70158;
        double c3 = c1 + 1.0;
        return 1.0 + c3 * Math.pow(t - 1.0, 3.0) + c1 * Math.pow(t - 1.0, 2.0);
    }

    static double плавно(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    static double шум(double t, double зерно) {
        double[] r = new double[7];

        for (int n = 1; n <= 6; n++) {
            double v = StrictMath.sin(зерно * 12.9898 + n * 78.233) * 43758.5453;
            r[n] = v - Math.floor(v);
        }

        return 0.5 * Math.sin(t * (1.5 + r[1]) * 2.0 + r[2] * 6.283)
            + 0.3 * Math.sin(t * (2.6 + r[3]) * 2.0 + r[4] * 6.283)
            + 0.2 * Math.sin(t * (4.1 + r[5]) * 2.0 + r[6] * 6.283);
    }

    double f(boolean над) {
        return над ? сПерелётом(this.нав) : плавно(this.нав);
    }

    int рост(boolean над) {
        return (int)Math.min(2.0, Math.max(0.0, Math.floor(2.0 * this.f(над) + 0.5)));
    }

    void кадр(boolean над, long now, SkillClip клип) {
        Iterator<SkillHover.Отложенный> it = this.отложено.iterator();

        while (it.hasNext()) {
            SkillHover.Отложенный о = it.next();
            if (now >= о.когда()) {
                SkillSounds.звук(о.з(), о.громкость(), о.высота());
                it.remove();
            }
        }

        long dt = Math.min(100L, this.былоКадр == Long.MIN_VALUE ? 0L : now - this.былоКадр);
        this.былоКадр = now;
        this.нав = Math.max(0.0, Math.min(1.0, this.нав + (над ? dt / 160.0 : -dt / 120.0)));
        if (над && !this.былНад) {
            тикНаведения();
        }

        if (над != this.былНад) {
            this.навёл(над, now, клип);
        }

        this.былНад = над;
        if (this.удар && над && this.ударНачало != Long.MIN_VALUE && !this.ударБыл && now >= this.ударНачало + this.моментУдара()) {
            this.ударБыл = true;
            this.всплеск(now);
            SkillSounds.звук(SoundEvents.STONE_BREAK, 1.0 * this.н.громкостьЗначка(), SkillSounds.случ(0.75, 0.85));
            this.тряскаДо = now + 120L;
        }

        if (this.корм && над && this.кормНачало != Long.MIN_VALUE && !this.кормБыл && now >= this.кормНачало + 130L) {
            this.кормБыл = true;
            this.всплеск(now + 250L);
            SkillSounds.звук(
                SoundEvents.GENERIC_EAT, (0.5 + 0.5 * SkillSounds.СЛУЧАЙ.nextDouble()) * this.н.громкостьЗначка(), SkillSounds.разброс() * 0.2 + 1.0
            );
            this.добычаС = now + 250L;
            long t = 0L;

            for (int i = 0; i < 5; t += (long)SkillSounds.случ(40.0, 90.0)) {
                this.сердце(now + t);
                i++;
            }

            this.следСердце = now + (long)SkillSounds.случ(700.0, 1300.0);
        }

        if (this.корм && над && this.кормБыл && now >= this.следСердце) {
            this.сердце(now);
            this.следСердце = now + (long)SkillSounds.случ(700.0, 1300.0);
        }

        if (this.дружба && над && this.биениеНачало != Long.MIN_VALUE) {
            int стук = (int)((now - this.биениеНачало) / 860L);
            if (стук >= this.ударовСердца) {
                this.ударовСердца = стук + 1;
                SkillSounds.звук(SoundEvents.WARDEN_HEARTBEAT, 0.7 * this.н.громкостьЗначка(), 1.35);
            }

            if (now - this.мурНачало >= 2800L) {
                this.мурНачало = now;
                this.мур();
            }
        }

        if (this.бой && клип != null && this.пов != null) {
            if (this.клипНачало != Long.MIN_VALUE || this.клипНазад || this.клипТочки != null) {
                this.клипНачало = Long.MIN_VALUE;
                this.клипНазад = false;
                this.клипДоиграть = false;
                this.клипТочки = null;
                this.клипУход = false;
                this.клипСмесь = false;
                this.сам = false;
            }

            if (над) {
                this.клипЖдёт = true;
            }
        } else if (this.бой && клип != null && this.клипЖдёт) {
            this.клипЖдёт = false;
            if (над) {
                this.клипНавёл(now, клип);
            }
        }

        if (this.бой && клип != null && (над || this.сам) && this.клипНачало != Long.MIN_VALUE && !this.ударБыл && this.кадрКлипа(now, клип) >= клип.удар) {
            this.ударБыл = true;
            this.ударПоЗамку(now);
        }
    }

    private void ударПоЗамку(long now) {
        switch (this.замок) {
            case ЗАПЕРТ:
                this.слеш = false;
                this.дёрг = now;
                SkillSounds.звук(SoundEvents.NOTE_BLOCK_BASS.value(), 0.35, 0.7);
                break;
            case ЛОМАЕТСЯ:
                this.сломан = now;
                this.ударМеча(now);
                SkillSounds.звук(SoundEvents.ITEM_BREAK, 0.3, 1.0);
                SkillSounds.звук(SoundEvents.SMITHING_TABLE_USE, 0.4, 1.0);
                this.отложено.add(new SkillHover.Отложенный(now + 30L, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.22, 1.1));
                break;
            default:
                this.ударМеча(now);
                this.тряскаДо = now + 120L;
        }
    }

    void клипСам(long now) {
        this.сам = true;
        this.клипНазад = false;
        this.клипДоиграть = false;
        this.клипУход = false;
        this.клипСмесь = false;
        this.ударБыл = false;
        this.слеш = true;
        this.клипНачало = now;
    }

    private void навёл(boolean над, long now, SkillClip клип) {
        if (над) {
            this.конецВсплеска = 0L;
            this.естьАлмаз = false;
            if (this.удар || this.бой) {
                this.ударНачало = now;
                if (!this.сам) {
                    this.ударБыл = false;
                }

                if (this.бой && клип != null && !this.сам) {
                    this.клипНавёл(now, клип);
                }
            } else if (this.корм) {
                this.кормНачало = now + 120L;
                this.кормБыл = false;
                this.естьКурица = false;
            } else if (this.дружба) {
                this.биениеНачало = now;
                this.ударовСердца = 0;
                this.мурНачало = now;
                this.моргНачало = now + 450L;
                this.мур();
            } else if (this.мордочка) {
                this.внизДо = 0L;
                this.следВниз = now + 1000L;
                this.следМорг = now + (long)SkillSounds.случ(900.0, 2200.0);
                if (this.голосБыл == Long.MIN_VALUE || now - this.голосБыл < 0L || now - this.голосБыл >= 2000L) {
                    this.голосБыл = now;
                    SkillSounds.звук(SoundEvents.CAT_PURREOW, 3.0 * this.н.громкостьЗначка(), SkillSounds.разброс() * 0.2 + 1.0);
                }
            } else {
                this.всплеск(now);
                SkillSounds.звук(SoundEvents.HOE_TILL, 0.8 * this.н.громкостьЗначка(), 1.0);
            }
        } else {
            this.отпустить(now);
            this.ударНачало = Long.MIN_VALUE;
            this.кормНачало = Long.MIN_VALUE;
            this.биениеНачало = Long.MIN_VALUE;
            if (this.бой && клип != null && (!this.сам || this.ударБыл)) {
                this.клипУшла(now, клип);
            }
        }
    }

    private static void тикНаведения() {
        SkillSounds.звук(SoundEvents.NOTE_BLOCK_HAT.value(), 0.15, 1.6 * (SkillSounds.разброс() * 0.05 + 1.0));
    }

    private void мур() {
        SkillSounds.звук(SkillSounds.МУРЧАНИЕ, 0.8 * this.н.громкостьЗначка(), SkillSounds.разброс() * 0.1 + 1.0);
    }

    private static List<String> сВесом(List<SkillBranches.Доля> список, int n) {
        List<SkillBranches.Доля> остаток = new ArrayList<>(список);
        List<String> out = new ArrayList<>();

        while (out.size() < n && !остаток.isEmpty()) {
            double всего = 0.0;

            for (SkillBranches.Доля д : остаток) {
                всего += д.вес();
            }

            double r = SkillSounds.СЛУЧАЙ.nextDouble() * всего;
            int i = 0;

            while ((r -= остаток.get(i).вес()) > 0.0 && i < остаток.size() - 1) {
                i++;
            }

            out.add(остаток.remove(i).что());
        }

        return out;
    }

    private List<String> наборСкота(List<SkillBranches.Доля> список, int n) {
        List<SkillBranches.Доля> не = new ArrayList<>();
        List<SkillBranches.Доля> кур = new ArrayList<>();

        for (SkillBranches.Доля д : список) {
            (КУРИНОЕ.contains(д.что()) ? кур : не).add(д);
        }

        List<String> набор = сВесом(не, n);
        if (!кур.isEmpty() && SkillSounds.СЛУЧАЙ.nextDouble() < 0.25) {
            String к = сВесом(кур, 1).get(0);
            if (набор.size() >= n) {
                набор.set(SkillSounds.СЛУЧАЙ.nextInt(набор.size()), к);
            } else {
                набор.add(SkillSounds.СЛУЧАЙ.nextInt(набор.size() + 1), к);
            }
        }

        return набор;
    }

    void всплеск(long now) {
        int n = 5 + SkillSounds.СЛУЧАЙ.nextInt(3);
        List<SkillBranches.Доля> список = this.ступень().лут();
        List<String> набор = this.корм ? this.наборСкота(список, n) : сВесом(список, n);
        if (this.урожай && !набор.isEmpty() && список.stream().anyMatch(д -> д.что().equals("potato")) && SkillSounds.СЛУЧАЙ.nextDouble() < 0.08) {
            набор.set(0, "poisonous_potato");
        }

        for (int i = 0; i < набор.size(); i++) {
            if (набор.get(i).equals("шерсть")) {
                набор.set(i, сВесом(ШЕРСТЬ, 1).get(0));
            }
        }

        this.естьАлмаз = набор.contains("diamond");
        this.естьКурица = набор.stream().anyMatch(КУРИНОЕ::contains);
        List<Double> углы = new ArrayList<>();

        for (int i = 0; i < набор.size(); i++) {
            углы.add(Math.toRadians(-105.0 + 210.0 * (i + 0.5) / набор.size() + SkillSounds.случ(-14.0, 14.0)));
        }

        Collections.shuffle(углы);
        double к = this.н.времяПолёта() / 490.0;
        double[] щель = this.удар ? new double[]{15.0, 60.0} : new double[]{45.0, 160.0};
        double t = now + SkillSounds.случ(0.0, this.удар ? 15.0 : 50.0) * к;

        for (int i = 0; i < набор.size(); i++) {
            this.частицы.add(new SkillHover.Частица(набор.get(i), (long)t, this.н.времяПолёта() * SkillSounds.случ(0.85, 1.15), углы.get(i)));
            t += SkillSounds.случ(щель[0], щель[1]) * к;
        }

        long конец = 0L;

        for (SkillHover.Частица ч : this.частицы) {
            if (ч.уход == null) {
                конец = Math.max(конец, ч.t0 + (long)ч.полёт);
            }
        }

        this.конецВсплеска = конец;
    }

    private void отпустить(long now) {
        double к = this.н.времяПолёта() / 490.0;
        List<SkillHover.Частица> мои = new ArrayList<>();

        for (SkillHover.Частица ч : this.частицы) {
            if (ч.уход == null) {
                мои.add(ч);
            }
        }

        Collections.shuffle(мои);
        double t = now;

        for (SkillHover.Частица ч : мои) {
            if (ч.t0 > now) {
                ч.мёртвая = true;
            } else {
                ч.уход = new SkillHover.Уход(this.н.падают(), (long)t, к, this.н.времяПолёта() * SkillSounds.случ(0.85, 1.15));
                t += SkillSounds.случ(20.0, 110.0) * к;
            }
        }
    }

    double[] гдеЧастица(SkillHover.Частица ч, long now) {
        if (ч.уход != null && now >= ч.уход.t0) {
            SkillHover.Уход у = ч.уход;
            if (у.из == null) {
                у.из = полёт(ч, у.t0);
            }

            double fx = у.из[0];
            double fy = у.из[1];
            if (у.падают) {
                double d = (now - у.t0) / 1000.0 / у.к;
                return new double[]{fx + у.vx * d, fy + у.vy * d + 450.0 * d * d / 2.0, 1.0 - d / 0.6, 0.0};
            } else {
                double q = Math.max(0.0, Math.min(1.0, (now - у.t0) / у.dur));
                double e = q * q;
                return new double[]{fx - fx * e, fy - fy * e, q > 0.6 ? 1.0 - (q - 0.6) / 0.4 : 1.0, q >= 1.0 ? 1.0 : 0.0};
            }
        } else {
            double[] п = полёт(ч, now);
            return new double[]{п[0], п[1], 1.0, 0.0};
        }
    }

    private static double[] полёт(SkillHover.Частица ч, long вр) {
        double p = Math.max(0.0, Math.min(1.0, (вр - ч.t0) / ч.полёт));
        double e = 1.0 - Math.pow(1.0 - p, 3.0);
        double bx = Math.sin(вр / 1000.0 * ч.ω + ч.фаза) * ч.амп * e;
        double by = Math.cos(вр / 1000.0 * ч.ω * 0.8 + ч.фаза2) * ч.амп * 0.7 * e;
        return new double[]{Math.sin(ч.a) * ч.даль * e + bx, -Math.cos(ч.a) * ч.даль * e + by};
    }

    List<SkillHover.Видна> частицыКадр(long now) {
        List<SkillHover.Видна> out = new ArrayList<>();

        for (int k = this.частицы.size() - 1; k >= 0; k--) {
            SkillHover.Частица ч = this.частицы.get(k);
            if (ч.мёртвая) {
                this.частицы.remove(k);
            } else if (now >= ч.t0) {
                double[] п = this.гдеЧастица(ч, now);
                if (ч.уход != null && now >= ч.уход.t0 && !ч.уход.звук && (ч.уход.падают || п[3] == 1.0)) {
                    ч.уход.звук = true;
                    this.звукУхода();
                }

                if (!(п[2] <= 0.0) && п[3] != 1.0) {
                    if (!ч.чпок) {
                        ч.чпок = true;
                        this.звукПоявления(ч);
                    }

                    out.add(new SkillHover.Видна(ч, п[0], п[1], Math.min(1.0, п[2])));
                } else {
                    this.частицы.remove(k);
                }
            }
        }

        return out;
    }

    List<double[]> сердцаКадр(long now) {
        List<double[]> out = new ArrayList<>();

        for (int k = this.сердца.size() - 1; k >= 0; k--) {
            SkillHover.Сердце с = this.сердца.get(k);
            double t = now - с.t0();
            if (t > с.жизнь()) {
                this.сердца.remove(k);
            } else if (!(t < 0.0)) {
                double p = t / с.жизнь();
                double e = 1.0 - (1.0 - p) * (1.0 - p);
                out.add(new double[]{с.x() + Math.sin(t / 180.0 + с.кач()) * 0.8, с.y() - с.подъём() * e, p > 0.7 ? (1.0 - p) / 0.3 : 1.0});
            }
        }

        return out;
    }

    List<double[]> звёздыКадр(long now) {
        List<double[]> out = new ArrayList<>();

        for (int k = this.звёзды.size() - 1; k >= 0; k--) {
            SkillHover.Звезда з = this.звёзды.get(k);
            double t = now - з.t0();
            if (t >= з.жизнь()) {
                this.звёзды.remove(k);
            } else if (!(t < 0.0)) {
                double сек = t / 1000.0;
                double тор = (1.0 - Math.exp(-4.0 * сек)) / 4.0;
                out.add(new double[]{12.0 + з.vx() * тор, -12.0 + з.vy() * тор + 40.0 * сек * сек, з.серый() * (1.0 - t / з.жизнь())});
            }
        }

        return out;
    }

    void звукПоявления(SkillHover.Частица ч) {
        if (this.добыча && САМОЦВЕТЫ.contains(ч.имя)) {
            SkillSounds.звук(SkillSounds.АМЕТИСТ, 0.5 * this.н.громкостьЛута(), SkillSounds.случ(0.9, 1.3));
        } else {
            SkillSounds.звук(SoundEvents.ITEM_PICKUP, 0.2 * this.н.громкостьЛута(), (SkillSounds.разброс() * 0.7 + 1.0) * 2.0);
        }

        if (this.корм && КУРИНОЕ.contains(ч.имя)) {
            SkillSounds.звук(SoundEvents.CHICKEN_AMBIENT, 1.6 * this.н.громкостьЗначка(), SkillSounds.разброс() * 0.2 + 1.0);
        }
    }

    void звукУхода() {
        SkillSounds.звук(SoundEvents.ITEM_PICKUP, 0.2 * this.н.громкостьЛута(), (SkillSounds.разброс() * 0.4 + 1.0) * 1.1);
    }

    private void сердце(long t0) {
        this.сердца
            .add(
                new SkillHover.Сердце(
                    t0,
                    SkillSounds.случ(-13.0, 13.0),
                    SkillSounds.случ(-16.0, -8.0),
                    SkillSounds.случ(12.0, 20.0),
                    SkillSounds.случ(700.0, 950.0),
                    SkillSounds.случ(0.0, 6.283)
                )
            );
    }

    private void ударМеча(long now) {
        SkillBranches.Ступень с = this.ступень();

        SkillSounds.звук(switch (с.звукМеча() == null ? "weak" : с.звукМеча()) {
            case "strong" -> SoundEvents.PLAYER_ATTACK_STRONG;
            case "sweep" -> SoundEvents.PLAYER_ATTACK_SWEEP;
            default -> SoundEvents.PLAYER_ATTACK_WEAK;
        }, this.н.громкостьЗначка(), 1.0);
        if (с.крит()) {
            SkillSounds.звук(SoundEvents.PLAYER_ATTACK_CRIT, this.н.громкостьЗначка(), 1.0);

            for (int i = 0; i < 14; i++) {
                double a = SkillSounds.случ(0.0, 6.283);
                double v = SkillSounds.случ(30.0, 80.0);
                this.звёзды
                    .add(
                        new SkillHover.Звезда(
                            now + (long)SkillSounds.случ(0.0, 40.0),
                            Math.cos(a) * v,
                            Math.sin(a) * v - 15.0,
                            SkillSounds.случ(300.0, 500.0),
                            SkillSounds.случ(0.7, 1.0)
                        )
                    );
            }
        }
    }

    double протяжка(boolean над, long now) {
        if (this.корм && над && this.кормНачало != Long.MIN_VALUE) {
            long t = now - this.кормНачало;
            if (t < 0L) {
                return 0.0;
            } else if (t < 130L) {
                return плавно(t / 130.0);
            } else {
                return t < 390L ? 1.0 - сПерелётом((t - 130L) / 260.0) : 0.0;
            }
        } else {
            return 0.0;
        }
    }

    double биение(boolean над, long now) {
        if (!this.дружба) {
            return 0.0;
        } else if (над && this.биениеНачало != Long.MIN_VALUE) {
            return толчок((now - this.биениеНачало) % 860L);
        } else {
            return this.ступень().блеск() ? 0.35 * толчок(now % 1100L) : 0.0;
        }
    }

    private static double толчок(long t) {
        return t >= 0L && t < 110L ? Math.sin(Math.PI * t / 110.0) : 0.0;
    }

    private double моментУдара() {
        return 210.0 / this.н.скоростьУдара();
    }

    double уголУдара(long now) {
        if (this.удар && this.ударНачало != Long.MIN_VALUE) {
            double ск = this.н.скоростьУдара();
            double A = Math.toRadians(this.н.замах());
            double t = now - this.ударНачало;
            double T1 = 140.0 / ск;
            double T2 = 70.0 / ск;
            if (t < T1) {
                return -A * (1.0 - Math.pow(1.0 - t / T1, 2.0));
            } else if (t < T1 + T2) {
                double q = (t - T1) / T2;
                return -A + A * 1.35 * q * q;
            } else {
                double τ = (t - T1 - T2) / 1000.0 * ск;
                return A * 0.35 * Math.exp(-9.0 * τ) * Math.cos(30.0 * τ);
            }
        } else {
            return 0.0;
        }
    }

    private static double промежуток(double среднее) {
        double пол = Math.max(1.0, Math.floor(среднее * 20.0 * 0.25 + 0.5));
        double тиков = Math.floor(Math.min(-Math.log(1.0 - SkillSounds.СЛУЧАЙ.nextDouble()) * среднее * 20.0, среднее * 20.0 * 5.0) + 0.5);
        return Math.max(пол, тиков) / 20.0;
    }

    private static double кЦели(double от, double к, double шаг) {
        return Math.abs(к - от) <= шаг ? к : от + Math.signum(к - от) * шаг;
    }

    double живаяМордочка(boolean над, double мx, double мy, double cx, double cy, double f, long now) {
        double dt = Math.min(0.1, Math.max(0L, this.мордаБыло == Long.MIN_VALUE ? 0L : now - this.мордаБыло) / 1000.0);
        this.мордаБыло = now;
        double[][] цели = new double[2][2];
        if (над) {
            if (мx != this.мышьX || мy != this.мышьY) {
                this.мышьX = мx;
                this.мышьY = мy;
                this.внизДо = 0L;
                this.следВниз = now + 1000L;
            }

            if (now >= this.внизДо && now >= this.следВниз) {
                this.внизДо = now + (long)SkillSounds.случ(1000.0, 1400.0);
                this.следВниз = this.внизДо + (long)SkillSounds.случ(2500.0, 4500.0);
            }

            if (now >= this.внизДо) {
                double рост = 1.0 + 0.3 * f;
                double клетка = 2.5 * рост;
                double u = 4.0 + (мx + 0.5 - cx) / клетка;
                double v = 4.0 + (мy + 0.5 - (cy - 1.5 * f - 1.5 * рост)) / клетка;

                for (int e = 0; e < 2; e++) {
                    цели[e][0] = (u - МОРДА_ГЛАЗА[e][0]) / 2.4;
                    цели[e][1] = (v - МОРДА_ГЛАЗА[e][1]) / 2.4;
                }
            } else {
                цели[0][1] = цели[1][1] = 0.75;
            }

            if (this.моргС == Long.MIN_VALUE && now >= this.следМорг) {
                this.моргС = now;
                this.следМорг = now + 233L + (long)(промежуток(3.0) * 1000.0);
            }
        }

        for (int e = 0; e < 2; e++) {
            this.мзр[e][0] = кЦели(this.мзр[e][0], Math.max(МОРДА_ХОД[e][0], Math.min(МОРДА_ХОД[e][1], цели[e][0])), 9.0 * dt);
            this.мзр[e][1] = кЦели(this.мзр[e][1], Math.max(-0.85, Math.min(0.75, цели[e][1])), 9.0 * dt);
        }

        double веко = 0.0;
        if (this.моргС != Long.MIN_VALUE) {
            double t = (now - this.моргС) / 233.0;
            if (!(t >= 1.0) && !(t < 0.0)) {
                веко = t < 0.4 ? t / 0.4 : (1.0 - t) / 0.6;
            } else {
                this.моргС = Long.MIN_VALUE;
            }
        }

        return веко;
    }

    int кадрКлипа(long now, SkillClip клип) {
        return (int)Math.floor((now - this.клипНачало) * клип.fps / 1000.0 + 0.5);
    }

    private double кадрНазад(long now, SkillClip клип) {
        return this.клипНазадОт - (now - this.клипНазадT0) * клип.fps / 1000.0 * 1.5;
    }

    private void клипНавёл(long now, SkillClip клип) {
        if (this.пов != null) {
            this.клипЖдёт = true;
        } else if (this.клипНачало != Long.MIN_VALUE) {
            this.клипДоиграть = false;
        } else {
            double f = this.клипНазад ? Math.max(0.0, this.кадрНазад(now, клип)) : 0.0;
            this.клипСмесь = false;
            if (!this.клипНазад) {
                if (this.клипТочки != null) {
                    this.клипСмесь = true;
                    this.клипСмесьНаведение = false;
                    this.клипСмесьОт = SkillClip.разобрать(this.клипТочки);
                    this.клипСмесьT0 = now;
                } else if (this.нав > 0.5) {
                    this.клипСмесь = true;
                    this.клипСмесьНаведение = true;
                    this.клипСмесьT0 = now;
                }
            }

            this.клипНазад = false;
            this.клипДоиграть = false;
            this.ударБыл = false;
            this.слеш = true;
            this.клипУход = false;
            this.клипНачало = now - (long)(f * 1000.0 / клип.fps);
        }
    }

    private void клипУшла(long now, SkillClip клип) {
        this.клипЖдёт = false;
        if (this.клипНачало != Long.MIN_VALUE) {
            int f = Math.max(0, Math.min(клип.кадров - 1, this.кадрКлипа(now, клип)));
            if (!this.ударБыл && f < клип.удар) {
                this.клипНазад = true;
                this.клипНазадT0 = now;
                this.клипНазадОт = f;
                this.клипНачало = Long.MIN_VALUE;
            } else {
                if (!this.ударБыл) {
                    this.ударБыл = true;
                    this.ударПоЗамку(now);
                }

                this.клипДоиграть = true;
            }
        }
    }

    int клипКадр(boolean над, long now, SkillClip клип) {
        if (this.клипНазад) {
            double f = this.кадрНазад(now, клип);
            if (f <= 0.0) {
                this.клипНазад = false;
                this.клипТочки = null;
                return -1;
            } else {
                return (int)Math.max(0.0, Math.min(клип.кадров - 1, Math.floor(f + 0.5)));
            }
        } else if (this.клипНачало == Long.MIN_VALUE) {
            return -1;
        } else {
            int i = this.кадрКлипа(now, клип);
            if (!над && i >= клип.замер) {
                this.клипНачало = Long.MIN_VALUE;
                this.клипДоиграть = false;
                this.сам = false;
                return -1;
            } else {
                return Math.max(0, Math.min(клип.кадров - 1, i));
            }
        }
    }

    private static double[] точкиКадра(SkillClip клип, int k, double mx, double my) {
        float[] к = клип.меч[k];
        return new double[]{mx + к[0], my + к[1], mx + к[2], my + к[3], mx + к[4], my + к[5]};
    }

    SkillHover.МечКадр мечКадр(boolean над, long now, SkillClip клип, double mx, double my, double[] покой) {
        double q = 0.0;
        int i = this.клипКадр(над, now, клип);
        double[] т;
        if (i >= 0) {
            т = точкиКадра(клип, i, mx, my);
            if (this.клипСмесь) {
                double q0 = Math.max(0.0, Math.min(1.0, (now - this.клипСмесьT0) / 120.0));
                if (q0 >= 1.0) {
                    this.клипСмесь = false;
                } else {
                    SkillClip.Разбор от = this.клипСмесьНаведение ? SkillClip.разобрать(точкиКадра(клип, клип.кадров - 1, mx, my)) : this.клипСмесьОт;
                    т = SkillClip.собрать(SkillClip.смешать(от, SkillClip.разобрать(т), плавно(q0)));
                }
            }

            this.клипПрозр = клип.меч[i][6];
            this.клипТочки = т;
            this.клипУход = false;
        } else {
            if (this.клипТочки == null) {
                return null;
            }

            if (!this.клипУход) {
                this.клипУход = true;
                this.клипУходT0 = now;
                this.клипУходОт = SkillClip.разобрать(this.клипТочки);
                this.клипУходПрозр = this.клипПрозр;
            }

            q = Math.max(0.0, Math.min(1.0, (now - this.клипУходT0) / 150.0));
            if (q >= 1.0) {
                this.клипТочки = null;
                this.клипУход = false;
                return null;
            }

            double e = 1.0 - Math.pow(1.0 - q, 3.0);
            т = SkillClip.собрать(SkillClip.смешать(this.клипУходОт, SkillClip.разобрать(покой), e));
            this.клипПрозр = this.клипУходПрозр + (1.0 - this.клипУходПрозр) * e;
        }

        double tн = i >= 0 ? Math.max(0.0, Math.min(1.0, i * 1000.0 / клип.fps / 160.0)) : 1.0 - q;
        return new SkillHover.МечКадр(т, this.клипПрозр, tн);
    }

    void начатьПовышение(long now) {
        int старая = SkillTiers.показано(this.ветка.id());
        this.пов = new SkillHover.Повышение(старая, старая + 1, now);
        SkillSounds.звук(SkillSounds.РАЙЗЕР, 0.3, 1.0);
        int[] стадии = new int[]{1, 3, 5, 7, 9};

        for (int k = 0; k < стадии.length; k++) {
            long когда = now + Math.round(690L * стадии[k] / 10.0);
            this.отложено
                .add(
                    this.урожай
                        ? new SkillHover.Отложенный(когда, SoundEvents.HOE_TILL, (0.9 + 0.3 * k) * 0.15, 0.8 + 0.1 * k)
                        : new SkillHover.Отложенный(когда, SkillSounds.СТУК, (0.6 + 0.15 * k) * 0.15, 0.5 + 0.08 * k)
                );
        }
    }

    void разбить(long now, SkillArt.Картинка старый) {
        this.пов.разбит = true;
        if (старый != null) {
            int w = старый.w();
            double мз = 32.0 / w;
            double доля = this.мордочка ? 0.22 : 0.45 * Math.pow(16.0 / w, 2.0);
            SkillBranches.Ступень с = this.ветка.ступени().get(this.пов.старая - 1);

            for (int y = 0; y < старый.h(); y++) {
                for (int x = 0; x < w; x++) {
                    int c = старый.p()[y * w + x];
                    if (c >>> 24 != 0 && !(SkillSounds.СЛУЧАЙ.nextDouble() > доля)) {
                        double ox = (x + 0.5 - w / 2.0) * мз + с.dx();
                        double oy = (y + 0.5 - w / 2.0) * мз + с.dy();
                        double d = Math.hypot(ox, oy);
                        double сила = SkillSounds.случ(50.0, 150.0);
                        d = d == 0.0 ? 1.0 : d;
                        this.осколки
                            .add(
                                new SkillHover.Осколок(
                                    now,
                                    ox,
                                    oy,
                                    ox / d * сила + SkillSounds.случ(-30.0, 30.0),
                                    oy / d * сила - SkillSounds.случ(40.0, 110.0),
                                    SkillSounds.случ(450.0, 800.0),
                                    0xFF000000 | c & 16777215
                                )
                            );
                    }
                }
            }
        }

        SkillSounds.звук(SoundEvents.ITEM_BREAK, 0.8 * this.н.громкостьЗначка(), SkillSounds.случ(0.8, 1.2));
        SkillSounds.звук(SoundEvents.PLAYER_LEVELUP, 0.6 * this.н.громкостьЗначка(), 1.0);
    }

    boolean доиграло(long now) {
        return this.пов != null && now - this.пов.t0 > 1410L;
    }

    void снятьПовышение() {
        this.пов = null;
        this.отложено.clear();
    }

    List<double[]> осколкиКадр(long now) {
        List<double[]> out = new ArrayList<>();

        for (int k = this.осколки.size() - 1; k >= 0; k--) {
            SkillHover.Осколок о = this.осколки.get(k);
            double d = (now - о.t0()) / 1000.0;
            if (d * 1000.0 > о.жизнь()) {
                this.осколки.remove(k);
            } else if (!(d < 0.0)) {
                out.add(new double[]{о.x() + о.vx() * d, о.y() + о.vy() * d + 600.0 * d * d / 2.0, 1.0 - d * 1000.0 / о.жизнь(), о.цвет()});
            }
        }

        return out;
    }

    @Environment(EnvType.CLIENT)
    record Видна(SkillHover.Частица ч, double x, double y, double a) {
    }

    @Environment(EnvType.CLIENT)
    enum Замок {
        НЕТ,
        ЗАПЕРТ,
        ЛОМАЕТСЯ;
    }

    @Environment(EnvType.CLIENT)
    record Звезда(long t0, double vx, double vy, double жизнь, double серый) {
    }

    @Environment(EnvType.CLIENT)
    record МечКадр(double[] т, double прозр, double tн) {
    }

    @Environment(EnvType.CLIENT)
    record Настр(
        boolean падают,
        double времяПолёта,
        double силаВигла,
        double скоростьВигла,
        double замах,
        double скоростьУдара,
        double протяжка,
        double громкостьЛута,
        double громкостьЗначка
    ) {
    }

    @Environment(EnvType.CLIENT)
    record Осколок(long t0, double x, double y, double vx, double vy, double жизнь, int цвет) {
    }

    @Environment(EnvType.CLIENT)
    private record Отложенный(long когда, SoundEvent з, double громкость, double высота) {
    }

    @Environment(EnvType.CLIENT)
    static final class Повышение {
        final int старая;
        final int в;
        final long t0;
        boolean разбит;

        Повышение(int старая, int в, long t0) {
            this.старая = старая;
            this.в = в;
            this.t0 = t0;
        }
    }

    @Environment(EnvType.CLIENT)
    record Сердце(long t0, double x, double y, double подъём, double жизнь, double кач) {
    }

    @Environment(EnvType.CLIENT)
    static final class Уход {
        final boolean падают;
        final long t0;
        final double к;
        final double vx;
        final double vy;
        final double dur;
        double[] из;
        boolean звук;

        Уход(boolean падают, long t0, double к, double dur) {
            this.падают = падают;
            this.t0 = t0;
            this.к = к;
            this.vx = SkillSounds.случ(-25.0, 25.0);
            this.vy = SkillSounds.случ(-70.0, -30.0);
            this.dur = dur;
        }
    }

    @Environment(EnvType.CLIENT)
    static final class Частица {
        final String имя;
        final boolean куб;
        final long t0;
        final double полёт;
        final double a;
        final double даль;
        final double фаза;
        final double фаза2;
        final double ω;
        final double амп;
        SkillHover.Уход уход;
        boolean чпок;
        boolean мёртвая;

        Частица(String имя, long t0, double полёт, double a) {
            this.имя = имя;
            this.куб = имя.endsWith("_wool");
            this.t0 = t0;
            this.полёт = полёт;
            this.a = a;
            this.даль = SkillSounds.случ(24.0, 38.0);
            this.фаза = SkillSounds.случ(0.0, 6.283);
            this.фаза2 = SkillSounds.случ(0.0, 6.283);
            this.ω = SkillSounds.случ(1.8, 3.4);
            this.амп = SkillSounds.случ(1.0, 2.2);
        }
    }
}
