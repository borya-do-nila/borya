package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.Vec3;

final class Плавильня {
    static final double ВПЛОТНУЮ = 2.0;
    static final int ДОЙТИ = 1200;
    static final int СМОТРЕТЬ = 10;
    private final BlockPos печка;
    private Плавильня.Шаг шаг = Плавильня.Шаг.ИДТИ;
    private int тиков;
    private int trip = -1;
    private long идтиНеРаньше;
    private long дойтиДо = -1L;
    private int неВышло;
    String почему = "";

    Плавильня(BlockPos печка) {
        this.печка = печка.immutable();
    }

    Плавильня.Шаг шаг() {
        return this.шаг;
    }

    boolean тик(BoryaEntity who, ServerLevel мир, Object чья) {
        if (this.шаг != Плавильня.Шаг.ГОТОВО && this.шаг != Плавильня.Шаг.НЕ_ВЫШЛО) {
            ЗапасЖелеза ж = who.запасЖелеза();
            AbstractFurnaceBlockEntity печь = Печка.тут(мир, this.печка);
            if (печь == null) {
                return this.кончить(who, Плавильня.Шаг.НЕ_ВЫШЛО, "печки нет");
            }

            if (ж.долг() > 0) {
                return this.кончить(who, Плавильня.Шаг.ГОТОВО, "ты забрал из печки");
            }

            if (who.отвечает()) {
                return false;
            }

            Vec3 центр = Vec3.atCenterOf(this.печка);
            switch (this.шаг) {
                case ИДТИ:
                    if (this.дойтиДо < 0L) {
                        this.дойтиДо = мир.getGameTime() + 1200L;
                    }

                    if (this.подойти(who, мир)) {
                        if (this.trip >= 0 && who.trip() == this.trip) {
                            who.stop();
                        }

                        this.trip = -1;
                        this.шаг = Плавильня.Шаг.ПОВЕРНУТЬСЯ;
                        this.тиков = 0;
                    } else if (this.неВышло >= 3 || мир.getGameTime() > this.дойтиДо) {
                        return this.кончить(who, Плавильня.Шаг.НЕ_ВЫШЛО, "не дошёл до печки");
                    }
                    break;
                case ПОВЕРНУТЬСЯ:
                    Gaze.глазами(who, центр);
                    if (++this.тиков >= 6 && (Gaze.вбокДо(who, центр) <= 15.0 || this.тиков >= 30)) {
                        this.шаг = Плавильня.Шаг.ПОЛОЖИТЬ;
                        this.тиков = 0;
                    }
                    break;
                case ПОЛОЖИТЬ:
                    Gaze.глазами(who, центр);
                    ж.пересчитать();
                    ЖелезныеВещи.Расклад р = ж.расклад(who, мир);
                    int кладу = Math.min(Math.max(0, р.наЦель - р.слитков - р.вПечке), р.сырья);
                    if (кладу > 0) {
                        if (ж.плавит() == null) {
                            if (!Печка.свободна(мир, this.печка)) {
                                return this.кончить(who, Плавильня.Шаг.НЕ_ВЫШЛО, "печка занята");
                            }

                            ж.начать(мир, this.печка);
                        }

                        boolean хватит = Печка.топить(who, мир, печь, Печка.руды(печь) + кладу);
                        if (!хватит && Печка.огня(мир, печь) <= 0) {
                            if (ж.моёВПечке() <= 0) {
                                ж.кончить();
                            }

                            return this.кончить(who, Плавильня.Шаг.НЕ_ВЫШЛО, "топить нечем");
                        }

                        int легло = Печка.положитьРуду(who, печь, кладу);
                        ж.положилРуды(мир, легло);
                        who.swing(InteractionHand.MAIN_HAND);
                        мир.playSound((Player)null, this.печка, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 0.5F, 1.3F);
                        McFriend.LOGGER
                            .info("Боря: железо — положил в печку {} сырья {} (хотел {}), огня хватает: {}", this.печка.toShortString(), легло, кладу, хватит);
                    }

                    if (ж.плавит() == null) {
                        return this.кончить(who, Плавильня.Шаг.ГОТОВО, "плавить нечего");
                    }

                    this.шаг = Плавильня.Шаг.СТОЯТЬ;
                    this.тиков = 0;
                    break;
                case СТОЯТЬ:
                    Gaze.глазами(who, центр);
                    this.тиков++;
                    if (this.тиков == 30 && !ж.сказалУПечки()) {
                        ж.сказалУПечки(true);
                        Remark.сказать(who, Lines.ПЕЧКА_ЖДЁТ, чья);
                    }

                    if (this.тиков % 10 != 0) {
                        return false;
                    }

                    if (ж.топливаЗабрали() > 0) {
                        int было = Печка.огня(мир, печь);
                        boolean хватит = Печка.топить(who, мир, печь, Печка.руды(печь));
                        boolean подложил = Печка.огня(мир, печь) > было;
                        if (подложил) {
                            Remark.сказать(who, Lines.ПЕЧКА_ТОПЛИВО, чья);
                            who.swing(InteractionHand.MAIN_HAND);
                            if (хватит) {
                                ж.топливоПодложил();
                            }
                        } else if (хватит) {
                            ж.топливоПодложил();
                        } else if (Печка.огня(мир, печь) <= 0) {
                            ж.долгЗаТопливо();
                            return this.кончить(who, Плавильня.Шаг.ГОТОВО, "топливо забрали, топить нечем");
                        }
                    }

                    int руды = Печка.руды(печь);
                    int готово = Math.min(Печка.слитков(печь), ж.моёВПечке());
                    if (руды > 0 && Печка.огня(мир, печь) <= 0 && !Печка.топить(who, мир, печь, руды) && Печка.огня(мир, печь) <= 0 && готово <= 0) {
                        return this.кончить(who, Плавильня.Шаг.НЕ_ВЫШЛО, "огонь погас, топить нечем");
                    }

                    ЖелезныеВещи.Расклад р2 = ж.расклад(who, мир);
                    boolean хватает = р2.первойЖдёт > 0 && готово + р2.слитковПодНеё >= р2.первойЖдёт;
                    boolean всё = руды <= 0 || ж.моёВПечке() <= готово;
                    if (готово > 0 && (хватает || всё)) {
                        int взял = Печка.взятьСлитки(who, печь, готово);
                        ж.забралСлитки(мир, взял);
                        who.swing(InteractionHand.MAIN_HAND);
                        мир.playSound((Player)null, who.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.3F, 1.2F);
                        McFriend.LOGGER.info("Боря: железо — взял из печки {} слитков, в печке моего ещё {}", взял, ж.моёВПечке());
                        return this.кончить(who, Плавильня.Шаг.ГОТОВО, "");
                    }

                    if (готово <= 0 && всё) {
                        ж.кончить();
                        return this.кончить(who, Плавильня.Шаг.ГОТОВО, "в печке моего нет");
                    }

                    if (р2.естьСейчас()) {
                        return this.кончить(who, Плавильня.Шаг.ГОТОВО, "");
                    }
            }

            return false;
        } else {
            return true;
        }
    }

