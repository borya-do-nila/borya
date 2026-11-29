package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.skills.OpenSkills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.phys.AABB;

public final class ДеревянныеВещи {
    public static final int ВЕРСТАК_ДАЛЬ = 32;
    public static final int ПОЧТИ = 10;
    public static final int ЗАПАС = 8;
    public static final int ДОСОК_В_БРЕВНЕ = 4;
    public static final int ДОСОК_НА_ВЕРСТАК = 4;
    public static boolean добычаНаСтенде;
    public static boolean каменьНаСтенде;
    private static final boolean СТЕНД = System.getProperty("fabric-api.gametest") != null;
    public static boolean железоНаСтенде;
    public static final int НАБОР_ПАЛОК = 2;
    public static final int НАБОР_ДОСОК = 3;
    public static final double ТЫ_РЯДОМ = 16.0;

    private ДеревянныеВещи() {
    }

    public static List<ДеревянныеВещи.Заказ> деревянные(List<ДеревянныеВещи.Вещь> вещи) {
        return вещи.stream().map(ДеревянныеВещи.Заказ::дерево).toList();
    }

    public static boolean добыча() {
        return добычаНаСтенде || OpenSkills.добыча();
    }

    public static boolean умеет(ДеревянныеВещи.Вещь в) {
        return умеет(в, ДеревянныеВещи.Ступень.ДЕРЕВО);
    }

    public static boolean умеет(ДеревянныеВещи.Вещь в, ДеревянныеВещи.Ступень с) {
        if ((с != ДеревянныеВещи.Ступень.КАМЕНЬ || каменьКакВИгре()) && (с != ДеревянныеВещи.Ступень.ЖЕЛЕЗО || железоКакВИгре())) {
            ItemStack s = new ItemStack(в.предмет(с));
            return в == ДеревянныеВещи.Вещь.МЕЧ ? Снаряжение.умеетМечом(s) : МешокБори.поСилам(s);
        } else {
            return false;
        }
    }

    public static boolean каменьКакВИгре() {
        return !СТЕНД || каменьНаСтенде;
    }

    public static boolean железоКакВИгре() {
        return !СТЕНД || железоНаСтенде;
    }

    public static ДеревянныеВещи.Ступень лучшая(ДеревянныеВещи.Вещь в) {
        if (умеет(в, ДеревянныеВещи.Ступень.КАМЕНЬ)) {
            return ДеревянныеВещи.Ступень.КАМЕНЬ;
        } else {
            return умеет(в, ДеревянныеВещи.Ступень.ДЕРЕВО) ? ДеревянныеВещи.Ступень.ДЕРЕВО : null;
        }
    }

    public static boolean годна(ДеревянныеВещи.Вещь в, ItemStack s) {
        if (в.этоОна(s) && !КиркаХозяйки.спрятана(s)) {
            return в == ДеревянныеВещи.Вещь.МЕЧ ? Снаряжение.умеетМечом(s) : МешокБори.поСилам(s);
        } else {
            return false;
        }
    }

    public static List<ItemStack> мои(BoryaEntity who, ДеревянныеВещи.Вещь в) {
        List<ItemStack> мои = new ArrayList<>();

        for (ItemStack s : new ItemStack[]{who.getMainHandItem(), who.getOffhandItem()}) {
            if (годна(в, s)) {
                мои.add(s);
            }
        }

        Container мешок = who.bag();

        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (годна(в, s)) {
                мои.add(s);
            }
        }

