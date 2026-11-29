package net.donila.friend.task;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Route;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class УВхода implements Task {
    static final int RANK = 0;
    static final double ВОКРУГ = 12.0;
    private static final double ДОШЁЛ = 6.0;
    private static final int СТОЯТЬ_ОТ = 100;
    private static final int СТОЯТЬ_ДО = 400;
    private final Survey осмотр = new Survey();
    private int trip = -1;
    private long стоитДо;
    private long идтиНеРаньше;
    private int неВышло;
    private String делает = "";
    public static volatile boolean БЕЗ_СТРОЙКИ;
    static final double ОБХОД_В = 2.5;
    static final double ОБХОД_ЕЩЁ = 12.0;
    private boolean строю;
    private boolean смерил;

    @Override
    public String name() {
        return "ждёт у входа";
    }

    @Override
    public int rank() {
        return 0;
    }

    @Override
    public String doing() {
        return this.делает;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.шахта().ждётУВхода(who) && !who.isSleeping() && !who.вОбмороке();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.trip = -1;
        this.стоитДо = 0L;
        this.идтиНеРаньше = 0L;
        this.неВышло = 0;
        this.делает = "";
        this.строю = false;
        this.смерил = false;
        McFriend.LOGGER.info("Боря: ты внизу — жду у входа {}", who.шахта().вход().toShortString());
    }

    @Override
    public void tick(BoryaEntity who) {
        BlockPos вход = who.шахта().вход();
        if (вход != null && who.level() instanceof ServerLevel мир) {
            boolean идёт = this.trip >= 0 && who.trip() == this.trip;
            double отВхода = Math.hypot(who.getX() - вход.getX() - 0.5, who.getZ() - вход.getZ() - 0.5);
            if (!(отВхода > 6.0) && !Where.вШахте(мир, who.blockPosition())) {
                this.неВышло = 0;
                this.строю = false;
                if (!идёт) {
                    this.делает = "ждёт";
                    this.осмотр.tick(who);
                    if (мир.getGameTime() >= this.стоитДо) {
                        who.hurry(false);
                        who.вплавь(false);
                        who.строить(false);
                        BlockPos куда = Spots.wander(мир, Spots.of(мир), who, Vec3.atBottomCenterOf(вход), 4.0, 12.0, 12.0, 16, 6);
                        if (куда != null && мир.getGameTime() >= this.идтиНеРаньше && !Where.вШахте(мир, куда) && who.sendTo(куда)) {
                            this.trip = who.trip();
                            this.осмотр.сброс(who);
                            this.делает = "бродит у входа";
                            this.идтиНеРаньше = мир.getGameTime() + 40L;
                        }

                        this.стоитДо = мир.getGameTime() + 100L + who.getRandom().nextInt(300);
                    }
                }
            } else if (мир.getGameTime() % 20L == 0L && this.неВышло > 1 && Where.вШахте(мир, who.blockPosition()) && Teleport.наверх(who, вход)) {
                this.trip = -1;
                this.неВышло = 0;
            } else {
                if (!идёт && мир.getGameTime() >= this.идтиНеРаньше) {
                    if (this.trip >= 0) {
                        this.неВышло++;
                    }

                    who.hurry(true);
                    who.вплавь(!Tiredness.устал(who));
                    who.строить(this.строю && who.естьЧемСтроить());
                    this.trip = who.sendTo(вход) ? who.trip() : -1;
                    this.смерил = false;
                    if (this.trip < 0) {
                        this.неВышло++;
                    }

                    this.идтиНеРаньше = мир.getGameTime() + (this.неВышло > 1 ? 200 : 40);
                    this.делает = this.неВышло > 1 ? "не может дойти ко входу" : "идёт ко входу";
                } else if (идёт && !this.смерил && !this.строю && !БЕЗ_СТРОЙКИ && !who.ищетДорогу()) {
                    this.смерить(who, вход);
                }
            }
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        who.hurry(false);
        who.вплавь(false);
        who.строить(false);
        this.осмотр.сброс(who);
        this.trip = -1;
    }

    private void смерить(BoryaEntity who, BlockPos вход) {
        Route дорога = who.getRoute();
        if (дорога != null && !дорога.isEmpty()) {
            this.смерил = true;
            if (who.естьЧемСтроить()) {
                List<BlockPos> клетки = дорога.positions();
                double пешком = 0.0;

                for (int i = 1; i < клетки.size(); i++) {
                    пешком += Math.sqrt(клетки.get(i).distSqr(клетки.get(i - 1)));
                }

                пешком += Math.sqrt(клетки.get(клетки.size() - 1).distSqr(вход));
                double прямо = Math.sqrt(who.blockPosition().distSqr(вход));
                if (!(пешком <= прямо * 2.5 + 12.0)) {
                    this.строю = true;
                    who.строить(true);
                    this.trip = who.sendTo(вход) ? who.trip() : -1;
                    McFriend.LOGGER
                        .info(
                            "Боря: ко входу {} пешком {} бл в обход, по прямой {} — лезу напрямик, блоки ставлю, как за тобой; я в {}",
                            вход.toShortString(),
                            Math.round(пешком),
                            Math.round(прямо),
                            who.blockPosition().toShortString()
                        );
                }
            }
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !this.claims(who);
    }
}
