package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class Постройка {
    static final int ПОМНИТ = 512;
    private final List<BlockPos> блоки = new ArrayList<>();

    public void положил(BlockPos где) {
        this.блоки.remove(где);
        this.блоки.add(где.immutable());

        while (this.блоки.size() > 512) {
            this.блоки.remove(0);
        }
    }

    public List<BlockPos> блоки() {
        return Collections.unmodifiableList(this.блоки);
    }

    void забыть(BlockPos где) {
        this.блоки.remove(где);
    }

    static boolean стоит(Level мир, BlockPos где) {
        BlockState s = мир.getBlockState(где);
        return s.is(Blocks.COBBLESTONE) || s.is(Blocks.DIRT);
    }

    public void save(CompoundTag tag) {
        long[] всё = new long[this.блоки.size()];

        for (int i = 0; i < всё.length; i++) {
            всё[i] = this.блоки.get(i).asLong();
        }

        tag.putLongArray("Постройка", всё);
    }

    public void load(CompoundTag tag) {
        this.блоки.clear();

        for (long где : tag.getLongArray("Постройка")) {
            this.блоки.add(BlockPos.of(где));
        }
    }
}
