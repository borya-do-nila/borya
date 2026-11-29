package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class Инструмент implements Task {
    static final int RANK = 11;
    private static final float ВЫПАДЕТ = 0.085F;
    private Инструмент.Шаг шаг = Инструмент.Шаг.СМОТРИТ;
    private Player ты;
    private Vec3 рука;
    private ItemStack былоВЛевой = ItemStack.EMPTY;
    private boolean держит;
    private int взялВ;
    private int смотритС;
    private boolean кинул;
    private boolean кончил;
    private Инструменты.Выбор выбор;

    @Override
    public String name() {
        return "инструмент";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        if (this.шаг == Инструмент.Шаг.СМОТРИТ) {
            return "смотрит, что дали";
        } else {
            return this.выбор != null && this.выбор.держи() ? (this.кинул ? "отдал" : "говорит и отдаёт") : "говорит про инструмент";
        }
    }

    @Override
    public boolean claims(BoryaEntity who) {
        Инструменты м = who.снаряжение().инструменты();
        return м.ждётРуку(who) && (м.свободен(who) || who.tasks().current() instanceof Инструмент) && !who.bubble().говорит();
    }

    @Override
    public void begin(BoryaEntity who) {
        Инструменты м = who.снаряжение().инструменты();
        this.шаг = Инструмент.Шаг.СМОТРИТ;
        this.кончил = false;
        this.кинул = false;
        this.выбор = null;
        this.ты = null;
        this.рука = null;
        this.держит = false;
        this.былоВЛевой = ItemStack.EMPTY;
        Инструменты.Выбор пока = м.выбрать(who, Инструменты.Режим.РУКА);
        if (пока != null && пока.вид() != null && !пока.вРуке().isEmpty()) {
            who.stop();
            this.ты = пока.от();
            this.взялВ = who.tickCount;
            this.смотритС = -1;
            this.былоВЛевой = who.getOffhandItem();
            this.вРуку(who, пока.вРуке());
            who.показывать(true);
            this.рука = гдеРука(who);
            who.eyes().смотреть(this.рука, false);
        } else {
            м.безРуки(who, Инструменты.Режим.БЕЗ_РУКИ);
            this.кончил = true;
        }
    }

    private void вРуку(BoryaEntity who, ItemStack что) {
        who.setItemSlot(EquipmentSlot.OFFHAND, что.copyWithCount(1));
        who.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
        this.держит = true;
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

    @Override
    public void tick(BoryaEntity who) {
        if (this.шаг != Инструмент.Шаг.ГОВОРИТ) {
            if (this.смотритС < 0) {
                if (!who.eyes().наЦели() && who.tickCount - this.взялВ < 12) {
                    return;
                }

                this.смотритС = who.tickCount;
            }

            if (who.tickCount - this.смотритС >= 10) {
                this.сказать(who);
            }
        } else {
            if (this.выбор.держи() && !this.кинул && (who.bubble().чья() == this && кусокСДержи(who) || !who.bubble().моя(this))) {
                this.кинуть(who);
            }

            if (this.ты != null && (!this.выбор.смотретьНаВещь() || this.кинул)) {
                Gaze.глазами(who, this.ты);
            }
        }
    }

    private static boolean кусокСДержи(BoryaEntity who) {
        String текст = who.bubble().текст();
        return текст != null && текст.toLowerCase(Locale.ROOT).contains("держи");
    }

    private void сказать(BoryaEntity who) {
        Инструменты м = who.снаряжение().инструменты();
        this.выбор = м.выбрать(who, Инструменты.Режим.РУКА);
        if (this.выбор == null) {
            this.кончил = true;
        } else {
            м.принять(who, this.выбор, Инструменты.Режим.РУКА);
            if (this.выбор.вид() == null) {
                this.кинуть(who);
                this.кончил = true;
            } else {
                if (!this.выбор.вРуке().isEmpty() && !ItemStack.isSameItemSameComponents(who.getOffhandItem(), this.выбор.вРуке())) {
                    this.вРуку(who, this.выбор.вРуке());
                }

                who.показывать(true);
                if (this.выбор.смотретьНаВещь()) {
                    who.смотретьПокаГоворит(this.рука, this);
                } else if (this.ты != null) {
                    who.eyes().смотреть(this.ты);
                }

                if (!Remark.сказать(who, this.выбор.вид(), this, this.выбор.метки())) {
                    this.кинуть(who);
                    this.кончил = true;
                } else {
                    this.шаг = Инструмент.Шаг.ГОВОРИТ;
                }
            }
        }
    }

    private void кинуть(BoryaEntity who) {
        this.кинул = true;
        this.убратьИзРуки(who);
        if (this.выбор != null && !this.выбор.обратно().isEmpty()) {
            who.swing(InteractionHand.OFF_HAND);
            who.снаряжение().инструменты().кинуть(who, this.выбор);
        }
    }

    private void убратьИзРуки(BoryaEntity who) {
        if (this.держит) {
            this.держит = false;
            who.показывать(false);
            who.setItemSlot(EquipmentSlot.OFFHAND, this.былоВЛевой);
            who.setDropChance(EquipmentSlot.OFFHAND, 0.085F);
            this.былоВЛевой = ItemStack.EMPTY;
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || this.шаг == Инструмент.Шаг.ГОВОРИТ && !who.bubble().моя(this);
    }

    @Override
    public void end(BoryaEntity who) {
        if (!this.кинул && this.выбор != null) {
            this.кинуть(who);
        }

        this.убратьИзРуки(who);
        Gaze.отпустить(who, this.рука);
        Gaze.отпустить(who, this.ты);
        this.ты = null;
        this.рука = null;
        this.выбор = null;
    }

    private enum Шаг {
        СМОТРИТ,
        ГОВОРИТ;
    }
}
