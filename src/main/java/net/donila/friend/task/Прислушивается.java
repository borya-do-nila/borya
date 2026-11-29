package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Прислушивается implements Task {
    static final int RANK = 11;
    static final int ДОЛЬШЕ = 120;
    static final int ЗАМИРАЕТ = 25;
    static final int СЛУШАЕТ_ОТ = 20;
    static final int СЛУШАЕТ_ДО = 40;
    private int сказатьВ;
    private boolean сказал;
    static final double ТЫ_ПОШЁЛ = 0.6;
    static final double МЕЖДУ = 1.5;
    static final double ЖМЁТСЯ = 1.2;
    private Mob моб;
    private Vec3 звук;
    private Player ты;
    private boolean небоится;
    private boolean кончил;
    private int с;
    private Vec3 тыГде;
    private int тыПошёлВ;
    private int trip = -1;
    private boolean наМесте;

    @Override
    public String name() {
        return "прислушивается";
    }

    @Override
    public String doing() {
        return this.небоится ? "встал между тобой и звуком" : "жмётся к тебе";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.tasks().current() == this ? !this.кончил : who.подЗемлёй().услышал(who) != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.моб = who.подЗемлёй().взятьУслышанного();
        this.ты = ПодЗемлёй.ты(who);
        this.с = who.tickCount;
        this.кончил = this.моб == null || this.ты == null;
        this.trip = -1;
        this.наМесте = false;
        this.тыПошёлВ = -1;
        if (!this.кончил) {
            who.подЗемлёй().слушает(who, this.моб);
            who.враги().оглянулся(this.моб);
            this.звук = this.моб.getEyePosition();
            this.небоится = ПодЗемлёй.небоится(who, this.моб);
            this.тыГде = this.ты.position();
            who.stop();
            who.eyes().смотреть(this.звук, false);
            this.сказал = false;
            this.сказатьВ = this.с + 20 + who.getRandom().nextInt(21);
            McFriend.LOGGER
                .info(
                    "Боря: под землёй слышу злого, не вижу — {} в {} бл: {}",
                    this.моб.getType().getDescription().getString(),
                    String.format(Locale.ROOT, "%.1f", this.моб.distanceTo(who)),
                    this.небоится ? "встаю между тобой и звуком" : "жмусь к тебе"
                );
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.кончил && this.ты != null) {
            who.eyes().бой(this.небоится ? 10 : 15);
            Gaze.at(who, this.звук);
            boolean пошёл = this.ты.position().distanceTo(this.тыГде) > 0.6;
            if (пошёл && this.тыПошёлВ < 0) {
                this.тыПошёлВ = who.tickCount;
            }

            if (!this.сказал && (who.tickCount >= this.сказатьВ || this.тыПошёлВ >= 0 && who.tickCount - this.тыПошёлВ >= 25)) {
                this.сказал = true;
                long рано = who.подЗемлёй().проВидРано(who, this.моб);
                boolean сказано = рано < 0L && ПодЗемлёй.сказатьПроЗлого(who, this.моб, this, false, this.небоится);
                if (сказано) {
                    who.подЗемлёй().проВидСказал(who, this.моб);
                }

                McFriend.LOGGER
                    .info(
                        "Боря: дослушал — слышно злых, не видных: {}{}",
                        who.враги().слышноНевидных(),
                        сказано ? "" : (рано >= 0L ? ", промолчал: про этот вид говорил " + рано + " с назад" : ", промолчал")
                    );
            }

            if (пошёл) {
                if (who.tickCount - this.тыПошёлВ >= 25) {
                    this.кончил = true;
                }
            } else {
                if (this.trip < 0 && !this.наМесте && who.tickCount - this.с >= 10) {
                    BlockPos место = this.место(who);
                    if (место != null && !(who.position().distanceTo(Vec3.atBottomCenterOf(место)) <= 0.8)) {
                        who.sendTo(место);
                        this.trip = who.trip();
                    } else {
                        this.наМесте = true;
                    }
                }
            }
        }
    }

    private BlockPos место(BoryaEntity who) {
        Vec3 т = this.ты.position();
        Vec3 кЗвуку = this.звук.subtract(т).multiply(1.0, 0.0, 1.0);
        if (кЗвуку.length() < 0.001) {
            кЗвуку = who.position().subtract(т).multiply(1.0, 0.0, 1.0);
        }

        if (кЗвуку.length() < 0.001) {
            return null;
        }

        Vec3 точка = т.add(кЗвуку.normalize().scale(this.небоится ? 1.5 : -1.2));
        BlockPos ц = BlockPos.containing(точка);
        BlockPos лучшая = null;
        double ближе = Double.MAX_VALUE;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos к = ц.offset(dx, dy, dz);
                    if (!к.equals(this.ты.blockPosition()) && Terrain.standable(who.level(), к, who.getBbHeight())) {
                        double даль = Vec3.atBottomCenterOf(к).distanceToSqr(точка);
                        if (даль < ближе) {
                            ближе = даль;
                            лучшая = к;
                        }
                    }
                }
            }
        }

        return лучшая;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || this.ты == null || !this.ты.isAlive() || this.моб == null || who.tickCount - this.с > 120 || who.враги().видит(this.моб);
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        if (this.звук != null) {
            Gaze.отпустить(who, this.звук);
        }

        this.моб = null;
        this.ты = null;
        this.trip = -1;
    }
}
