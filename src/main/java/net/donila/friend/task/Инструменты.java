package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Drops;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.mind.Settings;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.wood.Request;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.phys.Vec3;

public final class Инструменты {
    public static final long ПЕРЕРЫВ = 1200L;
    static final int ВМЕСТЕ = 30;
    static final int СОБРАТЬ = 12;
    static final int ЖДЁТ_РУКИ = 60;
    static final double ПОЧТИ = 0.1;
    static final double ЗЛЫЕ_БЛИЖЕ = 16.0;
    private final List<Инструменты.Подарок> ждут = new ArrayList<>();
    private final List<ItemStack> некуда = new ArrayList<>();
    private final List<ItemStack> послеЗагрузки = new ArrayList<>();
    private ListTag сырые;
    private final Map<Инструменты.Род, Long> фразаВ = new EnumMap<>(Инструменты.Род.class);
    private Provider реестры;
    static final int ЗАНЯТ_НЕДАВНО = 200;
    private long занятВ = -4611686018427387904L;
    public static volatile String последняяПодсказка;

    public static Инструменты.Род род(ItemStack s) {
        if (s.isEmpty()) {
            return null;
        } else if (s.is(ItemTags.PICKAXES)) {
            return Инструменты.Род.КИРКА;
        } else if (s.is(ItemTags.AXES)) {
            return Инструменты.Род.ТОПОР;
        } else if (s.is(ItemTags.SHOVELS)) {
            return Инструменты.Род.ЛОПАТА;
        } else if (s.is(ItemTags.HOES)) {
            return Инструменты.Род.МОТЫГА;
        } else {
            return s.is(Items.FISHING_ROD) ? Инструменты.Род.УДОЧКА : null;
        }
    }

    public static boolean судить(BoryaEntity who, ItemStack s) {
        Инструменты.Род р = род(s);
        return р != null && (р != Инструменты.Род.ТОПОР || !ждётТопор(who));
    }

    static boolean ждётТопор(BoryaEntity who) {
        Request р = who.дрова();
        return р != null && р.шаг == Request.Шаг.ТОПОР && "топор".equals(р.вопрос);
    }

    static boolean молча(BoryaEntity who) {
        return Цветы.беда(who) || who.враги().рядом(who, 16.0);
    }

    boolean свободен(BoryaEntity who) {
        return (Цветы.свободен(who) || Follow.самСтоит(who))
            && !(who.tasks().current() instanceof Блоки)
            && (!(who.tasks().current() instanceof Pickup) || who.level().getGameTime() - this.занятВ > 200L);
    }

    private void делоЗапомнить(BoryaEntity who) {
        Task дело = who.tasks().current();
        if (дело != null
            && (!Цветы.свободен(who) || дело instanceof Блоки)
            && !(дело instanceof Pickup)
            && !(дело instanceof Инструмент)
            && !(дело instanceof Получил)
            && !(дело instanceof Вернуть)
            && !(дело instanceof ДержитРыбу)
            && !(дело instanceof Follow)
            && !переждать(who)
            && !молча(who)) {
            this.занятВ = who.level().getGameTime();
        }
    }

    private static boolean наХоду(BoryaEntity who) {
        return who.tasks().current() instanceof Follow && !Follow.стоитСТобой(who);
    }

    private static boolean переждать(BoryaEntity who) {
        Task дело = who.tasks().current();
        return дело instanceof Grumble || дело instanceof Уступает;
    }

    private boolean наПерерыве(Инструменты.Род род, long сейчас) {
        Long было = this.фразаВ.get(род);
        return было != null && сейчас - было < 1200L;
    }

    public void безПерерыва() {
        this.фразаВ.clear();
    }

    public void подобрал(BoryaEntity who, Drops.Taken взято) {
        Инструменты.Род род = род(взято.what());
        if (род != null && взято.from() != null && !ждётТопор(who)) {
            long сейчас = who.level().getGameTime();
            this.ждут.add(new Инструменты.Подарок(взято.what().copyWithCount(1), род, взято.from(), сейчас - взято.возраст(), сейчас, false));
            McFriend.LOGGER.info("Боря: инструмент {} от тебя — поднял", взято.what().getItem());
        }
    }

