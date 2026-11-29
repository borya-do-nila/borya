package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class ДержитРыбу implements Task {
    static final int RANK = 11;
    static final int СМОТРЕТЬ = 60;
    static final int ГЛЯДЕТЬ = 40;
    static final int ДОВЕРНУТЬСЯ = 12;
    static final int ДОЛЬШЕ = 200;
    static final int ТЫ_КАЖДЫЕ = 10;
    static final int НЕ_ВОЗВРАЩАТЬСЯ = 40;
    static final float ПРИЩУР_СЕКУНД = 12.0F;
    private static final float ВЫПАДЕТ = 0.085F;
    private ДержитРыбу.Шаг шаг = ДержитРыбу.Шаг.СМОТРИТ;
    private ItemEntity рыба;
    private Player ты;
    private Vec3 рука;
    private Vec3 тыБыл;
    private int с;
    private final Посылка посылка = new Посылка();
    private int взялВ;
    private int смотритС;
    private int глядитС;
    private int неИдтиДо;
    private boolean кончил;

    @Override
    public String name() {
        return "рыба";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return switch (this.шаг) {
            case ИДЁТ -> "идёт к рыбе";
            case СМОТРИТ -> "смотрит на рыбу";
            case ГЛЯДИТ -> "держит рыбу, глядит на тебя";
            case ГОВОРИТ -> "«я в деле»";
        };
    }

    @Override
    public boolean claims(BoryaEntity who) {
        long сейчас = who.level().getGameTime();
        return who.рыба().естьПодарок(сейчас)
            ? Цветы.свободен(who) && !who.bubble().говорит()
            : who.tickCount >= this.неИдтиДо && who.рыба().ждёт(сейчас) && Follow.стоитСТобой(who) && лежит(who) != null;
    }

    private static ItemEntity лежит(BoryaEntity who) {
        ItemEntity e = who.брошеноМне(Рыба::рыба);
        return e != null && Рыба.рыба(e.getItem()) && !who.цветокМусор(e) && Pickup.лежит(e) && !Pickup.достаёт(who, e) && e.distanceTo(who) <= 8.0 ? e : null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.с = who.tickCount;
        this.кончил = false;
        this.ты = null;
        this.рука = null;
        this.тыБыл = null;
        if (who.рыба().естьПодарок(who.level().getGameTime())) {
            this.смотреть(who);
        } else {
            this.шаг = ДержитРыбу.Шаг.ИДЁТ;
            this.рыба = лежит(who);
            this.посылка.сброс();
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        switch (this.шаг) {
            case ИДЁТ:
                this.идёт(who);
                break;
            case СМОТРИТ:
                this.смотрит(who);
                break;
            case ГЛЯДИТ:
                this.глядит(who);
                break;
            case ГОВОРИТ:
                if (this.ты != null) {
                    Gaze.глазами(who, this.ты);
                }
        }
    }

    private void идёт(BoryaEntity who) {
        if (who.рыба().естьПодарок(who.level().getGameTime())) {
            this.смотреть(who);
        } else if (this.рыба != null && this.рыба.isAlive()) {
            if (this.тыПошёл(who)) {
                this.неИдтиДо = who.tickCount + 40;
                this.кончил = true;
            } else {
                Gaze.глазами(who, this.рыба);
                if (Pickup.достаёт(who, this.рыба)) {
                    who.stop();
                } else {
                    this.посылка.к(who, this.рыба.blockPosition(), this.рыба.position(), 1.5);
                }
            }
        }
    }

    private boolean тыПошёл(BoryaEntity who) {
        if (this.рыба.getOwner() instanceof Player бросил && (who.tickCount - this.с) % 10 == 0) {
            Vec3 где = бросил.position();
            boolean пошёл = this.тыБыл != null && где.distanceTo(this.тыБыл) > 0.5;
            this.тыБыл = где;
            return пошёл;
        } else {
            return false;
        }
    }

    private void смотреть(BoryaEntity who) {
        who.stop();
        Рыба.Подарок подарок = who.рыба().подарок();
        this.шаг = ДержитРыбу.Шаг.СМОТРИТ;
        this.ты = подарок.от();
        this.взялВ = who.tickCount;
        this.смотритС = -1;
        who.setItemSlot(EquipmentSlot.OFFHAND, подарок.что().copyWithCount(1));
        who.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
        who.рыба().забыть();
        this.рука = гдеРука(who);
        who.eyes().смотреть(this.рука, false);
        who.eyes().выходка(3, 12.0F);
        McFriend.LOGGER.info("Боря: держу рыбу, смотрю на неё");
    }

    private static Vec3 гдеРука(BoryaEntity who) {
        float угол = who.yBodyRot * (float) (Math.PI / 180.0);
        double вперёд = 0.55;
        double влево = 0.3;
        return new Vec3(
            who.getX() - Mth.sin(угол) * вперёд + Mth.cos(угол) * влево,
            who.getY() + who.getBbHeight() * 0.58,
            who.getZ() + Mth.cos(угол) * вперёд + Mth.sin(угол) * влево
        );
    }

    private void смотрит(BoryaEntity who) {
        if (this.смотритС < 0) {
            if (!who.eyes().наЦели() && who.tickCount - this.взялВ < 12) {
                return;
            }

            this.смотритС = who.tickCount;
        }

        if (who.tickCount - this.смотритС >= 60) {
            Gaze.отпустить(who, this.рука);
            if (this.ты != null && this.ты.isAlive() && this.ты.level() == who.level()) {
                this.шаг = ДержитРыбу.Шаг.ГЛЯДИТ;
                this.глядитС = who.tickCount;
                who.eyes().смотреть(this.ты);
            } else {
                this.сказать(who);
            }
        }
    }

    private void глядит(BoryaEntity who) {
        Gaze.глазами(who, this.ты);
        if (who.tickCount - this.глядитС >= 40) {
            this.сказать(who);
        }
    }

    private void сказать(BoryaEntity who) {
        if (!Remark.сказать(who, Lines.РЫБА_В_ДЕЛЕ, this)) {
            McFriend.LOGGER.info("Боря: рыба, «я в деле» сказать не вышло");
            this.кончил = true;
        } else {
            McFriend.LOGGER.info("Боря: рыба — «я в деле»");
            this.шаг = ДержитРыбу.Шаг.ГОВОРИТ;
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        if (this.кончил) {
            return true;
        }

        return switch (this.шаг) {
            case ИДЁТ -> !who.рыба().естьПодарок(who.level().getGameTime())
                && (this.рыба == null || !this.рыба.isAlive() || who.tickCount - this.с > 200 || this.рыба.distanceTo(who) > 12.0);
            case СМОТРИТ, ГЛЯДИТ -> false;
            case ГОВОРИТ -> !who.bubble().моя(this);
        };
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.шаг == ДержитРыбу.Шаг.ИДЁТ) {
            who.stop();
            Gaze.отпустить(who, this.рыба);
        }

        who.рыба().забыть();
        if (this.шаг != ДержитРыбу.Шаг.ИДЁТ) {
            who.eyes().погасить(3);
        }

        убратьИзРуки(who);
        Gaze.отпустить(who, this.рука);
        Gaze.отпустить(who, this.ты);
        this.рыба = null;
        this.ты = null;
        this.рука = null;
    }

    public static void убратьИзРуки(BoryaEntity who) {
        ItemStack в = who.getOffhandItem();
        if (!в.isEmpty() && Рыба.рыба(в)) {
            who.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            who.setDropChance(EquipmentSlot.OFFHAND, 0.085F);
        }
    }

    private enum Шаг {
        ИДЁТ,
        СМОТРИТ,
        ГЛЯДИТ,
        ГОВОРИТ;
    }
}
