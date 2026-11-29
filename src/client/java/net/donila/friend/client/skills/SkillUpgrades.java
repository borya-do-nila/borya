package net.donila.friend.client.skills;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import net.donila.friend.skills.SkillTiers;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class SkillUpgrades {
    static final long ЖДАТЬ_МС = 1845L;
    private final List<SkillHover> поЧасовой;
    private long открыт = Long.MIN_VALUE;
    private int где;

    SkillUpgrades(Collection<SkillHover> ветки) {
        this.поЧасовой = new ArrayList<>(ветки);
        this.поЧасовой.sort(Comparator.comparingInt(h -> Math.floorMod(h.ветка.угол(), 360)));
    }

    boolean занят() {
        for (SkillHover h : this.поЧасовой) {
            if (h.пов != null || ждёт(h)) {
                return true;
            }
        }

        return false;
    }

    private static boolean ждёт(SkillHover h) {
        return SkillTiers.ступень(h.ветка.id()) > SkillTiers.показано(h.ветка.id());
    }

    void кадр(long now, Function<SkillHover, SkillArt.Картинка> старыйЗначок) {
        if (this.открыт == Long.MIN_VALUE) {
            this.открыт = now;
        }

        SkillHover идёт = null;

        for (SkillHover h : this.поЧасовой) {
            if (h.пов != null) {
                String id = h.ветка.id();
                if (SkillTiers.показано(id) == h.пов.старая && SkillTiers.ступень(id) >= h.пов.в) {
                    if (!h.пов.разбит && now - h.пов.t0 >= 690L) {
                        h.разбить(now, старыйЗначок.apply(h));
                    }

                    if (h.доиграло(now)) {
                        SkillTiers.показать(id, h.пов.в);
                        h.пов = null;
                    } else {
                        идёт = h;
                    }
                } else {
                    h.снятьПовышение();
                }
            }
        }

        if (идёт == null && now >= this.открыт + 1845L) {
            int n = this.поЧасовой.size();

            for (int i = 0; i < n; i++) {
                SkillHover h = this.поЧасовой.get((this.где + i) % n);
                if (ждёт(h)) {
                    this.где = (this.где + i) % n;
                    h.начатьПовышение(now);
                    break;
                }
            }
        }
    }
}