    public void тик(BoryaEntity who) {
        this.реестры = who.registryAccess();
        if (this.сырые != null) {
            for (int i = 0; i < this.сырые.size(); i++) {
                ItemStack.parse(this.реестры, this.сырые.getCompound(i)).ifPresent(this.послеЗагрузки::add);
            }

            this.сырые = null;
        }

        if (!this.послеЗагрузки.isEmpty()) {
            Player ты = who.level().getNearestPlayer(who, 32.0);

            for (ItemStack s : this.послеЗагрузки) {
                Toss.подНоги(who, s, ты != null ? ты.position() : who.position());
            }

            McFriend.LOGGER.info("Боря: инструменты — вышел из игры, не кинув {} шт., кинул сейчас", this.послеЗагрузки.size());
            this.послеЗагрузки.clear();
        }

        this.делоЗапомнить(who);
        if (who.tickCount % 10 == 5) {
            this.некудаИскать(who);
        }

        if (!this.ждут.isEmpty() && !(who.tasks().current() instanceof Инструмент)) {
            long сейчас = who.level().getGameTime();
            Инструменты.Подарок первый = this.ждут.get(0);
            if (молча(who)) {
                this.безРуки(who, Инструменты.Режим.МОЛЧА);
            } else if (this.всеНаПерерыве(сейчас)) {
                this.безРуки(who, Инструменты.Режим.БЕЗ_РУКИ);
            } else if (!this.свободен(who) && !переждать(who)) {
                if (сейчас - первый.взял() >= 12L) {
                    this.безРуки(who, наХоду(who) ? Инструменты.Режим.НА_ХОДУ : Инструменты.Режим.ЗАНЯТ);
                }
            } else {
                if (сейчас - первый.взял() > 60L) {
                    this.безРуки(who, Инструменты.Режим.БЕЗ_РУКИ);
                }
            }
        }
    }

    boolean ждётРуку(BoryaEntity who) {
        if (!this.ждут.isEmpty() && !молча(who) && !ждётТопор(who)) {
            long сейчас = who.level().getGameTime();
            return сейчас - this.ждут.get(0).взял() <= 60L && !this.всеНаПерерыве(сейчас);
        } else {
            return false;
        }
    }

    private boolean всеНаПерерыве(long сейчас) {
        for (Инструменты.Подарок п : this.пачка()) {
            if (!this.наПерерыве(п.род(), сейчас)) {
                return false;
            }
        }

        return true;
    }

    private List<Инструменты.Подарок> пачка() {
        Инструменты.Подарок первый = this.ждут.get(0);
        List<Инструменты.Подарок> пачка = new ArrayList<>();

        for (Инструменты.Подарок п : this.ждут) {
            if (Math.abs(п.брошен() - первый.брошен()) <= 30L) {
                пачка.add(п);
            }
        }

        return пачка;
    }

    void безРуки(BoryaEntity who, Инструменты.Режим режим) {
        Инструменты.Выбор выбор = this.выбрать(who, режим);
        if (выбор == null) {
            this.ждут.clear();
        } else {
            this.принять(who, выбор, режим);
            this.кинуть(who, выбор);
            if (выбор.вид() != null) {
                who.ответить(выбор.вид(), выбор.от(), выбор.метки());
            }
        }
    }

    private void некудаИскать(BoryaEntity who) {
        if (!ждётТопор(who) && !молча(who)) {
            long сейчас = who.level().getGameTime();
            double рука = Settings.get().pickupReach();

            for (ItemEntity e : who.level()
                .getEntitiesOfClass(
                    ItemEntity.class,
                    who.getBoundingBox().inflate(рука, 0.5, рука),
                    в -> в.isAlive()
                        && Drops.ОТЛЕЖАВШЕЕСЯ.test(в)
                        && Drops.notFrom(who).test(в)
                        && в.getOwner() instanceof Player
                        && род(в.getItem()) != null
                        && !who.цветокМусор(в)
                )) {
                ItemStack лежит = e.getItem();
                Инструменты.Род род = род(лежит);
                boolean влезет = !(who.bag() instanceof SimpleContainer мешок && !мешок.canAddItem(лежит));
                if (!влезет && !this.наПерерыве(род, сейчас) && e.getOwner() instanceof Player от) {
                    ItemStack взял = лежит.copy();
                    who.take(e, взял.getCount());
                    e.discard();
                    this.некуда.add(взял);
                    this.ждут.add(new Инструменты.Подарок(взял, род, от, сейчас - e.getAge(), сейчас, true));
                    McFriend.LOGGER.info("Боря: инструмент {} от тебя — класть некуда, мешок полон: подержу и верну", взял.getItem());
                }
            }
        }
    }

