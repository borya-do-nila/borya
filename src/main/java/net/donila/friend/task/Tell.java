package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeEvents;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Zones;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.VoxelShape;

final class Tell implements Task {
    static final int RANK = 1;
    static final double БЛИЗКО = 2.5;
    static final double БЛИЗКО_ЗАПАС = 1.0;
    static final double ИЗ_СЕРЕДИНЫ = 8.0;
    static final int INNER = 1;
    static final int OUTER = 2;
    static final int DOWN = 4;
    static final int UP = 3;
    static final int ОТ_СТЕНЫ = 2;
    static final int ДО_ПОСТРОЙКИ = 3;
    static final int ПОЛ_НИЖЕ = 3;
    static final double ДОШЁЛ = 0.6;
    static final double ПОЧТИ_ДОШЁЛ = 2.5;
    static final int БЛОКОВ_ДО = 4096;
    static final double REAIM = 2.0;
    static final int CHECK = 10;
    static final int GIVE_UP = 600;
    static final int REST = 40;
    static final int ДЕРЖАТЬ = 20;
    static final int ДОВЕРНУТЬСЯ = 30;
    static final int ВЕЩЕЙ = 10;
    static final int ВЗГЛЯДОВ = 4;
    private static final double[] ПОДЪЁМ = new double[]{0.15, -0.1, 0.25, 0.0};
    static final double КОМНАТА = 12.0;
    static final double ВДАЛЬ = 6.0;
    static final int ИСКАТЬ_ВИДНЫЙ = 16;
    static final int ПОСЛЕ_ВЗГЛЯДА = 10;
    private Tell.Шаг шаг = Tell.Шаг.ЗАЙТИ;
    private Player player;
    private BlockPos aim;
    private Vec3 aimedFrom;
    private int trip = -1;
    private boolean walking;
    private int walked;
    private int rest;
    private int nextCheck;
    private int nextLook;
    private BlockPos место;
    private boolean вКомнате;
    private Set<BlockPos> комната = Set.of();
    private List<BlockPos> блоки = List.of();
    private HomeEvents.Сказано готово;
    private List<Tell.Взгляд> взгляды = List.of();
    private int номер;
    private int едет;
    private int держит;
    private boolean осмотрелся;
    private boolean изДома;
    private boolean сказал;
    private HomeEvents.Сказано сказано;
    private boolean глаза;

