package net.donila.friend.wood;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedData.Factory;

public final class Chops {
    static final int ПОМНИТ = 5;
    public static final long ПЕРЕРЫВ = 600L;
    private static volatile Chops.Помнит сейчас = new Chops.Помнит();

    private Chops() {
    }

    public static void register() {
        ServerWorldEvents.LOAD.register((сервер, мир) -> {
            if (мир.dimension() == Level.OVERWORLD) {
                сейчас = Chops.Помнит.of(мир);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(сервер -> сейчас = new Chops.Помнит());
        PlayerBlockBreakEvents.AFTER
            .register(
                (мир, игрок, где, что, блок) -> {
                    if (игрок instanceof ServerPlayer кто && мир instanceof ServerLevel сервер && Trees.бревно(что)) {
                        if (листваРядом(сервер, где)) {
                            Chops.Помнит.of(сервер)
                                .рубка(
                                    кто.getUUID(), new Chops.Рубка(сервер.getGameTime(), где.immutable(), что.getBlock(), Axes.ступень(кто.getMainHandItem()))
                                );
                        }
                    }
                }
            );
    }

    static boolean листваРядом(ServerLevel мир, BlockPos где) {
        for (BlockPos p : BlockPos.betweenClosed(где.offset(-2, -1, -2), где.offset(2, 3, 2))) {
            if (Trees.живаяЛиства(мир.getBlockState(p))) {
                return true;
            }
        }

        return false;
    }

    public static Set<Block> породы(ServerLevel мир, UUID кто) {
        Set<Block> породы = new LinkedHashSet<>(Chops.Помнит.of(мир).породы(кто));
        if (кто != null && мир.getPlayerByUUID(кто) instanceof ServerPlayer игрок) {
            for (ItemStack s : игрок.getInventory().items) {
                if (s.is(ItemTags.LOGS) && s.getItem() instanceof BlockItem б) {
                    породы.add(б.getBlock());
                }
            }
        }

        return породы;
    }

    public static long серия(UUID кто) {
        return сейчас.серия(кто);
    }

    public static void забыть(UUID кто) {
        сейчас.забыть(кто);
    }

    public static void рубил(ServerPlayer кто, BlockPos где, Block порода, int топор) {
        Chops.Помнит.of(кто.serverLevel()).рубка(кто.getUUID(), new Chops.Рубка(кто.serverLevel().getGameTime(), где.immutable(), порода, топор));
    }

    public static Chops.Рубка последняя(UUID кто) {
        return сейчас.последняя(кто);
    }

    public static final class Помнит extends SavedData {
        static final Factory<Chops.Помнит> FACTORY = new Factory<>(Chops.Помнит::new, Chops.Помнит::load, null);
        static final String ИМЯ = "mcfriend_chops";
        private final Map<UUID, Deque<ResourceLocation>> породы = new HashMap<>();
        private final Map<UUID, Deque<Chops.Рубка>> рубки = new HashMap<>();
        private final Map<UUID, Long> серии = new HashMap<>();
        static final String РУБКИ = "рубки";
        static final String СЕРИИ = "серии";

        public static Chops.Помнит of(ServerLevel мир) {
            return мир.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "mcfriend_chops");
        }

        void рубка(UUID кто, Chops.Рубка р) {
            Deque<Chops.Рубка> мои = this.рубки.computeIfAbsent(кто, к -> new ArrayDeque<>());
            if (мои.isEmpty() || р.когда() - мои.peekFirst().когда() > 600L) {
                this.серии.put(кто, р.когда());
            }

            мои.addFirst(р);

            while (мои.size() > 40) {
                мои.removeLast();
            }

            this.срубил(кто, р.порода());
            this.setDirty();
        }

        Chops.Рубка последняя(UUID кто) {
            Deque<Chops.Рубка> мои = this.рубки.get(кто);
            return мои != null && !мои.isEmpty() ? мои.peekFirst() : null;
        }

        long серия(UUID кто) {
            return this.серии.getOrDefault(кто, -1L);
        }

        void забыть(UUID кто) {
            boolean было = this.рубки.remove(кто) != null;
            было |= this.серии.remove(кто) != null;
            if (было) {
                this.setDirty();
            }
        }

        void срубил(UUID кто, Block порода) {
            ResourceLocation имя = BuiltInRegistries.BLOCK.getKey(порода);
            Deque<ResourceLocation> мои = this.породы.computeIfAbsent(кто, к -> new ArrayDeque<>());
            if (!имя.equals(мои.peekFirst())) {
                мои.remove(имя);
                мои.addFirst(имя);

                while (мои.size() > 5) {
                    мои.removeLast();
                }

                this.setDirty();
            }
        }

        public List<Block> породы(UUID кто) {
            List<Block> всё = new ArrayList<>();

            for (ResourceLocation имя : this.породы.getOrDefault(кто, new ArrayDeque<>())) {
                BuiltInRegistries.BLOCK.getOptional(имя).ifPresent(всё::add);
            }

            return всё;
        }

        @Override
        public CompoundTag save(CompoundTag tag, Provider registries) {
            for (Entry<UUID, Deque<ResourceLocation>> е : this.породы.entrySet()) {
                ListTag список = new ListTag();

                for (ResourceLocation имя : е.getValue()) {
                    список.add(StringTag.valueOf(имя.toString()));
                }

                tag.put(е.getKey().toString(), список);
            }

            CompoundTag рубки = new CompoundTag();

            for (Entry<UUID, Deque<Chops.Рубка>> е : this.рубки.entrySet()) {
                ListTag список = new ListTag();

                for (Chops.Рубка р : е.getValue()) {
                    CompoundTag одна = new CompoundTag();
                    одна.putLong("когда", р.когда());
                    одна.putLong("где", р.где().asLong());
                    одна.putString("порода", BuiltInRegistries.BLOCK.getKey(р.порода()).toString());
                    одна.putInt("топор", р.топор());
                    список.add(одна);
                }

                рубки.put(е.getKey().toString(), список);
            }

            tag.put("рубки", рубки);
            CompoundTag серии = new CompoundTag();
            this.серии.forEach((кто, с) -> серии.putLong(кто.toString(), с));
            tag.put("серии", серии);
            return tag;
        }

        public static Chops.Помнит load(CompoundTag tag, Provider registries) {
            Chops.Помнит п = new Chops.Помнит();
            CompoundTag рубки = tag.getCompound("рубки");

            for (String кто : рубки.getAllKeys()) {
                try {
                    Deque<Chops.Рубка> мои = new ArrayDeque<>();

                    for (Tag т : рубки.getList(кто, 10)) {
                        CompoundTag одна = (CompoundTag)т;
                        ResourceLocation имя = ResourceLocation.tryParse(одна.getString("порода"));
                        Block порода = имя == null ? null : BuiltInRegistries.BLOCK.getOptional(имя).orElse(null);
                        if (порода != null) {
                            мои.addLast(new Chops.Рубка(одна.getLong("когда"), BlockPos.of(одна.getLong("где")), порода, одна.getInt("топор")));
                        }
                    }

                    п.рубки.put(UUID.fromString(кто), мои);
                } catch (IllegalArgumentException var14) {
                }
            }

            CompoundTag серии = tag.getCompound("серии");

            for (String кто : серии.getAllKeys()) {
                try {
                    п.серии.put(UUID.fromString(кто), серии.getLong(кто));
                } catch (IllegalArgumentException var12) {
                }
            }

            for (String кто : tag.getAllKeys()) {
                try {
                    Deque<ResourceLocation> мои = new ArrayDeque<>();

                    for (Tag т : tag.getList(кто, 8)) {
                        ResourceLocation имя = ResourceLocation.tryParse(т.getAsString());
                        if (имя != null) {
                            мои.addLast(имя);
                        }
                    }

                    п.породы.put(UUID.fromString(кто), мои);
                } catch (IllegalArgumentException var13) {
                }
            }

            return п;
        }
    }

    public record Рубка(long когда, BlockPos где, Block порода, int топор) {
    }
}
