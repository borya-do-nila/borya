package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class Цветок implements Task {
    static final int RANK = 11;
    static final int СМОТРЕТЬ = 10;
    static final int ДОВЕРНУТЬСЯ = 12;
    static final int ДОЛЬШЕ = 200;
    static final int ТЫ_КАЖДЫЕ = 10;
    static final int НЕ_ВОЗВРАЩАТЬСЯ = 40;
    private static final float ВЫПАДЕТ = 0.085F;
    private Цветок.Шаг шаг = Цветок.Шаг.СМОТРИТ;
    private ItemEntity цветок;
    private Player ты;
    private Vec3 рука;
    private Vec3 тыБыл;
    private int с;
    private final Посылка посылка = new Посылка();
    private int взялВ;
    private int смотритС;
    private int неИдтиДо;
    private boolean кончил;

    @Override
    public String name() {
        return "цветок";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return switch (this.шаг) {
            case ИДЁТ -> "идёт к цветку";
            case СМОТРИТ -> "смотрит на цветок";
            case ГОВОРИТ -> "говорит про цветок";
        };
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.цветы().ждёт(who.level().getGameTime())
            ? Цветы.свободен(who) && !who.bubble().говорит()
            : who.tickCount >= this.неИдтиДо && Follow.стоитСТобой(who) && лежит(who) != null;
    }

    private static ItemEntity лежит(BoryaEntity who) {
        ItemEntity e = who.брошеноМне(s -> Цветы.вид(s) != null);
        return e != null && Цветы.вид(e.getItem()) != null && !who.цветокМусор(e) && Pickup.лежит(e) && !Pickup.достаёт(who, e) && e.distanceTo(who) <= 8.0
            ? e
            : null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.с = who.tickCount;
        this.кончил = false;
        this.ты = null;
        this.рука = null;
        this.тыБыл = null;
        if (who.цветы().ждёт(who.level().getGameTime())) {
            this.смотреть(who);
        } else {
            this.шаг = Цветок.Шаг.ИДЁТ;
            this.цветок = лежит(who);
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
            case ГОВОРИТ:
                if (this.ты != null) {
                    Gaze.глазами(who, this.ты);
                }
        }
    }

    private void идёт(BoryaEntity who) {
        if (who.цветы().ждёт(who.level().getGameTime())) {
            this.смотреть(who);
        } else if (this.цветок != null && this.цветок.isAlive()) {
            if (this.тыПошёл(who)) {
                this.неИдтиДо = who.tickCount + 40;
                this.кончил = true;
            } else {
                Gaze.глазами(who, this.цветок);
                if (Pickup.достаёт(who, this.цветок)) {
                    who.stop();
                } else {
                    this.посылка.к(who, this.цветок.blockPosition(), this.цветок.position(), 1.5);
                }
            }
        }
    }

    private boolean тыПошёл(BoryaEntity who) {
        if (this.цветок.getOwner() instanceof Player бросил && (who.tickCount - this.с) % 10 == 0) {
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
        Цветы.Подарок первый = who.цветы().первый();
        this.шаг = Цветок.Шаг.СМОТРИТ;
        this.ты = первый.от();
        this.взялВ = who.tickCount;
        this.смотритС = -1;
        this.вРуку(who, первый.что());
        this.рука = гдеРука(who);
        who.eyes().смотреть(this.рука, false);
    }

    private void вРуку(BoryaEntity who, ItemStack что) {
        who.setItemSlot(EquipmentSlot.OFFHAND, что.copyWithCount(1));
        who.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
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

        if (who.tickCount - this.смотритС >= 10) {
            this.сказать(who);
        }
    }

    private void сказать(BoryaEntity who) {
        Цветы цветы = who.цветы();
        if (!цветы.ждёт(who.level().getGameTime())) {
            this.кончил = true;
        } else {
            ResourceLocation запасное = цветы.первый().вид();
            Цветы.Выбор выбор = цветы.выбрать(who);
            if (выбор == null) {
                this.лицо(who, запасное);
            } else {
                this.вРуку(who, выбор.вРуке());
                if (this.ты != null) {
                    who.eyes().смотреть(this.ты);
                }

                if (!Remark.сказать(who, выбор.вид(), this, выбор.есть())) {
                    McFriend.LOGGER.info("Боря: цветок, сказать не вышло: {}", выбор.вид().getPath());
                    this.лицо(who, запасное);
                } else {
                    цветы.сказал(who, выбор);
                    this.шаг = Цветок.Шаг.ГОВОРИТ;
                }
            }
        }
    }

    private void лицо(BoryaEntity who, ResourceLocation вид) {
        who.цветы().забыть();
        who.eyes().выходка(Цветы.лицо(вид), 1.5F);
        this.кончил = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        if (this.кончил) {
            return true;
        }

        return switch (this.шаг) {
            case ИДЁТ -> !who.цветы().ждёт(who.level().getGameTime())
                && (this.цветок == null || !this.цветок.isAlive() || who.tickCount - this.с > 200 || this.цветок.distanceTo(who) > 12.0);
            case СМОТРИТ -> false;
            case ГОВОРИТ -> !who.bubble().моя(this);
        };
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.шаг == Цветок.Шаг.ИДЁТ) {
            who.stop();
            Gaze.отпустить(who, this.цветок);
        }

        who.цветы().забыть();
        убратьИзРуки(who);
        Gaze.отпустить(who, this.рука);
        Gaze.отпустить(who, this.ты);
        this.цветок = null;
        this.ты = null;
        this.рука = null;
    }

    public static void убратьИзРуки(BoryaEntity who) {
        if (who.getOffhandItem().is(ItemTags.FLOWERS)) {
            who.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            who.setDropChance(EquipmentSlot.OFFHAND, 0.085F);
        }
    }

    private enum Шаг {
        ИДЁТ,
        СМОТРИТ,
        ГОВОРИТ;
    }
}
