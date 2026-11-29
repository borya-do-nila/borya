package net.donila.friend.meter;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Faint;
import net.minecraft.nbt.CompoundTag;

public final class Tiredness {
    public static final double КОПАТЬ = 2.0;
    public static final double СТРОИТЬ = 1.5;
    public static final double ПЛЫТЬ = 1.5;
    public static final double БЕЖАТЬ = 1.1;
    public static final double ГОЛОДЕН = 1.2;
    public static final double ОЧЕНЬ_ГОЛОДЕН = 2.0;
    public static final double НОЧЬ_ТИКОВ = 10918.0;
    public static final double ЗА_ТИК_СНА = 9.159186664224216E-4;
    public static final double УСТАЛ = 3.0;
    public static final double БЕЗ_СИЛ = 1.0;
    public static final double ОТДОХНУЛ = 5.0;
    private double отнялГолод;
    private long былДень = -1L;
    private boolean отдыхает;
    private boolean отказалЗаМной;

    public void tick(BoryaEntity who) {
        Meter энергия = who.meters().get("энергия");
        if (энергия != null) {
            long день = who.level().getDayTime();
            long прошло = this.былДень < 0L ? 1L : день - this.былДень;
            this.былДень = день;
            if (энергия.value() <= 1.0) {
                this.отдыхает = true;
            } else if (энергия.value() >= 5.0) {
                this.отдыхает = false;
                this.отказалЗаМной = false;
            }

            if (Faint.лежит(who)) {
                энергия.speed(0.0);
                энергия.add(8.333333333333334E-4);
                if (прошло > 400L && энергия.value() < 3.0) {
                    энергия.set(3.0);
                }
            } else if (who.вОбмороке()) {
                энергия.speed(0.0);
            } else if (who.isSleeping()) {
                long спал = Math.max(1L, прошло);
                энергия.speed(0.0);
                энергия.add(9.159186664224216E-4 * спал);
                if (who.getHealth() < who.getMaxHealth()) {
                    who.heal((float)(who.getMaxHealth() * (float)спал / 10918.0));
                }
            } else {
                double работа = 1.0;
                if (who.копаетСейчас() || who.дерётсяСейчас()) {
                    работа = Math.max(работа, 2.0);
                }

                if (who.кладётСейчас()) {
                    работа = Math.max(работа, 1.5);
                }

                if (who.isInWater() && who.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4) {
                    работа = Math.max(работа, 1.5);
                }

                if (who.isSprinting()) {
                    работа = Math.max(работа, 1.1);
                }

                double сытость = who.meters().value("сытость");
                double голод = сытость < 2.0 ? 2.0 : (сытость < 5.0 ? 1.2 : 1.0);
                энергия.speed(работа * голод);
                if (энергия.value() > энергия.min()) {
                    this.отнялГолод = this.отнялГолод + энергия.perMinute() * работа * (голод - 1.0) / 1200.0;
                }
            }
        }
    }

    public void поел(BoryaEntity who) {
        Meter энергия = who.meters().get("энергия");
        if (энергия != null && this.отнялГолод > 0.0) {
            энергия.add(this.отнялГолод);
        }

        this.отнялГолод = 0.0;
    }

    public double отнялГолод() {
        return this.отнялГолод;
    }

    public static boolean устал(BoryaEntity who) {
        return who.meters().value("энергия") < 3.0;
    }

    public static boolean безСил(BoryaEntity who) {
        return who.meters().value("энергия") <= 1.0;
    }

    public static boolean отдыхает(BoryaEntity who) {
        return безСил(who) || who.усталость().отдыхает && who.meters().value("энергия") < 5.0;
    }

    public static boolean шагом(BoryaEntity who) {
        return устал(who) || отдыхает(who);
    }

    public boolean отказалЗаМной() {
        return this.отказалЗаМной;
    }

    public void отказалЗаМной(boolean отказал) {
        this.отказалЗаМной = отказал;
    }

    public void save(CompoundTag tag) {
        tag.putDouble("отнялГолод", this.отнялГолод);
        tag.putBoolean("отдыхает", this.отдыхает);
        tag.putBoolean("отказалЗаМной", this.отказалЗаМной);
    }

    public void load(CompoundTag tag) {
        this.отнялГолод = Math.max(0.0, tag.getDouble("отнялГолод"));
        this.отдыхает = tag.getBoolean("отдыхает");
        this.отказалЗаМной = tag.getBoolean("отказалЗаМной");
    }
}
