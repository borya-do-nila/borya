package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Met;
import net.donila.friend.talk.Remark;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Plane;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecartContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.TrialSpawnerBlock;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerState;
import net.minecraft.world.level.block.entity.vault.VaultState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class Постройки {
    static final int ДАЛЬ = 10;
    static final double ВНУТРИ = 6.0;
    static final long ПАУТИНА_РАЗ_В = 2400L;
    public static final double ОТ_СПАВНЕРА = 5.0;
    static final int КАНЬОН_ГЛУБЖЕ = 12;
    static final double ОГРОМНАЯ_ВВЕРХ = 10.0;
    static final long ЛАВА_РАЗ_В = 3600L;
    static final double ТЫ_СДВИНУЛСЯ = 0.3;
    static final int ТЫ_СТОИШЬ = 60;
    private final Set<String> сказано = new HashSet<>();
    private final Map<Long, String> спавнеры = new HashMap<>();
    private final Set<Long> темницы = new HashSet<>();
    private boolean жеодуВидел;
    private long паутинаВ = -4611686018427387904L;
    private long лаваВ = -4611686018427387904L;
    private final Map<Long, BlockPos> вошёл = new HashMap<>();
    private final Map<Long, TrialSpawnerState> испытания = new HashMap<>();
    private final Map<Long, VaultState> хранилища = new HashMap<>();
    private boolean тьма;
    private boolean присев;
    private Постройки.Обзор обзор = Постройки.Обзор.ПУСТО;
    private boolean естьВстреча;
    private Vec3 тыБыл;
    private long тыСтоишьС;
    private List<Vec3> линия;
    private double поЛинии;
    private long варденВ = -4611686018427387904L;
    private static final Set<UUID> ТРОНУТЫ = Collections.synchronizedSet(new HashSet<>());
    static final double ЛАВА_ТЫ_БЛИЖЕ = 8.0;
    static final int ОГРОМНАЯ_ШАР = 12;
    static final double ОГРОМНАЯ_ВОЗДУХА = 0.45;
    static final double У_ЖЕОДЫ = 6.0;
    private static final List<Постройки.Ждём> ЖДЁМ = new ArrayList<>();

    public boolean естьВстреча() {
        return this.естьВстреча;
    }

    static StructureStart постройка(ServerLevel мир, BlockPos где, ResourceKey<Structure> какая) {
        StructureStart s = мир.structureManager().getStructureWithPieceAt(где, h -> h.is(какая));
        return s.isValid() ? s : null;
    }

    static StructureStart постройка(ServerLevel мир, BlockPos где, TagKey<Structure> род) {
        StructureStart s = мир.structureManager().getStructureWithPieceAt(где, род);
        return s.isValid() ? s : null;
    }

    static StructurePiece кусок(StructureStart s, BlockPos где) {
        for (StructurePiece p : s.getPieces()) {
            if (p.getBoundingBox().isInside(где)) {
                return p;
            }
        }

        return null;
    }

    static long ключ(StructureStart s) {
        return s.getChunkPos().toLong();
    }

    public static boolean вТьме(Entity who) {
        return who.level().getBiome(who.blockPosition()).is(Biomes.DEEP_DARK);
    }

    public static float тише(Entity who) {
        return who instanceof BoryaEntity && вТьме(who) ? 0.33333334F : 1.0F;
    }

    public boolean тьма() {
        return this.тьма;
    }

    public boolean присев() {
        return this.присев;
    }

    public void tick(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир) {
            long var6 = мир.getGameTime();
            if (who.tickCount % 10 == 0) {
                boolean была = this.тьма;
                this.тьма = вТьме(who);
                if (была != this.тьма) {
                    who.applyDefaultSpeed();
                    McFriend.LOGGER.info("Боря: {}", this.тьма ? "вошёл в глубокую тьму" : "вышел из глубокой тьмы");
                }

                this.следитьЗаТобой(who, var6);
                this.отметитьВход(мир, who);
            }

            if (this.тьма) {
                who.eyes().бой(16);
                BlockPos цель = who.цельХода();
                this.присев = цель != null && Vec3.atBottomCenterOf(цель).distanceTo(who.position()) <= 6.0;
            } else {
                this.присев = false;
            }

            this.вестиПоРельсам(who);
            if (who.tickCount % 10 == 0) {
                this.паутина(who, var6);
                this.испытанияИХранилища(мир, who);
                this.факел(мир, who);
            }

            if (who.tickCount % 20 == 0) {
                if (Теснота.подЗемлёй(мир, who.blockPosition()) && ПодЗемлёй.ты(who) != null) {
                    this.обзор = this.осмотреть(мир, who);
                    this.забытьДальнее(who);
                    this.естьВстреча = this.встреча(мир, who) != null;
                    if (ПодЗемлёй.свободен(who) && !who.bubble().говорит()) {
                        this.сказатьЧтоВидит(мир, who, var6);
                    }
                } else {
                    this.обзор = Постройки.Обзор.ПУСТО;
                    this.естьВстреча = false;
                }
            }
        }
    }

    private void следитьЗаТобой(BoryaEntity who, long сейчас) {
        Player ты = ПодЗемлёй.ты(who);
        if (ты == null) {
            this.тыБыл = null;
        } else {
            if (this.тыБыл == null || ты.position().distanceTo(this.тыБыл) > 0.3) {
                this.тыБыл = ты.position();
                this.тыСтоишьС = сейчас;
            }
        }
    }

    public boolean тыСтоишь(BoryaEntity who) {
        return this.тыБыл != null && who.level().getGameTime() - this.тыСтоишьС >= 60L;
    }

    private void отметитьВход(ServerLevel мир, BoryaEntity who) {
        BlockPos ноги = who.blockPosition();

        for (ResourceKey<Structure> какая : List.of(BuiltinStructures.STRONGHOLD, BuiltinStructures.ANCIENT_CITY, BuiltinStructures.TRIAL_CHAMBERS)) {
            StructureStart s = постройка(мир, ноги, какая);
            if (s != null) {
                this.вошёл.putIfAbsent(ключ(s), ноги);
            }
        }
    }

    private boolean внутри(StructureStart s, BoryaEntity who) {
        BlockPos вход = this.вошёл.get(ключ(s));
        return вход != null && Vec3.atBottomCenterOf(вход).distanceTo(who.position()) >= 6.0;
    }

    private void забытьДальнее(BoryaEntity who) {
        BlockPos я = who.blockPosition();
        this.вошёл.values().removeIf(где -> где.distSqr(я) > 90000.0);
        this.испытания.keySet().removeIf(к -> BlockPos.of(к).distSqr(я) > 4096.0);
        this.хранилища.keySet().removeIf(к -> BlockPos.of(к).distSqr(я) > 4096.0);
    }

    private Постройки.Обзор осмотреть(ServerLevel мир, BoryaEntity who) {
        BlockPos ц = BlockPos.containing(who.getEyePosition());
        List<BlockPos> спавнеры = new ArrayList<>();
        List<BlockPos> рельсы = new ArrayList<>();
        List<BlockPos> подпорки = new ArrayList<>();
        List<BlockPos> паутина = new ArrayList<>();
        List<BlockPos> полки = new ArrayList<>();
        List<BlockPos> рамки = new ArrayList<>();
        List<BlockPos> крикуны = new ArrayList<>();
        List<BlockPos> испытания = new ArrayList<>();
        List<BlockPos> хранилища = new ArrayList<>();
        List<BlockPos> кристаллы = new ArrayList<>();
        List<BlockPos> аметист = new ArrayList<>();
        List<BlockPos> кости = new ArrayList<>();
        List<BlockPos> обсидиан = new ArrayList<>();
        List<BlockPos> скалк = new ArrayList<>();
        List<BlockPos> мох = new ArrayList<>();
        List<BlockPos> залы = new ArrayList<>();
        MutableBlockPos к = new MutableBlockPos();

        for (int dx = -10; dx <= 10; dx++) {
            for (int dy = -10; dy <= 10; dy++) {
                for (int dz = -10; dz <= 10; dz++) {
                    if (dx * dx + dy * dy + dz * dz <= 100) {
                        к.set(ц.getX() + dx, ц.getY() + dy, ц.getZ() + dz);
                        BlockState s = мир.getBlockState(к);
                        if (!s.isAir()) {
                            List<BlockPos> куда = s.is(Blocks.SPAWNER)
                                ? спавнеры
                                : (
                                    s.is(BlockTags.RAILS)
                                        ? рельсы
                                        : (
                                            s.is(BlockTags.WOODEN_FENCES)
                                                ? подпорки
                                                : (
                                                    s.is(Blocks.COBWEB)
                                                        ? паутина
                                                        : (
                                                            s.is(Blocks.BOOKSHELF)
                                                                ? полки
                                                                : (
                                                                    s.is(Blocks.END_PORTAL_FRAME)
                                                                        ? рамки
                                                                        : (
                                                                            s.is(Blocks.SCULK_SHRIEKER)
                                                                                ? крикуны
                                                                                : (
                                                                                    s.is(Blocks.TRIAL_SPAWNER)
                                                                                        ? испытания
                                                                                        : (
                                                                                            s.is(Blocks.VAULT)
                                                                                                ? хранилища
                                                                                                : (
                                                                                                    кристалл(s)
                                                                                                        ? кристаллы
                                                                                                        : (
                                                                                                            s.is(Blocks.AMETHYST_BLOCK)
                                                                                                                    || s.is(Blocks.BUDDING_AMETHYST)
                                                                                                                ? аметист
                                                                                                                : (
                                                                                                                    s.is(Blocks.BONE_BLOCK)
                                                                                                                        ? кости
                                                                                                                        : (
                                                                                                                            s.is(Blocks.OBSIDIAN)
                                                                                                                                    || s.is(
                                                                                                                                        Blocks.CRYING_OBSIDIAN
                                                                                                                                    )
                                                                                                                                ? обсидиан
                                                                                                                                : (
                                                                                                                                    s.is(Blocks.SCULK)
                                                                                                                                            || s.is(
                                                                                                                                                Blocks.SCULK_SENSOR
                                                                                                                                            )
                                                                                                                                            || s.is(
                                                                                                                                                Blocks.SCULK_CATALYST
                                                                                                                                            )
                                                                                                                                            || s.is(
                                                                                                                                                Blocks.SCULK_VEIN
                                                                                                                                            )
                                                                                                                                        ? скалк
                                                                                                                                        : (
                                                                                                                                            s.is(
                                                                                                                                                    Blocks.MOSSY_COBBLESTONE
                                                                                                                                                )
                                                                                                                                                ? мох
                                                                                                                                                : (
                                                                                                                                                    !s.is(
                                                                                                                                                                Blocks.DECORATED_POT
                                                                                                                                                            )
                                                                                                                                                            && !s.is(
                                                                                                                                                                Blocks.WAXED_COPPER_BULB
                                                                                                                                                            )
                                                                                                                                                            && !s.is(
                                                                                                                                                                Blocks.WAXED_OXIDIZED_COPPER_BULB
                                                                                                                                                            )
                                                                                                                                                            && !s.is(
                                                                                                                                                                Blocks.WAXED_CHISELED_COPPER
                                                                                                                                                            )
                                                                                                                                                            && !s.is(
                                                                                                                                                                Blocks.CHISELED_TUFF
                                                                                                                                                            )
                                                                                                                                                            && !s.is(
                                                                                                                                                                Blocks.CHISELED_TUFF_BRICKS
                                                                                                                                                            )
                                                                                                                                                        ? null
                                                                                                                                                        : залы
                                                                                                                                                )
                                                                                                                                        )
                                                                                                                                )
                                                                                                                        )
                                                                                                                )
                                                                                                        )
                                                                                                )
                                                                                        )
                                                                                )
                                                                        )
                                                                )
                                                        )
                                                )
                                        )
                                );
                            if (куда != null) {
                                куда.add(к.immutable());
                            }
                        }
                    }
                }
            }
        }

        Vec3 глаза = who.getEyePosition();
        Comparator<BlockPos> ближе = Comparator.comparingDouble(р -> Vec3.atCenterOf(р).distanceToSqr(глаза));

        for (List<BlockPos> список : List.of(
            спавнеры, рельсы, подпорки, паутина, полки, рамки, крикуны, испытания, хранилища, кристаллы, аметист, кости, обсидиан, скалк, мох, залы
        )) {
            список.sort(ближе);
        }

        return new Постройки.Обзор(
            спавнеры, рельсы, подпорки, паутина, полки, рамки, крикуны, испытания, хранилища, кристаллы, аметист, кости, обсидиан, скалк, мох, залы
        );
    }

    public static boolean кристалл(BlockState s) {
        return s.is(Blocks.AMETHYST_CLUSTER) || s.is(Blocks.LARGE_AMETHYST_BUD) || s.is(Blocks.MEDIUM_AMETHYST_BUD) || s.is(Blocks.SMALL_AMETHYST_BUD);
    }

    static List<BlockPos> видные(ServerLevel мир, BoryaEntity who, List<BlockPos> что, int n) {
        List<BlockPos> видно = new ArrayList<>();
        Vec3 глаза = who.getEyePosition();

        for (BlockPos р : что) {
            if (видно(мир, who, глаза, р)) {
                видно.add(р);
                if (видно.size() >= n) {
                    break;
                }
            }
        }

        return видно;
    }

    static boolean видно(Level мир, Entity who, Vec3 глаза, BlockPos к) {
        BlockHitResult удар = мир.clip(new ClipContext(глаза, Vec3.atCenterOf(к), Block.COLLIDER, Fluid.NONE, who));
        return удар.getType() == Type.MISS || удар.getBlockPos().equals(к);
    }

    ПодЗемлёй.Встреча встреча(ServerLevel мир, BoryaEntity who) {
        BlockPos ноги = who.blockPosition();
        Met met = who.met();
        StructureStart город = постройка(мир, ноги, BuiltinStructures.ANCIENT_CITY);
        if (город != null && met.встреч(Lines.ШАХТА_ГОРОД) == 0 && this.внутри(город, who)) {
            return первая(Lines.ШАХТА_ГОРОД);
        }

        if (город == null && this.тьма && met.встреч(Lines.ШАХТА_ТЬМА) == 0) {
            return первая(Lines.ШАХТА_ТЬМА);
        }

        StructureStart крепость = постройка(мир, ноги, BuiltinStructures.STRONGHOLD);
        if (крепость != null && met.встреч(Lines.ШАХТА_КРЕПОСТЬ) == 0 && this.внутри(крепость, who)) {
            return первая(Lines.ШАХТА_КРЕПОСТЬ);
        }

        StructureStart залы = постройка(мир, ноги, BuiltinStructures.TRIAL_CHAMBERS);
        if (залы != null && met.встреч(Lines.ШАХТА_ЗАЛЫ) == 0 && this.внутри(залы, who)) {
            return первая(Lines.ШАХТА_ЗАЛЫ);
        }

        StructureStart шахта = постройка(мир, ноги, StructureTags.MINESHAFT);
        if (шахта != null && met.встреч(Lines.ШАХТА_ЗАБРОШЕННАЯ) == 0 && !this.цели(мир, who, Lines.ШАХТА_ЗАБРОШЕННАЯ).isEmpty()) {
            return первая(Lines.ШАХТА_ЗАБРОШЕННАЯ);
        }

        if (met.встреч(Lines.ШАХТА_ТЕМНИЦА) == 0 && this.темницаЧиста(мир, who) != null) {
            return первая(Lines.ШАХТА_ТЕМНИЦА);
        }

        if (!this.жеодуВидел
            && met.встреч(Lines.ШАХТА_ЖЕОДА) == 0
            && вЖеоде(мир, who)
            && видные(мир, who, вместе(this.обзор.кристаллы(), this.обзор.аметист()), 4).size() >= 4) {
            return new ПодЗемлёй.Встреча(ПодЗемлёй.Как.ПЕРВАЯ, Lines.ШАХТА_ЖЕОДА, "общее", null, Set.of("первый взгляд"), Set.of("первый взгляд"));
        }

        if (met.встреч(Lines.ШАХТА_КОСТИ) == 0 && видные(мир, who, this.обзор.кости(), 2).size() >= 2) {
            return первая(Lines.ШАХТА_КОСТИ);
        }

        if (met.встреч(Lines.ШАХТА_КАНЬОН) == 0 && каньон(мир, who) != null) {
            return первая(Lines.ШАХТА_КАНЬОН);
        }

        if (met.встреч(Lines.ШАХТА_ОГРОМНАЯ) == 0 && город == null && !this.тьма && крепость == null && залы == null && огромная(мир, who)) {
            return первая(Lines.ШАХТА_ОГРОМНАЯ);
        }

        Entity тележка = this.тележка(мир, who);
        if (тележка == null) {
            return null;
        }

        StructureStart её = постройка(мир, тележка.blockPosition(), StructureTags.MINESHAFT);
        boolean снова = её != null && this.сказано.contains("m:" + ключ(её));
        return new ПодЗемлёй.Встреча(ПодЗемлёй.Как.СТОЯ, Lines.ШАХТА_ТЕЛЕЖКА, "общее", тележка, снова ? Set.of("снова") : Set.of(), Set.of());
    }

    private static ПодЗемлёй.Встреча первая(ResourceLocation вид) {
        return new ПодЗемлёй.Встреча(ПодЗемлёй.Как.ПЕРВАЯ, вид, "общее", null);
    }

    private static List<BlockPos> вместе(List<BlockPos> а, List<BlockPos> б) {
        List<BlockPos> всё = new ArrayList<>(а);
        всё.addAll(б);
        return всё;
    }

    void начато(BoryaEntity who, ПодЗемлёй.Встреча в) {
        if (Lines.ШАХТА_ТЕЛЕЖКА.equals(в.вид()) && в.моб() != null && who.level() instanceof ServerLevel мир) {
            this.сказано.add("c:" + в.моб().getUUID());
            StructureStart её = постройка(мир, в.моб().blockPosition(), StructureTags.MINESHAFT);
            if (её != null) {
                this.сказано.add("m:" + ключ(её));
            }
        }
    }

    boolean засчитать(BoryaEntity who, ResourceLocation вид) {
        if (Lines.ШАХТА_ЖЕОДА.equals(вид)) {
            this.жеодуВидел = true;
            return true;
        }

        if (Lines.ШАХТА_ГОРОД.equals(вид)) {
            who.met().встретил(Lines.ШАХТА_ТЬМА);
        }

        return false;
    }

    List<Vec3> цели(ServerLevel мир, BoryaEntity who, ResourceLocation вид) {
        List<BlockPos> что;
        if (Lines.ШАХТА_ЗАБРОШЕННАЯ.equals(вид)) {
            List<BlockPos> р = видные(мир, who, this.обзор.рельсы(), 2);
            List<BlockPos> п = видные(мир, who, this.обзор.подпорки(), 2);
            List<BlockPos> в = видные(мир, who, this.обзор.паутина(), 2);
            что = new ArrayList<>();

            for (int i = 0; i < 2; i++) {
                for (List<BlockPos> из : List.of(р, п, в)) {
                    if (i < из.size()) {
                        что.add(из.get(i));
                    }
                }
            }
        } else if (Lines.ШАХТА_ЖЕОДА.equals(вид)) {
            что = видные(мир, who, вместе(this.обзор.кристаллы(), this.обзор.аметист()), 4);
        } else if (Lines.ШАХТА_КОСТИ.equals(вид)) {
            что = видные(мир, who, this.обзор.кости(), 4);
        } else if (Lines.ШАХТА_ТЕМНИЦА.equals(вид)) {
            что = видные(мир, who, this.обзор.мох(), 4);
        } else if (Lines.ШАХТА_ЗАЛЫ.equals(вид)) {
            что = видные(мир, who, вместе(this.обзор.залы(), this.обзор.испытания()), 4);
        } else {
            if (!Lines.ШАХТА_ГОРОД.equals(вид) && !Lines.ШАХТА_ТЬМА.equals(вид)) {
                if (Lines.ШАХТА_КАНЬОН.equals(вид)) {
                    BlockPos дно = каньон(мир, who);
                    return дно == null ? List.of() : List.of(Vec3.atCenterOf(дно));
                }

                return List.of();
            }

            что = видные(мир, who, вместе(this.обзор.скалк(), this.обзор.крикуны()), 4);
        }

        List<Vec3> точки = new ArrayList<>();

        for (BlockPos р : что) {
            точки.add(Vec3.atCenterOf(р));
        }

        return List.copyOf(точки);
    }

    List<Vec3> рельсы(ServerLevel мир, BoryaEntity who) {
        List<Vec3> точки = new ArrayList<>();

        for (BlockPos р : видные(мир, who, this.обзор.рельсы(), 3)) {
            точки.add(Vec3.atBottomCenterOf(р).add(0.0, 0.1, 0.0));
        }

        return точки;
    }

    private Entity тележка(ServerLevel мир, BoryaEntity who) {
        Entity ближняя = null;
        double ближе = Double.MAX_VALUE;

        for (AbstractMinecartContainer т : мир.getEntitiesOfClass(
            AbstractMinecartContainer.class, who.getBoundingBox().inflate(12.0), тx -> тx.isAlive() && тx.getType() == EntityType.CHEST_MINECART
        )) {
            double даль = т.distanceToSqr(who);
            if (!(даль >= ближе)
                && !(даль > 144.0)
                && т.getLootTable() != null
                && !ТРОНУТЫ.contains(т.getUUID())
                && !this.сказано.contains("c:" + т.getUUID())
                && ПодЗемлёй.видноЕго(мир, who, т)) {
                ближе = даль;
                ближняя = т;
            }
        }

        return ближняя;
    }

    private BlockPos темницаЧиста(ServerLevel мир, BoryaEntity who) {
        for (long к : this.темницы) {
            BlockPos где = BlockPos.of(к);
            if (!(где.distSqr(who.blockPosition()) > 100.0)
                && !мир.getBlockState(где).is(Blocks.SPAWNER)
                && видно(мир, who, who.getEyePosition(), где)
                && мир.getEntitiesOfClass(Mob.class, new AABB(где).inflate(10.0), м -> м.isAlive() && м instanceof Enemy).isEmpty()) {
                return где;
            }
        }

        return null;
    }

    static BlockPos каньон(ServerLevel мир, BoryaEntity who) {
        return who.onGround() ? каньон(мир, who.blockPosition()) : null;
    }

    public static BlockPos каньон(ServerLevel мир, BlockPos ноги) {
        BlockPos ближнееДно = обрыв(мир, ноги);
        if (ближнееДно == null) {
            return null;
        }

        double sx = 0.0;
        double sz = 0.0;
        double sxx = 0.0;
        double szz = 0.0;
        double sxz = 0.0;
        int n = 0;

        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                if (dx * dx + dz * dz <= 144 && дно(мир, ноги.getX() + dx, ноги.getY(), ноги.getZ() + dz) != null) {
                    n++;
                    sx += dx;
                    sz += dz;
                    sxx += dx * dx;
                    szz += dz * dz;
                    sxz += dx * dz;
                }
            }
        }

        if (n < 12) {
            return null;
        }

        double mx = sx / n;
        double mz = sz / n;
        double a = sxx / n - mx * mx;
        double c = szz / n - mz * mz;
        double b = sxz / n - mx * mz;
        double след = a + c;
        double корень = Math.sqrt(Math.max(0.0, (a - c) * (a - c) / 4.0 + b * b));
        double l1 = след / 2.0 + корень;
        double l2 = след / 2.0 - корень;
        return !(l2 > 9.0) && !(l1 < 4.0 * Math.max(l2, 0.25)) ? ближнееДно : null;
    }

    public static BlockPos обрыв(ServerLevel мир, BlockPos ноги) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos дно = дно(мир, ноги.getX() + dx, ноги.getY(), ноги.getZ() + dz);
                if (дно != null) {
                    return дно;
                }
            }
        }

        return null;
    }

    static BlockPos дно(ServerLevel мир, int x, int y, int z) {
        MutableBlockPos к = new MutableBlockPos(x, y - 1, z);
        int пусто = 0;

        while (пусто < 64 && к.getY() > мир.getMinBuildHeight()) {
            BlockState s = мир.getBlockState(к);
            if (!s.getCollisionShape(мир, к).isEmpty() || !s.getFluidState().isEmpty()) {
                break;
            }

            пусто++;
            к.move(0, -1, 0);
        }

        return пусто >= 12 ? к.immutable() : null;
    }

    private static BlockPos лаваВнизу(ServerLevel мир, BoryaEntity who) {
        return лаваВнизу(мир, who.blockPosition(), who.getEyePosition(), who);
    }

    private static BlockPos лаваВнизу(ServerLevel мир, BlockPos ноги, Vec3 глаза, Entity кто) {
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                BlockPos дно = дно(мир, ноги.getX() + dx, ноги.getY(), ноги.getZ() + dz);
                if (дно != null && мир.getFluidState(дно).is(FluidTags.LAVA)) {
                    Vec3 верх = Vec3.atCenterOf(дно).add(0.0, 0.6, 0.0);
                    if (мир.clip(new ClipContext(глаза, верх, Block.COLLIDER, Fluid.NONE, кто)).getType() == Type.MISS) {
                        return дно;
                    }
                }
            }
        }

        return null;
    }

    static boolean огромная(ServerLevel мир, BoryaEntity who) {
        return огромная(мир, who.getEyePosition(), who);
    }

    public static boolean огромная(ServerLevel мир, Vec3 глаза, Entity who) {
        if (луч(мир, who, глаза, new Vec3(0.0, 1.0, 0.0), 40.0) < 10.0) {
            return false;
        }

        BlockPos ц = BlockPos.containing(глаза);
        MutableBlockPos к = new MutableBlockPos();
        int всего = 0;
        int воздуха = 0;
        int r = 12;

        for (int dx = -r; dx <= r; dx += 2) {
            for (int dy = -r; dy <= r; dy += 2) {
                for (int dz = -r; dz <= r; dz += 2) {
                    if (dx * dx + dy * dy + dz * dz <= r * r) {
                        всего++;
                        к.set(ц.getX() + dx, ц.getY() + dy, ц.getZ() + dz);
                        if (мир.getBlockState(к).isAir()) {
                            воздуха++;
                        }
                    }
                }
            }
        }

        return воздуха >= всего * 0.45;
    }

    private static double луч(ServerLevel мир, Entity who, Vec3 от, Vec3 куда, double даль) {
        BlockHitResult удар = мир.clip(
            new ClipContext(от, от.add(куда.scale(даль)), Block.COLLIDER, Fluid.NONE, who == null ? CollisionContext.empty() : CollisionContext.of(who))
        );
        return удар.getType() == Type.MISS ? даль : удар.getLocation().distanceTo(от);
    }

    private void сказатьЧтоВидит(ServerLevel мир, BoryaEntity who, long сейчас) {
        for (BlockPos где : видные(мир, who, this.обзор.спавнеры(), 3)) {
            String чей = чейСпавнер(мир, где);
            this.спавнеры.putIfAbsent(где.asLong(), чей == null ? "" : чей);
            if (темничный(чей)
                && постройка(мир, где, StructureTags.MINESHAFT) == null
                && постройка(мир, где, BuiltinStructures.STRONGHOLD) == null
                && постройка(мир, где, BuiltinStructures.TRIAL_CHAMBERS) == null) {
                this.темницы.add(где.asLong());
            }

            if (this.сказано.add("s:" + где.asLong()) && this.проСпавнер(who, где, чей)) {
                return;
            }
        }

        StructureStart шахта = постройка(мир, who.blockPosition(), StructureTags.MINESHAFT);
        if (шахта != null && who.met().встреч(Lines.ШАХТА_ЗАБРОШЕННАЯ) > 0 && !this.сказано.contains("r:" + ключ(шахта))) {
            List<Vec3> линия = this.линияРельсов(мир, who);
            if (линия.size() >= 4) {
                this.линия = линия;
                this.поЛинии = 0.0;
                who.смотретьПокаГоворит(линия.get(0), this);
                if (Remark.сказать(who, Lines.ШАХТА_РЕЛЬСЫ, this)) {
                    this.сказано.add("r:" + ключ(шахта));
                    McFriend.LOGGER.info("Боря: рельсы — гляжу вдоль, {} точек, от {}", линия.size(), BlockPos.containing(линия.get(0)).toShortString());
                    return;
                }

                this.линия = null;
            }
        }

        StructureStart крепость = постройка(мир, who.blockPosition(), BuiltinStructures.STRONGHOLD);
        if (крепость != null) {
            StructurePiece кусок = кусок(крепость, who.blockPosition());
            if (кусок != null && кусок.getType() == StructurePieceType.STRONGHOLD_LIBRARY) {
                String ключ = "l:" + кусок.getBoundingBox().getCenter().asLong();
                List<BlockPos> полки = видные(мир, who, this.обзор.полки(), 5);
                if (полки.size() >= 5 && !this.сказано.contains(ключ)) {
                    who.смотретьПокаГоворит(Vec3.atCenterOf(полки.get(0)), this);
                    if (Remark.сказать(who, Lines.ШАХТА_БИБЛИОТЕКА, this)) {
                        this.сказано.add(ключ);
                        return;
                    }
                }
            }
        }

        List<BlockPos> рамки = видные(мир, who, this.обзор.рамки(), 12);
        if (рамки.size() >= 2) {
            BlockPos первая = рамки.get(0);
            StructureStart её = постройка(мир, первая, BuiltinStructures.STRONGHOLD);
            String ключ = "f:" + (её != null ? ключ(её) : первая.asLong());
            if (!this.сказано.contains(ключ)) {
                who.смотретьПокаГоворит(середина(рамки), this);
                if (Remark.сказать(who, Lines.ШАХТА_РАМКА, this)) {
                    this.сказано.add(ключ);
                    return;
                }
            }
        }

        if (who.met().встреч(Lines.ШАХТА_КРИКУН) == 0) {
            List<BlockPos> крикун = видные(мир, who, this.обзор.крикуны(), 1);
            if (!крикун.isEmpty()) {
                who.смотретьПокаГоворит(Vec3.atCenterOf(крикун.get(0)), this);
                if (Remark.сказать(who, Lines.ШАХТА_КРИКУН, this)) {
                    who.met().встретил(Lines.ШАХТА_КРИКУН);
                    return;
                }
            }
        }

        for (BlockPos камень : видные(мир, who, this.обзор.обсидиан(), 3)) {
            StructureStart портал = постройка(мир, камень, StructureTags.RUINED_PORTAL);
            if (портал != null && !this.сказано.contains("p:" + ключ(портал))) {
                who.смотретьПокаГоворит(Vec3.atCenterOf(камень), this);
                if (Remark.сказать(who, Lines.ШАХТА_РАЗРУШЕННЫЙ_ПОРТАЛ, this)) {
                    this.сказано.add("p:" + ключ(портал));
                    return;
                }
            }
        }

        Player тыЛава = ПодЗемлёй.ты(who);
        if (сейчас - this.лаваВ >= 3600L && тыЛава != null && тыЛава.distanceTo(who) <= 8.0 && тыЛава.onGround() && обрыв(мир, тыЛава.blockPosition()) != null) {
            BlockPos лава = лаваВнизу(мир, тыЛава.blockPosition(), тыЛава.getEyePosition(), тыЛава);
            if (лава == null) {
                лава = лаваВнизу(мир, who.blockPosition(), who.getEyePosition(), who);
            }

            if (лава != null) {
                who.смотретьПокаГоворит(Vec3.atCenterOf(лава), this);
                if (Remark.сказать(who, Lines.ШАХТА_КАНЬОН_ЛАВА, this)) {
                    this.лаваВ = сейчас;
                }
            }
        }
    }

    private static Vec3 середина(List<BlockPos> что) {
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;

        for (BlockPos р : что) {
            x += р.getX() + 0.5;
            y += р.getY() + 0.5;
            z += р.getZ() + 0.5;
        }

        return new Vec3(x / что.size(), y / что.size(), z / что.size());
    }

    public static String чейСпавнер(Level мир, BlockPos где) {
        return мир.getBlockEntity(где) instanceof SpawnerBlockEntity с ? чей(с) : null;
    }

    static String чей(SpawnerBlockEntity с) {
        CompoundTag т = с.getSpawner().save(new CompoundTag());
        String id = т.getCompound("SpawnData").getCompound("entity").getString("id");
        return id.isEmpty() ? null : id;
    }

    static boolean темничный(String чей) {
        return "minecraft:zombie".equals(чей) || "minecraft:skeleton".equals(чей) || "minecraft:spider".equals(чей);
    }

    private boolean проСпавнер(BoryaEntity who, BlockPos где, String чей) {
        String var10000;
        if (чей == null) {
            var10000 = null;
        } else {
            switch (чей) {
                case "minecraft:zombie":
                    var10000 = "зомби";
                    break;
                case "minecraft:skeleton":
                    var10000 = "скелет";
                    break;
                case "minecraft:spider":
                    var10000 = "паук";
                    break;
                default:
                    var10000 = null;
            }
        }

        String метка = var10000;
        who.смотретьПокаГоворит(Vec3.atCenterOf(где), this);
        boolean сказал = "minecraft:cave_spider".equals(чей)
            ? Remark.сказать(who, Lines.ШАХТА_СПАВНЕР_ПАУКОВ, this)
            : метка != null && Remark.сказать(who, Lines.ШАХТА_СПАВНЕР, this, Set.of(метка), Set.of(метка));
        McFriend.LOGGER.info("Боря: спавнер {} ({}) — {}", где.toShortString(), чей, сказал ? "сказал" : "фраз нет, молчу");
        return сказал;
    }

    private void факел(ServerLevel мир, BoryaEntity who) {
        if (who.met().встреч(Lines.ШАХТА_ФАКЕЛ) <= 0 && ПодЗемлёй.ты(who) != null) {
            BlockPos лезут = this.лезут(мир, who);
            if (лезут != null) {
                who.смотретьПокаГоворит(Vec3.atCenterOf(лезут), this);
                if (Remark.сказать(who, Lines.ШАХТА_ФАКЕЛ, this)) {
                    who.met().встретил(Lines.ШАХТА_ФАКЕЛ);
                    McFriend.LOGGER.info("Боря: из спавнера {} лезут — про факел", лезут.toShortString());
                }
            }
        }
    }

    private BlockPos лезут(ServerLevel мир, BoryaEntity who) {
        for (Entry<Long, String> е : this.спавнеры.entrySet()) {
            BlockPos где = BlockPos.of(е.getKey());
            if (!(где.distSqr(who.blockPosition()) > 256.0)
                && мир.getBlockState(где).is(Blocks.SPAWNER)
                && !мир.getEntitiesOfClass(Mob.class, new AABB(где).inflate(4.0), м -> м.isAlive() && м instanceof Enemy && м.tickCount < 60).isEmpty()) {
                return где;
            }
        }

        return null;
    }

    private List<Vec3> линияРельсов(ServerLevel мир, BoryaEntity who) {
        List<BlockPos> видно = видные(мир, who, this.обзор.рельсы(), 1);
        if (видно.isEmpty()) {
            return List.of();
        }

        List<BlockPos> путь = new ArrayList<>();
        Set<BlockPos> было = new HashSet<>();
        BlockPos сейчас = видно.get(0);
        Vec3 глаза = who.getEyePosition();

        while (сейчас != null && путь.size() < 16) {
            путь.add(сейчас);
            было.add(сейчас);
            BlockPos дальше = null;
            double дальшеОт = -1.0;

            for (Direction d : Plane.HORIZONTAL) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos р = сейчас.relative(d).above(dy);
                    if (!было.contains(р) && мир.getBlockState(р).is(BlockTags.RAILS) && видно(мир, who, глаза, р)) {
                        double от = Vec3.atCenterOf(р).distanceToSqr(глаза);
                        if (от > дальшеОт) {
                            дальшеОт = от;
                            дальше = р;
                        }
                    }
                }
            }

            сейчас = дальше;
        }

        List<Vec3> точки = new ArrayList<>();

        for (BlockPos р : путь) {
            точки.add(Vec3.atBottomCenterOf(р).add(0.0, 0.1, 0.0));
        }

        return точки;
    }

    private void вестиПоРельсам(BoryaEntity who) {
        if (this.линия != null) {
            if (!who.bubble().моя(this) && who.bubble().чья() != this) {
                this.линия = null;
            } else if (who.bubble().чья() == this) {
                this.поЛинии += 0.125;
                int n = this.линия.size();
                double круг = (n - 1) * 2.0;
                double т = this.поЛинии % круг;
                double где = т <= n - 1 ? т : круг - т;
                int i = (int)Math.floor(где);
                Vec3 а = this.линия.get(Math.min(i, n - 1));
                Vec3 б = this.линия.get(Math.min(i + 1, n - 1));
                who.смотретьДальше(а.lerp(б, где - i), this);
            }
        }
    }

    private void паутина(BoryaEntity who, long сейчас) {
        if (сейчас - this.паутинаВ >= 2400L && ПодЗемлёй.ты(who) != null) {
            BlockPos ноги = who.blockPosition();
            if (who.level().getBlockState(ноги).is(Blocks.COBWEB) || who.level().getBlockState(ноги.above()).is(Blocks.COBWEB)) {
                if (Remark.сказать(who, Lines.ШАХТА_ПАУТИНА, this)) {
                    this.паутинаВ = сейчас;
                    McFriend.LOGGER.info("Боря: застрял в паутине");
                }
            }
        }
    }

    private void испытанияИХранилища(ServerLevel мир, BoryaEntity who) {
        if (ПодЗемлёй.ты(who) != null) {
            for (BlockPos где : this.обзор.испытания()) {
                BlockState s = мир.getBlockState(где);
                if (s.is(Blocks.TRIAL_SPAWNER)) {
                    TrialSpawnerState стало = s.getValue(TrialSpawnerBlock.STATE);
                    TrialSpawnerState было = this.испытания.put(где.asLong(), стало);
                    if (было != стало && стало == TrialSpawnerState.ACTIVE) {
                        who.смотретьПокаГоворит(Vec3.atCenterOf(где), this);
                        Remark.сказать(who, Lines.ШАХТА_ИСПЫТАНИЕ, this);
                        McFriend.LOGGER.info("Боря: испытательный спавнер {} ожил", где.toShortString());
                        return;
                    }
                }
            }

            for (BlockPos где : this.обзор.хранилища()) {
                BlockState s = мир.getBlockState(где);
                if (s.is(Blocks.VAULT)) {
                    VaultState стало = s.getValue(VaultBlock.STATE);
                    VaultState было = this.хранилища.put(где.asLong(), стало);
                    if (было != null && было != стало && стало == VaultState.UNLOCKING) {
                        who.смотретьПокаГоворит(Vec3.atCenterOf(где), this);
                        Remark.сказать(who, Lines.ШАХТА_ХРАНИЛИЩЕ, this);
                        McFriend.LOGGER.info("Боря: хранилище {} открылось ключом", где.toShortString());
                        return;
                    }
                }
            }
        }
    }

    public boolean звенеть(BoryaEntity who) {
        if (this.жеодуВидел && who.met().встреч(Lines.ШАХТА_ЖЕОДА) <= 0 && who.onGround()) {
            BlockState под = who.level().getBlockState(who.blockPosition().below());
            return под.is(Blocks.AMETHYST_BLOCK) || под.is(Blocks.BUDDING_AMETHYST);
        } else {
            return false;
        }
    }

    public boolean играть(BoryaEntity who) {
        return who.met().встреч(Lines.ШАХТА_ЖЕОДА) > 0
            && this.тыУЖеоды(who)
            && !this.обзор.кристаллы().isEmpty()
            && who.level() instanceof ServerLevel мир
            && !видные(мир, who, this.обзор.кристаллы(), 1).isEmpty();
    }

    public boolean тыУЖеоды(BoryaEntity who) {
        Player ты = ПодЗемлёй.ты(who);
        if (ты == null) {
            return false;
        }

        for (List<BlockPos> что : List.of(this.обзор.кристаллы(), this.обзор.аметист())) {
            for (BlockPos к : что) {
                if (Vec3.atCenterOf(к).distanceTo(ты.position()) <= 6.0) {
                    return true;
                }
            }
        }

        return false;
    }

    static boolean вЖеоде(ServerLevel мир, BoryaEntity who) {
        BlockPos ноги = who.blockPosition();
        if (!блокЖеоды(мир.getBlockState(ноги.below())) && !блокЖеоды(мир.getBlockState(ноги))) {
            BlockPos голова = ноги.above();
            int стен = 0;

            for (Direction d : Direction.values()) {
                for (int i = 1; i <= 5; i++) {
                    BlockState s = мир.getBlockState(голова.relative(d, i));
                    if (!s.isAir()) {
                        if (блокЖеоды(s)) {
                            стен++;
                        }
                        break;
                    }
                }
            }

            return стен >= 4;
        } else {
            return true;
        }
    }

    static boolean блокЖеоды(BlockState s) {
        return s.is(Blocks.AMETHYST_BLOCK) || s.is(Blocks.BUDDING_AMETHYST) || s.is(Blocks.CALCITE) || s.is(Blocks.SMOOTH_BASALT) || кристалл(s);
    }

    public List<BlockPos> кристаллы(BoryaEntity who) {
        return who.level() instanceof ServerLevel мир ? видные(мир, who, this.обзор.кристаллы(), 6) : List.of();
    }

    public List<BlockPos> аметист() {
        return this.обзор.аметист();
    }

    public static boolean заметил(BoryaEntity who, Mob м, Object чья) {
        ResourceLocation вид = м instanceof Slime && !(м instanceof MagmaCube)
            ? Lines.ШАХТА_СЛИЗЕНЬ
            : (м.getType() == EntityType.BREEZE ? Lines.ШАХТА_БРИЗ : (м.getType() == EntityType.WARDEN ? Lines.ШАХТА_ВАРДЕН : null));
        if (вид == null) {
            return false;
        }

        long сейчас = who.level().getGameTime();
        if (Lines.ШАХТА_ВАРДЕН.equals(вид)) {
            if (сейчас - who.постройки().варденВ >= 200L && Remark.сказать(who, вид, чья)) {
                who.постройки().варденВ = сейчас;
                McFriend.LOGGER.info("Боря: Варден — «уходим»");
            }

            who.подЗемлёй().сказалПро(м);
            return true;
        } else if (who.met().встреч(вид) > 0) {
            return false;
        } else if (Remark.сказать(who, вид, null)) {
            who.met().встретил(вид);
            who.подЗемлёй().сказалПро(м);
            McFriend.LOGGER.info("Боря: {} впервые", вид.getPath());
            return true;
        } else {
            return false;
        }
    }

    void спавнерСломан(BoryaEntity who, BlockPos где, String чей) {
        this.спавнеры.remove(где.asLong());
        if (who.level() instanceof ServerLevel мир
            && темничный(чей)
            && постройка(мир, где, StructureTags.MINESHAFT) == null
            && постройка(мир, где, BuiltinStructures.STRONGHOLD) == null) {
            this.темницы.add(где.asLong());
        }

        if (ПодЗемлёй.ты(who) != null && Remark.сказать(who, Lines.ШАХТА_СПАВНЕР_СЛОМАН, this)) {
            McFriend.LOGGER.info("Боря: ты сломал спавнер {} ({}) — рад", где.toShortString(), чей);
        }
    }

    void чешуйница(BoryaEntity who) {
        if (who.met().встреч(Lines.ШАХТА_ЧЕШУЙНИЦА) == 0 && ПодЗемлёй.ты(who) != null && Remark.сказать(who, Lines.ШАХТА_ЧЕШУЙНИЦА, this)) {
            who.met().встретил(Lines.ШАХТА_ЧЕШУЙНИЦА);
            McFriend.LOGGER.info("Боря: чешуйница из камня в крепости");
        }
    }

    void портал(BoryaEntity who, boolean край, BlockPos где) {
        if (ПодЗемлёй.ты(who) != null) {
            who.смотретьПокаГоворит(Vec3.atCenterOf(где), this);
            boolean дом = who.дом().дом() != null;
            boolean сказал = край
                ? Remark.сказать(who, Lines.ШАХТА_ПОРТАЛ_КРАЙ, this, дом ? Set.of("дом") : Set.of())
                : Remark.сказать(who, Lines.ШАХТА_ПОРТАЛ_АД, this);
            McFriend.LOGGER.info("Боря: портал {} открылся у {} — {}", край ? "в Край" : "в ад", где.toShortString(), сказал ? "сказал" : "не сказал");
        }
    }

    public static void подключить() {
        PlayerBlockBreakEvents.AFTER.register((мир, ты, где, что, блок) -> {
            if (мир instanceof ServerLevel сервер && !ты.isSpectator()) {
                if (что.is(Blocks.SPAWNER)) {
                    String чей = блок instanceof SpawnerBlockEntity с ? чей(с) : null;

                    for (BoryaEntity боря : сервер.getEntitiesOfClass(BoryaEntity.class, new AABB(где).inflate(24.0))) {
                        боря.постройки().спавнерСломан(боря, где, чей);
                    }
                }

                if (что.getBlock() instanceof InfestedBlock && постройка(сервер, где, BuiltinStructures.STRONGHOLD) != null) {
                    for (BoryaEntity боря : сервер.getEntitiesOfClass(BoryaEntity.class, new AABB(где).inflate(16.0))) {
                        боря.постройки().чешуйница(боря);
                    }
                }
            }
        });
        UseBlockCallback.EVENT.register((ты, мир, рука, удар) -> {
            if (!мир.isClientSide && мир instanceof ServerLevel сервер && !ты.isSpectator()) {
                ItemStack вРуке = ты.getItemInHand(рука);
                BlockPos где = удар.getBlockPos();
                BlockState s = мир.getBlockState(где);
                if (s.is(Blocks.END_PORTAL_FRAME) && вРуке.is(Items.ENDER_EYE) && !s.getValue(EndPortalFrameBlock.HAS_EYE)) {
                    ЖДЁМ.add(new Постройки.Ждём(сервер, где, true, сервер.getGameTime() + 5L));
                } else if (вРуке.is(Items.FLINT_AND_STEEL) || вРуке.is(Items.FIRE_CHARGE)) {
                    ЖДЁМ.add(new Постройки.Ждём(сервер, где.relative(удар.getDirection()), false, сервер.getGameTime() + 5L));
                }

                return InteractionResult.PASS;
            } else {
                return InteractionResult.PASS;
            }
        });
        UseEntityCallback.EVENT.register((ты, мир, рука, кто, удар) -> {
            if (!мир.isClientSide && кто.getType() == EntityType.CHEST_MINECART) {
                ТРОНУТЫ.add(кто.getUUID());
            }

            return InteractionResult.PASS;
        });
        AttackEntityCallback.EVENT.register((ты, мир, рука, кто, удар) -> {
            if (!мир.isClientSide && кто.getType() == EntityType.CHEST_MINECART) {
                ТРОНУТЫ.add(кто.getUUID());
            }

            return InteractionResult.PASS;
        });
        ServerTickEvents.END_SERVER_TICK.register(сервер -> {
            if (!ЖДЁМ.isEmpty()) {
                for (Постройки.Ждём ж : List.copyOf(ЖДЁМ)) {
                    BlockPos портал = найтиПортал(ж.мир(), ж.где(), ж.край());
                    if (портал != null) {
                        ЖДЁМ.remove(ж);

                        for (BoryaEntity боря : ж.мир().getEntitiesOfClass(BoryaEntity.class, new AABB(портал).inflate(32.0))) {
                            боря.постройки().портал(боря, ж.край(), портал);
                        }
                    } else if (ж.мир().getGameTime() > ж.до()) {
                        ЖДЁМ.remove(ж);
                    }
                }
            }
        });
    }

    private static BlockPos найтиПортал(ServerLevel мир, BlockPos где, boolean край) {
        int r = край ? 3 : 2;

        for (BlockPos р : BlockPos.betweenClosed(где.offset(-r, -r, -r), где.offset(r, r, r))) {
            BlockState s = мир.getBlockState(р);
            if (край ? s.is(Blocks.END_PORTAL) : s.is(Blocks.NETHER_PORTAL)) {
                return р.immutable();
            }
        }

        return null;
    }

    public static boolean уСпавнера(BoryaEntity who, BlockPos место) {
        for (long к : who.постройки().спавнеры.keySet()) {
            BlockPos где = BlockPos.of(к);
            if (Vec3.atCenterOf(где).distanceTo(Vec3.atBottomCenterOf(место)) < 5.0 && who.level().getBlockState(где).is(Blocks.SPAWNER)) {
                return true;
            }
        }

        return false;
    }

    public void save(CompoundTag tag) {
        CompoundTag моё = new CompoundTag();
        ListTag сказано = new ListTag();

        for (String с : this.сказано) {
            сказано.add(StringTag.valueOf(с));
        }

        моё.put("сказано", сказано);
        ListTag спавнеры = new ListTag();

        for (Entry<Long, String> е : this.спавнеры.entrySet()) {
            CompoundTag с = new CompoundTag();
            с.putLong("где", е.getKey());
            с.putString("чей", е.getValue());
            спавнеры.add(с);
        }

        моё.put("спавнеры", спавнеры);
        моё.putLongArray("темницы", this.темницы.stream().mapToLong(Long::longValue).toArray());
        моё.putBoolean("жеодуВидел", this.жеодуВидел);
        tag.put("mcfriend_постройки", моё);
    }

    public void load(CompoundTag tag) {
        if (tag.contains("mcfriend_постройки")) {
            CompoundTag моё = tag.getCompound("mcfriend_постройки");
            this.сказано.clear();

            for (Tag с : моё.getList("сказано", 8)) {
                this.сказано.add(с.getAsString());
            }

            this.спавнеры.clear();

            for (Tag т : моё.getList("спавнеры", 10)) {
                CompoundTag с = (CompoundTag)т;
                this.спавнеры.put(с.getLong("где"), с.getString("чей"));
            }

            this.темницы.clear();

            for (long к : моё.getLongArray("темницы")) {
                this.темницы.add(к);
            }

            this.жеодуВидел = моё.getBoolean("жеодуВидел");
        }
    }

    public void забыть() {
        this.сказано.clear();
        this.спавнеры.clear();
        this.темницы.clear();
        this.жеодуВидел = false;
        this.вошёл.clear();
        this.паутинаВ = -4611686018427387904L;
        this.лаваВ = -4611686018427387904L;
        this.варденВ = -4611686018427387904L;
    }

    public String обзорСтрокой() {
        Постройки.Обзор о = this.обзор;
        return "спавнеров "
            + о.спавнеры().size()
            + ", рельсов "
            + о.рельсы().size()
            + ", подпорок "
            + о.подпорки().size()
            + ", паутины "
            + о.паутина().size()
            + ", полок "
            + о.полки().size()
            + ", рамок "
            + о.рамки().size()
            + ", крикунов "
            + о.крикуны().size()
            + ", кристаллов "
            + о.кристаллы().size()
            + ", аметиста "
            + о.аметист().size()
            + ", костей "
            + о.кости().size()
            + ", обсидиана "
            + о.обсидиан().size()
            + ", скалка "
            + о.скалк().size()
            + (this.тьма ? ", тьма" : "");
    }

    private record Ждём(ServerLevel мир, BlockPos где, boolean край, long до) {
    }

    record Обзор(
        List<BlockPos> спавнеры,
        List<BlockPos> рельсы,
        List<BlockPos> подпорки,
        List<BlockPos> паутина,
        List<BlockPos> полки,
        List<BlockPos> рамки,
        List<BlockPos> крикуны,
        List<BlockPos> испытания,
        List<BlockPos> хранилища,
        List<BlockPos> кристаллы,
        List<BlockPos> аметист,
        List<BlockPos> кости,
        List<BlockPos> обсидиан,
        List<BlockPos> скалк,
        List<BlockPos> мох,
        List<BlockPos> залы
    ) {
        static final Постройки.Обзор ПУСТО = new Постройки.Обзор(
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of()
        );
    }
}
