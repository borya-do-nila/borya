package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class СажаетРощу implements Task {
    static final int RANK = 1;
    public static final String БЕРЁТ = "берёт саженцы из сундука";
    public static final String САЖАЕТ = "сажает рощу";
    public static final String ДОМОЙ = "идёт домой";
    static final int СМОТРЕТЬ_КАЖДЫЕ = 100;
    static final int ДОЙТИ = 2400;
    static final double ПРИШЁЛ = 8.0;
    private СажаетРощу.Шаг шаг = СажаетРощу.Шаг.ВЗЯТЬ;
    private BlockPos решено;
    private boolean кончил;
    private boolean назадНачат;
    private long смотрелВ = -4611686018427387904L;
    private int начал;
    private final ДоСундука сундук = new ДоСундука();
    private final Посылка посылка = new Посылка();
    private final Сажалка сажалка = new Сажалка();
    private final ИзРощиДомой домой = new ИзРощиДомой();
    private static final BlockPos СУНДУК_НЕ_НУЖЕН = new BlockPos(0, -10000, 0);

    @Override
    public String name() {
        return switch (this.шаг) {
            case ВЗЯТЬ -> "берёт саженцы из сундука";
            default -> "сажает рощу";
            case НАЗАД -> "кладёт саженцы в сундук";
            case ДОМОЙ -> "идёт домой";
        };
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) {
            return !this.кончил;
        }

        if (who.level() instanceof ServerLevel мир && Роща.свободен(who)) {
            long сейчас = мир.getGameTime();
            Роща роща = who.роща();
            if (сейчас - this.смотрелВ < 100L && !роща.держит(сейчас)) {
                return this.решено != null;
            } else {
                this.смотрелВ = сейчас;
                this.решено = null;
                HomeMemory.Дом дом = who.дом().дом();
                if (дом != null && роща.рядом(who) && роща.пораСажать(мир, who)) {
                    boolean изСундука = Роща.вСундуках(мир, дом) > 0 && роща.надо(мир) > Роща.клетокВМешке(who);
                    this.решено = изСундука ? Роща.сундукССаженцами(мир, дом) : СУНДУК_НЕ_НУЖЕН;
                    return this.решено != null;
                } else {
                    return false;
                }
            }
        } else {
            return false;
        }
    }

    private void пошёл(BoryaEntity who) {
        this.шаг = СажаетРощу.Шаг.ИДТИ;
        this.начал = who.tickCount;
        this.посылка.сброс();
        Роща роща = who.роща();
        McFriend.LOGGER
            .info(
                "Боря: роща — с собой {} саженцев, иду сажать в {}{}", Роща.вМешке(who), роща.середина().toShortString(), роща.досадить() ? " (досаживаю)" : ""
            );
        if (Роща.тыРядом(who) && who.запасБлоков().уСвоегоДома(who)) {
            Remark.сказать(who, Lines.РОЩА_ИДУ, this, роща.метки());
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.шаг = СажаетРощу.Шаг.ВЗЯТЬ;
        this.кончил = this.решено == null;
        this.назадНачат = false;
        this.начал = who.tickCount;
        this.посылка.сброс();
        this.сажалка.сброс();
        who.роща().отпустить();
        if (!this.кончил) {
            if (this.решено == СУНДУК_НЕ_НУЖЕН) {
                this.пошёл(who);
            } else {
                this.сундук.начать(who, this.решено);
                McFriend.LOGGER.info("Боря: роща — беру саженцы из сундука {}, с собой {}", this.решено.toShortString(), Роща.вМешке(who));
            }
        }

        this.решено = null;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.кончил && who.level() instanceof ServerLevel мир) {
            Роща var6 = who.роща();
            switch (this.шаг) {
                case ВЗЯТЬ:
                    ДоСундука.Итог итог = this.сундук.тик(мир, who, ящик -> Роща.взять(who, ящик, var6.надо(мир) - Роща.клетокВМешке(who)));
                    if (итог == ДоСундука.Итог.ИДЁТ) {
                        return;
                    }

                    if (итог != ДоСундука.Итог.НЕ_ДОШЁЛ && Роща.вМешке(who) != 0) {
                        this.пошёл(who);
                        break;
                    }

                    McFriend.LOGGER.info("Боря: роща — из сундука ничего не взял ({})", итог == ДоСундука.Итог.ГОТОВО ? "пусто" : "не дошёл");
                    this.кончил = true;
                    return;
                case ИДТИ:
                    BlockPos ц = var6.середина();
                    if (ц == null) {
                        this.назад();
                        return;
                    }

                    if (Math.hypot(who.getX() - (ц.getX() + 0.5), who.getZ() - (ц.getZ() + 0.5)) <= 8.0) {
                        if (this.посылка.идёт(who)) {
                            who.stop();
                        }

                        this.сажалка.начать(мир, who, var6);
                        this.шаг = СажаетРощу.Шаг.САЖАТЬ;
                        return;
                    }

                    if (who.tickCount - this.начал > 2400) {
                        McFriend.LOGGER.info("Боря: роща — до рощи не дошёл, несу саженцы назад");
                        this.назад();
                        return;
                    }

                    this.посылка.к(who, ц, Vec3.atBottomCenterOf(ц), 2.0);
                    break;
                case САЖАТЬ:
                    if (!this.сажалка.тик(мир, who, var6)) {
                        return;
                    }

                    McFriend.LOGGER.info("Боря: роща — посадил {}, саженцев с собой {}", this.сажалка.посадил(), Роща.вМешке(who));
                    var6.досадить(false);
                    if (Роща.вМешке(who) > 0) {
                        this.назад();
                    } else if (!who.запасБлоков().уСвоегоДома(who)) {
                        this.шаг = СажаетРощу.Шаг.ДОМОЙ;
                        this.домой.начать(who);
                    } else {
                        this.кончил = true;
                    }
                    break;
                case НАЗАД:
                    if (!this.назадНачат) {
                        HomeMemory.Дом дом = who.дом().дом();
                        BlockPos с = дом == null ? null : Роща.сундукСМестом(мир, who, дом);
                        if (с == null) {
                            this.кончил = true;
                            return;
                        }

                        this.сундук.начать(who, с);
                        this.назадНачат = true;
                    }

                    if (this.сундук.тик(мир, who, ящик -> Box.move(who.bag(), ящик, Роща::саженец, Integer.MAX_VALUE)) != ДоСундука.Итог.ИДЁТ) {
                        McFriend.LOGGER.info("Боря: роща — остаток в сундук, с собой {}", Роща.вМешке(who));
                        this.кончил = true;
                    }
                    break;
                case ДОМОЙ:
                    if (this.домой.тик(мир, who)) {
                        this.кончил = true;
                    }
            }
        }
    }

    private void назад() {
        this.шаг = СажаетРощу.Шаг.НАЗАД;
        this.назадНачат = false;
    }

    @Override
    public boolean done(BoryaEntity who) {
        if (!(!this.кончил && who.level() instanceof ServerLevel мир)) {
            return true;
        } else {
            return this.шаг != СажаетРощу.Шаг.ИДТИ && this.шаг != СажаетРощу.Шаг.САЖАТЬ
                ? false
                : Роща.пораБросить(мир, who) || Роща.льёт(мир, who.роща().середина());
        }
    }

    @Override
    public void end(BoryaEntity who) {
        Роща роща = who.роща();
        boolean перебили = !this.кончил && (this.шаг == СажаетРощу.Шаг.ИДТИ || this.шаг == СажаетРощу.Шаг.САЖАТЬ) && Роща.вМешке(who) > 0;
        if (перебили) {
            роща.досадить(true);
            McFriend.LOGGER.info("Боря: роща — посадку перебили, с собой {} саженцев: досажу потом", Роща.вМешке(who));
        }

        if (who.level() instanceof ServerLevel мир) {
            this.сундук.закрыть(мир);
            if (перебили && Роща.льёт(мир, роща.середина())) {
                роща.держать(мир.getGameTime());
            }

            this.смотрелВ = перебили ? -4611686018427387904L : мир.getGameTime();
        }

        this.сундук.стоп(who);
        if (this.посылка.идёт(who)) {
            who.stop();
        }

        this.сажалка.стоп(who);
        this.сажалка.сброс();
        this.домой.стоп(who);
        this.кончил = false;
        this.шаг = СажаетРощу.Шаг.ВЗЯТЬ;
    }

    @Override
    public String doing() {
        return this.шаг.name().toLowerCase(Locale.ROOT);
    }

    private enum Шаг {
        ВЗЯТЬ,
        ИДТИ,
        САЖАТЬ,
        НАЗАД,
        ДОМОЙ;
    }
}
