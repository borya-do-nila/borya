package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

public final class Ashore implements Task {
    static final int RANK = 20;
    static final int INNER = 1;
    static final int OUTER = 3;
    static final int DOWN = 4;
    static final int UP = 3;
    static final double ПОДОШЁЛ = 3.5;
    static final int ИДТИ = 160;
    private Lines.Фраза фраза;
    private Player ты;
    private int trip = -1;
    private int ждать;

    @Override
    public String name() {
        return "вылез из воды";
    }

    @Override
    public int rank() {
        return 20;
    }

    @Override
    public String doing() {
        return this.фраза == null ? "" : "подходит к тебе";
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.вода().ждётПодойти() && !who.isInWater();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.ты = who.вода().кому();
        this.фраза = who.вода().взятьПодойти();
        this.trip = -1;
        this.ждать = 160;
        if (this.ты != null && this.фраза != null) {
            BlockPos куда = who.шахта().нельзяЗаТобой()
                ? null
                : Spots.near(who.level(), Spots.of(who.level()), this.ты.blockPosition(), 1, 3, 4, 3, who.blockPosition(), who.getBbHeight());
            if (куда != null) {
                who.hurry(false);
                who.вплавь(false);
                who.безЛопаты(true);
                who.sendTo(куда);
                this.trip = who.trip();
                McFriend.LOGGER.info("Боря: вылез из воды — подхожу к тебе, ты в {} бл", String.format(Locale.ROOT, "%.1f", who.distanceTo(this.ты)));
            }
        } else {
            this.фраза = null;
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.фраза != null) {
            boolean подошёл = who.distanceTo(this.ты) <= 3.5;
            if (подошёл || !this.идёт(who) || --this.ждать <= 0) {
                if (this.идёт(who)) {
                    who.stop();
                }

                this.trip = -1;
                who.вода().сказатьНаБерегу(who, this.фраза, this.ты, подошёл ? "подошёл к тебе" : "не дошёл до тебя");
                this.фраза = null;
            }
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.идёт(who)) {
            who.stop();
        }

        who.безЛопаты(false);
        this.фраза = null;
        this.ты = null;
        this.trip = -1;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.фраза == null;
    }

    private boolean идёт(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }
}
