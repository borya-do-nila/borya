package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Escape;
import net.donila.friend.move.Route;
import net.donila.friend.move.Стройка;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Уступает implements Task {
    static final int RANK = 11;
    public static final int БЛИЖЕ = 2;
    static final int ВНИЗ = 2;
    static final int ВВЕРХ = 1;
    static final int ОТОЙТИ = 3;
    static final long ПОМНИТ = 200L;
    static final int ОБЗОР = 16;
    static final double ПОВЕРНУЛСЯ = 30.0;
    static final int ГЛЯДИТ_ТИКОВ = 20;
    static final int ПЯТИТСЯ_ТИКОВ = 80;
    static final long СЧЁТ_ПОМНИТ = 1200L;
    static final int РАЗ_ОТ = 3;
    static final int РАЗ_ДО = 5;
    static final int ПОДАЛЬШЕ = 8;
    static final int ИДЁТ_ТИКОВ = 200;
    private Уступает.Шаг шаг = Уступает.Шаг.ГЛЯДИТ;
    private boolean кончил;
    private int тиков;
    private Vec3 точка;
    private BlockPos новый;
    private boolean целился;
    private BlockPos клетка;
    private long смотрелВ;
    private int раз;
    private long разВ;
    private int нужноРаз;
    private int поход = -1;

    @Override
    public String name() {
        return "уступает";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return this.шаг.словами;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) {
            return !this.кончил;
        }

        if (who.level() instanceof ServerLevel мир && !who.isSleeping() && !who.вОбмороке() && !who.ordered() && who.tasks().безДела()) {
            long сейчас = мир.getGameTime();
            if (this.смотрелВ == 0L) {
                this.смотрелВ = сейчас;
                return false;
            }

            long сЧего = Math.max(this.смотрелВ, сейчас - 200L);
            this.смотрелВ = сейчас;
            if (who.целишьсяВ() != null && who.целишьсяКогда() >= сЧего) {
                this.новый = who.целишьсяВ();
                this.клетка = this.новый;
                this.целился = true;
                return true;
            }

            if (who.тесно()) {
                return false;
            }

            if (who.сломалГде() != null && who.сломалКогда() >= сЧего && наЕгоВысоте(who, who.сломалГде())) {
                this.новый = who.сломалГде();
                this.клетка = this.новый;
                this.целился = false;
                return true;
            }

            List<BlockPos> новые = new ArrayList<>(Placed.of(мир).свежие(who.blockPosition(), 2, сЧего));
            новые.removeIf(блок -> !наЕгоВысоте(who, блок));
            if (новые.isEmpty()) {
                return false;
            }

            this.новый = новые.get(новые.size() - 1);
            this.клетка = null;
            this.целился = false;
            return true;
        } else {
            return false;
        }
    }

    static boolean наЕгоВысоте(BoryaEntity who, BlockPos блок) {
        int выше = блок.getY() - who.getBlockY();
        return выше >= -2 && выше <= 1;
    }

    @Override
    public void begin(BoryaEntity who) {
        long сейчас = who.level().getGameTime();
        this.кончил = false;
        this.шаг = Уступает.Шаг.ГЛЯДИТ;
        this.тиков = 0;
        this.поход = -1;
        who.stop();
        who.крадётся(true);
        Player ты = this.целился ? who.level().getNearestPlayer(who, 8.0) : null;
        this.точка = ты != null ? ты.getEyePosition() : Vec3.atCenterOf(this.новый);
        who.eyes().смотреть(this.точка, false);
        if (this.нужноРаз == 0 || сейчас - this.разВ > 1200L) {
            this.раз = 0;
            this.нужноРаз = 3 + who.getRandom().nextInt(3);
        }

        this.раз++;
        this.разВ = сейчас;
        McFriend.LOGGER
            .info(
                "Боря: мешаю строить — {} {}, пятюсь, {}-й раз из {}",
                this.целился ? "ты целишься в мою клетку" : (this.клетка != null ? "ты сломал блок" : "твой блок"),
                this.новый.toShortString(),
                this.раз,
                this.нужноРаз
            );
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel мир)) {
            this.кончил = true;
        } else {
            this.тиков++;
            switch (this.шаг) {
                case ГЛЯДИТ:
                    who.eyes().смотреть(this.точка, false);
                    if (Gaze.вбокДо(who, this.точка) <= 30.0 || this.тиков >= 20) {
                        this.шаг = Уступает.Шаг.ПЯТИТСЯ;
                        this.тиков = 0;
                    }
                    break;
                case ПЯТИТСЯ:
                    Стройка стройка = this.стройка(мир, who);
                    if (стройка.body(who.blockPosition()) >= 3) {
                        this.отошёл(who, мир, стройка);
                    } else if ((this.тиков > 80 || !Fear.шагНазад(who, this.точка)) && !this.пойти(who, мир, стройка, 3, Уступает.Шаг.ОБХОДИТ)) {
                        this.кончил = true;
                    }
                    break;
                case ОБХОДИТ:
                    if (who.trip() != this.поход || this.тиков > 200) {
                        this.отошёл(who, мир, this.стройка(мир, who));
                    }
                    break;
                case ПОДАЛЬШЕ:
                    if (who.trip() != this.поход || this.тиков > 200) {
                        this.кончил = true;
                    }
            }
        }
    }

    private void отошёл(BoryaEntity who, ServerLevel мир, Стройка стройка) {
        if (this.раз >= this.нужноРаз && !who.switched("ходить за мной") && !who.тесно() && this.пойти(who, мир, стройка, 8, Уступает.Шаг.ПОДАЛЬШЕ)) {
            McFriend.LOGGER.info("Боря: мешаю строить — пятился {} раз, ухожу подальше", this.раз);
            this.раз = 0;
            this.нужноРаз = 0;
        } else {
            this.кончил = true;
        }
    }

    private boolean пойти(BoryaEntity who, ServerLevel мир, Стройка стройка, int докуда, Уступает.Шаг какой) {
        Route куда = Escape.find(мир, who.blockPosition(), who.body(), стройка, докуда);
        if (куда.moves().isEmpty()) {
            return false;
        } else {
            BlockPos конец = куда.moves().get(куда.moves().size() - 1).to();
            if (стройка.body(конец) >= докуда && who.sendTo(конец)) {
                who.крадётся(false);
                who.eyes().отпустить();
                this.шаг = какой;
                this.тиков = 0;
                this.поход = who.trip();
                return true;
            } else {
                return false;
            }
        }
    }

    private Стройка стройка(ServerLevel мир, BoryaEntity who) {
        List<BlockPos> блоки = new ArrayList<>(Placed.of(мир).свежие(who.blockPosition(), 16, мир.getGameTime() - 200L));
        блоки.removeIf(блок -> !наЕгоВысоте(who, блок));
        if (this.клетка != null) {
            блоки.add(this.клетка);
        }

        return new Стройка(блоки);
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.поход >= 0 && who.trip() == this.поход) {
            who.stop();
        }

        who.крадётся(false);
        who.eyes().отпустить();
        this.кончил = false;
        this.поход = -1;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }

    private enum Шаг {
        ГЛЯДИТ("глядит, что там"),
        ПЯТИТСЯ("пятится"),
        ОБХОДИТ("обходит"),
        ПОДАЛЬШЕ("уходит подальше");

        final String словами;

        Шаг(String словами) {
            this.словами = словами;
        }
    }
}
