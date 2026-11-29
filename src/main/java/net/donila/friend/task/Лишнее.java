package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.food.Food;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.phys.Vec3;

public final class Лишнее {
    public static final int РЯД = 9;
    static final double ЕДЫ_СЕБЕ = 10.0;
    static final int ПРОСТОЕ = 0;
    static final int С_ЗВЕРЯ = 1;
    static final int ЗАПАСНОЕ = 2;
    static final int ПРОЧЕЕ = 3;
    static final int НИКОГДА = -1;

    private Лишнее() {
    }

    public static int[] своё(BoryaEntity who) {
        Container мешок = who.bag();
        int[] своё = new int[27];
        List<Integer> еда = new ArrayList<>();

        for (int i = 0; i < 27; i++) {
            ItemStack s = мешок.getItem(i);
            if (!s.isEmpty()) {
                if (твоёИлиНужное(who, s)) {
                    своё[i] = s.getCount();
                } else if (Поесть.можноСамому(s)) {
                    еда.add(i);
                }
            }
        }

        еда.sort((a, b) -> Double.compare(Food.restores(мешок.getItem(a)), Food.restores(мешок.getItem(b))));
        double набрано = 0.0;

        for (int i : еда) {
            if (набрано >= 10.0) {
                break;
            }

            ItemStack s = мешок.getItem(i);
            double даёт = Math.max(0.1, Food.restores(s));
            int надо = Math.min(s.getCount(), (int)Math.ceil((10.0 - набрано) / даёт));
            своё[i] = надо;
            набрано += надо * даёт;
        }

        return своё;
    }

    static boolean твоёИлиНужное(BoryaEntity who, ItemStack s) {
        if (s.is(ItemTags.BEDS)) {
            return true;
        } else if (who.дрова() != null && s.is(ItemTags.LOGS)) {
            return true;
        } else {
            return !ДеревянныеВещи.добыча() || !ДеревянныеВещи.своёДерево(s) && !ЖелезныеВещи.своё(who, s)
                ? who.подЗемлёй().естьТвоя() && ПодЗемлёй.рудное(s)
                : true;
        }
    }

    public static int мест(BoryaEntity who) {
        int[] своё = своё(who);
        int n = 0;

        for (int i = 0; i < 27; i++) {
            if (who.bag().getItem(i).getCount() > своё[i]) {
                n++;
            }
        }

        return n;
    }

    public static boolean забит(BoryaEntity who) {
        for (int i = 0; i < 27; i++) {
            if (who.bag().getItem(i).isEmpty()) {
                return false;
            }
        }

        return true;
    }

    static int ступень(ItemStack s) {
        if (s.has(DataComponents.FOOD) || Ценности.метка(s) != null || s.is(ItemTags.BEDS)) {
            return -1;
        } else if (s.is(Items.GRAVEL)
            || s.is(Items.SAND)
            || s.is(Items.RED_SAND)
            || s.is(Items.FLINT)
            || s.is(ItemTags.SAPLINGS)
            || s.is(Items.STICK)
            || s.is(ItemTags.VILLAGER_PLANTABLE_SEEDS)
            || s.is(Items.WHEAT_SEEDS)
            || МешокБори.блок(s)
            || s.is(Items.COBBLED_DEEPSLATE)
            || s.is(Items.ANDESITE)
            || s.is(Items.DIORITE)
            || s.is(Items.GRANITE)
            || s.is(Items.TUFF)
            || s.is(Items.NETHERRACK)
            || s.is(Items.DEAD_BUSH)
            || s.is(Items.SHORT_GRASS)
            || s.is(Items.FERN)
            || s.is(Items.CLAY_BALL)
            || s.is(Items.STONE)) {
            return 0;
        } else if (s.is(Items.LEATHER) || s.is(Items.FEATHER) || s.is(ItemTags.WOOL)) {
            return 1;
        } else {
            return !(s.getItem() instanceof ArmorItem) && МешокБори.своя(s) < 0 && !s.is(ItemTags.SHOVELS) ? 3 : 2;
        }
    }

    public static ItemStack выкинуть(BoryaEntity who) {
        Container мешок = who.bag();
        int[] своё = своё(who);
        int лучшее = -1;
        int ступеньЛучшего = Integer.MAX_VALUE;

        for (int i = 0; i < 27; i++) {
            ItemStack s = мешок.getItem(i);
            if (!s.isEmpty() && своё[i] <= 0) {
                int с = ступень(s);
                if (с != -1 && (с < ступеньЛучшего || с == ступеньЛучшего && s.getCount() < мешок.getItem(лучшее).getCount())) {
                    лучшее = i;
                    ступеньЛучшего = с;
                }
            }
        }

        if (лучшее < 0) {
            return ItemStack.EMPTY;
        }

        ItemStack что = мешок.getItem(лучшее).copy();
        мешок.setItem(лучшее, ItemStack.EMPTY);
        мешок.setChanged();
        Vec3 взгляд = who.getLookAngle();
        Vec3 вбок = new Vec3(-взгляд.z, 0.0, взгляд.x);
        Vec3 куда = вбок.lengthSqr() < 1.0E-4 ? who.position().add(1.3, 0.0, 0.0) : who.position().add(вбок.normalize().scale(1.3));
        Toss.подНоги(who, что, куда);
        return что;
    }

