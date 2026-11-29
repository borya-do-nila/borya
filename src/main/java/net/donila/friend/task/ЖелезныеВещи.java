package net.donila.friend.task;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;

public final class ЖелезныеВещи {
    public static final int БИТ_ДОСПЕХОВ = 15;
    private static final Object[] ПОРЯДОК = new Object[]{
        ДеревянныеВещи.Вещь.МЕЧ,
        ДеревянныеВещи.Вещь.КИРКА,
        ДеревянныеВещи.Вещь.ТОПОР,
        ЖелезныеВещи.Доспех.НАГРУДНИК,
        ЖелезныеВещи.Доспех.ПОНОЖИ,
        ЖелезныеВещи.Доспех.БОТИНКИ,
        ЖелезныеВещи.Доспех.ШЛЕМ,
        ЖелезныеВещи.Доспех.ЩИТ,
        ДеревянныеВещи.Вещь.ЛОПАТА,
        ДеревянныеВещи.Вещь.МОТЫГА
    };
    public static final int ТИКОВ_НА_ШТУКУ = 200;

    private ЖелезныеВещи() {
    }

    public static boolean слиток(ItemStack s) {
        return s.is(Items.IRON_INGOT);
    }

    public static boolean сырьё(ItemStack s) {
        return s.is(Items.RAW_IRON) || s.is(ItemTags.IRON_ORES);
    }

    public static boolean железо(ItemStack s) {
        return слиток(s) || сырьё(s);
    }

    public static boolean уголь(ItemStack s) {
        return s.is(Items.COAL) || s.is(Items.CHARCOAL);
    }

    public static int слитковУНего(BoryaEntity who) {
        return Box.count(who.bag(), ЖелезныеВещи::слиток);
    }

    public static int сырьяУНего(BoryaEntity who) {
        return Box.count(who.bag(), ЖелезныеВещи::сырьё);
    }

    public static int угляУНего(BoryaEntity who) {
        return Box.count(who.bag(), ЖелезныеВещи::уголь);
    }

    public static int вСундуках(BoryaEntity who, ServerLevel мир) {
        int всего = 0;

        for (BlockPos p : ДеревянныеВещи.сундукиДома(who, мир)) {
            Container ящик = Box.at(мир, p);
            if (ящик != null) {
                всего += Box.count(ящик, ЖелезныеВещи::железо);
            }
        }

        return всего;
    }

    public static boolean своё(BoryaEntity who, ItemStack s) {
        return s.is(Items.FURNACE) ? true : (железо(s) || уголь(s)) && (who.запасЖелеза().нужноЖелезное() || who.запасЖелеза().плавит() != null);
    }

    public static boolean делает() {
        return ДеревянныеВещи.добыча() && ДеревянныеВещи.железоКакВИгре();
    }

    public static boolean нужнаЖелезная(BoryaEntity who, ДеревянныеВещи.Вещь в) {
        if (!ДеревянныеВещи.умеет(в, ДеревянныеВещи.Ступень.ЖЕЛЕЗО)) {
            return false;
        }

        List<ItemStack> мои = ДеревянныеВещи.мои(who, в);
        return мои.isEmpty() || ДеревянныеВещи.хуже(в, мои, ДеревянныеВещи.Ступень.ЖЕЛЕЗО) || мои.stream().allMatch(ДеревянныеВещи::почтиСломана);
    }

    public static boolean нужен(BoryaEntity who, ЖелезныеВещи.Доспех д) {
        if (!ДеревянныеВещи.железоКакВИгре()) {
            return false;
        }

        Container мешок = who.bag();
        if (д == ЖелезныеВещи.Доспех.ЩИТ) {
            return Снаряжение.умеетЩит() && !(who.getOffhandItem().getItem() instanceof ShieldItem)
                ? !Box.has(мешок, sx -> sx.getItem() instanceof ShieldItem)
                : false;
        }

        if (Снаряжение.умеетЖелезнуюБроню() && Снаряжение.ступеньБрони(who.getItemBySlot(д.место)) < 2) {
            for (int i = 0; i < мешок.getContainerSize(); i++) {
                ItemStack s = мешок.getItem(i);
                if (s.getItem() instanceof ArmorItem броня && броня.getEquipmentSlot() == д.место && Снаряжение.ступеньБрони(s) >= 2) {
                    return false;
                }
            }

            return true;
        } else {
            return false;
        }
    }

