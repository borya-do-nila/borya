package net.donila.friend.task;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.BooleanSupplier;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Breaking;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RedStoneOreBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class Добывает implements Task {
    static final int RANK = 11;
    static final double РУКА = 4.5;
    private BlockPos местоДля;
    public static volatile double стоялВ = -1.0;
    private boolean строя;
    static final int ПОМЕХ = 4;
    private int помех;
    private boolean копаетКРуде;
    static final int ДОЙТИ = 240;
    static final int ПЕРЕПОСЛАТЬ = 20;
    static final int ВЗМАХ = 6;
    static final double[] УДАЧА = new double[]{0.0, 0.25, 0.3333333333333333, 0.5};
    public static volatile int двойных;
    private static final List<Добывает.Первая> ПЕРВЫЕ = List.of(
        new Добывает.Первая(Items.COAL, MineProgress::первыйУголь, MineProgress::первыйУгольСказан, Lines.ШАХТА_ПЕРВЫЙ_УГОЛЬ),
        new Добывает.Первая(Items.RAW_IRON, MineProgress::первоеЖелезо, MineProgress::первоеЖелезоСказано, Lines.ШАХТА_ПЕРВОЕ_ЖЕЛЕЗО),
        new Добывает.Первая(Items.LAPIS_LAZULI, MineProgress::первыйЛазурит, MineProgress::первыйЛазуритСказан, Lines.ШАХТА_ПЕРВЫЙ_ЛАЗУРИТ),
        new Добывает.Первая(Items.RAW_GOLD, () -> MineProgress.перваяБыла("золото"), () -> MineProgress.перваяСказана("золото"), Lines.ШАХТА_ПЕРВОЕ_ЗОЛОТО),
        new Добывает.Первая(Items.REDSTONE, () -> MineProgress.перваяБыла("красная"), () -> MineProgress.перваяСказана("красная"), Lines.ШАХТА_ПЕРВАЯ_КРАСНАЯ),
        new Добывает.Первая(Items.DIAMOND, () -> MineProgress.перваяБыла("алмаз"), () -> MineProgress.перваяСказана("алмаз"), Lines.ШАХТА_ПЕРВЫЙ_АЛМАЗ),
        new Добывает.Первая(Items.EMERALD, () -> MineProgress.перваяБыла("изумруд"), () -> MineProgress.перваяСказана("изумруд"), Lines.ШАХТА_ПЕРВЫЙ_ИЗУМРУД)
    );
    private Добывает.Шаг шаг = Добывает.Шаг.ИДЁТ;
    private boolean кончил;
    private BlockPos цель;
    private BlockPos место;
    private int кЦелиС;
    private int послалВ = -1073741824;
    private int trip = -1;
    private BlockPos послалКуда;
    private double ближе = Double.MAX_VALUE;
    private BlockPos заслон;
    private final Set<Long> былТут = new HashSet<>();
    private BlockPos кМесту;
    private BlockPos сРуки;
    private boolean пешкомПослан;
    private final Set<Long> пешкомНет = new HashSet<>();
    private BlockPos пешкомНетОткуда;
    private int смен;
    private Boolean шёлПешком;
    static final int СМЕН = 2;
    private BlockPos бью;
    private double сделано;
    private int взмах;
    private int бьюС;
    private Vec3 рука;

    static int вес(ПодЗемлёй.Руда какая) {
        return switch (какая) {
            case УГОЛЬ -> 1;
            case ЖЕЛЕЗО, КРАСНАЯ -> 2;
            case ЛАЗУРИТ, ЗОЛОТО -> 3;
            case АЛМАЗ, ИЗУМРУД -> 6;
        };
    }

    static boolean показывает(ItemStack s) {
        for (Добывает.Первая п : ПЕРВЫЕ) {
            if (s.is(п.кусок())) {
                return true;
            }
        }

        return false;
    }

    private static BlockState зажечь(ServerLevel мир, BlockPos б, BlockState s) {
        if (s.getBlock() instanceof RedStoneOreBlock && !s.getValue(RedStoneOreBlock.LIT)) {
            s = s.setValue(RedStoneOreBlock.LIT, true);
            мир.setBlock(б, s, 3);
        }

        return s;
    }

    @Override
    public String name() {
        return "добывает руду";
    }

    @Override
    public String doing() {
        return switch (this.шаг) {
            case ИДЁТ -> this.бью != null ? "копает руду" : (this.строя ? "строит к руде" : "идёт к руде");
            case ГОВОРИТ -> "глядит на вещь в руке";
        };
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) {
            return !this.кончил;
        } else if (!(who.level() instanceof ServerLevel мир && ПодЗемлёй.свободен(who) && !who.isInWater() && !who.isPassenger())) {
            return false;
        } else {
            if (who.свояШахта().вПоходе()) {
                return false;
            }

            if (!MineProgress.первоеКопаниеМожно()) {
                if (who.tickCount % 200 == 0) {
                    McFriend.LOGGER.info("Боря: добыча — первый раз жду, пока ты не вернёшься в игру из окна шахты");
                }

                return false;
            } else {
                Кирка к = who.кирка();
                if (к.жила != null && !к.докопать(мир, who)) {
                    к.бросить(мир, "докапывать нельзя");
                }

                return к.жила != null ? true : к.найти(мир, who) != null;
            }
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        this.шаг = Добывает.Шаг.ИДЁТ;
        this.цель = null;
        this.место = null;
        this.строя = false;
        this.бью = null;
        this.trip = -1;
        this.кМесту = null;
        this.сРуки = null;
        this.пешкомПослан = false;
        this.пешкомНет.clear();
        this.пешкомНетОткуда = null;
        this.смен = 0;
        this.шёлПешком = null;
        this.былТут.clear();
        this.заслон = null;
        this.послалВ = -1073741824;
        this.рука = null;
        if (!(who.level() instanceof ServerLevel мир)) {
            this.кончил = true;
        } else {
            Кирка var5 = who.кирка();
            who.строить(true);
            if (var5.жила == null) {
                BlockPos начало = var5.найти(мир, who);
                if (начало == null || !var5.начать(мир, who, начало)) {
                    this.кончил = true;
                    return;
                }

                MineProgress.первоеКопаниеБыло();
            }
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.кончил && who.level() instanceof ServerLevel мир) {
            Кирка var6 = who.кирка();
            if (this.шаг == Добывает.Шаг.ГОВОРИТ) {
                this.говорит(who);
            } else {
                Кирка.Жила жила = var6.жила;
                if (жила == null) {
                    this.кончил = true;
                } else {
                    жила.тиков++;
                    boolean сам = var6.сам();
                    if (Tiredness.устал(who)) {
                        if (!сам) {
                            Remark.сказать(who, Lines.ШАХТА_УСТАЛ, null);
                        }

                        McFriend.LOGGER.info("Боря: добыча — устал посреди жилы, бросаю");
                        var6.бросить(мир, "устал");
                        this.кончил = true;
                    } else {
                        жила.безТебя = сам ? 0 : (Кирка.ты(мир, who, 24.0) == null ? жила.безТебя + 1 : 0);
                        if (жила.безТебя > 600) {
                            McFriend.LOGGER.info("Боря: добыча — ты дальше {} бл, без тебя копаю уже 30 с, хватит; осталось блоков {}", 24, var6.осталось(мир));
                            var6.бросить(мир, "ты ушёл, 30 секунд");
                            this.кончил = true;
                        } else if (жила.блоки.stream().anyMatch(б -> who.подЗемлёй().тыЛомалЖилу(б))) {
                            McFriend.LOGGER.info("Боря: добыча — ты ломаешь эту жилу, ухожу");
                            var6.бросить(мир, "ты её ломаешь");
                            this.кончил = true;
                        } else if (!Кирка.естьЧем(who, жила.руда())) {
                            McFriend.LOGGER.info("Боря: добыча — кирки нет, жилу бросаю");
                            var6.бросить(мир, "кирки нет");
                            this.кончил = true;
                        } else {
                            if (this.цель == null || !Кирка.рудаЛи(мир, this.цель, жила.какая)) {
                                this.цель = var6.следующий(мир, who, this.цель);
                                this.место = null;
                                this.строя = false;
                                this.помех = 0;
                                this.кЦелиС = who.tickCount;
                                this.ближе = Double.MAX_VALUE;
                                this.смен = 0;
                                this.шёлПешком = null;
                                this.былТут.clear();
                                this.заслон = null;
                                this.послалКуда = null;
                                this.бью = null;
                                if (this.цель == null) {
                                    McFriend.LOGGER.info("Боря: добыча — жила кончилась, добыл блоков {}", жила.добыто);
                                    var6.докопал(мир);
                                    this.кончил = true;
                                    return;
                                }
                            }

                            this.кЦели(who, мир, var6);
                        }
                    }
                }
            }
        }
    }

    private void кЦели(BoryaEntity who, ServerLevel мир, Кирка к) {
        BlockPos б = this.цель;
        BlockPos тут = Кирка.гдеСтоит(мир, who);
        boolean достаёт = who.onGround()
            && Кирка.дотянется(мир, who, who.getEyePosition(), б)
            && (!б.equals(who.blockPosition().below()) || Кирка.можноПодСобой(мир, б));
        if (достаёт && !this.строя && !б.equals(this.сРуки) && !Кирка.дотянется(мир, who, who.getEyePosition(), б, 2.5)) {
            if (!б.equals(this.местоДля)) {
                this.место = Кирка.гдеВстать(мир, who, б);
                this.местоДля = б.immutable();
            }

            if (this.место != null && who.blockPosition().equals(this.пешкомНетОткуда) && this.пешкомНет.contains(this.место.asLong())) {
                McFriend.LOGGER
                    .info(
                        "Боря: добыча — к месту поближе {} у {} пешком отсюда не дойти (уже искал), бью отсюда", this.место.toShortString(), б.toShortString()
                    );
                this.сРуки = б.immutable();
            } else {
                достаёт = this.место == null || !Кирка.близко(who, this.место, б) || тут.equals(this.место);
            }
        }

        if (достаёт) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
                this.trip = -1;
            }

            this.бить(who, мир, к, б);
        } else {
            this.бью = null;
            if (this.заслон != null) {
                if (who.onGround() && new AABB(this.заслон).distanceToSqr(who.getEyePosition()) <= 20.25) {
                    this.кЦелиС = who.tickCount;
                    if (Burrow.выкопать(who, мир, this.заслон, this)) {
                        this.помех++;
                        McFriend.LOGGER
                            .info(
                                "Боря: добыча — руду {} с моей стороны закрывал блок {}: выбил его ({} из {})",
                                б.toShortString(),
                                this.заслон.toShortString(),
                                this.помех,
                                4
                            );
                        this.заслон = null;
                        this.место = null;
                        this.строя = false;
                        this.местоДля = null;
                    }

                    return;
                }

                this.заслон = null;
            }

            if (who.onGround() && this.помех < 4 && !Кирка.дотянется(мир, who, who.getEyePosition(), б)) {
                BlockPos помеха = Кирка.помеха(мир, who, б);
                if (помеха != null) {
                    if (this.trip >= 0 && who.trip() == this.trip) {
                        who.stop();
                        this.trip = -1;
                    }

                    this.кЦелиС = who.tickCount;
                    if (Burrow.выкопать(who, мир, помеха, this)) {
                        this.помех++;
                        this.место = null;
                        this.строя = false;
                        this.местоДля = null;
                        McFriend.LOGGER
                            .info("Боря: добыча — руду {} закрывал блок {}: выкопал его ({} из {})", б.toShortString(), помеха.toShortString(), this.помех, 4);
                    }

                    return;
                }
            }

            double до = Math.sqrt(who.distanceToSqr(Vec3.atCenterOf(this.место != null ? this.место : б)));
            if (до < this.ближе - 0.5) {
                this.ближе = до;
                this.кЦелиС = who.tickCount;
            }

            if (this.trip >= 0 && who.trip() == this.trip && who.цельХода() != null && !who.ищетДорогу() && this.былТут.add(who.blockPosition().asLong())) {
                this.кЦелиС = who.tickCount;
            }

            if (who.tickCount - this.кЦелиС > 240) {
                McFriend.LOGGER.info("Боря: добыча — до {} не добраться за {} с, этот блок пока не трогаю", б.toShortString(), 12);
                к.недостать(мир, б);
                this.цель = null;
            } else {
                Добывает.Стоя стоя = стоя(мир, who);
                boolean отсюда = Кирка.дотянется(мир, who, стоя.глаза(), б) && (!б.equals(стоя.опора()) || Кирка.можноПодСобой(мир, б));
                if (this.место != null
                    && this.место.equals(this.кМесту)
                    && this.trip >= 0
                    && who.trip() == this.trip
                    && Кирка.близко(who, this.место, б)
                    && !тут.equals(this.место)) {
                    if (отсюда && !this.пешкомПослан) {
                        who.stop();
                        this.trip = -1;
                        this.послалВ = -1073741824;
                    } else {
                        if (who.ищетДорогу()) {
                            return;
                        }

                        if (!who.getRoute().reached() && who.onGround() && отсюда) {
                            McFriend.LOGGER
                                .info(
                                    "Боря: добыча — к месту вплотную {} у {} не пройти ({}), бью отсюда",
                                    this.место.toShortString(),
                                    б.toShortString(),
                                    who.getRoute().why()
                                );
                            this.сРуки = б.immutable();
                            return;
                        }
                    }
                }

                if (!this.строя
                    && this.пешкомПослан
                    && this.место != null
                    && this.место.equals(this.послалКуда)
                    && this.trip >= 0
                    && who.trip() != this.trip
                    && !who.ищетДорогу()
                    && who.onGround()
                    && отсюда
                    && !тут.equals(this.место)) {
                    McFriend.LOGGER
                        .info(
                            "Боря: добыча — к месту поближе {} у {} пешком не дойти ({}), бью отсюда",
                            this.место.toShortString(),
                            б.toShortString(),
                            who.getRoute().why()
                        );
                    if (!who.blockPosition().equals(this.пешкомНетОткуда)) {
                        this.пешкомНет.clear();
                        this.пешкомНетОткуда = who.blockPosition().immutable();
                    }

                    this.пешкомНет.add(this.место.asLong());
                    this.сРуки = б.immutable();
                    this.trip = -1;
                } else if (!this.строя && this.смен >= 2 && отсюда && who.onGround()) {
                    McFriend.LOGGER
                        .info(
                            "Боря: добыча — к {} подходил то пешком, то с копанием ({} смены): не мечусь, бью отсюда; я в {}",
                            б.toShortString(),
                            this.смен,
                            who.blockPosition().toShortString()
                        );
                    if (this.trip >= 0 && who.trip() == this.trip) {
                        who.stop();
                    }

                    this.сРуки = б.immutable();
                    this.trip = -1;
                } else {
                    BlockPos куда = this.место;
                    if (куда == null
                        || !куда.equals(this.послалКуда)
                        || this.trip < 0
                        || who.trip() != this.trip
                        || who.цельХода() == null
                        || !this.строя && this.пешкомПослан != отсюда) {
                        if (this.строя
                            && this.место != null
                            && this.место.equals(this.послалКуда)
                            && this.trip >= 0
                            && who.trip() != this.trip
                            && !who.ищетДорогу()
                            && who.onGround()
                            && !тут.equals(this.место)) {
                            McFriend.LOGGER
                                .info(
                                    "Боря: добыча — к точке {} у {} ходок не довёл ({}), беру другую",
                                    this.место.toShortString(),
                                    б.toShortString(),
                                    who.getRoute().why()
                                );
                            к.плохоеМесто(this.место);
                            this.место = null;
                            this.строя = false;
                            this.послалКуда = null;
                            this.trip = -1;
                        }

                        if (this.место != null || who.onGround() || who.isInWater() || !б.equals(стоя.опора()) || !отсюда) {
                            if (who.tickCount - this.послалВ >= 20) {
                                this.послалВ = who.tickCount;
                                if (this.место == null) {
                                    this.место = Кирка.гдеВстать(мир, who, б);
                                    this.строя = false;
                                }

                                if (this.место == null) {
                                    this.место = Кирка.гдеСтроить(мир, who, б);
                                    this.строя = this.место != null;
                                    if (this.строя) {
                                        McFriend.LOGGER
                                            .info(
                                                "Боря: добыча — готового места у {} нет: строю к точке {}, я в {}, блоков {}",
                                                б.toShortString(),
                                                this.место.toShortString(),
                                                who.blockPosition().toShortString(),
                                                Burrow.блоков(who)
                                            );
                                    }
                                }

                                if (this.место == null && Кирка.местоУЛавы(мир, who, б)) {
                                    McFriend.LOGGER
                                        .info(
                                            "Боря: добыча — у {} встать можно только ближе трёх клеток к лаве: не беру, мимо; я в {}",
                                            б.toShortString(),
                                            who.blockPosition().toShortString()
                                        );
                                    к.уЛавы(мир, б);
                                    this.цель = null;
                                } else {
                                    if (this.место == null && this.помех < 4) {
                                        BlockPos рядом = Кирка.гдеВстатьБезЛуча(мир, who, б);
                                        if (рядом != null && !тут.equals(рядом)) {
                                            this.место = рядом;
                                            this.местоДля = б.immutable();
                                            return;
                                        }
                                    }

                                    if (this.место == null && who.onGround() && this.помех < 4) {
                                        BlockPos закрывает = Кирка.заслон(мир, who, б);
                                        if (закрывает != null) {
                                            if (this.trip >= 0 && who.trip() == this.trip) {
                                                who.stop();
                                                this.trip = -1;
                                            }

                                            McFriend.LOGGER
                                                .info(
                                                    "Боря: добыча — к {} ни встать, ни построить, а с моей стороны её закрывает {}: выбиваю его, я в {}",
                                                    б.toShortString(),
                                                    закрывает.toShortString(),
                                                    who.blockPosition().toShortString()
                                                );
                                            this.заслон = закрывает;
                                            this.кЦелиС = who.tickCount;
                                            return;
                                        }
                                    }

                                    if (this.место == null) {
                                        McFriend.LOGGER
                                            .info(
                                                "Боря: добыча — к {} ни встать, ни построить ({}): пока откладываю",
                                                б.toShortString(),
                                                who.естьЧемСтроить() ? "точки рядом нет" : "строить нечем"
                                            );
                                        к.отложить(б);
                                        this.цель = null;
                                    } else if (тут.equals(this.место) && who.onGround()) {
                                        к.плохоеМесто(this.место);
                                        this.место = null;
                                        this.строя = false;
                                    } else {
                                        boolean послал;
                                        if (this.строя) {
                                            who.пешком(false);
                                            this.пешкомПослан = false;
                                            if (к.сам()) {
                                                who.копатьЗаБлоками(true);
                                                this.копаетКРуде = true;
                                            }

                                            послал = who.sendToExact(this.место);
                                        } else {
                                            if (this.шёлПешком != null && this.шёлПешком != отсюда) {
                                                this.смен++;
                                            }

                                            this.шёлПешком = отсюда;
                                            who.пешком(отсюда);
                                            this.пешкомПослан = отсюда;
                                            if (к.сам()) {
                                                who.копатьЗаБлоками(!отсюда);
                                                this.копаетКРуде = true;
                                            }

                                            послал = who.sendTo(this.место);
                                        }

                                        if (послал) {
                                            this.trip = who.trip();
                                            this.кМесту = this.место;
                                            this.послалКуда = this.место;
                                        } else {
                                            к.плохоеМесто(this.место);
                                            this.место = null;
                                            this.строя = false;
                                            this.местоДля = null;
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static Добывает.Стоя стоя(ServerLevel мир, BoryaEntity who) {
        if (!who.onGround()) {
            BlockPos под = who.blockPosition();

            for (int i = 0; i <= 4; под = под.below()) {
                VoxelShape форма = мир.getBlockState(под).getCollisionShape(мир, под);
                if (!форма.isEmpty()) {
                    double верх = под.getY() + форма.max(Axis.Y);
                    if (верх <= who.getY() + 0.01) {
                        return new Добывает.Стоя(new Vec3(who.getX(), верх + who.getEyeHeight(), who.getZ()), под);
                    }
                }

                i++;
            }
        }

        return new Добывает.Стоя(who.getEyePosition(), who.blockPosition().below());
    }

    private void бить(BoryaEntity who, ServerLevel мир, Кирка к, BlockPos б) {
        Кирка.Жила жила = к.жила;
        Player ты = Кирка.ты(мир, who, 64.0);
        if (Кирка.подТобой(ты, б)) {
            к.недостать(мир, б);
            this.цель = null;
        } else {
            if (б.equals(who.blockPosition().below())) {
                if (!Кирка.можноПодСобой(мир, б)) {
                    McFriend.LOGGER.info("Боря: добыча — руда {} под ногами, а под ней лава или пусто: не бью, пока стою на ней", б.toShortString());
                    к.отложить(б);
                    this.цель = null;
                    return;
                }

                if (!б.equals(this.бью)) {
                    McFriend.LOGGER
                        .info(
                            "Боря: добыча — руда {} под ногами: бью под собой, опущусь на её место; я в {}",
                            б.toShortString(),
                            who.blockPosition().toShortString()
                        );
                }
            }

            BlockState s = зажечь(мир, б, мир.getBlockState(б));
            if (!б.equals(this.бью)) {
                this.бью = б;
                this.сделано = 0.0;
                this.взмах = 0;
                this.бьюС = who.tickCount;
                к.другойКиркой = Кирка.хозяйкинаНеБерёт(who, s);
                who.инструментДля(s);
                к.другойКиркой = false;
            }

            ItemStack кирка = who.getMainHandItem();
            if (!кирка.isCorrectToolForDrops(s)) {
                this.бью = null;
            } else {
                Vec3 середина = Vec3.atCenterOf(б);
                Gaze.глазами(who, середина);
                who.копаетДелом();
                if (this.взмах++ % 6 == 0) {
                    who.swing(InteractionHand.MAIN_HAND);
                    SoundType звук = s.getSoundType();
                    мир.playSound((Player)null, б, звук.getHitSound(), SoundSource.BLOCKS, (звук.getVolume() + 1.0F) / 8.0F, звук.getPitch() * 0.5F);
                    мир.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), середина.x, середина.y, середина.z, 6, 0.3, 0.3, 0.3, 0.02);
                    if (s.getBlock() instanceof RedStoneOreBlock) {
                        мир.sendParticles(DustParticleOptions.REDSTONE, середина.x, середина.y, середина.z, 8, 0.45, 0.45, 0.45, 0.0);
                    }
                }

                double тиков = Math.max(1.0, Breaking.ticksКакНаЗемле(мир, б, s, who));
                this.сделано += 1.0 / тиков;
                мир.destroyBlockProgress(who.getId(), б, Math.min(9, (int)(this.сделано * 10.0)));
                if (!(this.сделано < 1.0)) {
                    мир.destroyBlockProgress(who.getId(), б, -1);
                    this.бью = null;
                    boolean хозяйкина = КиркаХозяйки.она(кирка);
                    Map<Item, Integer> было = Кирка.рудноеУНего(who);
                    int удача = MineProgress.удача();
                    if (удача > 0 && who.getRandom().nextDouble() < УДАЧА[удача]) {
                        for (ItemStack вещь : Block.getDrops(s, мир, б, null, who, ItemStack.EMPTY)) {
                            Block.popResource(мир, б, вещь);
                        }

                        мир.sendParticles(ParticleTypes.HAPPY_VILLAGER, середина.x, середина.y, середина.z, 14, 0.45, 0.45, 0.45, 0.0);
                        двойных++;
                        McFriend.LOGGER.info("Боря: удача {} — двойная добыча в {}", удача, б.toShortString());
                    }

                    мир.destroyBlock(б, true, who);
                    who.подобрать(б);
                    жила.добыто++;
                    if (к.сам() && who.свояШахта().пол(б)) {
                        к.полВыбит.add(б.immutable());
                        McFriend.LOGGER.info("Боря: добыча — руда {} была полом моего хода: выбил, пол починю, когда кончу жилу", б.toShortString());
                    }

                    if (кирка.isDamageableItem()) {
                        кирка.hurtAndBreak(1, who, EquipmentSlot.MAINHAND);
                    }

                    Map<Item, Integer> стало = Кирка.рудноеУНего(who);
                    Set<Item> прибыло = new HashSet<>();

                    for (Entry<Item, Integer> е : стало.entrySet()) {
                        int сколько = е.getValue() - было.getOrDefault(е.getKey(), 0);
                        if (сколько > 0) {
                            к.добыл(е.getKey(), сколько);
                            прибыло.add(е.getKey());
                        }
                    }

                    int уровень = MineProgress.добавитьОпыт(вес(жила.какая));
                    McFriend.LOGGER
                        .info(
                            "Боря: добыча — выкопал {} в {} за {} тиков (как ты: {}), +{} опыта ({} из {}{}), кирка: {}, {}, стоял в {} бл",
                            жила.какая.метка,
                            б.toShortString(),
                            who.tickCount - this.бьюС,
                            (int)Math.ceil(тиков),
                            вес(жила.какая),
                            MineProgress.опыт(),
                            MineProgress.нужноОпыта(),
                            уровень > 0 ? ", уровень " + уровень : "",
                            кирка.isEmpty() ? "сломалась" : кирка.getMaxDamage() - кирка.getDamageValue() + " осталось",
                            КиркаХозяйки.она(кирка) ? "хозяйки" : (кирка.isEmpty() ? "-" : BuiltInRegistries.ITEM.getKey(кирка.getItem()).getPath()),
                            String.format(Locale.ROOT, "%.1f", стоялВ = Math.sqrt(new AABB(б).distanceToSqr(who.getEyePosition())))
                        );
                    if (к.сам()) {
                        СамВШахту.вСчётПохода(who, б, жила.какая);
                    } else {
                        for (Добывает.Первая п : ПЕРВЫЕ) {
                            if (прибыло.contains(п.кусок()) && !п.была().getAsBoolean()) {
                                п.сказана().run();
                                this.показать(who, new ItemStack(п.кусок()), п.вид());
                                return;
                            }
                        }

                        if (хозяйкина && !кирка.isEmpty() && КиркаХозяйки.осталось(кирка) <= 5 && !к.трещалаСказал) {
                            к.трещалаСказал = true;
                            this.показать(who, кирка, Lines.ШАХТА_КИРКА_ТРЕЩИТ);
                        }
                    }
                }
            }
        }
    }

    private void показать(BoryaEntity who, ItemStack вещь, ResourceLocation вид) {
        ItemStack вПравой = who.getMainHandItem();
        if (!вПравой.isEmpty() && who.bag() instanceof SimpleContainer мешок) {
            ItemStack не = мешок.addItem(вПравой.copy());
            if (не.isEmpty()) {
                who.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            } else if (не.getCount() != вПравой.getCount()) {
                who.setItemInHand(InteractionHand.MAIN_HAND, не);
            }
        }

        who.stop();
        ItemStack вЛевой = who.getOffhandItem();
        if (!вЛевой.isEmpty()) {
            who.setItemSlot(EquipmentSlot.OFFHAND, who.stow(вЛевой));
        }

        if (who.getOffhandItem().isEmpty()) {
            who.setItemSlot(EquipmentSlot.OFFHAND, вещь.copyWithCount(1));
            who.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
            who.кирка().показано = вещь.getItem();
        }

        who.показывать(true);
        this.рука = УчитсяКопать.гдеРука(who);
        who.eyes().смотреть(this.рука, false);
        this.шаг = Добывает.Шаг.ГОВОРИТ;
        if (!Remark.сказать(who, вид, this)) {
            this.убратьПоказ(who);
        }
    }

    private void говорит(BoryaEntity who) {
        if (this.рука != null) {
            who.eyes().смотреть(this.рука, false);
        }

        if (!who.bubble().моя(this)) {
            this.убратьПоказ(who);
        }
    }

    private void убратьПоказ(BoryaEntity who) {
        Кирка.убратьПоказ(who);
        if (who.кирка().жила != null) {
            who.инструментДля(who.кирка().жила.руда());
        }

        if (this.рука != null) {
            Gaze.отпустить(who, this.рука);
        }

        this.рука = null;
        this.шаг = Добывает.Шаг.ИДЁТ;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        if (this.бью != null && who.level() instanceof ServerLevel мир) {
            мир.destroyBlockProgress(who.getId(), this.бью, -1);
        }

        Кирка.убратьПоказ(who);
        if (this.рука != null) {
            Gaze.отпустить(who, this.рука);
        }

        who.строить(false);
        who.пешком(false);
        if (this.копаетКРуде) {
            who.копатьЗаБлоками(false);
            this.копаетКРуде = false;
        }

        this.цель = null;
        this.место = null;
        this.строя = false;
        this.бью = null;
        this.рука = null;
        this.trip = -1;
    }

    private record Первая(Item кусок, BooleanSupplier была, Runnable сказана, ResourceLocation вид) {
    }

    private record Стоя(Vec3 глаза, BlockPos опора) {
    }

    private enum Шаг {
        ИДЁТ,
        ГОВОРИТ;
    }
}