    public static BlockPos сундук(BoryaEntity who, ServerLevel мир, double даль) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом != null && !(Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > даль + 24.0)) {
            List<ItemStack> лишнее = лишнее(who);
            if (лишнее.isEmpty()) {
                return null;
            }

            int cx = Mth.floor(дом.x());
            int cz = Mth.floor(дом.z());
            BlockPos лучший = null;
            double ближе = даль * даль;

            for (BlockPos p : BlockPos.betweenClosed(cx - 24, дом.низ() - 1, cz - 24, cx + 24, дом.верх() + 1, cz + 24)) {
                if (мир.isLoaded(p) && мир.getBlockState(p).getBlock() instanceof ChestBlock && !Box.trapped(мир, p) && BoryaBed.вДоме(дом, p)) {
                    double d = who.distanceToSqr(Vec3.atCenterOf(p));
                    if (!(d > ближе)) {
                        Container ящик = Box.at(мир, p);
                        if (ящик != null && местоЕсть(ящик, лишнее)) {
                            лучший = p.immutable();
                            ближе = d;
                        }
                    }
                }
            }

            return лучший;
        } else {
            return null;
        }
    }

    static List<ItemStack> лишнее(BoryaEntity who) {
        Container мешок = who.bag();
        int[] своё = своё(who);
        List<ItemStack> всё = new ArrayList<>();

        for (int i = 0; i < 27; i++) {
            ItemStack s = мешок.getItem(i);
            if (s.getCount() > своё[i]) {
                всё.add(s.copyWithCount(s.getCount() - своё[i]));
            }
        }

        return всё;
    }

    static boolean местоЕсть(Container ящик, List<ItemStack> что) {
        for (int i = 0; i < ящик.getContainerSize(); i++) {
            ItemStack там = ящик.getItem(i);

            for (ItemStack s : что) {
                if (там.isEmpty()
                    ? ящик.canPlaceItem(i, s)
                    : ItemStack.isSameItemSameComponents(там, s) && там.getCount() < там.getMaxStackSize() && ящик.canPlaceItem(i, s)) {
                    return true;
                }
            }
        }

        return false;
    }

    public static int положить(BoryaEntity who, Container ящик) {
        Container мешок = who.bag();
        int[] своё = своё(who);
        int положил = 0;

        for (int i = 0; i < 27; i++) {
            ItemStack s = мешок.getItem(i);
            int лишнего = s.getCount() - своё[i];
            if (лишнего > 0) {
                ItemStack часть = s.copyWithCount(лишнего);
                int легло = лишнего - вЯщик(ящик, часть).getCount();
                if (легло > 0) {
                    s.shrink(легло);
                    положил += легло;
                    if (s.isEmpty()) {
                        мешок.setItem(i, ItemStack.EMPTY);
                    }
                }
            }
        }

        мешок.setChanged();
        ящик.setChanged();
        return положил;
    }

    static ItemStack вЯщик(Container ящик, ItemStack s) {
        for (int i = 0; i < ящик.getContainerSize() && !s.isEmpty(); i++) {
            ItemStack там = ящик.getItem(i);
            if (!там.isEmpty() && ItemStack.isSameItemSameComponents(там, s) && там.getCount() < там.getMaxStackSize() && ящик.canPlaceItem(i, s)) {
                int n = Math.min(там.getMaxStackSize() - там.getCount(), s.getCount());
                там.grow(n);
                s.shrink(n);
            }
        }

        for (int i = 0; i < ящик.getContainerSize() && !s.isEmpty(); i++) {
            if (ящик.getItem(i).isEmpty() && ящик.canPlaceItem(i, s)) {
                int n = Math.min(s.getCount(), Math.min(s.getMaxStackSize(), ящик.getMaxStackSize()));
                ящик.setItem(i, s.copyWithCount(n));
                s.shrink(n);
            }
        }

        return s;
    }

    static boolean цел(ServerLevel мир, BlockPos p) {
        return p != null && мир.isLoaded(p) && мир.getBlockState(p).getBlock() instanceof ChestBlock;
    }

    static boolean нужнаДелу(BoryaEntity who, ItemEntity e) {
        ItemStack s = e.getItem();
        return s.has(DataComponents.FOOD) || s.is(ItemTags.LOGS) || ПодЗемлёй.рудное(s) || e.getOwner() == who;
    }
}
