package net.donila.friend.task;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.phys.Vec3;

public final class Печка {
    public static final int ДАЛЬ = 32;
    public static final int БУЛЫЖНИКА = 8;
    static final int ВХОД = 0;
    static final int ТОПЛИВО = 1;
    static final int ВЫХОД = 2;
    static final int УГОЛЬ_ГОРИТ = 1600;
    static final int ДОСКА_ГОРИТ = 300;
    private static final Map<BlockPos, Печка.Сломал> СЛОМАЛ = new HashMap<>();

    private Печка() {
    }

    static AbstractFurnaceBlockEntity тут(ServerLevel мир, BlockPos p) {
        if (p != null && мир.getBlockState(p).is(Blocks.FURNACE)) {
            return мир.getBlockEntity(p) instanceof AbstractFurnaceBlockEntity печь ? печь : null;
        } else {
            return null;
        }
    }

    static int руды(AbstractFurnaceBlockEntity печь) {
        ItemStack s = печь.getItem(0);
        return ЖелезныеВещи.сырьё(s) ? s.getCount() : 0;
    }

    static int слитков(AbstractFurnaceBlockEntity печь) {
        ItemStack s = печь.getItem(2);
        return ЖелезныеВещи.слиток(s) ? s.getCount() : 0;
    }

    static int горит(ServerLevel мир, AbstractFurnaceBlockEntity печь) {
        return печь.saveWithoutMetadata(мир.registryAccess()).getShort("BurnTime");
    }

    static int огня(ServerLevel мир, AbstractFurnaceBlockEntity печь) {
        ItemStack s = печь.getItem(1);
        return горит(мир, печь) + s.getCount() * AbstractFurnaceBlockEntity.getFuel().getOrDefault(s.getItem(), 0);
    }

    static boolean свободна(ServerLevel мир, BlockPos p) {
        AbstractFurnaceBlockEntity печь = тут(мир, p);
        if (печь != null && печь.getItem(0).isEmpty() && печь.getItem(2).isEmpty()) {
            for (Direction d : Direction.values()) {
                if (мир.getBlockState(p.relative(d)).is(Blocks.HOPPER)) {
                    return false;
                }
            }

            return true;
        } else {
            return false;
        }
    }

