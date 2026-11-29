package net.donila.friend.task;

import java.util.Set;
import java.util.stream.Collectors;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class ПоказываетРуду implements Task {
    static final int RANK = 11;
    static final int НА_ХОДУ = 30;
    static final int ТЫ_СТОИШЬ = 30;
    static final double ТЫ_ПОШЁЛ = 0.6;
    static final int ПЕРЕВОДИТ = 40;
    static final int ДОЛЬШЕ = 200;
    static final int ПОСЛЕ_ФРАЗЫ = 120;
    static final double ОТ_РУДЫ = 5.0;
    private ПодЗемлёй.Показ показ;
    private Player ты;
    private int с;
    private int договорилВ = -1;
    private boolean кончил;
    private Vec3 тыГде;
    private int тыСтоишьС;
    private BlockPos кРуде;
    private int trip = -1;
    private boolean наТебя;
    private int перевестиВ;

    @Override
    public String name() {
        return "показывает руду";
    }

    @Override
    public String doing() {
        return this.кРуде != null ? "подошёл к руде" : "глядит на руду";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.tasks().current() == this
            ? !this.кончил
            : who.подЗемлёй().ждёт() != null
                && ПодЗемлёй.свободен(who)
                && твой(who) != null
                && !who.bubble().говорит()
                && !who.тебяНеВидит(this)
                && who.подЗемлёй().показГоден(who, 5.0);
    }

    private static Player твой(BoryaEntity who) {
        return who.level().getNearestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, кто -> EntitySelector.NO_SPECTATORS.test(кто) && кто.isAlive());
    }

    @Override
    public void begin(BoryaEntity who) {
        this.показ = who.подЗемлёй().взятьСейчас(who);
        this.ты = твой(who);
        this.с = who.tickCount;
        this.кончил = this.показ == null || this.ты == null;
        this.кРуде = null;
        this.trip = -1;
        this.наТебя = false;
        this.перевестиВ = who.tickCount + 40;
        this.договорилВ = -1;
        if (!this.кончил) {
            this.тыГде = this.ты.position();
            this.тыСтоишьС = who.tickCount;
            who.stop();
            who.присесть(true);
            who.смотретьПокаГоворит(this.показ.точка(), this);
            who.bubble().неДальше(this, who.position(), 5.0);
            Set<String> нужно = this.показ.нужно().contains("под")
                ? this.показ.нужно().stream().filter(м -> !"под".equals(м)).collect(Collectors.toUnmodifiableSet())
                : this.показ.нужно();
            if (!Remark.сказать(who, this.показ.вид(), this, this.показ.нужно(), нужно, this.показ.слова(), this.показ.взгляд(), this.показ.голос())) {
                who.bubble().безМеста(this);
                this.кончил = true;
            } else {
                who.кирка().показал(who, this.показ.где(), ПодЗемлёй.руда(who.level().getBlockState(this.показ.где())));
                McFriend.LOGGER.info("Боря: под землёй — показываю руду {}, {}", this.показ.нужно(), this.показ.где().toShortString());
            }
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.кончил && this.показ != null && this.ты != null) {
            int сейчас = who.tickCount;
            if (this.договорилВ < 0 && !who.bubble().моя(this)) {
                this.договорилВ = сейчас;
            }

            Vec3 точка = this.показ.точка();
            boolean идёшь = this.ты.position().distanceTo(this.тыГде) > 0.6;
            if (идёшь) {
                this.тыГде = this.ты.position();
                this.тыСтоишьС = сейчас;
                if (this.кРуде != null || сейчас - this.с >= 30 && !who.bubble().моя(this)) {
                    this.кончил = true;
                    return;
                }
            }

            boolean лава = Lines.ШАХТА_ЛАВА_У.equals(this.показ.вид()) || Lines.ШАХТА_ЛАВА_ЗА.equals(this.показ.вид());
            if (this.кРуде == null && !идёшь && !лава && сейчас - this.тыСтоишьС >= 30 && !who.bubble().говорит()) {
                this.кРуде = this.клеткаУРуды(who);
                if (this.кРуде == null) {
                    this.кончил = true;
                    return;
                }

                who.присесть(false);
                who.sendTo(this.кРуде);
                this.trip = who.trip();
            }

            boolean уРуды = this.кРуде != null && who.position().distanceTo(Vec3.atBottomCenterOf(this.кРуде)) <= 1.2;
            if (this.кРуде != null && !уРуды) {
                Gaze.at(who, точка);
            } else if (уРуды) {
                who.присесть(true);
                if (сейчас >= this.перевестиВ) {
                    this.наТебя = !this.наТебя;
                    this.перевестиВ = сейчас + 40;
                }

                Gaze.at(who, this.наТебя ? this.ты.getEyePosition() : точка);
            } else {
                who.присесть(true);
                Gaze.at(who, точка);
            }
        }
    }

    private BlockPos клеткаУРуды(BoryaEntity who) {
        BlockPos руда = this.показ.где();
        Vec3 центр = Vec3.atCenterOf(руда);
        BlockPos лучшая = null;
        double лучшаяКРуде = Double.MAX_VALUE;

        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 1; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos к = руда.offset(dx, dy, dz);
                    if (!к.equals(руда) && Terrain.standable(who.level(), к, who.getBbHeight())) {
                        double кРуде = Vec3.atBottomCenterOf(к).add(0.0, 0.5, 0.0).distanceTo(центр);
                        if (лучшая == null
                            || кРуде < лучшаяКРуде - 0.01
                            || кРуде < лучшаяКРуде + 0.01 && к.distSqr(who.blockPosition()) < лучшая.distSqr(who.blockPosition())) {
                            лучшая = к;
                            лучшаяКРуде = кРуде;
                        }
                    }
                }
            }
        }

        return лучшая;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил
            || this.ты == null
            || !this.ты.isAlive()
            || who.distanceTo(this.ты) > 16.0
            || who.tickCount - this.с > 200 && this.договорилВ >= 0 && who.tickCount - this.договорилВ > 120;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        who.присесть(false);
        if (this.показ != null) {
            Gaze.отпустить(who, this.показ.точка());
        }

        this.показ = null;
        this.ты = null;
        this.кРуде = null;
        this.trip = -1;
    }
}