    private static List<ItemStack> есть(BoryaEntity who, Инструменты.Род род) {
        List<ItemStack> все = new ArrayList<>();
        if (род(who.getMainHandItem()) == род) {
            все.add(who.getMainHandItem());
        }

        for (int i = 0; i < who.bag().getContainerSize(); i++) {
            ItemStack s = who.bag().getItem(i);
            if (род(s) == род) {
                все.add(s);
            }
        }

        return все;
    }

    private static int вес(ItemStack s) {
        return МешокБори.весИнструмента(s);
    }

    static boolean почти(ItemStack s) {
        return s.isDamageableItem() && s.getMaxDamage() > 0 && s.getMaxDamage() - s.getDamageValue() < 0.1 * s.getMaxDamage();
    }

    Инструменты.Выбор выбрать(BoryaEntity who, Инструменты.Режим режим) {
        if (this.ждут.isEmpty()) {
            return null;
        }

        long сейчас = who.level().getGameTime();
        List<Инструменты.Подарок> пачка = this.пачка();
        Map<Инструменты.Род, List<ItemStack>> было = new EnumMap<>(Инструменты.Род.class);
        Map<Инструменты.Подарок, ItemStack> чьё = new IdentityHashMap<>();
        Set<ItemStack> поднято = Collections.newSetFromMap(new IdentityHashMap<>());

        for (Инструменты.Подарок п : пачка) {
            if (п.некуда()) {
                for (ItemStack s : this.некуда) {
                    if (s == п.что()) {
                        чьё.put(п, s);
                    }
                }
            } else {
                for (ItemStack s : было.computeIfAbsent(п.род(), р -> есть(who, р))) {
                    if (!поднято.contains(s) && ItemStack.isSameItemSameComponents(s, п.что())) {
                        поднято.add(s);
                        чьё.put(п, s);
                        break;
                    }
                }
            }
        }

        for (List<ItemStack> все : было.values()) {
            все.removeIf(поднято::contains);
        }

        Map<Инструменты.Подарок, Инструменты.Итог> итоги = new IdentityHashMap<>();
        List<Инструменты.Возврат> обратно = new ArrayList<>();
        List<ItemStack> неПоСилам = new ArrayList<>();
        StringBuilder словами = new StringBuilder();

        for (Инструменты.Подарок п : пачка) {
            ItemStack s = чьё.get(п);
            if (s != null) {
                Инструменты.Итог итог;
                if (п.род() == Инструменты.Род.УДОЧКА) {
                    итог = Инструменты.Итог.УДОЧКА;
                } else if (!МешокБори.поСилам(s)) {
                    итог = Инструменты.Итог.НЕ_ПО_СИЛАМ;
                    неПоСилам.add(s);
                } else if (п.некуда()) {
                    итог = Инструменты.Итог.НЕКУДА;
                } else {
                    List<ItemStack> свои = было.get(п.род());
                    свои.sort(Comparator.comparingInt(Инструменты::вес).reversed());
                    int n = свои.size();
                    int в = вес(s);
                    if (n == 0) {
                        итог = Инструменты.Итог.СПАСИБО;
                    } else if (в > вес(свои.get(0))) {
                        итог = Инструменты.Итог.ЛУЧШЕ_В_ДЕЛЕ;
                    } else if (n == 1) {
                        итог = Инструменты.Итог.ЗАПАС;
                    } else if (в > вес(свои.get(1))) {
                        итог = Инструменты.Итог.ЛУЧШЕ_ЗАПАСНОГО;
                    } else {
                        итог = Инструменты.Итог.ТРЕТИЙ;
                    }

                    if (итог == Инструменты.Итог.ТРЕТИЙ) {
                        обратно.add(new Инструменты.Возврат(s, false));
                    } else {
                        if (n >= 2) {
                            int худший = n - 1;

                            while (худший >= 0 && КиркаХозяйки.она(свои.get(худший))) {
                                худший--;
                            }

                            if (худший >= 0) {
                                обратно.add(new Инструменты.Возврат(свои.remove(худший), false));
                            }
                        }

                        свои.add(s);
                    }
                }

                if (итог == Инструменты.Итог.УДОЧКА || итог == Инструменты.Итог.НЕ_ПО_СИЛАМ || итог == Инструменты.Итог.НЕКУДА) {
                    обратно.add(new Инструменты.Возврат(s, п.некуда()));
                }

                итоги.put(п, итог);
                словами.append(s.getItem()).append(' ').append(итог).append(this.наПерерыве(п.род(), сейчас) ? " (перерыв)" : "").append("; ");
            }
        }

        Player от = пачка.get(0).от();
        if (режим == Инструменты.Режим.МОЛЧА) {
            обратно.removeIf(в -> !в.некуда());
            неПоСилам.clear();
            return new Инструменты.Выбор(null, Set.of(), ItemStack.EMPTY, false, false, обратно, пачка, Set.of(), от, неПоСилам, словами.toString());
        }

        List<Инструменты.Подарок> громкие = new ArrayList<>();

        for (Инструменты.Подарок п : пачка) {
            if (итоги.containsKey(п) && !this.наПерерыве(п.род(), сейчас)) {
                громкие.add(п);
            }
        }

        if (громкие.isEmpty()) {
            return new Инструменты.Выбор(null, Set.of(), ItemStack.EMPTY, false, false, обратно, пачка, Set.of(), от, неПоСилам, словами.toString());
        }

        Set<Инструменты.Род> роды = new LinkedHashSet<>();
        boolean оставил = false;

        for (Инструменты.Подарок п : громкие) {
            роды.add(п.род());
            оставил |= итоги.get(п).оставил();
        }

        Инструменты.Подарок г = громкие.get(0);
        ItemStack его = чьё.get(г);
        Инструменты.Итог итог = итоги.get(г);
        if (громкие.size() >= 2 && оставил) {
            return new Инструменты.Выбор(
                режим == Инструменты.Режим.ЗАНЯТ ? Lines.ПОДАРОК_ЗАНЯТ : Lines.ПОДАРОК_МНОГО,
                Set.of(),
                его,
                false,
                false,
                обратно,
                пачка,
                роды,
                от,
                неПоСилам,
                словами.toString()
            );
        }

        if (режим == Инструменты.Режим.ЗАНЯТ && итог.оставил()) {
            return new Инструменты.Выбор(Lines.ПОДАРОК_ЗАНЯТ, Set.of(), его, false, false, обратно, пачка, роды, от, неПоСилам, словами.toString());
        }

        if (итог.оставил() && почти(его)) {
            return new Инструменты.Выбор(Lines.ПОДАРОК_ПОЧТИ, Set.of(), его, false, false, обратно, пачка, роды, от, неПоСилам, словами.toString());
        }

        boolean наВещь = итог.держи() && итог != Инструменты.Итог.ЛУЧШЕ_ЗАПАСНОГО;
        return new Инструменты.Выбор(
            вид(г.род(), итог), метки(г.род(), итог, его), его, наВещь, итог.держи(), обратно, пачка, роды, от, неПоСилам, словами.toString()
        );
    }