    private boolean кончить(BoryaEntity who, Плавильня.Шаг чем, String почему) {
        this.почему = почему;
        this.шаг = чем;
        this.бросить(who);
        if (!почему.isEmpty()) {
            McFriend.LOGGER.info("Боря: железо — у печки {}: {}", this.печка.toShortString(), почему);
        }

        return true;
    }

    void бросить(BoryaEntity who) {
        Gaze.отпустить(who, Vec3.atCenterOf(this.печка));
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        this.trip = -1;
    }

    private boolean подойти(BoryaEntity who, ServerLevel мир) {
        double dx = who.getX() - (this.печка.getX() + 0.5);
        double dz = who.getZ() - (this.печка.getZ() + 0.5);
        if (Math.hypot(dx, dz) <= 2.0 && Math.abs(who.getY() - this.печка.getY()) < 2.5) {
            return true;
        }

        long сейчас = мир.getGameTime();
        boolean идёт = this.trip >= 0 && who.trip() == this.trip;
        if (!идёт && сейчас >= this.идтиНеРаньше) {
            BlockPos куда = ДеревянныеВещи.гдеВстать(мир, who, this.печка);
            if (куда != null && who.sendTo(куда)) {
                this.trip = who.trip();
            } else {
                this.неВышло++;
            }

            this.идтиНеРаньше = сейчас + 20L;
        }

        return false;
    }

    enum Шаг {
        ИДТИ,
        ПОВЕРНУТЬСЯ,
        ПОЛОЖИТЬ,
        СТОЯТЬ,
        ГОТОВО,
        НЕ_ВЫШЛО;
    }
}
