package net.donila.friend.client.okno;

import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.donila.friend.okno.ОкноБориМир;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;

@Environment(EnvType.CLIENT)
public final class МирКопия implements BlockAndTintGetter {
    public static final МирКопия ОН = new МирКопия();
    private final Long2ObjectOpenHashMap<МирКопия.Кусок> куски = new Long2ObjectOpenHashMap<>();
    final LongOpenHashSet грязные = new LongOpenHashSet();
    final LongArrayList убранные = new LongArrayList();
    private final Long2IntOpenHashMap верхи = new Long2IntOpenHashMap();
    private int боря = -1;
    private long последнийГде = Long.MIN_VALUE;
    private МирКопия.Кусок последний;

    private МирКопия() {
    }

    static void принять(ОкноБориМир м) {
        Minecraft игра = Minecraft.getInstance();
        if (игра.level != null && игра.screen instanceof ОкноБориScreen) {
            ОН.взять(м, игра.level.registryAccess().registryOrThrow(Registries.BIOME));
        }
    }

    void взять(ОкноБориМир м, Registry<Biome> места) {
        if (м.боря() != this.боря) {
            this.очистить();
            this.боря = м.боря();
        }

        for (long где : м.убрать()) {
            if (this.куски.remove(где) != null) {
                this.убранные.add(где);
                this.грязные.remove(где);
                this.соседи(где);
            }
        }

        for (ОкноБориМир.Кусок к : м.куски()) {
            LevelChunkSection секция = new LevelChunkSection(места);

            try {
                секция.read(new FriendlyByteBuf(Unpooled.wrappedBuffer(к.блоки())));
            } catch (RuntimeException e) {
                continue;
            }

            this.куски.put(к.где(), new МирКопия.Кусок(секция, слой(к.небо()), слой(к.свет())));
            this.грязные.add(к.где());
            this.соседи(к.где());
        }

        this.последнийГде = Long.MIN_VALUE;
        this.последний = null;
        this.верхи.clear();
    }

    private void соседи(long где) {
        for (Direction d : Direction.values()) {
            long сосед = SectionPos.offset(где, d);
            if (this.куски.containsKey(сосед)) {
                this.грязные.add(сосед);
            }
        }
    }

    private static DataLayer слой(byte[] б) {
        return б.length == 2048 ? new DataLayer(б) : new DataLayer(б.length > 0 ? б[0] & 15 : 0);
    }

    void очистить() {
        this.убранные.addAll(this.куски.keySet());
        this.куски.clear();
        this.грязные.clear();
        this.боря = -1;
        this.верхи.clear();
        this.последнийГде = Long.MIN_VALUE;
        this.последний = null;
    }

    boolean есть(long где) {
        return this.куски.containsKey(где);
    }

    LevelChunkSection секция(long где) {
        МирКопия.Кусок к = this.куски.get(где);
        return к == null ? null : к.блоки;
    }

    private МирКопия.Кусок кусок(int x, int y, int z) {
        long где = SectionPos.asLong(x >> 4, y >> 4, z >> 4);
        if (где != this.последнийГде) {
            this.последний = this.куски.get(где);
            this.последнийГде = где;
        }

        return this.последний;
    }

    int верх(int x, int z) {
        long ключ = (long)x << 32 ^ z & 4294967295L;
        if (this.верхи.containsKey(ключ)) {
            return this.верхи.get(ключ);
        }

        int sx = x >> 4;
        int sz = z >> 4;
        int низ = Integer.MAX_VALUE;
        int верх = Integer.MIN_VALUE;

        for (long где : this.куски.keySet()) {
            if (SectionPos.x(где) == sx && SectionPos.z(где) == sz) {
                низ = Math.min(низ, SectionPos.y(где));
                верх = Math.max(верх, SectionPos.y(где));
            }
        }

        int ответ = низ == Integer.MAX_VALUE ? Integer.MIN_VALUE : низ << 4;

        label51:
        for (int sy = верх; sy >= низ && низ != Integer.MAX_VALUE; sy--) {
            МирКопия.Кусок к = this.куски.get(SectionPos.asLong(sx, sy, sz));
            if (к != null) {
                for (int ly = 15; ly >= 0; ly--) {
                    BlockState блок = к.блоки.getBlockState(x & 15, ly, z & 15);
                    if (блок.blocksMotion() || !блок.getFluidState().isEmpty()) {
                        ответ = (sy << 4) + ly + 1;
                        break label51;
                    }
                }
            }
        }

        this.верхи.put(ключ, ответ);
        return ответ;
    }

    Biome место(int x, int y, int z) {
        МирКопия.Кусок к = this.кусок(x, y, z);
        return к == null ? null : к.блоки.getNoiseBiome((x & 15) >> 2, (y & 15) >> 2, (z & 15) >> 2).value();
    }

    public boolean есть(BlockPos p) {
        return this.кусок(p.getX(), p.getY(), p.getZ()) != null;
    }

    @Override
    public BlockState getBlockState(BlockPos p) {
        МирКопия.Кусок к = this.кусок(p.getX(), p.getY(), p.getZ());
        return к == null ? Blocks.AIR.defaultBlockState() : к.блоки.getBlockState(p.getX() & 15, p.getY() & 15, p.getZ() & 15);
    }

    @Override
    public FluidState getFluidState(BlockPos p) {
        return this.getBlockState(p).getFluidState();
    }

    @Override
    public BlockEntity getBlockEntity(BlockPos p) {
        return null;
    }

    @Override
    public int getHeight() {
        return 4096;
    }

    @Override
    public int getMinBuildHeight() {
        return -2048;
    }

    @Override
    public float getShade(Direction d, boolean тень) {
        if (!тень) {
            return 1.0F;
        }

        return switch (d) {
            case DOWN -> 0.5F;
            case UP -> 1.0F;
            case NORTH, SOUTH -> 0.8F;
            case WEST, EAST -> 0.6F;
        };
    }

    @Override
    public LevelLightEngine getLightEngine() {
        Minecraft игра = Minecraft.getInstance();
        return игра.level != null ? игра.level.getLightEngine() : null;
    }

    @Override
    public int getBrightness(LightLayer слой, BlockPos p) {
        МирКопия.Кусок к = this.кусок(p.getX(), p.getY(), p.getZ());
        if (к == null) {
            return слой == LightLayer.SKY ? 15 : 0;
        } else {
            return (слой == LightLayer.SKY ? к.небо : к.свет).get(p.getX() & 15, p.getY() & 15, p.getZ() & 15);
        }
    }

    @Override
    public int getRawBrightness(BlockPos p, int темнее) {
        return Math.max(this.getBrightness(LightLayer.BLOCK, p), this.getBrightness(LightLayer.SKY, p) - темнее);
    }

    @Override
    public int getBlockTint(BlockPos p, ColorResolver цвет) {
        int r = 0;
        int g = 0;
        int b = 0;
        int n = 0;

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                Biome место = this.место(p.getX() + dx, p.getY(), p.getZ() + dz);
                if (место != null) {
                    int c = цвет.getColor(место, p.getX() + dx, p.getZ() + dz);
                    r += c >> 16 & 0xFF;
                    g += c >> 8 & 0xFF;
                    b += c & 0xFF;
                    n++;
                }
            }
        }

        return n == 0 ? 16777215 : r / n << 16 | g / n << 8 | b / n;
    }

    @Environment(EnvType.CLIENT)
    private record Кусок(LevelChunkSection блоки, DataLayer небо, DataLayer свет) {
    }
}