    static BlockPos свободнаяРядом(ServerLevel мир, BlockPos где, BlockPos кроме) {
        BlockPos лучшая = null;
        double ближе = 1024.0;

        for (int кx = SectionPos.blockToSectionCoord(где.getX() - 32); кx <= SectionPos.blockToSectionCoord(где.getX() + 32); кx++) {
            for (int кz = SectionPos.blockToSectionCoord(где.getZ() - 32); кz <= SectionPos.blockToSectionCoord(где.getZ() + 32); кz++) {
                LevelChunk кусок = мир.getChunkSource().getChunkNow(кx, кz);
                if (кусок != null) {
                    LevelChunkSection[] части = кусок.getSections();

                    for (int ч = 0; ч < части.length; ч++) {
                        LevelChunkSection часть = части[ч];
                        int низЧасти = SectionPos.sectionToBlockCoord(кусок.getMinSection() + ч);
                        if (часть != null && !часть.hasOnlyAir() && Math.abs(низЧасти + 8 - где.getY()) <= 24 && часть.maybeHas(s -> s.is(Blocks.FURNACE))) {
                            for (int x = 0; x < 16; x++) {
                                for (int y = 0; y < 16; y++) {
                                    for (int z = 0; z < 16; z++) {
                                        if (часть.getBlockState(x, y, z).is(Blocks.FURNACE)) {
                                            BlockPos p = new BlockPos(
                                                SectionPos.sectionToBlockCoord(кx) + x, низЧасти + y, SectionPos.sectionToBlockCoord(кz) + z
                                            );
                                            double д = p.distSqr(где);
                                            if (д <= ближе && !p.equals(кроме) && свободна(мир, p)) {
                                                ближе = д;
                                                лучшая = p;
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

        return лучшая;
    }

    static BlockPos выбрать(BoryaEntity who, ServerLevel мир, BlockPos уДома) {
        ЗапасЖелеза ж = who.запасЖелеза();
        if (ж.плавит() != null) {
            return тут(мир, ж.плавит()) != null ? ж.плавит() : null;
        }

        BlockPos своя = ж.печка();
        if (своя != null && мир.isLoaded(своя)) {
            if (тут(мир, своя) == null) {
                ж.печка(null, false);
            } else if (свободна(мир, своя)) {
                return своя;
            }
        }

        return свободнаяРядом(мир, уДома, null);
    }

    static boolean вМешке(BoryaEntity who) {
        return Box.has(who.bag(), s -> s.is(Items.FURNACE));
    }

    static boolean сделать(BoryaEntity who, ServerLevel мир) {
        if (!ДеревянныеВещи.вынутьКамень(who, 8)) {
            return false;
        }

        ItemStack остаток = who.stow(new ItemStack(Items.FURNACE));
        if (!остаток.isEmpty()) {
            who.spawnAtLocation(остаток);
        }

        McFriend.LOGGER.info("Боря: железо — сделал печку из {} булыжника", 8);
        return true;
    }

    static boolean поставить(BoryaEntity who, ServerLevel мир, BlockPos где) {
        if (ДеревянныеВещи.можноПоставить(мир, who, где) && !Toss.take(who.bag(), new ItemStack(Items.FURNACE), 1).isEmpty()) {
            if (!мир.getBlockState(где).isAir()) {
                мир.destroyBlock(где, false, who);
            }

            Direction к = Direction.getNearest(who.getX() - (где.getX() + 0.5), 0.0, who.getZ() - (где.getZ() + 0.5));
            BlockState s = Blocks.FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, к.getAxis().isHorizontal() ? к : Direction.NORTH);
            мир.setBlock(где, s, 3);
            мир.playSound((Player)null, где, s.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
            мир.gameEvent(GameEvent.BLOCK_PLACE, где, Context.of(who, s));
            who.swing(InteractionHand.MAIN_HAND);
            return true;
        } else {
            return false;
        }
    }

    static boolean забрать(BoryaEntity who, ServerLevel мир, BlockPos где) {
        AbstractFurnaceBlockEntity печь = тут(мир, где);
        if (печь != null && печь.isEmpty()) {
            who.swing(InteractionHand.MAIN_HAND);
            мир.destroyBlock(где, false, who);
            ItemStack остаток = who.stow(new ItemStack(Items.FURNACE));
            if (!остаток.isEmpty()) {
                who.spawnAtLocation(остаток);
            }

            return true;
        } else {
            return false;
        }
    }

    static int положитьРуду(BoryaEntity who, AbstractFurnaceBlockEntity печь, int сколько) {
        ItemStack вход = печь.getItem(0);
        if (!вход.isEmpty() && !ЖелезныеВещи.сырьё(вход)) {
            return 0;
        }

        Container мешок = who.bag();
        Item вид = вход.isEmpty() ? чегоБольше(мешок, ЖелезныеВещи::сырьё) : вход.getItem();
        if (вид == null) {
            return 0;
        }

        int место = вход.isEmpty() ? new ItemStack(вид).getMaxStackSize() : вход.getMaxStackSize() - вход.getCount();
        ItemStack взял = Toss.take(мешок, new ItemStack(вид), Math.min(сколько, место));
        if (взял.isEmpty()) {
            return 0;
        }

        if (вход.isEmpty()) {
            печь.setItem(0, взял);
        } else {
            вход.grow(взял.getCount());
            печь.setChanged();
        }

        return взял.getCount();
    }

    private static Item чегоБольше(Container мешок, Predicate<ItemStack> что) {
        Map<Item, Integer> счёт = new HashMap<>();

        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (!s.isEmpty() && что.test(s)) {
                счёт.merge(s.getItem(), s.getCount(), Integer::sum);
            }
        }

        return счёт.entrySet().stream().max(Entry.comparingByValue()).map(Entry::getKey).orElse(null);
    }

    static boolean топить(BoryaEntity who, ServerLevel мир, AbstractFurnaceBlockEntity печь, int руды) {
        int надо = руды * 200 - огня(мир, печь);
        if (надо <= 0) {
            return true;
        }

        Container мешок = who.bag();
        ItemStack топка = печь.getItem(1);
        Item уголь = топка.isEmpty() ? чегоБольше(мешок, ЖелезныеВещи::уголь) : (ЖелезныеВещи.уголь(топка) ? топка.getItem() : null);
        if (уголь != null) {
            надо -= доложить(who, мир, печь, уголь, (надо + 1600 - 1) / 1600) * 1600;
            топка = печь.getItem(1);
        }

        if (надо <= 0) {
            return true;
        }

        if (топка.isEmpty() || ДеревянныеВещи.доска(топка)) {
            int досок = (надо + 300 - 1) / 300;
            ДеревянныеВещи.вДоски(who, мир, досок);
            Item доска = топка.isEmpty() ? чегоБольше(мешок, ДеревянныеВещи::доска) : топка.getItem();
            if (доска != null) {
                надо -= доложить(who, мир, печь, доска, досок) * 300;
            }
        }

        return надо <= 0;
    }

    private static int доложить(BoryaEntity who, ServerLevel мир, AbstractFurnaceBlockEntity печь, Item что, int сколько) {
        ItemStack топка = печь.getItem(1);
        if (!топка.isEmpty() && !топка.is(что)) {
            return 0;
        }

        int место = топка.isEmpty() ? new ItemStack(что).getMaxStackSize() : топка.getMaxStackSize() - топка.getCount();
        ItemStack взял = Toss.take(who.bag(), new ItemStack(что), Math.min(сколько, место));
        if (взял.isEmpty()) {
            return 0;
        }

        if (топка.isEmpty()) {
            печь.setItem(1, взял);
        } else {
            топка.grow(взял.getCount());
            печь.setChanged();
        }

        who.запасЖелеза().положилТопливо(мир, что);
        McFriend.LOGGER.info("Боря: железо — положил в печку топливо: {} × {}", взял.getCount(), что);
        return взял.getCount();
    }

    static boolean естьЧемТопить(BoryaEntity who) {
        return ЖелезныеВещи.угляУНего(who) > 0 || ДеревянныеВещи.вМешке(who).вДосках() > 0;
    }

    static int взятьСлитки(BoryaEntity who, AbstractFurnaceBlockEntity печь, int сколько) {
        ItemStack выход = печь.getItem(2);
        if (ЖелезныеВещи.слиток(выход) && сколько > 0) {
            int n = Math.min(сколько, выход.getCount());
            ItemStack остаток = who.stow(выход.split(n));
            if (!остаток.isEmpty()) {
                выход.grow(остаток.getCount());
            }

            печь.setChanged();
            return n - остаток.getCount();
        } else {
            return 0;
        }
    }

    static void убратьМоё(ServerLevel мир, BlockPos где, int сколько) {
        AbstractFurnaceBlockEntity печь = тут(мир, где);
        if (печь != null) {
            int осталось = сколько;
            ItemStack выход = печь.getItem(2);
            if (ЖелезныеВещи.слиток(выход)) {
                int n = Math.min(осталось, выход.getCount());
                выход.shrink(n);
                осталось -= n;
            }

            ItemStack вход = печь.getItem(0);
            if (осталось > 0 && ЖелезныеВещи.сырьё(вход)) {
                вход.shrink(Math.min(осталось, вход.getCount()));
            }

            печь.setChanged();
        }
    }

    static ServerPlayer ктоУПечки(ServerLevel мир, BlockPos p) {
        Vec3 центр = Vec3.atCenterOf(p);
        ServerPlayer сМеню = null;
        ServerPlayer ближний = null;
        double ближеМеню = 64.0;
        double ближе = 36.0;

        for (ServerPlayer игрок : мир.players()) {
            if (!игрок.isSpectator() && игрок.isAlive()) {
                double д = игрок.distanceToSqr(центр);
                if (игрок.containerMenu instanceof AbstractFurnaceMenu && д <= ближеМеню) {
                    ближеМеню = д;
                    сМеню = игрок;
                }

                if (д <= ближе) {
                    ближе = д;
                    ближний = игрок;
                }
            }
        }

        return сМеню != null ? сМеню : ближний;
    }

    static int отнять(ServerPlayer игрок, ЗапасЖелеза.Что что, Item вещь, int сколько) {
        int осталось = сколько;
        ItemStack вРуке = игрок.containerMenu.getCarried();
        if (подходит(вРуке, что, вещь)) {
            int n = Math.min(осталось, вРуке.getCount());
            вРуке.shrink(n);
            осталось -= n;
        }

        Container инвентарь = игрок.getInventory();

        for (int круг = 0; круг < 2 && осталось > 0; круг++) {
            for (int i = 0; i < инвентарь.getContainerSize() && осталось > 0; i++) {
                ItemStack s = инвентарь.getItem(i);
                boolean годится = круг == 0 ? подходит(s, что, вещь) : что != ЗапасЖелеза.Что.ТОПЛИВО && ЖелезныеВещи.железо(s);
                if (!s.isEmpty() && годится) {
                    int n = Math.min(осталось, s.getCount());
                    s.shrink(n);
                    осталось -= n;
                }
            }
        }

        инвентарь.setChanged();
        игрок.containerMenu.broadcastChanges();
        игрок.inventoryMenu.broadcastChanges();
        return сколько - осталось;
    }

    private static boolean подходит(ItemStack s, ЗапасЖелеза.Что что, Item вещь) {
        if (s.isEmpty()) {
            return false;
        }

        return switch (что) {
            case СЛИТКИ -> ЖелезныеВещи.слиток(s);
            case РУДА -> ЖелезныеВещи.сырьё(s);
            case ТОПЛИВО -> s.is(вещь);
        };
    }

    public static void сломал(Level level, Player игрок, BlockPos где, BlockState что) {
        if (level instanceof ServerLevel мир && что.is(Blocks.FURNACE)) {
            long сейчас = мир.getGameTime();
            СЛОМАЛ.values().removeIf(с -> сейчас - с.когда() > 200L || сейчас < с.когда());
            СЛОМАЛ.put(где.immutable(), new Печка.Сломал(игрок.getUUID(), сейчас));
        }
    }

    static UUID ктоСломал(ServerLevel мир, BlockPos где) {
        Печка.Сломал с = СЛОМАЛ.remove(где);
        return с != null && мир.getGameTime() - с.когда() <= 200L && мир.getGameTime() >= с.когда() ? с.кто() : null;
    }

    private record Сломал(UUID кто, long когда) {
    }
}