    static ЖелезныеВещи.Расклад посчитать(BoryaEntity who, ServerLevel мир) {
        ЖелезныеВещи.Расклад р = new ЖелезныеВещи.Расклад();
        if (!ДеревянныеВещи.железоКакВИгре()) {
            return р;
        }

        р.слитков = слитковУНего(who);
        р.сырья = сырьяУНего(who);
        р.вПечке = who.запасЖелеза().моёВПечке();
        р.вСундуках = who.дом().дом() == null ? 0 : вСундуках(who, мир);
        int есть = р.всего();
        int слитков = р.слитков;
        boolean хватает = true;

        for (Object о : ПОРЯДОК) {
            int надо;
            if (о instanceof ДеревянныеВещи.Вещь в) {
                if (!нужнаЖелезная(who, в)) {
                    continue;
                }

                надо = в.досок;
                р.нужныВсе.add(в);
            } else {
                ЖелезныеВещи.Доспех д = (ЖелезныеВещи.Доспех)о;
                if (!нужен(who, д)) {
                    continue;
                }

                надо = д.железа;
                р.доспехиВсе.add(д);
            }

            р.нужно += надо;
            if (хватает && есть >= надо) {
                есть -= надо;
                р.наЦель += надо;
                boolean сейчас = слитков >= надо;
                if (!сейчас && р.первойЖдёт == 0) {
                    р.первойЖдёт = надо;
                    р.слитковПодНеё = слитков;
                }

                слитков = сейчас ? слитков - надо : 0;
                if (о instanceof ДеревянныеВещи.Вещь в) {
                    р.цель.add(в);
                    if (сейчас) {
                        р.сейчас.add(в);
                    }
                } else {
                    р.доспехи.add((ЖелезныеВещи.Доспех)о);
                    if (сейчас) {
                        р.доспехиСейчас.add((ЖелезныеВещи.Доспех)о);
                    }
                }
            } else {
                хватает = false;
            }
        }

        return р;
    }

    public static boolean цель(BoryaEntity who, ДеревянныеВещи.Вещь в) {
        return ДеревянныеВещи.железоКакВИгре() && who.level() instanceof ServerLevel мир ? who.запасЖелеза().расклад(who, мир).цель.contains(в) : false;
    }

    public static boolean сейчас(BoryaEntity who, ServerLevel мир, ДеревянныеВещи.Вещь в) {
        return who.запасЖелеза().расклад(who, мир).сейчас.contains(в);
    }

    public static int маска(ЖелезныеВещи.Расклад р) {
        int маска = 0;

        for (ДеревянныеВещи.Вещь в : р.нужныВсе) {
            маска |= new ДеревянныеВещи.Заказ(в, ДеревянныеВещи.Ступень.ЖЕЛЕЗО).бит();
        }

        for (ЖелезныеВещи.Доспех д : р.доспехиВсе) {
            маска |= д.бит();
        }

        return маска;
    }

    public static int угляНа(int руды) {
        return (руды + 7) / 8;
    }

    public static int досокНаПлавку(int руды) {
        return (руды * 2 + 2) / 3;
    }

    public static int оставитьСебе(BoryaEntity who, Map<Item, Integer> отдаёт) {
        if (делает() && who.level() instanceof ServerLevel мир && !отдаёт.isEmpty()) {
            ЖелезныеВещи.Расклад р = who.запасЖелеза().расклад(who, мир);
            int надоСырья = Math.max(0, р.нужно - р.слитков - р.вПечке);
            int оставил = 0;
            int сырьяОставил = 0;

            for (Entry<Item, Integer> е : отдаёт.entrySet()) {
                if (надоСырья <= 0) {
                    break;
                }

                if (сырьё(new ItemStack(е.getKey()))) {
                    int n = Math.min(е.getValue(), надоСырья);
                    е.setValue(е.getValue() - n);
                    надоСырья -= n;
                    сырьяОставил += n;
                    оставил += n;
                }
            }

            int сырьяВсего = Math.min(Math.max(0, р.нужно - р.слитков - р.вПечке), р.сырья);
            int угляНадо = сырьяОставил <= 0 && сырьяВсего <= 0 ? 0 : угляНа(Math.max(сырьяОставил, сырьяВсего));

            for (Entry<Item, Integer> е : отдаёт.entrySet()) {
                if (угляНадо <= 0) {
                    break;
                }

                if (уголь(new ItemStack(е.getKey()))) {
                    int n = Math.min(е.getValue(), угляНадо);
                    е.setValue(е.getValue() - n);
                    угляНадо -= n;
                    оставил += n;
                }
            }

            отдаёт.values().removeIf(nx -> nx <= 0);
            return оставил;
        } else {
            return 0;
        }
    }