    private static ResourceLocation вид(Инструменты.Род род, Инструменты.Итог итог) {
        return switch (итог) {
            case СПАСИБО -> Lines.подарок(род.имя, "thanks");
            case ЗАПАС -> Lines.подарок(род.имя, "spare");
            case ТРЕТИЙ -> Lines.подарок(род.имя, "third");
            case ЛУЧШЕ_ЗАПАСНОГО -> Lines.подарок(род.имя, "better_spare");
            case ЛУЧШЕ_В_ДЕЛЕ -> Lines.подарок(род.имя, "better_main");
            case НЕ_ПО_СИЛАМ -> род == Инструменты.Род.ЛОПАТА ? Lines.ЛОПАТА_НЕ_УМЕЮ : Lines.подарок(род.имя, "too_good");
            case УДОЧКА -> Lines.ПОДАРОК_УДОЧКА;
            case НЕКУДА -> Lines.ПОДАРОК_НЕКУДА;
        };
    }

    private static Set<String> метки(Инструменты.Род род, Инструменты.Итог итог, ItemStack что) {
        if (итог == Инструменты.Итог.НЕ_ПО_СИЛАМ && что.getItem() instanceof TieredItem t) {
            boolean он = род == Инструменты.Род.ТОПОР;
            String материал = t.getTier() == Tiers.WOOD
                ? (он ? "деревянный" : "деревянная")
                : (
                    t.getTier() == Tiers.STONE
                        ? (он ? "каменный" : "каменная")
                        : (
                            t.getTier() == Tiers.IRON
                                ? (он ? "железный" : "железная")
                                : (
                                    t.getTier() == Tiers.GOLD
                                        ? (он ? "золотой" : "золотая")
                                        : (t.getTier() == Tiers.DIAMOND ? (он ? "алмазный" : "алмазная") : (он ? "незеритовый" : "незеритовая"))
                                )
                        )
                );
            return род == Инструменты.Род.ЛОПАТА ? Set.of("лопата", материал) : Set.of(материал);
        } else {
            return Set.of();
        }
    }

