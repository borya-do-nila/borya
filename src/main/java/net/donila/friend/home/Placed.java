package net.donila.friend.home;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;

public final class Placed extends SavedData {
    private static final String ИМЯ = "mcfriend_placed";
    public static final Factory<Placed> FACTORY = new Factory<>(Placed::new, Placed::load, null);
    private static final int ПРЕДЕЛ = 16384;
    private final Long2ObjectOpenHashMap<LongOpenHashSet> куски = new Long2ObjectOpenHashMap<>();
    private static int ставит;
    private final LongOpenHashSet выросло = new LongOpenHashSet();
    private long саженецУбран = Long.MIN_VALUE;
    private long саженецКогда = -1L;
    private final LongArrayList свежиеГде = new LongArrayList();
    private final LongArrayList свежиеКогда = new LongArrayList();
    public static final long ПОМНИТ_СВЕЖЕЕ = 6000L;

    public static void ставитНачал() {
        ставит++;
    }

    public static void ставитКончил() {
        if (ставит > 0) {
            ставит--;
        }
    }

    public static void сброс() {
        ставит = 0;
    }

    public static Placed of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "mcfriend_placed");
    }

    public static void сменился(ServerLevel level, BlockPos pos, BlockState было, BlockState стало) {
        if (было.getBlock() != стало.getBlock()) {
            Placed отметки = of(level);
            if (ставит > 0 && !стало.isAir() && !(стало.getBlock() instanceof LiquidBlock)) {
                отметки.отметить(pos);
                отметки.запомнить(pos, level.getGameTime());
            } else {
                if (стало.is(BlockTags.LOGS)
                    && отметки.саженецУбран == pos.asLong()
                    && отметки.саженецКогда == level.getGameTime()
                    && отметки.выросло.add(pos.asLong())) {
                    отметки.setDirty();
                }

                if (!отметки.выросло.isEmpty() && !стало.is(BlockTags.LOGS) && отметки.выросло.remove(pos.asLong())) {
                    отметки.setDirty();
                }

                if (отметки.есть(pos)) {
                    if (было.is(BlockTags.SAPLINGS) && стало.isAir()) {
                        отметки.саженецУбран = pos.asLong();
                        отметки.саженецКогда = level.getGameTime();
                    }

                    if (было.is(BlockTags.SAPLINGS) && стало.is(BlockTags.LOGS) && отметки.выросло.add(pos.asLong())) {
                        отметки.setDirty();
                    }

                    if (стало.isAir()
                        || стало.getBlock() instanceof LiquidBlock
                        || было.getCollisionShape(level, pos).isEmpty()
                        || стало.getCollisionShape(level, pos).isEmpty()) {
                        отметки.снять(pos);
                    }
                }
            }
        }
    }

    public boolean есть(BlockPos pos) {
        LongOpenHashSet клетки = this.куски.get(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4));
        return клетки != null && клетки.contains(pos.asLong());
    }

    public boolean выросло(BlockPos pos) {
        return this.выросло.contains(pos.asLong());
    }

    void запомнить(BlockPos pos, long когда) {
        this.свежиеГде.add(pos.asLong());
        this.свежиеКогда.add(когда);
        int старых = 0;

        while (старых < this.свежиеКогда.size() && когда - this.свежиеКогда.getLong(старых) > 6000L) {
            старых++;
        }

        if (старых > 0) {
            this.свежиеГде.removeElements(0, старых);
            this.свежиеКогда.removeElements(0, старых);
        }
    }

    public List<BlockPos> свежие(BlockPos центр, int радиус, long сЧего) {
        List<BlockPos> найдено = new ArrayList<>();

        for (int i = 0; i < this.свежиеГде.size(); i++) {
            if (this.свежиеКогда.getLong(i) >= сЧего) {
                BlockPos p = BlockPos.of(this.свежиеГде.getLong(i));
                if (Math.abs(p.getX() - центр.getX()) <= радиус && Math.abs(p.getY() - центр.getY()) <= радиус && Math.abs(p.getZ() - центр.getZ()) <= радиус) {
                    найдено.add(p);
                }
            }
        }

        return найдено;
    }

    public boolean естьРядом(BlockPos центр, int радиус) {
        for (int dx = -радиус; dx <= радиус; dx++) {
            for (int dz = -радиус; dz <= радиус; dz++) {
                int x = центр.getX() + dx;
                int z = центр.getZ() + dz;
                LongOpenHashSet клетки = this.куски.get(ChunkPos.asLong(x >> 4, z >> 4));
                if (клетки != null) {
                    for (int dy = -радиус; dy <= радиус; dy++) {
                        if (клетки.contains(BlockPos.asLong(x, центр.getY() + dy, z))) {
                            return true;
                        }
                    }
                }
            }
        }

        return false;
    }

    public void отметить(BlockPos pos) {
        long кусок = ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
        if (this.куски.computeIfAbsent(кусок, к -> new LongOpenHashSet()).add(pos.asLong())) {
            this.setDirty();
        }
    }

    public void снять(BlockPos pos) {
        long кусок = ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
        LongOpenHashSet клетки = this.куски.get(кусок);
        if (клетки != null && клетки.remove(pos.asLong())) {
            if (клетки.isEmpty()) {
                this.куски.remove(кусок);
            }

            this.setDirty();
        }
    }

    public long[] рядом(BlockPos центр, int радиус) {
        LongArrayList найдено = new LongArrayList();
        int кx0 = центр.getX() - радиус >> 4;
        int кx1 = центр.getX() + радиус >> 4;
        int кz0 = центр.getZ() - радиус >> 4;
        int кz1 = центр.getZ() + радиус >> 4;

        for (int кx = кx0; кx <= кx1; кx++) {
            for (int кz = кz0; кz <= кz1; кz++) {
                LongOpenHashSet клетки = this.куски.get(ChunkPos.asLong(кx, кz));
                if (клетки != null) {
                    for (long к : клетки) {
                        if (Math.abs(BlockPos.getX(к) - центр.getX()) <= радиус
                            && Math.abs(BlockPos.getY(к) - центр.getY()) <= радиус
                            && Math.abs(BlockPos.getZ(к) - центр.getZ()) <= радиус) {
                            найдено.add(к);
                            if (найдено.size() >= 16384) {
                                return найдено.toLongArray();
                            }
                        }
                    }
                }
            }
        }

        return найдено.toLongArray();
    }

    @Override
    public CompoundTag save(CompoundTag tag, Provider registries) {
        ListTag список = new ListTag();

        for (LongOpenHashSet клетки : this.куски.values()) {
            список.add(new LongArrayTag(клетки.toLongArray()));
        }

        tag.put("cells", список);
        tag.put("grown", new LongArrayTag(this.выросло.toLongArray()));
        return tag;
    }

    public static Placed load(CompoundTag tag, Provider registries) {
        Placed отметки = new Placed();
        ListTag список = tag.getList("cells", 12);

        for (int i = 0; i < список.size(); i++) {
            for (long к : ((LongArrayTag)список.get(i)).getAsLongArray()) {
                отметки.отметить(BlockPos.of(к));
            }
        }

        for (long к : tag.getLongArray("grown")) {
            отметки.выросло.add(к);
        }

        return отметки;
    }
}
