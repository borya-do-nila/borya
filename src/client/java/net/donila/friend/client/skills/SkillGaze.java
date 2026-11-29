package net.donila.friend.client.skills;

import java.util.Collection;
import net.donila.friend.face.Eyes;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class SkillGaze {
    private static final double КОСО = 25.0;
    private static final double ТЕРПЕНИЕ = 0.6;
    private static final double СКОРОСТЬ_ГОЛОВЫ = 30.0;
    private static final double ПРЕДЕЛ_ГОЛОВЫ = 75.0;
    private static final double ПРЕДЕЛ_НАКЛОНА = 9.0;
    static final double ХОД = 44.75;
    static final double РАЗМАХ = 1.5;
    private static final double СКОРОСТЬ_ГЛАЗ = 500.0;
    private static final double ПРЯМО = 3.0;
    private static final double РАЗГОН = 5.0;
    private static final double ХВОСТ = 20.0;
    private static final double ХВОСТ_ШАГОВ = 2.5;
    private static final double ШАГ_ТЕЛА = 9.0;
    private static final double ЗАПАС_ГОЛОВЫ = 10.0;
    private static final double МОРГАТЬ_ОТ = 20.0;
    private static final double ГЛАЗ_Ш = 320.5;
    private static final double ЗРАЧОК_Ш = 231.0;
    private static final double ЗРАЧОК_В = 248.0;
    private static final double ВЕРХ = 6.0;
    private static final double НИЗ = 4.0;
    private static final double ГЛАЗА_ВБОК = 2.6266666666666665;
    private static final double ГЛАЗА_ВЫШЕ = 3.05;
    private static final double ГЛАЗА_ВПЕРЁД = 4.0;
    private static final double БЛИК = 233.0;
    private static final double ГЛУБИНА = 96.0;
    private static final double ПЛАВ_РАЗМАХ = 5.0;
    private static final double ПЛАВ_НА_ЖИВОМ = 0.35;
    private static final double ПЛАВ_ЖДЁТ = 1.2;
    private static final double ПЛАВ_ПАУЗА = 0.5;
    private static final double ПЛАВ_СКОРОСТЬ = 40.0;
    private static final long НЕТ = Long.MIN_VALUE;
    private double тело;
    private double голова;
    private double наклон;
    private double прошлТело;
    private double прошлГолова;
    private double прошлНаклон;
    private boolean ведём;
    private boolean былаЦель;
    private int косо;
    private int ведёмТиков;
    private int стоит;
    private double скВбок = 30.0;
    private double скНакл = 30.0;
    private double держит;
    private double былоYaw;
    private double былоPitch;
    private long тикКогда = Long.MIN_VALUE;
    private long было = Long.MIN_VALUE;
    private double телоСейчас;
    private double головаСейчас;
    private double наклонСейчас;
    private final double[][] зрачки = new double[2][2];
    private final double[] плав = new double[2];
    private final double[] плавЦель = new double[2];
    private long ждётДо;
    private long приехалиКогда;
    private boolean былиДоехавшими;
    private long моргнуть;
    private boolean двойное;
    double удив;
    double прищ;
    double рад;
    double щёлк;
    double медл;
    private final double[] прошлыеЧувства = new double[]{Double.NaN, 0.0, 0.0, 0.0, 0.0};
    private long былоЧувства = Long.MIN_VALUE;

    double тело() {
        return this.телоСейчас;
    }

    double голова() {
        return this.головаСейчас;
    }

    double наклон() {
        return this.наклонСейчас;
    }

    private static double wrap(double a) {
        return ((a + 180.0) % 360.0 + 360.0) % 360.0 - 180.0;
    }

    private static double между(double x, double a, double b) {
        return Math.max(a, Math.min(b, x));
    }

    private static double кЦели(double от, double к, double шаг) {
        return Math.abs(к - от) <= шаг ? к : от + Math.signum(к - от) * шаг;
    }

    private static double неДальше(double a, double b, double h) {
        return b + между(wrap(a - b), -h, h);
    }

    private static int тиковГлазам(double угол) {
        return (int)Math.max(2L, Math.round(Math.min(Math.abs(угол), 29.833333333333332) / 500.0 * 20.0) + 2L);
    }

    private void тик(double цYaw, double цPitch, long now) {
        double вбок = wrap(цYaw - this.голова);
        double цельНакл = между(цPitch, -9.0, 9.0);
        double остНакл = цельНакл - this.наклон;
        double угол = Math.max(Math.abs(вбок), Math.abs(остНакл));
        double хватает = Math.min(25.0, 29.833333333333332);
        if (угол > хватает) {
            this.косо++;
            if (this.косо >= тиковГлазам(угол)) {
                this.ведём = true;
            }
        } else if (угол > 3.0) {
            this.косо++;
            if (this.косо >= Math.round(12.0)) {
                this.ведём = true;
            }
        } else {
            this.косо = 0;
        }

        if (this.ведём && угол <= 3.0) {
            this.ведём = false;
            this.косо = 0;
        }

        if (!this.ведём) {
            this.ведёмТиков = 0;
            this.скВбок = this.скНакл = 30.0;
        } else {
            this.ведёмТиков++;
            double дальше = Math.max(Math.abs(вбок), Math.abs(остНакл));
            double общая = 30.0 * Math.min(1.0, this.ведёмТиков / 5.0) * Math.min(1.0, дальше / Math.max(20.0, 75.0));
            this.скВбок = дальше < 0.001 ? общая : Math.max(1.0, общая * Math.abs(вбок) / дальше);
            this.скНакл = дальше < 0.001 ? общая : Math.max(1.0, общая * Math.abs(остНакл) / дальше);
        }

        double хочу = this.ведём ? цYaw : this.голова;
        double off = wrap(хочу - this.тело);
        double дотянется = 65.0;
        if (Math.abs(off) > дотянется) {
            this.тело = this.тело + между(off - Math.signum(off) * дотянется, -9.0, 9.0);
        }

        if (this.ведём) {
            this.голова = кЦели(this.голова, this.голова + вбок, Math.max(1L, Math.round(this.скВбок)));
        }

        this.голова = неДальше(this.голова, this.тело, 75.0);
        if (this.ведём) {
            this.наклон = кЦели(this.наклон, цельНакл, this.скНакл);
        }

        if (Math.abs(wrap(this.голова - this.держит)) > 15.0) {
            this.стоит = 0;
            this.держит = this.голова;
            this.тело = неДальше(this.тело, this.голова, 75.0);
        } else if (++this.стоит > 10) {
            this.тело = неДальше(this.тело, this.голова, 75.0 * (1.0 - между((this.стоит - 10) / 10.0, 0.0, 1.0)));
        }

        if (this.былаЦель && Math.hypot(wrap(цYaw - this.былоYaw), цPitch - this.былоPitch) > 20.0) {
            this.моргнутьСейчас(now);
        }

        this.былаЦель = true;
        this.былоYaw = цYaw;
        this.былоPitch = цPitch;
    }

    private static double[] навести(double[] T, double голова, double наклон, double вбокГлаза, double вышеГлаза) {
        double a = -Math.toRadians(голова);
        double b = -Math.toRadians(наклон);
        double x = T[0] * Math.cos(a) + T[2] * Math.sin(a);
        double z0 = -T[0] * Math.sin(a) + T[2] * Math.cos(a);
        double y = T[1] * Math.cos(b) + z0 * Math.sin(b);
        double z = -T[1] * Math.sin(b) + z0 * Math.cos(b);
        double ex = x - вбокГлаза;
        double ey = y - вышеГлаза;
        double ez = Math.max(0.3, z - 4.0);
        return new double[]{Math.toDegrees(Math.atan2(ex, ez)) * 1.5, Math.toDegrees(Math.atan2(ey, Math.hypot(ex, ez))) * 1.5};
    }

    void кадр(long now, double мx, double мy, double cx, double footY, double K, Collection<SkillHover> ветки, Eyes.Кукла кукла) {
        if (this.было == Long.MIN_VALUE) {
            this.было = now;
            this.тикКогда = now;
            this.моргнуть = now + 1800L;
        }

        double dt = Math.min(0.1, (now - this.было) / 1000.0);
        this.было = now;
        double x = (мx - cx) / K;
        double y = (footY - мy) / K;
        double[] T = new double[]{x, y - 24.0, 7.0 + 0.8 * Math.hypot(x, y - 24.0 - 3.05)};
        double О0 = T[0];
        double О1 = T[1] - 3.05;
        double О2 = Math.max(0.3, T[2] - 4.0);
        double цYaw = Math.toDegrees(Math.atan2(О0, О2));
        double цPitch = Math.toDegrees(Math.atan2(О1, Math.hypot(О0, О2)));
        if (now - this.тикКогда > 1000L) {
            this.тикКогда = now;
        }

        while (now - this.тикКогда >= 50L) {
            this.прошлТело = this.тело;
            this.прошлГолова = this.голова;
            this.прошлНаклон = this.наклон;
            this.тик(цYaw, цPitch, now);
            this.тикКогда += 50L;
        }

        double доля = (now - this.тикКогда) / 50.0;
        this.телоСейчас = this.прошлТело + (this.тело - this.прошлТело) * доля;
        this.головаСейчас = this.прошлГолова + (this.голова - this.прошлГолова) * доля;
        this.наклонСейчас = this.прошлНаклон + (this.наклон - this.прошлНаклон) * доля;
        double шаг = 750.0 * dt;
        boolean доехали = true;

        for (int e = 0; e < 2; e++) {
            double[] ц = навести(T, this.головаСейчас, this.наклонСейчас, (e == 0 ? -1 : 1) * 2.6266666666666665, 3.05);
            ц[0] = между(ц[0], -44.75, 44.75);

            for (int i = 0; i < 2; i++) {
                this.зрачки[e][i] = кЦели(this.зрачки[e][i], ц[i], шаг);
                if (this.зрачки[e][i] != ц[i]) {
                    доехали = false;
                }
            }
        }

        SkillHover наВетке = null;
        SkillHover чувство = null;

        for (SkillHover h : ветки) {
            if (h.былНад) {
                наВетке = h;
                if (!h.мордочка) {
                    чувство = h;
                }
            }
        }

        this.плавание(now, dt, доехали, наВетке != null);
        this.чувства(now, чувство);
        double f1 = сглад(this.удив);
        double f2 = сглад(this.прищ);
        double f3 = сглад(this.рад);
        double убрать = 36.0 * f2;
        double верх = 6.0 + -8.0 * f1 + убрать * 0.6 + -2.0 * f3;
        double низ = 4.0 + -6.0 * f1 + убрать * 0.4 + 25.0 * f3;
        double щель = Math.max(0.0, 100.0 - верх - низ);
        double м = сглад(this.медл);
        верх += щель * 0.6 * м;
        низ += щель * 0.4 * м;
        double масштаб = 1.0 + 0.35 * f1 + 0.21212121212121215 * f3;
        double выше = 6.0 * f3;
        double ширина = 231.0 * масштаб * (1.0 - 0.65 * сглад(this.щёлк));
        double высота = 248.0 * масштаб;
        double край = Math.max(0.0, (320.5 - ширина) / 2.0);

        for (int e = 0; e < 2; e++) {
            double вбок = между(this.зрачки[e][0] + this.плав[0] * 1.5, -44.75, 44.75);
            кукла.зрачок[e][0] = (float)между(вбок, -край, край);
            кукла.зрачок[e][1] = (float)(this.зрачки[e][1] + this.плав[1] * 1.5 + выше);
        }

        кукла.верх = (float)верх;
        кукла.низ = (float)низ;
        кукла.ширина = (float)ширина;
        кукла.высота = (float)высота;
        кукла.моргание = (float)this.моргание(now);
    }

    private static double сглад(double x) {
        x = между(x, 0.0, 1.0);
        return x * x * (3.0 - 2.0 * x);
    }

    private static double промежуток(double среднее) {
        double пол = Math.max(1.0, Math.floor(среднее * 20.0 * 0.25 + 0.5));
        double тиков = Math.floor(Math.min(-Math.log(1.0 - SkillSounds.СЛУЧАЙ.nextDouble()) * среднее * 20.0, среднее * 20.0 * 5.0) + 0.5);
        return Math.max(пол, тиков) / 20.0;
    }

    private void плавание(long now, double dt, boolean доехали, boolean наВетке) {
        if (доехали && !this.былиДоехавшими) {
            this.приехалиКогда = now;
        }

        this.былиДоехавшими = доехали;
        double размах = 5.0 * (наВетке ? 1.0 : 0.35);
        double[] сейчас = new double[]{this.удив, this.прищ, this.рад, this.щёлк, this.медл};
        boolean векиЕдут = false;

        for (int i = 0; i < сейчас.length; i++) {
            if (!Double.isNaN(this.прошлыеЧувства[0]) && Math.abs(сейчас[i] - this.прошлыеЧувства[i]) > 1.0E-5) {
                векиЕдут = true;
            }
        }

        System.arraycopy(сейчас, 0, this.прошлыеЧувства, 0, сейчас.length);
        boolean можно = размах > 0.0 && доехали && !векиЕдут && (now - this.приехалиКогда) / 1000.0 >= 0.5;
        if (!можно) {
            this.плавЦель[0] = this.плавЦель[1] = 0.0;
            this.ждётДо = 0L;
        } else if (Math.abs(this.плав[0] - this.плавЦель[0]) < 0.01 && Math.abs(this.плав[1] - this.плавЦель[1]) < 0.01) {
            if (this.ждётДо == 0L) {
                this.ждётДо = now + (long)(промежуток(1.2) * 1000.0);
            }

            if (now >= this.ждётДо) {
                double угол = SkillSounds.СЛУЧАЙ.nextDouble() * 2.0 * Math.PI;
                double даль = Math.sqrt(SkillSounds.СЛУЧАЙ.nextDouble()) * размах;
                this.плавЦель[0] = Math.cos(угол) * даль;
                this.плавЦель[1] = Math.sin(угол) * даль * 0.6;
                this.ждётДо = 0L;
            }
        }

        for (int i = 0; i < 2; i++) {
            this.плав[i] = кЦели(this.плав[i], this.плавЦель[i], 40.0 * dt);
        }
    }

    private void моргнутьСейчас(long now) {
        long t = now - this.моргнуть;
        if (t < 0L || !(t <= 233.0)) {
            this.моргнуть = now;
            this.двойное = SkillSounds.СЛУЧАЙ.nextDouble() < 0.2;
        }
    }

    private double моргание(long now) {
        long t = now - this.моргнуть;
        if (t < 0L) {
            return 0.0;
        }

        if (t > 233.0) {
            if (this.двойное) {
                this.двойное = false;
                this.моргнуть = now + 120L;
            } else {
                this.двойное = SkillSounds.СЛУЧАЙ.nextDouble() < 0.2;
                this.моргнуть = now + 2000L + (long)(SkillSounds.СЛУЧАЙ.nextDouble() * 4000.0);
            }

            return 0.0;
        } else {
            return 96.0 * Math.sin(Math.PI * t / 233.0);
        }
    }

    private void чувства(long now, SkillHover b) {
        double dt = this.былоЧувства == Long.MIN_VALUE ? 0.0 : Math.min(100L, now - this.былоЧувства) / 1000.0;
        this.былоЧувства = now;
        boolean летят = b != null && (b.конецВсплеска == 0L || now < b.конецВсплеска + 150L);
        double цУдив = 0.0;
        double цПрищ = 0.0;
        double цРад = 0.0;
        double цЩёлк = 0.0;
        if (b != null) {
            switch (b.ветка.id()) {
                case "garden":
                    if (летят) {
                        цУдив = 1.0;
                    } else {
                        цПрищ = 1.0;
                    }
                    break;
                case "mine":
                    if (!летят && b.естьАлмаз) {
                        цРад = 1.0;
                    } else {
                        цУдив = 1.0;
                    }
                    break;
                case "herd":
                    if (b.кормБыл && now >= b.добычаС) {
                        if (b.естьКурица) {
                            цПрищ = 1.0;
                        } else {
                            цРад = 1.0;
                        }
                    }
                    break;
                case "fight":
                    цЩёлк = 1.0;
                    цПрищ = 0.5;
                    break;
                case "friend":
                    цПрищ = 0.25;
            }
        }

        this.удив = к(this.удив, цУдив, dt, 0.12, 0.45);
        this.прищ = к(this.прищ, цПрищ, dt, 0.12, 0.18);
        this.рад = к(this.рад, цРад, dt, 0.2, 0.45);
        this.щёлк = к(this.щёлк, цЩёлк, dt, 0.15, 0.35);
        if (b != null && b.дружба && b.моргНачало != Long.MIN_VALUE && now >= b.моргНачало) {
            double ф = (now - b.моргНачало) / 1000.0 % 3.2;
            this.медл = ф < 0.55 ? SkillHover.плавно(ф / 0.55) : (ф < 0.85 ? 1.0 : (ф < 1.5 ? 1.0 - SkillHover.плавно((ф - 0.85) / 0.65) : 0.0));
        } else {
            this.медл = Math.max(0.0, this.медл - dt / 0.3);
        }
    }

    private static double к(double сейчас, double цель, double dt, double выезд, double возврат) {
        return сейчас < цель ? Math.min(цель, сейчас + dt / выезд) : Math.max(цель, сейчас - dt / возврат);
    }
}
