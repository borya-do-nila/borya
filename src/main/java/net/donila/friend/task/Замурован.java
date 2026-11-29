package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Breaking;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

public final class Замурован implements Task {
    static final int RANK = 12;
    static final int ДАЛЬ = 32;
    static final int ОТКРЫТО_КЛЕТОК = 800;
    static final long ЖДЁТ = 200L;
    static final long ВОРЧИТ_РАЗ_В = 400L;
    static final double ДОСТАЁТ = 4.0;
    static final float НЕ_СЛОМАТЬ = 30.0F;
    static final int ИЩЕТ_ВЫХОД = 64;
    static final int ОТОЙТИ = 5;
    static final long ВЫХОДИТ_ТИКОВ = 400L;
    static final int КРЫША_ДО = 8;
    static final double ДОШЁЛ = 0.6;
    static final double ПОВЕРНУЛСЯ = 25.0;
    static final int ОБХОД_ДО = 4096;
    static final long ДЕРЖУ_ТИКОВ = 2400L;
    private static UUID держу;
    private static long держуС;
    private boolean история;
    private final LongOpenHashSet пробил = new LongOpenHashSet();
    private LongOpenHashSet карманНачала;
    private long закладСмотрелВ;
    private long предупредилВ = -1L;
    private final LongOpenHashSet заложено = new LongOpenHashSet();
    private boolean сломалЗаложенное;
    private long уходитС;
    private Player уходитКому;
    private Lines.Фраза предупреждение;
    private long договорилВ = -1L;
    static final long ВТОРОЙ_НЕ_РАНЬШЕ = 100L;
    static final double ЗЛОЙ_БЛИЖЕ = 16.0;
    static final int ЛАВА_БЛИЖЕ = 2;
    static final long ПРОЩАЙ_ДОЛЬШЕ = 400L;
    private Замурован.Фаза фаза = Замурован.Фаза.ЖДЁТ;
    private long обидаБыла = -1L;
    private long с;
    private long ворчалВ;
    private BlockPos цель;
    private double сделано;
    private int взмах;
    private int шлюВ;
    private BlockPos сказалЗа;
    private long смотрелВ;
    private int поход = -1;
    private LongOpenHashSet карман;
    private BlockPos сломал;
    private BlockPos наружу;
    private boolean крышка;

    public static void держать(BoryaEntity who) {
        держу = who.getUUID();
        держуС = who.level().getGameTime();
    }

    private static boolean держу(BoryaEntity who, ServerLevel мир) {
        if (!who.getUUID().equals(держу)) {
            return false;
        }

        if (who.враги().ближний(who, 16.0) == null
            && мир.getGameTime() - держуС <= 2400L
            && !Sleep.тыЛёг(мир, who)
            && Placed.of(мир).свежие(who.blockPosition(), 32, держуС + 1L).isEmpty()) {
            return true;
        }

        держу = null;
        return false;
    }

    @Override
    public String name() {
        return "замурован";
    }

    @Override
    public int rank() {
        return 12;
    }

