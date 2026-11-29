package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

public final class ЗаПодарком implements Task {
    static final int RANK = 11;
    private final Pickup ноги = new Pickup();

    @Override
    public String name() {
        return "за подарком на ходу";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.tasks().current() instanceof Follow && this.ноги.claims(who);
    }

    @Override
    public void begin(BoryaEntity who) {
        this.ноги.begin(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        this.ноги.tick(who);
    }

    @Override
    public void end(BoryaEntity who) {
        this.ноги.end(who);
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ноги.done(who);
    }

    @Override
    public String doing() {
        return this.ноги.doing();
    }
}