        return мои;
    }

    static int вес(ДеревянныеВещи.Вещь в, ItemStack s) {
        return в == ДеревянныеВещи.Вещь.МЕЧ ? Снаряжение.ступеньМеча(s) : МешокБори.весИнструмента(s);
    }

    public static boolean хужеДеревянной(ДеревянныеВещи.Вещь в, List<ItemStack> мои) {
        return хуже(в, мои, ДеревянныеВещи.Ступень.ДЕРЕВО);
    }

    public static boolean хуже(ДеревянныеВещи.Вещь в, List<ItemStack> мои, ДеревянныеВещи.Ступень с) {
        ItemStack новая = new ItemStack(в.предмет(с));
        if (в == ДеревянныеВещи.Вещь.МЕЧ) {
            int лучший = мои.stream().mapToInt(Снаряжение::ступеньМеча).max().orElse(Integer.MIN_VALUE);
            return лучший < Снаряжение.ступеньМеча(новая);
        } else {
            int лучшая = мои.stream().mapToInt(s -> вес(в, s)).max().orElse(Integer.MIN_VALUE);
            return лучшая < вес(в, новая);
        }
    }

    public static boolean почтиСломана(ItemStack s) {
        return s.isDamageableItem() && s.getMaxDamage() - s.getDamageValue() < 10;
    }

    public static boolean нужна(BoryaEntity who, ДеревянныеВещи.Вещь в) {
        return какаяНужна(who, в) != null;
    }

    public static ДеревянныеВещи.Ступень какаяНужна(BoryaEntity who, ДеревянныеВещи.Вещь в) {
        ДеревянныеВещи.Ступень лучшая = лучшая(в);
        if (ЖелезныеВещи.нужнаЖелезная(who, в) && ЖелезныеВещи.цель(who, в)) {
            return ДеревянныеВещи.Ступень.ЖЕЛЕЗО;
        } else if (лучшая == null) {
            return null;
        } else {
            List<ItemStack> мои = мои(who, в);
            if (мои.isEmpty()) {
                return лучшая;
            } else {
                return !хуже(в, мои, лучшая) && !мои.stream().allMatch(ДеревянныеВещи::почтиСломана) ? null : лучшая;
            }
        }
    }

    public static List<ДеревянныеВещи.Заказ> нужны(BoryaEntity who) {
        return добыча() ? нужныВсегда(who) : new ArrayList<>();
    }

    public static List<ДеревянныеВещи.Заказ> нужныВсегда(BoryaEntity who) {
        List<ДеревянныеВещи.Заказ> список = new ArrayList<>();

        for (ДеревянныеВещи.Вещь в : ДеревянныеВещи.Вещь.values()) {
            ДеревянныеВещи.Ступень с = какаяНужна(who, в);
            if (с != null) {
                список.add(new ДеревянныеВещи.Заказ(в, с));
            }
        }

        return список;
    }

    public static boolean камень(ItemStack s) {
        return s.is(ItemTags.STONE_TOOL_MATERIALS);
    }

    public static int камняУНего(BoryaEntity who) {
        ItemStack рука = who.getMainHandItem();
        return Box.count(who.bag(), ДеревянныеВещи::камень) + (камень(рука) ? рука.getCount() : 0);
    }

    public static int камняВСундуках(BoryaEntity who, ServerLevel мир) {
        int всего = 0;

        for (BlockPos p : сундукиДома(who, мир)) {
            Container ящик = Box.at(мир, p);
            if (ящик != null) {
                всего += Box.count(ящик, ДеревянныеВещи::камень);
            }
        }

        return всего;
    }

    public static int камняНа(List<ДеревянныеВещи.Заказ> заказы) {
        return заказы.stream().mapToInt(ДеревянныеВещи.Заказ::камня).sum();
    }

    public static List<ДеревянныеВещи.Заказ> каменные(List<ДеревянныеВещи.Заказ> заказы) {
        return заказы.stream().filter(з -> з.ступень() == ДеревянныеВещи.Ступень.КАМЕНЬ).toList();
    }

    public static boolean добудетСам(BoryaEntity who, ServerLevel мир, ДеревянныеВещи.Ступень с) {
        return с != ДеревянныеВещи.Ступень.КАМЕНЬ || Кирка.ступеньКирки() >= 1 && !who.запасДерева().камняНет(мир);
    }

    public static ДеревянныеВещи.Заказ сейчас(BoryaEntity who, ServerLevel мир, ДеревянныеВещи.Заказ цель, int камняЕсть) {
        if (цель.ступень() == ДеревянныеВещи.Ступень.ЖЕЛЕЗО) {
            return ЖелезныеВещи.сейчас(who, мир, цель.вещь()) ? цель : null;
        }

        if (цель.ступень() != ДеревянныеВещи.Ступень.ДЕРЕВО && камняЕсть < цель.камня()) {
            if (мои(who, цель.вещь()).isEmpty() && умеет(цель.вещь(), ДеревянныеВещи.Ступень.ДЕРЕВО)) {
                boolean средство = цель.вещь() == цель.ступень().средство;
                return !средство && добудетСам(who, мир, цель.ступень()) ? null : ДеревянныеВещи.Заказ.дерево(цель.вещь());
            } else {
                return null;
            }
        } else {
            return цель;
        }
    }

    public static List<ДеревянныеВещи.Заказ> сделаетИз(BoryaEntity who, ServerLevel мир, List<ДеревянныеВещи.Заказ> нужны, int камняЕсть) {
        List<ДеревянныеВещи.Заказ> сделает = new ArrayList<>();
        int камня = камняЕсть;

        for (ДеревянныеВещи.Заказ з : нужны) {
            ДеревянныеВещи.Заказ с = сейчас(who, мир, з, камня);
            if (с != null) {
                камня -= с.камня();
                сделает.add(с);
            }
        }

        return сделает;
    }

    public static ДеревянныеВещи.Заказ топорСейчас(BoryaEntity who, ServerLevel мир) {
        ДеревянныеВещи.Ступень с = лучшая(ДеревянныеВещи.Вещь.ТОПОР);
        return с == null ? null : сейчас(who, мир, new ДеревянныеВещи.Заказ(ДеревянныеВещи.Вещь.ТОПОР, с), камняУНего(who));
    }

    public static List<ДеревянныеВещи.Заказ> ждутКамня(List<ДеревянныеВещи.Заказ> нужны, int камняЕсть) {
        List<ДеревянныеВещи.Заказ> ждут = new ArrayList<>();
        int камня = камняЕсть;

        for (ДеревянныеВещи.Заказ з : нужны) {
            if (з.ступень() == ДеревянныеВещи.Ступень.КАМЕНЬ) {
                if (камня >= з.камня()) {
                    камня -= з.камня();
                } else {
                    ждут.add(з);
                }
            }
        }

        return ждут;
    }

    public static List<ДеревянныеВещи.Заказ> наДерево(BoryaEntity who, ServerLevel мир) {
        List<ДеревянныеВещи.Заказ> нужны = нужны(who);
        if (каменные(нужны).isEmpty()) {
            return нужны;
        }

        int камня = камняУНего(who) + (who.дом().дом() == null ? 0 : камняВСундуках(who, мир));
        List<ДеревянныеВещи.Заказ> всё = new ArrayList<>(сделаетИз(who, мир, нужны, камня));

        for (ДеревянныеВещи.Заказ з : ждутКамня(нужны, камня)) {
            if (!всё.contains(з)) {
                всё.add(з);
            }
        }

        return всё;
    }

    static boolean вынутьКамень(BoryaEntity who, int сколько) {
        if (камняУНего(who) < сколько) {
            return false;
        }

        Container мешок = who.bag();
        int осталось = сколько;

        for (int i = 0; i < мешок.getContainerSize() && осталось > 0; i++) {
            ItemStack s = мешок.getItem(i);
            if (камень(s)) {
                int взял = Math.min(осталось, s.getCount());
                s.shrink(взял);
                осталось -= взял;
                if (s.isEmpty()) {
                    мешок.setItem(i, ItemStack.EMPTY);
                }
            }
        }

        мешок.setChanged();
        ItemStack рука = who.getMainHandItem();
        if (осталось > 0 && камень(рука)) {
            рука.shrink(Math.min(осталось, рука.getCount()));
        }

        return true;
    }

    public static boolean наборНужен() {
        return добыча() && каменьКакВИгре() && Кирка.ступеньКирки() >= 1;
    }

    public static boolean наборСДосками() {
        return наборНужен() && Кирка.ступеньКирки() < 2;
    }

    public static boolean наборПолон(BoryaEntity who) {
        return !наборНужен()
            || верстакВМешке(who) && Box.count(who.bag(), ДеревянныеВещи::палка) >= 2 && (!наборСДосками() || Box.count(who.bag(), ДеревянныеВещи::доска) >= 3);
    }

    public static int досокНаНабор(BoryaEntity who) {
        if (!наборНужен()) {
            return 0;
        }

        int досок = верстакВМешке(who) ? 0 : 4;
        if (Box.count(who.bag(), ДеревянныеВещи::палка) < 2) {
            досок += 2;
        }

        if (наборСДосками()) {
            досок += Math.max(0, 3 - Box.count(who.bag(), ДеревянныеВещи::доска));
        }

        return досок;
    }

    public static boolean собратьНабор(BoryaEntity who, ServerLevel мир) {
        if (!наборНужен()) {
            return true;
        }

        if (!верстакВМешке(who) && !сделатьВерстак(who, мир)) {
            return false;
        }

        if (!вПалки(who, мир, 2, наборСДосками() ? 3 : 0)) {
            return false;
        }

        if (наборСДосками()) {
            вДоски(who, мир, 3);
        }

        return наборПолон(who);
    }

    public static boolean бревно(ItemStack s) {
        return s.is(ItemTags.LOGS);
    }

    public static boolean доска(ItemStack s) {
        return s.is(ItemTags.PLANKS);
    }

    public static boolean палка(ItemStack s) {
        return s.is(Items.STICK);
    }

    public static boolean дерево(ItemStack s) {
        return бревно(s) || доска(s) || палка(s);
    }

    public static boolean своёДерево(ItemStack s) {
        return дерево(s) || s.is(Items.CRAFTING_TABLE);
    }

    public static ДеревянныеВещи.Дерево вЯщике(Container ящик) {
        return new ДеревянныеВещи.Дерево(
            Box.count(ящик, ДеревянныеВещи::бревно), Box.count(ящик, ДеревянныеВещи::доска), Box.count(ящик, ДеревянныеВещи::палка)
        );
    }

    public static ДеревянныеВещи.Дерево вМешке(BoryaEntity who) {
        return вЯщике(who.bag());
    }

    public static int досокНа(List<ДеревянныеВещи.Заказ> вещи, boolean верстак, int палокЕсть) {
        int досок = 0;
        int палок = 0;

        for (ДеревянныеВещи.Заказ з : вещи) {
            досок += з.досок();
            палок += з.палок();
        }

        int палокДелать = Math.max(0, палок - палокЕсть);
        досок += 2 * ((палокДелать + 3) / 4);
        return досок + (верстак ? 4 : 0);
    }

    public static boolean хватит(ДеревянныеВещи.Дерево есть, List<ДеревянныеВещи.Заказ> вещи, boolean верстак) {
        return есть.вДосках() >= досокНа(вещи, верстак, есть.палок());
    }

    public static int брёвенНеХватает(ДеревянныеВещи.Дерево есть, List<ДеревянныеВещи.Заказ> вещи, boolean верстак) {
        int нет = досокНа(вещи, верстак, есть.палок()) - есть.вДосках();
        return нет <= 0 ? 0 : (нет + 4 - 1) / 4;
    }

    public static ДеревянныеВещи.Дерево своё(BoryaEntity who, ServerLevel мир, int неЕго) {
        ДеревянныеВещи.Дерево мешок = вМешке(who);
        ДеревянныеВещи.Дерево есть = new ДеревянныеВещи.Дерево(Math.max(0, мешок.брёвен() - неЕго), мешок.досок(), мешок.палок());
        return who.дом().дом() == null ? есть : есть.плюс(вСундуках(who, мир));
    }

    public static boolean верстакЕсть(BoryaEntity who, ServerLevel мир) {
        HomeMemory.Дом дом = who.дом().дом();
        BlockPos где = дом == null ? who.blockPosition() : BlockPos.containing(дом.x(), дом.низ(), дом.z());
        return верстакРядом(мир, где) != null || верстакВМешке(who);
    }

    public static int брёвенСебе(BoryaEntity who, ServerLevel мир, List<ДеревянныеВещи.Заказ> нужны, int неЕго) {
        ДеревянныеВещи.Дерево есть = своё(who, мир, неЕго);
        int нет = досокНа(нужны, !верстакЕсть(who, мир), есть.палок()) + досокНаНабор(who) + 32 - есть.вДосках();
        return нет <= 0 ? 0 : (нет + 4 - 1) / 4;
    }

    public static List<BlockPos> сундукиДома(BoryaEntity who, ServerLevel мир) {
        HomeMemory.Дом дом = who.дом().дом();
        List<BlockPos> сундуки = new ArrayList<>();
        if (дом == null) {
            return сундуки;
        }

        int cx = (int)Math.floor(дом.x());
        int cz = (int)Math.floor(дом.z());

        for (int кx = SectionPos.blockToSectionCoord(cx - 24); кx <= SectionPos.blockToSectionCoord(cx + 24); кx++) {
            for (int кz = SectionPos.blockToSectionCoord(cz - 24); кz <= SectionPos.blockToSectionCoord(cz + 24); кz++) {
                LevelChunk кусок = мир.getChunkSource().getChunkNow(кx, кz);
                if (кусок != null) {
                    for (BlockEntity be : кусок.getBlockEntities().values()) {
                        BlockPos p = be.getBlockPos();
                        if (be instanceof ChestBlockEntity
                            && Math.abs(p.getX() - cx) <= 24
                            && Math.abs(p.getZ() - cz) <= 24
                            && p.getY() >= дом.низ() - 1
                            && p.getY() <= дом.верх() + 1
                            && BoryaBed.вДоме(дом, p)
                            && !Box.trapped(мир, p)) {
                            сундуки.add(p.immutable());
                        }
                    }
                }
            }
        }

        сундуки.sort(Comparator.comparingDouble(px -> px.distToCenterSqr(who.position())));
        return сундуки;
    }

    public static ДеревянныеВещи.Дерево вСундуках(BoryaEntity who, ServerLevel мир) {
        ДеревянныеВещи.Дерево всего = new ДеревянныеВещи.Дерево(0, 0, 0);

        for (BlockPos p : сундукиДома(who, мир)) {
            Container ящик = Box.at(мир, p);
            if (ящик != null) {
                всего = всего.плюс(вЯщике(ящик));
            }
        }

        return всего;
    }

    public static BlockPos сундукС(BoryaEntity who, ServerLevel мир, Predicate<ItemStack> что) {
        for (BlockPos p : сундукиДома(who, мир)) {
            Container ящик = Box.at(мир, p);
            if (ящик != null && Box.has(ящик, что)) {
                return p;
            }
        }

        return null;
    }

    public static BlockPos сундукКуда(BoryaEntity who, ServerLevel мир, Predicate<ItemStack> что) {
        Container мешок = who.bag();

        for (BlockPos p : сундукиДома(who, мир)) {
            Container ящик = Box.at(мир, p);
            if (ящик != null) {
                for (int i = 0; i < мешок.getContainerSize(); i++) {
                    ItemStack s = мешок.getItem(i);
                    if (что.test(s) && влезет(ящик, s)) {
                        return p;
                    }
                }
            }
        }

        return null;
    }

    private static boolean влезет(Container ящик, ItemStack s) {
        for (int i = 0; i < ящик.getContainerSize(); i++) {
            ItemStack там = ящик.getItem(i);
            if (там.isEmpty() && ящик.canPlaceItem(i, s) || ItemStack.isSameItemSameComponents(там, s) && там.getCount() < там.getMaxStackSize()) {
                return true;
            }
        }

        return false;
    }

    public static ItemStack готоваяВ(Container ящик, ДеревянныеВещи.Вещь в, List<ItemStack> мои, ДеревянныеВещи.Ступень нужна) {
        ItemStack лучшая = готоваяВ(ящик, в, мои);
        if (нужна != null && !лучшая.isEmpty()) {
            return хуже(в, List.of(лучшая), нужна) ? ItemStack.EMPTY : лучшая;
        } else {
            return лучшая;
        }
    }

    public static ItemStack готоваяВ(Container ящик, ДеревянныеВещи.Вещь в, List<ItemStack> мои) {
        int лучшаяМоя = мои.stream().filter(sx -> !почтиСломана(sx)).mapToInt(sx -> вес(в, sx)).max().orElse(Integer.MIN_VALUE);
        ItemStack лучшая = ItemStack.EMPTY;

        for (int i = 0; i < ящик.getContainerSize(); i++) {
            ItemStack s = ящик.getItem(i);
            if (годна(в, s) && !почтиСломана(s) && вес(в, s) > лучшаяМоя && (лучшая.isEmpty() || вес(в, s) > вес(в, лучшая))) {
                лучшая = s;
            }
        }

        return лучшая;
    }

    public static BlockPos верстакРядом(ServerLevel мир, BlockPos где) {
        BlockPos лучший = null;
        double ближе = 1024.0;
        int даль = 32;

        for (int кx = SectionPos.blockToSectionCoord(где.getX() - даль); кx <= SectionPos.blockToSectionCoord(где.getX() + даль); кx++) {
            for (int кz = SectionPos.blockToSectionCoord(где.getZ() - даль); кz <= SectionPos.blockToSectionCoord(где.getZ() + даль); кz++) {
                LevelChunk кусок = мир.getChunkSource().getChunkNow(кx, кz);
                if (кусок != null) {
                    LevelChunkSection[] части = кусок.getSections();

                    for (int ч = 0; ч < части.length; ч++) {
                        LevelChunkSection часть = части[ч];
                        int низЧасти = SectionPos.sectionToBlockCoord(кусок.getMinSection() + ч);
                        if (часть != null
                            && !часть.hasOnlyAir()
                            && Math.abs(низЧасти + 8 - где.getY()) <= 24
                            && часть.maybeHas(s -> s.is(Blocks.CRAFTING_TABLE))) {
                            for (int x = 0; x < 16; x++) {
                                for (int y = 0; y < 16; y++) {
                                    for (int z = 0; z < 16; z++) {
                                        if (часть.getBlockState(x, y, z).is(Blocks.CRAFTING_TABLE)) {
                                            BlockPos p = new BlockPos(
                                                SectionPos.sectionToBlockCoord(кx) + x, низЧасти + y, SectionPos.sectionToBlockCoord(кz) + z
                                            );
                                            double д = p.distSqr(где);
                                            if (д <= ближе) {
                                                ближе = д;
                                                лучший = p;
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

        return лучший;
    }

    public static boolean верстакВМешке(BoryaEntity who) {
        return Box.has(who.bag(), s -> s.is(Items.CRAFTING_TABLE));
    }

    public static BlockPos гдеПоставить(ServerLevel мир, BoryaEntity who, BlockPos около) {
        BlockPos лучшее = null;
        double лучше = Double.MAX_VALUE;

        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos p = около.offset(dx, dy, dz);
                    double д = Math.abs(Math.hypot(dx, dz) - 1.5) + Math.abs(dy) * 0.7;
                    if (!(д >= лучше) && можноПоставить(мир, who, p)) {
                        лучше = д;
                        лучшее = p.immutable();
                    }
                }
            }
        }

        return лучшее;
    }

    public static boolean можноПоставить(ServerLevel мир, BoryaEntity who, BlockPos p) {
        BlockState там = мир.getBlockState(p);
        if (там.canBeReplaced() && там.getFluidState().isEmpty() && мир.getBlockState(p.below()).isFaceSturdy(мир, p.below(), Direction.UP)) {
            AABB клетка = new AABB(p);
            if (who.getBoundingBox().intersects(клетка)) {
                return false;
            }

            for (Player игрок : мир.players()) {
                if (игрок.getBoundingBox().intersects(клетка)) {
                    return false;
                }
            }

            return true;
        } else {
            return false;
        }
    }

    public static BlockPos гдеВстать(ServerLevel мир, BoryaEntity who, BlockPos верстак) {
        BlockPos лучшее = null;
        double лучше = Double.MAX_VALUE;

        for (Direction сторона : Plane.HORIZONTAL) {
            for (int dy = -1; dy <= 1; dy++) {
                BlockPos p = верстак.relative(сторона).above(dy);
                if (мир.getBlockState(p).getCollisionShape(мир, p).isEmpty()
                    && мир.getBlockState(p.above()).getCollisionShape(мир, p.above()).isEmpty()
                    && мир.getBlockState(p).getFluidState().isEmpty()
                    && мир.getBlockState(p.below()).isFaceSturdy(мир, p.below(), Direction.UP)) {
                    double д = p.distToCenterSqr(who.position());
                    if (д < лучше) {
                        лучше = д;
                        лучшее = p.immutable();
                    }
                }
            }
        }

        return лучшее != null ? лучшее : верстак;
    }

    public static boolean поставитьВерстак(BoryaEntity who, ServerLevel мир, BlockPos где) {
        if (можноПоставить(мир, who, где) && !Toss.take(who.bag(), new ItemStack(Items.CRAFTING_TABLE), 1).isEmpty()) {
            if (!мир.getBlockState(где).isAir()) {
                мир.destroyBlock(где, false, who);
            }

            BlockState s = Blocks.CRAFTING_TABLE.defaultBlockState();
            мир.setBlock(где, s, 3);
            мир.playSound((Player)null, где, s.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
            мир.gameEvent(GameEvent.BLOCK_PLACE, где, Context.of(who, s));
            who.swing(InteractionHand.MAIN_HAND);
            return true;
        } else {
            return false;
        }
    }

    public static boolean забратьВерстак(BoryaEntity who, ServerLevel мир, BlockPos где) {
        if (где != null && мир.getBlockState(где).is(Blocks.CRAFTING_TABLE)) {
            who.swing(InteractionHand.MAIN_HAND);
            мир.destroyBlock(где, false, who);
            ItemStack остаток = who.stow(new ItemStack(Items.CRAFTING_TABLE));
            if (!остаток.isEmpty()) {
                who.spawnAtLocation(остаток);
            }

            return true;
        } else {
            return false;
        }
    }

    static ItemStack доскиИз(ServerLevel мир, ItemStack бревно) {
        CraftingInput вход = CraftingInput.of(1, 1, List.of(бревно.copyWithCount(1)));
        return мир.getRecipeManager()
            .getRecipeFor(RecipeType.CRAFTING, вход, мир)
            .map(р -> р.value().assemble(вход, мир.registryAccess()))
            .filter(ДеревянныеВещи::доска)
            .orElse(ItemStack.EMPTY);
    }

    static int вДоски(BoryaEntity who, ServerLevel мир, int надо) {
        Container мешок = who.bag();
        int ушло = 0;

        for (int i = 0; i < мешок.getContainerSize() && Box.count(мешок, ДеревянныеВещи::доска) < надо; i++) {
            for (ItemStack s = мешок.getItem(i); бревно(s) && Box.count(мешок, ДеревянныеВещи::доска) < надо; ушло++) {
                ItemStack доски = доскиИз(мир, s);
                if (!доски.isEmpty()) {
                    s.shrink(1);
                    if (s.isEmpty()) {
                        мешок.setItem(i, ItemStack.EMPTY);
                    }

                    мешок.setChanged();
                    ItemStack остаток = who.stow(доски);
                    if (!остаток.isEmpty()) {
                        who.spawnAtLocation(остаток);
                    }
                    continue;
                }
            }
        }

        return ушло;
    }

    static boolean вынуть(BoryaEntity who, Predicate<ItemStack> что, int сколько) {
        Container мешок = who.bag();
        if (Box.count(мешок, что) < сколько) {
            return false;
        }

        int осталось = сколько;

        for (int i = 0; i < мешок.getContainerSize() && осталось > 0; i++) {
            ItemStack s = мешок.getItem(i);
            if (что.test(s)) {
                int взял = Math.min(осталось, s.getCount());
                s.shrink(взял);
                осталось -= взял;
                if (s.isEmpty()) {
                    мешок.setItem(i, ItemStack.EMPTY);
                }
            }
        }

        мешок.setChanged();
        return true;
    }

    static boolean вПалки(BoryaEntity who, ServerLevel мир, int надо, int досокОставить) {
        while (Box.count(who.bag(), ДеревянныеВещи::палка) < надо) {
            вДоски(who, мир, досокОставить + 2);
            if (!вынуть(who, ДеревянныеВещи::доска, 2)) {
                return false;
            }

            ItemStack остаток = who.stow(new ItemStack(Items.STICK, 4));
            if (!остаток.isEmpty()) {
                who.spawnAtLocation(остаток);
            }
        }

        return true;
    }

    public static ItemStack сделать(BoryaEntity who, ServerLevel мир, ДеревянныеВещи.Заказ з) {
        ДеревянныеВещи.Вещь в = з.вещь();
        if (!хватит(вМешке(who), List.of(з), false) || камняУНего(who) < з.камня()) {
            return ItemStack.EMPTY;
        }

        if (!вПалки(who, мир, з.палок(), з.досок())) {
            return ItemStack.EMPTY;
        }

        if (з.ступень() == ДеревянныеВещи.Ступень.ЖЕЛЕЗО) {
            if (ЖелезныеВещи.слитковУНего(who) < з.железа() || !вынуть(who, ДеревянныеВещи::палка, з.палок())) {
                return ItemStack.EMPTY;
            } else if (!ЖелезныеВещи.вынутьСлитки(who, з.железа())) {
                who.stow(new ItemStack(Items.STICK, з.палок()));
                return ItemStack.EMPTY;
            } else {
                return new ItemStack(в.железная);
            }
        } else if (з.ступень() != ДеревянныеВещи.Ступень.КАМЕНЬ) {
            вДоски(who, мир, в.досок);
            if (!вынуть(who, ДеревянныеВещи::палка, в.палок)) {
                return ItemStack.EMPTY;
            } else if (!вынуть(who, ДеревянныеВещи::доска, в.досок)) {
                who.stow(new ItemStack(Items.STICK, в.палок));
                return ItemStack.EMPTY;
            } else {
                return new ItemStack(в.деревянная);
            }
        } else if (!вынуть(who, ДеревянныеВещи::палка, з.палок())) {
            return ItemStack.EMPTY;
        } else if (!вынутьКамень(who, з.камня())) {
            who.stow(new ItemStack(Items.STICK, з.палок()));
            return ItemStack.EMPTY;
        } else {
            return new ItemStack(в.каменная);
        }
    }

    public static boolean сделатьВерстак(BoryaEntity who, ServerLevel мир) {
        вДоски(who, мир, 4);
        if (!вынуть(who, ДеревянныеВещи::доска, 4)) {
            return false;
        }

        ItemStack остаток = who.stow(new ItemStack(Items.CRAFTING_TABLE));
        if (!остаток.isEmpty()) {
            who.spawnAtLocation(остаток);
        }

        return true;
    }

    public static int брёвенВМешке(BoryaEntity who) {
        return Box.count(who.bag(), ДеревянныеВещи::бревно);
    }

    public static Player тыРядом(BoryaEntity who) {
        Player ты = who.level().getNearestPlayer(who, 16.0);
        return ты != null && !ты.isSpectator() && ты.isAlive() ? ты : null;
    }

    public enum Вещь {
        МЕЧ(Items.WOODEN_SWORD, Items.STONE_SWORD, Items.IRON_SWORD, 31, 2, 1, "деревянный меч", "каменный меч", "железный меч", "делает меч"),
        КИРКА(Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE, 27, 3, 2, "деревянная кирка", "каменная кирка", "железная кирка", "делает кирку"),
        ТОПОР(Items.WOODEN_AXE, Items.STONE_AXE, Items.IRON_AXE, 28, 3, 2, "деревянный топор", "каменный топор", "железный топор", "делает топор"),
        ЛОПАТА(Items.WOODEN_SHOVEL, Items.STONE_SHOVEL, Items.IRON_SHOVEL, 29, 1, 2, "деревянная лопата", "каменная лопата", "железная лопата", "делает лопату"),
        МОТЫГА(Items.WOODEN_HOE, Items.STONE_HOE, Items.IRON_HOE, 30, 2, 2, "деревянная мотыга", "каменная мотыга", "железная мотыга", "делает мотыгу");

        public final Item деревянная;
        public final Item каменная;
        public final Item железная;
        public final int ячейка;
        public final int досок;
        public final int палок;
        public final String имя;
        public final String имяКаменной;
        public final String имяЖелезной;
        public final String дело;

        Вещь(Item деревянная, Item каменная, Item железная, int ячейка, int досок, int палок, String имя, String имяКаменной, String имяЖелезной, String дело) {
            this.деревянная = деревянная;
            this.каменная = каменная;
            this.железная = железная;
            this.имяЖелезной = имяЖелезной;
            this.ячейка = ячейка;
            this.досок = досок;
            this.палок = палок;
            this.имя = имя;
            this.имяКаменной = имяКаменной;
            this.дело = дело;
        }

        public Item предмет(ДеревянныеВещи.Ступень с) {
            return с == ДеревянныеВещи.Ступень.ЖЕЛЕЗО ? this.железная : (с == ДеревянныеВещи.Ступень.КАМЕНЬ ? this.каменная : this.деревянная);
        }

        public String имя(ДеревянныеВещи.Ступень с) {
            return с == ДеревянныеВещи.Ступень.ЖЕЛЕЗО ? this.имяЖелезной : (с == ДеревянныеВещи.Ступень.КАМЕНЬ ? this.имяКаменной : this.имя);
        }

        public int камня() {
            return this.досок;
        }

        public boolean этоОна(ItemStack s) {
            if (s.isEmpty()) {
                return false;
            }

            return switch (this) {
                case МЕЧ -> s.getItem() instanceof SwordItem;
                case КИРКА -> s.is(ItemTags.PICKAXES);
                case ТОПОР -> s.is(ItemTags.AXES);
                case ЛОПАТА -> s.is(ItemTags.SHOVELS);
                case МОТЫГА -> s.is(ItemTags.HOES);
            };
        }

        public int бит() {
            return 1 << this.ordinal();
        }

        public static ДеревянныеВещи.Вещь из(ItemStack s) {
            for (ДеревянныеВещи.Вещь в : values()) {
                if (s.is(в.деревянная) || s.is(в.каменная)) {
                    return в;
                }
            }

            return null;
        }
    }

    public record Дерево(int брёвен, int досок, int палок) {
        public int вДосках() {
            return this.брёвен * 4 + this.досок;
        }

        ДеревянныеВещи.Дерево плюс(ДеревянныеВещи.Дерево д) {
            return new ДеревянныеВещи.Дерево(this.брёвен + д.брёвен, this.досок + д.досок, this.палок + д.палок);
        }
    }

    public record Заказ(ДеревянныеВещи.Вещь вещь, ДеревянныеВещи.Ступень ступень) implements ДеревянныеВещи.Изделие {
        public static ДеревянныеВещи.Заказ дерево(ДеревянныеВещи.Вещь в) {
            return new ДеревянныеВещи.Заказ(в, ДеревянныеВещи.Ступень.ДЕРЕВО);
        }

        @Override
        public Item предмет() {
            return this.вещь.предмет(this.ступень);
        }

        @Override
        public String имя() {
            return this.вещь.имя(this.ступень);
        }

        @Override
        public String дело() {
            return this.вещь.дело;
        }

        @Override
        public int железа() {
            return this.ступень == ДеревянныеВещи.Ступень.ЖЕЛЕЗО ? this.вещь.досок : 0;
        }

        @Override
        public int досокСверх() {
            return 0;
        }

        public int досок() {
            return this.ступень == ДеревянныеВещи.Ступень.ДЕРЕВО ? this.вещь.досок : 0;
        }

        public int палок() {
            return this.вещь.палок;
        }

        public int камня() {
            return this.ступень == ДеревянныеВещи.Ступень.КАМЕНЬ ? this.вещь.камня() : 0;
        }

        public int бит() {
            return 1 << this.вещь.ordinal() + this.ступень.ordinal() * ДеревянныеВещи.Вещь.values().length;
        }

        @Override
        public String toString() {
            return this.имя();
        }
    }

    public interface Изделие {
        Item предмет();

        String имя();

        String дело();

        ДеревянныеВещи.Ступень ступень();

        int железа();

        int досокСверх();
    }

    public enum Ступень {
        ДЕРЕВО(null),
        КАМЕНЬ(ДеревянныеВещи.Вещь.КИРКА),
        ЖЕЛЕЗО(ДеревянныеВещи.Вещь.КИРКА);

        public final ДеревянныеВещи.Вещь средство;

        Ступень(ДеревянныеВещи.Вещь средство) {
            this.средство = средство;
        }
    }
}
