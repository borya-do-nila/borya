package net.donila.friend.task;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

public final class Afar implements Task {
    static final int RANK = 1;
    static final double ДАЛЬ = 32.0;
    static final int ПРОВЕРЯТЬ = 4;
    static final int ВСЛЕД = 20;
    private Entity кто;
    private boolean сказал;
    private int вслед;
    private boolean кончилось = true;

    @Override
    public String name() {
        return "издали";
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public String doing() {
        return this.кто == null ? "" : "смотрит на " + this.кто.getType().getDescription().getString();
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tickCount % 4 != 0) {
            return false;
        }

        if (who.неДоРазговоров()) {
            return false;
        }

        if (who.вода().занят(who)) {
            return false;
        }

        if (who.погода().вСухомУДождя()) {
            return false;
        }

        Task сейчас = who.tasks().current();
        return сейчас != null && !(сейчас instanceof NothingToDo) ? false : кого(who) != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кто = кого(who);
        this.сказал = false;
        this.вслед = 20;
        this.кончилось = this.кто == null;
        if (!this.кончилось) {
            ResourceLocation вид = Lines.имя(this.кто);
            long сейчас = who.level().getGameTime();
            Lines.Фраза фраза = Lines.про(this.кто, who.met(), who.getRandom());
            if (фраза.пусто()) {
                this.кончилось = true;
            } else {
                who.said().сказал(вид, сейчас);
                who.met().встретил(вид);
                who.bubble().сказать(фраза, this);
                who.eyes().смотреть(this.кто);
                who.eyes().выходка(фраза.взглядНачала(), фраза.прогон(0));
                this.сказал = true;
                McFriend.LOGGER.info("Боря: заметил издалека {} — «{}»", вид, фраза.текст());
            }
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.кончилось) {
            if (this.кто != null && this.кто.isAlive() && !this.кто.isRemoved()) {
                who.eyes().смотреть(this.кто);
                if (!who.bubble().говорит()) {
                    if (--this.вслед <= 0) {
                        this.кончилось = true;
                    }
                }
            } else {
                this.кончилось = true;
            }
        }
    }

    @Override
    public void end(BoryaEntity who) {
        who.eyes().отпустить();
        this.кто = null;
        this.кончилось = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончилось;
    }

    static Entity кого(BoryaEntity who) {
        long сейчас = who.level().getGameTime();
        List<Mob> рядом = who.level()
            .getEntitiesOfClass(
                Mob.class,
                who.getBoundingBox().inflate(32.0),
                ктоx -> ктоx.isAlive()
                    && Lines.издалека(ктоx)
                    && !Threat.угроза(ктоx)
                    && ктоx.distanceTo(who) <= Lines.издалекаДаль(ктоx)
                    && who.said().можно(Lines.имя(ктоx), сейчас)
            );
        Entity ближний = null;
        double ближе = 1024.0;

        for (Mob кто : рядом) {
            double даль = кто.distanceToSqr(who);
            if (даль <= ближе && Sights.видно(who, кто)) {
                ближе = даль;
                ближний = кто;
            }
        }

        return ближний;
    }
}