    void принять(BoryaEntity who, Инструменты.Выбор выбор, Инструменты.Режим режим) {
        long сейчас = who.level().getGameTime();
        this.ждут.removeAll(выбор.пачка());

        for (Инструменты.Род р : выбор.роды()) {
            this.фразаВ.put(р, сейчас);
        }

        if (выбор.вид() == null && режим != Инструменты.Режим.МОЛЧА) {
            who.eyes().выходка(9, 1.5F);
        }

        for (ItemStack s : выбор.неПоСилам()) {
            Инструменты.Род р = род(s);
            String ключ = р == Инструменты.Род.ЛОПАТА
                ? "mcfriend.gear.no_shovel"
                : (
                    р == Инструменты.Род.МОТЫГА
                        ? "mcfriend.gear.no_hoe"
                        : (
                            р == Инструменты.Род.КИРКА
                                ? (
                                    !OpenSkills.шахта()
                                        ? "mcfriend.gear.no_pickaxe_branch"
                                        : (!Кирка.умеет() ? "mcfriend.gear.no_pickaxe_learn" : "mcfriend.gear.no_pickaxe")
                                )
                                : "mcfriend.gear.no_axe"
                        )
                );
            последняяПодсказка = ключ;
            выбор.от().displayClientMessage(Component.translatable(ключ).withStyle(ChatFormatting.GRAY), false);
        }

        McFriend.LOGGER
            .info(
                "Боря: инструменты, {} — {}фраза {}, обратно {} шт.",
                режим,
                выбор.словами(),
                выбор.вид() == null ? "молча" : выбор.вид().getPath(),
                выбор.обратно().size()
            );
    }

    void кинуть(BoryaEntity who, Инструменты.Выбор выбор) {
        for (Инструменты.Возврат в : выбор.обратно()) {
            this.кинуть(who, в, выбор.от());
        }
    }

    private void кинуть(BoryaEntity who, Инструменты.Возврат в, Player от) {
        ItemStack s = в.что();
        Vec3 куда = от != null ? от.position() : who.position();
        if (в.некуда()) {
            if (this.некуда.removeIf(x -> x == s)) {
                Toss.подНоги(who, s, куда);
            }
        } else {
            ItemStack взял = this.вынуть(who, s, true);
            if (взял.isEmpty()) {
                взял = this.вынуть(who, s, false);
            }

            if (!взял.isEmpty()) {
                Toss.подНоги(who, взял, куда);
            }
        }
    }

