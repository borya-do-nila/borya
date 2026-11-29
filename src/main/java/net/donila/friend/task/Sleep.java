package net.donila.friend.task;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.talk.Sounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Sleep implements Task {
    static final int RANK = 3;
    static final int ДАЛЬ = 48;
    static final double ЛЕЧЬ = 2.0;
    static final double ЛЕЧЬ_ПО_ВЫСОТЕ = 1.5;
    static final long НОЧЬ_С = 12542L;
    static final long НОЧЬ_ДО = 23460L;
    public static final int ПРОВЕРЯТЬ = 20;
    static final int ИДТИ = 1200;
    private int идтиТиков = 1200;
    static final int ИСКАТЬ = 300;
    private final BedShelter навес = new BedShelter();
    private boolean ищет;
    private int искал;
    private int смотрел;
    static final int ПРИЦЕЛ = 8;
    static final int ЛОМАТЬ = 30;
    static final int ВЗМАХ = 6;
    private int ломал = -1;
    private boolean чужая;
    private long чужаяЦелаВидел = -1L;
    private int ворчал = -1;
    static final int ВОРЧАТЬ = 40;
    private Object взгляд;
    private long лёгВ = -1L;
    private boolean заТобойЛёг;
    private boolean лёгСТобой;
    public static final int ДОМ_ОЧЕНЬ_ДАЛЕКО = 300;
    private boolean лёгДнём;
    private boolean лёгВПути;
    private boolean вШахте;
    private boolean тыПоставил;
    static final double ВШАХТЕ_ДО = 7.0;
    private static final Object ИДУ_СПАТЬ_ЧЬЯ = new Object();
    private boolean лёгСухим;
    private boolean промок;
    public static final double ЖДАТЬ_У_КРОВАТИ = 16.0;
    public static final long РАЗБУДИЛИ = 1200L;
    static final long РАЗБУДИЛИ_БЕЗ_СИЛ = 200L;
    static final double ВЫСПАЛСЯ = 9.0;
    private boolean желает;
    private boolean пожелал;
    private boolean мокнет;
    private boolean мокнетБезСил;
    static final double СИЛ_НЕСТИ = 1.0;
    private boolean уступает;
    private Player уступаетКому;
    private long уступилДо = -1L;
    private boolean уступилСказал;
    private Player уступилКому;
    private BlockPos уступил;
    static final int УСТУПИЛ_ЖДАТЬ = 160;
    private int гонит = -1;
    static final int ГНАТЬ = 30;
    static final long УСТУПИТЬ = 200L;
    private BedShelter.Место куда;
    private BlockPos кровать;
    private BlockPos найдена;
    private boolean лёг;
    private boolean кончил;
    private int trip = -1;
    private int шёл;
    private final Set<BlockPos> плохие = new HashSet<>();
    private long ночьПлохих = -1L;
    static final int РЯДОМ_НИЧЬЯ = 24;
    static final int СПИТ_ДОЛГО = 100;
    private boolean немогуЛечь;
    static final double МОНСТРЫ_ВБОК = 8.0;
    static final double МОНСТРЫ_ВЫСОТА = 5.0;
    static final double ПОЖЕЛАТЬ_РЯДОМ = 16.0;
    static final double УШЁЛ = 6.0;
    private Player ворчалСтоя;

    static boolean неЛожится(ServerLevel мир, BoryaEntity who) {
        long в = who.разбудилиВ();
        if (в < 0L) {
            return false;
        } else {
            double сил = who.meters().value("энергия");
            long прошло = мир.getGameTime() - в;
            if (сил < 3.0 || who.разбудилиБезСил()) {
                return прошло < 200L;
            } else if (сил < 9.0 || !who.разбудилиДоУтра()) {
                return прошло < 1200L;
            } else if (мир.isDay()) {
                who.разбудилиЗабыть();
                return false;
            } else {
                return true;
            }
        }
    }

    @Override
    public String name() {
        return "спать";
    }

    @Override
    public int rank() {
        return this.лёг ? 50 : (this.занятКроватью() ? 15 : 3);
    }

    @Override
    public String doing() {
        if (this.лёг) {
            return "спит";
        } else if (this.ворчал >= 0) {
            return "ворчит: в его кровати лежат";
        } else if (this.гонит >= 0) {
            return "прогоняет жителя из своей кровати";
        } else {
            return this.кровать == null ? "" : (this.чужая ? "идёт в другую кровать " : "идёт к кровати ") + this.кровать.toShortString();
        }
    }

    boolean занятКроватью() {
        return this.ищет || this.ломал >= 0 || this.ворчал >= 0 || this.гонит >= 0 || this.уступилДо >= 0L;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.isSleeping()) {
            return true;
        }

        if (!(who.tickCount % 20 == 0 && who.level() instanceof ServerLevel мир)) {
            return false;
        }

        if (who.вПутиДомой() && !Tiredness.устал(who)) {
            return false;
        }

        if (who.hurtTime > 0) {
            return false;
        }

        BlockPos ждал = who.ждётНочиУ();
        if (ждал != null && (!Tiredness.устал(who) || !(мир.getBlockState(ждал).getBlock() instanceof BedBlock))) {
            who.ждётНочиУ(null);
        }

        if (!пораПоВремени(мир, who)) {
            return false;
        } else if (who.ждётНочиУ() != null && !пораЛечь(мир, who) && (ждётРядом(who) || who.tasks().current() instanceof Hide)) {
            return false;
        } else if (мир.getGameTime() < who.обиделсяДо()) {
            return false;
        } else if (неЛожится(мир, who) && !тыЛёг(мир, who)) {
            return false;
        } else {
            Task сейчас = who.tasks().current();
            if (сейчас != null && !(сейчас instanceof NothingToDo) && !(сейчас instanceof HomeIdle) && !Tiredness.устал(who)) {
                return false;
            } else {
                who.кровать().проверить(who);
                who.кровать().изМешка(who, мир);
                BlockPos куда = кудаЛечь(мир, who);
                if (куда != null && !this.плохие(мир).contains(куда) && пораСпать(who)) {
                    this.найдена = куда;
                    return true;
                } else {
                    return false;
                }
            }
        }
    }

    static boolean можноСпать(ServerLevel мир) {
        return !мир.isDay();
    }

    public static boolean ждётРядом(BoryaEntity who) {
        BlockPos кровать = who.ждётНочиУ();
        if (кровать == null) {
            return false;
        }

        Vec3 к = Vec3.atBottomCenterOf(кровать);
        double dx = who.getX() - к.x;
        double dz = who.getZ() - к.z;
        return dx * dx + dz * dz <= 256.0;
    }

    static boolean тыЛёг(ServerLevel мир, BoryaEntity who) {
        for (ServerPlayer игрок : мир.players()) {
            if (игрок.isSleeping() && игрок.distanceToSqr(who) <= 2304.0) {
                return true;
            }
        }

        return false;
    }

    static boolean пораПоВремени(ServerLevel мир, BoryaEntity who) {
        if (who.свояШахта().вПоходе()) {
            return Tiredness.отдыхает(who);
        }

        if (!who.шахта().заперта() && !who.заМнойДалеко()) {
            boolean заМной = who.switched("ходить за мной");
            if (!Tiredness.отдыхает(who) && (!Tiredness.устал(who) || заМной)) {
                return !можноСпать(мир) ? false : ночь(мир) && !заМной && !who.шахта().сам().тренировочнаяНочь(who) || тыЛёг(мир, who);
            } else {
                return true;
            }
        } else {
            return кроватьВШахте(мир, who) != null || можноСпать(мир) && тыЛёг(мир, who);
        }
    }

    static boolean вПутиДалеко(BoryaEntity who) {
        HomeMemory.Дом д = who.дом().дом();
        return who.вПутиДомой() && д != null && Math.hypot(who.getX() - д.x(), who.getZ() - д.z()) > 32.0;
    }

    static boolean пораЛечь(ServerLevel мир, BoryaEntity who) {
        if (!who.шахта().заперта() && !who.заМнойДалеко()) {
            if (вПутиДалеко(who) && Tiredness.устал(who)) {
                return true;
            }

            if (Tiredness.отдыхает(who)) {
                return true;
            }

            if (!можноСпать(мир)) {
                return false;
            }

            boolean заМной = who.switched("ходить за мной");
            return ночь(мир) && !заМной && (!who.шахта().сам().тренировочнаяНочь(who) || Tiredness.устал(who)) || тыЛёг(мир, who);
        } else {
            return кроватьВШахте(мир, who) != null || можноСпать(мир) && тыЛёг(мир, who);
        }
    }

    public static boolean естьГдеЛечь(BoryaEntity who) {
        return who.level() instanceof ServerLevel мир && кудаЛечь(мир, who) != null;
    }

    public static boolean домОченьДалеко(BoryaEntity who) {
        BlockPos своя = who.кровать().где();
        return своя != null && своя.distSqr(who.blockPosition()) > 90000.0;
    }

    static String случайСна(BoryaEntity who, boolean сТобой) {
        double сил = who.meters().value("энергия");
        return сТобой ? "лёг с тобой" : (сил <= 1.0 ? "без сил" : (сил < 5.0 ? "уставший" : "бодрый"));
    }

    static BlockPos кудаЛечь(ServerLevel мир, BoryaEntity who) {
        BlockPos своя = who.кровать().где();
        long сейчас = мир.getGameTime();
        if (who.шахта().заперта()) {
            BlockPos вШахте = кроватьВШахте(мир, who);
            if (вШахте != null) {
                return вШахте;
            }

            if (!тыЛёг(мир, who)) {
                return null;
            }

            BlockPos ничья = ничьяРядом(мир, who, сейчас, 24, false, true);
            return ничья != null ? ничья : сЖителемРядом(мир, who, сейчас, 24);
        } else if (своя == null
            || !who.кровать().доступна(своя, мир)
            || who.кровать().уступлена(своя, сейчас)
            || !(своя.distSqr(who.blockPosition()) <= 2304.0)
            || !свободна(мир, своя)
                && !занятаЖителем(мир, своя)
                && BoryaBed.изголовье(мир, своя)
                && (!занятаИгроком(мир, своя) || кудаВместо(мир, who, своя) == null)) {
            boolean своейНет = своя == null || !who.кровать().доступна(своя, мир) || своя.distSqr(who.blockPosition()) > 2304.0;
            if (Tiredness.устал(who)) {
                BlockPos рядом = ничьяРядом(мир, who, сейчас, 48, Tiredness.безСил(who), true);
                if (рядом != null) {
                    return рядом;
                } else {
                    BlockPos сЖителем = сЖителемРядом(мир, who, сейчас, 48);
                    if (сЖителем != null) {
                        return сЖителем;
                    } else if (вПутиДалеко(who)) {
                        return null;
                    } else {
                        return своя == null
                                || !who.кровать().доступна(своя, мир)
                                || who.кровать().уступлена(своя, сейчас)
                                || !(своя.distSqr(who.blockPosition()) <= 90000.0)
                                || !свободна(мир, своя) && !занятаЖителем(мир, своя) && BoryaBed.изголовье(мир, своя)
                            ? null
                            : своя;
                    }
                }
            } else if (своейНет || who.switched("ходить за мной") && тыЛёг(мир, who)) {
                BlockPos ничья = ничьяРядом(мир, who, сейчас);
                if (ничья == null) {
                    ничья = ничьяРядом(мир, who, сейчас, 24, false, true);
                }

                return ничья != null ? ничья : сЖителемРядом(мир, who, сейчас, 24);
            } else {
                return null;
            }
        } else {
            return своя;
        }
    }

    public static BlockPos кроватьВШахте(ServerLevel мир, BoryaEntity who) {
        if (who.шахта().заперта() && Tiredness.устал(who)) {
            BlockPos твоя = who.кирка().тыПоставилКровать(who);
            if (твоя != null && свободна(мир, твоя) && who.кровать().доступна(твоя, мир)) {
                return твоя;
            } else {
                return Tiredness.безСил(who) ? ничьяРядом(мир, who, мир.getGameTime(), 24, false, false) : null;
            }
        } else {
            return null;
        }
    }

    static BlockPos ничьяРядом(ServerLevel мир, BoryaEntity who, long сейчас) {
        return ничьяРядом(мир, who, сейчас, 24, false, false);
    }

    static BlockPos ничьяРядом(ServerLevel мир, BoryaEntity who, long сейчас, int даль, boolean твоюМожно, boolean жителяМожно) {
        Set<BlockPos> игроков = твоюМожно ? Set.of() : BoryaBed.кроватиТвои(мир, who);
        return мир.getPoiManager()
            .findClosest(
                тип -> тип.is(PoiTypes.HOME),
                где -> свободна(мир, где) && !игроков.contains(где) && who.кровать().доступна(где, мир) && !who.кровать().уступлена(где, сейчас),
                who.blockPosition(),
                даль,
                жителяМожно ? Occupancy.ANY : Occupancy.HAS_SPACE
            )
            .orElse(null);
    }

    static BlockPos сЖителемРядом(ServerLevel мир, BoryaEntity who, long сейчас, int даль) {
        Set<BlockPos> игроков = BoryaBed.кроватиТвои(мир, who);
        return мир.getPoiManager()
            .findClosest(
                тип -> тип.is(PoiTypes.HOME),
                где -> занятаЖителем(мир, где) && !игроков.contains(где) && who.кровать().доступна(где, мир) && !who.кровать().уступлена(где, сейчас),
                who.blockPosition(),
                даль,
                Occupancy.ANY
            )
            .orElse(null);
    }

    static boolean занятаЖителем(ServerLevel мир, BlockPos где) {
        return занявший(мир, где) instanceof Villager;
    }

    public static boolean спитДолго(BoryaEntity who) {
        return who.isSleeping() && who.tasks().current() instanceof Sleep сон && сон.лёг && сон.лёгВ >= 0L && who.level().getGameTime() - сон.лёгВ >= 100L;
    }

    public static boolean идётСпать(BoryaEntity who) {
        Task сейчас = who.tasks().current();
        return who.isSleeping() || сейчас instanceof Sleep || сейчас instanceof BedCarry || пораСпать(who);
    }

    public static boolean пораСпать(BoryaEntity who) {
        return who.level() instanceof ServerLevel мир && !who.ordered() && !who.isSleeping() && пораПоВремени(мир, who) ? кудаЛечь(мир, who) != null : false;
    }

    static BlockPos кудаВместо(ServerLevel мир, BoryaEntity who, BlockPos своя) {
        BlockPos пара = парная(мир, своя);
        if (пара != null && свободна(мир, пара)) {
            return пара;
        } else {
            long сейчас = мир.getGameTime();
            BlockPos свободная = мир.getPoiManager()
                .findClosest(
                    тип -> тип.is(PoiTypes.HOME),
                    где -> !где.equals(своя) && свободна(мир, где) && who.кровать().доступна(где, мир) && !who.кровать().уступлена(где, сейчас),
                    своя,
                    48,
                    Occupancy.HAS_SPACE
                )
                .orElse(null);
            if (свободная != null) {
                return свободная;
            } else {
                return пара != null && занятаЖителем(мир, пара)
                    ? пара
                    : мир.getPoiManager()
                        .findClosest(
                            тип -> тип.is(PoiTypes.HOME),
                            где -> !где.equals(своя) && занятаЖителем(мир, где) && who.кровать().доступна(где, мир) && !who.кровать().уступлена(где, сейчас),
                            своя,
                            48,
                            Occupancy.ANY
                        )
                        .orElse(null);
            }
        }
    }

    static BlockPos парная(ServerLevel мир, BlockPos голова) {
        BlockState s = мир.getBlockState(голова);
        if (!(s.getBlock() instanceof BedBlock)) {
            return null;
        }

        Direction смотрит = s.getValue(BedBlock.FACING);

        for (Direction бок : new Direction[]{смотрит.getClockWise(), смотрит.getCounterClockWise()}) {
            BlockPos рядом = голова.relative(бок);
            BlockState т = мир.getBlockState(рядом);
            if (т.getBlock() instanceof BedBlock && т.getValue(BedBlock.PART) == BedPart.HEAD && т.getValue(BedBlock.FACING) == смотрит) {
                return рядом;
            }
        }

        return null;
    }

    static LivingEntity занявший(ServerLevel мир, BlockPos где) {
        for (ServerPlayer игрок : мир.players()) {
            if (игрок.isSleeping() && где.equals(игрок.getSleepingPos().orElse(null))) {
                return игрок;
            }
        }

        return мир.getEntitiesOfClass(LivingEntity.class, new AABB(где).inflate(1.0), е -> е.isSleeping() && где.equals(е.getSleepingPos().orElse(null)))
            .stream()
            .findFirst()
            .orElse(null);
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        this.немогуЛечь = false;
        this.шёл = 0;
        this.trip = -1;
        this.ищет = false;
        this.ломал = -1;
        this.гонит = -1;
        this.желает = false;
        this.пожелал = false;
        this.мокнет = false;
        this.мокнетБезСил = false;
        this.уступает = false;
        this.уступаетКому = null;
        this.уступилДо = -1L;
        this.уступилКому = null;
        this.уступил = null;
        this.заТобойЛёг = false;
        this.лёгСТобой = false;
        if (Tiredness.отдыхает(who) && who.switched("ходить за мной") && естьГдеЛечь(who) && !who.шахта().заперта() && !who.заМнойДалеко()) {
            who.flip("ходить за мной", false);
            McFriend.LOGGER.info("Боря: сил нет — иду спать, «ходи за мной» снял");
        }

        this.лёг = who.isSleeping();
        if (this.лёг) {
            this.кровать = who.getSleepingPos().orElse(null);
            this.лёгВ = who.level().getGameTime();
            this.лёгДнём = who.level().isDay();
            this.лёгВПути = вПутиДалеко(who);
            this.заТобойЛёг = who.switched("ходить за мной") && !Tiredness.отдыхает(who);
            this.лёгСТобой = this.заТобойЛёг || мирГроза(who) && тыЛёгРядом(who);
            this.вШахте = who.шахта().заперта() && Tiredness.устал(who) && !тыЛёгРядом(who);
            if (this.вШахте) {
                this.заТобойЛёг = false;
                this.лёгСТобой = false;
            }

            this.тыПоставил = false;
            who.bubble().спит(true);
            McFriend.LOGGER.info("Боря: сплю дальше");
        } else {
            this.кровать = this.найдена;
            this.лёгВ = -1L;
            BlockPos вШахте = who.level() instanceof ServerLevel мирШ ? кроватьВШахте(мирШ, who) : null;
            this.вШахте = вШахте != null && вШахте.equals(this.кровать) && !тыЛёгРядом(who);
            this.тыПоставил = this.вШахте && who.кирка().тыПоставилКровать(who) != null && this.кровать.equals(who.кирка().тыПоставилКровать(who));
            this.чужая = this.кровать != null && !this.кровать.equals(who.кровать().где());
            this.ворчал = -1;
            if (this.кровать != null && who.level() instanceof ServerLevel мир) {
                if (BoryaBed.изголовье(мир, this.кровать) && !свободна(мир, this.кровать)) {
                    BlockPos пара = парная(мир, this.кровать);
                    if (пара != null && свободна(мир, пара) && !занятаЖителем(мир, this.кровать)) {
                        McFriend.LOGGER.info("Боря: на моей половине двойной лежат — лягу на другую {}", пара.toShortString());
                        this.кровать = пара;
                        this.чужая = true;
                        who.кровать().замена(мир, пара);
                    } else if (!занятаИгроком(мир, this.кровать) && !занятаЖителем(мир, this.кровать)) {
                        this.кончил = true;
                        return;
                    }
                } else if (this.чужая) {
                    who.кровать().замена(мир, this.кровать);
                }

                who.безЛопаты(true);
                who.вплавь(true);
                if (!who.sendTo(this.кровать)) {
                    this.неПройти(who, "ноги не взяли цель");
                } else {
                    this.trip = who.trip();
                    this.идтиТиков = 1200 + (int)(Math.sqrt(this.кровать.distSqr(who.blockPosition())) / 3.0 * 20.0);
                    if (Tiredness.безСил(who)) {
                        this.пожелал = this.пожелал | Remark.сказать(who, Lines.БЕЗ_СИЛ, null);
                    } else if (Tiredness.устал(who) && мир.isRainingAt(who.blockPosition().above())) {
                        this.пожелал = this.пожелал | Remark.сказать(who, Lines.СПАТЬ_ПОД_ДОЖДЁМ, null);
                    } else if (ночь(мир) && кому(мир, who) == null) {
                        this.пожелал = this.пожелал | Remark.сказать(who, Lines.ИДУ_СПАТЬ, ИДУ_СПАТЬ_ЧЬЯ);
                    }

                    McFriend.LOGGER.info("Боря: иду спать — кровать {}", this.кровать.toShortString());
                }
            } else {
                this.кончил = true;
            }
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.кончил && this.кровать != null && who.level() instanceof ServerLevel мир) {
            if (!this.лёг) {
                if (this.уступилДо >= 0L) {
                    this.уступилИдти(who, мир);
                } else if (!пораПоВремени(мир, who)) {
                    if (this.идёт(who)) {
                        who.stop();
                    }

                    this.навес.бросить();
                    this.кончил = true;
                    McFriend.LOGGER.info("Боря: не пора спать — не иду (утро, или ты встал)");
                } else {
                    if (this.желает) {
                        if (who.bubble().моя(this)) {
                            return;
                        }

                        this.желает = false;
                    }

                    if (this.гонит >= 0) {
                        this.гнать(who, мир);
                    } else if (this.ломал >= 0) {
                        this.ломать(who, мир);
                    } else if (this.ищет) {
                        this.искатьНавес(who, мир);
                    } else if (this.ворчал >= 0) {
                        this.ворчать(who, мир);
                    } else if (!this.ворчитСтоя(who)) {
                        if (!this.чужая && who.tickCount % 20 == 0) {
                            who.кровать().проверить(who);
                            if (!this.кровать.equals(who.кровать().где())) {
                                if (this.идёт(who)) {
                                    who.stop();
                                }

                                this.кончил = true;
                                if (who.кровать().где() != null) {
                                    Remark.сказать(who, Lines.КРОВАТЬ_СМЕНИЛАСЬ_В_ПУТИ, null);
                                }

                                McFriend.LOGGER.info("Боря: кровать {} больше не моя — иду к своей", this.кровать.toShortString());
                                return;
                            }
                        }

                        if (BoryaBed.изголовье(мир, this.кровать) && this.чужая && BoryaBed.видитМесто(who, this.кровать)) {
                            this.чужаяЦелаВидел = мир.getGameTime();
                        }

                        if (!BoryaBed.изголовье(мир, this.кровать)) {
                            if (this.чужая && BoryaBed.заметилПропажу(who, this.кровать, this.чужаяЦелаВидел)) {
                                if (this.идёт(who)) {
                                    who.stop();
                                }

                                if (!this.вместо(who, мир)) {
                                    this.неДошёл(who, "кровать на ночь сломали, другой нет");
                                }

                                return;
                            }
                        } else if (!свободна(мир, this.кровать)) {
                            if (this.чужая && !занятаЖителем(мир, this.кровать)) {
                                if (this.идёт(who)) {
                                    who.stop();
                                }

                                if (!this.вместо(who, мир)) {
                                    this.неДошёл(who, "и эту кровать заняли, другой нет");
                                }

                                return;
                            }

                            if (!занятаИгроком(мир, this.кровать) && !занятаЖителем(мир, this.кровать)) {
                                if (this.идёт(who)) {
                                    who.stop();
                                }

                                this.неДошёл(who, "кровать занята или её нет");
                                return;
                            }
                        }

                        if (рядом(who, this.кровать)) {
                            if (this.идёт(who)) {
                                who.stop();
                            }

                            if (!BoryaBed.изголовье(мир, this.кровать)) {
                                if (this.чужая) {
                                    if (!this.вместо(who, мир)) {
                                        this.неДошёл(who, "кровать на ночь сломали, другой нет");
                                    }
                                } else {
                                    who.кровать().нетНаМесте(who);
                                    this.кончил = true;
                                }
                            } else if (!пораЛечь(мир, who)) {
                                this.ждать(who);
                            } else if (!this.чужая && занятаИгроком(мир, this.кровать)) {
                                this.ворчал = 0;
                            } else if (занятаЖителем(мир, this.кровать)) {
                                this.гонит = 0;
                            } else {
                                if (!this.чужая && !this.мокнет && BoryaBed.подДождём(мир, this.кровать)) {
                                    if (who.meters().value("энергия") < 1.0) {
                                        who.кровать().мокну(who, "сил нет переносить");
                                        this.мокнет = true;
                                        this.мокнетБезСил = true;
                                    } else if (who.кровать().можноПеренести(мир)) {
                                        this.ищет = true;
                                        this.искал = 0;
                                        this.смотрел = 0;
                                        this.навес.искать(who, this.кровать, Set.of());
                                        McFriend.LOGGER.info("Боря: на кровать {} льёт — ищу навес", this.кровать.toShortString());
                                        return;
                                    }
                                }

                                this.лечь(who);
                            }
                        } else if (!this.идёт(who)) {
                            this.неПройти(
                                who,
                                String.format(Locale.ROOT, "ноги встали в %.1f бл от кровати", who.position().distanceTo(Vec3.atBottomCenterOf(this.кровать)))
                            );
                        } else {
                            if (++this.шёл > this.идтиТиков) {
                                who.stop();
                                this.неПройти(who, "за " + this.идтиТиков / 20 + " с не дошёл");
                            }
                        }
                    }
                }
            } else if (!who.isSleeping()) {
                this.встал(who, "разбудили");
                if (who.hurtTime > 0) {
                    Remark.сказать(who, Lines.УДАРИЛИ_СОННОГО, null, Set.of(случайСна(who, this.лёгСТобой)));
                }
            } else if (this.уступает) {
                this.уступить(who, мир);
            } else if (this.заТобойЛёг && who.switched("ходить за мной") && тыУшёл(мир, who)) {
                who.stopSleeping();
                this.встал(who, "ты встал и ушёл — иду за тобой");
                this.сказатьВставая(who, мир);
            } else if (this.вШахте) {
                if (who.meters().value("энергия") >= 7.0) {
                    who.stopSleeping();
                    this.встал(who, "в шахте выспался до 7");
                    who.кирка().проснулсяВШахте(who, мир, this.кровать);
                }
            } else {
                if (this.лёгДнём && ночь(мир)) {
                    this.лёгДнём = false;
                }

                if (!this.промок && this.лёгСухим && who.tickCount % 20 == 0 && BoryaBed.подДождём(мир, this.кровать)) {
                    this.промок = true;
                }

                if (мир.isDay()) {
                    if (this.лёгДнём && (Tiredness.отдыхает(who) || this.лёгВПути && who.meters().value("энергия") < 5.0)) {
                        return;
                    }

                    who.stopSleeping();
                    this.встал(who, this.лёгДнём ? "отдохнул до 5" : "утро");
                    if (!this.лёгДнём) {
                        boolean невыспался = !this.промок && who.meters().value("энергия") < 5.0;
                        who.обУсталости().утром(who, невыспался ? Lines.НЕ_ВЫСПАЛСЯ : (this.промок ? Lines.ПРОМОК_ВО_СНЕ : Lines.УТРО));
                    }
                }
            }
        }
    }

    private void искатьНавес(BoryaEntity who, ServerLevel мир) {
        if (!свободна(мир, this.кровать)) {
            this.ищет = false;
            this.навес.бросить();
            this.неДошёл(who, "кровать занята или её нет");
        } else if (!BoryaBed.подДождём(мир, this.кровать)) {
            this.ищет = false;
            this.навес.бросить();
            McFriend.LOGGER.info("Боря: дождь над кроватью кончился — ложусь");
            this.лечь(who);
        } else {
            BlockState s = мир.getBlockState(this.кровать);
            Vec3 середина = BoryaBed.середина(this.кровать, s.getValue(BedBlock.FACING));
            this.глядеть(who, середина);
            this.смотрел++;
            this.навес.tick(who);
            BedShelter.Место место = this.навес.место();
            if (место == null || this.смотрел >= 8 && !(Gaze.вбокДо(who, середина) > 15.0) || this.смотрел >= 30) {
                if (место != null) {
                    this.ищет = false;
                    this.куда = место;
                    this.ломал = 0;
                    Remark.сказать(who, Lines.НЕСУ_КРОВАТЬ, null);
                } else {
                    if (this.навес.нет() || ++this.искал > 300) {
                        String почему = this.навес.нет() ? this.навес.итог() : "искал 15 с";
                        this.ищет = false;
                        this.навес.бросить();
                        who.кровать().мокну(who, почему);
                        this.мокнет = true;
                        this.лечь(who);
                    }
                }
            }
        }
    }

    private void ломать(BoryaEntity who, ServerLevel мир) {
        if (!свободна(мир, this.кровать)) {
            this.трещиныПрочь(who, мир);
            this.ломал = -1;
            this.неДошёл(who, "кровать занята или её нет");
        } else {
            BlockState s = мир.getBlockState(this.кровать);
            Direction смотрит = s.getValue(BedBlock.FACING);
            BlockPos ноги = this.кровать.relative(смотрит.getOpposite());
            this.глядеть(who, BoryaBed.середина(this.кровать, смотрит));
            if (this.ломал % 6 == 0) {
                who.swing(InteractionHand.MAIN_HAND);
                SoundType звук = s.getSoundType();
                мир.playSound((Player)null, this.кровать, звук.getHitSound(), SoundSource.BLOCKS, (звук.getVolume() + 1.0F) / 8.0F, звук.getPitch() * 0.5F);
                Vec3 середина = BoryaBed.середина(this.кровать, смотрит);
                мир.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), середина.x, середина.y + 0.1, середина.z, 6, 0.3, 0.05, 0.3, 0.02);
            }

            this.ломал++;
            int стадия = Math.min(9, this.ломал * 10 / 30);
            мир.destroyBlockProgress(who.getId(), this.кровать, стадия);
            мир.destroyBlockProgress(-1 - who.getId(), ноги, стадия);
            who.кровать().трещины(стадия);
            if (this.ломал >= 30) {
                this.трещиныПрочь(who, мир);
                this.ломал = -1;
                who.кровать().проверить(who);
                if (!this.кровать.equals(who.кровать().где())) {
                    this.ужеНеМоя(who);
                } else {
                    who.кровать().мимоСнял(Gaze.вбокДо(who, BoryaBed.середина(this.кровать, смотрит)));
                    who.кровать().взял(who, мир, this.куда.голова(), this.куда.смотрит());
                    this.неГлядеть(who);
                    this.кровать = null;
                    this.кончил = true;
                }
            }
        }
    }

    private void трещиныПрочь(BoryaEntity who, ServerLevel мир) {
        мир.destroyBlockProgress(who.getId(), this.кровать, -1);
        BlockState s = мир.getBlockState(this.кровать);
        if (s.getBlock() instanceof BedBlock) {
            мир.destroyBlockProgress(-1 - who.getId(), this.кровать.relative(s.getValue(BedBlock.FACING).getOpposite()), -1);
        }

        who.кровать().трещины(-1);
    }

    private void ворчать(BoryaEntity who, ServerLevel мир) {
        LivingEntity кто = занявший(мир, this.кровать);
        BlockState s = мир.getBlockState(this.кровать);
        Vec3 смотреть = кто != null
            ? кто.getEyePosition()
            : (s.getBlock() instanceof BedBlock ? BoryaBed.середина(this.кровать, s.getValue(BedBlock.FACING)) : Vec3.atCenterOf(this.кровать));
        if (кто != null) {
            this.глядеть(who, кто);
        } else {
            this.глядеть(who, смотреть);
        }

        if (this.ворчал == 0) {
            who.кровать().ворчит(who, мир, кто == null ? "кто-то" : (кто instanceof ServerPlayer ? "ты" : кто.getName().getString()));
            if (!Remark.сказать(who, Lines.КРОВАТЬ_ЗАНЯЛ, this)) {
                Sounds.голосом(who, "ворчит");
            }
        }

        if (++this.ворчал >= 40) {
            this.ворчал = -1;
            who.кровать().мимоВорча(Gaze.вбокДо(who, смотреть));
            this.неГлядеть(who);
            if (!свободна(мир, this.кровать)) {
                if (!this.вместо(who, мир)) {
                    this.кончил = true;
                    McFriend.LOGGER.info("Боря: в моей кровати лежат, а другой свободной нет — не сплю");
                }
            }
        }
    }

    private boolean вместо(BoryaEntity who, ServerLevel мир) {
        BlockPos своя = who.кровать().где();
        BlockPos куда = своя == null ? null : кудаВместо(мир, who, своя);
        if (куда != null && !this.плохие(мир).contains(куда)) {
            this.кровать = куда;
            this.чужая = true;
            this.шёл = 0;
            who.кровать().замена(мир, куда);
            if (!who.sendTo(куда)) {
                return false;
            }

            this.trip = who.trip();
            McFriend.LOGGER.info("Боря: иду спать в другую — {}", куда.toShortString());
            return true;
        } else {
            return false;
        }
    }

    private Mob монстрУКровати(BoryaEntity who) {
        return who.level()
            .getEntitiesOfClass(Mob.class, new AABB(this.кровать).inflate(8.0, 5.0, 8.0), Enemies::злой)
            .stream()
            .min(Comparator.comparingDouble(who::distanceToSqr))
            .orElse(null);
    }

    private void лечь(BoryaEntity who) {
        Mob монстр = this.монстрУКровати(who);
        if (монстр != null) {
            if (!this.немогуЛечь) {
                this.немогуЛечь = true;
                McFriend.LOGGER.info("Боря: у кровати {} — не могу лечь", монстр.getType().getDescription().getString());
                Remark.сказать(who, Lines.БОЙ_НЕ_ЛЕЧЬ, this);
            }

            if (who.tickCount % 60 < 20) {
                this.глядеть(who, монстр.getEyePosition());
            } else {
                this.неГлядеть(who);
            }
        } else {
            if (this.немогуЛечь) {
                this.немогуЛечь = false;
                this.неГлядеть(who);
                McFriend.LOGGER.info("Боря: монстры ушли — ложусь");
            }

            if (!this.чужая) {
                who.кровать().проверить(who);
                if (!this.кровать.equals(who.кровать().где())) {
                    this.ужеНеМоя(who);
                    return;
                }
            }

            if (!this.пожелал && this.мокнет && Remark.сказать(who, this.мокнетБезСил ? Lines.МОКНУ_БЕЗ_СИЛ : Lines.МОКНУ, this)) {
                this.пожелал = true;
                this.желает = true;
            } else if (!this.пожелал && who.level().isDay() && Tiredness.отдыхает(who) && Remark.сказать(who, Lines.СПЛЮ_ДНЁМ, this)) {
                this.пожелал = true;
                this.желает = true;
            } else {
                boolean своё = who.bubble().моя(this);
                if (!who.bubble().говорит() || своё) {
                    boolean спасибо = this.тыПоставил
                        && !своё
                        && !this.пожелал
                        && !this.кровать.equals(who.кирка().поблагодарилЗа)
                        && Remark.сказать(who, Lines.СОН_ТЫ_ПОСТАВИЛ, this);
                    if (спасибо) {
                        who.кирка().поблагодарилЗа = this.кровать.immutable();
                    }

                    this.пожелал |= спасибо;
                    boolean желаю = !спасибо && !своё && !this.пожелал && this.пожелать(who);
                    this.пожелал |= желаю;
                    this.неГлядеть(who);
                    who.startSleeping(this.кровать);
                    who.разбудилиЗабыть();
                    who.bubble().спит(true, желаю || своё || спасибо);
                    this.лёг = true;
                    this.лёгСТобой = !this.вШахте && who.switched("ходить за мной") && !Tiredness.отдыхает(who) || мирГроза(who) && тыЛёгРядом(who);
                    this.лёгВ = who.level().getGameTime();
                    this.заТобойЛёг = !this.вШахте && who.switched("ходить за мной") && !Tiredness.отдыхает(who);
                    this.лёгДнём = who.level().isDay();
                    this.лёгВПути = вПутиДалеко(who);
                    this.лёгСухим = !(who.level() instanceof ServerLevel м && BoryaBed.подДождём(м, this.кровать));
                    this.промок = false;
                    who.ждётНочиУ(null);
                    McFriend.LOGGER.info("Боря: лёг спать — кровать {}", this.кровать.toShortString());
                }
            }
        }
    }

    private boolean пожелать(BoryaEntity who) {
        if (!(who.level() instanceof ServerLevel мир)) {
            return false;
        } else {
            ServerPlayer var10 = кому(мир, who);
            long сейчас = мир.getGameTime();
            BlockPos пара = парная(мир, this.кровать);
            boolean рядомНаДвойной = false;

            for (ServerPlayer игрок : мир.players()) {
                if (пара != null && игрок.isSleeping() && пара.equals(игрок.getSleepingPos().orElse(null))) {
                    var10 = игрок;
                    рядомНаДвойной = true;
                    break;
                }
            }

            ResourceLocation вид = рядомНаДвойной ? Lines.ДВОЙНАЯ : (мир.isThundering() && !ночь(мир) ? Lines.ГРОЗА_ДНЁМ : Lines.СПОКОЙНОЙ_НОЧИ);
            if (who.шахта().сам().хотелДраться(who)) {
                вид = Lines.БОЙ_ХОТЕЛ_ДРАТЬСЯ;
            }

            if (var10 != null && Lines.знаем(вид) && who.said().можно(вид, сейчас)) {
                Lines.Фраза фраза = Lines.про(вид, who, who.met(), who.getRandom());
                if (фраза.пусто()) {
                    return false;
                }

                who.said().сказал(вид, сейчас);
                who.met().встретил(вид);
                who.bubble().сказатьСЛицом(фраза, this);
                who.diary().write(сейчас, "сказал игроку", "«" + фраза.текст() + "»", "", 1, this.name(), "ты уже лёг спать, и я лёг");
                McFriend.LOGGER.info("Боря: «{}» — ты уже лежишь", фраза.текст());
                return true;
            } else {
                return false;
            }
        }
    }

    private static ServerPlayer кому(ServerLevel мир, BoryaEntity who) {
        for (ServerPlayer игрок : мир.players()) {
            if (игрок.isSleeping() && игрок.distanceTo(who) <= 16.0) {
                return игрок;
            }
        }

        return null;
    }

    private void гнать(BoryaEntity who, ServerLevel мир) {
        if (занявший(мир, this.кровать) instanceof Villager житель) {
            this.глядеть(who, житель);
            if (this.гонит == 0) {
                this.сказатьЖителю(who, мир);
            }

            if (++this.гонит >= 30) {
                житель.stopSleeping();
                житель.getBrain()
                    .getMemory(MemoryModuleType.HOME)
                    .filter(дом -> дом.pos().equals(this.кровать) && дом.dimension() == мир.dimension())
                    .ifPresent(дом -> {
                        житель.getBrain().eraseMemory(MemoryModuleType.HOME);
                        мир.getPoiManager().release(this.кровать);
                    });
                this.гонит = -1;
                this.неГлядеть(who);
                McFriend.LOGGER.info("Боря: прогнал жителя из {} кровати {}", this.чужая ? "чужой" : "своей", this.кровать.toShortString());
            }
        } else {
            this.гонит = -1;
            this.неГлядеть(who);
        }
    }

    private void ждать(BoryaEntity who) {
        boolean уже = this.кровать.equals(who.ждётНочиУ());
        who.ждётНочиУ(this.кровать);
        this.неГлядеть(who);
        this.кончил = true;
        McFriend.LOGGER.info("Боря: устал — жду ночи у кровати {}, брожу рядом", this.кровать.toShortString());
        if (!уже) {
            Remark.сказать(who, Lines.ЖДУ_НОЧИ, null);
        }
    }

    public static boolean разбудить(BoryaEntity who, Player ты) {
        if (who.isSleeping() && who.tasks().current() instanceof Sleep сон) {
            double var5 = who.meters().value("энергия");
            who.разбудили(who.level().getGameTime(), var5 >= 9.0, var5 < 3.0);
            who.stopSleeping();
            сон.встал(who, "разбудил ты — колесом");
            who.ворчать(Lines.РАЗБУДИЛ, Set.of(Lines.меткаЭнергии(var5)), ты);
            return true;
        } else {
            return false;
        }
    }

    static boolean тыУшёл(ServerLevel мир, BoryaEntity who) {
        ServerPlayer ближний = null;
        double ближе = Double.MAX_VALUE;

        for (ServerPlayer игрок : мир.players()) {
            double даль = игрок.distanceToSqr(who);
            if (!игрок.isSpectator() && даль < ближе) {
                ближе = даль;
                ближний = игрок;
            }
        }

        return ближний != null && !ближний.isSleeping() && ближе > 36.0;
    }

    private void сказатьВставая(BoryaEntity who, ServerLevel мир) {
        long сейчас = мир.getGameTime();
        if (Lines.знаем(Lines.ВСТАЛ_ЗА_ТОБОЙ) && who.said().можно(Lines.ВСТАЛ_ЗА_ТОБОЙ, сейчас)) {
            Lines.Фраза фраза = Lines.про(Lines.ВСТАЛ_ЗА_ТОБОЙ, who, who.met(), who.getRandom());
            if (!фраза.пусто()) {
                who.said().сказал(Lines.ВСТАЛ_ЗА_ТОБОЙ, сейчас);
                who.met().встретил(Lines.ВСТАЛ_ЗА_ТОБОЙ);
                who.bubble().сказатьСЛицом(фраза, this);
            }
        }
    }

    private void сказатьЖителю(BoryaEntity who, ServerLevel мир) {
        long сейчас = мир.getGameTime();
        ResourceLocation вид = this.чужая ? Lines.ЖИТЕЛЬ_В_ЧУЖОЙ : Lines.ЖИТЕЛЬ_В_КРОВАТИ;
        if (Lines.знаем(вид) && who.said().можно(вид, сейчас)) {
            Lines.Фраза фраза = Lines.про(вид, who, who.met(), who.getRandom());
            if (!фраза.пусто()) {
                who.said().сказал(вид, сейчас);
                who.met().встретил(вид);
                who.bubble().сказатьСЛицом(фраза, this);
                return;
            }
        }

        Sounds.голосом(who, "ворчит");
    }

    public static boolean уступить(BoryaEntity who, BlockPos кровать, Player ты) {
        if (who.isSleeping() && кровать.equals(who.getSleepingPos().orElse(null)) && who.tasks().current() instanceof Sleep сон && сон.лёг) {
            сон.уступает = true;
            сон.уступаетКому = ты;
            return true;
        } else {
            return false;
        }
    }

    private void уступить(BoryaEntity who, ServerLevel мир) {
        this.уступает = false;
        this.желает = false;
        BlockPos была = this.кровать;
        who.stopSleeping();
        who.bubble().спит(false);
        this.лёг = false;
        this.лёгВ = -1L;
        String чья = была.equals(who.кровать().где()) ? "своя" : (BoryaBed.кроватиИгроков(мир).contains(была) ? "твоя" : "ничья");
        Player ты = this.уступаетКому;
        this.уступаетКому = null;
        boolean сказал = ты != null ? who.ворчать(Lines.УСТУПИЛ, Set.of(чья), ты) : Remark.сказать(who, Lines.УСТУПИЛ, this, Set.of(чья));
        if (!сказал) {
            Sounds.голосом(who, "ворчит");
        }

        long сейчас = мир.getGameTime();
        who.кровать().уступил(была, сейчас + 200L);
        this.уступилДо = сейчас + (сказал ? 160 : 20);
        this.уступилСказал = сказал;
        this.уступилКому = ты;
        this.уступил = была;
        if (ты != null) {
            this.глядеть(who, ты);
        }
    }

    private void уступилИдти(BoryaEntity who, ServerLevel мир) {
        long сейчас = мир.getGameTime();
        if (сейчас >= this.уступилДо || this.уступилСказал && who.ворчитНа() == null) {
            BlockPos была = this.уступил;
            this.уступилДо = -1L;
            this.уступилКому = null;
            this.уступил = null;
            this.неГлядеть(who);
            BlockPos другая = мир.getPoiManager()
                .findClosest(
                    тип -> тип.is(PoiTypes.HOME),
                    где -> !где.equals(была)
                        && свободна(мир, где)
                        && who.кровать().доступна(где, мир)
                        && !who.кровать().уступлена(где, сейчас)
                        && !this.плохие(мир).contains(где),
                    была,
                    48,
                    Occupancy.HAS_SPACE
                )
                .orElse(null);
            McFriend.LOGGER
                .info(
                    "Боря: ты хочешь в кровать {}, где я сплю, — уступаю, {}",
                    была.toShortString(),
                    другая == null ? "другой нет, стою" : "иду в " + другая.toShortString()
                );
            if (другая != null && who.sendTo(другая)) {
                this.кровать = другая;
                this.чужая = !другая.equals(who.кровать().где());
                this.шёл = 0;
                this.trip = who.trip();
                if (this.чужая) {
                    who.кровать().замена(мир, другая);
                }
            } else {
                this.кончил = true;
            }
        } else {
            if (this.уступилКому != null && this.уступилКому.isAlive()) {
                this.глядеть(who, this.уступилКому);
            }
        }
    }

    private void встал(BoryaEntity who, String почему) {
        who.bubble().спит(false);
        this.лёг = false;
        this.кончил = true;
        McFriend.LOGGER.info("Боря: проснулся — {}", почему);
    }

    private void глядеть(BoryaEntity who, Vec3 куда) {
        Gaze.глазами(who, куда);
        this.взгляд = who.eyes().точка();
    }

    private void глядеть(BoryaEntity who, Entity кто) {
        Gaze.глазами(who, кто);
        this.взгляд = кто;
    }

    private void неГлядеть(BoryaEntity who) {
        Gaze.отпустить(who, this.взгляд);
        this.взгляд = null;
    }

    private void неПройти(BoryaEntity who, String почему) {
        Remark.сказать(who, Lines.КРОВАТЬ_НЕ_ПРОЙТИ, null);
        this.неДошёл(who, почему);
    }

    private void ужеНеМоя(BoryaEntity who) {
        this.кончил = true;
        if (who.кровать().где() != null) {
            Remark.сказать(who, Lines.КРОВАТЬ_УЖЕ_НЕ_МОЯ, null);
        }

        McFriend.LOGGER.info("Боря: у самой кровати {} — уже не моя", this.кровать.toShortString());
    }

    private void неДошёл(BoryaEntity who, String почему) {
        this.неГлядеть(who);
        this.кончил = true;
        this.плохие.add(this.кровать);
        if (who.level() instanceof ServerLevel мир && this.кровать.equals(who.кровать().где())) {
            who.кровать().недоступна(this.кровать, мир);
        }

        McFriend.LOGGER.info("Боря: до кровати {} не дошёл — {}", this.кровать.toShortString(), почему);
    }

    @Override
    public void end(BoryaEntity who) {
        if (who.isSleeping()) {
            who.stopSleeping();
        }

        who.bubble().спит(false);
        who.bubble().оборвать(ИДУ_СПАТЬ_ЧЬЯ);
        if (this.лёг && who.hurtTime > 0) {
            long сейчас = who.level().getGameTime();
            if (who.getLastHurtByMob() instanceof Player ты && who.ударВоСне(сейчас) >= 3) {
                who.ударыВоСнеЗабыть();
                who.обиделсяДо(сейчас + 1200L);
                who.ворчать(Lines.ДАЛ_СДАЧИ, Set.of(), ты);
                who.датьСдачи(ты);
            } else {
                Remark.сказать(who, Lines.УДАРИЛИ_СОННОГО, null, Set.of(случайСна(who, this.лёгСТобой)));
            }
        }

        if (this.идёт(who)) {
            who.stop();
        }

        this.навес.бросить();
        this.ищет = false;
        if (this.ломал >= 0 && this.кровать != null && who.level() instanceof ServerLevel мир) {
            this.трещиныПрочь(who, мир);
        }

        this.ломал = -1;
        this.ворчал = -1;
        this.гонит = -1;
        this.желает = false;
        this.уступает = false;
        this.уступаетКому = null;
        this.уступилДо = -1L;
        this.уступилКому = null;
        this.уступил = null;
        this.лёгВ = -1L;
        this.чужая = false;
        this.неГлядеть(who);
        who.безЛопаты(false);
        who.вплавь(false);
        this.лёг = false;
        this.trip = -1;
        this.кровать = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }

    private boolean идёт(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }

    private boolean ворчитСтоя(BoryaEntity who) {
        Player ты = who.ворчитНа();
        if (ты != null && who.bubble().чья() == who.ворчание()) {
            if (this.ворчалСтоя == null) {
                this.ворчалСтоя = ты;
                if (this.идёт(who)) {
                    who.stop();
                }
            }

            Gaze.глазами(who, ты);
            return true;
        } else {
            if (this.ворчалСтоя == null) {
                return false;
            }

            Gaze.отпустить(who, this.ворчалСтоя);
            this.ворчалСтоя = null;
            if (!this.идёт(who) && !рядом(who, this.кровать)) {
                if (!who.sendTo(this.кровать)) {
                    this.неПройти(who, "договорил — а ноги не взяли цель");
                    return true;
                }

                this.trip = who.trip();
            }

            return false;
        }
    }

    private Set<BlockPos> плохие(ServerLevel мир) {
        long ночьСейчас = мир.getDayTime() / 24000L;
        if (ночьСейчас != this.ночьПлохих) {
            this.плохие.clear();
            this.ночьПлохих = ночьСейчас;
        }

        return this.плохие;
    }

    BlockPos любаяРядом(ServerLevel мир, BoryaEntity who) {
        Set<BlockPos> игроков = BoryaBed.кроватиИгроков(мир);
        Set<BlockPos> не = this.плохие(мир);
        return мир.getPoiManager()
            .findClosest(
                тип -> тип.is(PoiTypes.HOME),
                где -> !игроков.contains(где) && !не.contains(где) && свободна(мир, где),
                who.blockPosition(),
                48,
                Occupancy.HAS_SPACE
            )
            .orElse(null);
    }

    static boolean занятаИгроком(ServerLevel мир, BlockPos где) {
        return занявший(мир, где) instanceof ServerPlayer;
    }

    static boolean свободна(ServerLevel мир, BlockPos где) {
        BlockState s = мир.getBlockState(где);
        return s.getBlock() instanceof BedBlock && s.getValue(BedBlock.PART) == BedPart.HEAD && !s.getValue(BedBlock.OCCUPIED);
    }

    static boolean рядом(BoryaEntity who, BlockPos кровать) {
        if (близко(who, кровать)) {
            return true;
        }

        BlockState s = who.level().getBlockState(кровать);
        return s.getBlock() instanceof BedBlock && s.hasProperty(BedBlock.FACING)
            ? близко(who, кровать.relative(s.getValue(BedBlock.FACING).getOpposite()))
            : false;
    }

    private static boolean близко(BoryaEntity who, BlockPos клетка) {
        Vec3 к = Vec3.atBottomCenterOf(клетка);
        double dx = who.getX() - к.x;
        double dz = who.getZ() - к.z;
        return Math.sqrt(dx * dx + dz * dz) <= 2.0 && Math.abs(who.getY() - к.y) <= 1.5;
    }

    private static boolean мирГроза(BoryaEntity who) {
        return who.level() instanceof ServerLevel мир && мир.isThundering() && !ночь(мир);
    }

    private static boolean тыЛёгРядом(BoryaEntity who) {
        return who.level() instanceof ServerLevel мир && тыЛёг(мир, who);
    }

    static boolean ночь(ServerLevel мир) {
        long t = мир.getDayTime() % 24000L;
        return t >= 12542L && t < 23460L;
    }
}