    @Override
    public String doing() {
        return switch (this.фаза) {
            case ЖДЁТ -> "ждёт, что откроешь";
            case ЛОМАЕТ -> "ломает выход";
            case ВОРЧИТ -> "не сломать, ворчит";
            case ВЫХОДИТ -> "выходит наружу";
            case УХОДИТ -> "уходит навсегда";
        };
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel мир && !who.isSleeping() && !who.вОбмороке())) {
            return false;
        } else if (who.замуровал() == null && !держу(who, мир)) {
            List<BlockPos> свежие = Placed.of(мир).свежие(who.blockPosition(), 32, this.смотрелВ);
            this.смотрелВ = мир.getGameTime();
            if (свежие.isEmpty()) {
                return false;
            }

            LongOpenHashSet клетки = закрыт(мир, who.blockPosition(), null);
            if (клетки == null) {
                return false;
            }

            for (int i = свежие.size() - 1; i >= 0; i--) {
                BlockPos блок = свежие.get(i);
                if (!пусто(мир, блок, null) && (закрыт(мир, who.blockPosition(), блок) == null || закрылСверху(мир, клетки, блок))) {
                    Player ты = мир.getNearestPlayer(блок.getX() + 0.5, блок.getY() + 0.5, блок.getZ() + 0.5, 32.0, false);
                    if (!внутри(клетки, ты)) {
                        who.замуровал(блок, ты == null ? null : ты.getUUID());
                        McFriend.LOGGER
                            .info("Боря: замуровал — блок {} закрыл последний выход, я в {}", блок.toShortString(), who.blockPosition().toShortString());
                        return true;
                    }

                    McFriend.LOGGER.info("Боря: блок {} закрыл выход, но ты внутри со мной — укрытие", блок.toShortString());
                }
            }

            return false;
        } else {
            return true;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        long сейчас = who.level().getGameTime();
        if (!this.история && who.замуровал() != null && who.level() instanceof ServerLevel мирИстории) {
            this.началоИстории(who, мирИстории, сейчас);
        }

        who.stop();
        this.фаза = Замурован.Фаза.ЖДЁТ;
        this.с = сейчас;
        this.цель = null;
        this.сделано = 0.0;
        this.поход = -1;
        this.карман = null;
        this.крышка = false;
        if (who.замуровал() != null && who.level() instanceof ServerLevel мир) {
            this.карман = закрыт(мир, who.blockPosition(), null);
            this.крышка = this.карман != null && закрыт(мир, who.blockPosition(), who.замуровал()) != null;
        }

        this.сломал = null;
        this.наружу = null;
        if (who.замуровал() != null && !who.замуровал().equals(this.сказалЗа)) {
            this.сказалЗа = who.замуровал();
            this.обидаБыла = who.обиделсяДо();
            who.обиделсяЗаСтену(сейчас + 1200L);
            this.ворчать(who, Lines.ЗАМУРОВАН_ЗАЧЕМ);
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир) {
            if (this.фаза == Замурован.Фаза.УХОДИТ) {
                this.уходит(who, мир);
            } else if (!this.история || !this.закладЗаметил(who, мир)) {
                if (this.фаза == Замурован.Фаза.ВЫХОДИТ) {
                    this.выходит(who, мир);
                } else if (who.замуровал() != null) {
                    long сейчас = мир.getGameTime();
                    Player ты = кто(мир, who);
                    if (сейчас % 10L != 0L || ты == null || !this.укрытие(who, мир, ты)) {
                        if (сейчас % 10L == 0L && закрыт(мир, who.blockPosition(), null) == null) {
                            this.выходЕсть(who, мир);
                        } else if (this.крышка && this.сломал == null && пусто(мир, who.замуровал(), null)) {
                            this.простил(who);
                            this.выкопаться(who, мир);
                        } else {
                            switch (this.фаза) {
                                case ЖДЁТ:
                                    if (ты != null) {
                                        Gaze.глазами(who, ты);
                                    }

                                    if (сейчас - this.с >= 200L) {
                                        who.обиделсяЗаСтену(сейчас + 1200L);
                                        if (следующий(мир, who) == null && !можноВыкопать(мир, who)) {
                                            this.фаза = Замурован.Фаза.ВОРЧИТ;
                                            this.ворчалВ = сейчас;
                                            McFriend.LOGGER.info("Боря: замуровал — сломать нечего, ворчу");
                                        } else {
                                            this.фаза = Замурован.Фаза.ЛОМАЕТ;
                                            who.ворчатьНеГлядя(Lines.ЗАМУРОВАН_ЛОМАЮ);
                                            McFriend.LOGGER.info("Боря: замуровал — не открыл, ломаю сам");
                                        }
                                    }
                                    break;
                                case ЛОМАЕТ:
                                    this.ломает(who, мир);
                                    break;
                                case ВОРЧИТ:
                                    if (ты != null) {
                                        Gaze.глазами(who, ты);
                                    }

                                    if (сейчас - this.ворчалВ >= 400L) {
                                        this.ворчалВ = сейчас;
                                        who.обиделсяЗаСтену(сейчас + 1200L);
                                        this.ворчать(who, Lines.ЗАМУРОВАН_ЗАЧЕМ);
                                    }
                            }
                        }
                    }
                }
            }
        }
    }

    private void ворчать(BoryaEntity who, ResourceLocation вид) {
        if (who.level() instanceof ServerLevel мир && кто(мир, who) instanceof Player ты) {
            who.ворчать(вид, Set.of(), ты);
        }
    }

    private static Player кто(ServerLevel мир, BoryaEntity who) {
        return who.замуровалКто() == null ? мир.getNearestPlayer(who, 64.0) : мир.getPlayerByUUID(who.замуровалКто());
    }

    private void простил(BoryaEntity who) {
        who.обиделсяДо(this.обидаБыла);
        McFriend.LOGGER.info("Боря: замуровал — ты сам откопал, не злюсь");
    }

    private void выходЕсть(BoryaEntity who, ServerLevel мир) {
        if (this.сломал == null) {
            this.простил(who);
        }

        BlockPos от = this.сломал != null ? this.сломал : who.замуровал();
        BlockPos куда = от != null && this.карман != null ? наружу(мир, who.blockPosition(), от, this.карман) : null;
        McFriend.LOGGER.info("Боря: замуровал — выход есть{}", куда == null ? ", всё" : ", выхожу в " + куда.toShortString());
        this.уйти(who, мир, куда);
    }

    private void выкопаться(BoryaEntity who, ServerLevel мир) {
        BlockPos куда = наверху(мир, who.blockPosition());
        McFriend.LOGGER.info("Боря: замуровал — выкапываюсь{}", куда == null ? ", некуда" : " в " + куда.toShortString());
        this.уйти(who, мир, куда);
    }

    private void уйти(BoryaEntity who, ServerLevel мир, BlockPos куда) {
        who.замуровал(null, null);
        this.сказалЗа = null;
        who.eyes().отпустить();
        who.hurry(false);
        if (куда != null && who.sendTo(куда)) {
            this.фаза = Замурован.Фаза.ВЫХОДИТ;
            this.наружу = куда;
            this.с = мир.getGameTime();
            this.поход = who.trip();
        } else {
            this.конецИстории("выход есть, идти некуда");
        }
    }

    private void нечегоЛомать(BoryaEntity who, ServerLevel мир) {
        if (можноВыкопать(мир, who)) {
            this.выкопаться(who, мир);
        } else {
            McFriend.LOGGER.info("Боря: замуровал — сломать нечего, ворчу");
            this.фаза = Замурован.Фаза.ВОРЧИТ;
            this.ворчалВ = мир.getGameTime();
        }
    }

    private void выходит(BoryaEntity who, ServerLevel мир) {
        double dx = this.наружу.getX() + 0.5 - who.getX();
        double dz = this.наружу.getZ() + 0.5 - who.getZ();
        boolean дошёл = dx * dx + dz * dz <= 0.36;
        if (!дошёл && мир.getGameTime() % 10L == 0L) {
            List<BlockPos> свежие = Placed.of(мир).свежие(who.blockPosition(), 32, this.с - 20L);
            LongOpenHashSet клетки = свежие.isEmpty() ? null : закрыт(мир, who.blockPosition(), null);
            BlockPos твой = клетки == null ? null : закрывший(мир, who, свежие);
            if (твой != null) {
                McFriend.LOGGER.info("Боря: замуровал — выхожу, а ты закрыл проход блоком {}: ломаю его", твой.toShortString());
                this.снова(who, мир, клетки, твой);
                return;
            }
        }

        if (дошёл || who.trip() != this.поход || мир.getGameTime() - this.с > 400L) {
            if (who.trip() == this.поход) {
                who.stop();
            }

            this.поход = -1;
            LongOpenHashSet клетки = дошёл ? null : закрыт(мир, who.blockPosition(), null);
            if (клетки != null) {
                McFriend.LOGGER.info("Боря: замуровал — встал в {}, а выхода нет: не вышел, ломаю дальше", who.blockPosition().toShortString());
                this.снова(who, мир, клетки, null);
                return;
            }

            McFriend.LOGGER.info("Боря: замуровал — вышел, я в {}", who.blockPosition().toShortString());
            this.фаза = Замурован.Фаза.ЖДЁТ;
            this.конецИстории("вышел");
        }
    }

    private void снова(BoryaEntity who, ServerLevel мир, LongOpenHashSet клетки, BlockPos твой) {
        if (who.trip() == this.поход) {
            who.stop();
        }

        this.поход = -1;
        Player ты = мир.getNearestPlayer(who, 64.0);
        who.замуровал(твой != null ? твой : who.blockPosition(), ты == null ? null : ты.getUUID());
        this.карман = клетки;
        this.крышка = false;
        this.цель = null;
        this.фаза = Замурован.Фаза.ЛОМАЕТ;
    }

    private static BlockPos закрывший(ServerLevel мир, BoryaEntity who, List<BlockPos> свежие) {
        BlockPos ноги = who.blockPosition();

        for (int i = свежие.size() - 1; i >= 0; i--) {
            BlockPos блок = свежие.get(i);
            if (!пусто(мир, блок, null) && можноСломать(мир, блок) && закрыт(мир, ноги, блок) == null) {
                return блок;
            }
        }

        for (int i = свежие.size() - 1; i >= 0; i--) {
            BlockPos блок = свежие.get(i);
            if (!пусто(мир, блок, null) && можноСломать(мир, блок) && блок.distSqr(ноги) <= 36.0) {
                return блок;
            }
        }

        return null;
    }

    private void ломает(BoryaEntity who, ServerLevel мир) {
        if (this.цель == null || мир.getBlockState(this.цель).isAir()) {
            LongOpenHashSet клетки = закрыт(мир, who.blockPosition(), null);
            if (клетки == null) {
                this.выходЕсть(who, мир);
                return;
            }

            this.карман = клетки;
            this.цель = следующий(мир, who);
            this.сделано = 0.0;
            if (this.цель == null) {
                this.нечегоЛомать(who, мир);
                return;
            }

            McFriend.LOGGER.info("Боря: замуровал — ломаю {}", this.цель.toShortString());
        }

        BlockPos где = this.цель;
        BlockState блок = мир.getBlockState(где);
        Vec3 середина = Vec3.atCenterOf(где);
        if (who.getEyePosition().distanceTo(середина) > 4.0) {
            if (who.trip() != this.поход && who.tickCount - this.шлюВ >= 40) {
                BlockPos ближе = поближе(мир, who, где);
                if (ближе.equals(who.blockPosition())) {
                    this.цель = null;
                    this.нечегоЛомать(who, мир);
                    return;
                }

                this.шлюВ = who.tickCount;
                who.eyes().отпустить();
                who.hurry(true);
                who.sendTo(ближе);
                this.поход = who.trip();
            }
        } else {
            if (who.trip() == this.поход) {
                who.stop();
            }

            this.поход = -1;
            Gaze.глазами(who, середина);
            double вбокX = середина.x - who.getX();
            double вбокZ = середина.z - who.getZ();
            if (!(вбокX * вбокX + вбокZ * вбокZ > 1.0) || !(Gaze.вбокДо(who, середина) > 25.0)) {
                if (this.взмах++ % 5 == 0) {
                    who.swing(InteractionHand.MAIN_HAND);
                    SoundType звук = блок.getSoundType();
                    мир.playSound((Player)null, где, звук.getHitSound(), SoundSource.BLOCKS, (звук.getVolume() + 1.0F) / 8.0F, звук.getPitch() * 0.5F);
                }

                this.сделано = this.сделано + 1.0 / Math.max(1.0, Breaking.ticks(мир, где, блок, who));
                мир.destroyBlockProgress(who.getId(), где, Math.min(9, (int)(this.сделано * 10.0)));
                if (this.сделано >= 1.0) {
                    мир.destroyBlockProgress(who.getId(), где, -1);
                    мир.destroyBlock(где, true, who);
                    this.сломал = где;
                    this.цель = null;
                    this.пробил.add(где.asLong());
                    if (this.заложено.contains(где.asLong())) {
                        this.сломалЗаложенное = true;
                        McFriend.LOGGER.info("Боря: замуровал — снова сломал то, что ты заложил после предупреждения");
                    }
                }
            }
        }
    }

    private static BlockPos следующий(ServerLevel мир, BoryaEntity who) {
        BlockPos ключ = who.замуровал();
        BlockPos ноги = who.blockPosition();
        if (ключ != null && можноСломать(мир, ключ)) {
            return ключ;
        }

        LongOpenHashSet клетки = закрыт(мир, ноги, null);
        if (клетки == null) {
            return null;
        }

        Placed отметки = Placed.of(мир);
        LongOpenHashSet смотрел = new LongOpenHashSet();
        List<BlockPos> твои = new ArrayList<>();

        for (long к : клетки) {
            BlockPos клетка = BlockPos.of(к);
            List<BlockPos> вокруг = стены(клетка);
            вокруг.add(клетка.below());

            for (BlockPos с : вокруг) {
                if (смотрел.add(с.asLong()) && отметки.есть(с) && можноСломать(мир, с)) {
                    твои.add(с);
                }
            }
        }

        if (твои.isEmpty()) {
            return null;
        }

        твои.sort(Comparator.comparingDouble(сx -> сx.distSqr(ноги)));

        for (BlockPos с : твои.subList(0, Math.min(64, твои.size()))) {
            if (закрыт(мир, ноги, с) == null) {
                return с;
            }
        }

        return твои.get(0);
    }

    private static List<BlockPos> стены(BlockPos клетка) {
        List<BlockPos> вокруг = new ArrayList<>(List.of(клетка.above(2)));

        for (Direction сторона : Plane.HORIZONTAL) {
            вокруг.add(клетка.relative(сторона));
            вокруг.add(клетка.above().relative(сторона));
        }

        return вокруг;
    }

    private static boolean можноВыкопать(ServerLevel мир, BoryaEntity who) {
        LongOpenHashSet клетки = закрыт(мир, who.blockPosition(), null);
        if (клетки == null) {
            return false;
        }

        Placed отметки = Placed.of(мир);

        for (long к : клетки) {
            for (BlockPos с : стены(BlockPos.of(к))) {
                if (!пусто(мир, с, null) && !отметки.есть(с) && можноСломать(мир, с)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static BlockPos наверху(ServerLevel мир, BlockPos ноги) {
        BlockPos лучшая = null;
        int лучше = 9;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx != 0 || dz != 0) {
                    int x = ноги.getX() + dx * 5;
                    int z = ноги.getZ() + dz * 5;
                    BlockPos место = new BlockPos(x, мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                    int разница = Math.abs(место.getY() - ноги.getY());
                    if (разница < лучше && мир.getFluidState(место).isEmpty() && мир.getFluidState(место.below()).isEmpty()) {
                        лучше = разница;
                        лучшая = место;
                    }
                }
            }
        }

        return лучшая;
    }

    private static BlockPos поближе(ServerLevel мир, BoryaEntity who, BlockPos блок) {
        LongOpenHashSet клетки = закрыт(мир, who.blockPosition(), null);
        BlockPos лучшая = who.blockPosition();
        if (клетки != null) {
            double даль = Double.MAX_VALUE;

            for (long к : клетки) {
                BlockPos клетка = BlockPos.of(к);
                if (клетка.distSqr(блок) < даль) {
                    даль = клетка.distSqr(блок);
                    лучшая = клетка;
                }
            }
        }

        return лучшая;
    }

    private static boolean можноСломать(ServerLevel мир, BlockPos где) {
        BlockState блок = мир.getBlockState(где);
        float прочность = блок.getDestroySpeed(мир, где);
        return !блок.isAir() && прочность >= 0.0F && прочность < 30.0F;
    }

    private void началоИстории(BoryaEntity who, ServerLevel мир, long сейчас) {
        this.история = true;
        this.пробил.clear();
        this.заложено.clear();
        this.предупредилВ = -1L;
        this.предупреждение = null;
        this.договорилВ = -1L;
        this.сломалЗаложенное = false;
        this.карманНачала = закрыт(мир, who.blockPosition(), null);
        this.закладСмотрелВ = сейчас;
        McFriend.LOGGER.info("Боря: замуровал — история со стеной началась");
    }

    private void конецИстории(String почему) {
        if (this.история) {
            McFriend.LOGGER.info("Боря: замуровал — история со стеной кончилась ({}), предупреждение забыто", почему);
        }

        this.история = false;
        this.пробил.clear();
        this.заложено.clear();
        this.предупредилВ = -1L;
        this.предупреждение = null;
        this.договорилВ = -1L;
        this.сломалЗаложенное = false;
        this.карманНачала = null;
    }

    private static boolean внутри(LongOpenHashSet клетки, Player ты) {
        return клетки != null
            && ты != null
            && !ты.isSpectator()
            && (клетки.contains(ты.blockPosition().asLong()) || клетки.contains(ты.blockPosition().below().asLong()));
    }

    private boolean укрытие(BoryaEntity who, ServerLevel мир, Player ты) {
        LongOpenHashSet клетки = закрыт(мир, who.blockPosition(), null);
        if (!внутри(клетки, ты)) {
            return false;
        }

        McFriend.LOGGER.info("Боря: замуровал — ты запрыгнул ко мне: укрытие, не злюсь");
        if (this.цель != null) {
            мир.destroyBlockProgress(who.getId(), this.цель, -1);
            this.цель = null;
        }

        who.обиделсяДо(this.обидаБыла);
        who.замуровал(null, null);
        this.сказалЗа = null;
        this.фаза = Замурован.Фаза.ЖДЁТ;
        this.конецИстории("укрытие");
        Remark.сказать(who, Lines.ЗАМУРОВАН_УКРЫТИЕ, null);
        Gaze.глазами(who, ты);
        return true;
    }

    private boolean вПроходе(BlockPos где) {
        long к = где.asLong();
        if (this.пробил.contains(к)) {
            return true;
        }

        if (this.карманНачала != null && this.карманНачала.contains(к)) {
            return false;
        }

        for (Direction сторона : Direction.values()) {
            if (this.пробил.contains(где.relative(сторона).asLong())) {
                return true;
            }
        }

        return false;
    }

    private static boolean злойРядом(BoryaEntity who, Player ты) {
        for (Mob м : who.враги().злые()) {
            if (м.isAlive() && (м.distanceTo(who) <= 16.0 || ты != null && м.distanceTo(ты) <= 16.0)) {
                return true;
            }
        }

        return false;
    }

    private static boolean лаваУ(ServerLevel мир, BlockPos где) {
        for (BlockPos с : BlockPos.betweenClosed(где.offset(-2, -2, -2), где.offset(2, 2, 2))) {
            BlockState б = мир.getBlockState(с);
            if (б.getFluidState().is(FluidTags.LAVA) || б.is(BlockTags.FIRE)) {
                return true;
            }
        }

        return false;
    }

    private boolean закладЗаметил(BoryaEntity who, ServerLevel мир) {
        if (мир.getGameTime() % 5L != 0L) {
            return false;
        }

        long сейчас = мир.getGameTime();
        if (this.предупредилВ >= 0L && this.договорилВ < 0L && who.bubble().фразаСейчас() != this.предупреждение) {
            this.договорилВ = сейчас;
            McFriend.LOGGER.info("Боря: замуровал — договорил предупреждение: дальше заклад в счёт");
        }

        List<BlockPos> свежие = Placed.of(мир).свежие(who.blockPosition(), 32, this.закладСмотрелВ);
        this.закладСмотрелВ = сейчас;

        for (BlockPos где : свежие) {
            if (!пусто(мир, где, null) && this.вПроходе(где)) {
                Player ты = мир.getNearestPlayer(где.getX() + 0.5, где.getY() + 0.5, где.getZ() + 0.5, 32.0, false);
                LongOpenHashSet клетки = закрыт(мир, who.blockPosition(), null);
                if (внутри(клетки, ты)) {
                    McFriend.LOGGER.info("Боря: заклад {} — ты внутри со мной, укрытие, не в счёт", где.toShortString());
                } else if (злойРядом(who, ты)) {
                    McFriend.LOGGER.info("Боря: заклад {} — рядом злой, ты мог закрывать от него, не в счёт", где.toShortString());
                } else if (лаваУ(мир, где)) {
                    McFriend.LOGGER.info("Боря: заклад {} — у прохода лава или огонь, не в счёт", где.toShortString());
                } else if (this.предупредилВ < 0L) {
                    this.предупредилВ = сейчас;
                    this.заложено.add(где.asLong());
                    this.сломалЗаложенное = false;
                    McFriend.LOGGER.info("Боря: заклад {} — ты заложил мой проход, предупреждаю", где.toShortString());
                    Уход.предупредить(who, ты);
                    this.предупреждение = who.bubble().фразаСейчас();
                    this.договорилВ = this.предупреждение == null ? сейчас : -1L;
                } else {
                    if (this.договорилВ >= 0L && сейчас - this.предупредилВ >= 100L && this.сломалЗаложенное) {
                        this.уходить(who, мир, ты);
                        return true;
                    }

                    this.заложено.add(где.asLong());
                    McFriend.LOGGER
                        .info(
                            "Боря: заклад {} — {}",
                            где.toShortString(),
                            this.договорилВ < 0L
                                ? "ещё говорю предупреждение, за тот же раз"
                                : (сейчас - this.предупредилВ < 100L ? "одним махом с прошлым, одно предупреждение" : "заложенное ещё не сломал, не в счёт")
                        );
                }
            }
        }

        return false;
    }

    private void уходить(BoryaEntity who, ServerLevel мир, Player ты) {
        McFriend.LOGGER.info("Боря: ты снова заложил мой проход после предупреждения — ухожу навсегда");
        if (this.цель != null) {
            мир.destroyBlockProgress(who.getId(), this.цель, -1);
            this.цель = null;
        }

        if (who.trip() == this.поход) {
            who.stop();
        }

        who.stop();
        this.поход = -1;
        this.фаза = Замурован.Фаза.УХОДИТ;
        this.уходитС = мир.getGameTime();
        this.уходитКому = ты;
        Уход.сказатьПрощай(who, ты);
    }

    private void уходит(BoryaEntity who, ServerLevel мир) {
        if (this.уходитКому != null && this.уходитКому.isAlive()) {
            Gaze.глазами(who, this.уходитКому);
        }

        long прошло = мир.getGameTime() - this.уходитС;
        if (прошло > 10L && !who.bubble().говорит() || прошло > 400L) {
            this.конецИстории("ушёл навсегда");
            Уход.уйти(who, мир);
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.фаза == Замурован.Фаза.УХОДИТ && who.level() instanceof ServerLevel мирУхода && !who.isRemoved()) {
            this.конецИстории("ушёл навсегда");
            Уход.уйти(who, мирУхода);
        }

        if (who.level() instanceof ServerLevel мир && this.цель != null) {
            мир.destroyBlockProgress(who.getId(), this.цель, -1);
        }

        this.цель = null;
        if (who.trip() == this.поход) {
            who.stop();
        }

        this.поход = -1;
        this.фаза = Замурован.Фаза.ЖДЁТ;
        who.hurry(false);
        who.eyes().отпустить();
    }

    @Override
    public boolean done(BoryaEntity who) {
        return who.замуровал() == null
            && this.фаза != Замурован.Фаза.ВЫХОДИТ
            && this.фаза != Замурован.Фаза.УХОДИТ
            && !(who.level() instanceof ServerLevel мир && держу(who, мир));
    }

    public static LongOpenHashSet закрыт(ServerLevel мир, BlockPos ноги, BlockPos без) {
        LongOpenHashSet видел = new LongOpenHashSet();
        return обойти(мир, ноги, без, видел, к -> видел.size() > 800) != null ? null : видел;
    }

    private static boolean закрылСверху(ServerLevel мир, LongOpenHashSet клетки, BlockPos блок) {
        for (int h = 1; h <= 8; h++) {
            if (!пусто(мир, блок.above(h), null)) {
                return false;
            }
        }

        boolean над = false;

        for (long к : клетки) {
            BlockPos крыша = крыша(мир, BlockPos.of(к));
            if (крыша == null) {
                return false;
            }

            над |= крыша.equals(блок);
        }

        return над;
    }

    private static BlockPos крыша(ServerLevel мир, BlockPos клетка) {
        for (int h = 1; h <= 8; h++) {
            BlockPos над = клетка.above(h);
            if (!пусто(мир, над, null)) {
                return над;
            }
        }

        return null;
    }

    private static BlockPos наружу(ServerLevel мир, BlockPos ноги, BlockPos дырка, LongOpenHashSet карман) {
        return обойти(мир, ноги, null, new LongOpenHashSet(), к -> {
            double dx = к.getX() - дырка.getX();
            double dz = к.getZ() - дырка.getZ();
            return !карман.contains(к.asLong()) && dx * dx + dz * dz >= 25.0 && !пусто(мир, к.below(), null) && мир.getFluidState(к).isEmpty();
        });
    }

    private static BlockPos обойти(ServerLevel мир, BlockPos ноги, BlockPos без, LongOpenHashSet видел, Predicate<BlockPos> хватит) {
        ArrayDeque<BlockPos> очередь = new ArrayDeque<>();
        очередь.add(ноги.immutable());
        видел.add(ноги.asLong());

        while (!очередь.isEmpty() && видел.size() < 4096) {
            BlockPos к = очередь.poll();
            if (хватит.test(к)) {
                return к;
            }

            for (Direction сторона : Plane.HORIZONTAL) {
                BlockPos т = к.relative(сторона);
                if (пусто(мир, т, без) && пусто(мир, т.above(), без)) {
                    добавить(т, видел, очередь);
                } else if (пусто(мир, к.above(2), без) && пусто(мир, т.above(), без) && пусто(мир, т.above(2), без)) {
                    добавить(т.above(), видел, очередь);
                }
            }

            if (пусто(мир, к.below(), без)) {
                добавить(к.below(), видел, очередь);
            }

            if (мир.getFluidState(к).is(Fluids.WATER) && пусто(мир, к.above(), без)) {
                добавить(к.above(), видел, очередь);
            }
        }

        return null;
    }

    private static void добавить(BlockPos где, LongOpenHashSet видел, ArrayDeque<BlockPos> очередь) {
        if (видел.add(где.asLong())) {
            очередь.add(где);
        }
    }

    private static boolean пусто(ServerLevel мир, BlockPos где, BlockPos без) {
        if (!где.equals(без) && мир.isLoaded(где)) {
            BlockState блок = мир.getBlockState(где);
            return блок.getCollisionShape(мир, где).isEmpty()
                || блок.is(BlockTags.WOODEN_DOORS)
                || блок.is(BlockTags.FENCE_GATES)
                || блок.is(BlockTags.WOODEN_TRAPDOORS);
        } else {
            return true;
        }
    }

    private enum Фаза {
        ЖДЁТ,
        ЛОМАЕТ,
        ВОРЧИТ,
        ВЫХОДИТ,
        УХОДИТ;
    }
}
