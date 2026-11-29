package net.donila.friend.client.skills;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.sounds.SoundEvents;

@Environment(EnvType.CLIENT)
final class SkillOpening {
    static final long БОРЯ_МС = 270L;
    static final long КРУЖКИ_ПОСЛЕ = 180L;
    static final long МЕЖДУ = 85L;
    static final long ПОЛЁТ = 940L;
    private static final double УПРУГОСТЬ = 1.25;
    private static final double ПЕРИОД = 0.8;
    private static final double ВИГЛ = 1.2;
    private static final double СКОРОСТЬ_ВИГЛА = 0.25;
    private static final double ГРОМКОСТЬ_БОРИ = 0.25;
    private static final double ГРОМКОСТЬ_КРУЖКОВ = 0.1;
    static final long ДЛИНА_МС = 1545L;
    private final List<String> поЧасовой = new ArrayList<>();
    private long t0 = Long.MIN_VALUE;
    private boolean звукБори;
    private final boolean[] вылетел;

    private static double[] опора(String id) {
        return switch (id) {
            case "borya" -> new double[]{0.0, 30.0};
            case "mine" -> new double[]{-5.5, 22.0};
            case "herd" -> new double[]{5.5, 22.0};
            case "garden" -> new double[]{-2.0, 5.0};
            case "fight" -> new double[]{2.0, 5.0};
            default -> new double[]{0.0, 1.0};
        };
    }

    SkillOpening(List<SkillBranches.Ветка> ветки) {
        List<SkillBranches.Ветка> в = new ArrayList<>(ветки);
        в.sort(Comparator.comparingInt(xx -> Math.floorMod(xx.угол(), 360)));

        for (SkillBranches.Ветка x : в) {
            this.поЧасовой.add(x.id());
        }

        this.вылетел = new boolean[в.size()];
    }

    void кадр(long now) {
        if (this.t0 == Long.MIN_VALUE) {
            this.t0 = now;
        }

        if (!this.звукБори) {
            this.звукБори = true;
            SkillSounds.звук(SoundEvents.ITEM_PICKUP, 0.15, 0.8);
        }

        long t = now - this.t0;

        for (int i = 0; i < this.вылетел.length; i++) {
            if (!this.вылетел[i] && t >= 180L + i * 85L) {
                this.вылетел[i] = true;
                SkillSounds.звук(SoundEvents.ITEM_PICKUP, 0.05, 1.0 + 0.1 * i);
            }
        }
    }

    boolean встали(long now) {
        return this.t0 != Long.MIN_VALUE && now - this.t0 >= 1845L;
    }

    double боря(long now) {
        double p = this.t0 == Long.MIN_VALUE ? 0.0 : Math.max(0.0, Math.min(1.0, (now - this.t0) / 270.0));
        return p < 1.0 ? Math.max(0.0, SkillHover.сПерелётом(p)) : 1.0;
    }

    double[] кружок(String id, long now, double x, double y, double cx, double footY, double KБори, double тело) {
        int i = Math.max(0, this.поЧасовой.indexOf(id));
        long t = this.t0 == Long.MIN_VALUE ? 0L : now - this.t0;
        double q = (t - 180L - i * 85L) / 940.0;
        if (q < 0.0) {
            return new double[]{0.0, 0.0, 1.0};
        }

        double dx = 0.0;
        double dy = 0.0;
        if (q < 1.0) {
            double e = упруго(q, 1.25, 0.8);
            double[] o = опора(id);
            dx = (cx + KБори * o[0] * Math.cos(Math.toRadians(тело)) - x) * (1.0 - e);
            dy = (footY - KБори * o[1] - y) * (1.0 - e);
        }

        double сек = now / 1000.0 * 0.25;
        double зерно = 11.0 + 7.3 * i;
        return new double[]{dx + 1.2 * SkillHover.шум(сек, зерно), dy + 1.2 * SkillHover.шум(сек, зерно + 3.7), 0.0};
    }

    static double упруго(double t, double a, double п) {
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
}
