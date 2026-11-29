package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class ИграетСКристаллами implements Task {
    static final int RANK = 11;
    static final int БЕГАЕТ_ТИКОВ = 160;
    static final int ИГРАЕТ_ТИКОВ = 900;
    static final int ФРАЗА_РАЗ_В = 400;
    private ИграетСКристаллами.Как как;
    private Player ты;
    private int с;
    private boolean кончил;
    private int trip = -1;
    private List<BlockPos> куда = List.of();
    private int шаг;
    private BlockPos кристалл;
    static final int ТРОГАЕТ_РАЗ = 3;
    private int касаний;
    private final Map<BlockPos, Integer> трогал = new HashMap<>();
    static final int ПОМНИТ_ТИКОВ = 1200;
    private int тронетВ;
    static final double ДОСТАЁТ = 2.5;
    static final double ДОШЁЛ_ДОСТАЁТ = 3.0;
    static final double С_ЗАПАСОМ = 2.2;
    private boolean дошёл;
    private final Set<BlockPos> недостал = new HashSet<>();
    private int фразаВ;

    @Override
    public String name() {
        return "играет с кристаллами";
    }

    @Override
    public String doing() {
        return this.как == ИграетСКристаллами.Как.БЕГАЕТ ? "бегает по кристаллам" : "играет с кристаллами";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) {
            return !this.кончил;
        } else if (ПодЗемлёй.свободен(who) && !who.bubble().говорит()) {
            Player ты = ПодЗемлёй.ты(who);
            return ты != null && who.distanceTo(ты) <= 8.0 && (who.постройки().звенеть(who) || who.постройки().играть(who));
        } else {
            return false;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.ты = ПодЗемлёй.ты(who);
        this.с = who.tickCount;
        this.кончил = this.ты == null;
        this.trip = -1;
        this.шаг = 0;
        this.кристалл = null;
        this.фразаВ = -400;
        if (!this.кончил) {
            if (who.постройки().звенеть(who)) {
                this.как = ИграетСКристаллами.Как.БЕГАЕТ;
                this.звон(who, who.blockPosition().below(), 1.0F);
                boolean сказал = Remark.сказать(who, Lines.ШАХТА_ЖЕОДА, this, Set.of("зазвенел"), Set.of("зазвенел"));
                who.met().встретил(Lines.ШАХТА_ЖЕОДА);
                List<BlockPos> пол = new ArrayList<>();

                for (BlockPos р : who.постройки().аметист()) {
                    BlockPos ноги = р.above();
                    if (р.distSqr(who.blockPosition()) <= 49.0 && Terrain.standable(who.level(), ноги, who.getBbHeight())) {
                        пол.add(ноги);
                    }
                }

                Collections.shuffle(пол, new Random(who.getRandom().nextLong()));
                this.куда = пол.subList(0, Math.min(5, пол.size()));
                McFriend.LOGGER.info("Боря: жеода — зазвенело под лапой{}, бегаю: {} мест", сказал ? ", сказал" : "", this.куда.size());
                this.дальше(who);
            } else {
                this.как = ИграетСКристаллами.Как.ИГРАЕТ;
                this.трогал.values().removeIf(т -> who.tickCount - т > 1200 || т > who.tickCount);
                this.касаний = 0;
                this.недостал.clear();
                this.кристалл = this.следующий(who, null);
                this.кончил = this.кристалл == null;
                if (!this.кончил) {
                    this.подойти(who);
                    McFriend.LOGGER.info("Боря: жеода — ты стоишь, играю с кристаллом {}", this.кристалл.toShortString());
                }
            }
        }
    }

    private void дальше(BoryaEntity who) {
        if (this.шаг >= this.куда.size()) {
            this.кончил = true;
        } else {
            who.hurry(true);
            who.sendTo(this.куда.get(this.шаг++));
            this.trip = who.trip();
        }
    }

    private BlockPos следующий(BoryaEntity who, BlockPos кроме) {
        BlockPos лучший = null;
        int когда = Integer.MAX_VALUE;

        for (BlockPos к : who.постройки().кристаллы(who)) {
            int т = this.трогал.getOrDefault(к, Integer.MIN_VALUE);
            if (!к.equals(кроме) && !this.недостал.contains(к) && т < когда && this.достать(who, к)) {
                когда = т;
                лучший = к;
            }
        }

        return лучший;
    }

    private boolean достать(BoryaEntity who, BlockPos к) {
        return Vec3.atCenterOf(к).distanceTo(who.position()) <= 2.5 || место(who, к) != null;
    }

    private static BlockPos место(BoryaEntity who, BlockPos к) {
        Vec3 середина = Vec3.atCenterOf(к);
        return Spots.near(
            who.level(),
            Spots.of(who.level()),
            к,
            1,
            2,
            2,
            2,
            who.blockPosition(),
            who.getBbHeight(),
            где -> Vec3.atBottomCenterOf(где).distanceTo(середина) <= 2.2
        );
    }

    private void перейти(BoryaEntity who) {
        this.касаний = 0;
        BlockPos другой = this.следующий(who, this.кристалл);
        if (другой != null) {
            Gaze.отпустить(who, Vec3.atCenterOf(this.кристалл));
            McFriend.LOGGER.info("Боря: жеода — потрогал {} {} раза, к другому кристаллу {}", this.кристалл.toShortString(), 3, другой.toShortString());
            this.кристалл = другой;
            who.присесть(false);
            this.подойти(who);
        }
    }

    private void подойти(BoryaEntity who) {
        this.дошёл = false;
        if (Vec3.atCenterOf(this.кристалл).distanceTo(who.position()) <= 2.2) {
            who.stop();
            this.дошёл = true;
        } else {
            BlockPos к = место(who, this.кристалл);
            if (к != null && !к.equals(who.blockPosition())) {
                who.hurry(false);
                who.sendTo(к);
                this.trip = who.trip();
            } else {
                who.stop();
                this.дошёл = true;
            }
        }
    }

    private void недостать(BoryaEntity who, double даль) {
        this.недостал.add(this.кристалл);
        BlockPos другой = this.следующий(who, this.кристалл);
        McFriend.LOGGER
            .info(
                "Боря: жеода — до кристалла {} не достать, {} бл; {}",
                this.кристалл.toShortString(),
                String.format(Locale.ROOT, "%.2f", даль),
                другой == null ? "других нет, кончил" : "к другому " + другой.toShortString()
            );
        if (другой == null) {
            this.кончил = true;
        } else {
            Gaze.отпустить(who, Vec3.atCenterOf(this.кристалл));
            this.кристалл = другой;
            this.касаний = 0;
            who.присесть(false);
            this.подойти(who);
        }
    }

    private void звон(BoryaEntity who, BlockPos где, float высота) {
        float какПриХодьбе = 0.5F + who.getRandom().nextFloat() * 1.2F;
        who.level().playSound((Player)null, где, SoundEvents.AMETHYST_BLOCK_STEP, SoundSource.BLOCKS, 1.0F, 1.0F);
        who.level().playSound((Player)null, где, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.3F, какПриХодьбе);
        McFriend.LOGGER
            .info(
                "Боря: жеода — шаг по аметисту и звон в {} ({}), высота {}",
                где.toShortString(),
                this.как == ИграетСКристаллами.Как.БЕГАЕТ ? "бегает" : "трогает лапой",
                String.format(Locale.ROOT, "%.2f", какПриХодьбе)
            );
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.кончил && this.ты != null) {
            if (!this.ты.isAlive() || who.distanceTo(this.ты) > 8.0) {
                this.кончил = true;
            } else if (this.как == ИграетСКристаллами.Как.БЕГАЕТ) {
                BlockState под = who.level().getBlockState(who.blockPosition().below());
                if (who.tickCount % 6 == 0 && (под.is(Blocks.AMETHYST_BLOCK) || под.is(Blocks.BUDDING_AMETHYST))) {
                    this.звон(who, who.blockPosition().below(), 0.6F + who.getRandom().nextFloat() * 1.2F);
                }

                if (who.trip() != this.trip || who.цельХода() == null) {
                    this.дальше(who);
                }

                if (who.tickCount - this.с > 160) {
                    this.кончил = true;
                }
            } else if (who.постройки().тыУЖеоды(who) && who.tickCount - this.с <= 900 && Постройки.кристалл(who.level().getBlockState(this.кристалл))) {
                Vec3 точка = Vec3.atCenterOf(this.кристалл);
                Gaze.at(who, точка);
                Vec3 глядит = who.eyes().точка();
                if (глядит == null || глядит.distanceToSqr(точка) > 1.0E-4) {
                    who.eyes().смотреть(точка, false);
                }

                double даль = точка.distanceTo(who.position());
                if (даль > 2.5) {
                    if (!this.дошёл && who.trip() == this.trip && who.цельХода() != null) {
                        return;
                    }

                    this.дошёл = true;
                    if (даль > 3.0) {
                        this.недостать(who, даль);
                        return;
                    }
                }

                who.присесть(true);
                if (who.tickCount >= this.тронетВ) {
                    this.тронетВ = who.tickCount + 25 + who.getRandom().nextInt(25);
                    who.swing(InteractionHand.MAIN_HAND);
                    this.звон(who, this.кристалл, 0.5F + who.getRandom().nextFloat() * 1.5F);
                    if (who.tickCount - this.фразаВ >= 400 && !who.bubble().говорит()) {
                        who.смотретьПокаГоворит(точка, this);
                        if (Remark.сказать(who, Lines.ШАХТА_ЖЕОДА_ИГРАЕТ, this)) {
                            this.фразаВ = who.tickCount;
                        }
                    }

                    this.трогал.put(this.кристалл, who.tickCount);
                    if (++this.касаний >= 3) {
                        this.перейти(who);
                    }
                }
            } else {
                this.кончил = true;
            }
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        who.присесть(false);
        if (this.кристалл != null) {
            Gaze.отпустить(who, Vec3.atCenterOf(this.кристалл));
        }

        this.trip = -1;
        this.ты = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || this.ты == null;
    }

    private enum Как {
        БЕГАЕТ,
        ИГРАЕТ;
    }
}
