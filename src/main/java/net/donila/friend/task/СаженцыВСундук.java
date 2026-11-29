package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

public final class СаженцыВСундук implements Task {
    static final int RANK = 1;
    public static final String ИМЯ = "кладёт саженцы в сундук";
    static final int СМОТРЕТЬ_КАЖДЫЕ = 40;
    private BlockPos решено;
    private boolean кончил;
    private long смотрелВ = -4611686018427387904L;
    private final ДоСундука сундук = new ДоСундука();

    @Override
    public String name() {
        return "кладёт саженцы в сундук";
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
            boolean следом = роща.держит(сейчас);
            if (сейчас - this.смотрелВ < 40L && !следом) {
                return this.решено != null;
            } else {
                this.смотрелВ = сейчас;
                this.решено = null;
                HomeMemory.Дом дом = who.дом().дом();
                if (дом == null || Роща.вМешке(who) == 0 || !следом && !who.запасБлоков().уСвоегоДома(who)) {
                    return false;
                } else if (!роща.досадитьЕщё(мир) && !роща.пораСажать(мир, who)) {
                    this.решено = Роща.сундукСМестом(мир, who, дом);
                    return this.решено != null;
                } else {
                    return false;
                }
            }
        } else {
            return false;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.решено == null;
        who.роща().отпустить();
        if (!this.кончил) {
            this.сундук.начать(who, this.решено);
            McFriend.LOGGER.info("Боря: роща — несу {} саженцев в сундук {}", Роща.вМешке(who), this.решено.toShortString());
        }

        this.решено = null;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.кончил && who.level() instanceof ServerLevel мир) {
            ДоСундука.Итог итог = this.сундук.тик(мир, who, ящик -> Box.move(who.bag(), ящик, Роща::саженец, Integer.MAX_VALUE));
            if (итог != ДоСундука.Итог.ИДЁТ) {
                McFriend.LOGGER
                    .info("Боря: роща — саженцы в сундук: {}, с собой осталось {}", итог == ДоСундука.Итог.ГОТОВО ? "положил" : "не дошёл", Роща.вМешке(who));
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
        if (who.level() instanceof ServerLevel мир) {
            this.сундук.закрыть(мир);
            this.смотрелВ = мир.getGameTime();
        }

        this.сундук.стоп(who);
        this.кончил = false;
    }

    @Override
    public String doing() {
        return this.сундук.сундук() == null ? "" : "к сундуку " + this.сундук.сундук().toShortString();
    }
}