    private ItemStack вынуть(BoryaEntity who, ItemStack s, boolean та) {
        ItemStack вРуке = who.getMainHandItem();
        if (та ? вРуке != s : !ItemStack.isSameItemSameComponents(вРуке, s)) {
            for (int i = 0; i < who.bag().getContainerSize(); i++) {
                ItemStack там = who.bag().getItem(i);
                if (!там.isEmpty() && (та ? там == s : ItemStack.isSameItemSameComponents(там, s))) {
                    who.bag().setItem(i, ItemStack.EMPTY);
                    return там;
                }
            }

            return ItemStack.EMPTY;
        } else {
            who.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            return вРуке;
        }
    }

    public void сохранить(CompoundTag тег) {
        CompoundTag и = new CompoundTag();
        CompoundTag когда = new CompoundTag();

        for (Entry<Инструменты.Род, Long> одно : this.фразаВ.entrySet()) {
            когда.putLong(одно.getKey().имя, одно.getValue());
        }

        и.put("Фраза", когда);
        ListTag вещи = this.сырые != null ? this.сырые.copy() : new ListTag();
        if (this.реестры != null) {
            for (ItemStack s : this.некуда) {
                if (!s.isEmpty()) {
                    вещи.add(s.save(this.реестры));
                }
            }

            for (ItemStack s : this.послеЗагрузки) {
                if (!s.isEmpty()) {
                    вещи.add(s.save(this.реестры));
                }
            }
        }

        if (!вещи.isEmpty()) {
            и.put("Некуда", вещи);
        }

        тег.put("Инструменты", и);
    }

    public void прочитать(CompoundTag тег) {
        CompoundTag и = тег.getCompound("Инструменты");
        CompoundTag когда = и.getCompound("Фраза");
        this.фразаВ.clear();

        for (Инструменты.Род р : Инструменты.Род.values()) {
            if (когда.contains(р.имя)) {
                this.фразаВ.put(р, когда.getLong(р.имя));
            }
        }

        this.ждут.clear();
        this.некуда.clear();
        this.послеЗагрузки.clear();
        this.сырые = и.contains("Некуда") ? и.getList("Некуда", 10).copy() : null;
    }

    record Возврат(ItemStack что, boolean некуда) {
    }

    record Выбор(
        ResourceLocation вид,
        Set<String> метки,
        ItemStack вРуке,
        boolean смотретьНаВещь,
        boolean держи,
        List<Инструменты.Возврат> обратно,
        List<Инструменты.Подарок> пачка,
        Set<Инструменты.Род> роды,
        Player от,
        List<ItemStack> неПоСилам,
        String словами
    ) {
    }

    enum Итог {
        СПАСИБО,
        ЗАПАС,
        ТРЕТИЙ,
        ЛУЧШЕ_ЗАПАСНОГО,
        ЛУЧШЕ_В_ДЕЛЕ,
        НЕ_ПО_СИЛАМ,
        УДОЧКА,
        НЕКУДА;

        boolean оставил() {
            return this == СПАСИБО || this == ЗАПАС || this == ЛУЧШЕ_ЗАПАСНОГО || this == ЛУЧШЕ_В_ДЕЛЕ;
        }

        boolean держи() {
            return this == ТРЕТИЙ || this == ЛУЧШЕ_ЗАПАСНОГО || this == НЕ_ПО_СИЛАМ || this == УДОЧКА || this == НЕКУДА;
        }
    }

    record Подарок(ItemStack что, Инструменты.Род род, Player от, long брошен, long взял, boolean некуда) {
    }

    enum Режим {
        РУКА,
        ЗАНЯТ,
        НА_ХОДУ,
        БЕЗ_РУКИ,
        МОЛЧА;
    }

    public enum Род {
        КИРКА("pickaxe"),
        ТОПОР("axe"),
        ЛОПАТА("shovel"),
        МОТЫГА("hoe"),
        УДОЧКА("rod");

        final String имя;

        Род(String имя) {
            this.имя = имя;
        }
    }
}