    static boolean вынутьСлитки(BoryaEntity who, int сколько) {
        return ДеревянныеВещи.вынуть(who, ЖелезныеВещи::слиток, сколько);
    }

    public static ItemStack сделать(BoryaEntity who, ServerLevel мир, ЖелезныеВещи.Доспех д) {
        if (слитковУНего(who) < д.железа) {
            return ItemStack.EMPTY;
        }

        if (д.досок > 0) {
            ДеревянныеВещи.вДоски(who, мир, д.досок);
            if (!ДеревянныеВещи.вынуть(who, ДеревянныеВещи::доска, д.досок)) {
                return ItemStack.EMPTY;
            }
        }

        return !вынутьСлитки(who, д.железа) ? ItemStack.EMPTY : new ItemStack(д.вещь);
    }

    public enum Доспех implements ДеревянныеВещи.Изделие {
        НАГРУДНИК(Items.IRON_CHESTPLATE, EquipmentSlot.CHEST, 8, 0, "железный нагрудник", "делает нагрудник"),
        ПОНОЖИ(Items.IRON_LEGGINGS, EquipmentSlot.LEGS, 7, 0, "железные поножи", "делает поножи"),
        БОТИНКИ(Items.IRON_BOOTS, EquipmentSlot.FEET, 4, 0, "железные ботинки", "делает ботинки"),
        ШЛЕМ(Items.IRON_HELMET, EquipmentSlot.HEAD, 5, 0, "железный шлем", "делает шлем"),
        ЩИТ(Items.SHIELD, EquipmentSlot.OFFHAND, 1, 6, "щит", "делает щит");

        public final Item вещь;
        public final EquipmentSlot место;
        public final int железа;
        public final int досок;
        public final String имя;
        public final String дело;

        Доспех(Item вещь, EquipmentSlot место, int железа, int досок, String имя, String дело) {
            this.вещь = вещь;
            this.место = место;
            this.железа = железа;
            this.досок = досок;
            this.имя = имя;
            this.дело = дело;
        }

        @Override
        public Item предмет() {
            return this.вещь;
        }

        @Override
        public String имя() {
            return this.имя;
        }

        @Override
        public String дело() {
            return this.дело;
        }

        @Override
        public ДеревянныеВещи.Ступень ступень() {
            return ДеревянныеВещи.Ступень.ЖЕЛЕЗО;
        }

        @Override
        public int железа() {
            return this.железа;
        }

        @Override
        public int досокСверх() {
            return this.досок;
        }

        public int бит() {
            return 1 << 15 + this.ordinal();
        }
    }

    public static final class Расклад {
        public final EnumSet<ДеревянныеВещи.Вещь> цель = EnumSet.noneOf(ДеревянныеВещи.Вещь.class);
        public final EnumSet<ДеревянныеВещи.Вещь> сейчас = EnumSet.noneOf(ДеревянныеВещи.Вещь.class);
        public final List<ЖелезныеВещи.Доспех> доспехи = new ArrayList<>();
        public final List<ЖелезныеВещи.Доспех> доспехиСейчас = new ArrayList<>();
        public final EnumSet<ДеревянныеВещи.Вещь> нужныВсе = EnumSet.noneOf(ДеревянныеВещи.Вещь.class);
        public final List<ЖелезныеВещи.Доспех> доспехиВсе = new ArrayList<>();
        public int нужно;
        public int слитков;
        public int сырья;
        public int вПечке;
        public int вСундуках;
        public int первойЖдёт;
        public int слитковПодНеё;
        public int наЦель;

        public int всего() {
            return this.слитков + this.сырья + this.вПечке + this.вСундуках;
        }

        public int неХватает() {
            return Math.max(0, this.нужно - this.всего());
        }

        public boolean естьСейчас() {
            return !this.сейчас.isEmpty() || !this.доспехиСейчас.isEmpty();
        }

        @Override
        public String toString() {
            return "нужно "
                + this.нужно
                + " ("
                + this.нужныВсе
                + this.доспехиВсе
                + "), слитков "
                + this.слитков
                + ", сырья "
                + this.сырья
                + ", в печке "
                + this.вПечке
                + ", в сундуках "
                + this.вСундуках
                + "; цель "
                + this.цель
                + this.доспехи
                + ", сейчас "
                + this.сейчас
                + this.доспехиСейчас;
        }
    }
}
