package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BaseTorchBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class Sights {
    private static final int LIMIT = 256;
    static final double ПОЛЕ = 60.0;
    private static final double НЕБО_ДАЛЬ = 96.0;
    private static final int ЯРКО = 10;
    private static final int ПРИМЕТ_ВИДА = 12;

    private Sights() {
    }

    static boolean живое(Entity кто) {
        return кто.isAlive() && (кто instanceof Animal || Lines.знаем(кто)) && !Threat.угроза(кто) && !Lines.боится(кто);
    }

    static boolean видно(Entity who, Entity кого) {
        return видно(who, who.getEyePosition(), кого);
    }

    public static boolean видитТебя(Entity who, Entity ты) {
        return видно(who, ты);
    }

    static BlockPos откудаВидно(BoryaEntity who, Entity ты) {
        return Spots.near(
            who.level(), Spots.of(who.level()), ты.blockPosition(), 2, 4, 4, 3, who.blockPosition(), who.getBbHeight(), место -> видноОттуда(who, место, ты)
        );
    }

    public static boolean передГлазами(Entity who, Vec3 точка) {
        Vec3 до = точка.subtract(who.getEyePosition());
        double длина = до.length();
        return длина < 0.01 ? true : who.getViewVector(1.0F).dot(до) / длина >= Math.cos(Math.toRadians(60.0));
    }

    static boolean видит(Entity who, Entity кого) {
        return передГлазами(who, кого.getBoundingBox().getCenter()) && видно(who, кого);
    }

    static boolean видитЧасть(Entity who, Entity кого) {
        if (кого.level() != who.level()) {
            return false;
        }

        Vec3 глаза = who.getEyePosition();

        for (Vec3 точка : точки(кого.getBoundingBox())) {
            if (передГлазами(who, точка) && видноТочку(who, глаза, точка)) {
                return true;
            }
        }

        return false;
    }

    static boolean видноЧасть(Entity who, Entity кого) {
        if (кого.level() != who.level()) {
            return false;
        }

        Vec3 глаза = who.getEyePosition();

        for (Vec3 точка : точки(кого.getBoundingBox())) {
            if (видноТочку(who, глаза, точка)) {
                return true;
            }
        }

        return false;
    }

    static boolean видитЧастьСпереди(Entity who, Entity кого) {
        if (кого.level() != who.level()) {
            return false;
        }

        Vec3 глаза = who.getEyePosition();
        double смотритX = -Math.sin(Math.toRadians(who.getYHeadRot()));
        double смотритZ = Math.cos(Math.toRadians(who.getYHeadRot()));

        for (Vec3 точка : точки(кого.getBoundingBox())) {
            double dx = точка.x - глаза.x;
            double dz = точка.z - глаза.z;
            boolean спереди = dx * dx + dz * dz < 1.0E-4 || смотритX * dx + смотритZ * dz >= 0.0;
            if (спереди && видноТочку(who, глаза, точка)) {
                return true;
            }
        }

        return false;
    }

    private static List<Vec3> точки(AABB коробка) {
        AABB внутри = коробка.deflate(0.1);
        Vec3 середина = коробка.getCenter();
        List<Vec3> точки = new ArrayList<>();
        точки.add(середина);
        точки.add(new Vec3(середина.x, внутри.maxY, середина.z));

        for (double x : new double[]{внутри.minX, внутри.maxX}) {
            for (double y : new double[]{внутри.minY, внутри.maxY}) {
                for (double z : new double[]{внутри.minZ, внутри.maxZ}) {
                    точки.add(new Vec3(x, y, z));
                }
            }
        }

        return точки;
    }

    static boolean видитТочку(Entity who, Vec3 точка) {
        return передГлазами(who, точка) && видноКлетку(who, BlockPos.containing(точка));
    }

    static boolean видноОттуда(Entity who, BlockPos стоять, Entity кого) {
        return видно(who, new Vec3(стоять.getX() + 0.5, стоять.getY() + who.getEyeHeight(), стоять.getZ() + 0.5), кого);
    }

    private static boolean видно(Entity who, Vec3 от, Entity кого) {
        return кого.level() != who.level() ? false : видноТочку(who, от, кого.getEyePosition());
    }

    static boolean видноТочку(Entity who, Vec3 от, Vec3 до) {
        if (от.distanceToSqr(до) > 16384.0) {
            return false;
        }

        Level мир = who.level();
        Boolean заслонило = BlockGetter.traverseBlocks(от, до, CollisionContext.of(who), (тело, клетка) -> {
            BlockState блок = мир.getBlockState(клетка);
            if (сквозной(блок)) {
                return null;
            } else {
                return блок.getVisualShape(мир, клетка, тело).clip(от, до, клетка) != null ? Boolean.TRUE : null;
            }
        }, тело -> Boolean.FALSE);
        return !заслонило;
    }

    static boolean небоВидно(Entity who, Vec3 куда) {
        return открыто(who, куда, 96.0);
    }

    static boolean открыто(Entity who, Vec3 куда, double даль) {
        Level мир = who.level();
        Vec3 от = who.getEyePosition();
        Vec3 до = от.add(куда.normalize().scale(даль));
        int верх = мир.getMaxBuildHeight();
        Boolean заслонило = BlockGetter.traverseBlocks(от, до, CollisionContext.of(who), (тело, клетка) -> {
            if (клетка.getY() < верх && мир.isLoaded(клетка)) {
                BlockState блок = мир.getBlockState(клетка);
                if (сквозной(блок)) {
                    return null;
                } else {
                    return блок.getVisualShape(мир, клетка, тело).clip(от, до, клетка) != null ? Boolean.TRUE : null;
                }
            } else {
                return Boolean.FALSE;
            }
        }, тело -> Boolean.FALSE);
        return !заслонило;
    }

    static double открытоНа(Entity who, Vec3 куда, double даль) {
        Level мир = who.level();
        Vec3 от = who.getEyePosition();
        Vec3 до = от.add(куда.normalize().scale(даль));
        int верх = мир.getMaxBuildHeight();
        return BlockGetter.traverseBlocks(от, до, CollisionContext.of(who), (тело, клетка) -> {
            if (клетка.getY() < верх && мир.isLoaded(клетка)) {
                BlockState блок = мир.getBlockState(клетка);
                if (сквозной(блок)) {
                    return null;
                }

                BlockHitResult попал = блок.getVisualShape(мир, клетка, тело).clip(от, до, клетка);
                return попал != null ? попал.getLocation().distanceTo(от) : null;
            } else {
                return даль;
            }
        }, тело -> даль);
    }

    static boolean видноКлетку(Entity who, BlockPos где) {
        return видноДоКлетки(who, где, Vec3.atCenterOf(где));
    }

    public static boolean видноВКлетке(Entity who, BlockPos где) {
        Vec3 с = Vec3.atCenterOf(где);
        Vec3[] точки = new Vec3[]{с, с.add(0.0, 0.45, 0.0), с.add(0.45, 0.2, 0.0), с.add(-0.45, 0.2, 0.0), с.add(0.0, 0.2, 0.45), с.add(0.0, 0.2, -0.45)};

        for (Vec3 точка : точки) {
            if (видноДоКлетки(who, где, точка)) {
                return true;
            }
        }

        return false;
    }

    private static boolean видноДоКлетки(Entity who, BlockPos где, Vec3 до) {
        Level мир = who.level();
        Vec3 от = who.getEyePosition();
        if (от.distanceToSqr(до) > 2304.0) {
            return false;
        }

        Boolean заслонило = BlockGetter.traverseBlocks(от, до, CollisionContext.of(who), (тело, клетка) -> {
            if (клетка.equals(где)) {
                return Boolean.FALSE;
            } else {
                BlockState блок = мир.getBlockState(клетка);
                if (сквозной(блок)) {
                    return null;
                } else {
                    return блок.getVisualShape(мир, клетка, тело).clip(от, до, клетка) != null ? Boolean.TRUE : null;
                }
            }
        }, тело -> Boolean.FALSE);
        return !заслонило;
    }

    static Sights.Примета примета(BlockState state) {
        if (state.is(BlockTags.LEAVES)) {
            return Sights.Примета.ЛИСТВА;
        } else if (state.is(Blocks.WATER)) {
            return Sights.Примета.ВОДА;
        } else if (state.getLightEmission() >= 10) {
            return Sights.Примета.СВЕТ;
        } else if (state.is(BlockTags.SMALL_FLOWERS) || state.is(BlockTags.TALL_FLOWERS) || state.is(Blocks.RED_MUSHROOM) || state.is(Blocks.BROWN_MUSHROOM)) {
            return Sights.Примета.ЦВЕТОК;
        } else if (руда(state)) {
            return Sights.Примета.РУДА;
        } else {
            return curious(state) ? Sights.Примета.ВЕЩЬ : null;
        }
    }

    private static boolean руда(BlockState state) {
        return state.is(BlockTags.COAL_ORES)
            || state.is(BlockTags.IRON_ORES)
            || state.is(BlockTags.COPPER_ORES)
            || state.is(BlockTags.GOLD_ORES)
            || state.is(BlockTags.REDSTONE_ORES)
            || state.is(BlockTags.LAPIS_ORES)
            || state.is(BlockTags.DIAMOND_ORES)
            || state.is(BlockTags.EMERALD_ORES)
            || state.is(Blocks.NETHER_QUARTZ_ORE)
            || state.is(Blocks.ANCIENT_DEBRIS);
    }

    static List<Sights.Приметное> приметное(Level level, Entity who, int radius, int height, RandomSource жребий) {
        Sights.Примета[] все = Sights.Примета.values();
        List<List<Sights.Приметное>> по = new ArrayList<>();
        int[] всего = new int[все.length];

        for (int i = 0; i < все.length; i++) {
            по.add(new ArrayList<>());
        }

        BlockPos centre = who.blockPosition();
        int minX = centre.getX() - radius;
        int maxX = centre.getX() + radius;
        int minZ = centre.getZ() - radius;
        int maxZ = centre.getZ() + radius;
        int minY = Math.max(level.getMinBuildHeight(), centre.getY() - height);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, centre.getY() + height);

        for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk != null) {
                    for (int sy = minY >> 4; sy <= maxY >> 4; sy++) {
                        int index = chunk.getSectionIndexFromSectionY(sy);
                        if (index >= 0 && index < chunk.getSections().length) {
                            LevelChunkSection section = chunk.getSection(index);
                            if (!section.hasOnlyAir() && section.maybeHas(state -> примета(state) != null)) {
                                int x0 = Math.max(minX, SectionPos.sectionToBlockCoord(cx));
                                int x1 = Math.min(maxX, SectionPos.sectionToBlockCoord(cx) + 15);
                                int y0 = Math.max(minY, SectionPos.sectionToBlockCoord(sy));
                                int y1 = Math.min(maxY, SectionPos.sectionToBlockCoord(sy) + 15);
                                int z0 = Math.max(minZ, SectionPos.sectionToBlockCoord(cz));
                                int z1 = Math.min(maxZ, SectionPos.sectionToBlockCoord(cz) + 15);

                                for (int y = y0; y <= y1; y++) {
                                    for (int x = x0; x <= x1; x++) {
                                        for (int z = z0; z <= z1; z++) {
                                            Sights.Примета вид = примета(section.getBlockState(x & 15, y & 15, z & 15));
                                            if (вид != null) {
                                                int i = вид.ordinal();
                                                List<Sights.Приметное> взяли = по.get(i);
                                                Sights.Приметное это = new Sights.Приметное(вид, new BlockPos(x, y, z));
                                                всего[i]++;
                                                if (взяли.size() < 12) {
                                                    взяли.add(это);
                                                } else {
                                                    int куда = жребий.nextInt(всего[i]);
                                                    if (куда < 12) {
                                                        взяли.set(куда, это);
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
            }
        }

        List<Sights.Приметное> вышло = new ArrayList<>();

        for (List<Sights.Приметное> взяли : по) {
            вышло.addAll(взяли);
        }

        return вышло;
    }

    static boolean сквозной(BlockState блок) {
        Block b = блок.getBlock();
        return b instanceof TransparentBlock || b instanceof IronBarsBlock || b instanceof FenceBlock || b instanceof FenceGateBlock || b instanceof WallBlock;
    }

    static List<Sights.Thing> around(Level level, Entity who, int radius, int height) {
        List<Sights.Thing> found = new ArrayList<>();
        BlockPos centre = who.blockPosition();
        AABB box = new AABB(centre).inflate(radius, height, radius);

        for (Mob живой : level.getEntitiesOfClass(Mob.class, box, кто -> живое(кто) && !Lines.издалека(кто))) {
            found.add(new Sights.Thing(живой.getType().getDescription().getString(), null, живой));
        }

        int minX = centre.getX() - radius;
        int maxX = centre.getX() + radius;
        int minZ = centre.getZ() - radius;
        int maxZ = centre.getZ() + radius;
        int minY = Math.max(level.getMinBuildHeight(), centre.getY() - height);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, centre.getY() + height);

        for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk != null) {
                    for (int sy = minY >> 4; sy <= maxY >> 4; sy++) {
                        int index = chunk.getSectionIndexFromSectionY(sy);
                        if (index >= 0 && index < chunk.getSections().length) {
                            LevelChunkSection section = chunk.getSection(index);
                            if (!section.hasOnlyAir()
                                && section.maybeHas(Sights::curious)
                                && scan(
                                    section,
                                    found,
                                    Math.max(minX, SectionPos.sectionToBlockCoord(cx)),
                                    Math.min(maxX, SectionPos.sectionToBlockCoord(cx) + 15),
                                    Math.max(minY, SectionPos.sectionToBlockCoord(sy)),
                                    Math.min(maxY, SectionPos.sectionToBlockCoord(sy) + 15),
                                    Math.max(minZ, SectionPos.sectionToBlockCoord(cz)),
                                    Math.min(maxZ, SectionPos.sectionToBlockCoord(cz) + 15)
                                )) {
                                return found;
                            }
                        }
                    }
                }
            }
        }

        return found;
    }

    private static boolean scan(LevelChunkSection section, List<Sights.Thing> found, int x0, int x1, int y0, int y1, int z0, int z1) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    BlockState state = section.getBlockState(x & 15, y & 15, z & 15);
                    if (curious(state)) {
                        found.add(new Sights.Thing(state.getBlock().getName().getString(), new BlockPos(x, y, z), null));
                        if (found.size() >= 256) {
                            return true;
                        }
                    }
                }
            }
        }

        return false;
    }

    static boolean curious(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof AbstractChestBlock
            || block instanceof AbstractFurnaceBlock
            || block instanceof CraftingTableBlock
            || block instanceof BaseTorchBlock) {
            return true;
        } else if (block instanceof BedBlock) {
            return state.getValue(BedBlock.PART) == BedPart.HEAD;
        } else {
            return block instanceof DoorBlock ? state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER : false;
        }
    }

    record Thing(String what, BlockPos cell, Entity animal) {
        Vec3 point() {
            return this.animal != null ? this.animal.getEyePosition() : Vec3.atCenterOf(this.cell);
        }

        BlockPos where() {
            return this.animal != null ? this.animal.blockPosition() : this.cell;
        }

        Object key() {
            return this.animal != null ? this.animal.getUUID() : this.cell;
        }

        boolean still(Entity who, double reach) {
            return this.animal == null || this.animal.isAlive() && !this.animal.isRemoved() && this.animal.distanceTo(who) <= reach;
        }
    }

    enum Примета {
        СВЕТ("на свет"),
        ЦВЕТОК("на цветок"),
        РУДА("на руду"),
        ВЕЩЬ("на вещь"),
        ЛИСТВА("на листву"),
        ВОДА("на воду");

        final String словами;

        Примета(String словами) {
            this.словами = словами;
        }
    }

    record Приметное(Sights.Примета вид, BlockPos где) {
    }
}
