package net.donila.friend.entity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.debug.TickMeter;
import net.donila.friend.diary.Where;
import net.donila.friend.drop.Drops;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.mind.Settings;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Campfires;
import net.donila.friend.move.Danger;
import net.donila.friend.move.Escape;
import net.donila.friend.move.Flood;
import net.donila.friend.move.Hazard;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Route;
import net.donila.friend.move.Router;
import net.donila.friend.move.Snapshot;
import net.donila.friend.move.Surface;
import net.donila.friend.move.Terrain;
import net.donila.friend.move.Thinker;
import net.donila.friend.move.Tools;
import net.donila.friend.task.Кирка;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.WebBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class WalkerEntity extends PathfinderMob {
    private static final double SPEED_FACTOR = 2.158;
    public static final double SPRINT_FACTOR = 1.3;
    public static final double RUN_SPEED = 0.3606;
    public static final double DEFAULT_SPEED = 0.27738461538461534;
    public static final double WALK_SPEED = 0.3163;
    private boolean running;
    private static final double ARRIVED = 0.45;
    private static final int STUCK_TICKS = 40;
    private static final double BRAKE_FROM = 0.9;
    private static final double MIN_APPROACH = 0.5;
    private static final double ASCEND_REACH = 1.4;
    private static final double STILL_BELOW = 0.3;
    private static final int SEARCH_COOLDOWN = 10;
    private static final int MAX_FRUITLESS = 3;
    private static final int MAX_FRUITLESS_AIMED = 12;
    private BlockPos goal;
    private BlockPos выходНаверх;
    private boolean выходИщу;
    private boolean наверхПоход;
    private boolean наверхЗаказ;
    private boolean выходаНет;
    private Route route = Route.NONE;
    private int step;
    private int stuck;
    private BlockPos opened;
    private boolean закрыватьЗаСобой;
    private boolean дверьДела;
    private BlockPos toPress;
    private int turning;
    private static final int TURN_TICKS = 6;
    private double closest;
    private int fruitless;
    private int sinceSearch;
    private static final double SUNK = 0.3;
    private static final float TILT_EASE = 0.25F;
    public static boolean tracing;
    private int traced;
    private BlockPos digging;
    private double digProgress;
    private int sinceSwing;
    private final List<BlockPos> breaking = new ArrayList<>(4);
    private int sinceReport;
    public static final double STEP_HEIGHT = 0.6;
    private final SimpleContainer bag = this instanceof BoryaEntity ? new МешокБори() : new SimpleContainer(27);
    private static final int BAG_SLOTS = 27;
    private boolean held;
    private WalkerEntity.Mode mode = WalkerEntity.Mode.FULL;
    private boolean кЦелиЗаказ;
    private boolean наверхКЦели;
    private boolean точно;
    private int ногиВелиТик = Integer.MIN_VALUE;
    private final WalkerEntity.Счёт счёт = new WalkerEntity.Счёт();
    private int копалДеломВ = -100;
    private static final double RUN_FROM = 10.0;
    private static final double DETOUR_LIMIT = 2.0;
    private long ближеТик;
    private boolean обычныйПусто;
    protected static final long ДОЛГО_НЕ_БЛИЖЕ = 3600L;
    private boolean обычныйИсчерпан;
    private boolean стартОтНог;
    private boolean наверхПотом;
    public static volatile boolean ПОСЛЕ_ПЕРЕНОСА_ИДЁТ = true;
    private BlockPos standInSaid;
    private int задержкаПоиска;
    private int ответНеРаньше;
    private int rejoinAt = -1;
    private Move missed;
    private final Map<Router.Leap, WalkerEntity.Tally> failures = new HashMap<>();
    private static final int FAILS_TO_BAN = 3;
    private static final long BAN_TICKS = 1200L;
    private static final double REJOIN_REACH = 8.0;
    private static final int СДВИНУЛО_ХОДОВ = 8;
    private Thinker thinking;
    private boolean thinkingRun;
    private String thinkingWhy = "";
    private boolean thinkingTrial;
    private boolean thinkingKeep;
    private BlockPos thinkingFrom;
    private BlockPos thinkingGoal;
    private Route next = Route.NONE;
    private static final double AIM_MS = 300.0;
    private static final int AIM_TICKS = 2;
    private static final int REFRESH_LOG_EVERY = 20;
    private int quietRefresh;
    private static final double AHEAD_MS = 2000.0;
    private UUID orderedBy;
    private float searchMillis;
    private int searchCells;
    private int searchesTotal;
    private double searchMillisTotal;
    private int ждуЗапасС = -1;
    private static final int ЖДУ_ЗАПАС = 10;
    private int грёбТик = -1000;
    private static final int SWIM_DEPTH = 2;
    private boolean wasAfloat;
    private float swimPitch;
    private BlockPos закрытьИз;
    private int отходитТиков;
    private Vec3 отходитКуда;
    private static final int ОТХОДИТЬ = 20;
    private static final double ОТОШЁЛ = 1.3;
    private static final double ДВЕРЬ_ЗАБЫТЬ = 8.0;
    private String ярлык = "";
    private int выбираюсь;
    private int полегку;
    private BlockPos выход;
    private long некудаКогда = -1000L;
    private int пережидаю = -1;
    private static final int ПЕРЕЖДАТЬ = 40;
    private static final int ПОЛЕГКУ = 30;
    private static final int ПОЛЕГКУ_ВЯЗКО = 100;
    private static final int SWING_TICKS = 6;
    private static final double REACH = 3.2;
    private boolean laying;
    private int layRest;
    private static final double ТОНКО = 0.3;
    private static final double СНЕСЛО = 1.3;
    private static final double МЕЛКО_ГАЗ = 0.57;
    private static final double DUCK_ROOM = 0.05;
    private static final double DUCK_SPEED = 0.08;
    public static final Map<UUID, Predicate<Move>> постоятьНаСтенде = new ConcurrentHashMap<>();
    private boolean стоитСейчас;
    private int стоялТиков;
    private static final double SLIPPERY = 0.61;
    private static final int GLIDE_LOOK = 8;
    private static final double GLIDE_REACH = 5.0;
    private static final double SHARP_TURN = 60.0;
    private static final double SOFT_TURN = 25.0;
    private static final double SHARP_SPEED = 0.03;
    private static final double SOFT_SPEED = 0.1;
    private static final int HEAT_EVERY = 4;
    private static final int HEAT_AHEAD = 6;
    private static final int HEAT_REPLAN = 20;
    private Heat heat = Heat.NONE;
    private int heatAge = 4;
    private boolean fleeing;
    private BlockPos resumeGoal;
    private UUID resumeOwner;
    private long heatReplanAt = -1000000L;
    private BlockPos heatReplanCell;
    private boolean heatSameSaid;
    private static final int HEAT_SAME = 200;
    public static int обходовОгня;
    private long nowhereAt = -1000000L;
    private Flood flood = Flood.NONE;
    private int floodAge = 4;
    private static final int БЕРЕГ_БЛОКОВ = 40;
    private static final int БЕРЕГ_КЛЕТОК = 6000;
    private long берегИскатьВ;
    private static final double ИЗ_ВОДЫ_ОТ_ЗЛЫХ = 8.0;
    public static volatile int СПОСОБ_ЗЛЫЕ = 6;
    private static final double ТРЕВОГА = 10.0;
    private static final double ОТБЕГ_БЛИЖЕ = 10.0;
    private static final double ВПЛОТНУЮ_6 = 6.0;
    private static final int ЗАПАС_ХОДОВ = 3;
    private static final double РЕЗАТЬ_НЕ_БЛИЖЕ = 14.0;
    private double злойДо = Double.MAX_VALUE;
    private int злойДоТик = -1000000;
    private static final int УГРОЗА_КАЖДЫЕ = 5;
    private static final double КРУГ_ВЫХОД = 20.0;
    private static final double ВПЛОТНУЮ = 8.0;
    private static final int ОТБЕГ_ДО = 22;
    private static final int ОТБЕГ_БЛОКОВ = 26;
    private static final int ОТБЕГ_КЛЕТОК = 2500;
    private static final int ОБЪЕЗД_НЕ_ЧАЩЕ = 10;
    private static final int ОБЪЕЗД_У_ЦЕЛИ_НЕ_ЧАЩЕ = 60;
    private static final int ОТБЕГ_НЕ_ЧАЩЕ = 20;
    private boolean объездИдёт;
    private boolean объездДоСвоей;
    private List<Move> объездХвост = List.of();
    private boolean объездДошёлБы;
    private long объездВ = -1000000L;
    private long отбегВ = -1000000L;
    private boolean сменаНаХоду;
    private List<Move> своя = List.of();
    private boolean свояДошла;
    private boolean ждуСвою;
    public int объездов;
    public int отбегов;
    private static final double JUMP_VELOCITY = 0.42;
    private static final double STRAIGHT_ON = 0.7;
    private static final double MIN_LEAP = 0.15;
    private static final int MAX_AIR = 40;
    private static final double ALIGN = 0.15;
    private static final double CENTER_PULL = 0.5;
    private static final double CENTER_PACE = 0.2;
    private static final double FOOTHOLD = 0.1;
    private static final double LEAP_MARGIN = 0.9;
    private boolean leaping;
    private int airTicks;
    private boolean leftGround;
    private boolean crashed;
    private double launchSpeed;
    private boolean braking;
    private double leapX;
    private double leapZ;
    private BlockPos пузырь;
    private static final int ВОЗДУХ_ДОЛЯ = 3;
    private static final double ВНИЗ_ЗА_ТИК = 0.19;
    private static final double ВВЕРХ_ЗА_ТИК = 0.15;
    private static final int МАРШРУТ_ВПЕРЁД = 40;
    private static final int ХОД_ТИКОВ = 10;
    private static final int ВОЗДУХ_ЗАПАС = 30;
    private static final int ВОЗДУХ_ПОЛОСА = 20;
    private static final int ВОДА_ДАЛЬ = 64;
    private static final int НЕ_ДОПЛЫТЬ = 1000000;
    private static final int УПЁРСЯ_ТИКОВ = 20;
    private static final int УПЁРСЯ_ЖДАТЬ = 200;
    private boolean ныряю;
    private static final double ГЛАЗА_ПОД_ДВЕРЬЮ = 1.9;
    private int пузырьМокро;
    private static final int ПУЗЫРЬ_МОКРО = 20;
    private boolean доПолного;
    private double всплылY;
    private int всплылТиков;
    private long вверхЗакрыто;
    private final ArrayDeque<BlockPos> своиДвери = new ArrayDeque<>();
    private BlockPos шахтаГде;
    private int шахтаШаг;
    private int шахтаПауза;

    public static double ticksPerBlock(double attribute) {
        return attribute < 1.0E-6 ? Double.MAX_VALUE : 1.0 / (2.158 * attribute * attribute);
    }

    public void закрыватьЗаСобой(boolean надо) {
        this.закрыватьЗаСобой = надо;
    }

    public WalkerEntity(EntityType<? extends WalkerEntity> type, Level level) {
        super(type, level);
        this.moveControl = new Steering(this);
        this.jumpControl = new Hop(this);
    }

    public static Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 20.0)
            .add(Attributes.MOVEMENT_SPEED, 0.27738461538461534)
            .add(Attributes.STEP_HEIGHT, 0.6)
            .add(Attributes.MINING_EFFICIENCY)
            .add(Attributes.BLOCK_BREAK_SPEED);
    }

    @Override
    protected void registerGoals() {
        this.getNavigation().setCanFloat(true);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.applyDefaultSpeed();
        this.readBag(tag);
        if (tag.contains("Режим")) {
            this.mode = tag.getBoolean("Режим") ? WalkerEntity.Mode.DIRECTION : WalkerEntity.Mode.FULL;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        this.writeBag(tag);
        tag.putBoolean("Режим", this.mode == WalkerEntity.Mode.DIRECTION);
    }

    public Container bag() {
        return this.bag;
    }

    public int howMany(Item what) {
        int found = this.getMainHandItem().is(what) ? this.getMainHandItem().getCount() : 0;

        for (int slot = 0; slot < this.bag.getContainerSize(); slot++) {
            ItemStack stack = this.bag.getItem(slot);
            if (stack.is(what)) {
                found += stack.getCount();
            }
        }

        return found;
    }

    public ItemStack stow(ItemStack stack) {
        return this.bag.addItem(stack);
    }

    private void writeBag(CompoundTag tag) {
        ListTag list = new ListTag();

        for (int slot = 0; slot < this.bag.getContainerSize(); slot++) {
            ItemStack stack = this.bag.getItem(slot);
            if (!stack.isEmpty()) {
                CompoundTag one = new CompoundTag();
                one.putByte("Место", (byte)slot);
                list.add(stack.save(this.registryAccess(), one));
            }
        }

        tag.put("Мешок", list);
    }

    private void readBag(CompoundTag tag) {
        this.bag.clearContent();
        ListTag list = tag.getList("Мешок", 10);

        for (int i = 0; i < list.size(); i++) {
            CompoundTag one = list.getCompound(i);
            int slot = one.getByte("Место") & 255;
            if (slot < this.bag.getContainerSize()) {
                ItemStack.parse(this.registryAccess(), one).ifPresent(stack -> this.bag.setItem(slot, stack));
            }
        }
    }

    private void openBag(Player player) {
        if (player instanceof ServerPlayer) {
            player.openMenu(new MenuProvider() {
                @Override
                public Component getDisplayName() {
                    return Component.literal("Мешок Ходока");
                }

                @Override
                public AbstractContainerMenu createMenu(int id, Inventory theirs, Player who) {
                    return new ChestMenu(MenuType.GENERIC_9x3, id, theirs, WalkerEntity.this.bag, 3) {
                        @Override
                        public void removed(Player who) {
                            super.removed(who);
                            if (WalkerEntity.this.goal != null) {
                                McFriend.LOGGER.info(WalkerEntity.this.ярлык() + "Ходок: в мешке что-то поменяли — пересчитываю");
                                WalkerEntity.this.replan();
                            }
                        }
                    };
                }
            });
        }
    }

    protected boolean тихоИдёт() {
        return false;
    }

    public void applyDefaultSpeed() {
        this.applySpeed(true);
    }

    private void applySpeed(boolean loud) {
        boolean run = this.running && !this.held && !this.тихоИдёт();
        this.setSprinting(run);
        double base = run ? 0.27738461538461534 : 0.3163;
        AttributeInstance attribute = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (attribute != null) {
            if (!(Math.abs(attribute.getBaseValue() - base) < 1.0E-6)) {
                double effective = run ? 0.3606 : 0.3163;
                if (loud) {
                    McFriend.LOGGER
                        .info(
                            this.ярлык() + "Ходок: {} — база {}, действует {}, {} бл/тик, {} тиков на блок",
                            run ? "БЕГОМ" : "ШАГОМ",
                            String.format("%.4f", base),
                            String.format("%.4f", effective),
                            String.format("%.4f", 1.0 / ticksPerBlock(effective)),
                            String.format("%.2f", ticksPerBlock(effective))
                        );
                }

                attribute.setBaseValue(base);
            }
        }
    }

    private void hold(Move move) {
        Move next = this.step + 1 < this.route.size() ? this.route.move(this.step + 1) : null;
        boolean runUp = leaps(move) || leaps(next);
        this.hold(!runUp && (tricky(move) || tricky(next) || this.icy(move) || this.icy(next)));
    }

    private boolean icy(Move move) {
        return move != null && (this.slippery(move.from()) || this.slippery(move.to()));
    }

    private boolean slippery(BlockPos feet) {
        return Terrain.slippery(this.level(), feet);
    }

    private void hold(boolean want) {
        if (this.held != want) {
            this.held = want;
            this.applySpeed(false);
        }
    }

    private static boolean tricky(Move move) {
        if (move == null) {
            return false;
        }

        return switch (move.kind()) {
            case JUMP, DROP -> false;
            case ASCEND, DIG, BRIDGE, PILLAR, STEP_OUT, DRY_SHAFT -> true;
            default -> !move.breaks().isEmpty();
        };
    }

    private static boolean leaps(Move move) {
        return move != null && (move.kind() == Move.Kind.JUMP || move.kind() == Move.Kind.DROP);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    public WalkerEntity.Mode mode() {
        return this.mode;
    }

    public WalkerEntity.Mode flipMode() {
        this.mode = this.mode == WalkerEntity.Mode.FULL ? WalkerEntity.Mode.DIRECTION : WalkerEntity.Mode.FULL;
        if (this.goal != null) {
            this.replan();
        }

        return this.mode;
    }

    public boolean sendTo(BlockPos destination) {
        return this.sendTo(destination, null);
    }

    public boolean sendTo(BlockPos destination, Player owner) {
        if (!this.level().isClientSide && !this.точно) {
            destination = Terrain.footing(this.level(), destination, this.body().height());
        }

        if (owner == null && !this.level().isClientSide) {
            destination = this.cooler(destination);
        }

        this.goal = destination;
        this.выходНаверх = null;
        this.выходаНет = false;
        this.наверхПоход = this.наверхЗаказ;
        this.наверхКЦели = this.кЦелиЗаказ;
        this.closest = Double.MAX_VALUE;
        this.fruitless = 0;
        this.ближеТик = this.level().getGameTime();
        this.обычныйПусто = false;
        this.sinceSearch = 10;
        this.orderedBy = owner == null ? null : owner.getUUID();
        return this.replan();
    }

    public boolean выбратьсяНаверх() {
        BlockPos тут = this.blockPosition();
        Level level = this.level();
        BlockPos верх = new BlockPos(тут.getX(), level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, тут.getX(), тут.getZ()), тут.getZ());
        this.наверхЗаказ = true;

        try {
            if (!подЗемлёй(level, тут) && !выбрался(level, тут)) {
                int край = Integer.MAX_VALUE;

                for (Direction d : Plane.HORIZONTAL) {
                    BlockPos к = тут.relative(d);
                    край = Math.min(край, level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, к.getX(), к.getZ()));
                }

                return this.sendToExact(new BlockPos(тут.getX(), край, тут.getZ()));
            } else {
                return this.sendTo(верх);
            }
        } finally {
            this.наверхЗаказ = false;
        }
    }

    public boolean выбратьсяНаверх(BlockPos край) {
        this.наверхЗаказ = true;
        this.кЦелиЗаказ = true;

        try {
            return this.sendTo(край);
        } finally {
            this.наверхЗаказ = false;
            this.кЦелиЗаказ = false;
        }
    }

    public boolean перецелиться(BlockPos destination, boolean точно) {
        if (!this.level().isClientSide && this.goal != null && this.выбираюсь <= 0 && !this.fleeing && !this.наверхПоход) {
            BlockPos куда = точно ? destination : Terrain.footing(this.level(), destination, this.body().height());
            куда = this.cooler(куда);
            BlockPos тут = this.blockPosition();
            long dx = тут.getX() - куда.getX();
            long dz = тут.getZ() - куда.getZ();
            if (this.выходНаверх != null && dx * dx + dz * dz > 40000L && this.подЗемлёй(тут)) {
                this.goal = куда;
                return true;
            }

            if (this.thinking == null || !this.route.isEmpty() && this.step < this.route.size()) {
                if (this.route.isEmpty() || this.step >= this.route.size()) {
                    return false;
                } else if (!this.route.reached() && !this.route.exhausted()) {
                    this.goal = куда;
                    this.closest = Double.MAX_VALUE;
                    this.fruitless = 0;
                    this.ближеТик = this.level().getGameTime();
                    return true;
                } else {
                    this.goal = куда;
                    this.выходНаверх = null;
                    this.выходаНет = false;
                    this.closest = Double.MAX_VALUE;
                    this.fruitless = 0;
                    this.ближеТик = this.level().getGameTime();
                    this.next = Route.NONE;
                    int по = this.step + 1;
                    this.route = new Route(
                        List.copyOf(this.route.moves().subList(0, Math.min(по, this.route.size()))), false, this.route.visited(), false, this.route.clipped()
                    );
                    McFriend.LOGGER
                        .info(
                            this.ярлык() + "Ходок: перецелился на ходу — {}, доделываю ход {} из {}, новую дорогу считаю от {}",
                            куда.toShortString(),
                            this.step + 1,
                            this.route.size(),
                            this.route.target(this.route.size() - 1).toShortString()
                        );
                    this.begin(this.runsNow(), "перецелился", false, true);
                    return true;
                }
            } else {
                this.goal = куда;
                this.closest = Double.MAX_VALUE;
                this.fruitless = 0;
                this.ближеТик = this.level().getGameTime();
                return true;
            }
        } else {
            return false;
        }
    }

    public boolean sendToExact(BlockPos destination) {
        this.точно = true;

        try {
            return this.sendTo(destination, null);
        } finally {
            this.точно = false;
        }
    }

    public void ходом(float вперёд, float вбок, double скорость) {
        if (this.moveControl instanceof Steering руль) {
            руль.ходом(вперёд, вбок, скорость);
        }
    }

    public void stop() {
        this.goal = null;
        this.выходНаверх = null;
        this.наверхПоход = false;
        this.наверхКЦели = false;
        this.leaping = false;
        this.stopDigging();
        if (this.thinking != null) {
            this.thinking.drop();
            this.thinking = null;
        }

        this.rejoinAt = -1;
        this.сменуДорогиСбросить();
        this.next = Route.NONE;
        this.ждуЗапасС = -1;
        this.route = Route.NONE;
        this.step = 0;
        this.getNavigation().stop();
        this.running = false;
        this.applyDefaultSpeed();
    }

    public Route getRoute() {
        return this.route;
    }

    public boolean ищетДорогу() {
        return this.thinking != null;
    }

    public BlockPos цельХода() {
        return this.goal;
    }

    public boolean вПрыжке() {
        return this.leaping;
    }

    public int тиковВВоздухе() {
        return this.airTicks;
    }

    public int ходМаршрута() {
        return this.step;
    }

    public boolean бегом() {
        return this.running;
    }

    public boolean ногиВедутТело() {
        return this.ногиВелиТик >= this.tickCount - 1;
    }

    protected void дорогиНет(BlockPos куда) {
    }

    public WalkerEntity.Счёт счёт() {
        return this.счёт;
    }

    public boolean копаетСейчас() {
        return !this.breaking.isEmpty() || this.tickCount - this.копалДеломВ <= 1;
    }

    public void копаетДелом() {
        this.копалДеломВ = this.tickCount;
    }

    public boolean кладётСейчас() {
        return this.laying;
    }

    public int getStep() {
        return this.step;
    }

    public static Moves.Body defaultBody() {
        return defaultBody(false);
    }

    public static Moves.Body defaultBody(boolean run) {
        double attribute = run ? 0.3606 : 0.3163;
        EntityDimensions size = ModEntities.WALKER.getDimensions();
        Moves.Body тело = new Moves.Body(ticksPerBlock(attribute), 0.6, size.height(), false, size.width(), run ? 1.1385 : 0.818).honestly();
        return run ? тело.hopping() : тело;
    }

    public Moves.Body body(boolean run) {
        return this.body(run ? 0.3606 : 0.3163, run);
    }

    private Moves.Body body(double attribute, boolean run) {
        Moves.Body тело = new Moves.Body(
                ticksPerBlock(attribute), this.getAttributeValue(Attributes.STEP_HEIGHT), this.getBbHeight(), true, this.getBbWidth(), run ? 1.1385 : 0.818
            )
            .honestly()
            .digging(this.digs())
            .laying(this.bricks());
        return run ? тело.hopping() : тело;
    }

    private Moves.Laying bricks() {
        if (!this.стелитьВообще()) {
            return Moves.Laying.NO;
        }

        ItemStack found = this.brick();
        return found.isEmpty()
            ? Moves.Laying.NO
            : new Moves.Laying(true, found, ((BlockItem)found.getItem()).getBlock().defaultBlockState(), this.кирпичей(found));
    }

    protected boolean стелитьВообще() {
        return Settings.get().lay;
    }

    protected boolean кирпич(ItemStack stack) {
        return Moves.canLayWith(stack);
    }

    protected int кирпичей(ItemStack found) {
        return this.howMany(found.getItem());
    }

    protected void положил(BlockPos cell) {
    }

    public void инструментДля(BlockState state) {
        this.takeBestFor(state);
    }

    public void подобрать(BlockPos cell) {
        this.pickUp(cell);
    }

    private ItemStack brick() {
        if (this.кирпич(this.getMainHandItem())) {
            return this.getMainHandItem();
        }

        if (!(this.bag instanceof МешокБори мешок && (!(this instanceof BoryaEntity боря) || !боря.ordered()))) {
            for (int slot = 0; slot < this.bag.getContainerSize(); slot++) {
                ItemStack stack = this.bag.getItem(slot);
                if (this.кирпич(stack)) {
                    return stack;
                }
            }

            return ItemStack.EMPTY;
        } else {
            мешок.дополнитьБлоки();

            for (int slot : МешокБори.БЛОКИ) {
                if (this.кирпич(this.bag.getItem(slot))) {
                    return this.bag.getItem(slot);
                }
            }

            return ItemStack.EMPTY;
        }
    }

    private Moves.Digging digs() {
        double efficiency = Breaking.mining(this);
        ItemStack hand = this.getMainHandItem();
        return new Moves.Digging(true, hand, efficiency, Breaking.haste(this), Tools.of(hand, this.bag, efficiency, s -> !this.неПоСилам(s)));
    }

    private boolean неПоСилам(ItemStack s) {
        return !(this instanceof BoryaEntity боря)
            ? false
            : МешокБори.лопатаНеПоСилам(s)
                || КиркаХозяйки.спрятана(s)
                || s.is(ItemTags.PICKAXES) && (!МешокБори.поСилам(s) || !КиркаХозяйки.она(s) && Кирка.хозяйкинаВДеле(боря));
    }

    private void takeBestFor(BlockState state) {
        double efficiency = Breaking.mining(this);
        ItemStack held = this.getMainHandItem();
        boolean heldBanned = this.неПоСилам(held);
        double cheapest = Breaking.perHardness(state, heldBanned ? ItemStack.EMPTY : held, efficiency, 1.0, true);
        boolean добыча = Breaking.сДобычей(state, heldBanned ? ItemStack.EMPTY : held);
        int take = -1;

        for (int slot = 0; slot < this.bag.getContainerSize(); slot++) {
            ItemStack stack = this.bag.getItem(slot);
            if (!stack.isEmpty() && !this.неПоСилам(stack)) {
                double price = Breaking.perHardness(state, stack, efficiency, 1.0, true);
                boolean сДобычей = Breaking.сДобычей(state, stack);
                if (Breaking.лучшеДляДобычи(сДобычей, price, добыча, cheapest)) {
                    cheapest = price;
                    take = slot;
                    добыча = сДобычей;
                }
            }
        }

        if (take < 0) {
            if (heldBanned) {
                this.setItemInHand(InteractionHand.MAIN_HAND, this.bag.addItem(held));
            }
        } else {
            ItemStack tool = this.bag.getItem(take);
            this.bag.setItem(take, held);
            this.setItemInHand(InteractionHand.MAIN_HAND, tool);
            this.setDropChance(EquipmentSlot.MAINHAND, 2.0F);
            McFriend.LOGGER.info(this.ярлык() + "Ходок: беру {} под {}", tool.getHoverName().getString(), state.getBlock().getName().getString());
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource cause, boolean playerKill) {
        super.dropCustomDeathLoot(level, cause, playerKill);

        for (int slot = 0; slot < this.bag.getContainerSize(); slot++) {
            ItemStack stack = this.bag.getItem(slot);
            if (!stack.isEmpty()) {
                this.spawnAtLocation(stack);
            }
        }

        this.bag.clearContent();
    }

    private void pickUp(BlockPos cell) {
        Drops.gather(this, new AABB(cell).inflate(0.5), this::stow, лежит -> !(лежит.getOwner() instanceof Player));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }

        if (player.isShiftKeyDown()) {
            this.openBag(player);
            return InteractionResult.SUCCESS;
        }

        ItemStack offered = player.getItemInHand(hand);
        ItemStack held = this.getMainHandItem();
        if (offered.isEmpty() && held.isEmpty()) {
            return InteractionResult.PASS;
        }

        this.setItemInHand(InteractionHand.MAIN_HAND, offered.isEmpty() ? ItemStack.EMPTY : offered.split(1));
        this.setDropChance(EquipmentSlot.MAINHAND, 2.0F);
        if (!held.isEmpty()) {
            player.getInventory().placeItemBackInInventory(held);
        }

        ItemStack now = this.getMainHandItem();
        player.displayClientMessage(Component.literal("[Ходок взял: " + (now.isEmpty() ? "ничего" : now.getHoverName().getString()) + "]"), true);
        if (!now.isEmpty()) {
            this.given(player, now);
        }

        if (this.goal != null) {
            this.replan();
        }

        return InteractionResult.SUCCESS;
    }

    protected void given(Player who, ItemStack what) {
    }

    public Moves.Body body() {
        return this.body(this.getAttributeValue(Attributes.MOVEMENT_SPEED), this.isSprinting());
    }

    public static boolean runsFrom(double straight) {
        return straight > 10.0;
    }

    protected boolean runsNow() {
        return runsFrom(this.away());
    }

    protected boolean tryHarder(String why) {
        return false;
    }

    protected boolean послеПоследней() {
        return false;
    }

    protected boolean давноНеБлиже() {
        return this.level().getGameTime() - this.ближеТик > 3600L;
    }

    protected boolean обычныйПусто() {
        return this.обычныйПусто;
    }

    protected boolean обычныйИсчерпан() {
        return this.обычныйИсчерпан;
    }

    protected long ближеТик() {
        return this.ближеТик;
    }

    protected boolean mayRunInstead() {
        return true;
    }

    protected final void наШаг(String why) {
        if (this.running
            && this.goal != null
            && !this.fleeing
            && !this.leaping
            && !this.laying
            && this.breaking.isEmpty()
            && this.onGround()
            && this.rejoinAt < 0) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: НА ШАГ — {}", why);
            this.begin(false, why, false);
        }
    }

    protected boolean mustReach() {
        return false;
    }

    public static boolean walkFits(Route route, double straight, Moves.Body walking) {
        return route != null && route.reached() && route.cost() <= straight * walking.walkCost() * 2.0;
    }

    private boolean replan() {
        if (this.goal == null) {
            return false;
        }

        if (this.runsNow()) {
            this.begin(true, "далеко", false);
        } else {
            this.begin(false, "близко", true);
        }

        return true;
    }

    private void begin(boolean run, String why, boolean trial) {
        this.begin(run, why, trial, false);
    }

    private void begin(boolean run, String why, boolean trial, boolean keep) {
        this.begin(run, why, trial, keep, keep ? this.route.target(this.route.size() - 1) : this.standingCell());
    }

    private BlockPos клеткаОпоры() {
        AABB коробка = this.getBoundingBox();
        double рост = this.body().height();
        int y = Mth.floor(this.getY() + 0.01);
        BlockPos лучшая = null;
        double ближе = Double.MAX_VALUE;

        for (int x = Mth.floor(коробка.minX + 0.001); x <= Mth.floor(коробка.maxX - 0.001); x++) {
            for (int z = Mth.floor(коробка.minZ + 0.001); z <= Mth.floor(коробка.maxZ - 0.001); z++) {
                for (int dy = 0; dy >= -1; dy--) {
                    BlockPos клетка = new BlockPos(x, y + dy, z);
                    if (Terrain.standable(this.level(), клетка, рост) && !(Math.abs(Terrain.footHeight(this.level(), клетка) - this.getY()) > 0.05)) {
                        double dx = x + 0.5 - this.getX();
                        double dz = z + 0.5 - this.getZ();
                        if (dx * dx + dz * dz < ближе) {
                            ближе = dx * dx + dz * dz;
                            лучшая = клетка;
                        }
                    }
                }
            }
        }

        return лучшая;
    }

    private BlockPos standingCell() {
        if (this.стартОтНог) {
            this.стартОтНог = false;
            return this.blockPosition();
        } else {
            return this.гдеСтоит();
        }
    }

    public BlockPos гдеСтоит() {
        BlockPos feet = this.blockPosition();
        double height = this.body().height();
        if (!Terrain.standable(this.level(), feet, height) && Terrain.standable(this.level(), feet.above(), height)) {
            return feet.above();
        }

        if (this.onGround() && !this.isInWater() && !Terrain.standable(this.level(), feet, height)) {
            BlockPos опора = this.клеткаОпоры();
            if (опора != null) {
                return опора;
            }
        }

        return feet;
    }

    private void begin(boolean run, String why, boolean trial, boolean keep, BlockPos from) {
        BlockPos target = this.standIn(this.goal);
        if (!keep && target != this.goal && from.equals(target)) {
            McFriend.LOGGER
                .info(this.ярлык() + "Ходок: в клетке цели {} не встать, стою у края в {} — дошёл", this.goal.toShortString(), target.toShortString());
            this.stop();
        } else if (this.сначалаНаружу(from)) {
            this.begin(run, why, trial, keep, from, this.выходНаверх != null ? this.выходНаверх : target);
        }
    }

    private boolean сначалаНаружу(BlockPos from) {
        if (this.level() instanceof ServerLevel server && this.goal != null) {
            if (this.выходНаверх != null && !this.подЗемлёй(from)) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: уже наверху ({}) — к цели {}", from.toShortString(), this.goal.toShortString());
                this.выходНаверх = null;
                this.closest = Double.MAX_VALUE;
                this.fruitless = 0;
            }

            if (this.выходНаверх != null || this.выходаНет) {
                return true;
            }

            if (this.наверхКЦели) {
                return true;
            }

            long dx = from.getX() - this.goal.getX();
            long dz = from.getZ() - this.goal.getZ();
            if ((dx * dx + dz * dz > 40000L || this.наверхПоход) && this.подЗемлёй(from)) {
                BlockPos кудаШёл = this.goal;
                if (this.наверхБезКирки(from)) {
                    if (ПОСЛЕ_ПЕРЕНОСА_ИДЁТ && this.goal == null) {
                        this.goal = кудаШёл;
                    }

                    this.наверхПотом = true;
                    return false;
                } else if (this.выходИщу) {
                    return false;
                } else {
                    Surface.Exit близкий = Surface.near(server, from);
                    if (близкий != null) {
                        this.наВыход(близкий, from);
                        return true;
                    } else {
                        this.выходИщу = true;
                        BlockPos цель = this.goal;
                        McFriend.LOGGER.info(this.ярлык() + "Ходок: под землёй, цель далеко — ищу выход наверх по карте мира");
                        Surface.farLater(server, from).thenAcceptAsync(дальний -> {
                            this.выходИщу = false;
                            if (this.goal != null && this.goal.equals(цель)) {
                                if (дальний == null) {
                                    McFriend.LOGGER.info(this.ярлык() + "Ходок: выхода наверх нет и по карте — иду к цели как есть");
                                    this.выходаНет = true;
                                } else {
                                    this.наВыход(дальний, this.blockPosition());
                                }

                                this.replan();
                            }
                        }, server.getServer());
                        return false;
                    }
                }
            } else {
                return true;
            }
        } else {
            return true;
        }
    }

    protected boolean наверхБезКирки(BlockPos from) {
        return false;
    }

    protected boolean выбираетсяНаружу() {
        return this.выходНаверх != null || this.наверхПоход;
    }

    private void наВыход(Surface.Exit выход, BlockPos from) {
        this.выходНаверх = выход.feet();
        this.closest = Double.MAX_VALUE;
        this.fruitless = 0;
        McFriend.LOGGER
            .info(
                this.ярлык() + "Ходок: под землёй ({}), цель {} далеко — сперва наружу: {}, {}",
                from.toShortString(),
                this.goal.toShortString(),
                выход.how(),
                выход.feet().toShortString()
            );
    }

    private boolean подЗемлёй(BlockPos feet) {
        return подЗемлёй(this.level(), feet);
    }

    public static boolean выбрался(Level level, BlockPos feet) {
        return !подЗемлёй(level, feet) && !вКолодце(level, feet);
    }

    static boolean вКолодце(Level level, BlockPos feet) {
        if (level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ()) > feet.getY() + 2) {
            return false;
        }

        for (Direction d : Plane.HORIZONTAL) {
            BlockPos к = feet.relative(d);
            boolean выше = пусто(level, к.above()) && пусто(level, к.above(2));
            if (пусто(level, к) && пусто(level, к.above()) && !подЗемлёй(level, к) || выше && !подЗемлёй(level, к.above())) {
                return false;
            }
        }

        return true;
    }

    private static boolean пусто(Level level, BlockPos клетка) {
        BlockState блок = level.getBlockState(клетка);
        return блок.is(BlockTags.LEAVES) || !блок.blocksMotion() && блок.getFluidState().isEmpty();
    }

    public static boolean подЗемлёй(Level level, BlockPos feet) {
        int верх = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ());

        for (int y = feet.getY() + 2; y < верх; y++) {
            BlockState над = level.getBlockState(new BlockPos(feet.getX(), y, feet.getZ()));
            if (Terrain.natural(над) && !над.is(BlockTags.LEAVES)) {
                return !(level instanceof ServerLevel мир && y >= Where.рельеф(мир, feet.getX(), feet.getZ(), Types.OCEAN_FLOOR_WG));
            }
        }

        return false;
    }

    private BlockPos standIn(BlockPos goal) {
        if (goal != null && this.level().isLoaded(goal)) {
            Moves.Body body = this.body();
            if (Terrain.standable(this.level(), goal, body.height())) {
                return goal;
            }

            boolean flooded = !this.level().getFluidState(goal).isEmpty() || !this.level().getFluidState(goal.above()).isEmpty();
            if (!flooded && !this.walledOff(goal, body)) {
                return goal;
            }

            BlockPos best = null;
            double bestGap = Double.MAX_VALUE;

            for (BlockPos cell : BlockPos.betweenClosed(goal.offset(-2, -3, -2), goal.offset(2, 2, 2))) {
                if (Terrain.standable(this.level(), cell, body.height()) && (!body.fearsWater() || !Terrain.wet(this.level(), cell))) {
                    double gap = cell.distSqr(goal);
                    if (gap < bestGap || gap == bestGap && cell.getY() < best.getY()) {
                        best = cell.immutable();
                        bestGap = gap;
                    }
                }
            }

            if (best == null) {
                return goal;
            }

            if (!best.equals(this.standInSaid)) {
                this.standInSaid = best;
                McFriend.LOGGER
                    .info(this.ярлык() + "Ходок: в клетке цели {} не встать — иду к ближайшей рядом, {}", goal.toShortString(), best.toShortString());
            }

            return best;
        } else {
            return goal;
        }
    }

    private boolean walledOff(BlockPos goal, Moves.Body body) {
        Moves.Digging digs = body.digging();

        for (BlockPos cell : new BlockPos[]{goal, goal.above()}) {
            BlockState state = this.level().getBlockState(cell);
            if (!state.getCollisionShape(this.level(), cell).isEmpty()
                && (!digs.allowed() || !Breaking.breakable(this.level(), cell, state) || !digs.lets(cell, state))) {
                return true;
            }
        }

        return false;
    }

    private void begin(boolean run, String why, boolean trial, boolean keep, BlockPos from, BlockPos where) {
        if (this.running != run) {
            this.running = run;
            this.applyDefaultSpeed();
        }

        if (this.thinking != null) {
            this.thinking.drop();
        }

        boolean короткий = !trial && !keep && this.mode == WalkerEntity.Mode.FULL && where != null && this.короткийПервый(from, where);
        boolean aiming = (this.mode == WalkerEntity.Mode.DIRECTION || короткий) && !trial;
        double cap = aiming ? (keep ? 2000.0 : 300.0) : 0.0;
        if (короткий) {
            McFriend.LOGGER
                .info(
                    this.ярлык() + "Ходок: цель далеко ({} бл), не у дома — первый кусок коротко, остальное на бегу",
                    String.format("%.0f", Math.sqrt(from.distSqr(where)))
                );
        }

        long snapped = System.nanoTime();
        Set<BlockPos> gone = new HashSet<>();
        Set<BlockPos> put = new HashSet<>();
        Set<BlockPos> dry = new HashSet<>();
        if (keep) {
            this.unfinished(gone, put, dry);
        }

        this.thinking = Thinker.start(this.level(), from, where, this.body(), cap, aiming, this.stickyCells(), this.banned(), gone, put, dry);
        this.ответНеРаньше = this.tickCount + this.задержкаПоиска;
        TickMeter.searched((System.nanoTime() - snapped) / 1000000.0);
        this.thinkingRun = run;
        this.thinkingWhy = короткий ? why + ", первый кусок коротко" : why;
        this.thinkingTrial = trial;
        this.thinkingKeep = keep;
        this.thinkingFrom = from;
        this.thinkingGoal = this.goal;
        if (!keep) {
            this.route = Route.NONE;
            this.next = Route.NONE;
            this.ждуЗапасС = -1;
            this.step = 0;
            this.stuck = 0;
            this.sinceSearch = 0;
            this.сменуДорогиСбросить();
            this.traced = 0;
        }
    }

    private void ponder() {
        if (this.thinking != null && this.thinking.ready() && this.tickCount >= this.ответНеРаньше) {
            this.take();
        }
    }

    public void задержкаПоиска(int тиков) {
        this.задержкаПоиска = Math.max(0, тиков);
    }

    private boolean rejoin() {
        if (this.thinking == null && !this.route.isEmpty()) {
            BlockPos here = this.blockPosition();
            int best = -1;
            double closest = Double.MAX_VALUE;

            for (int i = this.step; i < this.route.size(); i++) {
                double away = Math.sqrt(this.route.target(i).distSqr(here));
                if (away < closest) {
                    closest = away;
                    best = i;
                }
            }

            if (best >= 0 && !(closest > 8.0)) {
                Set<Router.Leap> ban = this.banned();
                if (!ban.isEmpty()) {
                    for (int i = best + 1; i < this.route.size(); i++) {
                        if (ban.contains(new Router.Leap(this.route.move(i).from(), this.route.move(i).to()))) {
                            return false;
                        }
                    }
                }

                if (closest < 0.5) {
                    int resume = best + 1;
                    if (resume < this.route.size()
                        && this.missed != null
                        && this.route.move(resume).from().equals(this.missed.from())
                        && this.route.move(resume).to().equals(this.missed.to())) {
                        McFriend.LOGGER.info(this.ярлык() + "Ходок: этот ход уже не вышел — не повторяю, считаю заново");
                        return false;
                    }

                    this.step = resume;
                    this.stuck = 0;
                    McFriend.LOGGER.info(this.ярлык() + "Ходок: сорвался, но стою на своём маршруте — иду с хода {}", this.step);
                    if (this.step >= this.route.size()) {
                        this.arrived();
                    }

                    return true;
                } else {
                    McFriend.LOGGER
                        .info(
                            this.ярлык() + "Ходок: сорвался — возвращаюсь на маршрут, до хода {} из {} ({} бл)",
                            best,
                            this.route.size(),
                            String.format("%.1f", closest)
                        );
                    this.rejoinAt = best;
                    this.begin(this.running, "возврат на маршрут", false, true, here, this.route.target(best));
                    return true;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private void blame(Move move, String why) {
        if (move != null) {
            Router.Leap leap = new Router.Leap(move.from(), move.to());
            long now = this.level().getGameTime();
            WalkerEntity.Tally was = this.failures.get(leap);
            int times = was == null ? 1 : was.times() + 1;
            if (times < 3) {
                this.failures.put(leap, new WalkerEntity.Tally(times, 0L));
            } else {
                this.failures.put(leap, new WalkerEntity.Tally(times, now + 1200L));
                McFriend.LOGGER
                    .info(
                        this.ярлык() + "Ходок: ХОД ЗАПРЕЩЁН на минуту — {} {} -> {} ({}, попыток {})",
                        move.kind(),
                        move.from().toShortString(),
                        move.to().toShortString(),
                        why,
                        times
                    );
            }
        }
    }

    private Set<Router.Leap> banned() {
        if (this.failures.isEmpty()) {
            return Set.of();
        }

        long now = this.level().getGameTime();
        Set<Router.Leap> live = new HashSet<>();
        this.failures.entrySet().removeIf(seen -> {
            WalkerEntity.Tally tally = seen.getValue();
            if (tally.until() > 0L && tally.until() <= now) {
                return true;
            }

            if (tally.until() > now) {
                live.add(seen.getKey());
            }

            return false;
        });
        return live;
    }

    private Set<BlockPos> stickyCells() {
        if (!this.route.isEmpty() && this.step < this.route.size()) {
            Set<BlockPos> cells = new HashSet<>();

            for (int i = this.step; i < this.route.size(); i++) {
                cells.add(this.route.target(i));
            }

            return cells;
        } else {
            return Set.of();
        }
    }

    private int сКлеткиПодНогами(Route дорога) {
        BlockPos ноги = this.blockPosition();
        if (ноги.equals(this.thinkingFrom)) {
            return 0;
        }

        int отсюда = 0;

        for (int i = 0; i < Math.min(дорога.size(), 8); i++) {
            Move ход = дорога.move(i);
            if (ход.kind() != Move.Kind.WALK && ход.kind() != Move.Kind.DIAGONAL || !ход.breaks().isEmpty()) {
                break;
            }

            BlockPos клетка = дорога.target(i);
            if (клетка.getY() == ноги.getY() && Math.abs(клетка.getX() - ноги.getX()) + Math.abs(клетка.getZ() - ноги.getZ()) <= 1) {
                отсюда = i;
            }
        }

        if (отсюда > 0) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: сдвинуло, пока думал — иду с хода {} из {}, а не с начала", отсюда, дорога.size());
        }

        return отсюда;
    }

    private static Route безПодСебя(Route found) {
        for (int i = 0; i < found.size(); i++) {
            Move ход = found.move(i);
            if (ход.kind() == Move.Kind.DIG && ход.to().equals(ход.from().below())) {
                return new Route(List.copyOf(found.moves().subList(0, i)), false, found.visited(), true, found.clipped());
            }
        }

        return found;
    }

    private static Route безСтройки(Route found) {
        for (int i = 0; i < found.size(); i++) {
            if (Moves.placed(found.move(i)) != null) {
                return new Route(List.copyOf(found.moves().subList(0, i)), false, found.visited(), true, found.clipped());
            }
        }

        return found;
    }

    private void take() {
        Route found = this.thinking.answer();
        double spent = this.thinking.spent();
        int chunks = this.thinking.chunks();
        boolean edged = this.thinking.edged();
        boolean trial = this.thinkingTrial;
        boolean keep = this.thinkingKeep;
        this.thinking = null;
        this.searchMillis = (float)spent;
        this.searchCells = found.visited();
        this.searchesTotal++;
        this.searchMillisTotal += spent;
        McFriend.LOGGER
            .info(
                this.ярлык() + "Ходок: {} {} ({}) — кусок {}, {} ходов, до цели {} бл, {} | клеток {}, {} мс В СТОРОНЕ, кусков мира {}{}",
                this.mode == WalkerEntity.Mode.DIRECTION ? "[направление]" : "[полный]",
                this.thinkingRun ? "БЕГОМ" : "ШАГОМ",
                this.thinkingWhy,
                found.isEmpty() ? "нет" : "до " + found.target(found.size() - 1).toShortString(),
                found.size(),
                String.format("%.0f", this.away()),
                found.why(),
                found.visited(),
                String.format("%.0f", spent),
                chunks,
                (keep ? " (в запас)" : "") + (edged ? " · упёрся в край мира" : "")
            );
        if (this.rejoinAt >= 0) {
            int back = this.rejoinAt;
            this.rejoinAt = -1;
            if (found.isEmpty()) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: вернуться на маршрут не вышло — считаю заново");
                this.carryOn("возврат на маршрут не нашёлся");
            } else {
                this.route = found.splice(this.route, back + 1);
                this.step = 0;
                this.stuck = 0;
                this.traced = 0;
                McFriend.LOGGER.info(this.ярлык() + "Ходок: вернулся на маршрут — {} ходов дорожки, всего {}", found.size(), this.route.size());
            }
        } else {
            if (!keep && !this.mustReach()) {
                this.обычныйПусто = found.isEmpty();
                this.обычныйИсчерпан = !found.reached() && found.exhausted();
            }

            if (!found.isEmpty() && !found.reached() && this.mustReach()) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: кусок в {} ходов до цели не доводит — в последней попытке такой не беру", found.size());
                found = Route.NONE;
            }

            if (!found.reached() && found.exhausted() && this.body().laying().careful()) {
                found = безСтройки(found);
            }

            if (!found.reached() && found.exhausted()) {
                found = безПодСебя(found);
            }

            if (found.reached() && this.goal != null && this.thinkingGoal != null && !this.thinkingGoal.equals(this.goal) && this.выходНаверх == null) {
                McFriend.LOGGER
                    .info(
                        this.ярлык() + "Ходок: досчитал к прежней цели {}, а цель уже {} — дойду и пойду дальше",
                        this.thinkingGoal.toShortString(),
                        this.goal.toShortString()
                    );
                found = new Route(found.moves(), false, found.visited(), found.exhausted(), found.clipped());
            }

            if (this.ждуСвою) {
                this.ждуСвою = false;
                if (!found.isEmpty() && this.goal != null) {
                    this.своя = found.moves();
                    this.свояДошла = found.reached();
                    McFriend.LOGGER.info(this.ярлык() + "Ходок: дорога к цели досчитана, пока отбегал ({} ходов), — возвращаюсь на неё", found.size());
                    if (this.вернуться()) {
                        return;
                    }

                    this.begin(true, "от злого", false, true);
                    return;
                }
            }

            if (!keep) {
                this.route = found;
                this.step = this.сКлеткиПодНогами(found);
                this.stuck = 0;
                this.traced = 0;
                if (trial && this.mayRunInstead() && !walkFits(this.route, this.away(), this.body())) {
                    this.begin(true, "пешком не годится", false);
                } else if (this.route.isEmpty()) {
                    if (this.tryHarder("дороги нет")) {
                        this.begin(this.thinkingRun, "вторая попытка", false);
                    } else if (this.послеПоследней()) {
                        this.replan();
                    } else {
                        McFriend.LOGGER.info(this.ярлык() + "Ходок: продолжения нет, стою");
                        this.tell("Отсюда туда дороги нет");
                        this.дорогиНет(this.goal);
                        this.stop();
                    }
                } else {
                    this.tell(this.mode == WalkerEntity.Mode.DIRECTION ? "Иду в сторону " + this.goal.toShortString() : "Иду в " + this.goal.toShortString());
                }
            } else {
                if (this.объездИдёт) {
                    this.объездИдёт = false;
                    if (this.объездДоСвоей && found.reached() && !found.isEmpty()) {
                        List<Move> вместе = new ArrayList<>(found.moves());
                        вместе.addAll(this.объездХвост);
                        found = new Route(List.copyOf(вместе), this.объездДошёлБы, found.visited(), false, found.clipped());
                    } else if (this.объездДоСвоей && found.reached()) {
                        found = new Route(this.объездХвост, this.объездДошёлБы, found.visited(), false, found.clipped());
                    } else if (this.объездДоСвоей) {
                        found = new Route(found.moves(), false, found.visited(), found.exhausted(), found.clipped());
                    }

                    this.объездХвост = List.of();
                }

                this.next = found;
            }
        }
    }

    private void tell(String text) {
        if (this.orderedBy != null && this.level() instanceof ServerLevel server) {
            Player player = server.getPlayerByUUID(this.orderedBy);
            if (player != null) {
                player.displayClientMessage(Component.literal("[ходок] " + text), true);
            }
        }
    }

    protected boolean короткийПервый(BlockPos from, BlockPos where) {
        return false;
    }

    public int searchesTotal() {
        return this.searchesTotal;
    }

    public double searchMillisTotal() {
        return this.searchMillisTotal;
    }

    public Route plan() {
        return this.route;
    }

    public int planStep() {
        return this.step;
    }

    public boolean pondering() {
        return this.thinking != null;
    }

    private double away() {
        BlockPos куда = this.выходНаверх != null ? this.выходНаверх : this.goal;
        return куда == null ? 0.0 : Math.sqrt(this.blockPosition().distSqr(куда));
    }

    private String ктоРядом() {
        List<Mob> мобы = this.level().getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(3.0), мx -> мx != this && мx.isAlive());
        if (мобы.isEmpty()) {
            return "никого";
        }

        StringBuilder с = new StringBuilder();

        for (Mob м : мобы) {
            LivingEntity на = м.getTarget();
            с.append(с.length() == 0 ? "" : "; ")
                .append(м.getType().getDescription().getString())
                .append(String.format(Locale.ROOT, " %.1f %.1f %.1f (%.1f бл)", м.getX(), м.getY(), м.getZ(), м.distanceTo(this)))
                .append(на == null ? ", ни на кого" : ", идёт на " + на.getName().getString());
        }

        return с.toString();
    }

    private void carryOn(String why) {
        this.счёт.пересчётов.merge(why, 1, Integer::sum);
        McFriend.LOGGER
            .info(
                this.ярлык() + "Ходок: БРОСАЮ МАРШРУТ — {} | пройдено {} из {}, до цели {} бл",
                why,
                this.step,
                this.route.size(),
                String.format("%.0f", this.away())
            );
        McFriend.LOGGER.info(this.ярлык() + "Ходок: рядом — {}", this.ктоРядом());
        double now = this.away();
        if (this.next.isEmpty() && this.thinking != null) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: кусок кончился, продолжение ЕЩЁ СЧИТАЕТСЯ — стою");
        }

        int patience = this.mode == WalkerEntity.Mode.DIRECTION ? 12 : 3;
        if (now < this.closest - 0.5) {
            this.closest = now;
            this.fruitless = 0;
            this.ближеТик = this.level().getGameTime();
        } else if (++this.fruitless > patience) {
            if (this.tryHarder("ближе не подобраться")) {
                this.fruitless = 0;
                this.begin(false, "вторая попытка", false);
                return;
            }

            if (this.послеПоследней()) {
                this.fruitless = 0;
                this.replan();
                return;
            }

            McFriend.LOGGER.info(this.ярлык() + "Ходок: ближе {} блоков не подобраться, стою", String.format("%.0f", now));
            this.stop();
            return;
        }

        this.запасИлиПоиск(true);
    }

    private boolean ещёСкользит() {
        return !this.onGround() || this.getDeltaMovement().horizontalDistance() > 0.05;
    }

    private void запасИлиПоиск(boolean можноЖдать) {
        if (this.next.isEmpty() && this.thinking != null && (this.thinkingKeep || this.ждуСвою) && СПОСОБ_ЗЛЫЕ >= 3 && this.сменаНаХоду) {
            this.ждуЗапасС = this.tickCount;
        } else {
            if (!this.next.isEmpty()) {
                Route ready = this.next;
                boolean fits = ready.moves().get(0).from().equals(this.blockPosition());
                if (!fits && можноЖдать && this.ещёСкользит()) {
                    this.ждуЗапасС = this.tickCount;
                    McFriend.LOGGER
                        .info(
                            this.ярлык() + "Ходок: кусок кончился, запас от {}, стою в {} — ещё скольжу, жду, пока встану",
                            ready.moves().get(0).from().toShortString(),
                            this.blockPosition().toShortString()
                        );
                    return;
                }

                this.next = Route.NONE;
                McFriend.LOGGER
                    .info(
                        this.ярлык() + "Ходок: кусок кончился, запас {} (запас от {}, стою в {})",
                        fits ? "ГОДЕН — иду дальше" : "не годится, считаю заново",
                        ready.moves().get(0).from().toShortString(),
                        this.blockPosition().toShortString()
                    );
                if (fits) {
                    this.route = ready;
                    this.step = 0;
                    this.stuck = 0;
                    this.traced = 0;
                    return;
                }

                if (СПОСОБ_ЗЛЫЕ >= 5 && this.сменаНаХоду) {
                    this.своя = ready.moves();
                    this.свояДошла = ready.reached();
                    if (this.вернуться()) {
                        return;
                    }
                }
            }

            if (!this.replan()) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: продолжения нет, стою");
                this.stop();
            }
        }
    }

    @Override
    public void tick() {
        if (this.наверхПотом && !this.level().isClientSide()) {
            this.наверхПотом = false;
            this.replan();
        }

        super.tick();
        this.swimLook();
        if (this.swinging) {
            this.swingTime++;
            if (this.swingTime >= 6) {
                this.swingTime = 0;
                this.swinging = false;
            }
        } else {
            this.swingTime = 0;
        }

        this.attackAnim = this.swingTime / 6.0F;
    }

    protected boolean присесть() {
        return false;
    }

    private void swimLook() {
        if (!this.level().isClientSide && !this.isSleeping() && !this.безСознания()) {
            boolean afloat = this.deepWater() && this.гребёт();
            if (afloat != this.isSwimming()) {
                this.setSwimming(afloat);
            }

            Pose want = afloat ? Pose.SWIMMING : (this.присесть() ? Pose.CROUCHING : Pose.STANDING);
            if (this.getPose() != want) {
                this.setPose(want);
            }

            this.swimTilt(afloat);
        }
    }

    private boolean гребёт() {
        if (!this.route.isEmpty() && this.step < this.route.size() || this.thinking != null || this.getDeltaMovement().horizontalDistanceSqr() > 9.0E-4) {
            this.грёбТик = this.tickCount;
        }

        return this.tickCount - this.грёбТик <= 20;
    }

    private boolean deepWater() {
        if (!this.isInWater()) {
            return false;
        }

        BlockPos at = this.blockPosition();
        if (!Terrain.wet(this.level(), at)) {
            at = at.below();
        }

        int deep = 0;

        while (deep < 2 && Terrain.wet(this.level(), at.below(deep))) {
            deep++;
        }

        return deep >= 2;
    }

    private void swimTilt(boolean afloat) {
        if (!afloat) {
            if (this.wasAfloat) {
                this.setXRot(0.0F);
                this.wasAfloat = false;
            }
        } else {
            if (!this.wasAfloat) {
                this.swimPitch = 0.0F;
            }

            this.wasAfloat = true;
            float want = 0.0F;
            if (!this.route.isEmpty() && this.step < this.route.size()) {
                want = this.swimWant(this.route.moves().get(this.step));
            }

            this.swimPitch = this.swimPitch + (want - this.swimPitch) * 0.25F;
            this.setXRot(this.swimPitch);
        }
    }

    private float swimWant(Move move) {
        double dx = move.to().getX() - move.from().getX();
        double dy = move.to().getY() - move.from().getY();
        double dz = move.to().getZ() - move.from().getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        return flat < 0.01 && Math.abs(dy) < 0.01 ? this.swimPitch : (float)(-Math.toDegrees(Math.atan2(dy, flat)));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.безСознания()) {
            this.getNavigation().stop();
            Vec3 v = this.getDeltaMovement();
            this.setDeltaMovement(0.0, v.y, 0.0);
        } else {
            this.sinceSearch++;
            if (this.выбраться()) {
                this.report();
            } else if (this.отдышаться()) {
                this.report();
            } else {
                this.instinct();
                this.угроза();
                this.ponder();
                this.walk();
                this.report();
            }
        }
    }

    private void walk() {
        this.стоитСейчас = false;
        this.забытьДальнююДверь();
        if (this.rejoinAt >= 0) {
            this.наПлаву();
        } else if (!this.pressUp() && !this.отходит() && !this.closeUp() && !this.порогЗакрыть()) {
            if (!this.route.isEmpty() && this.step < this.route.size()) {
                Move move = this.route.move(this.step);
                if (!this.leaping
                    && this.onGround()
                    && !this.isInWater()
                    && this.getY() < Terrain.footHeight(this.level(), move.from()) - 0.5
                    && this.getY() < Terrain.footHeight(this.level(), move.to()) - 0.5) {
                    McFriend.LOGGER
                        .info(
                            this.ярлык() + "Ходок: ход {} начинается в {}, а я стою ниже ({}) — пересчитываю от себя",
                            move.kind(),
                            move.from().toShortString(),
                            String.format(Locale.ROOT, "%.2f", this.getY())
                        );
                    this.стартОтНог = true;
                    this.carryOn("план не там, где тело");
                } else if (Moves.ВОДА_ЧИНИТЬ
                    && !this.leaping
                    && this.isInWater()
                    && (
                        move.kind() == Move.Kind.WALK
                            || move.kind() == Move.Kind.DIAGONAL
                            || move.kind() == Move.Kind.ASCEND
                            || move.kind() == Move.Kind.DESCEND
                    )
                    && this.мимоХода(move) > 1.3) {
                    McFriend.LOGGER
                        .info(
                            this.ярлык() + "Ходок: в воде снесло с хода {} {} -> {} на {} бл — пересчитываю от себя",
                            move.kind(),
                            move.from().toShortString(),
                            move.to().toShortString(),
                            String.format(Locale.ROOT, "%.1f", this.мимоХода(move))
                        );
                    this.carryOn("снесло с хода в воде");
                } else {
                    this.hold(move);
                    this.створкуСДороги(move);
                    if (!this.leaping && !this.fleeing && !this.злойБлизко() && this.постоять(move)) {
                        if (this.стоялТиков++ == 0) {
                            McFriend.LOGGER
                                .info(this.ярлык() + "Ходок: СТОЮ перед ходом {} {} -> {}", move.kind(), move.from().toShortString(), move.to().toShortString());
                        }

                        this.стоять(move);
                    } else {
                        if (this.стоялТиков > 0) {
                            McFriend.LOGGER.info(this.ярлык() + "Ходок: постоял {} тиков, иду дальше", this.стоялТиков);
                            this.стоялТиков = 0;
                        }

                        if (move.kind() != Move.Kind.DRY_SHAFT || !this.dryShaft(move)) {
                            if (this.leaping || !this.lay(move)) {
                                if (this.leaping || !this.mine(move)) {
                                    if (!this.leaping && move.kind() != Move.Kind.JUMP && move.kind() != Move.Kind.DROP) {
                                        if (this.reached(this.route.target(this.step))
                                            && this.rungDone(move)
                                            && (!спускПешком(move) || this.onGround() || this.isInWater() || this.onClimbable() || !this.спускТормозит())) {
                                            this.step++;
                                            this.stuck = 0;
                                            if (this.opened != null && this.route.move(this.step - 1).from().equals(this.opened)) {
                                                this.закрытьИз = this.route.move(this.step - 1).to().immutable();
                                            }

                                            if (this.порогЗакрыть()) {
                                                return;
                                            }

                                            if (this.step >= this.route.size()) {
                                                if (this.opened != null && this.закрытьИз != null) {
                                                    this.отойтиОтДвери();
                                                    return;
                                                }

                                                this.arrived();
                                                return;
                                            }

                                            this.lookAhead();
                                            if (this.route.isEmpty() || this.step >= this.route.size()) {
                                                return;
                                            }

                                            move = this.route.move(this.step);
                                            this.hold(move);
                                            if (this.lay(move)) {
                                                return;
                                            }

                                            if (this.mine(move)) {
                                                return;
                                            }

                                            if (move.kind() == Move.Kind.JUMP) {
                                                this.leap(move);
                                                return;
                                            }
                                        }

                                        this.open(move);
                                        this.drive(move);
                                    } else {
                                        this.leap(move);
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                this.hold(false);
                this.наПлаву();
                if (this.ждуЗапасС >= 0 && (!this.ещёСкользит() || this.tickCount - this.ждуЗапасС >= 10)) {
                    this.ждуЗапасС = -1;
                    this.запасИлиПоиск(false);
                }
            }
        }
    }

    private void open(Move move) {
        int dx = move.to().getX() - move.from().getX();
        int dz = move.to().getZ() - move.from().getZ();
        if (dx == 0 != (dz == 0)) {
            Direction side = dx != 0 ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
            this.open(move.from(), side);
            this.open(move.to(), side);
        }
    }

    private void open(BlockPos at, Direction side) {
        if (!(this.distanceToSqr(Vec3.atCenterOf(at)) > 9.0)) {
            BlockState state = this.level().getBlockState(at);
            if (Terrain.shut(state) || Terrain.shutGate(this.level(), at)) {
                BlockPos mech = Terrain.mechPos(this.level(), at, this.blockPosition());
                if (mech != null && !Terrain.plate(this.level().getBlockState(mech))) {
                    this.toPress = mech;
                    this.turning = 6;
                    return;
                }
            }

            if (Terrain.shutGate(this.level(), at)) {
                this.swing(InteractionHand.MAIN_HAND);
                this.level().setBlock(at, state.setValue(FenceGateBlock.OPEN, true), 10);
                this.level().playSound((Player)null, at, SoundEvents.FENCE_GATE_OPEN, SoundSource.BLOCKS, 1.0F, 1.0F);
                this.opened = at.immutable();
            } else if (this.закрыватьЗаСобой && this.opened == null && Terrain.openableDoor(state) && !Terrain.shut(state)) {
                this.opened = at.immutable();
            } else if (Terrain.openableDoor(state) && Terrain.shut(state)) {
                if (Terrain.doorBars(this.level(), at, side, true, this.getBbWidth()) || Terrain.doorBars(this.level(), at, side, false, this.getBbWidth())) {
                    this.swing(InteractionHand.MAIN_HAND);
                    ((DoorBlock)state.getBlock()).setOpen(this, this.level(), state, at, true);
                    this.opened = at.immutable();
                }
            }
        }
    }

    private boolean pressUp() {
        if (this.toPress == null || this.turning <= 0) {
            return false;
        }

        if (this.turnTo(this.toPress)) {
            return true;
        }

        BlockState state = this.level().getBlockState(this.toPress);
        this.swing(InteractionHand.MAIN_HAND);
        if (state.getBlock() instanceof ButtonBlock button) {
            button.press(state, this.level(), this.toPress, null);
            McFriend.LOGGER.info(this.ярлык() + "Ходок: нажал кнопку {}", this.toPress.toShortString());
        } else if (state.getBlock() instanceof LeverBlock lever) {
            lever.pull(state, this.level(), this.toPress, null);
            McFriend.LOGGER.info(this.ярлык() + "Ходок: дёрнул рычаг {}", this.toPress.toShortString());
        }

        this.toPress = null;
        return true;
    }

    private boolean turnTo(BlockPos cell) {
        this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
        this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 1.0);
        this.stuck = 0;
        Vec3 точка = Vec3.atCenterOf(cell);
        double dx = точка.x - this.getX();
        double dz = точка.z - this.getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        float target = (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float yaw = this.getYRot() + Mth.wrapDegrees(target - this.getYRot()) / this.turning;
        this.setYRot(yaw);
        this.setYBodyRot(yaw);
        if (!this.глядетьГлазами(точка, true)) {
            this.yHeadRot = yaw;
        }

        double lift = точка.y + 0.5 - this.getEyeY();
        this.setXRot((float)(-(Mth.atan2(lift, flat) * (180.0 / Math.PI))));
        this.turning--;
        return this.turning > 0;
    }

    private boolean порогЗакрыть() {
        if (this.opened == null
            || this.закрытьИз == null
            || this.leaping
            || this.step <= 0
            || this.step > this.route.size()
            || !this.route.move(this.step - 1).from().equals(this.закрытьИз)) {
            return false;
        } else if (this.blockPosition().equals(this.opened)) {
            this.закрытьИз = null;
            return false;
        } else {
            this.закрытьИз = null;
            this.turning = 6;
            return true;
        }
    }

    private void забытьДальнююДверь() {
        if (this.opened != null && this.position().distanceToSqr(Vec3.atCenterOf(this.opened)) > 64.0) {
            this.неЗакрывать(this.opened);
        }
    }

    private void отойтиОтДвери() {
        Vec3 дверь = Vec3.atBottomCenterOf(this.opened);
        Vec3 рядом = Vec3.atBottomCenterOf(this.закрытьИз);
        this.отходитКуда = рядом.add(рядом.subtract(дверь));
        this.отходитТиков = 20;
        this.закрытьИз = null;
    }

    public void закрытьДверь(BlockPos дверь, BlockPos рядом) {
        this.opened = дверь.immutable();
        this.закрытьИз = рядом.immutable();
        this.дверьДела = true;
        this.отойтиОтДвери();
    }

    public boolean закроетЗаСобой() {
        return this.opened != null;
    }

    public boolean закрываетДверь() {
        return this.opened != null && (this.отходитТиков > 0 || this.turning > 0 && this.toPress == null);
    }

    public void неЗакрывать(BlockPos дверь) {
        if (дверь != null && дверь.equals(this.opened)) {
            this.opened = null;
            this.закрытьИз = null;
            this.отходитТиков = 0;
            this.отходитКуда = null;
            this.дверьДела = false;
            if (this.toPress == null) {
                this.turning = 0;
            }
        }
    }

    private boolean отходит() {
        if (this.отходитТиков <= 0) {
            return false;
        }

        boolean отошёл = this.opened == null || this.position().subtract(Vec3.atBottomCenterOf(this.opened)).horizontalDistance() >= 1.3;
        if (!отошёл && --this.отходитТиков > 0) {
            this.getMoveControl().setWantedPosition(this.отходитКуда.x, this.отходитКуда.y, this.отходитКуда.z, 1.0);
            return true;
        }

        this.отходитТиков = 0;
        this.отходитКуда = null;
        if (this.opened != null) {
            this.turning = 6;
        } else if (!this.route.isEmpty() && this.step >= this.route.size()) {
            this.arrived();
            return true;
        }

        return false;
    }

    private boolean closeUp() {
        if (this.opened == null || this.turning <= 0) {
            return false;
        }

        if (this.turnTo(this.opened)) {
            return true;
        }

        BlockState state = this.level().getBlockState(this.opened);
        if (Terrain.openableDoor(state) && !Terrain.shut(state)) {
            this.swing(InteractionHand.MAIN_HAND);
            ((DoorBlock)state.getBlock()).setOpen(this, this.level(), state, this.opened, false);
            McFriend.LOGGER.info(this.ярлык() + "Ходок: закрыл за собой дверь {}", this.opened.toShortString());
            BlockPos вторая = !this.закрыватьЗаСобой && !this.дверьДела ? null : вторая(this.level(), this.opened, state);
            if (вторая != null) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: двойная — закрываю и вторую створку {}", вторая.toShortString());
                this.opened = вторая;
                this.turning = 6;
                return true;
            }
        } else if (Terrain.openableGate(state) && !Terrain.shutGate(this.level(), this.opened)) {
            this.swing(InteractionHand.MAIN_HAND);
            this.level().setBlock(this.opened, state.setValue(FenceGateBlock.OPEN, false), 10);
            this.level().playSound((Player)null, this.opened, SoundEvents.FENCE_GATE_CLOSE, SoundSource.BLOCKS, 1.0F, 1.0F);
            McFriend.LOGGER.info(this.ярлык() + "Ходок: закрыл за собой калитку {}", this.opened.toShortString());
        }

        this.opened = null;
        this.дверьДела = false;
        if (!this.route.isEmpty() && this.step >= this.route.size()) {
            this.arrived();
        }

        return true;
    }

    private static BlockPos вторая(Level мир, BlockPos дверь, BlockState эта) {
        if (!(эта.getBlock() instanceof DoorBlock)) {
            return null;
        }

        Direction лицо = эта.getValue(DoorBlock.FACING);
        BlockPos низ = эта.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? дверь.below() : дверь;

        for (Direction вбок : new Direction[]{лицо.getClockWise(), лицо.getCounterClockWise()}) {
            BlockPos там = низ.relative(вбок);
            BlockState та = мир.getBlockState(там);
            if (Terrain.openableDoor(та) && !Terrain.shut(та) && та.getValue(DoorBlock.FACING) == лицо && та.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
                AABB проём = new AABB(там).expandTowards(0.0, 1.0, 0.0);
                if (мир.getEntitiesOfClass(Mob.class, проём, м -> м.isAlive() && м instanceof Enemy).isEmpty()) {
                    return там.immutable();
                }
            }
        }

        return null;
    }

    private boolean rungDone(Move move) {
        if (move.kind() != Move.Kind.LADDER && move.kind() != Move.Kind.SWIM) {
            return true;
        } else {
            int dy = move.to().getY() - move.from().getY();
            if (dy > 0) {
                return this.getY() >= move.to().getY() - 0.05;
            } else {
                return dy < 0 ? this.getY() <= Moves.rungFloor(this.level(), move.to()) + 0.05 : true;
            }
        }
    }

    private void rungDrive(Move move) {
        int dy = move.to().getY() - move.from().getY();
        BlockPos column = dy > 0 ? move.from() : move.to();
        Vec3 axis = Vec3.atBottomCenterOf(column);
        double sideX = move.to().getX() - column.getX();
        double sideZ = move.to().getZ() - column.getZ();
        double aside = Math.sqrt(sideX * sideX + sideZ * sideZ);
        if (aside > 1.0E-4) {
            axis = axis.add(sideX / aside * 0.45, 0.0, sideZ / aside * 0.45);
        }

        if (dy > 0) {
            this.getJumpControl().jump();
        }

        this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 1.0);
        if (!this.глядетьГлазами(new Vec3(axis.x, this.getY() + this.getEyeHeight(), axis.z), true)) {
            this.getLookControl().setLookAt(axis.x, this.getY() + this.getEyeHeight(), axis.z);
        }

        Vec3 speed = this.getDeltaMovement();
        this.setDeltaMovement(Mth.clamp(axis.x - this.getX(), -0.1, 0.1), speed.y, Mth.clamp(axis.z - this.getZ(), -0.1, 0.1));
        if (++this.stuck > 120) {
            this.jammed(move);
            this.blame(move, "застрял на ходу");
            this.carryOn("застрял на ходу");
        }
    }

    private boolean reached(BlockPos cell) {
        Vec3 centre = Vec3.atBottomCenterOf(cell);
        double dx = this.getX() - centre.x;
        double dz = this.getZ() - centre.z;
        return dx * dx + dz * dz < 0.2025 && Math.abs(this.getY() - centre.y) < 1.0;
    }

    public void ярлык(String какой) {
        this.ярлык = какой != null && !какой.isEmpty() ? "[" + какой + "] " : "";
    }

    private String ярлык() {
        return this.ярлык;
    }

    private boolean выбраться() {
        List<BlockPos> мешают = this.вБлоках();
        boolean вязнет = this.stuckSpeedMultiplier.lengthSqr() > 1.0E-7;
        BlockPos наНельзя = мешают.isEmpty() && !вязнет ? this.стоитНаНельзя() : null;
        if (мешают.isEmpty() && !вязнет && наНельзя == null) {
            if (this.выбираюсь > 0) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: выбрался за {} тиков, стою в {}", this.выбираюсь, this.blockPosition().toShortString());
                this.выбираюсь = 0;
                this.полегку = 0;
                this.выход = null;
                this.stopDigging();
                this.пережидаю = this.goal != null && !this.fleeing ? 0 : -1;
            }

            if (this.пережидаю >= 0) {
                if (this.goal == null || this.fleeing || !this.route.isEmpty() || this.thinking != null) {
                    this.пережидаю = -1;
                } else if (this.пережидаю < 40 && this.неУлеглось()) {
                    this.пережидаю++;
                } else {
                    McFriend.LOGGER.info(this.ярлык() + "Ходок: вокруг улеглось за {} тиков — считаю путь", this.пережидаю);
                    this.пережидаю = -1;
                    this.replan();
                }
            }

            return false;
        } else {
            if (this.выбираюсь++ == 0) {
                McFriend.LOGGER
                    .info(
                        this.ярлык() + "Ходок: ЗАСТРЯЛ в {} — {}",
                        this.blockPosition().toShortString(),
                        наНельзя != null
                            ? "стою на " + this.level().getBlockState(наНельзя).getBlock().getName().getString() + ", поиску тут стоять нельзя — схожу"
                            : (
                                мешают.isEmpty()
                                    ? "вязну"
                                    : "в блоке "
                                        + this.level().getBlockState(мешают.get(0)).getBlock().getName().getString()
                                        + (мешают.size() > 1 ? " и ещё " + (мешают.size() - 1) : "")
                            )
                    );
                if (this.thinking != null) {
                    this.thinking.drop();
                    this.thinking = null;
                }

                this.route = Route.NONE;
                this.next = Route.NONE;
                this.step = 0;
                this.stuck = 0;
                this.leaping = false;
            }

            boolean толькоВязнет = мешают.isEmpty() && наНельзя == null;
            int полегкуДо = толькоВязнет && !this.быстроЛомается(this.вязкие()) ? 100 : 30;
            if (this.полегку < полегкуДо) {
                this.полегку++;
                if (this.выход == null) {
                    this.выход = this.кудаВыйти();
                }

                if (this.выход != null) {
                    Vec3 куда = Vec3.atBottomCenterOf(this.выход);
                    this.getNavigation().stop();
                    this.getMoveControl().setWantedPosition(куда.x, куда.y, куда.z, 1.0);
                    if (!this.глядетьГлазами(куда.add(0.0, this.getEyeHeight(), 0.0), false)) {
                        this.getLookControl().setLookAt(куда.x, куда.y + this.getEyeHeight(), куда.z);
                    }

                    if (this.выход.getY() > Mth.floor(this.getY() + 0.01) && this.onGround()) {
                        this.getJumpControl().jump();
                    }

                    return true;
                }
            }

            List<BlockPos> ломать = new ArrayList<>(мешают);
            ломать.addAll(this.вязкие());
            if (наНельзя != null) {
                ломать.add(наНельзя);
            }

            ломать.sort((a, b) -> Integer.compare(b.getY(), a.getY()));

            for (BlockPos клетка : ломать) {
                BlockState state = this.level().getBlockState(клетка);
                double ticks = Breaking.ticks(this.level(), клетка, state, this);
                if (!(ticks >= 1000000.0)) {
                    this.выкапывать(клетка, state);
                    return true;
                }
            }

            if (this.level().getGameTime() - this.некудаКогда >= 100L) {
                this.некудаКогда = this.level().getGameTime();
                McFriend.LOGGER.info(this.ярлык() + "Ходок: ЗАСТРЯЛ в {} — и выбраться некуда: кругом неломаемое", this.blockPosition().toShortString());
            }

            this.getNavigation().stop();
            return true;
        }
    }

    private BlockPos стоитНаНельзя() {
        if (this.onGround() && !this.isInWater() && !this.isInLava()) {
            BlockPos ноги = this.blockPosition();
            double рост = this.body().height();
            if (!Terrain.standable(this.level(), ноги, рост) && !Terrain.standable(this.level(), ноги.above(), рост)) {
                BlockPos ниже = ноги.below();
                if (!this.level().getBlockState(ниже).getCollisionShape(this.level(), ниже).isEmpty()
                    && this.level().getBlockState(ниже).getCollisionShape(this.level(), ниже).max(Axis.Y) < 1.0
                    && Terrain.standable(this.level(), ниже, рост)) {
                    return null;
                }

                if (this.клеткаОпоры() != null) {
                    return null;
                }

                BlockPos под = this.level().getBlockState(ноги).getCollisionShape(this.level(), ноги).isEmpty() ? ноги.below() : ноги;
                return this.level().getBlockState(под).getCollisionShape(this.level(), под).isEmpty() ? null : под;
            } else {
                return null;
            }
        } else {
            return null;
        }
    }

    private void выкапывать(BlockPos клетка, BlockState state) {
        if (!клетка.equals(this.digging)) {
            this.stopDigging();
            this.digging = клетка;
            this.takeBestFor(state);
            McFriend.LOGGER.info(this.ярлык() + "Ходок: выкапываюсь — ломаю {} в {}", state.getBlock().getName().getString(), клетка.toShortString());
        }

        Vec3 centre = Vec3.atCenterOf(клетка);
        this.getNavigation().stop();
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.6, 1.0, 0.6));
        if (!this.глядетьГлазами(centre, true)) {
            this.getLookControl().setLookAt(centre.x, centre.y, centre.z);
        }

        double ticks = Breaking.ticks(this.level(), клетка, state, this);
        if (++this.sinceSwing >= 6) {
            this.sinceSwing = 0;
            this.swing(InteractionHand.MAIN_HAND);
            SoundType sound = state.getSoundType();
            this.level().playSound((Player)null, клетка, sound.getHitSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F);
            this.chips(клетка, state);
        }

        this.digProgress = this.digProgress + 1.0 / Math.max(ticks, 1.0);
        this.level().destroyBlockProgress(this.getId(), клетка, Math.min(9, (int)(this.digProgress * 10.0)));
        if (this.digProgress >= 1.0) {
            if (state.getDestroySpeed(this.level(), клетка) > 0.0F) {
                this.getMainHandItem().hurtAndBreak(1, this, EquipmentSlot.MAINHAND);
            }

            this.level().destroyBlock(клетка, true, this);
            this.pickUp(клетка);
            this.stopDigging();
            this.полегку = 0;
            this.выход = null;
        }
    }

    private List<BlockPos> вБлоках() {
        AABB тело = this.getBoundingBox().deflate(0.01);
        List<BlockPos> мешают = new ArrayList<>(2);
        CollisionContext кто = CollisionContext.of(this);

        for (BlockPos клетка : BlockPos.betweenClosed(
            Mth.floor(тело.minX), Mth.floor(тело.minY), Mth.floor(тело.minZ), Mth.floor(тело.maxX), Mth.floor(тело.maxY), Mth.floor(тело.maxZ)
        )) {
            BlockState state = this.level().getBlockState(клетка);
            VoxelShape форма = state.getCollisionShape(this.level(), клетка, кто);
            if (!форма.isEmpty()) {
                for (AABB часть : форма.toAabbs()) {
                    if (часть.move(клетка).intersects(тело)) {
                        мешают.add(клетка.immutable());
                        break;
                    }
                }
            }
        }

        return мешают;
    }

    private List<BlockPos> вязкие() {
        AABB тело = this.getBoundingBox();
        List<BlockPos> все = new ArrayList<>(2);

        for (BlockPos клетка : BlockPos.betweenClosed(
            Mth.floor(тело.minX), Mth.floor(тело.minY), Mth.floor(тело.minZ), Mth.floor(тело.maxX), Mth.floor(тело.maxY), Mth.floor(тело.maxZ)
        )) {
            Block блок = this.level().getBlockState(клетка).getBlock();
            if (блок instanceof WebBlock || блок instanceof PowderSnowBlock || блок instanceof SweetBerryBushBlock) {
                все.add(клетка.immutable());
            }
        }

        return все;
    }

    private BlockPos кудаВыйти() {
        BlockPos ноги = this.blockPosition();
        double рост = this.body().height();
        BlockPos лучшая = null;
        double ближе = Double.MAX_VALUE;

        for (int dy = 1; dy >= -1; dy--) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos клетка = ноги.offset(dx, dy, dz);
                    if ((dx != 0 || dz != 0 || dy == 1) && Terrain.standable(this.level(), клетка, рост) && !Terrain.wet(this.level(), клетка)) {
                        double даль = Vec3.atBottomCenterOf(клетка).distanceToSqr(this.position());
                        if (даль < ближе) {
                            ближе = даль;
                            лучшая = клетка;
                        }
                    }
                }
            }
        }

        return лучшая;
    }

    public boolean выбирается() {
        return this.выбираюсь > 0;
    }

    private boolean неУлеглось() {
        if (this.level() instanceof ServerLevel server) {
            if (!server.getEntitiesOfClass(FallingBlockEntity.class, this.getBoundingBox().inflate(2.0, 6.0, 2.0)).isEmpty()) {
                return true;
            }

            BlockPos feet = this.blockPosition();

            for (BlockPos клетка : BlockPos.betweenClosed(feet.offset(-2, -1, -2), feet.offset(2, 3, 2))) {
                BlockState state = server.getBlockState(клетка);
                FluidState fluid = state.getFluidState();
                if (!fluid.isEmpty() && server.getFluidTicks().hasScheduledTick(клетка, fluid.getType())) {
                    return true;
                }

                if (!state.isAir() && server.getBlockTicks().hasScheduledTick(клетка, state.getBlock())) {
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    private boolean быстроЛомается(List<BlockPos> клетки) {
        if (клетки.isEmpty()) {
            return false;
        }

        for (BlockPos клетка : клетки) {
            BlockState state = this.level().getBlockState(клетка);
            if (!(state.getDestroySpeed(this.level(), клетка) <= 0.0F)) {
                boolean есть = this.getMainHandItem().getDestroySpeed(state) > 1.0F;

                for (int слот = 0; !есть && слот < this.bag.getContainerSize(); слот++) {
                    есть = this.bag.getItem(слот).getDestroySpeed(state) > 1.0F;
                }

                if (!есть) {
                    return false;
                }
            }
        }

        return true;
    }

    private void trace(String what, double gap) {
        if (tracing && this.traced < 600) {
            this.traced++;
            Vec3 v = this.getDeltaMovement();
            McFriend.LOGGER
                .info(
                    "след {} | ход {}/{} {} | скорость {} | до цели {} | земля={} | упёрся={} | смотрит {} | идёт {}",
                    String.format("%3d", this.traced),
                    this.step,
                    this.route.size(),
                    what,
                    String.format("%.4f", Math.sqrt(v.x * v.x + v.z * v.z)),
                    String.format("%.3f", gap),
                    this.onGround(),
                    this.horizontalCollision,
                    String.format("%+.0f", this.getYRot()),
                    String.format("%+.0f", Math.toDegrees(Math.atan2(v.z, v.x)) - 90.0)
                );
        }
    }

    private boolean lay(Move move) {
        BlockPos cell = Moves.placed(move);
        if (cell == null) {
            this.laying = false;
            return false;
        }

        if (move.kind() == Move.Kind.PILLAR) {
            this.lookUnderFeet(cell);
        }

        ItemStack brick = this.brick();
        if (brick.isEmpty()) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: стелить нечем, пересчитываю");
            this.laying = false;
            this.carryOn("блоки кончились");
            return true;
        }

        if (!this.level().getBlockState(cell).canBeReplaced()) {
            this.laying = false;
            return false;
        }

        if (this.layRest > 0) {
            this.layRest--;
            this.getNavigation().stop();
            Vec3 speed = this.getDeltaMovement();
            this.setDeltaMovement(speed.x * 0.5, speed.y, speed.z * 0.5);
            this.laying = true;
            return true;
        }

        Vec3 axis = Vec3.atBottomCenterOf(move.from());
        double off = Math.hypot(this.getX() - axis.x, this.getZ() - axis.z);
        if (move.kind() == Move.Kind.PILLAR && (this.getY() < move.from().getY() + 1.0 || this.getDeltaMovement().y > 0.0 || off > 0.3)) {
            this.laying = true;
            if (++this.stuck > 40) {
                this.laying = false;
                this.jammed(move);
                this.blame(move, "не встать к столбу");
                this.carryOn("не встать к столбу");
                return true;
            }

            this.getNavigation().stop();
            double drift = this.getDeltaMovement().horizontalDistance();
            if (!this.onGround() || !(off > 0.15) && !(drift > 0.02)) {
                this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 1.0);
                if (this.onGround()) {
                    this.setSprinting(false);
                    Vec3 speed = this.getDeltaMovement();
                    this.setDeltaMovement(0.0, speed.y, 0.0);
                    this.getJumpControl().jump();
                }

                return true;
            } else {
                this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 1.0);
                double vx = (axis.x - this.getX()) * 0.5;
                double vz = (axis.z - this.getZ()) * 0.5;
                double pace = Math.sqrt(vx * vx + vz * vz);
                if (pace > 0.2) {
                    vx *= 0.2 / pace;
                    vz *= 0.2 / pace;
                }

                this.setDeltaMovement(vx, this.getDeltaMovement().y, vz);
                return true;
            }
        } else {
            BlockPos against;
            Direction side;
            if (move.kind() == Move.Kind.STEP_OUT) {
                against = Moves.leanOn(this.level(), cell, move.from());
                side = against == null ? null : towards(against, cell);
                if (side != null && this.getBoundingBox().intersects(new AABB(cell))) {
                    Vec3 home = Vec3.atBottomCenterOf(move.from());
                    this.laying = true;
                    this.getMoveControl().setWantedPosition(home.x, this.getY(), home.z, 0.5);
                    if (++this.stuck > 40) {
                        this.laying = false;
                        this.blame(move, "не отплыть от места под блок");
                        this.carryOn("не отплыть от места под блок");
                    }

                    return true;
                }
            } else {
                against = move.from().below();
                side = move.kind() == Move.Kind.PILLAR ? Direction.UP : beside(move.from(), move.to());
            }

            if (side == null) {
                this.laying = false;
                return false;
            }

            Vec3 centre = Vec3.atCenterOf(cell);
            if (this.getEyePosition().distanceToSqr(centre) > 10.240000000000002) {
                this.laying = false;
                return false;
            }

            this.getNavigation().stop();
            if (move.kind() == Move.Kind.PILLAR) {
                this.lookUnderFeet(cell);
            } else if (!this.глядетьГлазами(centre, true)) {
                this.getLookControl().setLookAt(centre.x, centre.y, centre.z);
            }

            this.takeBrick(brick);
            if (!this.place(this.getMainHandItem(), against, side)) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: не дал положить блок в {} — пересчитываю", cell.toShortString());
                this.laying = false;
                this.carryOn("блок не лёг");
                return true;
            } else {
                this.swing(InteractionHand.MAIN_HAND);
                McFriend.LOGGER
                    .info(
                        this.ярлык() + "Ходок: положил блок в {} ({})",
                        cell.toShortString(),
                        move.kind() == Move.Kind.PILLAR ? "столб" : (move.kind() == Move.Kind.STEP_OUT ? "из воды" : "мост")
                    );
                this.положил(cell.immutable());
                this.laying = false;
                this.applySpeed(false);
                this.layRest = Settings.get().layPause();
                return true;
            }
        }
    }

    private void takeBrick(ItemStack want) {
        if (this.getMainHandItem() != want) {
            for (int slot = 0; slot < this.bag.getContainerSize(); slot++) {
                if (this.bag.getItem(slot) == want) {
                    ItemStack held = this.getMainHandItem();
                    this.bag.setItem(slot, held);
                    this.setItemInHand(InteractionHand.MAIN_HAND, want);
                    this.setDropChance(EquipmentSlot.MAINHAND, 2.0F);
                    return;
                }
            }
        }
    }

    private static Direction towards(BlockPos from, BlockPos to) {
        for (Direction side : Direction.values()) {
            if (from.relative(side).equals(to)) {
                return side;
            }
        }

        return null;
    }

    private static Direction beside(BlockPos from, BlockPos to) {
        for (Direction side : Plane.HORIZONTAL) {
            BlockPos step = from.relative(side);
            if (step.getX() == to.getX() && step.getZ() == to.getZ()) {
                return side;
            }
        }

        return null;
    }

    private boolean place(ItemStack stack, BlockPos against, Direction side) {
        if (stack.getItem() instanceof BlockItem block) {
            Vec3 var8 = new Vec3(
                against.getX() + 0.5 + side.getStepX() * 0.5, against.getY() + 0.5 + side.getStepY() * 0.5, against.getZ() + 0.5 + side.getStepZ() * 0.5
            );
            BlockHitResult hit = new BlockHitResult(var8, side, against, false);
            UseOnContext use = new UseOnContext(this.level(), null, InteractionHand.MAIN_HAND, stack, hit) {};
            return block.place(new BlockPlaceContext(use)).consumesAction();
        } else {
            return false;
        }
    }

    private boolean mine(Move move) {
        if (this.fleeing) {
            this.stopDigging();
            return false;
        }

        this.breaking.clear();
        Moves.broken(this.level(), move.from(), move.to(), this.getBbHeight(), this.getBbWidth(), move.kind(), this.breaking);
        if (this.breaking.isEmpty()) {
            this.stopDigging();
            return false;
        }

        if (move.kind() == Move.Kind.LADDER && this.onClimbable()) {
            this.getJumpControl().jump();
        }

        BlockPos cell = this.breaking.get(0);

        for (BlockPos other : this.breaking) {
            if (other.getY() > cell.getY()) {
                cell = other;
            }
        }

        Vec3 centre = Vec3.atCenterOf(cell);
        if (this.getEyePosition().distanceToSqr(centre) > 10.240000000000002) {
            this.stopDigging();
            return false;
        }

        BlockState state = this.level().getBlockState(cell);
        if (!cell.equals(this.digging)) {
            this.stopDigging();
            this.digging = cell;
            if (move.to().equals(move.from().below())) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: копаю ПОД СЕБЯ — {} в {}", state.getBlock().getName().getString(), cell.toShortString());
            }

            this.takeBestFor(state);
        }

        this.getNavigation().stop();
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.6, 1.0, 0.6));
        if (!this.глядетьГлазами(centre, true)) {
            this.getLookControl().setLookAt(centre.x, centre.y, centre.z);
        }

        double ticks = Breaking.ticks(this.level(), cell, state, this);
        if (ticks >= 1000000.0) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: {} не ломается — пересчитываю", cell.toShortString());
            this.stopDigging();
            this.carryOn("блок не ломается");
            return true;
        }

        if (++this.sinceSwing >= 6) {
            this.sinceSwing = 0;
            this.swing(InteractionHand.MAIN_HAND);
            SoundType sound = state.getSoundType();
            this.level().playSound((Player)null, cell, sound.getHitSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F);
            this.chips(cell, state);
        }

        this.digProgress = this.digProgress + 1.0 / Math.max(ticks, 1.0);
        this.level().destroyBlockProgress(this.getId(), cell, Math.min(9, (int)(this.digProgress * 10.0)));
        if (this.digProgress >= 1.0) {
            boolean armed = !this.getMainHandItem().isEmpty();
            if (state.getDestroySpeed(this.level(), cell) > 0.0F) {
                this.getMainHandItem().hurtAndBreak(1, this, EquipmentSlot.MAINHAND);
            }

            this.level().destroyBlock(cell, true, this);
            this.pickUp(cell);
            this.stopDigging();
            if (armed && this.getMainHandItem().isEmpty()) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: инструмент сломался — пересчитываю");
                if (!this.replan()) {
                    McFriend.LOGGER.info(this.ярлык() + "Ходок: без инструмента дороги нет, стою");
                    this.stop();
                }
            }
        }

        return true;
    }

    private void stopDigging() {
        if (this.digging != null) {
            this.level().destroyBlockProgress(this.getId(), this.digging, -1);
            this.digging = null;
        }

        this.digProgress = 0.0;
        this.sinceSwing = 0;
    }

    private void chips(BlockPos cell, BlockState state) {
        if (this.level() instanceof ServerLevel level) {
            Vec3 var7 = Vec3.atCenterOf(cell);
            Vec3 toMe = this.getEyePosition().subtract(var7);
            Direction face = Direction.getNearest(toMe.x, toMe.y, toMe.z);
            level.sendParticles(
                new BlockParticleOption(ParticleTypes.BLOCK, state),
                var7.x + face.getStepX() * 0.55,
                var7.y + face.getStepY() * 0.55,
                var7.z + face.getStepZ() * 0.55,
                6,
                0.12,
                0.12,
                0.12,
                0.02
            );
        }
    }

    @Override
    public void travel(Vec3 input) {
        if ((this.isInWater() || this.isInLava()) && input.z > 0.0) {
            super.travel(new Vec3(input.x, input.y, this.isInWater() && this.isSprinting() && !this.deepWater() ? 0.57 : 1.0));
        } else {
            super.travel(input);
        }
    }

    @Override
    public boolean updateFluidHeightAndDoFluidPushing(TagKey<Fluid> жидкость, double сила) {
        if (жидкость != FluidTags.WATER) {
            return super.updateFluidHeightAndDoFluidPushing(жидкость, сила);
        }

        boolean тонко = Moves.ВОДА_ЧИНИТЬ && this.водаУНог() < 0.3;
        boolean вВоде;
        if (тонко) {
            вВоде = super.updateFluidHeightAndDoFluidPushing(жидкость, 0.0);
        } else if (Moves.ТЕЧЕНИЕ_ВДОЛЬ_ХОДА) {
            Vec3 толчок = this.толчокТечения();
            вВоде = super.updateFluidHeightAndDoFluidPushing(жидкость, 0.0);
            Vec3 вдоль = вВоде && толчок.lengthSqr() > 1.0E-10 ? this.вдольХода() : null;
            if (вдоль != null) {
                this.setDeltaMovement(this.getDeltaMovement().add(вдоль.scale(толчок.dot(вдоль) * Moves.ДОЛЯ_ТЕЧЕНИЯ)));
            }
        } else {
            вВоде = super.updateFluidHeightAndDoFluidPushing(жидкость, сила * Math.min(1.0, Moves.ДОЛЯ_ТЕЧЕНИЯ));
        }

        if (вВоде && тонко) {
            this.fluidHeight.put(FluidTags.WATER, 0.0);
            this.resetFallDistance();
            this.clearFire();
            return false;
        } else {
            return вВоде;
        }
    }

    double водаУНог() {
        AABB тело = this.getBoundingBox();
        int x = Mth.floor(this.getX());
        int z = Mth.floor(this.getZ());
        MutableBlockPos к = new MutableBlockPos();
        double верх = Double.NEGATIVE_INFINITY;
        int низ = Mth.floor(тело.minY);

        for (int y = низ; y <= Mth.floor(тело.maxY); y++) {
            к.set(x, y, z);
            FluidState вода = this.level().getFluidState(к);
            if (вода.is(FluidTags.WATER)) {
                верх = Math.max(верх, y + вода.getHeight(this.level(), к));
            }
        }

        if (верх == Double.NEGATIVE_INFINITY) {
            return 0.0;
        }

        for (int y = низ; y >= низ - 2; y--) {
            к.set(x, y, z);
            if (!this.level().getFluidState(к).is(FluidTags.WATER)) {
                return y == низ ? Math.max(0.0, верх - (низ + 1.0)) : верх - (y + 1.0);
            }
        }

        return 2.0;
    }

    Vec3 толчокТечения() {
        AABB тело = this.getBoundingBox().deflate(0.001);
        Vec3 сумма = Vec3.ZERO;
        int клеток = 0;
        double глубина = 0.0;
        MutableBlockPos к = new MutableBlockPos();

        for (int x = Mth.floor(тело.minX); x < Mth.ceil(тело.maxX); x++) {
            for (int y = Mth.floor(тело.minY); y < Mth.ceil(тело.maxY); y++) {
                for (int z = Mth.floor(тело.minZ); z < Mth.ceil(тело.maxZ); z++) {
                    к.set(x, y, z);
                    FluidState вода = this.level().getFluidState(к);
                    if (вода.is(FluidTags.WATER)) {
                        double верх = y + вода.getHeight(this.level(), к);
                        if (!(верх < тело.minY)) {
                            глубина = Math.max(верх - тело.minY, глубина);
                            Vec3 течёт = вода.getFlow(this.level(), к);
                            сумма = сумма.add(глубина < 0.4 ? течёт.scale(глубина) : течёт);
                            клеток++;
                        }
                    }
                }
            }
        }

        return клеток != 0 && !(сумма.length() <= 0.0) ? сумма.scale(1.0 / клеток).normalize().scale(0.014) : Vec3.ZERO;
    }

    private Vec3 вдольХода() {
        if (!this.route.isEmpty() && this.step < this.route.size()) {
            Move ход = this.route.move(this.step);
            double x = ход.to().getX() - ход.from().getX();
            double z = ход.to().getZ() - ход.from().getZ();
            double по = Math.sqrt(x * x + z * z);
            if (по < 1.0E-6) {
                int y = ход.to().getY() - ход.from().getY();
                return y == 0 ? null : new Vec3(0.0, Math.signum(y), 0.0);
            } else {
                return new Vec3(x / по, 0.0, z / по);
            }
        } else {
            return null;
        }
    }

    private double мимоХода(Move ход) {
        double ax = ход.from().getX() + 0.5;
        double az = ход.from().getZ() + 0.5;
        double bx = ход.to().getX() + 0.5;
        double bz = ход.to().getZ() + 0.5;
        double dx = bx - ax;
        double dz = bz - az;
        double длина = dx * dx + dz * dz;
        double t = длина < 1.0E-9 ? 0.0 : Mth.clamp(((this.getX() - ax) * dx + (this.getZ() - az) * dz) / длина, 0.0, 1.0);
        return Math.hypot(this.getX() - (ax + dx * t), this.getZ() - (az + dz * t));
    }

    @Override
    protected float getWaterSlowDown() {
        return 0.825F;
    }

    private boolean ledgeAhead(Move move) {
        BlockPos to = move.to();
        if (!Terrain.wet(this.level(), to)) {
            return false;
        }

        BlockPos under = to.below();
        VoxelShape floor = this.level().getBlockState(under).getCollisionShape(this.level(), under);
        return !floor.isEmpty() && this.getY() < under.getY() + floor.max(Axis.Y);
    }

    private boolean duck(Move move) {
        int floor = move.to().getY();
        double ceiling = Math.min(this.ceiling(this.blockPosition(), floor), this.ceiling(move.to(), floor));
        if (this.getY() + this.getBbHeight() <= ceiling - 0.05) {
            return false;
        }

        Vec3 v = this.getDeltaMovement();
        this.setDeltaMovement(v.x, Math.min(v.y, -0.08), v.z);
        return true;
    }

    private double ceiling(BlockPos column, int floor) {
        double пол = this.getBbWidth() / 2.0;

        for (int up = 1; up <= 3; up++) {
            BlockPos cell = new BlockPos(column.getX(), floor + up, column.getZ());
            VoxelShape shape = this.level().getBlockState(cell).getCollisionShape(this.level(), cell);
            double низ = Double.MAX_VALUE;

            for (AABB кусок : shape.toAabbs()) {
                if (кусок.maxX > 0.5 - пол && кусок.minX < 0.5 + пол && кусок.maxZ > 0.5 - пол && кусок.minZ < 0.5 + пол) {
                    низ = Math.min(низ, кусок.minY);
                }
            }

            if (низ < Double.MAX_VALUE) {
                return cell.getY() + низ;
            }
        }

        return Double.MAX_VALUE;
    }

    protected boolean постоять(Move move) {
        Predicate<Move> проба = постоятьНаСтенде.get(this.getUUID());
        return проба != null && проба.test(move);
    }

    public boolean стоит() {
        return this.стоитСейчас;
    }

    private void стоять(Move move) {
        this.стоитСейчас = true;
        this.getNavigation().stop();
        this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 1.0);
        Vec3 axis = Vec3.atBottomCenterOf(move.from());
        double vx = (axis.x - this.getX()) * 0.5;
        double vz = (axis.z - this.getZ()) * 0.5;
        double pace = Math.sqrt(vx * vx + vz * vz);
        if (pace > 0.2) {
            vx *= 0.2 / pace;
            vz *= 0.2 / pace;
        }

        this.setDeltaMovement(vx, this.getDeltaMovement().y, vz);
    }

    protected boolean глядетьГлазами(Vec3 куда, boolean работа) {
        return false;
    }

    protected boolean безСознания() {
        return false;
    }

    private void lookUnderFeet(BlockPos cell) {
        double yaw = Math.toRadians(this.yBodyRot);
        Vec3 at = Vec3.atCenterOf(cell).add(-Math.sin(yaw) * 0.3, 0.0, Math.cos(yaw) * 0.3);
        if (!this.глядетьГлазами(at, true)) {
            this.getLookControl().setLookAt(at.x, at.y, at.z, this.getHeadRotSpeed(), 90.0F);
        }
    }

    private boolean спускСадится(Move move) {
        if (!this.onGround() && !this.isInWater() && !this.isInLava() && !this.onClimbable() && this.спускТормозит()) {
            Vec3 цель = Vec3.atBottomCenterOf(move.to());
            double пол = Terrain.footHeight(this.level(), move.to());
            double высота = this.getY() - пол;
            if (!(высота <= 0.02) && !(this.getY() > Terrain.footHeight(this.level(), move.from()) + 0.01)) {
                Vec3 скорость = this.getDeltaMovement();
                double y = высота;
                double vy = скорость.y;

                int тиков;
                for (тиков = 0; y > 0.0 && тиков < 60; тиков++) {
                    y += vy;
                    vy = (vy - 0.08) * 0.98;
                }

                double dx = цель.x - this.getX();
                double dz = цель.z - this.getZ();
                double даль = Math.sqrt(dx * dx + dz * dz);
                double ход = скорость.horizontalDistance();
                double нужно = Math.min(Math.max(ход, 0.05), даль / Math.max(1, тиков));
                this.getNavigation().stop();
                this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 1.0);
                this.setDeltaMovement(даль < 1.0E-4 ? 0.0 : dx / даль * нужно, скорость.y, даль < 1.0E-4 ? 0.0 : dz / даль * нужно);
                this.trace("СПУСК держу", даль);
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private static boolean спускПешком(Move move) {
        return (move.kind() == Move.Kind.DESCEND || move.kind() == Move.Kind.DIG) && move.to().getY() < move.from().getY();
    }

    private boolean спускТормозит() {
        if (this.step + 1 >= this.route.size()) {
            return true;
        }

        Move этот = this.route.move(this.step);
        Move дальше = this.route.move(this.step + 1);
        if (дальше.kind() != Move.Kind.WALK && дальше.kind() != Move.Kind.DESCEND) {
            return true;
        }

        int ax = Integer.signum(этот.to().getX() - этот.from().getX());
        int az = Integer.signum(этот.to().getZ() - этот.from().getZ());
        int bx = дальше.to().getX() - дальше.from().getX();
        int bz = дальше.to().getZ() - дальше.from().getZ();
        return ax != bx || az != bz;
    }

    private void drive(Move move) {
        this.ногиВелиТик = this.tickCount;
        boolean ducking = this.isInWater() && this.duck(move);
        if (!ducking && this.isInWater() && (this.getY() < move.to().getY() - 0.3 || this.ledgeAhead(move))) {
            this.getJumpControl().jump();
        }

        if (this.isInWater() && !ducking && move.to().getY() < move.from().getY() && this.getY() > move.to().getY() + 0.05) {
            this.goDownInWater();
        }

        if (this.isInLava() && this.getY() < move.to().getY() - 0.3) {
            this.getJumpControl().jump();
        }

        if (move.kind() == Move.Kind.SWIM && move.to().getY() != move.from().getY()) {
            if (move.to().getY() > move.from().getY() && this.isInWater()) {
                this.getJumpControl().jump();
            }

            if (!this.rungDone(move)) {
                this.rungDrive(move);
                return;
            }
        }

        if (move.kind() == Move.Kind.LADDER) {
            if (move.to().getY() > move.from().getY() && this.onClimbable()) {
                this.getJumpControl().jump();
            }

            if (!this.rungDone(move)) {
                this.rungDrive(move);
                return;
            }
        }

        if (!спускПешком(move) || !this.спускСадится(move)) {
            Vec3 centre = Vec3.atBottomCenterOf(this.route.target(this.step));
            double dx = this.getX() - centre.x;
            double dz = this.getZ() - centre.z;
            this.trace(move.kind().toString(), Math.sqrt(dx * dx + dz * dz));
            this.getMoveControl().setWantedPosition(centre.x, centre.y, centre.z, this.approach(move, dx, dz));
            if (move.kind() == Move.Kind.PILLAR) {
                this.lookUnderFeet(Moves.placed(move));
            } else {
                BlockPos впереди = this.route.target(Math.min(this.step + 2, this.route.size() - 1));
                Vec3 дорога = Vec3.atBottomCenterOf(впереди).add(0.0, this.getEyeHeight(), 0.0);
                Vec3 глаза = this.getEyePosition();
                double неБлиже = 3.0;
                if (дорога.distanceTo(глаза) < неБлиже) {
                    double вбокX = дорога.x - глаза.x;
                    double вбокZ = дорога.z - глаза.z;
                    double вбок = Math.sqrt(вбокX * вбокX + вбокZ * вбокZ);
                    if (вбок < 0.3) {
                        Vec3 ход = Vec3.directionFromRotation(0.0F, this.getYRot());
                        вбокX = ход.x;
                        вбокZ = ход.z;
                        вбок = Math.max(1.0E-6, Math.sqrt(вбокX * вбокX + вбокZ * вбокZ));
                    }

                    дорога = new Vec3(глаза.x + вбокX / вбок * неБлиже, дорога.y, глаза.z + вбокZ / вбок * неБлиже);
                }

                if (!this.глядетьГлазами(дорога, false)) {
                    this.getLookControl().setLookAt(centre.x, centre.y + this.getEyeHeight(), centre.z);
                }
            }

            double lift = Terrain.footHeight(this.level(), this.route.target(this.step)) - this.getY();
            if (move.kind() == Move.Kind.ASCEND && this.onGround() && lift > 0.3 && dx * dx + dz * dz < 1.9599999999999997) {
                this.getJumpControl().jump();
            }

            if (++this.stuck > 40) {
                this.jammed(move);
                this.blame(move, "застрял перед прыжком");
                this.carryOn("застрял перед прыжком");
            }
        }
    }

    private void jammed(Move move) {
        BlockPos where = this.blockPosition();
        double floor = Terrain.footHeight(this.level(), where);
        double from = Terrain.footHeight(this.level(), move.from());
        double to = Terrain.footHeight(this.level(), move.to());
        double rise = to - floor;
        double dx = move.to().getX() + 0.5 - this.getX();
        double dz = move.to().getZ() + 0.5 - this.getZ();
        double gap = Math.sqrt(dx * dx + dz * dz);
        double speed = this.getDeltaMovement().horizontalDistance();
        boolean here = where.getX() == move.from().getX() && where.getZ() == move.from().getZ();
        String why;
        if (!here) {
            why = "он не в клетке, из которой ход планировался — стоит в " + where.toShortString();
        } else if (rise > 1.25) {
            why = String.format("подъём %.2f, а прыжок берёт %.2f — не допрыгнуть", rise, 1.25);
        } else if (this.horizontalCollision) {
            why = "упёрся в стену и продолжает толкаться";
        } else if (speed < 0.01) {
            why = "стоит на месте, но ни во что не упёрся — его держит что-то ещё";
        } else {
            why = "идёт, но не приближается — цель хода недостижима с этого места";
        }

        McFriend.LOGGER
            .info(
                this.ярлык() + "Ходок: ЗАСТРЯЛ на ходу {} из {} | {} {} -> {}",
                this.step,
                this.route.size(),
                move.kind(),
                move.from().toShortString(),
                move.to().toShortString()
            );
        McFriend.LOGGER.info("   где он:     {} = клетка {}", String.format("%.2f, %.2f, %.2f", this.getX(), this.getY(), this.getZ()), where.toShortString());
        McFriend.LOGGER
            .info(
                "   полы:       под ним {} | у начала хода {} | у цели {}",
                String.format("%.2f", floor),
                String.format("%.2f", from),
                String.format("%.2f", to)
            );
        McFriend.LOGGER
            .info(
                "   подъём:     {} | переступает {} | прыжок берёт {}",
                String.format("%+.2f", rise),
                String.format("%.2f", this.getAttributeValue(Attributes.STEP_HEIGHT)),
                String.format("%.2f", 1.25)
            );
        McFriend.LOGGER
            .info(
                "   ход:        до цели {} | скорость {} | земля {} | упёрся {}",
                String.format("%.2f", gap),
                String.format("%.3f", speed),
                this.onGround(),
                this.horizontalCollision
            );
        McFriend.LOGGER.info("   ВЫВОД:      {}", why);
    }

    private double approach(Move move, double dx, double dz) {
        if (this.glide() < 1.0) {
            return 0.0;
        }

        if (this.step < this.route.size() - 1) {
            return 1.0;
        }

        if (move.kind() == Move.Kind.JUMP) {
            return 1.0;
        }

        double gap = Math.sqrt(dx * dx + dz * dz);
        if (gap >= 0.9) {
            return 1.0;
        }

        double part = (gap - 0.45) / 0.45;
        return Mth.clamp(0.5 + 0.5 * part, 0.5, 1.0);
    }

    private double glide() {
        if (this.onGround() && !this.isInWater() && !this.route.isEmpty()) {
            double friction = this.level().getBlockState(this.getBlockPosBelowThatAffectsMyMovement()).getBlock().getFriction();
            if (friction <= 0.61) {
                return 1.0;
            }

            double keep = friction * 0.91;
            double[] stop = this.nextStop();
            if (stop == null) {
                return 1.0;
            }

            double allowed = stop[1] + stop[0] * (1.0 - keep) / keep;
            double speed = this.getDeltaMovement().horizontalDistance();
            return speed > allowed ? 0.0 : 1.0;
        } else {
            return 1.0;
        }
    }

    private double[] nextStop() {
        double lastX = this.getX();
        double lastZ = this.getZ();
        double along = 0.0;

        for (int i = this.step; i < this.route.size() && i < this.step + 8; i++) {
            Move move = this.route.move(i);
            if (move.kind() == Move.Kind.JUMP || move.kind() == Move.Kind.DROP) {
                return null;
            }

            Vec3 centre = Vec3.atBottomCenterOf(move.to());
            along += Math.sqrt((centre.x - lastX) * (centre.x - lastX) + (centre.z - lastZ) * (centre.z - lastZ));
            lastX = centre.x;
            lastZ = centre.z;
            if (along > 5.0) {
                return null;
            }

            if (i == this.route.size() - 1) {
                return this.next.isEmpty() ? new double[]{along, 0.0} : null;
            }

            double turn = turn(move, this.route.move(i + 1));
            if (turn >= 60.0) {
                return new double[]{along, 0.03};
            }

            if (turn >= 25.0) {
                return new double[]{along, 0.1};
            }
        }

        return null;
    }

    private static double turn(Move one, Move two) {
        double ax = one.to().getX() - one.from().getX();
        double az = one.to().getZ() - one.from().getZ();
        double bx = two.to().getX() - two.from().getX();
        double bz = two.to().getZ() - two.from().getZ();
        double a = Math.sqrt(ax * ax + az * az);
        double b = Math.sqrt(bx * bx + bz * bz);
        if (!(a < 1.0E-6) && !(b < 1.0E-6)) {
            double cos = Mth.clamp((ax * bx + az * bz) / (a * b), -1.0, 1.0);
            return Math.toDegrees(Math.acos(cos));
        } else {
            return 0.0;
        }
    }

    private void lookAhead() {
        if (!this.route.isEmpty() && !this.route.reached()) {
            if (this.thinking == null && this.next.isEmpty()) {
                McFriend.LOGGER
                    .info(
                        this.ярлык() + "Ходок: кусок кончается ({} из {}) — считаю продолжение от {}",
                        this.step,
                        this.route.size(),
                        this.route.target(this.route.size() - 1).toShortString()
                    );
                this.begin(this.running, "продолжение", false, true);
            }
        }
    }

    private void unfinished(Set<BlockPos> gone, Set<BlockPos> put, Set<BlockPos> dry) {
        if (this.route != null && !this.route.isEmpty()) {
            List<BlockPos> breaks = new ArrayList<>();
            boolean lays = this.body().laying().state() != null;

            for (int i = Math.max(0, this.step); i < this.route.size(); i++) {
                Move move = this.route.move(i);
                if (move.kind() == Move.Kind.DRY_SHAFT) {
                    gone.addAll(move.breaks());
                    put.addAll(Moves.shaftWalls(this.level(), move.from()));
                    dry.add(move.from().immutable());
                    dry.add(move.from().above().immutable());
                } else {
                    breaks.clear();
                    Moves.broken(this.level(), move.from(), move.to(), this.getBbHeight(), this.getBbWidth(), move.kind(), breaks);
                    gone.addAll(breaks);
                    BlockPos block = Moves.placed(move);
                    if (block != null && lays) {
                        put.add(block.immutable());
                    }
                }
            }
        }
    }

    private void arrived() {
        if (this.fleeing) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: отошёл от опасности в {}", this.blockPosition().toShortString());
            this.calm();
        } else if (this.route.reached()) {
            if (this.выходНаверх != null && !this.наверхПоход) {
                McFriend.LOGGER
                    .info(this.ярлык() + "Ходок: выбрался наверх в {} — теперь к цели {}", this.выходНаверх.toShortString(), this.goal.toShortString());
                this.выходНаверх = null;
                this.closest = Double.MAX_VALUE;
                this.fruitless = 0;
                this.replan();
            } else {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: дошёл до {}", this.goal.toShortString());
                this.stop();
            }
        } else {
            this.carryOn("маршрут кончился, до цели не дошёл");
        }
    }

    protected boolean плывётПоДелу() {
        return false;
    }

    public boolean fleeing() {
        return this.fleeing;
    }

    protected Danger злыеРядом() {
        return Danger.NONE;
    }

    private boolean злойБлизко() {
        return СПОСОБ_ЗЛЫЕ >= 6 && this.tickCount - this.злойДоТик <= 10 && this.злойДо < 16.0;
    }

    private void угроза() {
        if (СПОСОБ_ЗЛЫЕ >= 3 && !this.fleeing && this.goal != null && this.выбираюсь <= 0 && !this.level().isClientSide && this.tickCount % 5 == 0) {
            boolean сЗемли = !this.leaping && (this.onGround() || this.isInWater());
            Danger злые = this.объезжатьЗлых() ? this.злыеРядом() : Danger.NONE;
            if (!злые.есть()) {
                this.сменаНаХоду = false;
            } else {
                long сейчас = this.level().getGameTime();
                BlockPos тут = this.blockPosition();
                double доМеня = злые.дальность(тут);
                boolean идёт = !this.route.isEmpty() && this.step < this.route.size();
                this.злойДо = доМеня;
                this.злойДоТик = this.tickCount;
                if (!идёт) {
                    if (this.rejoinAt < 0 && сЗемли && доМеня < (СПОСОБ_ЗЛЫЕ >= 6 ? 10.0 : 16.0) && сейчас - this.отбегВ >= 20L) {
                        this.отбег(злые, доМеня);
                    }
                } else if (this.rejoinAt < 0) {
                    int вход = -1;
                    double тревога = СПОСОБ_ЗЛЫЕ >= 6 ? 10.0 : 16.0;

                    for (int i = this.step; i < this.route.size(); i++) {
                        double д = злые.дальность(this.route.target(i));
                        if (д < тревога && д < доМеня - 1.0) {
                            вход = i;
                            break;
                        }
                    }

                    if (вход >= 0 && !this.объездИдёт) {
                        if (СПОСОБ_ЗЛЫЕ != 3 && (вход != this.step || !(злые.дальность(this.route.target(this.step)) < (СПОСОБ_ЗЛЫЕ >= 6 ? 6.0 : 8.0)))) {
                            int выход = -1;

                            for (int i = вход + 1; i < this.route.size(); i++) {
                                if (злые.дальность(this.route.target(i)) >= 20.0) {
                                    выход = i;
                                    break;
                                }
                            }

                            if (сейчас - this.объездВ >= (выход < 0 ? 60 : 10)) {
                                this.объезд(вход, выход, сейчас);
                            }
                        } else {
                            if (сЗемли && сейчас - this.отбегВ >= 20L) {
                                this.отбег(злые, доМеня);
                            }
                        }
                    }
                }
            }
        }
    }

    protected boolean объезжатьЗлых() {
        return true;
    }

    private void сменуДорогиСбросить() {
        this.объездИдёт = false;
        this.объездХвост = List.of();
        this.своя = List.of();
        this.ждуСвою = false;
    }

    private void объезд(int вход, int выход, long сейчас) {
        int резать = СПОСОБ_ЗЛЫЕ >= 6 ? Math.max(this.step, Math.min(вход - 1, this.step + 3)) : this.step;
        if (СПОСОБ_ЗЛЫЕ >= 6) {
            Danger злые = this.злыеРядом();

            while (резать > this.step && злые.дальность(this.route.target(резать)) < 14.0) {
                резать--;
            }
        }

        BlockPos от = this.route.target(резать);
        BlockPos куда = выход < 0 ? null : this.route.target(выход);
        this.объездХвост = выход < 0 ? List.of() : List.copyOf(this.route.moves().subList(выход + 1, this.route.size()));
        this.объездДошёлБы = выход >= 0 && this.route.reached();
        this.объездДоСвоей = выход >= 0;
        this.объездИдёт = true;
        this.объездВ = сейчас;
        this.сменаНаХоду = true;
        this.объездов++;
        McFriend.LOGGER
            .info(
                this.ярлык() + "Ходок: злой у дороги (ход {} из {}) — объезд на ходу от {} {}",
                вход + 1,
                this.route.size(),
                от.toShortString(),
                куда == null ? "до цели: за злым своей дороги нет" : "до своей дороги в " + куда.toShortString()
            );
        this.next = Route.NONE;
        this.route = new Route(List.copyOf(this.route.moves().subList(0, резать + 1)), false, this.route.visited(), false, this.route.clipped());
        this.closest = Double.MAX_VALUE;
        this.fruitless = 0;
        this.ближеТик = сейчас;
        if (куда != null) {
            this.begin(this.running, "объезд", false, true, от, куда);
        } else {
            this.begin(this.running, "объезд до цели", false, true);
        }
    }

    private void отбег(Danger злые, double доМеня) {
        long сейчас = this.level().getGameTime();
        this.отбегВ = сейчас;
        long начал = System.nanoTime();
        Route прочь = Escape.find(this.level(), this.blockPosition(), this.body(), злые, СПОСОБ_ЗЛЫЕ >= 6 ? 16 : 22, 26, 2500);
        double мс = (System.nanoTime() - начал) / 1000000.0;
        TickMeter.searched(мс);
        if (прочь.moves().isEmpty()) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: злой в {} бл, а отбежать некуда", String.format(Locale.ROOT, "%.0f", доМеня));
        } else {
            boolean идёт = !this.route.isEmpty() && this.step < this.route.size();
            boolean считается = СПОСОБ_ЗЛЫЕ >= 5 && !идёт && this.thinking != null && this.rejoinAt < 0 && !this.объездИдёт;
            if (СПОСОБ_ЗЛЫЕ >= 5 && !считается) {
                if (this.объездИдёт) {
                    this.своя = this.объездХвост;
                    this.свояДошла = this.объездДошёлБы;
                } else if (идёт) {
                    List<Move> остаток = new ArrayList<>(this.route.moves().subList(Math.min(this.step + 1, this.route.size()), this.route.size()));
                    boolean дошла = this.route.reached();
                    if (!this.next.isEmpty()) {
                        остаток.addAll(this.next.moves());
                        дошла = this.next.reached();
                    }

                    this.своя = List.copyOf(остаток);
                    this.свояДошла = дошла;
                }
            } else if (СПОСОБ_ЗЛЫЕ < 5) {
                this.своя = List.of();
            }

            if (!считается && this.thinking != null) {
                this.thinking.drop();
                this.thinking = null;
            }

            this.ждуСвою = считается;
            this.rejoinAt = -1;
            this.stopDigging();
            this.объездИдёт = false;
            this.объездХвост = List.of();
            this.сменаНаХоду = true;
            this.отбегов++;
            this.route = new Route(прочь.moves(), false, прочь.visited(), false, 0);
            this.next = Route.NONE;
            this.ждуЗапасС = -1;
            this.step = 0;
            this.stuck = 0;
            this.traced = 0;
            this.closest = Double.MAX_VALUE;
            this.fruitless = 0;
            this.ближеТик = сейчас;
            this.running = true;
            this.applyDefaultSpeed();
            McFriend.LOGGER
                .info(
                    this.ярлык() + "Ходок: злой в {} бл — отбегаю в {} ({} ходов; отбег сосчитан за {} мс в тике, клеток {}), {}",
                    String.format(Locale.ROOT, "%.0f", доМеня),
                    this.route.target(this.route.size() - 1).toShortString(),
                    this.route.size(),
                    String.format(Locale.ROOT, "%.1f", мс),
                    прочь.visited(),
                    считается
                        ? "дорога к цели считается дальше — вернусь на неё"
                        : (!this.своя.isEmpty() ? "потом на свою дорогу" : "дорогу к цели считаю оттуда")
                );
            if (!считается) {
                if (this.своя.isEmpty() || !this.вернуться()) {
                    this.begin(true, "от злого", false, true);
                }
            }
        }
    }

    private boolean вернуться() {
        if (!this.своя.isEmpty() && this.goal != null) {
            Danger злые = this.злыеРядом();
            boolean идёт = !this.route.isEmpty() && this.step < this.route.size();
            BlockPos от = идёт ? this.route.target(this.route.size() - 1) : this.standingCell();
            int куда = -1;
            double лучше = Double.MAX_VALUE;

            for (int i = 0; i < this.своя.size(); i++) {
                BlockPos клетка = this.своя.get(i).to();
                if (!злые.есть() || !(злые.дальность(клетка) < 20.0)) {
                    double д = Math.sqrt(клетка.distSqr(от));
                    if (д <= лучше) {
                        лучше = д;
                        куда = i;
                    }
                }
            }

            if (куда < 0) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: вся своя дорога у злых ({} ходов) — считаю новую", this.своя.size());
                this.своя = List.of();
                return false;
            }

            BlockPos клетка = this.своя.get(куда).to();
            McFriend.LOGGER
                .info(
                    this.ярлык() + "Ходок: на свою дорогу — от {} до её хода {} из {} в {} ({} бл)",
                    от.toShortString(),
                    куда + 1,
                    this.своя.size(),
                    клетка.toShortString(),
                    String.format(Locale.ROOT, "%.0f", лучше)
                );
            this.объездХвост = List.copyOf(this.своя.subList(куда + 1, this.своя.size()));
            this.объездДошёлБы = this.свояДошла;
            this.объездДоСвоей = true;
            this.объездИдёт = true;
            this.объездВ = this.level().getGameTime();
            this.сменаНаХоду = true;
            this.next = Route.NONE;
            if (!идёт) {
                this.ждуЗапасС = this.tickCount;
            }

            this.begin(true, "на свою дорогу", false, true, от, клетка);
            return true;
        } else {
            return false;
        }
    }

    protected void fled() {
    }

    private void instinct() {
        if (++this.heatAge >= 4) {
            this.heatAge = 0;
            this.heat = Heat.of(this.level());
        }

        if (this.fleeing) {
            if (!this.route.isEmpty()) {
                return;
            }

            if (this.thinking != null) {
                this.thinking.drop();
                this.thinking = null;
            }

            this.calm();
        }

        int here = this.heat.body(this.blockPosition());
        boolean going = !this.route.isEmpty() || this.thinking != null;
        if (this.isInLava() || here == 0) {
            this.flee(this.isInLava() ? "в лаве" : "огонь в самой клетке");
        } else if (this.наКостре()) {
            this.flee(new Campfires(this.level()), 1, "стоит на костре");
        } else if (!going && here < 3) {
            this.flee("огонь ближе трёх клеток");
        } else if (going || !this.water()) {
            if (!going || !this.flooded()) {
                if (this.goal != null && !this.route.isEmpty() && this.level().getGameTime() - this.heatReplanAt >= 20L) {
                    BlockPos hot = this.aheadHot();
                    if (hot != null
                        && this.heatReplanCell != null
                        && hot.distSqr(this.heatReplanCell) <= 4.0
                        && this.level().getGameTime() - this.heatReplanAt < 200L) {
                        if (!this.heatSameSaid) {
                            this.heatSameSaid = true;
                            McFriend.LOGGER.info(this.ярлык() + "Ходок: у огня {} обхода нет — иду той же дорогой", hot.toShortString());
                        }
                    } else if (hot != null) {
                        this.heatReplanAt = this.level().getGameTime();
                        this.heatReplanCell = hot.immutable();
                        this.heatSameSaid = false;
                        обходовОгня++;
                        McFriend.LOGGER.info(this.ярлык() + "Ходок: на пути огонь у {} — ищу дорогу в обход", hot.toShortString());
                        this.replan();
                    }
                }
            }
        }
    }

    private boolean наКостре() {
        AABB тело = this.getBoundingBox().deflate(0.001);

        for (BlockPos клетка : BlockPos.betweenClosed(
            BlockPos.containing(тело.minX, тело.minY, тело.minZ), BlockPos.containing(тело.maxX, Math.min(тело.maxY, тело.minY + 1.0), тело.maxZ)
        )) {
            if (Terrain.litCampfire(this.level().getBlockState(клетка))) {
                return true;
            }
        }

        return false;
    }

    private BlockPos aheadHot() {
        int last = Math.min(this.route.size(), this.step + 6);

        for (int i = this.step; i < last; i++) {
            BlockPos cell = this.route.target(i);
            if (this.heat.body(cell) <= 1) {
                return cell;
            }
        }

        return null;
    }

    private boolean water() {
        if (this.isInWater()) {
            if (this.плывётПоДелу()) {
                return false;
            }

            long сейчас = this.level().getGameTime();
            if (сейчас < this.берегИскатьВ) {
                return false;
            }

            Hazard wet = Flood.wet(this.level());
            final Danger злые = this.злыеРядом();
            Hazard простоВода = wet;
            if (злые.есть()) {
                final Hazard вода = wet;
                wet = new Hazard() {
                    @Override
                    public int body(BlockPos feet) {
                        return вода.body(feet) >= 1 && злые.дальность(feet) >= 8.0 ? 1 : 0;
                    }

                    @Override
                    public double toll(BlockPos feet, double walkCost) {
                        return вода.toll(feet, walkCost) + злые.toll(feet, walkCost);
                    }
                };
            }

            Snapshot снимок = Snapshot.around(this.level(), this.blockPosition(), 42);
            Set<Router.Leap> нельзя = Moves.ВОДА_ЧИНИТЬ ? this.banned() : Set.of();
            Route берег = Escape.find(снимок, this.blockPosition(), this.body(), wet, 1, 40, 6000, нельзя);
            if (берег.moves().isEmpty() && злые.есть()) {
                берег = Escape.find(снимок, this.blockPosition(), this.body(), простоВода, 1, 40, 6000, нельзя);
            }

            boolean отошёл = this.flee(берег, "в воде — выбираюсь на сушу");
            if (!отошёл) {
                this.берегИскатьВ = сейчас + 20L;
            }

            return отошёл;
        } else {
            this.refreshFlood();
            return this.flood.flowing() && this.flood.body(this.blockPosition()) <= 1 ? this.flee(this.flood, 3, "рядом разливается вода") : false;
        }
    }

    private boolean flooded() {
        this.refreshFlood();
        return this.flood.flowing() && this.flood.body(this.blockPosition()) <= 1 && this.flee(this.flood, 3, "на пути разливается вода");
    }

    private void refreshFlood() {
        if (++this.floodAge >= 4 && this.level() instanceof ServerLevel server) {
            this.floodAge = 0;
            this.flood = Flood.around(server, this.blockPosition());
        }
    }

    private void flee(String why) {
        this.flee(this.heat, 5, why);
    }

    private boolean flee(Hazard hazard, int enough, String why) {
        return this.flee(Escape.find(this.level(), this.blockPosition(), this.body(), hazard, enough), why);
    }

    private boolean flee(Route escape, String why) {
        if (escape.moves().isEmpty()) {
            if (this.level().getGameTime() - this.nowhereAt >= 40L) {
                this.nowhereAt = this.level().getGameTime();
                McFriend.LOGGER.info(this.ярлык() + "Ходок: ОПАСНО — {}, а отойти некуда", why);
            }

            return false;
        } else {
            if (this.goal != null && this.orderedBy != null) {
                this.resumeGoal = this.goal;
                this.resumeOwner = this.orderedBy;
            }

            if (this.thinking != null) {
                this.thinking.drop();
                this.thinking = null;
            }

            this.leaping = false;
            this.stopDigging();
            this.rejoinAt = -1;
            this.fleeing = true;
            this.goal = escape.moves().get(escape.moves().size() - 1).to();
            this.route = escape;
            this.next = Route.NONE;
            this.step = 0;
            this.stuck = 0;
            this.running = true;
            this.applyDefaultSpeed();
            this.fled();
            McFriend.LOGGER.info(this.ярлык() + "Ходок: ОПАСНО — {}, отхожу в {} ({} ходов)", why, this.goal.toShortString(), escape.moves().size());
            return true;
        }
    }

    private BlockPos cooler(BlockPos destination) {
        Heat around = Heat.of(this.level());
        if (around.body(destination) >= 3) {
            return destination;
        }

        Route aside = Escape.find(this.level(), destination, this.body(), around);
        return aside.moves().isEmpty() ? destination : aside.moves().get(aside.moves().size() - 1).to();
    }

    private void calm() {
        this.fleeing = false;
        BlockPos goal = this.resumeGoal;
        UUID owner = this.resumeOwner;
        this.resumeGoal = null;
        this.resumeOwner = null;
        this.stop();
        if (goal != null) {
            Player who = owner == null ? null : this.level().getPlayerByUUID(owner);
            McFriend.LOGGER.info(this.ярлык() + "Ходок: продолжаю путь к {}", goal.toShortString());
            this.sendTo(goal, who);
        }
    }

    private double maxLeap() {
        Moves.Body body = this.body();
        return Math.max(1.0 / body.walkCost(), Moves.airSpeed(body));
    }

    private boolean mustBrake(double ux, double uz) {
        if (this.step + 1 >= this.route.size()) {
            return true;
        }

        Move next = this.route.move(this.step + 1);
        double nx = next.to().getX() - next.from().getX();
        double nz = next.to().getZ() - next.from().getZ();
        double len = Math.sqrt(nx * nx + nz * nz);
        return len < 1.0E-4 ? true : nx / len * ux + nz / len * uz < 0.7;
    }

    private void crash(Move move) {
        this.счёт.врезался++;
        AABB box = this.getBoundingBox().inflate(0.02, 0.0, 0.02);
        List<BlockPos> touched = new ArrayList<>(2);

        for (BlockPos cell : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            BlockState state = this.level().getBlockState(cell);
            VoxelShape shape = state.getCollisionShape(this.level(), cell);
            if (!shape.isEmpty()) {
                for (AABB part : shape.toAabbs()) {
                    if (part.move(cell).intersects(box)) {
                        touched.add(cell.immutable());
                        break;
                    }
                }
            }
        }

        List<BlockPos> paid = new ArrayList<>(6);
        Moves.broken(this.level(), move.from(), move.to(), this.getBbHeight(), this.getBbWidth(), move.kind(), paid);
        BlockPos guilty = null;
        boolean known = false;

        for (BlockPos cell : touched) {
            if (paid.contains(cell)) {
                guilty = cell;
                known = true;
                break;
            }

            if (guilty == null) {
                guilty = cell;
            }
        }

        Vec3 from = Vec3.atBottomCenterOf(move.from());
        double offX = this.getX() - from.x;
        double offZ = this.getZ() - from.z;
        double along = offX * this.leapX + offZ * this.leapZ;
        double side = -offX * this.leapZ + offZ * this.leapX;
        double takeoff = Terrain.footHeight(this.level(), move.from());
        double landing = Terrain.footHeight(this.level(), move.to());
        double flat = Math.sqrt(from.distanceToSqr(Vec3.atBottomCenterOf(move.to())));
        double air = move.kind() == Move.Kind.DROP ? Moves.fallTicks(takeoff - landing) : Moves.jumpTicks(landing - takeoff);
        double planned = air <= 0.0 ? 0.0 : flat / air;
        String why;
        if (guilty == null) {
            why = "коробка ни во что не упирается — упёрся кто-то другой, не блок";
        } else if (known) {
            why = "план ЗНАЛ про эту клетку и заплатил за снос, а руки её не сломали";
        } else if (this.getY() < takeoff - 0.01) {
            why = String.format("дуга ушла ниже пола отрыва на %.2f — коридор туда не смотрит", takeoff - this.getY());
        } else if (Math.abs(side) > this.getBbWidth() / 2.0) {
            why = String.format("снесло вбок на %.2f, а коридор щупал полосу шириной %.2f", Math.abs(side), this.getBbWidth());
        } else {
            why = "ни одна из известных причин не подходит";
        }

        McFriend.LOGGER
            .info(this.ярлык() + "Ходок: УДАР на тике {} | ход {} {} -> {}", this.airTicks, move.kind(), move.from().toShortString(), move.to().toShortString());
        McFriend.LOGGER.info("   задел:      {}", touched.isEmpty() ? "ничего" : touched.toString());
        if (guilty != null) {
            McFriend.LOGGER
                .info("   это:        {} | в коридоре: {}", this.level().getBlockState(guilty).getBlock().getName().getString(), known ? "ДА" : "нет");
        }

        McFriend.LOGGER
            .info(
                "   где он:     {} | вбок {} | прошёл {} из {}",
                String.format("%.2f, %.2f, %.2f", this.getX(), this.getY(), this.getZ()),
                String.format("%+.2f", side),
                String.format("%.2f", along),
                String.format("%.2f", flat)
            );
        McFriend.LOGGER
            .info(
                "   высота:     ноги {} | пол отрыва {} | пол посадки {}",
                String.format("%.2f", this.getY()),
                String.format("%.2f", takeoff),
                String.format("%.2f", landing)
            );
        McFriend.LOGGER.info("   скорость:   оторвался {} | план закладывал {}", String.format("%.3f", this.launchSpeed), String.format("%.3f", planned));
        McFriend.LOGGER.info("   ВЫВОД:      {}", why);
    }

    private void afloat(Move move) {
        if (this.reached(this.route.target(this.step))) {
            this.step++;
            this.stuck = 0;
            if (this.step >= this.route.size()) {
                this.arrived();
            }
        } else if (this.getY() < Terrain.footHeight(this.level(), move.from()) - 0.5) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: сорвался в воду с {} перед прыжком, пересчитываю", move.from().toShortString());
            this.blame(move, "сорвался в воду перед прыжком");
            this.carryOn("сорвался в воду перед прыжком");
        } else if (move.kind() == Move.Kind.DROP) {
            this.drive(move);
        } else {
            if (++this.stuck > 40) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: из воды не прыгнуть на {}, пересчитываю", move.to().toShortString());
                this.blame(move, "прыжок из воды");
                this.carryOn("прыжок из воды");
            }
        }
    }

    private void leap(Move move) {
        this.ногиВелиТик = this.tickCount;
        Vec3 landing = Vec3.atBottomCenterOf(move.to());
        double dx = landing.x - this.getX();
        double dz = landing.z - this.getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        if (!this.leaping) {
            if (!this.onGround()) {
                if (this.isInWater() || this.isInLava()) {
                    this.afloat(move);
                }
            } else if (move.kind() == Move.Kind.DROP && this.reached(this.route.target(this.step))) {
                this.step++;
                this.stuck = 0;
                if (this.step >= this.route.size()) {
                    this.arrived();
                }
            } else {
                Vec3 from = Vec3.atBottomCenterOf(move.from());
                if (this.getY() < Terrain.footHeight(this.level(), move.from()) - 0.5) {
                    McFriend.LOGGER.info(this.ярлык() + "Ходок: сорвался с {} перед прыжком, пересчитываю", move.from().toShortString());
                    this.blame(move, "сорвался с кромки перед прыжком");
                    this.carryOn("сорвался с кромки перед прыжком");
                } else {
                    double lineX = landing.x - from.x;
                    double lineZ = landing.z - from.z;
                    double lineLen = Math.sqrt(lineX * lineX + lineZ * lineZ);
                    double ux = lineLen < 1.0E-4 ? 0.0 : lineX / lineLen;
                    double uz = lineLen < 1.0E-4 ? 0.0 : lineZ / lineLen;
                    double offX = this.getX() - from.x;
                    double offZ = this.getZ() - from.z;
                    double along = offX * ux + offZ * uz;
                    double side = -offX * uz + offZ * ux;
                    double edge = Terrain.footingReach(this.level(), move.from(), ux, uz) + this.getBbWidth() / 2.0 - 0.1 - this.maxLeap();
                    edge = Math.max(0.0, edge);
                    double rise = Terrain.footHeight(this.level(), move.to()) - this.getY();
                    boolean sliding = move.kind() == Move.Kind.DROP;
                    double air = Math.ceil(sliding ? Moves.fallTicks(-rise) : Moves.jumpTicks(rise));
                    double ceiling = sliding ? 1.0 / this.body().walkCost() : this.maxLeap();
                    boolean enough = flat <= air * ceiling * 0.9;
                    boolean crooked = Math.abs(side) > 0.15;
                    if ((crooked || !enough) && along < edge) {
                        double aimX = from.x + ux * edge;
                        double aimZ = from.z + uz * edge;
                        this.getMoveControl().setWantedPosition(aimX, from.y, aimZ, 1.0);
                        Vec3 кромка = new Vec3(aimX, from.y + this.getEyeHeight(), aimZ);
                        Vec3 глазаСейчас = this.getEyePosition();
                        if (кромка.distanceTo(глазаСейчас) < 3.0) {
                            кромка = new Vec3(глазаСейчас.x + ux * 3.0, кромка.y, глазаСейчас.z + uz * 3.0);
                        }

                        if (!this.глядетьГлазами(кромка, false)) {
                            this.getLookControl().setLookAt(кромка.x, кромка.y, кромка.z);
                        }

                        this.trace("К КРОМКЕ до неё " + String.format("%.2f", edge - along), flat);
                    } else {
                        double need = flat / air;
                        double have = this.getDeltaMovement().horizontalDistance();
                        double landRoom = Math.max(0.0, Terrain.footingReach(this.level(), move.to(), ux, uz) + this.getBbWidth() / 2.0 - 0.1);
                        double roomy = (flat + landRoom) / air;
                        double speed = flat < 1.0E-4 ? 0.0 : Mth.clamp(Math.min(Math.max(need, have), roomy), 0.15, ceiling);
                        float yaw = (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
                        this.setYRot(yaw);
                        this.setYBodyRot(yaw);
                        if (!this.глядетьГлазами(this.getEyePosition().add(Vec3.directionFromRotation(0.0F, yaw).scale(4.0)), false)) {
                            this.yHeadRot = yaw;
                        }

                        this.setDeltaMovement(
                            flat < 1.0E-4 ? 0.0 : dx / flat * speed, sliding ? this.getDeltaMovement().y : 0.42, flat < 1.0E-4 ? 0.0 : dz / flat * speed
                        );
                        this.hasImpulse = true;
                        this.leaping = true;
                        this.airTicks = 0;
                        this.leftGround = false;
                        this.crashed = false;
                        this.launchSpeed = speed;
                        if (sliding) {
                            this.счёт.сходов++;
                        } else {
                            this.счёт.прыжков++;
                        }

                        this.braking = this.mustBrake(ux, uz);
                        this.leapX = flat < 1.0E-4 ? 0.0 : dx / flat;
                        this.leapZ = flat < 1.0E-4 ? 0.0 : dz / flat;
                        this.trace("ОТРЫВ", flat);
                        McFriend.LOGGER
                            .info(
                                "Ходок: ОТРЫВ {} -> {} | мимо середины {} | вбок {} | лететь {} | скорость {} | полёт {} тиков (было бы 11,0) | тормоз={}",
                                move.from().toShortString(),
                                move.to().toShortString(),
                                String.format("%+.3f", along),
                                String.format("%+.3f", side),
                                String.format("%.2f", flat),
                                String.format("%.3f", speed),
                                String.format("%.1f", air),
                                this.braking
                            );
                    }
                }
            }
        } else {
            this.airTicks++;
            this.trace("полёт", flat);
            if (!this.onGround()) {
                this.leftGround = true;
            }

            if ((this.onGround() || this.isInWater()) && this.airTicks > 2 && this.leftGround) {
                this.leaping = false;
                this.crashed = false;
                if (flat < 0.75) {
                    this.step++;
                    this.stuck = 0;
                    if (this.step >= this.route.size()) {
                        this.arrived();
                    }
                } else {
                    this.счёт.промахов++;
                    McFriend.LOGGER.info(this.ярлык() + "Ходок: промахнулся мимо {}, не долетел {} бл", move.to().toShortString(), String.format("%.1f", flat));
                    this.missed = move;
                    this.blame(move, "промахнулся мимо посадки");
                    if (!this.rejoin()) {
                        this.carryOn("промахнулся мимо посадки");
                    }
                }
            } else if (this.airTicks > 40) {
                this.счёт.завис++;
                this.leaping = false;
                McFriend.LOGGER.info(this.ярлык() + "Ходок: завис в воздухе, пересчитываю");
                this.carryOn("завис в воздухе");
            } else if (this.horizontalCollision && !this.crashed) {
                this.crashed = true;
                this.crash(move);
            } else if (!this.crashed) {
                double ahead = dx * this.leapX + dz * this.leapZ;
                if (ahead > 1.0E-4) {
                    double speed = this.braking ? Math.min(this.launchSpeed, ahead / 2.0) : this.launchSpeed;
                    Vec3 velocity = this.getDeltaMovement();
                    this.setDeltaMovement(this.leapX * speed, velocity.y, this.leapZ * speed);
                }
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide) {
            McFriend.LOGGER
                .info(
                    this.ярлык() + "Ходок: УРОН {} от «{}» | здоровье {} -> {} | стоял {} | ход {} из {} | в прыжке={}",
                    String.format("%.1f", amount),
                    source.getMsgId(),
                    String.format("%.1f", this.getHealth()),
                    String.format("%.1f", Math.max(0.0F, this.getHealth() - amount)),
                    this.blockPosition().toShortString(),
                    this.step,
                    this.route.size(),
                    this.leaping
                );
        }

        return super.hurt(source, amount);
    }

    protected boolean hasWaterDoor() {
        return false;
    }

    private boolean отдышаться() {
        Level level = this.level();
        if (this.пузырь != null) {
            boolean цела = level.getBlockState(this.пузырь).getBlock() instanceof DoorBlock;
            if (цела && this.getAirSupply() < this.getMaxAirSupply()) {
                if (this.isEyeInFluid(FluidTags.WATER)) {
                    if (++this.пузырьМокро > 20) {
                        McFriend.LOGGER
                            .info(
                                this.ярлык() + "Ходок: в пузыре {} голова в воде (воздуха {}) — пузырь не вышел, решаю заново",
                                this.пузырь.toShortString(),
                                this.getAirSupply()
                            );
                        this.пузырь = null;
                        this.пузырьМокро = 0;
                        return false;
                    }
                } else {
                    this.пузырьМокро = 0;
                }

                this.держаться();
                return true;
            } else {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: {} в {} — иду дальше", цела ? "отдышался" : "пузыря нет", this.пузырь.toShortString());
                this.пузырь = null;
                this.пузырьМокро = 0;
                this.carryOn("отдышался");
                return false;
            }
        } else {
            if (!this.hasWaterDoor()) {
                return false;
            }

            if (this.доПолного) {
                if (this.getAirSupply() >= this.getMaxAirSupply() || this.onGround() && !this.isInWater()) {
                    this.доПолного = false;
                    McFriend.LOGGER.info(this.ярлык() + "Ходок: отдышался наверху ({} из {}) — снова в путь", this.getAirSupply(), this.getMaxAirSupply());
                    if (this.goal != null) {
                        this.carryOn("отдышался наверху");
                    }

                    return false;
                }

                if (!this.упёрсяВверх()) {
                    this.наверх();
                    return true;
                }
            }

            if (!this.isEyeInFluid(FluidTags.WATER)) {
                this.ныряю = false;
                return false;
            }

            int воздух = this.getAirSupply();
            BlockPos at = this.blockPosition();
            int дно = this.доДна(at);
            boolean мало = воздух < this.getMaxAirSupply() / 3;
            if (!this.ныряю) {
                int ходов = this.ходовДоПередышки();
                int поПути = ходов < 0 ? 1000000 : ходов * 10 + 30;
                if (дно == 0) {
                    boolean впереди = this.step < this.route.size();
                    if (!мало && (!впереди || поПути <= воздух || воздух >= this.getMaxAirSupply() - 20)) {
                        return false;
                    }

                    return this.пузырьТут(at, воздух);
                }

                if (поПути <= воздух) {
                    return false;
                }
            }

            int поверхность = level.getGameTime() < this.вверхЗакрыто ? -1 : this.доПоверхности(at);
            int вниз = дно < 0 ? 1000000 : this.воздухаНа(дно, 0.19);
            int вверх = поверхность < 0 ? 1000000 : this.воздухаНа(поверхность, 0.15);
            boolean можноВниз = вниз < 1000000 && вниз <= воздух + (this.ныряю ? 30 : 0);
            boolean можноВверх = вверх <= воздух;
            boolean кДну = this.маршрутГлубже(at) ? можноВниз || !можноВверх && вниз < 1000000 && вниз <= вверх : вниз < вверх && (можноВниз || !можноВверх);
            int надо = кДну ? вниз : вверх;
            boolean пора = this.ныряю || мало || надо < 1000000 && воздух <= надо + 20;
            if (!пора) {
                return false;
            }

            if (дно == 0) {
                return this.пузырьТут(at, воздух);
            }

            if (кДну) {
                if (!this.ныряю) {
                    McFriend.LOGGER
                        .info(
                            this.ярлык() + "Ходок: воздуха {} из {}, до дна {} бл — {}, иду ко дну за пузырём",
                            воздух,
                            this.getMaxAirSupply(),
                            дно,
                            можноВниз ? "успею" : "не успеть никуда, ко дну ближе"
                        );
                    this.ныряю = true;
                }

                this.кСередине();
                Vec3 v = this.getDeltaMovement();
                this.setDeltaMovement(v.x, Math.min(v.y, 0.0), v.z);
                this.goDownInWater();
                return true;
            } else {
                McFriend.LOGGER
                    .info(
                        this.ярлык() + "Ходок: воздуха {} из {}, до дна {}, до поверхности {} — {}, наверх и дышать до полного",
                        воздух,
                        this.getMaxAirSupply(),
                        дно < 0 ? "не найти" : дно + " бл",
                        поверхность < 0 ? "не выплыть" : поверхность + " бл",
                        можноВверх ? "ко дну не успею" : "не успеть никуда, наверх ближе"
                    );
                this.ныряю = false;
                this.доПолного = true;
                this.всплылY = this.getY();
                this.всплылТиков = 0;
                this.наверх();
                return true;
            }
        }
    }

    private int воздухаНа(int блоков, double заТик) {
        return (int)Math.ceil(блоков / заТик) + 30;
    }

    private int ходовДоПередышки() {
        int last = Math.min(this.route.size(), this.step + 40);

        for (int i = this.step; i < last; i++) {
            if (this.передышка(this.route.move(i))) {
                return i - this.step + 1;
            }
        }

        return -1;
    }

    private boolean маршрутГлубже(BlockPos at) {
        if (!this.route.isEmpty() && this.step < this.route.size()) {
            int last = Math.min(this.route.size(), this.step + 40);

            for (int i = this.step; i < last; i++) {
                Move move = this.route.move(i);
                if (move.to().getY() < at.getY()) {
                    return true;
                }

                if (this.передышка(move)) {
                    return false;
                }
            }

            return false;
        } else {
            return this.goal != null && this.goal.getY() < at.getY();
        }
    }

    private boolean передышка(Move move) {
        Level level = this.level();
        BlockPos head = move.to().above();

        boolean работа = switch (move.kind()) {
            case DIG, BRIDGE, PILLAR, DRY_SHAFT, DOOR -> true;
            default -> false;
        };
        return работа
            || this.дверьСтанет(move.to())
            || level.getFluidState(head).isEmpty() && level.getBlockState(head).getCollisionShape(level, head).isEmpty();
    }

    private boolean пузырьТут(BlockPos at, int воздух) {
        if (this.getEyeY() > at.getY() + 1.9) {
            this.кСередине();
            Vec3 v = this.getDeltaMovement();
            this.setDeltaMovement(v.x, Math.min(v.y, 0.0), v.z);
            this.goDownInWater();
            return true;
        } else if (this.дверь(at)) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: воздуха {} из {} — дверь-пузырь в {}", воздух, this.getMaxAirSupply(), at.toShortString());
            this.ныряю = false;
            this.пузырь = at;
            this.держаться();
            return true;
        } else {
            this.кСередине();
            return true;
        }
    }

    private boolean упёрсяВверх() {
        if (!this.isEyeInFluid(FluidTags.WATER) || this.getY() > this.всплылY + 0.3) {
            this.всплылY = this.getY();
            this.всплылТиков = 0;
            return false;
        }

        if (++this.всплылТиков <= 20) {
            return false;
        }

        McFriend.LOGGER
            .info(
                this.ярлык() + "Ходок: всплываю, а выше не поднимаюсь ({}, воздуха {}) — наверх тут не выплыть, ищу дно",
                this.blockPosition().toShortString(),
                this.getAirSupply()
            );
        this.вверхЗакрыто = this.level().getGameTime() + 200L;
        this.доПолного = false;
        this.всплылТиков = 0;
        return true;
    }

    private int доДна(BlockPos at) {
        Level level = this.level();

        for (int d = 0; d <= 64; d++) {
            BlockPos cell = at.below(d);
            if (this.дверьСтанет(cell)) {
                return d;
            }

            if (level.getFluidState(cell).isEmpty() && !level.getBlockState(cell).canBeReplaced()) {
                return -1;
            }
        }

        return -1;
    }

    private int доПоверхности(BlockPos at) {
        Level level = this.level();

        for (int n = 0; n < 64; n++) {
            BlockPos cell = at.above(1 + n);
            if (level.getFluidState(cell).isEmpty()) {
                return level.getBlockState(cell).getCollisionShape(level, cell).isEmpty() ? n : -1;
            }
        }

        return -1;
    }

    private void кСередине() {
        BlockPos at = this.blockPosition();
        this.getNavigation().stop();
        this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 1.0);
        Vec3 v = this.getDeltaMovement();
        this.setDeltaMovement(Mth.clamp((at.getX() + 0.5 - this.getX()) * 0.5, -0.1, 0.1), v.y, Mth.clamp((at.getZ() + 0.5 - this.getZ()) * 0.5, -0.1, 0.1));
    }

    private void наверх() {
        this.кСередине();
        this.getJumpControl().jump();
    }

    private void наПлаву() {
        if (this.isInWater() && this.getFluidHeight(FluidTags.WATER) > this.getFluidJumpThreshold()) {
            this.getJumpControl().jump();
        }
    }

    private void держаться() {
        this.getNavigation().stop();
        this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 1.0);
        Vec3 v = this.getDeltaMovement();
        this.setDeltaMovement(0.0, Math.min(v.y, 0.0), 0.0);
    }

    private boolean дверьСтанет(BlockPos at) {
        Level level = this.level();
        BlockPos below = at.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
            && (level.getBlockState(at).canBeReplaced() || !level.getFluidState(at).isEmpty())
            && (level.getBlockState(at.above()).canBeReplaced() || !level.getFluidState(at.above()).isEmpty());
    }

    private boolean дверь(BlockPos at) {
        Level level = this.level();
        List<AABB> выход = this.выходИзКлетки(at);

        for (int строго = 1; строго >= 0; строго--) {
            for (Direction side : Plane.HORIZONTAL) {
                BlockState низ = Blocks.OAK_DOOR
                    .defaultBlockState()
                    .setValue(DoorBlock.FACING, side)
                    .setValue(DoorBlock.OPEN, true)
                    .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
                if (!this.створкаЗадевает(низ, at, List.of(this.getBoundingBox().deflate(0.01))) && (строго != 1 || !this.створкаЗадевает(низ, at, выход))) {
                    level.setBlock(at, низ, 3);
                    level.setBlock(at.above(), низ.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
                    this.своиДвери.addLast(at.immutable());

                    while (this.своиДвери.size() > 16) {
                        this.своиДвери.removeFirst();
                    }

                    this.swing(InteractionHand.MAIN_HAND);
                    level.playSound((Player)null, at, низ.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
                    return true;
                }
            }
        }

        return false;
    }

    private List<AABB> выходИзКлетки(BlockPos at) {
        int dx = 0;
        int dz = 0;

        for (int i = this.step; i < Math.min(this.route.size(), this.step + 4) && dx == 0 && dz == 0; i++) {
            BlockPos to = this.route.move(i).to();
            dx = Integer.signum(to.getX() - at.getX());
            dz = Integer.signum(to.getZ() - at.getZ());
        }

        if (dx == 0 && dz == 0 && this.goal != null) {
            dx = Integer.signum(this.goal.getX() - at.getX());
            dz = Integer.signum(this.goal.getZ() - at.getZ());
        }

        return this.полосыВыхода(at, dx, dz);
    }

    private List<AABB> полосыВыхода(BlockPos at, int dx, int dz) {
        List<AABB> зоны = new ArrayList<>();
        double x = at.getX();
        double y = at.getY();
        double z = at.getZ();
        double пол = this.getBbWidth() / 2.0;
        if (dx != 0) {
            зоны.add(new AABB(dx < 0 ? x : x + 1.0 - пол, y, z + 0.5 - пол, dx < 0 ? x + пол : x + 1.0, y + 2.0, z + 0.5 + пол));
        }

        if (dz != 0) {
            зоны.add(new AABB(x + 0.5 - пол, y, dz < 0 ? z : z + 1.0 - пол, x + 0.5 + пол, y + 2.0, dz < 0 ? z + пол : z + 1.0));
        }

        return зоны;
    }

    private boolean створкаЗадевает(BlockState низ, BlockPos at, List<AABB> коробки) {
        for (AABB створка : низ.getCollisionShape(this.level(), at).move(at.getX(), at.getY(), at.getZ()).toAabbs()) {
            AABB верх = створка.move(0.0, 1.0, 0.0);

            for (AABB к : коробки) {
                if (створка.intersects(к) || верх.intersects(к)) {
                    return true;
                }
            }
        }

        return false;
    }

    private void створкуСДороги(Move move) {
        Level level = this.level();
        BlockPos at = this.blockPosition();
        BlockState тут = level.getBlockState(at);
        if (тут.is(Blocks.OAK_DOOR)) {
            BlockPos низГде = тут.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? at.below() : at;
            BlockState низ = level.getBlockState(низГде);
            if (низ.is(Blocks.OAK_DOOR) && this.своиДвери.contains(низГде)) {
                int dx = Integer.signum(move.to().getX() - at.getX());
                int dz = Integer.signum(move.to().getZ() - at.getZ());
                if (dx != 0 || dz != 0) {
                    List<AABB> выход = this.полосыВыхода(низГде, dx, dz);
                    if (this.створкаЗадевает(низ, низГде, выход)) {
                        List<AABB> тело = List.of(this.getBoundingBox().deflate(0.01));

                        for (Direction side : Plane.HORIZONTAL) {
                            BlockState другой = низ.setValue(DoorBlock.FACING, side);
                            if (!this.створкаЗадевает(другой, низГде, выход) && !this.створкаЗадевает(другой, низГде, тело)) {
                                level.setBlock(низГде, другой, 3);
                                level.setBlock(низГде.above(), другой.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
                                McFriend.LOGGER
                                    .info(
                                        this.ярлык() + "Ходок: створка двери в {} на дороге ({} {}) — повернул дверь",
                                        низГде.toShortString(),
                                        move.kind(),
                                        move.to().toShortString()
                                    );
                                return;
                            }
                        }
                    }
                }
            }
        }
    }

    private boolean dryShaft(Move move) {
        BlockPos at = move.from();
        Level level = this.level();
        if (!at.equals(this.шахтаГде)) {
            this.шахтаГде = at;
            this.шахтаШаг = 0;
            this.шахтаПауза = 0;
        }

        if (this.шахтаШаг == 0) {
            if (level.getBlockState(at).isAir() && level.getBlockState(at.above()).isAir()) {
                this.шахтаШаг = 3;
                return false;
            } else {
                Vec3 середина = Vec3.atBottomCenterOf(at);
                if (!this.дверьСтанет(at)) {
                    McFriend.LOGGER.info(this.ярлык() + "Ходок: сухая шахта в {} — двери не на что встать, пересчитываю", at.toShortString());
                    this.carryOn("сухая шахта: двери не на что встать");
                    return true;
                } else if (!this.дверь(at)) {
                    this.getMoveControl().setWantedPosition(середина.x, this.getY(), середина.z, 0.5);
                    return true;
                } else {
                    McFriend.LOGGER.info(this.ярлык() + "Ходок: сухая шахта в {} — дверь-пузырь, обкладываю землёй", at.toShortString());
                    this.шахтаШаг = 1;
                    this.шахтаПауза = 0;
                    this.держаться();
                    return true;
                }
            }
        } else if (this.шахтаШаг == 1) {
            this.держаться();
            if (++this.шахтаПауза < Settings.get().layPause()) {
                return true;
            }

            this.шахтаПауза = 0;
            List<BlockPos> стенки = Moves.shaftWalls(level, at);
            if (!стенки.isEmpty()) {
                BlockPos стенка = стенки.get(0);
                BlockState земля = Blocks.DIRT.defaultBlockState();
                level.setBlock(стенка, земля, 3);
                this.swing(InteractionHand.MAIN_HAND);
                level.playSound((Player)null, стенка, земля.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
                if (!this.глядетьГлазами(Vec3.atCenterOf(стенка), true)) {
                    this.getLookControl().setLookAt(Vec3.atCenterOf(стенка));
                }

                return true;
            } else {
                level.removeBlock(at, false);
                if (level.getBlockState(at.above()).getBlock() instanceof DoorBlock) {
                    level.removeBlock(at.above(), false);
                }

                this.шахтаШаг = 2;
                return true;
            }
        } else {
            if (this.шахтаШаг == 2) {
                if (!level.getFluidState(at).isEmpty() || !level.getFluidState(at.above()).isEmpty()) {
                    McFriend.LOGGER.info(this.ярлык() + "Ходок: сухая шахта в {} — натекло, ещё раз", at.toShortString());
                    this.шахтаШаг = 0;
                    return true;
                }

                McFriend.LOGGER.info(this.ярлык() + "Ходок: сухая шахта в {} — сухо, копаю дно", at.toShortString());
                this.шахтаШаг = 3;
            }

            return false;
        }
    }

    private void report() {
        if (++this.sinceReport >= 10 && this.level() instanceof ServerLevel server) {
            this.sinceReport = 0;
            RouteReport var5 = new RouteReport(
                this.getId(), this.route.positions(), kinds(this.route), this.step, this.goal, 0, this.searchMillis, this.searchCells
            );

            for (ServerPlayer player : server.players()) {
                if (player.distanceToSqr(this) < 4096.0) {
                    ServerPlayNetworking.send(player, var5);
                }
            }
        }
    }

    private static List<Integer> kinds(Route route) {
        List<Integer> out = new ArrayList<>(route.size());

        for (Move move : route.moves()) {
            out.add(move.kind().ordinal());
        }

        return out;
    }

    public enum Mode {
        FULL("полный"),
        DIRECTION("по направлению");

        private final String name;

        Mode(String name) {
            this.name = name;
        }

        public String label() {
            return this.name;
        }
    }

    private record Tally(int times, long until) {
    }

    public static final class Счёт {
        public int прыжков;
        public int сходов;
        public int промахов;
        public int врезался;
        public int завис;
        public final Map<String, Integer> пересчётов = new TreeMap<>();
    }
}
