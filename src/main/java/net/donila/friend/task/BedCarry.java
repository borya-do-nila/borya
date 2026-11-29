package net.donila.friend.task;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BedCarry implements Task {
    static final int RANK = 15;
    static final int ИДТИ = 1800;
    static final int ПОПЫТОК = 3;
    static final double ДОШЁЛ = 1.0;
    static final double ДАЛЕКО = 100.0;
    private final BedShelter навес = new BedShelter();
    private final Set<BlockPos> плохие = new HashSet<>();
    private BedShelter.Место место;
    private int ставит = -1;
    private Vec3 взгляд;
    static final int ПРИЦЕЛ = 6;
    static final double ГЛЯДЯ = 15.0;
    private boolean ищет;
    private boolean кончил;
    private int trip = -1;
    private int шёл;
    private int попыток;

    @Override
    public String name() {
        return "нести кровать";
    }

    @Override
    public int rank() {
        return 15;
    }

    @Override
    public String doing() {
        return this.место == null ? "ищет навес" : "к " + this.место.голова().toShortString();
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.level() instanceof ServerLevel && who.кровать().несёт();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        this.ищет = false;
        this.место = null;
        this.ставит = -1;
        this.trip = -1;
        this.шёл = 0;
        this.попыток = 0;
        this.плохие.clear();
        if (who.level() instanceof ServerLevel мир) {
            who.безЛопаты(true);
            who.вплавь(true);
            BoryaBed к = who.кровать();
            if (к.несуВ() != null && к.несуСмотрит() != null) {
                BlockPos встать = BedShelter.годится(мир, к.несуВ(), к.несуСмотрит(), who.getBbHeight());
                if (встать != null) {
                    double даль = к.взялОтсюда() == null ? 0.0 : Math.sqrt(к.несуВ().distSqr(к.взялОтсюда()));
                    this.идти(who, мир, new BedShelter.Место(к.несуВ(), к.несуСмотрит(), встать, false, даль));
                    return;
                }
            }

            this.искать(who, мир);
        } else {
            this.кончил = true;
        }
    }

    private void искать(BoryaEntity who, ServerLevel мир) {
        BlockPos откуда = who.кровать().взялОтсюда();
        if (откуда == null) {
            откуда = who.blockPosition();
        }

        if (who.position().distanceTo(Vec3.atCenterOf(откуда)) > 100.0) {
            this.положитьРядом(who, мир, "унесло далеко от старого места");
        } else {
            this.место = null;
            this.ищет = true;
            this.навес.искать(who, откуда, this.плохие);
        }
    }

    private void идти(BoryaEntity who, ServerLevel мир, BedShelter.Место куда) {
        this.место = куда;
        this.шёл = 0;
        this.ставит = -1;
        who.кровать().несуВ(куда.голова(), куда.смотрит());
        if (!who.sendTo(куда.встать())) {
            this.неДошёл(who, мир, "ноги не взяли цель");
        } else {
            this.trip = who.trip();
            McFriend.LOGGER.info("Боря: несу кровать — {}", куда.словами());
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.кончил && who.level() instanceof ServerLevel мир) {
            if (!who.кровать().несёт()) {
                this.кончил = true;
            } else if (this.ищет) {
                this.навес.tick(who);
                if (this.навес.место() != null) {
                    this.ищет = false;
                    this.идти(who, мир, this.навес.место());
                } else if (this.навес.нет()) {
                    this.ищет = false;
                    this.положитьРядом(who, мир, "навеса нет: " + this.навес.итог());
                }
            } else if (this.место != null) {
                if (this.ставит < 0 && !this.дошёл(who)) {
                    if (!this.идёт(who)) {
                        this.неДошёл(
                            who,
                            мир,
                            String.format(Locale.ROOT, "ноги встали в %.1f бл от места", who.position().distanceTo(Vec3.atBottomCenterOf(this.место.встать())))
                        );
                    } else {
                        if (++this.шёл > 1800) {
                            who.stop();
                            this.неДошёл(who, мир, "за 90 с не дошёл");
                        }
                    }
                } else {
                    if (this.идёт(who)) {
                        who.stop();
                    }

                    Vec3 цель = BoryaBed.середина(this.место.голова(), this.место.смотрит());
                    Gaze.глазами(who, цель);
                    this.взгляд = who.eyes().точка();
                    if (++this.ставит >= 6 && (Gaze.вбокДо(who, цель) <= 15.0 || this.ставит >= 30)) {
                        this.поставить(who, мир);
                    }
                }
            }
        }
    }

    private boolean дошёл(BoryaEntity who) {
        Vec3 к = Vec3.atBottomCenterOf(this.место.встать());
        double dx = who.getX() - к.x;
        double dz = who.getZ() - к.z;
        return Math.sqrt(dx * dx + dz * dz) <= 1.0 && Math.abs(who.getY() - к.y) <= 1.0;
    }

    private void поставить(BoryaEntity who, ServerLevel мир) {
        BedShelter.Место м = this.место;
        if (BedShelter.годится(мир, м.голова(), м.смотрит(), who.getBbHeight()) != null && BoryaBed.никого(мир, who, м.голова(), м.ноги())) {
            double мимо = Gaze.вбокДо(who, BoryaBed.середина(м.голова(), м.смотрит()));
            who.кровать().мимоПоставил(мимо);
            McFriend.LOGGER.info(String.format(Locale.ROOT, "Боря: ставлю кровать — взгляд мимо места на %.0f° (поворачивался %d тиков)", мимо, this.ставит));
            Gaze.отпустить(who, this.взгляд);
            this.взгляд = null;
            who.swing(InteractionHand.OFF_HAND);
            BoryaBed.поставить(мир, who, who.кровать().несу(), м.голова(), м.смотрит());
            who.кровать().поставил(who, м.голова(), "под навес");
            if (who.getBoundingBox().intersects(new AABB(м.голова()).minmax(new AABB(м.ноги())))) {
                who.setPos(м.голова().getX() + 0.5, м.голова().getY() + 0.5625, м.голова().getZ() + 0.5);
            }

            this.кончил = true;
        } else {
            this.неДошёл(who, мир, "место заняли");
        }
    }

    private void неДошёл(BoryaEntity who, ServerLevel мир, String почему) {
        McFriend.LOGGER.info("Боря: с кроватью до {} не дошёл — {}", this.место == null ? "места" : this.место.голова().toShortString(), почему);
        if (this.место != null) {
            this.плохие.add(this.место.голова());
        }

        this.место = null;
        this.ставит = -1;
        this.trip = -1;
        Gaze.отпустить(who, this.взгляд);
        this.взгляд = null;
        if (++this.попыток >= 3) {
            this.положитьРядом(who, мир, почему);
        } else {
            this.искать(who, мир);
        }
    }

    private void положитьРядом(BoryaEntity who, ServerLevel мир, String почему) {
        who.кровать().положитьРядом(who, мир, почему);
        this.кончил = true;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.идёт(who)) {
            who.stop();
        }

        this.навес.бросить();
        who.безЛопаты(false);
        who.вплавь(false);
        this.ищет = false;
        this.место = null;
        this.ставит = -1;
        this.trip = -1;
        Gaze.отпустить(who, this.взгляд);
        this.взгляд = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }

    private boolean идёт(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }
}
