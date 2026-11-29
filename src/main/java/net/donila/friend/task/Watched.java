package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Watched {
    public static final double ДАЛЬ = 16.0;
    static final double ГОЛОВА_ШИРЕ = 0.6;
    public static final int ПОТОЛОК = 140;
    public static final int ПОСЛЕ_РЕЧИ = 40;
    private int копилка;
    private int молчит = 40;
    private boolean смотрит;
    private boolean началось;
    private Player кто;

    public void tick(BoryaEntity who) {
        Player игрок = who.level().getNearestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, кто -> EntitySelector.NO_SPECTATORS.test(кто) && кто.isAlive());
        int было = this.копилка;
        this.молчит = who.bubble().говорит() ? 0 : Math.min(40, this.молчит + 1);
        this.кто = игрок;
        this.смотрит = смотритНа(игрок, who);
        boolean копить = this.смотрит && this.молчит >= 40;
        this.копилка = копить ? Math.min(140, this.копилка + 1) : Math.max(0, this.копилка - 1);
        this.началось = было == 0 && this.копилка > 0;
    }

    public boolean смотрит() {
        return this.смотрит;
    }

    public int копилка() {
        return this.копилка;
    }

    public boolean началось() {
        return this.началось;
    }

    public Player кто() {
        return this.кто;
    }

    static boolean смотритНа(Player игрок, BoryaEntity who) {
        if (игрок != null && игрок.isAlive() && !игрок.isSpectator()) {
            Vec3 туда = who.getEyePosition().subtract(игрок.getEyePosition());
            double даль = туда.length();
            if (!(даль < 0.5) && !(даль > 16.0)) {
                double косинус = игрок.getViewVector(1.0F).dot(туда.scale(1.0 / даль));
                double угол = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, косинус))));
                return угол > Math.toDegrees(Math.atan2(0.6, даль)) ? false : Sights.видно(игрок, who);
            } else {
                return false;
            }
        } else {
            return false;
        }
    }
}
