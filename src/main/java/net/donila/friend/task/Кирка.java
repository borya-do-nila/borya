package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.Placed;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Terrain;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class Кирка {
    public static final long ВМЕСТЕ_НАДО = 12000L;
    public static final long ВМЕСТЕ_САМ = 36000L;
    public static final double ВМЕСТЕ_БЛИЖЕ = 20.0;
    public static final int РУД_НАДО = 2;
    static final long ПОМНИТ_ПОКАЗ = 24000L;
    static final int ПОКАЗАННЫХ = 32;
    static final String ЖЕЛЕЗНАЯ = "к3";
    private final List<Кирка.Показанная> показал = new ArrayList<>();
    boolean окноЖдёт;
    private final Map<Item, Integer> своя = new LinkedHashMap<>();
    BlockPos самОт;
    static final double ПОВОДОК = 16.0;
    static final int ЖИЛА_ТИКОВ = 600;
    static final double ОТ_ТЕБЯ = 24.0;
    static final long ТЫ_ВСКРЫЛ_ЖДЁТ = 100L;
    static final long БРОСИЛ_НЕ_ТРОГАЕТ = 3600L;
    static final long НЕ_ДОСТАТЬ = 1200L;
    static final int ЛАВА_ВОКРУГ = 2;
    static final int ЛАВА_ПОД = 4;
    long грустьДо = -1L;
    Кирка.Жила жила;
    final Set<BlockPos> полВыбит = new LinkedHashSet<>();
    final Set<BlockPos> местаУЛавы = new HashSet<>();
    boolean трещалаСказал;
    private final Map<BlockPos, Long> неТрогать = new HashMap<>();
    final Set<BlockPos> мои = new HashSet<>();
    final Set<Long> плохиеМеста = new HashSet<>();
    private final List<Кирка.ТыСломал> тыСломал = new ArrayList<>();
    private int искалВ = -1073741824;
    private BlockPos нашёл;
    public static boolean навыкНаСтенде;
    private static final boolean СТЕНД = System.getProperty("fabric-api.gametest") != null;
    boolean другойКиркой;
    private static final double[] ТОЧКИ_ГРАНИ = new double[]{0.0, -0.35, 0.35};
    static final double БЛИЗКО = 2.5;
    static final double РУКА_СТРОЯ = 3.7;
    private String самЛог;
    private int самЛогВ = -1073741824;
    private final Map<BlockPos, int[]> запретОт = new HashMap<>();
    private final Map<BlockPos, Integer> отложены = new HashMap<>();
    Item показано;
    private boolean послеЗагрузки = true;
    long рудуТебеВ = -1L;
    UUID рудуТебеКому;
    static final long ПРОСИТ_ЧЕРЕЗ = 1200L;
    long сломаласьВ = -1L;
    boolean просилЗаСпуск;
    private boolean былаХозяйкина;
    static final int КРОВАТЬ_РЯДОМ = 8;
    static final long КРОВАТЬ_СВЕЖАЯ = 2400L;
    static final double ТЫ_ТУТ = 8.0;
    BlockPos кроватьПослеСна;
    boolean тыБылТут;
    long проснулсяВ = -1L;
    boolean несётКровать;
    public BlockPos поблагодарилЗа;
    private boolean сказалНетВторой;

    static Player ты(ServerLevel мир, BoryaEntity who, double ближе) {
        return мир.getNearestPlayer(who.getX(), who.getY(), who.getZ(), ближе, кто -> EntitySelector.NO_SPECTATORS.test(кто) && кто.isAlive());
    }

    static boolean вместе(ServerLevel мир, BoryaEntity who, Player ты) {
        return ты != null && who.distanceTo(ты) <= 20.0 && Where.вШахте(мир, who.blockPosition()) && Where.вШахте(мир, ты.blockPosition());
    }

    public static boolean умеет() {
        return MineProgress.взят("к1");
    }

    public static boolean пораУчиться() {
        if (!умеет() && OpenSkills.шахта()) {
            long вместе = MineProgress.вместеВШахте();
            return вместе >= 36000L || вместе >= 12000L && MineProgress.рудыУчёбы().size() >= 2;
        } else {
            return false;
        }
    }

    public void tick(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир && who.tickCount % 20 == 0) {
            if (OpenSkills.шахта() && !умеет()) {
                Player ты = ты(мир, who, 20.0);
                if (вместе(мир, who, ты)) {
                    boolean было = пораУчиться();
                    long стало = MineProgress.плюсВместе(20L);
                    if (стало % 1200L < 20L) {
                        McFriend.LOGGER
                            .info(
                                "Боря: учёба кирке — вместе в шахте {} мин, руд {} {}",
                                стало / 1200L,
                                MineProgress.рудыУчёбы().size(),
                                MineProgress.рудыУчёбы()
                            );
                    }

                    if (!было && пораУчиться()) {
                        McFriend.LOGGER.info("Боря: учёба кирке — пора: вместе {} мин, руды {}", стало / 1200L, MineProgress.рудыУчёбы());
                    }
                }
            }

            this.показал.removeIf(п -> мир.getGameTime() - п.когда() > 24000L);
            if (!this.мои.isEmpty() && !who.шахта().заперта()) {
                this.мои.clear();
            }

            this.проситьКирку(мир, who);
            this.нетВторой(мир, who);
            if (this.послеЗагрузки) {
                this.послеЗагрузки = false;
                if (показная(who.getOffhandItem()) && !(who.tasks().current() instanceof Добывает)) {
                    this.показано = who.getOffhandItem().getItem();
                    убратьПоказ(who);
                }
            }

            if (this.окноЖдёт && ПодЗемлёй.свободен(who) && !who.bubble().говорит()) {
                Player ты = ты(мир, who, 64.0);
                if (ты != null) {
                    this.окноЖдёт = false;
                    УчитсяКопать.послатьОкно(ты);
                }
            }
        }
    }

    public void показал(BoryaEntity who, BlockPos где, ПодЗемлёй.Руда какая) {
        if (где != null && какая != null && !умеет()) {
            this.показал.add(new Кирка.Показанная(где.immutable(), какая, who.level().getGameTime()));

            while (this.показал.size() > 32) {
                this.показал.remove(0);
            }
        }
    }

    public static void подключить() {
        PlayerBlockBreakEvents.AFTER.register((мир, ты, где, что, блок) -> {
            if (мир instanceof ServerLevel сервер && !ты.isSpectator()) {
                boolean руда = рудаЛюбая(что);

                for (BoryaEntity боря : сервер.getEntitiesOfClass(BoryaEntity.class, ты.getBoundingBox().inflate(24.0))) {
                    боря.кирка().тыСломалБлок(сервер, где);
                    if (руда) {
                        боря.кирка().тыДобыл(сервер, боря, ты, где, что);
                    }
                }
            }
        });
    }

    static boolean рудаЛюбая(BlockState s) {
        return s.is(BlockTags.COAL_ORES)
            || s.is(BlockTags.IRON_ORES)
            || s.is(BlockTags.COPPER_ORES)
            || s.is(BlockTags.GOLD_ORES)
            || s.is(BlockTags.REDSTONE_ORES)
            || s.is(BlockTags.LAPIS_ORES)
            || s.is(BlockTags.DIAMOND_ORES)
            || s.is(BlockTags.EMERALD_ORES);
    }

    void тыДобыл(ServerLevel мир, BoryaEntity who, Player ты, BlockPos где, BlockState что) {
        if (OpenSkills.шахта() && вместе(мир, who, ты)) {
            if (!MineProgress.взят("к3")) {
                int уровень = MineProgress.добавитьОпыт(1);
                McFriend.LOGGER
                    .info(
                        "Боря: шахта — ты добыл руду при мне, +1 опыта ({} из {}{})",
                        MineProgress.опыт(),
                        MineProgress.нужноОпыта(),
                        уровень > 0 ? ", уровень " + уровень : ""
                    );
            }

            ПодЗемлёй.Руда какая = ПодЗемлёй.руда(что);
            if (какая != null && !умеет()) {
                for (Кирка.Показанная п : this.показал) {
                    if (п.какая() == какая && близко(п.где(), где)) {
                        if (MineProgress.плюсРуда(какая.метка)) {
                            McFriend.LOGGER
                                .info(
                                    "Боря: учёба кирке — ты добыл руду, что я показал: {} (всего {} {})",
                                    какая.метка,
                                    MineProgress.рудыУчёбы().size(),
                                    MineProgress.рудыУчёбы()
                                );
                        }

                        return;
                    }
                }
            }
        }
    }

    private static boolean близко(BlockPos показанный, BlockPos где) {
        return показанный.distSqr(где) <= 64.0;
    }

    public void добыл(Item что, int сколько) {
        if (сколько > 0) {
            this.своя.merge(что, сколько, Integer::sum);
        }
    }

    public int своя(BoryaEntity who, Item что) {
        Integer n = this.своя.get(что);
        return n == null ? 0 : Math.min(n, сколькоУНего(who, что));
    }

    public Map<Item, Integer> своя(BoryaEntity who) {
        Map<Item, Integer> есть = new LinkedHashMap<>();

        for (Item что : this.своя.keySet()) {
            int n = this.своя(who, что);
            if (n > 0) {
                есть.put(что, n);
            }
        }

        return есть;
    }

    public void отдал(Item что, int сколько) {
        Integer n = this.своя.get(что);
        if (n != null) {
            if (n - сколько <= 0) {
                this.своя.remove(что);
            } else {
                this.своя.put(что, n - сколько);
            }
        }
    }

    static int сколькоУНего(BoryaEntity who, Item что) {
        int n = 0;
        if (who.getMainHandItem().is(что)) {
            n += who.getMainHandItem().getCount();
        }

        for (int i = 0; i < who.bag().getContainerSize(); i++) {
            if (who.bag().getItem(i).is(что)) {
                n += who.bag().getItem(i).getCount();
            }
        }

        return n;
    }

    boolean сам() {
        return this.самОт != null;
    }

    boolean мояЖила(BlockPos где) {
        return this.мои.stream().anyMatch(м -> м.distSqr(где) <= 9.0);
    }

    public static int ступеньКирки() {
        if (!какВИгре()) {
            return 5;
        } else if (MineProgress.взят("к5")) {
            return 5;
        } else if (MineProgress.взят("к4")) {
            return 4;
        } else if (MineProgress.взят("к3")) {
            return 3;
        } else if (MineProgress.взят("к2")) {
            return 2;
        } else {
            return умеет() ? 1 : 0;
        }
    }

    public static boolean какВИгре() {
        return !СТЕНД || навыкНаСтенде;
    }

    public static boolean хозяйкинаВДеле(BoryaEntity who) {
        return какВИгре() && умеет() && естьХозяйкина(who) && !who.кирка().другойКиркой;
    }

    static boolean хозяйкинаНеБерёт(BoryaEntity who, BlockState s) {
        return какВИгре() && умеет() && естьХозяйкина(who) && !КиркаХозяйки.новая().isCorrectToolForDrops(s);
    }

    static ItemStack эталон() {
        if (MineProgress.взят("к5")) {
            return new ItemStack(Items.NETHERITE_PICKAXE);
        } else if (MineProgress.взят("к4")) {
            return new ItemStack(Items.DIAMOND_PICKAXE);
        } else if (MineProgress.взят("к3")) {
            return new ItemStack(Items.IRON_PICKAXE);
        } else if (MineProgress.взят("к2")) {
            return new ItemStack(Items.STONE_PICKAXE);
        } else {
            return умеет() ? new ItemStack(Items.WOODEN_PICKAXE) : ItemStack.EMPTY;
        }
    }

    static boolean поНавыку(BlockState s) {
        ItemStack э = эталон();
        return !э.isEmpty() && ПодЗемлёй.руда(s) != null && э.isCorrectToolForDrops(s);
    }

    static boolean естьЧем(BoryaEntity who, BlockState s) {
        if (годна(who.getMainHandItem(), s)) {
            return true;
        }

        for (int i = 0; i < who.bag().getContainerSize(); i++) {
            if (годна(who.bag().getItem(i), s)) {
                return true;
            }
        }

        return false;
    }

    private static boolean годна(ItemStack к, BlockState s) {
        return к.getItem() instanceof PickaxeItem && !КиркаХозяйки.спрятана(к) && МешокБори.поСилам(к) && к.isCorrectToolForDrops(s);
    }

    static String какаяНужна(BlockState s) {
        if (new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(s)) {
            return "деревянная кирка";
        } else if (new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(s)) {
            return "каменная кирка";
        } else {
            return new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(s) ? "железная кирка" : "алмазная кирка";
        }
    }

    static String какойУмеет() {
        if (MineProgress.взят("к5")) {
            return "незеритовая кирка";
        } else if (MineProgress.взят("к4")) {
            return "алмазная кирка";
        } else if (MineProgress.взят("к3")) {
            return "железная кирка";
        } else {
            return MineProgress.взят("к2") ? "каменная кирка" : "деревянная кирка";
        }
    }

    static boolean былаБы(BoryaEntity who, BlockState s) {
        return умеет() && поНавыку(s) && !естьЧем(who, s);
    }

    static Кирка.Решение вместоПоказа(ServerLevel мир, BoryaEntity who, Player ты, BlockPos б) {
        BlockState s = мир.getBlockState(б);
        return поНавыку(s) && естьЧем(who, s) && !Tiredness.устал(who) && ты != null && !(Vec3.atCenterOf(б).distanceTo(ты.position()) > 24.0)
            ? решитьЖилу(мир, who, б)
            : null;
    }

    static Кирка.Решение решитьЖилу(ServerLevel мир, BoryaEntity who, BlockPos б) {
        ПодЗемлёй.Руда какая = ПодЗемлёй.руда(мир.getBlockState(б));
        if (какая == null) {
            return Кирка.Решение.МОЛЧА;
        }

        Set<BlockPos> жила = ПодЗемлёй.жила(мир, б, какая);
        Boolean лава = null;

        for (BlockPos к : жила) {
            Boolean л = лаваУ(мир, who, к);
            if (л != null) {
                лава = л || лава != null && лава;
                if (лава) {
                    break;
                }
            }
        }

        if (лава != null) {
            return лава ? Кирка.Решение.ЛАВА_У : Кирка.Решение.ЛАВА_ЗА;
        }

        for (BlockPos к : жила) {
            if (водаУ(мир, к)) {
                return Кирка.Решение.МОЛЧА;
            }
        }

        return Кирка.Решение.ДОБУДЕТ;
    }

    static Boolean лаваУ(ServerLevel мир, BoryaEntity who, BlockPos руда) {
        Boolean видна = null;
        Vec3 глаза = who.getEyePosition();
        int лучей = 0;

        for (BlockPos к : опасныеКлетки(мир, руда)) {
            if (лава(мир, к)) {
                if (видна == null) {
                    видна = false;
                }

                if (!видна && лучей++ < 24) {
                    double верх = мир.getFluidState(к).getHeight(мир, к);
                    видна = виднаТочка(мир, who, глаза, new Vec3(к.getX() + 0.5, к.getY() + Math.max(0.05, верх - 0.05), к.getZ() + 0.5))
                        || виднаТочка(мир, who, глаза, Vec3.atCenterOf(к));
                }
            }
        }

        return видна;
    }

    static List<BlockPos> опасныеКлетки(ServerLevel мир, BlockPos руда) {
        List<BlockPos> клетки = new ArrayList<>();

        for (Direction d : Direction.values()) {
            клетки.add(руда.relative(d));
        }

        клетки.add(руда.below(2));
        return клетки;
    }

    static boolean лава(ServerLevel мир, BlockPos к) {
        return мир.getFluidState(к).is(FluidTags.LAVA);
    }

    static boolean лаваПод(ServerLevel мир, BlockPos руда) {
        return лава(мир, руда.below()) || лава(мир, руда.below(2));
    }

    static boolean жилаНадЛавой(ServerLevel мир, BlockPos б) {
        ПодЗемлёй.Руда какая = ПодЗемлёй.руда(мир.getBlockState(б));
        if (какая == null) {
            return false;
        }

        for (BlockPos к : ПодЗемлёй.жила(мир, б, какая)) {
            if (лаваПод(мир, к)) {
                return true;
            }
        }

        return false;
    }

    private static boolean виднаТочка(ServerLevel мир, BoryaEntity who, Vec3 глаза, Vec3 точка) {
        BlockHitResult луч = мир.clip(new ClipContext(глаза, точка, Block.COLLIDER, Fluid.ANY, who));
        return луч.getType() != Type.MISS && мир.getFluidState(луч.getBlockPos()).is(FluidTags.LAVA);
    }

    static boolean водаУ(ServerLevel мир, BlockPos руда) {
        for (Direction d : Direction.values()) {
            if (мир.getFluidState(руда.relative(d)).is(FluidTags.WATER)) {
                return true;
            }
        }

        return false;
    }

    static boolean сыплетсяСверху(ServerLevel мир, BlockPos руда) {
        return мир.getBlockState(руда.above()).getBlock() instanceof FallingBlock;
    }

    static boolean рудаЛи(ServerLevel мир, BlockPos б, ПодЗемлёй.Руда какая) {
        return ПодЗемлёй.руда(мир.getBlockState(б)) == какая;
    }

    static boolean открыт(ServerLevel мир, BlockPos б) {
        for (Direction d : Direction.values()) {
            BlockPos перед = б.relative(d);
            if (мир.getBlockState(перед).getCollisionShape(мир, перед).isEmpty() && мир.getFluidState(перед).isEmpty()) {
                return true;
            }
        }

        return false;
    }

    static boolean можноПодСобой(ServerLevel мир, BlockPos руда) {
        BlockPos под = руда.below();
        return net.minecraft.world.level.block.Block.isShapeFullBlock(мир.getBlockState(под).getCollisionShape(мир, под))
            && мир.getFluidState(под).isEmpty()
            && !лаваПод(мир, руда);
    }

    static boolean подТобой(Player ты, BlockPos б) {
        if (ты == null) {
            return false;
        }

        AABB тело = ты.getBoundingBox();
        AABB под = new AABB(тело.minX, тело.minY - 0.6, тело.minZ, тело.maxX, тело.minY, тело.maxZ);
        return под.intersects(new AABB(б));
    }

    static boolean дотянется(ServerLevel мир, BoryaEntity who, Vec3 глаза, BlockPos б) {
        return дотянется(мир, who, глаза, б, 4.5);
    }

    static boolean дотянется(ServerLevel мир, BoryaEntity who, Vec3 глаза, BlockPos б, double рука) {
        if (new AABB(б).distanceToSqr(глаза) > рука * рука) {
            return false;
        }

        for (Direction d : Direction.values()) {
            BlockPos перед = б.relative(d);
            if (мир.getBlockState(перед).getCollisionShape(мир, перед).isEmpty()) {
                Vec3 нормаль = new Vec3(d.getStepX(), d.getStepY(), d.getStepZ());
                Vec3 у = d.getAxis() == Axis.Y ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
                Vec3 в = d.getAxis() == Axis.Z ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 0.0, 1.0);

                for (double а : ТОЧКИ_ГРАНИ) {
                    for (double бб : ТОЧКИ_ГРАНИ) {
                        Vec3 точка = Vec3.atCenterOf(б).add(нормаль.scale(0.45)).add(у.scale(а)).add(в.scale(бб));
                        if (!(глаза.subtract(точка).dot(нормаль) <= 0.0)) {
                            BlockHitResult луч = мир.clip(new ClipContext(глаза, точка, Block.COLLIDER, Fluid.NONE, who));
                            if (луч.getType() == Type.MISS || луч.getBlockPos().equals(б)) {
                                return true;
                            }
                        }
                    }
                }
            }
        }

        return false;
    }

    static BlockPos гдеСтоит(ServerLevel мир, BoryaEntity who) {
        BlockPos я = who.blockPosition();
        if (who.onGround() && !Terrain.standable(мир, я, who.getBbHeight())) {
            AABB коробка = who.getBoundingBox();
            BlockPos лучшая = null;
            double ближе = Double.MAX_VALUE;

            for (int x = Mth.floor(коробка.minX + 0.001); x <= Mth.floor(коробка.maxX - 0.001); x++) {
                for (int z = Mth.floor(коробка.minZ + 0.001); z <= Mth.floor(коробка.maxZ - 0.001); z++) {
                    BlockPos клетка = new BlockPos(x, я.getY(), z);
                    if (Terrain.standable(мир, клетка, who.getBbHeight())) {
                        double даль = who.distanceToSqr(x + 0.5, who.getY(), z + 0.5);
                        if (даль < ближе) {
                            ближе = даль;
                            лучшая = клетка;
                        }
                    }
                }
            }

            return лучшая != null ? лучшая : я;
        } else {
            return я;
        }
    }

    static Vec3 глазаВ(BoryaEntity who, BlockPos ноги) {
        return Vec3.atBottomCenterOf(ноги).add(0.0, who.getEyeHeight(), 0.0);
    }

    static BlockPos гдеВстать(ServerLevel мир, BoryaEntity who, BlockPos б) {
        Heat жар = Heat.of(мир);
        boolean[] уЛавы = new boolean[1];
        BlockPos близко = гдеВстать(мир, who, б, 2.5, жар, уЛавы);
        return близко == null && !уЛавы[0] ? гдеВстать(мир, who, б, 4.2, жар, уЛавы) : близко;
    }

    static boolean местоУЛавы(ServerLevel мир, BoryaEntity who, BlockPos б) {
        Heat жар = Heat.of(мир);
        boolean[] уЛавы = new boolean[1];
        if (гдеВстать(мир, who, б, 2.5, жар, уЛавы) != null) {
            return false;
        }

        if (уЛавы[0]) {
            return true;
        }

        if (гдеВстать(мир, who, б, 4.2, жар, уЛавы) != null) {
            return false;
        }

        if (уЛавы[0]) {
            return true;
        }

        boolean[] точкаУЛавы = new boolean[1];
        return гдеСтроить(мир, who, б, who.кирка().плохиеМеста, жар, точкаУЛавы) == null && точкаУЛавы[0];
    }

    void уЛавы(ServerLevel мир, BlockPos б) {
        if (this.местаУЛавы.size() > 256) {
            this.местаУЛавы.clear();
        }

        this.местаУЛавы.add(б.immutable());
        this.недостать(мир, б);
    }

    static boolean близко(BoryaEntity who, BlockPos место, BlockPos б) {
        return new AABB(б).distanceToSqr(глазаВ(who, место)) <= 6.250001;
    }

    private static BlockPos гдеВстать(ServerLevel мир, BoryaEntity who, BlockPos б, double дальше, Heat жар, boolean[] уЛавы) {
        boolean сыплется = сыплетсяСверху(мир, б);
        Set<Long> плохие = who.кирка().плохиеМеста;
        BlockPos лучшая = null;
        double лучше = Double.MAX_VALUE;
        double рука = дальше * дальше;

        for (BlockPos к : BlockPos.betweenClosed(б.offset(-4, -6, -4), б.offset(4, 1, 4))) {
            if (!к.equals(б)
                && !к.below().equals(б)
                && !плохие.contains(к.asLong())
                && !лава(мир, к.below())
                && !лава(мир, к.below(2))
                && (!сыплется || к.getX() != б.getX() || к.getZ() != б.getZ() || к.getY() >= б.getY())) {
                Vec3 глаза = глазаВ(who, к);
                if (!(new AABB(б).distanceToSqr(глаза) > рука)) {
                    double оценка = к.distSqr(who.blockPosition()) + 0.5 * Vec3.atCenterOf(б).distanceToSqr(глаза);
                    boolean горячо = жар.body(к) < 3;
                    if ((горячо ? !уЛавы[0] : !(оценка >= лучше)) && Terrain.standable(мир, к, who.getBbHeight()) && дотянется(мир, who, глаза, б)) {
                        if (горячо) {
                            уЛавы[0] = true;
                        } else {
                            лучшая = к.immutable();
                            лучше = оценка;
                        }
                    }
                }
            }
        }

        return лучшая;
    }

    static BlockPos гдеСтроить(ServerLevel мир, BoryaEntity who, BlockPos б) {
        return гдеСтроить(мир, who, б, who.кирка().плохиеМеста);
    }

    private static BlockPos гдеСтроить(ServerLevel мир, BoryaEntity who, BlockPos б, Set<Long> плохие) {
        return гдеСтроить(мир, who, б, плохие, Heat.of(мир), new boolean[1]);
    }

    private static BlockPos гдеСтроить(ServerLevel мир, BoryaEntity who, BlockPos б, Set<Long> плохие, Heat жар, boolean[] уЛавы) {
        if (!who.естьЧемСтроить()) {
            return null;
        }

        boolean сыплется = сыплетсяСверху(мир, б);
        int рост = Mth.ceil(who.getBbHeight());
        double рука = 13.690000000000001;
        List<BlockPos> годные = new ArrayList<>();
        List<BlockPos> горячие = new ArrayList<>();

        for (BlockPos к : BlockPos.betweenClosed(б.offset(-4, -6, -4), б.offset(4, 2, 4))) {
            if (!к.equals(б)
                && !к.below().equals(б)
                && !плохие.contains(к.asLong())
                && (к.getX() != б.getX() || к.getZ() != б.getZ() || к.getY() <= б.getY())
                && (!сыплется || к.getX() != б.getX() || к.getZ() != б.getZ() || к.getY() >= б.getY())
                && !(new AABB(б).distanceToSqr(глазаВ(who, к)) > рука)
                && !лава(мир, к.below())
                && !лава(мир, к.below(2))) {
                boolean пусто = true;

                for (int y = 0; y < рост && пусто; y++) {
                    BlockPos клетка = к.above(y);
                    пусто = мир.getBlockState(клетка).getCollisionShape(мир, клетка).isEmpty() && мир.getFluidState(клетка).isEmpty();
                }

                if (пусто && !Terrain.standable(мир, к, who.getBbHeight())) {
                    (жар.body(к) < 3 ? горячие : годные).add(к.immutable());
                }
            }
        }

        BlockPos я = who.blockPosition();
        годные.sort(Comparator.comparingDouble(кx -> кx.distSqr(я) + 0.5 * Vec3.atCenterOf(б).distanceToSqr(глазаВ(who, кx))));

        for (BlockPos к : годные) {
            if (дотянется(мир, who, глазаВ(who, к), б, 3.7)) {
                return к;
            }
        }

        for (BlockPos к : горячие) {
            if (дотянется(мир, who, глазаВ(who, к), б, 3.7)) {
                уЛавы[0] = true;
                break;
            }
        }

        return null;
    }

    BlockPos найти(ServerLevel мир, BoryaEntity who) {
        if (who.tickCount - this.искалВ < 20 && who.tickCount >= this.искалВ) {
            return this.нашёл;
        }

        this.искалВ = who.tickCount;
        this.нашёл = this.искать(мир, who);
        return this.нашёл;
    }

    private BlockPos искать(ServerLevel мир, BoryaEntity who) {
        boolean сам = this.сам();
        if (умеет() && !Tiredness.устал(who) && (сам || Теснота.подЗемлёй(мир, who.blockPosition())) && !(who.getHealth() <= who.getMaxHealth() / 2.0F)) {
            Player ты = ты(мир, who, 40.0);
            if (ты == null && !сам) {
                return null;
            }

            long сейчас = мир.getGameTime();
            this.неТрогать.values().removeIf(до -> до <= сейчас);
            this.снятьЗапретыПоМесту();
            this.тыСломал.removeIf(т -> сейчас - т.когда() > 100L);
            Vec3 глаза = who.getEyePosition();
            BlockPos центр = BlockPos.containing(глаза);
            int r = 16;
            List<BlockPos> годные = new ArrayList<>();
            MutableBlockPos к = new MutableBlockPos();

            for (int dx = -r; dx <= r; dx++) {
                for (int dy = -r; dy <= r; dy++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (dx * dx + dy * dy + dz * dz <= r * r) {
                            к.set(центр.getX() + dx, центр.getY() + dy, центр.getZ() + dz);
                            BlockState s = мир.getBlockState(к);
                            if (поНавыку(s)
                                && !this.неТрогать.containsKey(к)
                                && (сам ? !(к.distSqr(this.самОт) > 256.0) : !(Vec3.atCenterOf(к).distanceTo(ты.position()) > 24.0))) {
                                годные.add(к.immutable());
                            }
                        }
                    }
                }
            }

            годные.sort(Comparator.comparingDouble(бx -> Vec3.atCenterOf(бx).distanceToSqr(глаза)));
            Set<BlockPos> мимо = new HashSet<>();
            int неВижу = 0;
            int неБерёт = 0;
            int лаваВода = 0;

            for (BlockPos б : годные) {
                if (мимо.contains(б)) {
                    лаваВода++;
                } else {
                    BlockState s = мир.getBlockState(б);
                    if (!естьЧем(who, s)) {
                        неБерёт++;
                    } else if (!ПодЗемлёй.видит(мир, who, б)) {
                        неВижу++;
                    } else if (!who.подЗемлёй().тыЛомалЖилу(б) && !подТобой(ты, б) && !Placed.of(мир).есть(б) && !this.тыВскрылНедавно(б)) {
                        Кирка.Решение р = решитьЖилу(мир, who, б);
                        if (р == Кирка.Решение.ДОБУДЕТ) {
                            return б;
                        }

                        мимо.addAll(ПодЗемлёй.жила(мир, б, ПодЗемлёй.руда(s)));
                        лаваВода++;
                        if (!сам && (р == Кирка.Решение.ЛАВА_У || р == Кирка.Решение.ЛАВА_ЗА) && who.подЗемлёй().лаваПоказ(мир, who, б, р)) {
                            return null;
                        }
                    }
                }
            }

            if (сам && !годные.isEmpty()) {
                String итог = годные.size() + " бл, не вижу " + неВижу + ", у лавы или воды " + лаваВода + ", кирка не берёт " + неБерёт;
                if (!итог.equals(this.самЛог) && who.tickCount - this.самЛогВ >= 200) {
                    this.самЛог = итог;
                    this.самЛогВ = who.tickCount;
                    McFriend.LOGGER
                        .info(
                            "Боря: добыча — руда не дальше {} бл от моего хода: {}; не беру; я в {}, смотрю от {}",
                            16,
                            итог,
                            who.blockPosition().toShortString(),
                            this.самОт.toShortString()
                        );
                }
            }

            return null;
        } else {
            return null;
        }
    }

    private boolean тыВскрылНедавно(BlockPos б) {
        for (Кирка.ТыСломал т : this.тыСломал) {
            if (т.где().distSqr(б) <= 3.0) {
                return true;
            }
        }

        return false;
    }

    void тыСломалБлок(ServerLevel мир, BlockPos где) {
        this.тыСломал.add(new Кирка.ТыСломал(где.immutable(), мир.getGameTime()));

        while (this.тыСломал.size() > 32) {
            this.тыСломал.remove(0);
        }
    }

    boolean начать(ServerLevel мир, BoryaEntity who, BlockPos начало) {
        BlockState s = мир.getBlockState(начало);
        ПодЗемлёй.Руда какая = ПодЗемлёй.руда(s);
        if (какая == null) {
            return false;
        }

        this.жила = new Кирка.Жила(ПодЗемлёй.жила(мир, начало, какая), какая, s);
        this.мои.addAll(this.жила.блоки);
        this.плохиеМеста.clear();
        this.отложены.clear();
        this.нашёл = null;
        this.искалВ = -1073741824;
        McFriend.LOGGER
            .info(
                "Боря: добыча — беру жилу: {} в {}, блоков {}, ты в {} бл",
                какая.метка,
                начало.toShortString(),
                this.жила.блоки.size(),
                String.format(Locale.ROOT, "%.0f", Math.sqrt(начало.distToCenterSqr(who.position())))
            );
        return true;
    }

    BlockPos следующий(ServerLevel мир, BoryaEntity who, BlockPos прошлая) {
        if (this.жила == null) {
            return null;
        }

        Player ты = ты(мир, who, 64.0);
        Vec3 глаза = who.getEyePosition();
        BlockPos лучшая = null;
        double ближе = Double.MAX_VALUE;

        for (BlockPos б : this.жила.блоки) {
            double д = Vec3.atCenterOf(б).distanceToSqr(глаза);
            if (!(д >= ближе)
                && рудаЛи(мир, б, this.жила.какая)
                && открыт(мир, б)
                && !this.неТрогать.containsKey(б)
                && !подТобой(ты, б)
                && !Placed.of(мир).есть(б)
                && лаваУ(мир, who, б) == null
                && !водаУ(мир, б)
                && !this.отложен(б)) {
                лучшая = б;
                ближе = д;
            }
        }

        return лучшая;
    }

    int осталось(ServerLevel мир) {
        if (this.жила == null) {
            return 0;
        }

        int n = 0;

        for (BlockPos б : this.жила.блоки) {
            if (рудаЛи(мир, б, this.жила.какая)) {
                n++;
            }
        }

        return n;
    }

    boolean докопать(ServerLevel мир, BoryaEntity who) {
        return this.жила != null
            && (this.сам() || ты(мир, who, 24.0) != null)
            && who.getHealth() > who.getMaxHealth() / 2.0F
            && !Tiredness.устал(who)
            && естьЧем(who, this.жила.образец)
            && this.осталось(мир) > 0
            && this.жила.безТебя <= 600;
    }

    void бросить(ServerLevel мир, String почему) {
        if (this.жила != null) {
            long до = мир.getGameTime() + (this.сам() ? 24000L : 3600L);

            for (BlockPos б : this.жила.блоки) {
                this.неТрогать.put(б, до);
            }

            McFriend.LOGGER
                .info("Боря: добыча — бросаю жилу ({}): {}, добыл {}, копал {} с", почему, this.жила.какая.метка, this.жила.добыто, this.жила.тиков / 20);
            this.отложены.clear();
            this.жила = null;
        }
    }

    void докопал(ServerLevel мир) {
        if (this.жила != null) {
            for (BlockPos б : this.отложены.keySet()) {
                if (рудаЛи(мир, б, this.жила.какая)) {
                    this.недостать(мир, б);
                }
            }
        }

        this.отложены.clear();
        this.жила = null;
    }

    void недостать(ServerLevel мир, BlockPos б) {
        this.неТрогать.put(б.immutable(), мир.getGameTime() + (this.сам() ? 24000L : 1200L));
        if (this.сам()) {
            int[] было = this.запретОт.get(б);
            this.запретОт.put(б.immutable(), new int[]{this.самОт.getX(), this.самОт.getY(), this.самОт.getZ(), было == null ? 0 : было[3] + 1});
        }
    }

    private void снятьЗапретыПоМесту() {
        if (this.сам() && !this.запретОт.isEmpty()) {
            for (Entry<BlockPos, int[]> е : this.запретОт.entrySet()) {
                int[] о = е.getValue();
                if (о[3] < 2 && this.самОт.distSqr(new BlockPos(о[0], о[1], о[2])) >= 9.0) {
                    this.неТрогать.remove(е.getKey());
                    о[3]++;
                    о[0] = -536870912;
                }
            }
        }
    }

    void отложить(BlockPos б) {
        if (this.жила != null) {
            this.отложены.put(б.immutable(), this.жила.добыто);
        }
    }

    private boolean отложен(BlockPos б) {
        Integer было = this.отложены.get(б);
        return было != null && this.жила != null && было >= this.жила.добыто;
    }

    static BlockPos помеха(ServerLevel мир, BoryaEntity who, BlockPos б) {
        Vec3 глаза = who.getEyePosition();
        if (new AABB(б).distanceToSqr(глаза) > 20.25) {
            return null;
        }

        double[] сдвиги = ТОЧКИ_ГРАНИ;
        BlockPos лучшая = null;
        double ближе = Double.MAX_VALUE;

        for (Direction d : Direction.values()) {
            BlockPos перед = б.relative(d);
            if (мир.getBlockState(перед).getCollisionShape(мир, перед).isEmpty()) {
                Vec3 нормаль = new Vec3(d.getStepX(), d.getStepY(), d.getStepZ());
                Vec3 у = d.getAxis() == Axis.Y ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
                Vec3 в = d.getAxis() == Axis.Z ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 0.0, 1.0);

                for (double а : сдвиги) {
                    for (double бб : сдвиги) {
                        Vec3 точка = Vec3.atCenterOf(б).add(нормаль.scale(0.45)).add(у.scale(а)).add(в.scale(бб));
                        if (!(глаза.subtract(точка).dot(нормаль) <= 0.0)) {
                            BlockHitResult луч = мир.clip(new ClipContext(глаза, точка, Block.COLLIDER, Fluid.NONE, who));
                            if (луч.getType() != Type.MISS && !луч.getBlockPos().equals(б)) {
                                BlockPos к = луч.getBlockPos();
                                double даль = к.distSqr(б);
                                if (даль < ближе && годнаПомеха(мир, who, к, глаза)) {
                                    ближе = даль;
                                    лучшая = к.immutable();
                                }
                            }
                        }
                    }
                }
            }
        }

        return лучшая;
    }

    static BlockPos заслон(ServerLevel мир, BoryaEntity who, BlockPos б) {
        Vec3 глаза = who.getEyePosition();
        if (new AABB(б).distanceToSqr(глаза) > 20.25) {
            return null;
        }

        Player ты = ты(мир, who, 64.0);
        BlockPos лучший = null;
        double ближе = Double.MAX_VALUE;

        for (Direction d : Direction.values()) {
            Vec3 нормаль = new Vec3(d.getStepX(), d.getStepY(), d.getStepZ());
            if (!(глаза.subtract(Vec3.atCenterOf(б).add(нормаль.scale(0.5))).dot(нормаль) <= 0.0)) {
                BlockPos к = б.relative(d);
                BlockState s = мир.getBlockState(к);
                if (!s.getCollisionShape(мир, к).isEmpty() && ПодЗемлёй.руда(s) == null && !подТобой(ты, к) && годнаПомеха(мир, who, к, глаза)) {
                    BlockHitResult луч = мир.clip(new ClipContext(глаза, Vec3.atCenterOf(к), Block.COLLIDER, Fluid.NONE, who));
                    if (луч.getType() != Type.MISS && луч.getBlockPos().equals(к)) {
                        double даль = Vec3.atCenterOf(к).distanceToSqr(глаза);
                        if (даль < ближе) {
                            ближе = даль;
                            лучший = к.immutable();
                        }
                    }
                }
            }
        }

        return лучший;
    }

    private static boolean годнаПомеха(ServerLevel мир, BoryaEntity who, BlockPos к, Vec3 глаза) {
        BlockState s = мир.getBlockState(к);
        if (Terrain.natural(s)
            && !(s.getDestroySpeed(мир, к) < 0.0F)
            && !(new AABB(к).distanceToSqr(глаза) > 20.25)
            && !who.свояШахта().пол(к)
            && !к.equals(who.blockPosition().below())
            && !Placed.of(мир).есть(к)
            && !(мир.getBlockState(к.above()).getBlock() instanceof FallingBlock)) {
            for (Direction d : Direction.values()) {
                if (!мир.getFluidState(к.relative(d)).isEmpty()) {
                    return false;
                }
            }

            return true;
        } else {
            return false;
        }
    }

    static BlockPos гдеВстатьБезЛуча(ServerLevel мир, BoryaEntity who, BlockPos б) {
        Heat жар = Heat.of(мир);
        BlockPos лучшая = null;
        double лучше = Double.MAX_VALUE;
        double рука = 16.0;

        for (BlockPos к : BlockPos.betweenClosed(б.offset(-4, -5, -4), б.offset(4, 1, 4))) {
            if (!к.equals(б)
                && !к.below().equals(б)
                && !лава(мир, к.below())
                && !лава(мир, к.below(2))
                && жар.body(к) >= 3
                && !(new AABB(б).distanceToSqr(глазаВ(who, к)) > рука)) {
                double оценка = к.distSqr(who.blockPosition()) + 0.5 * Vec3.atCenterOf(б).distanceToSqr(глазаВ(who, к));
                if (оценка < лучше && Terrain.standable(мир, к, who.getBbHeight())) {
                    лучшая = к.immutable();
                    лучше = оценка;
                }
            }
        }

        return лучшая;
    }

    static String почемуОстался(ServerLevel мир, BoryaEntity who, BlockPos б) {
        String почему = почемуОсталсяБлок(мир, who, б);
        return who.свояШахта().пол(б) ? "в полу его хода; " + почему : почему;
    }

    private static String почемуОсталсяБлок(ServerLevel мир, BoryaEntity who, BlockPos б) {
        if (лаваУ(мир, who, б) == null && !водаУ(мир, б)) {
            if (who.кирка().местаУЛавы.contains(б)) {
                return "у лавы или воды (не берёт по правилу): встать можно только ближе трёх клеток к лаве";
            }

            BlockPos поПравилу = null;
            double ближе = Double.MAX_VALUE;

            for (BlockPos к : BlockPos.betweenClosed(б.offset(-4, -6, -4), б.offset(4, 2, 4))) {
                if (!к.equals(б) && !к.below().equals(б) && Terrain.standable(мир, к, who.getBbHeight())) {
                    Vec3 глаза = глазаВ(who, к);
                    double даль = new AABB(б).distanceToSqr(глаза);
                    if (даль < ближе && даль <= 20.25 && дотянется(мир, who, глаза, б)) {
                        ближе = даль;
                        поПравилу = к.immutable();
                    }
                }
            }

            if (поПравилу != null) {
                return String.format(
                    Locale.ROOT, "место есть в %s, оттуда достаёт (%.1f бл): не дошёл или место записано плохим", поПравилу.toShortString(), Math.sqrt(ближе)
                );
            }

            if (!who.естьЧемСтроить()) {
                return "готового места нет, а строить нечем";
            }

            BlockPos точка = гдеСтроить(мир, who, б, Set.of());
            return точка != null
                ? "точка для стройки есть в "
                    + точка.toShortString()
                    + (
                        who.кирка().плохиеМеста.contains(точка.asLong())
                            ? ": записана плохой (ходок к ней не дошёл или оттуда не достал)"
                            : ": к ней не шёл или не дошёл"
                    )
                : "ни готового места, ни точки для стройки (грань в тесной щели или под точкой лава)";
        } else {
            return "у лавы или воды (не берёт по правилу)";
        }
    }

    static int[] осталосьОткрыто(ServerLevel мир, BoryaEntity who, Кирка.Жила жила) {
        int[] счёт = new int[3];

        for (BlockPos б : жила.блоки) {
            if (рудаЛи(мир, б, жила.какая)) {
                счёт[0]++;
                if (открыт(мир, б)) {
                    счёт[1]++;
                    if (лаваУ(мир, who, б) != null || водаУ(мир, б) || who.кирка().местаУЛавы.contains(б)) {
                        счёт[2]++;
                    }
                }
            }
        }

        return счёт;
    }

    void плохоеМесто(BlockPos к) {
        this.плохиеМеста.add(к.asLong());
    }

    static Map<Item, Integer> рудноеУНего(BoryaEntity who) {
        Map<Item, Integer> есть = new HashMap<>();
        if (ПодЗемлёй.рудное(who.getMainHandItem())) {
            есть.merge(who.getMainHandItem().getItem(), who.getMainHandItem().getCount(), Integer::sum);
        }

        for (int i = 0; i < who.bag().getContainerSize(); i++) {
            ItemStack s = who.bag().getItem(i);
            if (ПодЗемлёй.рудное(s)) {
                есть.merge(s.getItem(), s.getCount(), Integer::sum);
            }
        }

        return есть;
    }

    static boolean показная(ItemStack s) {
        return Добывает.показывает(s);
    }

    static void убратьПоказ(BoryaEntity who) {
        who.показывать(false);
        Получил.убратьИзРуки(who);
        Кирка к = who.кирка();
        if (к.показано != null && who.getOffhandItem().is(к.показано)) {
            who.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            who.setDropChance(EquipmentSlot.OFFHAND, 0.085F);
        }

        к.показано = null;
    }

    Player рудуТебе(BoryaEntity who) {
        Player ты = this.рудуТебеКому == null ? null : who.level().getPlayerByUUID(this.рудуТебеКому);
        return ты != null && ты.isAlive() && !ты.isSpectator() && who.distanceTo(ты) <= 64.0 ? ты : null;
    }

    static boolean естьХозяйкина(BoryaEntity who) {
        if (КиркаХозяйки.она(who.getMainHandItem())) {
            return true;
        }

        for (int i = 0; i < who.bag().getContainerSize(); i++) {
            if (КиркаХозяйки.она(who.bag().getItem(i))) {
                return true;
            }
        }

        return false;
    }

    public void сломалась(BoryaEntity who, Item что) {
        if (что instanceof PickaxeItem && who.level() instanceof ServerLevel мир) {
            boolean хозяйкина = this.былаХозяйкина && !естьХозяйкина(who);
            this.былаХозяйкина = естьХозяйкина(who);
            this.сломаласьВ = мир.getGameTime();
            if (хозяйкина) {
                this.грустьДо = мир.getGameTime() + 60L;
            }

            Remark.сказать(who, хозяйкина ? Lines.ШАХТА_КИРКА_ХОЗЯЙКИ_ВСЁ : Lines.ШАХТА_КИРКА_ВСЁ, null);
            McFriend.LOGGER.info("Боря: кирка сломалась — {}", хозяйкина ? "кирка хозяйки" : что);
        }
    }

    private void проситьКирку(ServerLevel мир, BoryaEntity who) {
        this.былаХозяйкина = естьХозяйкина(who);
        if (!who.шахта().заперта()) {
            this.просилЗаСпуск = false;
        }

        if (this.сломаласьВ >= 0L) {
            if (who.естьКирка()) {
                this.сломаласьВ = -1L;
            } else if (умеет()
                && who.шахта().заперта()
                && !this.просилЗаСпуск
                && мир.getGameTime() - this.сломаласьВ >= 1200L
                && ПодЗемлёй.свободен(who)
                && !who.bubble().говорит()
                && ты(мир, who, 24.0) != null) {
                if (Remark.сказать(who, Lines.ШАХТА_ДАЙ_КИРКУ, null, Set.of(), Set.of(), Map.of("кирка", какойУмеет()))) {
                    this.просилЗаСпуск = true;
                    McFriend.LOGGER.info("Боря: кирка сломалась минуту назад, новой нет — прошу у тебя ({})", какойУмеет());
                }
            }
        }
    }

    public BlockPos тыПоставилКровать(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир) {
            for (BlockPos p : Placed.of(мир).свежие(who.blockPosition(), 8, мир.getGameTime() - 2400L)) {
                BlockState s = мир.getBlockState(p);
                if (s.getBlock() instanceof BedBlock) {
                    return ПослеСна.изголовье(p, s);
                }
            }

            return null;
        } else {
            return null;
        }
    }

    public void проснулсяВШахте(BoryaEntity who, ServerLevel мир, BlockPos кровать) {
        Player ты = ты(мир, who, 512.0);
        this.кроватьПослеСна = кровать == null ? null : кровать.immutable();
        this.тыБылТут = ты != null && who.distanceTo(ты) <= 8.0;
        this.проснулсяВ = мир.getGameTime();
        McFriend.LOGGER.info("Боря: сон в шахте — выспался до 7, ты {}", ты == null ? "далеко" : String.format(Locale.ROOT, "в %.0f бл", who.distanceTo(ты)));
    }

    private void нетВторой(ServerLevel мир, BoryaEntity who) {
        if (!who.шахта().заперта() || who.isSleeping() || !Sleep.тыЛёг(мир, who)) {
            this.сказалНетВторой = false;
        } else if (!this.сказалНетВторой && Sleep.кудаЛечь(мир, who) == null && !who.bubble().говорит()) {
            this.сказалНетВторой = Remark.сказать(who, Lines.СОН_НЕТ_ВТОРОЙ, null);
            if (this.сказалНетВторой) {
                McFriend.LOGGER.info("Боря: сон в шахте — ты лёг, а второй кровати рядом нет");
            }
        }
    }

    public void save(CompoundTag tag) {
        ListTag список = new ListTag();

        for (Entry<Item, Integer> е : this.своя.entrySet()) {
            CompoundTag т = new CompoundTag();
            т.putString("id", BuiltInRegistries.ITEM.getKey(е.getKey()).toString());
            т.putInt("n", е.getValue());
            список.add(т);
        }

        tag.put("КиркаСвояРуда", список);
        ListTag показал = new ListTag();

        for (Кирка.Показанная п : this.показал) {
            CompoundTag т = new CompoundTag();
            т.putLong("где", п.где().asLong());
            т.putString("руда", п.какая().name());
            т.putLong("когда", п.когда());
            показал.add(т);
        }

        tag.put("КиркаПоказал", показал);
        tag.putBoolean("КиркаОкноЖдёт", this.окноЖдёт);
        tag.putBoolean("КиркаТрещала", this.трещалаСказал);
        tag.putLong("КиркаСломалась", this.сломаласьВ);
        tag.putBoolean("КиркаПросил", this.просилЗаСпуск);
        if (this.кроватьПослеСна != null) {
            tag.putLong("КиркаКроватьСна", this.кроватьПослеСна.asLong());
        }

        tag.putBoolean("КиркаТыБылТут", this.тыБылТут);
        tag.putLong("КиркаПроснулся", this.проснулсяВ);
        tag.putBoolean("КиркаНесётКровать", this.несётКровать);
    }

    public void load(CompoundTag tag) {
        this.своя.clear();

        for (Tag т : tag.getList("КиркаСвояРуда", 10)) {
            CompoundTag к = (CompoundTag)т;
            ResourceLocation id = ResourceLocation.tryParse(к.getString("id"));
            if (id != null && BuiltInRegistries.ITEM.containsKey(id) && к.getInt("n") > 0) {
                this.своя.merge(BuiltInRegistries.ITEM.get(id), к.getInt("n"), Integer::sum);
            }
        }

        this.показал.clear();

        for (Tag т : tag.getList("КиркаПоказал", 10)) {
            CompoundTag к = (CompoundTag)т;

            try {
                this.показал.add(new Кирка.Показанная(BlockPos.of(к.getLong("где")), ПодЗемлёй.Руда.valueOf(к.getString("руда")), к.getLong("когда")));
            } catch (IllegalArgumentException var6) {
            }
        }

        this.окноЖдёт = tag.getBoolean("КиркаОкноЖдёт");
        this.трещалаСказал = tag.getBoolean("КиркаТрещала");
        this.сломаласьВ = tag.contains("КиркаСломалась") ? tag.getLong("КиркаСломалась") : -1L;
        this.просилЗаСпуск = tag.getBoolean("КиркаПросил");
        this.кроватьПослеСна = tag.contains("КиркаКроватьСна") ? BlockPos.of(tag.getLong("КиркаКроватьСна")) : null;
        this.тыБылТут = tag.getBoolean("КиркаТыБылТут");
        this.проснулсяВ = tag.contains("КиркаПроснулся") ? tag.getLong("КиркаПроснулся") : -1L;
        this.несётКровать = tag.getBoolean("КиркаНесётКровать");
    }

    static final class Жила {
        final Set<BlockPos> блоки;
        final ПодЗемлёй.Руда какая;
        final BlockState образец;
        int тиков;
        int безТебя;
        int добыто;

        Жила(Set<BlockPos> блоки, ПодЗемлёй.Руда какая, BlockState образец) {
            this.блоки = блоки;
            this.какая = какая;
            this.образец = образец;
        }

        BlockState руда() {
            return this.образец;
        }
    }

    private record Показанная(BlockPos где, ПодЗемлёй.Руда какая, long когда) {
    }

    public enum Решение {
        ДОБУДЕТ,
        ЛАВА_ЗА,
        ЛАВА_У,
        МОЛЧА;
    }

    private record ТыСломал(BlockPos где, long когда) {
    }
}
