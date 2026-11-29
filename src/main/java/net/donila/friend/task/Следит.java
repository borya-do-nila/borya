package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Ears;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

final class Следит {
    static final double БЛИЖЕ = 10.0;
    static final int ВЕРХ_ОТ = 160;
    static final int ВЕРХ_ДО = 300;
    static final int ТЫ_ВСТАЛ = 40;
    static final int НА_БЛОК = 30;
    static final int ПЕРЕВОДИТ_ЧЕРЕЗ = 10;
    static final int БЛОКОВ = 3;
    static final int БЛОКОВ_ЗА = 200;
    static final int ВСТАЁТ = 80;
    static final double ДВИЖЕШЬСЯ = 0.03;
    static final int ВИДНО_КАЖДЫЕ = 10;
    private int копилка;
    private int верх;
    private boolean надоело;
    private long былТик = -1L;
    private Vec3 тыБыл;
    private long двигалсяВ = -4611686018427387904L;
    private Vec3 блок;
    private long блокВ = -4611686018427387904L;
    private long перевёлВ = -4611686018427387904L;
    private final LongArrayList блоки = new LongArrayList();
    private boolean видно;
    private boolean смотрит;
    private boolean присел;
    private boolean сел;

    boolean занят() {
        return this.смотрит;
    }

    boolean присел() {
        return this.присел;
    }

    boolean сел() {
        boolean был = this.сел;
        this.сел = false;
        return был;
    }

    void tick(BoryaEntity who, Player ты, boolean можно, boolean глазаМои) {
        long сейчас = who.level().getGameTime();
        if (this.былТик >= 0L && сейчас - this.былТик > 1L) {
            this.убыло((int)Math.min(сейчас - this.былТик - 1L, 2147483647L));
        }

        this.былТик = сейчас;

        Ears.Звук звук;
        while ((звук = who.уши().взять(сейчас, з -> твойБлок(who, з))) != null) {
            this.блокВ = сейчас;
            this.блоки.add(сейчас);
            if (сейчас - this.перевёлВ >= 10L) {
                this.блок = звук.где();
                this.перевёлВ = сейчас;
            }
        }

        while (!this.блоки.isEmpty() && сейчас - this.блоки.getLong(0) > 200L) {
            this.блоки.removeLong(0);
        }

        if (ты != null) {
            if (this.тыБыл != null && ты.position().distanceToSqr(this.тыБыл) > 9.0E-4) {
                this.двигалсяВ = сейчас;
            }

            this.тыБыл = ты.position();
        }

        boolean рядом = ты != null && !ты.isSpectator() && ты.distanceTo(who) <= 10.0;
        if (!рядом) {
            this.видно = false;
        } else if (who.tickCount % 10 == 0) {
            this.видно = who.hasLineOfSight(ты);
        }

        boolean наБлок = сейчас - this.блокВ < 30L;
        boolean работаешь = сейчас - this.блокВ < 80L && (this.присел || this.блоки.size() >= 3);
        boolean наТебя = рядом && this.видно && сейчас - this.двигалсяВ < 40L;
        if (можно && !this.надоело && (наБлок || работаешь || наТебя)) {
            if (this.верх == 0) {
                this.верх = 160 + who.getRandom().nextInt(141);
            }

            if (++this.копилка >= this.верх) {
                this.надоело = true;
                this.блоки.clear();
                this.перестать(who, глазаМои);
                McFriend.LOGGER.info("Боря: насмотрелся на тебя за {} с, занимаюсь своим", this.копилка / 20);
            } else {
                if (!this.смотрит) {
                    McFriend.LOGGER.info("Боря: слежу за тобой — {}", наБлок ? "твой блок" : (работаешь ? "ты строишь" : "ты бегаешь рядом"));
                }

                this.смотрит = true;
                if (работаешь != this.присел) {
                    this.присел = работаешь;
                    this.сел = работаешь;
                    who.присесть(работаешь);
                    McFriend.LOGGER.info("Боря: {}", работаешь ? "присел смотреть, как ты строишь" : "встал: ты больше не строишь");
                }

                if (!наБлок && ты != null) {
                    who.eyes().смотреть(ты);
                } else {
                    who.eyes().смотреть(this.блок, false);
                }
            }
        } else {
            this.перестать(who, глазаМои);
            this.убыло(1);
        }
    }

    private void убыло(int сколько) {
        this.копилка = Math.max(0, this.копилка - сколько);
        if (this.копилка == 0) {
            this.надоело = false;
            this.верх = 0;
        }
    }

    private void перестать(BoryaEntity who, boolean глазаМои) {
        if (this.смотрит && глазаМои) {
            who.eyes().отпустить();
        }

        if (this.присел) {
            who.присесть(false);
        }

        this.смотрит = false;
        this.присел = false;
    }

    void кончил() {
        this.смотрит = false;
        this.присел = false;
    }

    private static boolean твойБлок(BoryaEntity who, Ears.Звук з) {
        return з.кто() instanceof Player
            && (з.это(GameEvent.BLOCK_PLACE) || з.это(GameEvent.BLOCK_DESTROY))
            && з.где().distanceTo(who.getEyePosition()) <= 10.0;
    }
}
