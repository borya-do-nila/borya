package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

public final class Разгрузиться implements Task {
    static final int RANK = 12;
    static final int СМОТРЕТЬ_КАЖДЫЕ = 20;
    static final double НАЗАД_ДАЛЬШЕ_НЕТ = 64.0;
    static final long ПЕРЕРЫВ_ЗА_МНОЙ = 600L;
    private КСундуку поход = new КСундуку(64.0);
    private Разгрузиться.Шаг шаг;
    private BlockPos решено;
    private Инвентарь.Запрос решёнЗапрос;
    private boolean кнопка;
    private boolean заМной;
    private ItemEntity вещь;
    private long смотрелВ = -4611686018427387904L;
    private long закончилЗаМнойВ = -4611686018427387904L;
    private boolean кончил;

    @Override
    public String name() {
        return "идёт разгрузиться";
    }

    @Override
    public String doing() {
        return this.шаг == Разгрузиться.Шаг.НАЗАД ? "назад за вещью" : (this.поход.сундук() == null ? "" : "к сундуку " + this.поход.сундук().toShortString());
    }

    @Override
    public int rank() {
        return 12;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) {
            return !this.кончил;
        }

        if (!who.ordered() && !who.isSleeping() && !who.isInWater() && !who.вОбмороке() && who.level() instanceof ServerLevel мир) {
            Task var8 = who.tasks().current();
            long t = мир.getGameTime();
            Инвентарь.Запрос з = who.инвентарь().запрос();
            if (з != null && t - з.когда() <= 40L && прерываю(var8)) {
                BlockPos сундук = who.инвентарь().сундук(who, мир, з.даль());
                if (сундук != null) {
                    this.решено = сундук;
                    this.решёнЗапрос = з;
                    return true;
                }
            }

            if (!who.switched("ходить за мной") || !(var8 instanceof Follow) || t - this.закончилЗаМнойВ < 600L) {
                return false;
            }

            if (t - this.смотрелВ < 20L) {
                return false;
            }

            this.смотрелВ = t;
            if (Лишнее.забит(who) && Лишнее.мест(who) != 0) {
                BlockPos сундук = who.инвентарь().сундук(who, мир, 32.0);
                if (сундук == null) {
                    this.смотрелВ = t + 80L;
                    return false;
                } else {
                    this.решено = сундук;
                    this.решёнЗапрос = null;
                    return true;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private static boolean прерываю(Task сейчас) {
        return сейчас == null
            || сейчас instanceof Wood
            || сейчас instanceof Поесть
            || сейчас instanceof ПодбираетРуду
            || сейчас instanceof Follow
            || сейчас instanceof NothingToDo
            || сейчас instanceof HomeIdle
            || сейчас instanceof УВхода;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        this.шаг = Разгрузиться.Шаг.К_СУНДУКУ;
        long сейчас = who.level().getGameTime();
        if (this.решено == null) {
            this.кончил = true;
        } else {
            Инвентарь.Запрос з = this.решёнЗапрос;
            this.заМной = з == null;
            this.кнопка = з == null || з.кнопка();
            this.вещь = з == null ? null : з.вещь();
            this.поход = new КСундуку(з == null ? 32.0 : з.даль());
            this.поход.начать(who, this.решено, сейчас);
            who.инвентарь().снятьЗапрос();
            who.hurry(this.кнопка);
            Player ты = Инвентарь.ты(who);
            if (ты != null && !who.злится()) {
                who.ответить(this.кнопка ? Lines.ИНВ_ДОГОНЮ : Lines.ИНВ_ДОМОЙ, ты);
            }

            McFriend.LOGGER
                .info(
                    "Боря: инвентарь — иду разгрузиться в сундук {}{}{}",
                    this.решено.toShortString(),
                    this.кнопка ? ", с «Иди за мной» — потом догоню" : "",
                    this.вещь == null ? "" : ", потом назад за " + this.вещь.getItem().getHoverName().getString()
                );
            this.решено = null;
            this.решёнЗапрос = null;
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.кончил && who.level() instanceof ServerLevel мир) {
            long var5 = мир.getGameTime();
            if (this.шаг == Разгрузиться.Шаг.К_СУНДУКУ) {
                switch (this.поход.тик(who, мир, var5)) {
                    case ИДЁТ:
                    default:
                        break;
                    case ГОТОВО:
                        this.назад(who, var5);
                        break;
                    case НЕ_ДОШЁЛ:
                        who.инвентарь().неДошёл(var5);
                        this.кончил = true;
                }
            } else if (this.вещь != null && this.вещь.isAlive()) {
                Gaze.глазами(who, this.вещь);
                if (Pickup.достаёт(who, this.вещь)) {
                    this.поход.стоп(who);
                    who.притянуть(this.вещь);
                    this.кончил = true;
                } else {
                    if (!this.поход.подойти(who, this.вещь.blockPosition(), 1.2) && this.поход.неВышло(var5)) {
                        McFriend.LOGGER.info("Боря: инвентарь — назад к {} не дошёл, дело найдёт само", this.вещь.getItem().getHoverName().getString());
                        this.кончил = true;
                    }
                }
            } else {
                this.кончил = true;
            }
        }
    }

    private void назад(BoryaEntity who, long сейчас) {
        if (this.вещь != null && this.вещь.isAlive() && !(this.вещь.distanceTo(who) > 64.0)) {
            this.шаг = Разгрузиться.Шаг.НАЗАД;
            this.поход.заново(сейчас);
        } else {
            this.кончил = true;
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }

    @Override
    public void end(BoryaEntity who) {
        this.поход.стоп(who);
        if (who.level() instanceof ServerLevel мир) {
            this.поход.закрыть(мир);
        }

        if (this.вещь != null) {
            Gaze.отпустить(who, this.вещь);
        }

        if (this.поход.положено > 0) {
            who.инвентарь().разгрузился();
        }

        if (this.заМной) {
            this.закончилЗаМнойВ = who.level().getGameTime();
        }

        who.hurry(false);
        this.поход.положено = 0;
        this.вещь = null;
        this.шаг = null;
    }

    private enum Шаг {
        К_СУНДУКУ,
        НАЗАД;
    }
}
