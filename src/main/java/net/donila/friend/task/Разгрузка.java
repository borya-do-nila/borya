package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

public final class Разгрузка implements Task {
    static final int RANK = 1;
    static final int СМОТРЕТЬ_КАЖДЫЕ = 20;
    static final int НЕТ_СУНДУКА = 180;
    static final double ДАЛЬ = 64.0;
    private final КСундуку поход = new КСундуку(64.0);
    private BlockPos решено;
    private long смотрелВ = -4611686018427387904L;
    private boolean кончил;

    @Override
    public String name() {
        return "кладёт лишнее в сундук";
    }

    @Override
    public String doing() {
        return this.поход.сундук() == null ? "" : "сундук " + this.поход.сундук().toShortString();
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

        if (!who.ordered() && !who.isSleeping() && !who.isInWater() && !who.вОбмороке() && who.level() instanceof ServerLevel мир) {
            Task сейчас = who.tasks().current();
            if (сейчас != null && !(сейчас instanceof NothingToDo) && !(сейчас instanceof HomeIdle)) {
                return false;
            }

            long t = мир.getGameTime();
            if (t - this.смотрелВ < 20L) {
                return this.решено != null;
            }

            this.смотрелВ = t;
            this.решено = null;
            if (who.дом().дом() != null && who.запасБлоков().уСвоегоДома(who) && Лишнее.мест(who) >= 9) {
                this.решено = who.инвентарь().сундук(who, мир, 64.0);
                if (this.решено == null) {
                    this.смотрелВ = t + 180L;
                }

                return this.решено != null;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        long сейчас = who.level().getGameTime();
        if (this.решено == null) {
            this.кончил = true;
        } else {
            McFriend.LOGGER.info("Боря: инвентарь — лишнего {} мест, несу в сундук {}", Лишнее.мест(who), this.решено.toShortString());
            this.поход.начать(who, this.решено, сейчас);
            this.решено = null;
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.кончил && who.level() instanceof ServerLevel мир) {
            long var5 = мир.getGameTime();
            switch (this.поход.тик(who, мир, var5)) {
                case ИДЁТ:
                default:
                    break;
                case ГОТОВО:
                    this.кончил = true;
                    break;
                case НЕ_ДОШЁЛ:
                    who.инвентарь().неДошёл(var5);
                    this.кончил = true;
            }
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

        if (this.поход.положено > 0) {
            who.инвентарь().разгрузился();
        }

        this.поход.положено = 0;
        this.смотрелВ = who.level().getGameTime();
    }
}
