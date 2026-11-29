package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;

public final class ПроситсяНочью implements Task {
    static final int RANK = 11;
    static final double ПОДОШЁЛ = 4.0;
    static final double НЕ_ДОГНАТЬ = 40.0;
    static final int НЕ_ДОЙТИ = 200;
    static final int СКАЗАТЬ_ПРОБУЕТ = 40;
    private Player ты;
    private int trip = -1;
    private BlockPos куда;
    private int послалВ;
    private double ближе;
    private int ближеВ;
    private int сказатьДо = -1;
    private String делает = "";

    @Override
    public String name() {
        return "просится тренироваться";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return this.делает;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.level() instanceof ServerLevel && !who.isSleeping() && !who.вОбмороке() && !who.погиб()) {
            СамПросится сам = who.шахта().сам();
            return сам.проситсяДраться() || сам.пораДраться(who);
        } else {
            return false;
        }
    }

    private static Player ближний(BoryaEntity who) {
        return who.level().getNearestPlayer(who.getX(), who.getY(), who.getZ(), -1.0, кто -> EntitySelector.NO_SPECTATORS.test(кто) && кто.isAlive());
    }

    @Override
    public void begin(BoryaEntity who) {
        this.ты = ближний(who);
        this.trip = -1;
        this.куда = null;
        this.послалВ = 0;
        this.ближе = Double.MAX_VALUE;
        this.ближеВ = who.tickCount;
        this.сказатьДо = -1;
        this.делает = "идёт к тебе";
        who.шахта().сам().началНочью();
        McFriend.LOGGER.info("Боря: стемнело, мы наверху, я без дела — иду к тебе проситься тренироваться драться");
    }

    @Override
    public void tick(BoryaEntity who) {
        СамПросится сам = who.шахта().сам();
        if (this.ты == null || !this.ты.isAlive() || this.ты.level() != who.level()) {
            this.ты = ближний(who);
        }

        if (this.ты == null) {
            сам.неПопросилсяНочью(who, "тебя нет");
        } else {
            double до = who.distanceTo(this.ты);
            if (до > 40.0) {
                сам.неПопросилсяНочью(who, "ты ушёл, пока я шёл к тебе");
            } else {
                if (до < this.ближе - 1.0) {
                    this.ближе = до;
                    this.ближеВ = who.tickCount;
                }

                boolean недойти = who.tickCount - this.ближеВ > 200;
                if (!(до <= 4.0) && !недойти && this.сказатьДо < 0) {
                    this.делает = "идёт к тебе";
                    this.идти(who);
                } else {
                    this.стоять(who);
                    Gaze.глазами(who, this.ты);
                    this.делает = "просится";
                    if (this.сказатьДо < 0) {
                        this.сказатьДо = who.tickCount + 40;
                    }

                    boolean сказал = Remark.сказать(who, Lines.БОЙ_ПРОСИТСЯ_НОЧЬЮ, this);
                    if (сказал || who.tickCount >= this.сказатьДо) {
                        сам.попросилсяНочью(who);
                        сам.оповестить(who, this.ты, "fight");
                        McFriend.LOGGER
                            .info(
                                "Боря: {} — прошусь тренироваться драться{}; ответа не жду, этой ночью сам не ложусь и держусь рядом",
                                недойти && до > 4.0 ? "не дойти до тебя, говорю отсюда" : "подошёл",
                                сказал ? "" : " (фразу сказать не вышло)"
                            );
                    }
                }
            }
        }
    }

    private void идти(BoryaEntity who) {
        BlockPos где = this.ты.blockPosition();
        boolean идёт = this.trip >= 0 && who.trip() == this.trip;
        if (!идёт || who.tickCount - this.послалВ >= 20 && (this.куда == null || где.distSqr(this.куда) > 2.25)) {
            this.trip = who.sendTo(где) ? who.trip() : -1;
            this.куда = где;
            this.послалВ = who.tickCount;
        }
    }

    private void стоять(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        this.trip = -1;
        this.куда = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !who.шахта().сам().проситсяДраться();
    }

    @Override
    public void end(BoryaEntity who) {
        this.стоять(who);
        Gaze.отпустить(who, this.ты);
        if (who.шахта().сам().проситсяДраться() && who.tasks().вытесняет() != null) {
            who.шахта().сам().проситьНочьюСнова();
            McFriend.LOGGER.info("Боря: просился тренироваться — перебили ({}), потом попрошусь снова", who.tasks().вытесняет().name());
        }

        this.ты = null;
    }
}
