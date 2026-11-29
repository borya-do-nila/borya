package net.donila.friend.task;

import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

public final class TiredTalk {
    public static final double ЗЕВАЕТ = 5.0;
    static final double РЯДОМ = 16.0;
    static final int УТРОМ_ЧЕРЕЗ = 100;
    static final int УТРОМ_РАЗБРОС = 100;
    private ResourceLocation утроВид;
    private long утроВ;

    public void утром(BoryaEntity who, ResourceLocation вид) {
        long сейчас = who.level().getGameTime();
        this.утроВид = вид;
        this.утроВ = сейчас + 100L + who.getRandom().nextInt(101);
        if (Lines.НЕ_ВЫСПАЛСЯ.equals(вид)) {
            who.said().сказал(Lines.УСТАЛ, сейчас);
        }
    }

    private void утроСказать(BoryaEntity who) {
        ResourceLocation вид = this.утроВид;
        this.утроВид = null;
        Task дело = who.tasks().current();
        if (!who.isSleeping()
            && !who.вОбмороке()
            && !(дело instanceof Boom)
            && !(дело instanceof Fear)
            && !(дело instanceof Foe)
            && !(дело instanceof Fight)
            && !(дело instanceof Fallen)) {
            Remark.сказать(who, вид, null);
        }
    }

    public void tick(BoryaEntity who) {
        if (this.утроВид != null && who.level().getGameTime() >= this.утроВ) {
            this.утроСказать(who);
        }

        if (who.tickCount % 20 == 0 && !who.isSleeping() && !who.вОбмороке() && !(who.meters().value("энергия") >= 5.0) && !who.bubble().говорит()) {
            Task дело = who.tasks().current();
            if (!(дело instanceof Boom)
                && !(дело instanceof Fear)
                && !(дело instanceof Tell)
                && !(дело instanceof Ashore)
                && !(дело instanceof Faint)
                && !(дело instanceof Foe)
                && !(дело instanceof Fallen)) {
                double сил = who.meters().value("энергия");
                if (!who.isInWater() || !(сил <= 1.0) || !this.вместо(who, Lines.В_ВОДЕ_БЕЗ_СИЛ)) {
                    if (!(дело instanceof Sleep)) {
                        if (who.switched("ходить за мной")
                            || !(who.level() instanceof ServerLevel мир0 && Sleep.ночь(мир0) && Sleep.кудаЛечь(мир0, who) != null)) {
                            if (!Tiredness.безСил(who)
                                || !who.шахта().заперта()
                                || !(
                                    who.level() instanceof ServerLevel мирШ
                                        && мирШ.getNearestPlayer(who, 16.0) != null
                                        && Sleep.кроватьВШахте(мирШ, who) == null
                                        && this.вместо(who, Lines.ШАХТА_БЕЗ_СИЛ)
                                )) {
                                if (!Tiredness.устал(who)
                                    || who.шахта().заперта()
                                    || !(
                                        who.level() instanceof ServerLevel мир
                                            && мир.getNearestPlayer(who, 16.0) != null
                                            && Sleep.кудаЛечь(мир, who) == null
                                            && this.вместо(
                                                who,
                                                who.дом().дом() == null ? Lines.НЕТ_ДОМА : Lines.НЕТ_КРОВАТИ,
                                                Sleep.домОченьДалеко(who) ? Set.of("дом далеко") : Set.of("кровати нет")
                                            )
                                    )) {
                                    if (Tiredness.устал(who) && who.switched("ходить за мной")) {
                                        if (who.level() instanceof ServerLevel мир3 && мир3.getNearestPlayer(who, 16.0) != null) {
                                            this.вместо(who, Lines.УСТАЛ_ЗА_ТОБОЙ);
                                        }
                                    } else if (who.ждётНочиУ() == null
                                        || !(
                                            who.level() instanceof ServerLevel мир2
                                                && мир2.getNearestPlayer(who, 16.0) != null
                                                && this.вместо(who, Lines.ЖДУ_НОЧИ)
                                        )) {
                                        Remark.сказать(who, Lines.УСТАЛ, this);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private boolean вместо(BoryaEntity who, ResourceLocation вид) {
        return this.вместо(who, вид, Set.of());
    }

    private boolean вместо(BoryaEntity who, ResourceLocation вид, Set<String> есть) {
        if (!Remark.сказать(who, вид, this, есть)) {
            return false;
        }

        who.said().сказал(Lines.УСТАЛ, who.level().getGameTime());
        return true;
    }
}