    @Override
    public String name() {
        return "сказать тебе";
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public String doing() {
        return switch (this.шаг) {
            case ЗАЙТИ -> this.вКомнате ? "идёт в дом" : "идёт к постройке";
            case ОСМОТР -> "осматривается";
            case К_ТЕБЕ -> this.rest > 0 ? "пережидает" : (this.walking ? "идёт к тебе" : "рядом");
            case ПОВОРОТ -> "поворачивается к тебе";
            case ГОВОРИТ -> "говорит тебе";
            case ОТЛОЖИЛ -> "не дойти, ждёт минуту";
        };
    }

    @Override
    public boolean claims(BoryaEntity who) {
        HomeEvents события = who.событияДома();
        if (!события.ждёт() || события.отложена(who.level().getGameTime())) {
            return false;
        } else if (who.злится()) {
            return false;
        } else if (!who.погода().снаружиДождь() && !who.погода().вСухомУДождя() || who.погода().вУкрытии() && вДоме(who, события)) {
            this.look(who);
            return this.player != null && события.тыУПостройки(this.player) && !who.bubble().говорит() && !who.шахта().нельзяЗаТобой();
        } else {
            return false;
        }
    }

    private static boolean вДоме(BoryaEntity who, HomeEvents события) {
        Zones.Зона з = события.зона();
        return з != null && who.getY() >= з.низ() - 1 && who.getY() <= з.верх() + 1 && HomeGuess.внутри(з, who.getX(), who.getZ());
    }

    @Override
    public void begin(BoryaEntity who) {
        this.шаг = Tell.Шаг.ЗАЙТИ;
        this.aim = null;
        this.aimedFrom = null;
        this.trip = -1;
        this.walking = false;
        this.walked = 0;
        this.rest = 0;
        this.nextCheck = 0;
        this.готово = null;
        this.взгляды = List.of();
        this.номер = 0;
        this.осмотрелся = false;
        this.изДома = false;
        this.сказал = false;
        this.сказано = null;
        this.глаза = false;
        this.гдеВстать(who);
        if (this.место == null) {
            McFriend.LOGGER
                .info("Боря: иду сказать тебе — у постройки встать негде, осмотрюсь у тебя; ты в {} бл", String.format("%.0f", who.distanceTo(this.player)));
            this.шаг = Tell.Шаг.К_ТЕБЕ;
        } else {
            McFriend.LOGGER
                .info(
                    "Боря: иду сказать тебе — сперва {} {}; ты в {} бл",
                    this.вКомнате ? "в дом, в середину, мест в комнате " + this.комната.size() + ", —" : "к постройке, комнаты нет, —",
                    this.место.toShortString(),
                    String.format("%.0f", who.distanceTo(this.player))
                );
            if (this.дошёл(who, false)) {
                this.осмотреться(who);
            } else {
                who.безЛопаты(true);
                who.hurry(true);
                who.вплавь(true);
                if (!who.sendTo(this.место)) {
                    this.отложить(who, "дороги нет");
                } else {
                    this.trip = who.trip();
                    this.walking = true;
                    this.walked = 0;
                }
            }
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        if (this.шаг == Tell.Шаг.ОТЛОЖИЛ) {
            return true;
        } else {
            return this.шаг == Tell.Шаг.ГОВОРИТ
                ? !this.сказал || !who.bubble().моя(this)
                : this.player == null || !who.событияДома().ждёт() || !who.событияДома().тыУПостройки(this.player);
        }
    }

    @Override
    public void end(BoryaEntity who) {
        this.спугнули(who);
        who.событияДома().договорил();
        if (this.mine(who)) {
            who.stop();
        }

        who.hurry(false);
        who.вплавь(false);
        who.безЛопаты(false);
        this.отпуститьГлаза(who);
        this.aim = null;
        this.aimedFrom = null;
        this.trip = -1;
        this.walking = false;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.player != null && this.player.level() != who.level()) {
            this.player = null;
        }

        this.look(who);
        if (this.player != null) {
            switch (this.шаг) {
                case ЗАЙТИ:
                    this.заходит(who);
                    break;
                case ОСМОТР:
                    this.осматривает(who);
                    break;
                case К_ТЕБЕ:
                    this.кТебе(who);
                    break;
                case ПОВОРОТ:
                    this.поворачивается(who);
                case ГОВОРИТ:
                case ОТЛОЖИЛ:
            }
        }
    }

    private void гдеВстать(BoryaEntity who) {
        this.место = null;
        this.вКомнате = false;
        this.комната = Set.of();
        this.блоки = List.of();
        Zones.Зона з = who.событияДома().зона();
        if (з != null && who.level() instanceof ServerLevel мир) {
            List<BlockPos> места = HomeGuess.места(мир, з, who.getBbHeight());
            if (!места.isEmpty()) {
                this.вКомнате = true;
                this.комната = new HashSet<>(места);
                this.место = середина(места, this.player);
            } else {
                this.блоки = блоки(мир, з);
                this.место = this.уПостройки(who, мир, з);
            }
        }
    }

    private static BlockPos середина(List<BlockPos> места, Player ты) {
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;

        for (BlockPos p : места) {
            x += p.getX() + 0.5;
            y += p.getY();
            z += p.getZ() + 0.5;
        }

        x /= места.size();
        y /= места.size();
        z /= места.size();
        BlockPos твоя = ты == null ? null : ты.blockPosition();
        BlockPos лучше = null;
        double ближе = Double.MAX_VALUE;

        for (BlockPos p : места) {
            if (!p.equals(твоя)) {
                double dx = p.getX() + 0.5 - x;
                double dy = p.getY() - y;
                double dz = p.getZ() + 0.5 - z;
                double даль = dx * dx + dy * dy + dz * dz;
                if (даль < ближе) {
                    ближе = даль;
                    лучше = p;
                }
            }
        }

        return лучше;
    }

    private BlockPos уПостройки(BoryaEntity who, ServerLevel мир, Zones.Зона з) {
        if (this.блоки.isEmpty()) {
            return null;
        }

        int x0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int z0 = Integer.MAX_VALUE;
        int z1 = Integer.MIN_VALUE;
        List<BlockPos> стены = new ArrayList<>();

        for (BlockPos p : this.блоки) {
            x0 = Math.min(x0, p.getX());
            x1 = Math.max(x1, p.getX());
            z0 = Math.min(z0, p.getZ());
            z1 = Math.max(z1, p.getZ());
            if (стена(мир, p)) {
                стены.add(p);
            }
        }

        Vec3 с = центр(this.блоки);
        Spots.Columns колонны = Spots.of(мир);
        BlockPos твоя = this.player == null ? null : this.player.blockPosition();
        BlockPos лучше = null;
        double ближе = Double.MAX_VALUE;
        double кБоре = Double.MAX_VALUE;

        for (int x = x0 - 3; x <= x1 + 3; x++) {
            for (int z = z0 - 3; z <= z1 + 3; z++) {
                if (колонны.loaded(x, z)) {
                    BlockPos ноги = Spots.ground(мир, x, z, з.низ(), 3, 1, who.getBbHeight());
                    if (ноги != null && !ноги.equals(твоя) && до(стены, ноги, true) >= 2 && до(this.блоки, ноги, false) <= 3) {
                        double dx = x + 0.5 - с.x;
                        double dz = z + 0.5 - с.z;
                        double даль = dx * dx + dz * dz;
                        double боря = ноги.distSqr(who.blockPosition());
                        if (даль < ближе - 1.0E-6 || даль < ближе + 1.0E-6 && боря < кБоре) {
                            лучше = ноги;
                            ближе = даль;
                            кБоре = боря;
                        }
                    }
                }
            }
        }

        return лучше;
    }

    private static int до(List<BlockPos> блоки, BlockPos ноги, boolean вРост) {
        int ближе = Integer.MAX_VALUE;

        for (BlockPos p : блоки) {
            if (!вРост || p.getY() >= ноги.getY() && p.getY() <= ноги.getY() + 1) {
                ближе = Math.min(ближе, Math.max(Math.abs(p.getX() - ноги.getX()), Math.abs(p.getZ() - ноги.getZ())));
            }
        }

        return ближе;
    }

    private static boolean стена(ServerLevel мир, BlockPos p) {
        BlockState s = мир.getBlockState(p);
        if (!HomeGuess.мебель(s) && !(s.getBlock() instanceof DoorBlock) && s.getLightEmission() <= 0) {
            VoxelShape форма = s.getCollisionShape(мир, p);
            return !форма.isEmpty() && форма.max(Axis.Y) > 0.5;
        } else {
            return false;
        }
    }

    private static List<BlockPos> блоки(ServerLevel мир, Zones.Зона з) {
        Placed отметки = Placed.of(мир);
        List<BlockPos> блоки = new ArrayList<>();
        int x0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int z0 = Integer.MAX_VALUE;
        int z1 = Integer.MIN_VALUE;

        for (int i = 0; i < з.x().length; i++) {
            x0 = Math.min(x0, (int)Math.floor(з.x()[i]));
            x1 = Math.max(x1, (int)Math.ceil(з.x()[i]));
            z0 = Math.min(z0, (int)Math.floor(з.z()[i]));
            z1 = Math.max(z1, (int)Math.ceil(з.z()[i]));
        }

        for (int y = з.низ(); y < з.верх(); y++) {
            for (int x = x0; x < x1; x++) {
                for (int z = z0; z < z1; z++) {
                    if (HomeGuess.внутри(з, x + 0.5, z + 0.5)) {
                        BlockPos p = new BlockPos(x, y, z);
                        if (отметки.есть(p)) {
                            блоки.add(p);
                            if (блоки.size() >= 4096) {
                                return блоки;
                            }
                        }
                    }
                }
            }
        }

        return блоки;
    }

    private void заходит(BoryaEntity who) {
        if (this.дошёл(who, false)) {
            if (this.mine(who)) {
                who.stop();
            }

            this.walking = false;
            this.осмотреться(who);
        } else if (!this.mine(who)) {
            this.walking = false;
            if (this.дошёл(who, true)) {
                this.осмотреться(who);
            } else {
                this.отложить(who, String.format("ноги встали в %.0f бл от места", Math.sqrt(who.blockPosition().distSqr(this.место))));
            }
        } else {
            if (++this.walked > 600) {
                this.отложить(who, "за 30 с не дошёл");
            }
        }
    }

    private boolean дошёл(BoryaEntity who, boolean почти) {
        if (this.место == null) {
            return false;
        }

        BlockPos тут = who.blockPosition();
        if (this.вКомнате) {
            if (!this.комната.contains(тут)) {
                return false;
            }

            if (почти) {
                return true;
            }
        }

        double dx = who.getX() - (this.место.getX() + 0.5);
        double dz = who.getZ() - (this.место.getZ() + 0.5);
        return Math.abs(тут.getY() - this.место.getY()) <= 1 && Math.hypot(dx, dz) <= (почти ? 2.5 : 0.6);
    }

    private void отложить(BoryaEntity who, String почему) {
        if (this.mine(who)) {
            who.stop();
        }

        this.walking = false;
        this.шаг = Tell.Шаг.ОТЛОЖИЛ;
        who.событияДома().отложить(who.level().getGameTime());
        McFriend.LOGGER.info("Боря: {} — {}; реплика подождёт минуту", this.вКомнате ? "в дом не пройти" : "к постройке не подойти", почему);
    }

    private void осмотреться(BoryaEntity who) {
        this.шаг = Tell.Шаг.ОСМОТР;
        this.готово = who.событияДома().приготовить(who);
        if (this.готово != null) {
            List<Tell.Взгляд> взгляды = new ArrayList<>();
            if (this.готово.фраза().наВещи()) {
                for (HomeEvents.Вещь вещь : this.какиеВещи(who)) {
                    взгляды.add(new Tell.Взгляд(вещь.где(), вещь));
                }

                McFriend.LOGGER.info("Боря: осматриваю новые вещи — {} из {}", взгляды.size(), this.готово.вещи().size());
            }

            if (взгляды.isEmpty()) {
                List<Vec3> точки = this.вКомнате ? this.комнату(who) : this.постройку(who);

                for (Vec3 точка : точки) {
                    взгляды.add(new Tell.Взгляд(точка, null));
                }

                McFriend.LOGGER.info("Боря: оглядываю {} — взглядов {}", this.вКомнате ? "комнату" : "постройку", точки.size());
            }

            Vec3 глаза = who.getEyePosition();
            Tell.Круг круг = this.круг(who);
            взгляды.sort(Comparator.comparingDouble(в -> круг.где(глаза, в.где())));
            this.взгляды = взгляды;
            this.глаза = true;
            this.смотретьНа(who, 0);
        }
    }

    private List<HomeEvents.Вещь> какиеВещи(BoryaEntity who) {
        List<HomeEvents.Вещь> видно = new ArrayList<>();

        for (HomeEvents.Вещь вещь : this.готово.вещи()) {
            if (видна(who, вещь)) {
                видно.add(вещь);
                if (видно.size() >= 10) {
                    break;
                }
            }
        }

        return видно;
    }

    private static boolean видна(BoryaEntity who, HomeEvents.Вещь вещь) {
        for (long клетка : вещь.клетки()) {
            if (Sights.видноВКлетке(who, BlockPos.of(клетка))) {
                return true;
            }
        }

        return false;
    }

    private List<Vec3> комнату(BoryaEntity who) {
        Vec3 глаза = who.getEyePosition();
        double кТебе = Math.atan2(this.player.getZ() - глаза.z, this.player.getX() - глаза.x);
        List<Vec3> точки = new ArrayList<>();

        for (int i = 1; i <= 4; i++) {
            double угол = кТебе + i * 2.0 * Math.PI / 5.0;
            Vec3 куда = new Vec3(Math.cos(угол), ПОДЪЁМ[(i - 1) % ПОДЪЁМ.length], Math.sin(угол)).normalize();
            BlockHitResult стена = who.level().clip(new ClipContext(глаза, глаза.add(куда.scale(12.0)), Block.VISUAL, Fluid.NONE, who));
            точки.add(стена.getType() == Type.MISS ? глаза.add(куда.scale(6.0)) : стена.getLocation());
        }

        return точки;
    }

    private List<Vec3> постройку(BoryaEntity who) {
        if (this.блоки.isEmpty() && who.событияДома().зона() != null && who.level() instanceof ServerLevel мир) {
            this.блоки = блоки(мир, who.событияДома().зона());
        }

        if (this.блоки.isEmpty()) {
            return List.of();
        }

        Vec3 глаза = who.getEyePosition();
        Tell.Круг круг = this.круг(who);
        List<BlockPos> поКругу = new ArrayList<>(this.блоки);
        поКругу.sort(Comparator.comparingDouble(p -> круг.где(глаза, Vec3.atCenterOf(p))));
        List<Vec3> точки = new ArrayList<>();
        int n = поКругу.size();

        for (int i = 0; i < 4; i++) {
            int k = n == 1 ? 0 : (int)Math.round(i * (n - 1) / 3.0);
            Vec3 точка = видный(who, поКругу, k);
            if (точка != null && !точки.contains(точка)) {
                точки.add(точка);
            }
        }

        return точки;
    }

    private static Vec3 видный(BoryaEntity who, List<BlockPos> поКругу, int k) {
        for (int шаг = 0; шаг <= 16; шаг++) {
            for (int i : new int[]{k + шаг, k - шаг}) {
                if (i >= 0 && i < поКругу.size() && Sights.видноВКлетке(who, поКругу.get(i))) {
                    return Vec3.atCenterOf(поКругу.get(i));
                }
            }
        }

        return null;
    }

    private Tell.Круг круг(BoryaEntity who) {
        Vec3 глаза = who.getEyePosition();
        Zones.Зона з = who.событияДома().зона();
        boolean внутри = this.вКомнате || this.блоки.isEmpty() || з != null && HomeGuess.внутри(з, who.getX(), who.getZ());
        return new Tell.Круг(угол(глаза, внутри ? this.player.position() : центр(this.блоки)), внутри);
    }

    private void смотретьНа(BoryaEntity who, int номер) {
        this.номер = номер;
        this.едет = 0;
        this.держит = -1;
        if (номер < this.взгляды.size()) {
            who.eyes().смотреть(this.взгляды.get(номер).где(), false);
        }
    }

    private void осматривает(BoryaEntity who) {
        if (this.готово != null) {
            if (this.номер >= this.взгляды.size()) {
                this.осмотрелся = true;
                this.послеОсмотра(who);
            } else if (this.держит >= 0) {
                if (++this.держит >= 20) {
                    Tell.Взгляд в = this.взгляды.get(this.номер);
                    if (в.вещь() != null) {
                        this.готово.осмотрел(в.вещь());
                    }

                    this.смотретьНа(who, this.номер + 1);
                }
            } else {
                if (who.eyes().наЦели() || ++this.едет >= 30) {
                    this.держит = 0;
                }
            }
        }
    }

    private void послеОсмотра(BoryaEntity who) {
        if (this.рядом(who, 0.0)) {
            this.повернуться(who, false);
        } else if (this.изДома(who)) {
            this.повернуться(who, true);
        } else {
            McFriend.LOGGER
                .info(
                    "Боря: осмотрелся — иду к тебе, ты в {} бл{}",
                    String.format("%.1f", who.distanceTo(this.player)),
                    who.событияДома().тыВДоме(this.player) ? "" : ", не в доме"
                );
            this.шаг = Tell.Шаг.К_ТЕБЕ;
            this.отпуститьГлаза(who);
            who.безЛопаты(false);
        }
    }

    private boolean рядом(BoryaEntity who, double запас) {
        return who.distanceTo(this.player) <= 2.5 + запас && Sights.видно(who, this.player);
    }

    private boolean изДома(BoryaEntity who) {
        boolean вДоме = who.событияДома().тыВДоме(this.player) || this.комната.contains(this.player.blockPosition());
        return вДоме && who.distanceTo(this.player) <= 8.0 && Sights.видно(who, this.player);
    }

    private void повернуться(BoryaEntity who, boolean изДома) {
        this.шаг = Tell.Шаг.ПОВОРОТ;
        this.изДома = изДома;
        this.глаза = true;
        this.едет = 0;
        this.держит = -1;
        who.eyes().смотреть(this.player);
    }

    private void поворачивается(BoryaEntity who) {
        if (this.изДома ? this.изДома(who) : this.рядом(who, 1.0)) {
            who.eyes().смотреть(this.player);
            if (this.держит >= 0) {
                if (++this.держит >= 10) {
                    this.сказать(who);
                }
            } else {
                if (who.eyes().наЦели() || ++this.едет >= 30) {
                    this.держит = 0;
                }
            }
        } else {
            this.шаг = Tell.Шаг.К_ТЕБЕ;
            this.отпуститьГлаза(who);
            who.безЛопаты(false);
        }
    }

    private void сказать(BoryaEntity who) {
        McFriend.LOGGER.info("Боря: {} — {} бл, говорю", this.изДома ? "говорю из дома" : "дошёл до тебя", String.format("%.1f", who.distanceTo(this.player)));
        this.сказано = who.событияДома().сказатьТебе(who, this);
        this.сказал = this.сказано != null;
        this.шаг = Tell.Шаг.ГОВОРИТ;
        if (this.сказано != null) {
            who.событияДома().говорит(this.сказано);
        }
    }

    private void спугнули(BoryaEntity who) {
        Task кто = who.tasks().вытесняет();
        if ((кто instanceof Fear || кто instanceof Boom || кто instanceof Foe) && this.шаг != Tell.Шаг.ОТЛОЖИЛ) {
            long сейчас = who.level().getGameTime();
            if (this.шаг == Tell.Шаг.ГОВОРИТ) {
                if (this.сказано != null) {
                    this.сказано.несказано(сейчас);
                    McFriend.LOGGER.info("Боря: спугнули на полуслове («{}») — через минуту скажу то же", кто.name());
                }
            } else {
                if (who.событияДома().ждёт()) {
                    who.событияДома().отложить(сейчас);
                    McFriend.LOGGER.info("Боря: спугнули («{}») — скажу через минуту", кто.name());
                }
            }
        }
    }

    private void кТебе(BoryaEntity who) {
        Gaze.глазами(who, this.player);
        this.глаза = true;
        if (this.rest > 0) {
            this.rest--;
        } else if (this.рядом(who, 0.0)) {
            if (this.mine(who)) {
                who.stop();
            }

            who.hurry(false);
            this.walking = false;
            this.aim = null;
            if (this.осмотрелся) {
                this.повернуться(who, false);
            } else {
                this.осмотреться(who);
            }
        } else if (this.walking && this.mine(who)) {
            this.onTheWay(who);
        } else {
            this.aimAt(who);
        }
    }

    private void onTheWay(BoryaEntity who) {
        if (++this.walked > 600) {
            McFriend.LOGGER.info("Боря: до тебя не дойти, пережду");
            this.pause(who);
        } else if (who.tickCount >= this.nextCheck) {
            this.nextCheck = who.tickCount + 10;
            if (this.aimedFrom != null && this.player.position().distanceToSqr(this.aimedFrom) > 4.0) {
                this.aimAt(who);
            }
        }
    }

    private void aimAt(BoryaEntity who) {
        Player ты = this.player;
        Spots.Columns колонны = Spots.of(who.level());
        BlockPos spot = Spots.near(
            who.level(), колонны, ты.blockPosition(), 1, 2, 4, 3, who.blockPosition(), who.getBbHeight(), место -> Sights.видноОттуда(who, место, ты)
        );
        if (spot == null) {
            spot = Spots.near(who.level(), колонны, ты.blockPosition(), 1, 2, 4, 3, who.blockPosition(), who.getBbHeight());
        }

        if (spot != null && !spot.equals(who.blockPosition())) {
            who.hurry(true);
            who.вплавь(true);
            if (!who.sendTo(spot)) {
                this.pause(who);
            } else {
                this.aim = spot;
                this.aimedFrom = ты.position();
                this.trip = who.trip();
                this.walking = true;
                this.walked = 0;
                this.nextCheck = who.tickCount + 10;
            }
        } else {
            this.pause(who);
        }
    }

    private void pause(BoryaEntity who) {
        if (this.mine(who)) {
            who.stop();
        }

        who.hurry(false);
        this.walking = false;
        this.aim = null;
        this.aimedFrom = null;
        this.trip = -1;
        this.rest = 40;
    }

    private boolean mine(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }

    private void отпуститьГлаза(BoryaEntity who) {
        if (this.глаза) {
            who.eyes().отпустить();
            this.глаза = false;
        }
    }

    private static double угол(Vec3 от, Vec3 до) {
        return Math.toDegrees(Math.atan2(до.z - от.z, до.x - от.x));
    }

    private static Vec3 центр(List<BlockPos> блоки) {
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;

        for (BlockPos p : блоки) {
            x += p.getX() + 0.5;
            y += p.getY() + 0.5;
            z += p.getZ() + 0.5;
        }

        return new Vec3(x / блоки.size(), y / блоки.size(), z / блоки.size());
    }

    private void look(BoryaEntity who) {
        if (who.tickCount >= this.nextLook || this.player == null) {
            this.nextLook = who.tickCount + 10;
            this.player = who.level()
                .getNearestPlayer(who.getX(), who.getY(), who.getZ(), 64.0, entity -> EntitySelector.NO_SPECTATORS.test(entity) && entity.isAlive());
        }
    }

    private record Взгляд(Vec3 где, HomeEvents.Вещь вещь) {
    }

    private record Круг(double опора, boolean кругом) {
        double где(Vec3 глаза, Vec3 точка) {
            double у = Mth.wrapDegrees(Tell.угол(глаза, точка) - this.опора);
            return this.кругом && у < 0.0 ? у + 360.0 : у;
        }
    }

    private enum Шаг {
        ЗАЙТИ,
        ОСМОТР,
        К_ТЕБЕ,
        ПОВОРОТ,
        ГОВОРИТ,
        ОТЛОЖИЛ;
    }
}
