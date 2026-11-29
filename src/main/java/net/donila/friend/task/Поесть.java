package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.regex.Pattern;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.food.Food;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Meter;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.mind.Settings;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.wood.Axes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.food.FoodProperties.PossibleEffect;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Поесть implements Task {
    static final int RANK = 11;
    public static final double ЕСТ_НИЖЕ = 7.0;
    public static final double ДОБЫВАЕТ_НИЖЕ = 5.0;
    static final double ЗАПАС = 10.0;
    static final int ДОМ_ДАЛЬ = 64;
    static final int ДОМ_ДАЛЬ_С_КНОПКОЙ = 32;
    static final int ЗВЕРЬ_ДАЛЬ = 64;
    static final int ЗВЕРЬ_ДАЛЬ_С_КНОПКОЙ = 16;
    static final double ТЫ_ДАЛЬ = 64.0;
    static final double КРИКНУТЬ_БЛИЖЕ = 10.0;
    static final int ЖДЁТ_ОТВЕТА = 30;
    static final double ЖДЁТ_ИДЯ = 3.0;
    static final int ЖДЁТ_ПЕРВЫЙ = 10;
    static final int МЯСО_БРОСИТЬ = 100;
    static final double ИЗ_ВОДЫ = 4.0;
    static final int ПЛАН_КАЖДЫЕ = 20;
    static final int ИДТИ_ДОЛЬШЕ = 1200;
    static final int ГНАТЬСЯ_ДОЛЬШЕ = 600;
    static final long НЕ_ДОСТАТЬ = 1200L;
    static final int ПОДБИРАТЬ = 400;
    static final double ДОБЫЧА_ДАЛЬ = 8.0;
    static final double ДОСТАТЬ = 2.6;
    static final int УДАР_КАЖДЫЕ = 12;
    static final int ЗАГОН_ДАЛЬ = 16;
    static final int ЗАГОН_КЛЕТОК = 400;
    static final int У_СУНДУКА = 10;
    static final String ХОЧУ = "голод: охота";
    private ДомЖителя.Сундук чужой;
    private long чужойС;
    private boolean сказалЧужой;
    private final Map<Long, Long> чужиеНедостать = new HashMap<>();
    static final long НАВЕРХ_СНОВА = 1200L;
    private long наверхНеДо;
    static final double ОБХОД_БЕЗ_ТЕБЯ = 64.0;
    static final double ОБХОД_С_ТОБОЙ = 48.0;
    static final int ОБХОД_ТОЧЕК = 8;
    static final int ОБХОД_ДО_ТОЧКИ = 600;
    public static final double ДОМОЙ_НИЖЕ = 3.0;
    static final int ДАЛЕКО_ДОЛЬШЕ = 6000;
    static final double ПРИШЁЛ = 48.0;
    private Поесть.План план = Поесть.План.НИЧЕГО;
    private long планДо;
    private Поесть.Шаг шаг = Поесть.Шаг.ЕСТ;
    private boolean кончил;
    private long шагС;
    private BlockPos сундук;
    private BlockPos открыт;
    private boolean взял;
    private long паузаДо;
    private Animal зверь;
    private Vec3 гдеУбил;
    private boolean охотился;
    private boolean убратьТопор;
    private long готовВ;
    private int неДошёл;
    private long уБерегаС = -1L;
    static final int У_БЕРЕГА = 40;
    private BlockPos куда;
    private long послалВ;
    private ServerPlayer ты;
    private boolean спросил;
    private boolean рядомПросить;
    private double ближеВсего;
    private long ближеС = -1L;
    static final long НЕ_БЛИЖЕ_ТИКОВ = 300L;
    private long спросилВ;
    private long ждатьДо;
    private long взятоДо;
    private final List<BoryaEntity.Подобрал> разом = new ArrayList<>();
    private long разомС;
    static final long ЖДЁТ_РАЗОМ = 80L;
    private boolean напомнил;
    private boolean благодарить;
    private boolean своё;
    private final Object охотаЧья = new Object();
    private final Map<UUID, ItemEntity> добыча = new HashMap<>();
    private final Map<UUID, Map<Item, Integer>> былоУТебя = new HashMap<>();
    static final double ПОДОБРАЛ_ТЫ = 3.0;
    static final long ДУЕТСЯ = 1200L;
    private Vec3 обходС;
    private ServerPlayer обходТы;
    private double обходУгол;
    private int обходТочка;
    private long точкаС;
    private BlockPos точкаКуда;
    private double точкаБыло;
    private long точкаПровер;
    private ServerPlayer кТебе;
    private Object взгляд;
    private int trip = -1;
    private BlockPos послан;
    private final Map<UUID, Long> недостать = new HashMap<>();
    private final Set<UUID> вВоде = new HashSet<>();
    private final Map<UUID, Поесть.Загон> загоны = new HashMap<>();
    private ItemStack еда = ItemStack.EMPTY;
    private ItemStack костюм = ItemStack.EMPTY;
    private boolean вРуке;
    private int пауза;
    private int ждал;
    private int жевал;
    private int жевать;
    private boolean кБрошеннойШёл;
    private long кБрошеннойПослал;
    private boolean уходилСКнопки;
    private long золотоВ;
    private long отдалСвоюВ;
    private long бурчитВ;
    static final int ЗАКАЗ_ДОЛЬШЕ = 12000;
    private long заказС = -1L;
    private int заказЦель;
    private int заказКругов;
    private boolean обходШире;
    private int отложено;
    private ServerPlayer отложеноКому;
    private long отложеноС;
    private static final Pattern СЛОВО_ОТДАТЬ = Pattern.compile("(^|[^а-яё])(держи|на|вот|бери|возьми|угощайся|забери)([^а-яё]|$)");
    private boolean елСам;
    private long отдатьС;
    private long кинутьВ;
    private boolean далеко;
    private boolean приВстрече;
    private long приВстречеДля;
    static final double ПРИ_ВСТРЕЧЕ_ДАЛЬ = 60.0;
    private Vec3 заказГдеТы;
    private double ближеК = Double.MAX_VALUE;
    private long ближеВ;
    private ResourceLocation просьба;
    private long просьбаДо;
    private static final Set<Item> СЫРОЕ = Set.of(Items.BEEF, Items.PORKCHOP, Items.MUTTON, Items.CHICKEN, Items.RABBIT, Items.COD, Items.SALMON);
    private ItemStack назад = ItemStack.EMPTY;
    private ServerPlayer кому;
    private long назадС;

    public boolean просит() {
        return this.шаг == Поесть.Шаг.ПРОСИТ;
    }

    private boolean неБлиже(BoryaEntity who, ServerPlayer ты, long сейчас) {
        double d = who.distanceTo(ты);
        if (this.ближеС >= 0L && !(d < this.ближеВсего - 1.0)) {
            if (сейчас - this.ближеС >= 300L && (!(d <= 3.0) || !Sights.видитТебя(who, ты))) {
                if (!Теснота.подЗемлёй(who.level(), who.blockPosition()) && !Теснота.подЗемлёй(who.level(), ты.blockPosition())) {
                    return false;
                }

                this.ближеС = сейчас;
                McFriend.LOGGER.info("Боря: голоден — {} с не ближе к тебе ({} бл), под землёй: переношусь к тебе", 15L, String.format(Locale.ROOT, "%.0f", d));
                return true;
            } else {
                return false;
            }
        } else {
            this.ближеВсего = d;
            this.ближеС = сейчас;
            return false;
        }
    }

    @Override
    public String name() {
        return "Поесть";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return switch (this.шаг) {
            case ЕСТ -> "ест";
            case К_СУНДУКУ, СУНДУК -> this.чужой != null ? "ворует еду в доме жителя" : "за едой в сундук";
            case ОХОТА -> "охотится";
            case ПОДБИРАЕТ -> "подбирает добычу";
            case ПРОСИТ -> "просит еду";
            case ОБХОДИТ -> "обходит округу, ищет зверя";
            case ДОМОЙ -> "идёт домой за едой";
            case К_ТЕБЕ -> "идёт к тебе за едой";
            case ОТДАЁТ -> "несёт тебе еду";
            case НАВЕРХ -> "выбирается наверх за едой";
        };
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир && !who.погиб() && !who.вОбмороке() && !who.isSleeping()) {
            double сыт = сытость(who);
            this.отложенное(who);
            this.попутно(who, мир, сыт);
            if (who.голод().кусочекДали() != null) {
                return true;
            }

            if (who.найдиЕды() != null && (сыт >= 7.0 || сыт >= 5.0 && выбрать(who, сыт).isEmpty())) {
                return this.заказ(who, мир);
            }

            if (сыт >= 7.0) {
                return false;
            }

            if (!выбрать(who, сыт).isEmpty()) {
                return true;
            }

            if (сыт >= 5.0) {
                return false;
            }

            if (Ягоды.голодКЯгодам(who, мир)) {
                return false;
            }

            long сейчас = мир.getGameTime();
            if (сейчас >= this.планДо) {
                this.планДо = сейчас + 20L;
                this.план = this.спланировать(who, мир, сыт);
                who.голод().некуда(this.план == Поесть.План.НИЧЕГО && !who.вПутиДомой());
            }

            return this.план != Поесть.План.НИЧЕГО;
        } else {
            return false;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        ServerLevel мир = (ServerLevel)who.level();
        this.кончил = false;
        this.шагС = мир.getGameTime();
        this.рядомПросить = false;
        this.ближеС = -1L;
        this.открыт = null;
        this.взял = false;
        this.гдеУбил = null;
        this.охотился = false;
        this.убратьТопор = false;
        this.куда = null;
        this.неДошёл = 0;
        this.уБерегаС = -1L;
        this.послалВ = -4611686018427387904L;
        this.спросил = false;
        this.взятоДо = who.подобрал() != null ? who.подобрал().когда() : Long.MIN_VALUE;
        this.разом.clear();
        this.напомнил = false;
        this.благодарить = false;
        this.своё = false;
        this.добыча.clear();
        this.былоУТебя.clear();
        this.trip = -1;
        this.послан = null;
        this.уходилСКнопки = false;
        double сыт = сытость(who);
        BoryaEntity.Подобрал кусочек = who.голод().взятьКусочек();
        if (кусочек != null) {
            ItemStack вМешке = вМешке(who, кусочек.что());
            if (!вМешке.isEmpty()) {
                this.благодарить = true;
                this.начатьЕсть(who, вМешке);
                McFriend.LOGGER.info("Боря: ем, что ты дал на «дашь откусить?» — {}", вМешке.getHoverName().getString());
            } else {
                Remark.сказать(who, Lines.ЕДА_СПАСИБО, null);
                this.кончил = true;
            }
        } else {
            ItemStack своё = выбрать(who, сыт);
            if (своё.isEmpty() || who.найдиЕды() != null && !(сыт < 7.0)) {
                this.отдатьС = 0L;
                this.кинутьВ = 0L;
                switch (this.план) {
                    case СУНДУК:
                        this.шаг = Поесть.Шаг.К_СУНДУКУ;
                        this.ухожу(who);
                        break;
                    case ОХОТА:
                        this.шаг = Поесть.Шаг.ОХОТА;
                        this.ухожу(who);
                        this.взятьОружие(who);
                        if (!who.switched("ходить за мной")) {
                            Remark.сказать(who, Lines.ЕДА_ОХОТА, this.охотаЧья, Set.of("охота"));
                        }
                        break;
                    case ПРОСИТЬ:
                        this.шаг = Поесть.Шаг.ПРОСИТ;
                        break;
                    case ОБХОД:
                        this.шаг = Поесть.Шаг.ОБХОДИТ;
                        this.начатьОбход(who, мир);
                        break;
                    case ДОМОЙ:
                        this.шаг = Поесть.Шаг.ДОМОЙ;
                        Remark.сказать(who, Lines.ЕДА_ДОМОЙ, null);
                        break;
                    case К_ТЕБЕ:
                        this.шаг = Поесть.Шаг.К_ТЕБЕ;
                        this.просить(Lines.ЕДА_ПРИШЁЛ, мир.getGameTime() + 6000L);
                        break;
                    case ОТДАТЬ:
                        this.шаг = Поесть.Шаг.ОТДАЁТ;
                        break;
                    case ДЕРЕВНЯ:
                        this.сундук = this.чужой.где();
                        this.шаг = Поесть.Шаг.К_СУНДУКУ;
                        this.чужойС = мир.getGameTime();
                        this.сказалЧужой = false;
                        this.ухожу(who);
                        McFriend.LOGGER
                            .info(
                                "Боря: голоден, еды нигде нет — иду в дом жителя к сундуку {}{}",
                                this.сундук.toShortString(),
                                this.чужой.твой() ? " (сундук поставил игрок)" : ""
                            );
                        break;
                    case НАВЕРХ:
                        this.шаг = Поесть.Шаг.НАВЕРХ;
                        break;
                    default:
                        this.кончил = true;
                }

                McFriend.LOGGER.info("Боря: голоден, сытость {} — {}", String.format(Locale.ROOT, "%.1f", сыт), this.doing());
            } else {
                this.начатьЕсть(who, своё);
            }
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.кончил && who.level() instanceof ServerLevel мир) {
            long var5 = мир.getGameTime();
            this.показ(who, var5);
            this.отложенное(who);
            if (this.шаг != Поесть.Шаг.ПРОСИТ && who.подобрал() != null) {
                this.взятоДо = Math.max(this.взятоДо, who.подобрал().когда());
            }

            if (!this.ищетСебе(who) || !this.кБрошенному(who, мир, var5)) {
                if (this.чужой == null || !this.изДеревни(who, мир, var5)) {
                    if (who.найдиЕды() != null && who.найдиЕдыПозвал() && this.шаг != Поесть.Шаг.ОТДАЁТ && this.шаг != Поесть.Шаг.ЕСТ) {
                        McFriend.LOGGER.info("Боря: «Найди еды» — ты позвал, бросаю «{}», несу тебе, что добыл", this.doing());
                        if (this.trip >= 0 && who.trip() == this.trip) {
                            who.stop();
                        }

                        this.trip = -1;
                        this.шаг = Поесть.Шаг.ОТДАЁТ;
                        this.отдатьС = 0L;
                        this.кинутьВ = 0L;
                    }

                    switch (this.шаг) {
                        case ЕСТ:
                            this.есть(who);
                            break;
                        case К_СУНДУКУ:
                        case СУНДУК:
                            this.кСундуку(who, мир, var5);
                            break;
                        case ОХОТА:
                            this.охота(who, мир, var5);
                            break;
                        case ПОДБИРАЕТ:
                            this.подбирать(who, мир, var5);
                            break;
                        case ПРОСИТ:
                            this.просить(who, мир, var5);
                            break;
                        case ОБХОДИТ:
                            this.обходить(who, мир, var5);
                            break;
                        case ДОМОЙ:
                            this.домой(who, мир, var5);
                            break;
                        case К_ТЕБЕ:
                            this.кТебе(who, мир, var5);
                            break;
                        case ОТДАЁТ:
                            this.отдать(who, мир, var5);
                            break;
                        case НАВЕРХ:
                            this.наверх(who, мир, var5);
                    }
                }
            }
        }
    }

    boolean ищетСебе(BoryaEntity who) {
        return (
                this.шаг == Поесть.Шаг.ОХОТА
                    || this.шаг == Поесть.Шаг.ОБХОДИТ
                    || this.шаг == Поесть.Шаг.К_СУНДУКУ
                    || this.шаг == Поесть.Шаг.СУНДУК
                    || this.шаг == Поесть.Шаг.ДОМОЙ
                    || this.шаг == Поесть.Шаг.К_ТЕБЕ
                    || this.шаг == Поесть.Шаг.НАВЕРХ
            )
            && (who.найдиЕды() == null || сытость(who) < 7.0);
    }

    private boolean кБрошенному(BoryaEntity who, ServerLevel мир, long сейчас) {
        if (this.кБрошеннойШёл) {
            ItemStack своё = выбрать(who, сытость(who));
            if (!своё.isEmpty()) {
                this.кБрошеннойШёл = false;
                McFriend.LOGGER.info("Боря: голоден, искал еду — поднял, что ты кинул: ем {}", своё.getHoverName().getString());
                this.начатьЕсть(who, своё);
                return true;
            }
        }

        ItemEntity вещь = null;

        for (ItemEntity e : мир.getEntitiesOfClass(
            ItemEntity.class,
            who.getBoundingBox().inflate(8.0),
            ex -> ex.isAlive() && ex.getOwner() instanceof ServerPlayer && Pickup.лежит(ex) && !who.цветокМусор(ex) && можноИзРук(ex.getItem())
        )) {
            if (вещь == null || e.distanceToSqr(who) < вещь.distanceToSqr(who)) {
                вещь = e;
            }
        }

        if (вещь == null) {
            if (this.кБрошеннойШёл) {
                this.кБрошеннойШёл = false;
                if (this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                    this.trip = -1;
                }
            }

            return false;
        } else {
            if (!this.кБрошеннойШёл) {
                McFriend.LOGGER.info("Боря: голоден, ищу еду — ты кинул {}, беру", вещь.getItem().getHoverName().getString());
            }

            this.кБрошеннойШёл = true;
            this.смотреть(who, вещь);
            if (Pickup.достаёт(who, вещь)) {
                if (this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                    this.trip = -1;
                }

                if (вещь.hasPickUpDelay()) {
                    вещь.setNoPickUpDelay();
                }

                who.притянуть(вещь);
                return true;
            } else {
                if (сейчас - this.кБрошеннойПослал >= 20L || who.цельХода() == null) {
                    this.кБрошеннойПослал = сейчас;
                    if (who.sendTo(вещь.blockPosition())) {
                        this.trip = who.trip();
                    }
                }

                return true;
            }
        }
    }

    private boolean изДеревни(BoryaEntity who, ServerLevel мир, long сейчас) {
        if (!who.switched("ходить за мной")) {
            return false;
        } else if (сейчас - this.чужойС > 600L) {
            McFriend.LOGGER.info("Боря: в доме жителя уже 30 с — бросаю, к тебе");
            this.кончил = true;
            return true;
        } else if (ДомЖителя.злыеРядом(мир, who.position())) {
            McFriend.LOGGER.info("Боря: в деревне злой — бросаю поход за едой, к тебе");
            ДомЖителя.кТебе(who);
            this.кончил = true;
            return true;
        } else {
            return false;
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.вРуке) {
            who.stopUsingItem();
        }

        if (this.уходилСКнопки && who.switched("ходить за мной")) {
            who.заМнойОтсюда(null, 0L);
            McFriend.LOGGER.info("Боря: с «Иди за мной» ходил есть — полминуты стоянки считаю заново");
        }

        this.уходилСКнопки = false;
        this.чужой = null;
        this.снять(who);
        this.отдатьНазад(who);
        this.обходШире = false;
        who.голод().неЖдать();
        this.спросил = false;
        if (this.открыт != null && who.level() instanceof ServerLevel мир) {
            Box.close(мир, this.открыт);
        }

        this.открыт = null;
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        this.trip = -1;
        who.hurry(false);
        who.догоняет(false);
        who.вплавь(false);
        who.строить(false);
        who.неХочу("голод: охота");
        this.смотреть(who, null);
        if (this.убратьТопор) {
            ItemStack рука = who.getMainHandItem();
            if (Axes.ступень(рука) > 0) {
                who.setItemInHand(InteractionHand.MAIN_HAND, who.stow(рука));
            }

            this.убратьТопор = false;
        }

        this.планДо = 0L;
        this.зверь = null;
        this.ты = null;
    }

    private Поесть.План спланировать(BoryaEntity who, ServerLevel мир, double сыт) {
        Поесть.План п = this.выбратьПлан(who, мир, сыт);
        return this.сперваНаверх(who, мир, п) ? Поесть.План.НАВЕРХ : п;
    }

    private boolean сперваНаверх(BoryaEntity who, ServerLevel мир, Поесть.План п) {
        return (п == Поесть.План.СУНДУК || п == Поесть.План.ДЕРЕВНЯ || п == Поесть.План.ОХОТА || п == Поесть.План.ОБХОД || п == Поесть.План.ДОМОЙ)
            && мир.getGameTime() >= this.наверхНеДо
            && !WalkerEntity.выбрался(мир, who.blockPosition())
            && !who.шахта().глубоко(who);
    }

    private Поесть.План выбратьПлан(BoryaEntity who, ServerLevel мир, double сыт) {
        this.сундук = null;
        this.зверь = null;
        this.ты = null;
        this.чужой = null;
        if (!свободен(who, сыт)) {
            return Поесть.План.НИЧЕГО;
        }

        if (who.шахта().глубоко(who)) {
            this.ты = кого(who, мир, мир.getGameTime());
            return this.ты != null ? Поесть.План.ПРОСИТЬ : Поесть.План.НИЧЕГО;
        }

        if (who.вПутиДомой()) {
            if (можноОхотиться(who, мир, сыт)) {
                this.зверь = this.найтиЗверя(who, мир, 16, мир.getGameTime());
                if (this.зверь != null) {
                    return Поесть.План.ОХОТА;
                }
            }

            return Поесть.План.НИЧЕГО;
        } else {
            boolean кнопка = who.switched("ходить за мной");
            long сейчас = мир.getGameTime();
            this.сундук = сундукСЕдой(who, мир, кнопка ? 32 : 64);
            if (this.сундук != null) {
                return Поесть.План.СУНДУК;
            }

            ServerPlayer ты = кого(who, мир, сейчас);
            if (ты != null && who.погода().снаружиДождь() && (!who.погода().вУкрытии() || ты.distanceTo(who) > 6.0)) {
                ты = null;
            }

            if (ты != null && who.голод().сразуПросит()) {
                this.ты = ты;
                this.просить(Lines.ЕДА_ЛЕНЬ, сейчас + 600L);
                return Поесть.План.ПРОСИТЬ;
            }

            boolean охота = можноОхотиться(who, мир, сыт);
            if (охота) {
                this.зверь = this.найтиЗверя(who, мир, кнопка ? 16 : 64, сейчас);
                if (this.зверь != null) {
                    return Поесть.План.ОХОТА;
                }
            }

            if (кнопка) {
                if (this.вДеревню(who, мир, true, сейчас)) {
                    return Поесть.План.ДЕРЕВНЯ;
                }

                this.ты = ты;
                return ты != null ? Поесть.План.ПРОСИТЬ : Поесть.План.НИЧЕГО;
            } else {
                ServerPlayer рядом = рядом(who, мир);
                HomeMemory.Дом дом = who.дом().дом();
                if (рядом == null && сыт < 3.0) {
                    if (this.вДеревню(who, мир, false, сейчас)) {
                        return Поесть.План.ДЕРЕВНЯ;
                    }

                    if (дом != null && вдалиОтДома(who)) {
                        return Поесть.План.ДОМОЙ;
                    }

                    if (дом == null) {
                        this.кТебе = ктоНибудь(who, мир);
                        if (this.кТебе != null) {
                            return Поесть.План.К_ТЕБЕ;
                        }
                    }
                }

                if (охота && !who.голод().обошёлНедавно(сейчас) && !who.getTags().contains("голод_без_обхода")) {
                    return Поесть.План.ОБХОД;
                }

                if (this.вДеревню(who, мир, false, сейчас)) {
                    return Поесть.План.ДЕРЕВНЯ;
                }

                if (ты != null) {
                    this.ты = ты;
                    return Поесть.План.ПРОСИТЬ;
                }

                if (рядом == null && охота) {
                    this.кТебе = ктоНибудь(who, мир);
                    if (this.кТебе != null) {
                        return Поесть.План.К_ТЕБЕ;
                    }
                }

                return Поесть.План.НИЧЕГО;
            }
        }
    }

    private boolean вДеревню(BoryaEntity who, ServerLevel мир, boolean кнопка, long сейчас) {
        this.чужой = ДомЖителя.найти(who, мир, кнопка, this.чужиеНедостать, сейчас);
        return this.чужой != null;
    }

    private static boolean вдалиОтДома(BoryaEntity who) {
        HomeMemory.Дом дом = who.дом().дом();
        return дом == null || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > 64.0;
    }

    static ServerPlayer рядом(BoryaEntity who, ServerLevel мир) {
        if (who.шахта().тыНедоступен()) {
            return null;
        }

        ServerPlayer ближний = null;
        double ближе = 4096.0;

        for (ServerPlayer п : мир.players()) {
            double d = п.distanceToSqr(who);
            if (п.isAlive() && !п.isSpectator() && d <= ближе) {
                ближний = п;
                ближе = d;
            }
        }

        return ближний;
    }

    private static ServerPlayer ктоНибудь(BoryaEntity who, ServerLevel мир) {
        if (who.шахта().тыНедоступен()) {
            return null;
        }

        ServerPlayer ближний = null;
        double ближе = Double.MAX_VALUE;

        for (ServerPlayer п : мир.players()) {
            double d = п.distanceToSqr(who);
            if (п.isAlive() && !п.isSpectator() && d < ближе) {
                ближний = п;
                ближе = d;
            }
        }

        return ближний;
    }

    private static boolean можноОхотиться(BoryaEntity who, ServerLevel мир, double сыт) {
        return сыт < 2.0 || !who.погода().снаружиДождь() && !Sleep.ночь(мир) && !Tiredness.устал(who);
    }

    private static boolean свободен(BoryaEntity who, double сыт) {
        Task дело = who.tasks().current();
        if (дело instanceof Поесть) {
            return true;
        } else if (Sleep.пораСпать(who)) {
            return false;
        } else {
            return дело != null
                    && !(дело instanceof NothingToDo)
                    && !(дело instanceof HomeIdle)
                    && !(дело instanceof УВхода)
                    && !(дело instanceof Follow)
                    && !(дело instanceof Hide)
                    && !(дело instanceof Блоки)
                ? сыт < (вдалиОтДома(who) ? 3.0 : 2.0)
                : true;
        }
    }

    private static ServerPlayer кого(BoryaEntity who, ServerLevel мир, long сейчас) {
        if (!who.злится() && who.голод().можноПросить(who, сейчас) && !who.шахта().тыНедоступен()) {
            ServerPlayer ближний = null;
            double ближе = 4096.0;

            for (ServerPlayer п : мир.players()) {
                if (п.isAlive() && !п.isSpectator()) {
                    double d = п.distanceToSqr(who);
                    if (d <= ближе) {
                        ближний = п;
                        ближе = d;
                    }
                }
            }

            return ближний;
        } else {
            return null;
        }
    }

    private void ухожу(BoryaEntity who) {
        if (who.switched("ходить за мной")) {
            this.уходилСКнопки = true;
            if (!who.голод().ушёлСКнопки()) {
                who.голод().ушёлСКнопки(true);
                Remark.сказать(who, Lines.ЕДА_СХОЖУ, null);
            }
        }
    }

    static double сытость(BoryaEntity who) {
        return who.meters().value("сытость");
    }

    static boolean плохая(ItemStack s) {
        FoodProperties еда = s.get(DataComponents.FOOD);
        if (еда != null && !s.is(Items.CHICKEN)) {
            for (PossibleEffect что : еда.effects()) {
                if (!что.effect().getEffect().value().isBeneficial()) {
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    static boolean особая(ItemStack s) {
        return s.is(Items.GOLDEN_APPLE)
            || s.is(Items.ENCHANTED_GOLDEN_APPLE)
            || s.is(Items.GOLDEN_CARROT)
            || s.is(Items.CHORUS_FRUIT)
            || s.is(Items.SUSPICIOUS_STEW);
    }

    public static boolean можноСамому(ItemStack s) {
        return Food.edible(s) && !плохая(s) && !особая(s);
    }

    static boolean можноИзРук(ItemStack s) {
        return можноСамому(s) || s.is(Items.GOLDEN_CARROT);
    }

    public static ItemStack выбрать(BoryaEntity who, double сыт) {
        Meter сытость = who.meters().get("сытость");
        double место = (сытость == null ? 10.0 : сытость.max()) - сыт;
        ItemStack лучшая = ItemStack.EMPTY;
        double меньше = Double.MAX_VALUE;
        Container мешок = who.bag();

        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (можноСамому(s)) {
                double даёт = Food.restores(s);
                if (даёт <= место && даёт < меньше) {
                    лучшая = s;
                    меньше = даёт;
                }
            }
        }

        return лучшая;
    }

    static double запас(BoryaEntity who) {
        double всего = 0.0;
        Container мешок = who.bag();

        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (можноСамому(s)) {
                всего += Food.restores(s) * s.getCount();
            }
        }

        return всего;
    }

    private void начатьЕсть(BoryaEntity who, ItemStack что) {
        this.шаг = Поесть.Шаг.ЕСТ;
        this.еда = что;
        this.просьба = null;
        if (who.найдиЕды() != null) {
            this.елСам = true;
            Remark.сказать(who, Lines.НАЙДИ_СЪЕЛ, null, Set.of("охота"));
        } else if (СЫРОЕ.contains(что.getItem()) && who.getRandom().nextFloat() < 0.3F) {
            Remark.сказать(who, Lines.ЕДА_СЫРОЕ, null);
        }

        this.вРуке = false;
        this.костюм = ItemStack.EMPTY;
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
            this.trip = -1;
        }

        ItemStack держал = who.getMainHandItem();
        ItemStack неВлезло = держал.isEmpty() ? ItemStack.EMPTY : who.stow(держал);
        if (неВлезло.isEmpty()) {
            this.костюм = что.copyWithCount(1);
            who.setItemInHand(InteractionHand.MAIN_HAND, this.костюм);
            who.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
            this.вРуке = true;
        } else {
            who.setItemInHand(InteractionHand.MAIN_HAND, неВлезло);
        }

        this.пауза = Settings.get().eatPause();
        this.ждал = 0;
        this.жевал = 0;
        this.жевать = Math.max(1, Food.chewTicks(что) - 1);
    }

    private void есть(BoryaEntity who) {
        if (this.еда.isEmpty()) {
            this.снять(who);
            this.поел(who);
        } else if (this.ждал < this.пауза) {
            this.ждал++;
            if (this.ждал == this.пауза && this.вРуке) {
                who.startUsingItem(InteractionHand.MAIN_HAND);
            }
        } else if (++this.жевал >= this.жевать) {
            if (this.вРуке && !who.isUsingItem()) {
                this.снять(who);
                this.поел(who);
            } else {
                if (this.вРуке) {
                    who.stopUsingItem();
                }

                String имя = this.еда.getHoverName().getString();
                double даёт = Food.eat(who.bag(), this.еда);
                Meter сытость = who.meters().get("сытость");
                if (сытость != null) {
                    сытость.add(даёт);
                }

                who.усталость().поел(who);
                who.level().playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.PLAYER_BURP, SoundSource.NEUTRAL, 0.4F, 1.0F);
                McFriend.LOGGER
                    .info(
                        "Боря: съел {} — сытости прибыло {}, теперь {}",
                        имя,
                        String.format(Locale.ROOT, "%.1f", даёт),
                        String.format(Locale.ROOT, "%.1f", сытость(who))
                    );
                this.снять(who);
                this.поел(who);
            }
        }
    }

    private void поел(BoryaEntity who) {
        double сыт = сытость(who);
        if (this.благодарить) {
            this.благодарить = false;
            Remark.сказать(who, this.своё ? Lines.ЕДА_МОЁ_СПАСИБО : Lines.ЕДА_СПАСИБО, null);
        }

        if (сыт >= 5.0 && who.голод().ушёлСКнопки()) {
            who.голод().ушёлСКнопки(false);
            who.голод().поелСКнопки(who.switched("ходить за мной"));
        }

        ItemStack ещё = сыт < 7.0 ? выбрать(who, сыт) : ItemStack.EMPTY;
        if (!ещё.isEmpty()) {
            this.начатьЕсть(who, ещё);
        } else if (!this.охотился || !(who.level() instanceof ServerLevel мир && this.охотаДальше(who, мир, мир.getGameTime()))) {
            this.кончил = true;
        }
    }

    private void снять(BoryaEntity who) {
        this.еда = ItemStack.EMPTY;
        if (this.вРуке) {
            this.вРуке = false;
            if (who.getMainHandItem() == this.костюм) {
                who.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                who.setDropChance(EquipmentSlot.MAINHAND, 2.0F);
            } else {
                Container мешок = who.bag();

                for (int i = 0; i < мешок.getContainerSize(); i++) {
                    if (мешок.getItem(i) == this.костюм) {
                        мешок.setItem(i, ItemStack.EMPTY);
                        break;
                    }
                }
            }

            this.костюм = ItemStack.EMPTY;
        }
    }

    static BlockPos сундукСЕдой(BoryaEntity who, ServerLevel мир, int даль) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом != null && !(Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > даль + 24)) {
            int cx = Mth.floor(дом.x());
            int cz = Mth.floor(дом.z());
            BlockPos лучший = null;
            double ближе = (double)даль * даль;

            for (BlockPos p : BlockPos.betweenClosed(cx - 24, дом.низ() - 1, cz - 24, cx + 24, дом.верх() + 1, cz + 24)) {
                if (мир.isLoaded(p) && мир.getBlockState(p).getBlock() instanceof ChestBlock && !Box.trapped(мир, p) && BoryaBed.вДоме(дом, p)) {
                    double d = who.distanceToSqr(Vec3.atCenterOf(p));
                    if (!(d > ближе)) {
                        Container ящик = Box.at(мир, p);
                        if (ящик != null && Box.has(ящик, Поесть::можноСамому)) {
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

    private void кСундуку(BoryaEntity who, ServerLevel мир, long сейчас) {
        if (this.сундук == null) {
            this.кончил = true;
        } else if (this.шаг == Поесть.Шаг.К_СУНДУКУ) {
            if (this.подойти(who, this.сундук, 1.8)) {
                if (this.чужой != null && !this.чужой.твой() && !this.сказалЧужой) {
                    this.сказалЧужой = true;
                    Remark.сказать(who, Lines.ЕДА_ЖИТЕЛЬ, null);
                }

                who.stop();
                this.trip = -1;
                Box.open(мир, this.сундук);
                this.открыт = this.сундук;
                this.смотреть(who, Vec3.atCenterOf(this.сундук));
                this.шаг = Поесть.Шаг.СУНДУК;
                this.паузаДо = сейчас + 10L;
            } else {
                if (this.чужой != null && сейчас - this.шагС > 300L) {
                    McFriend.LOGGER.info("Боря: голоден — до сундука в доме жителя {} не дошёл за 15 с, 5 минут к нему не иду", this.сундук.toShortString());
                    this.чужиеНедостать.put(this.сундук.asLong(), сейчас + 6000L);
                    this.кончил = true;
                } else if (сейчас - this.шагС > 1200L) {
                    McFriend.LOGGER.info("Боря: голоден — до сундука {} не дошёл", this.сундук.toShortString());
                    this.кончил = true;
                }
            }
        } else {
            this.смотреть(who, Vec3.atCenterOf(this.сундук));
            if (сейчас >= this.паузаДо) {
                if (!this.взял) {
                    this.взятьЕду(who, мир);
                    who.swing(InteractionHand.MAIN_HAND);
                    this.взял = true;
                    this.паузаДо = сейчас + 10L;
                } else {
                    Box.close(мир, this.сундук);
                    this.открыт = null;
                    this.смотреть(who, null);
                    this.поел(who);
                }
            }
        }
    }

    private void взятьЕду(BoryaEntity who, ServerLevel мир) {
        Container ящик = Box.at(мир, this.сундук);
        if (ящик != null) {
            double есть = запас(who);
            List<Integer> места = new ArrayList<>();

            for (int i = 0; i < ящик.getContainerSize(); i++) {
                if (можноСамому(ящик.getItem(i))) {
                    места.add(i);
                }
            }

            места.sort(Comparator.comparingDouble(ix -> Food.restores(ящик.getItem(ix))));
            int взял = 0;

            for (int i : места) {
                ItemStack стопка;
                for (стопка = ящик.getItem(i); есть < 10.0 && !стопка.isEmpty(); взял++) {
                    ItemStack один = стопка.split(1);
                    if (!who.stow(один).isEmpty()) {
                        стопка.grow(1);
                        есть = 10.0;
                        break;
                    }

                    есть += Food.restores(один);
                }

                ящик.setItem(i, стопка.isEmpty() ? ItemStack.EMPTY : стопка);
                if (есть >= 10.0) {
                    break;
                }
            }

            ящик.setChanged();
            McFriend.LOGGER.info("Боря: голоден — взял из сундука {} шт. еды, в кармане на {} сытости", взял, String.format(Locale.ROOT, "%.1f", запас(who)));
        }
    }

    static boolean годится(Animal a) {
        EntityType<?> т = a.getType();
        return (т == EntityType.COW || т == EntityType.PIG || т == EntityType.CHICKEN || т == EntityType.SHEEP)
            && a.isAlive()
            && !a.isBaby()
            && !a.hasCustomName()
            && !a.isLeashed();
    }

    private Animal найтиЗверя(BoryaEntity who, ServerLevel мир, int даль, long сейчас) {
        this.недостать.values().removeIf(до -> до < сейчас);
        this.загоны.values().removeIf(з -> з.до() < сейчас);
        Animal лучший = null;
        double ближе = (double)даль * даль;

        for (Animal a : мир.getEntitiesOfClass(Animal.class, who.getBoundingBox().inflate(даль, 8.0, даль), Поесть::годится)) {
            double d = who.distanceToSqr(a);
            if (this.вВоде.contains(a.getUUID())) {
                if (a.isInWater()) {
                    continue;
                }

                this.вВоде.remove(a.getUUID());
            }

            if (!(d > ближе) && !this.недостать.containsKey(a.getUUID()) && !this.вЗагоне(мир, a, сейчас)) {
                лучший = a;
                ближе = d;
            }
        }

        return лучший;
    }

    private boolean вЗагоне(ServerLevel мир, Animal a, long сейчас) {
        Поесть.Загон было = this.загоны.get(a.getUUID());
        if (было != null && было.где().distManhattan(a.blockPosition()) <= 2) {
            return было.да();
        }

        boolean да = загон(мир, a.blockPosition());
        this.загоны.put(a.getUUID(), new Поесть.Загон(да, a.blockPosition(), сейчас + 600L));
        McFriend.LOGGER
            .info("Боря: голоден — {} {}: {}", a.getName().getString(), a.blockPosition().toShortString(), да ? "в загоне, не трогаю" : "не в загоне");
        return да;
    }

    static boolean загон(ServerLevel мир, BlockPos старт) {
        ArrayDeque<BlockPos> очередь = new ArrayDeque<>();
        Set<Long> были = new HashSet<>();
        очередь.add(старт);
        были.add(старт.asLong());
        boolean забор = false;
        int клеток = 0;

        while (!очередь.isEmpty()) {
            BlockPos p = очередь.poll();
            if (Math.abs(p.getX() - старт.getX()) > 16 || Math.abs(p.getZ() - старт.getZ()) > 16 || ++клеток > 400) {
                return false;
            }

            for (Direction сторона : Plane.HORIZONTAL) {
                BlockPos q = p.relative(сторона);
                if (были.add(q.asLong())) {
                    if (!мир.isLoaded(q)) {
                        return true;
                    }

                    BlockState ноги = мир.getBlockState(q);
                    if (заборный(ноги) || заборный(мир.getBlockState(q.above()))) {
                        забор = true;
                    } else if (ноги.getCollisionShape(мир, q).isEmpty()) {
                        очередь.add(q);
                    }
                }
            }
        }

        return забор;
    }

    private static boolean заборный(BlockState s) {
        return s.is(BlockTags.FENCES) || s.is(BlockTags.WALLS) || s.is(BlockTags.FENCE_GATES);
    }

    private void взятьОружие(BoryaEntity who) {
        if (!Снаряжение.лучшийМеч(who).isEmpty()) {
            who.снаряжение().достатьМеч(who, null);
        } else {
            ItemStack топор = Axes.лучший(who);
            if (!топор.isEmpty() && топор != who.getMainHandItem()) {
                Container мешок = who.bag();

                for (int i = 0; i < мешок.getContainerSize(); i++) {
                    if (мешок.getItem(i) == топор) {
                        мешок.setItem(i, who.getMainHandItem());
                        who.setItemInHand(InteractionHand.MAIN_HAND, топор);
                        this.убратьТопор = true;
                        return;
                    }
                }
            }
        }
    }

    private void охота(BoryaEntity who, ServerLevel мир, long сейчас) {
        Animal з = this.зверь;
        if (з == null) {
            this.кончил = true;
        } else if (!з.isAlive()) {
            if (з.getLastHurtByMob() == who) {
                McFriend.LOGGER.info("Боря: голоден — добыл {}", з.getName().getString());
                Remark.сказать(who, Lines.ЕДА_ДОБЫЛ, this.охотаЧья);
                this.ближеК = Double.MAX_VALUE;
                this.ближеВ = сейчас;
                this.гдеУбил = з.position();
                this.шаг = Поесть.Шаг.ПОДБИРАЕТ;
                this.шагС = сейчас;
                Vec3 там = this.гдеУбил;
                who.хочу("голод: охота", e -> e.position().distanceToSqr(там) < 64.0 && сОхоты(e.getItem()), сейчас + 400L + 40L);
            } else {
                this.зверь = null;
                if (!this.охотаДальше(who, мир, сейчас)) {
                    this.кончил = true;
                }
            }
        } else if (сейчас - this.шагС > 600L) {
            McFriend.LOGGER.info("Боря: голоден — {} не догнать, бросаю", з.getName().getString());
            Remark.сказать(who, Lines.ЕДА_УБЕЖАЛ, null);
            this.просить(Lines.ЕДА_ОХОТА_НЕ_ВЫШЛА, сейчас + 600L);
            this.недостать.put(з.getUUID(), сейчас + 1200L);
            this.кончил = true;
        } else {
            who.снаряжение().дерётся(who);
            this.смотреть(who, з);
            if (!(who.distanceTo(з) > 2.6) && who.hasLineOfSight(з)) {
                this.неДошёл = 0;
                this.уБерегаС = -1L;
                if (this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                    this.trip = -1;
                }

                if (сейчас >= this.готовВ) {
                    this.ударить(who, з, сейчас);
                }
            } else {
                this.догнать(who, мир, з, сейчас);
            }
        }
    }

    private void догнать(BoryaEntity who, ServerLevel мир, Animal з, long сейчас) {
        BlockPos там = з.blockPosition();
        boolean ушёл = this.куда == null || там.distSqr(this.куда) > 2.25;
        boolean стоит = this.trip < 0 || who.trip() != this.trip;
        if (з.isInWater() && стоит && this.куда != null && !who.isInWater()) {
            this.trip = -1;
            if (this.уБерегаС < 0L) {
                this.уБерегаС = сейчас;
                McFriend.LOGGER
                    .info("Боря: голоден — {} {} в воде, с берега не достаю, смотрю пару секунд", з.getName().getString(), з.blockPosition().toShortString());
            }

            if (сейчас - this.уБерегаС >= 40L) {
                this.уБерегаС = -1L;
                McFriend.LOGGER
                    .info(
                        "Боря: голоден — {} {} в воде, с берега не достать, бросаю, пока не выйдет на сушу",
                        з.getName().getString(),
                        з.blockPosition().toShortString()
                    );
                this.вВоде.add(з.getUUID());
                Remark.сказать(who, Lines.ЕДА_ЗВЕРЬ_В_ВОДЕ, null);
                if (!this.охотаДальше(who, мир, сейчас)) {
                    this.кончил = true;
                }
            }
        } else {
            this.уБерегаС = -1L;
            if (this.trip >= 0 && who.trip() != this.trip) {
                this.trip = -1;
                if (з.isInWater()) {
                    McFriend.LOGGER
                        .info(
                            "Боря: голоден — {} {} в воде, с берега не достать, бросаю, пока не выйдет на сушу",
                            з.getName().getString(),
                            з.blockPosition().toShortString()
                        );
                    this.вВоде.add(з.getUUID());
                    Remark.сказать(who, Lines.ЕДА_ЗВЕРЬ_В_ВОДЕ, null);
                    if (!this.охотаДальше(who, мир, сейчас)) {
                        this.кончил = true;
                    }

                    return;
                }

                if (!ушёл && ++this.неДошёл >= 2) {
                    McFriend.LOGGER.info("Боря: голоден — до {} {} не дойти, бросаю", з.getName().getString(), там.toShortString());
                    this.неДостать(who, з, сейчас);
                    this.недостать.put(з.getUUID(), сейчас + 1200L);
                    if (!this.охотаДальше(who, мир, сейчас)) {
                        this.кончил = true;
                    }

                    return;
                }

                ушёл = true;
            }

            if (ушёл && сейчас - this.послалВ >= 10L) {
                this.послалВ = сейчас;
                this.куда = там;
                who.hurry(true);
                who.вплавь(false);
                who.строить(з.getY() - who.getY() >= 1.0);
                who.догоняет(who.distanceTo(з) > 6.0);
                if (who.sendTo(там)) {
                    this.trip = who.trip();
                }
            }
        }
    }

    private ServerPlayer ктоЗабрал(ServerLevel мир, List<ItemEntity> лежит) {
        ServerPlayer забрал = null;
        Set<UUID> есть = new HashSet<>();

        for (ItemEntity e : лежит) {
            есть.add(e.getUUID());
        }

        Iterator<Entry<UUID, ItemEntity>> it = this.добыча.entrySet().iterator();

        while (it.hasNext()) {
            Entry<UUID, ItemEntity> было = it.next();
            if (!есть.contains(было.getKey())) {
                it.remove();
                ItemEntity e = было.getValue();
                if (забрал == null) {
                    Item что = e.getItem().getItem();

                    for (ServerPlayer ты : мир.players()) {
                        Map<Item, Integer> было2 = this.былоУТебя.get(ты.getUUID());
                        if (!ты.isSpectator()
                            && ты.position().distanceTo(e.position()) <= 3.0
                            && было2 != null
                            && ты.getInventory().countItem(что) > было2.getOrDefault(что, 0)) {
                            забрал = ты;
                            break;
                        }
                    }
                }
            }
        }

        for (ItemEntity e : лежит) {
            if (this.добыча.putIfAbsent(e.getUUID(), e) == null) {
                Item что = e.getItem().getItem();

                for (ServerPlayer ты : мир.players()) {
                    if (ты.distanceTo(e) <= 32.0) {
                        this.былоУТебя.computeIfAbsent(ты.getUUID(), к -> new HashMap<>()).putIfAbsent(что, ты.getInventory().countItem(что));
                    }
                }
            }
        }

        return забрал;
    }

    private void ударить(BoryaEntity who, Animal з, long сейчас) {
        this.готовВ = сейчас + 12L;
        who.swing(InteractionHand.MAIN_HAND);
        ItemStack рука = who.getMainHandItem();
        boolean оружием = Снаряжение.ступеньМеча(рука) > 0 || Axes.ступень(рука) > 0;
        float сила = оружием ? Снаряжение.урон(рука, з) : 2.0F;
        if (з.hurt(who.damageSources().mobAttack(who), сила)) {
            who.setLastHurtMob(з);
            who.playSound(оружием ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_WEAK, 1.0F, 1.0F);
            if (оружием) {
                рука.hurtAndBreak(1, who, EquipmentSlot.MAINHAND);
            }
        }
    }

    static boolean сОхоты(ItemStack s) {
        return s.has(DataComponents.FOOD) || s.is(Items.LEATHER) || s.is(Items.FEATHER) || s.is(ItemTags.WOOL);
    }

    private void подбирать(BoryaEntity who, ServerLevel мир, long сейчас) {
        List<ItemEntity> лежит = мир.getEntitiesOfClass(
            ItemEntity.class, new AABB(BlockPos.containing(this.гдеУбил)).inflate(8.0), ex -> ex.isAlive() && сОхоты(ex.getItem())
        );
        ServerPlayer забрал = this.ктоЗабрал(мир, лежит);
        if (забрал != null) {
            McFriend.LOGGER.info("Боря: голоден — ты подобрал мою добычу, прошу назад");
            who.bubble().оборвать(this.охотаЧья);
            who.неХочу("голод: охота");
            this.смотреть(who, null);
            this.ты = забрал;
            this.своё = true;
            this.спросил = false;
            this.напомнил = false;
            this.шаг = Поесть.Шаг.ПРОСИТ;
            this.шагС = сейчас;
            this.добыча.clear();
            this.былоУТебя.clear();
        } else {
            boolean притянул = false;

            for (ItemEntity e : лежит) {
                if (e.isAlive() && e.isInWater() && !Pickup.достаёт(who, e) && e.distanceTo(who) <= 4.0 && who.hasLineOfSight(e) && who.притянуть(e)) {
                    McFriend.LOGGER
                        .info(
                            "Боря: голоден — добыча {} на воде в {} бл: притянул к себе",
                            e.getItem().getHoverName().getString(),
                            String.format(Locale.ROOT, "%.1f", e.distanceTo(who))
                        );
                    притянул = true;
                }
            }

            if (притянул) {
                лежит = лежит.stream().filter(Entity::isAlive).toList();
            }

            ItemEntity ближайшее = лежит.stream().min(Comparator.comparingDouble(ex -> ex.distanceToSqr(who))).orElse(null);
            if (ближайшее != null && !Pickup.достаёт(who, ближайшее)) {
                double д = ближайшее.distanceTo(who);
                if (д < this.ближеК - 0.5) {
                    this.ближеК = д;
                    this.ближеВ = сейчас;
                } else if (сейчас - this.ближеВ > 100L) {
                    McFriend.LOGGER
                        .info(
                            "Боря: голоден — к добыче {} не подойти 5 с, бросаю{}",
                            ближайшее.blockPosition().toShortString(),
                            ближайшее.isInWater() ? " (в воде)" : ""
                        );
                    if (ближайшее.isInWater()) {
                        Remark.сказать(who, Lines.ЕДА_МЯСО_В_ВОДЕ, null);
                    }

                    лежит = List.of();
                }
            }

            if (!лежит.isEmpty() && сейчас - this.шагС <= 400L) {
                ItemEntity ближнее = лежит.get(0);

                for (ItemEntity e : лежит) {
                    if (e.distanceToSqr(who) < ближнее.distanceToSqr(who)) {
                        ближнее = e;
                    }
                }

                this.смотреть(who, ближнее);
                if (Pickup.достаёт(who, ближнее)) {
                    if (this.trip >= 0 && who.trip() == this.trip) {
                        who.stop();
                        this.trip = -1;
                    }
                } else {
                    if (сейчас - this.послалВ >= 20L && (who.цельХода() == null || this.куда == null || ближнее.blockPosition().distSqr(this.куда) > 2.25)) {
                        this.послалВ = сейчас;
                        this.куда = ближнее.blockPosition();
                        if (who.sendTo(ближнее.blockPosition())) {
                            this.trip = who.trip();
                        }
                    }
                }
            } else {
                who.неХочу("голод: охота");
                this.смотреть(who, null);
                this.охотился = true;
                this.поел(who);
            }
        }
    }

    private boolean охотаДальше(BoryaEntity who, ServerLevel мир, long сейчас) {
        if (!(запас(who) >= 10.0) && можноОхотиться(who, мир, сытость(who))) {
            Animal ещё = this.найтиЗверя(who, мир, who.switched("ходить за мной") ? 16 : 64, сейчас);
            if (ещё == null) {
                return false;
            }

            this.зверь = ещё;
            this.шаг = Поесть.Шаг.ОХОТА;
            this.шагС = сейчас;
            this.куда = null;
            this.неДошёл = 0;
            this.уБерегаС = -1L;
            this.trip = -1;
            this.взятьОружие(who);
            return true;
        } else {
            return false;
        }
    }

    private void начатьОбход(BoryaEntity who, ServerLevel мир) {
        this.обходТы = рядом(who, мир);
        this.обходС = this.обходТы != null ? this.обходТы.position() : who.position();
        Vec3 к = who.position().subtract(this.обходС);
        this.обходУгол = к.horizontalDistanceSqr() < 1.0 ? who.getRandom().nextDouble() * Math.PI * 2.0 : Math.atan2(к.z, к.x);
        this.обходТочка = 0;
        this.trip = -1;
        McFriend.LOGGER.info("Боря: голоден — зверей в {} бл нет, обхожу округу {}", 64, this.обходТы != null ? "вокруг тебя" : "вокруг себя");
    }

    private void обходить(BoryaEntity who, ServerLevel мир, long сейчас) {
        if (!this.зверьПоПути(who, мир, сейчас, false)) {
            if (this.обходТочка >= 8) {
                who.голод().обошёл(сейчас);
                McFriend.LOGGER.info("Боря: голоден — обошёл округу, зверей нет");
                this.просить(Lines.ЕДА_ОБОШЁЛ, сейчас + 600L);
                this.кончил = true;
            } else if (this.trip >= 0) {
                boolean идёт = who.trip() == this.trip;
                boolean далеко = this.обходТы != null
                    && this.обходТы.isAlive()
                    && this.обходТы.level() == мир
                    && who.distanceTo(this.обходТы) > 64.0 * (this.обходШире ? 2.0 : 1.0);
                boolean стоит = false;
                if (идёт && сейчас - this.точкаПровер >= 60L) {
                    double д = who.position().distanceTo(Vec3.atBottomCenterOf(this.точкаКуда));
                    стоит = д > this.точкаБыло - 2.0;
                    this.точкаБыло = д;
                    this.точкаПровер = сейчас;
                }

                if (!идёт || далеко || стоит || сейчас - this.точкаС >= 600L) {
                    if (идёт) {
                        who.stop();
                    }

                    if (далеко || стоит) {
                        McFriend.LOGGER
                            .info("Боря: голоден — обход: к точке {} {}, дальше", this.обходТочка + 1, далеко ? "ушёл бы от тебя дальше 64" : "не подойти");
                    }

                    this.trip = -1;
                    this.обходТочка++;
                }
            } else {
                boolean вокругТебя = this.обходТы != null && this.обходТы.isAlive() && this.обходТы.level() == мир;
                Vec3 центр = вокругТебя ? this.обходТы.position() : this.обходС;
                double радиус = (this.обходТы != null ? 48.0 : 64.0) * (this.обходШире ? 2.0 : 1.0);
                double угол = this.обходУгол + this.обходТочка * (Math.PI / 4);
                BlockPos куда = null;

                for (double r : new double[]{радиус, радиус - 12.0, радиус - 24.0, радиус + 12.0}) {
                    куда = наЗемле(мир, Mth.floor(центр.x + Math.cos(угол) * r), Mth.floor(центр.z + Math.sin(угол) * r));
                    if (куда != null) {
                        break;
                    }
                }

                if (куда == null) {
                    McFriend.LOGGER.info("Боря: голоден — обход: точка {} из {} в воде, в лаве или не загружена, дальше", this.обходТочка + 1, 8);
                    this.обходТочка++;
                } else {
                    McFriend.LOGGER.info("Боря: голоден — обход: точка {} из {}, {}", this.обходТочка + 1, 8, куда.toShortString());
                    who.hurry(false);
                    who.вплавь(false);
                    who.строить(false);
                    if (who.sendTo(куда)) {
                        this.trip = who.trip();
                        this.точкаС = сейчас;
                        this.точкаКуда = куда;
                        this.точкаБыло = who.position().distanceTo(Vec3.atBottomCenterOf(куда));
                        this.точкаПровер = сейчас;
                    } else {
                        this.обходТочка++;
                    }
                }
            }
        }
    }

    private void домой(BoryaEntity who, ServerLevel мир, long сейчас) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || сейчас - this.шагС > 6000L || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) <= 48.0) {
            this.кончил = true;
        } else if (!this.зверьПоПути(who, мир, сейчас, true)) {
            this.идтиДалеко(who, BlockPos.containing(дом.x(), дом.низ() + 1, дом.z()), сейчас);
        }
    }

    private void кТебе(BoryaEntity who, ServerLevel мир, long сейчас) {
        ServerPlayer ты = this.кТебе;
        if (ты == null
            || !ты.isAlive()
            || ты.level() != мир
            || ты.isSpectator()
            || сейчас - this.шагС > 6000L
            || who.distanceTo(ты) <= 48.0
            || who.шахта().тыНедоступен()) {
            this.кончил = true;
        } else if (!this.зверьПоПути(who, мир, сейчас, true)) {
            this.идтиДалеко(who, ты.blockPosition(), сейчас);
        }
    }

    private void идтиДалеко(BoryaEntity who, BlockPos куда, long сейчас) {
        boolean идёт = this.trip >= 0 && who.trip() == this.trip;
        if ((!идёт || this.куда != null && !(this.куда.distSqr(куда) < 64.0)) && сейчас - this.послалВ >= 40L) {
            this.послалВ = сейчас;
            this.куда = куда;
            who.hurry(true);
            who.вплавь(true);
            who.строить(false);
            if (who.sendTo(куда)) {
                this.trip = who.trip();
            }
        }
    }

    private boolean зверьПоПути(BoryaEntity who, ServerLevel мир, long сейчас, boolean спешит) {
        if ((сейчас - this.шагС) % 20L == 0L && (можноОхотиться(who, мир, сытость(who)) || спешит && сытость(who) < 3.0)) {
            Animal з = this.найтиЗверя(who, мир, 64, сейчас);
            if (з == null) {
                return false;
            }

            McFriend.LOGGER.info("Боря: голоден — по пути нашёл {} {}, охочусь", з.getName().getString(), з.blockPosition().toShortString());
            if (who.hasLineOfSight(з)) {
                Remark.сказать(who, Lines.ЕДА_ЗАМЕТИЛ, null);
            }

            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }

            this.зверь = з;
            this.шаг = Поесть.Шаг.ОХОТА;
            this.шагС = сейчас;
            this.куда = null;
            this.неДошёл = 0;
            this.trip = -1;
            this.ухожу(who);
            this.взятьОружие(who);
            return true;
        } else {
            return false;
        }
    }

    private static BlockPos наЗемле(ServerLevel мир, int x, int z) {
        BlockPos низ = new BlockPos(x, мир.getMinBuildHeight(), z);
        if (!мир.hasChunkAt(низ)) {
            return null;
        }

        BlockPos ноги = new BlockPos(x, мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        return мир.getFluidState(ноги).isEmpty() && мир.getFluidState(ноги.below()).isEmpty() && !Terrain.burning(мир, ноги.below()) ? ноги : null;
    }

    private void просить(BoryaEntity who, ServerLevel мир, long сейчас) {
        ServerPlayer ты = this.ты;
        if (ты == null || !ты.isAlive() || ты.level() != мир || ты.isSpectator()) {
            this.кончил = true;
        } else if (who.шахта().тыНедоступен()) {
            McFriend.LOGGER.info("Боря: голоден — ты в шахте, вниз просить не иду");
            who.голод().неЖдать();
            if (this.спросил) {
                who.голод().непросил();
            }

            this.кончил = true;
        } else {
            long до = this.взятоДо;

            for (BoryaEntity.Подобрал п : who.подобрано()) {
                if (п.когда() > this.взятоДо) {
                    до = Math.max(до, п.когда());
                    if (п.от() == ты) {
                        if (this.разом.isEmpty()) {
                            this.разомС = сейчас;
                        }

                        this.разом.add(п);
                    }
                }
            }

            this.взятоДо = до;
            if (!this.разом.isEmpty()) {
                BoryaEntity.Подобрал ответ = ответ(this.разом);
                if (!можноИзРук(ответ.что()) && сейчас - this.разомС < 80L && едаВместе(who, мир, ты, this.разом, сейчас)) {
                    this.ждать(who, мир, ты, сейчас);
                    return;
                }

                if (this.разом.size() > 1) {
                    McFriend.LOGGER
                        .info(
                            "Боря: голоден — ты кинул разом {} вещей: отвечаю на {}, прочее молча себе",
                            this.разом.size(),
                            ответ.что().getHoverName().getString()
                        );
                }

                this.разом.clear();
                if (this.спросил
                    || this.напомнил
                    || можноИзРук(ответ.что())
                    || ответ.что().is(Items.GOLDEN_APPLE)
                    || ответ.что().is(Items.ENCHANTED_GOLDEN_APPLE)) {
                    this.спросил = false;
                    who.голод().неЖдать();
                    this.дали(who, ты, ответ.что(), сейчас);
                    return;
                }
            }

            if (!this.спросил) {
                double d = who.distanceTo(ты);
                if (!(d > 80.0) && сейчас - this.шагС <= 1200L) {
                    if (d <= 10.0) {
                        this.рядомПросить = true;
                    } else if (d > 16.0) {
                        this.рядомПросить = false;
                    }

                    if (this.неБлиже(who, ты, сейчас) && Teleport.кТебеНетДороги(who, ты, "голоден, иду просить еду")) {
                        this.ближеС = -1L;
                    } else if (!this.рядомПросить) {
                        this.подойти(who, ты.blockPosition(), 3.0);
                    } else if (!Sights.видитТебя(who, ты)) {
                        BlockPos откуда = Sights.откудаВидно(who, ты);
                        this.подойти(who, откуда != null ? откуда : ты.blockPosition(), откуда != null ? 1.0 : 3.0);
                    } else {
                        if (this.trip >= 0 && who.trip() == this.trip) {
                            who.stop();
                            this.trip = -1;
                        }

                        this.смотреть(who, ты);
                        if (!who.bubble().говорит() || сейчас - this.шагС >= 100L) {
                            ResourceLocation вид = this.своё ? Lines.ЕДА_МОЁ : (this.напомнил ? Lines.ЕДА_НАПОМНИТЬ : this.просьба(who, сейчас));
                            if (!Remark.сказать(who, вид, this)) {
                                who.bubble().сказать(фраза(who, вид), "спокойно", this);
                            }

                            this.спросил = true;
                            this.спросилВ = сейчас;
                            this.ждатьДо = сейчас + (this.напомнил ? 30 : 10) * 20L;
                            who.голод().ждать(ты.getUUID());
                            who.голод().попросил(сейчас);
                            McFriend.LOGGER.info("Боря: голоден — прошу у тебя еду ({}), жду ответа колесом", вид.getPath());
                        }
                    }
                } else {
                    this.кончил = true;
                }
            } else if (who.погода().снаружиДождь() && !who.погода().вУкрытии()) {
                McFriend.LOGGER.info("Боря: голоден — пошёл дождь, ждать ответа не стал, прячусь");
                who.голод().неЖдать();
                who.голод().непросил();
                this.кончил = true;
            } else {
                boolean нет = who.голод().ответилНет();
                if (!нет && сейчас <= this.ждатьДо) {
                    this.ждать(who, мир, ты, сейчас);
                } else if (!нет && !this.напомнил && !this.своё) {
                    McFriend.LOGGER.info("Боря: голоден — ты промолчал, напоминаю");
                    this.напомнил = true;
                    this.спросил = false;
                    this.шагС = сейчас - 100L;
                } else {
                    McFriend.LOGGER.info("Боря: голоден — ты {}", нет ? "ответил «Нет»" : "промолчал");
                    who.голод().неЖдать();
                    if (this.своё) {
                        Remark.сказать(who, Lines.ЕДА_МОЁ_НЕТ, null);
                        who.дуться(ты, сейчас + 1200L);
                        who.обиделсяЗаДобычу(сейчас + 1200L);
                    } else {
                        Remark.сказать(who, Lines.ЕДА_НУ_ЛАДНО, null);
                    }

                    this.кончил = true;
                }
            }
        }
    }

    static String фраза(BoryaEntity who, ResourceLocation вид) {
        Lines.Фраза ф = Lines.про(вид, who, who.met(), who.getRandom());
        if (!ф.пусто()) {
            return ф.текст();
        } else {
            return Lines.ЕДА_НАПОМНИТЬ.equals(вид) ? "дай пожалуйста еды чувак" : "есть что поесть?";
        }
    }

    private void ждать(BoryaEntity who, ServerLevel мир, ServerPlayer ты, long сейчас) {
        ItemEntity вещь = брошено(who, мир, ты);
        if (вещь == null) {
            this.смотреть(who, ты);
            if (who.switched("ходить за мной")) {
                if (this.подойти(who, ты.blockPosition(), 3.0) && this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                    this.trip = -1;
                }
            } else {
                if (this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                    this.trip = -1;
                }
            }
        } else {
            this.ждатьДо++;
            this.смотреть(who, вещь);
            if (Pickup.достаёт(who, вещь)) {
                if (this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                    this.trip = -1;
                }
            } else {
                if (сейчас - this.послалВ >= 20L && (who.цельХода() == null || this.куда == null || вещь.blockPosition().distSqr(this.куда) > 2.25)) {
                    this.послалВ = сейчас;
                    this.куда = вещь.blockPosition();
                    if (who.sendTo(вещь.blockPosition())) {
                        this.trip = who.trip();
                    }
                }
            }
        }
    }

    private static ItemEntity брошено(BoryaEntity who, ServerLevel мир, ServerPlayer ты) {
        ItemEntity ближнее = null;

        for (ItemEntity e : мир.getEntitiesOfClass(
            ItemEntity.class, who.getBoundingBox().inflate(8.0), ex -> ex.isAlive() && ex.getOwner() == ты && Pickup.лежит(ex) && !who.цветокМусор(ex)
        )) {
            if (ближнее == null || e.distanceToSqr(who) < ближнее.distanceToSqr(who)) {
                ближнее = e;
            }
        }

        return ближнее;
    }

    private static BoryaEntity.Подобрал ответ(List<BoryaEntity.Подобрал> разом) {
        for (BoryaEntity.Подобрал п : разом) {
            if (можноИзРук(п.что())) {
                return п;
            }
        }

        for (BoryaEntity.Подобрал п : разом) {
            if (п.что().is(Items.GOLDEN_APPLE) || п.что().is(Items.ENCHANTED_GOLDEN_APPLE)) {
                return п;
            }
        }

        return разом.get(0);
    }

    private static boolean едаВместе(BoryaEntity who, ServerLevel мир, ServerPlayer ты, List<BoryaEntity.Подобрал> разом, long сейчас) {
        long с = Long.MAX_VALUE;
        long по = Long.MIN_VALUE;

        for (BoryaEntity.Подобрал п : разом) {
            с = Math.min(с, п.брошено());
            по = Math.max(по, п.брошено());
        }

        for (ItemEntity e : мир.getEntitiesOfClass(
            ItemEntity.class, who.getBoundingBox().inflate(8.0), ex -> ex.isAlive() && ex.getOwner() == ты && можноИзРук(ex.getItem())
        )) {
            long брошен = сейчас - e.getAge();
            if (брошен >= с - 30L && брошен <= по + 30L) {
                return true;
            }
        }

        return false;
    }

    private void дали(BoryaEntity who, ServerPlayer ты, ItemStack дали, long сейчас) {
        McFriend.LOGGER.info("Боря: голоден — ты дал {}", дали.getHoverName().getString());
        if (можноИзРук(дали)) {
            ItemStack вМешке = вМешке(who, дали);
            if (!вМешке.isEmpty()) {
                this.благодарить = true;
                this.начатьЕсть(who, вМешке);
            } else {
                Remark.сказать(who, this.своё ? Lines.ЕДА_МОЁ_СПАСИБО : Lines.ЕДА_СПАСИБО, null);
                this.кончил = true;
            }
        } else if (!дали.is(Items.GOLDEN_APPLE) && !дали.is(Items.ENCHANTED_GOLDEN_APPLE)) {
            this.показать(who, Toss.take(who.bag(), дали, дали.getCount()), ты, сейчас);
            Remark.сказать(who, Lines.ЕДА_НЕ_ЕДА, null);
            if (!this.напомнил) {
                this.напомнил = true;
                this.шагС = сейчас;
            } else {
                this.кончил = true;
            }
        } else {
            if (!Remark.сказать(who, Lines.ЕДА_ЗОЛОТО_ВМЕСТО, this)) {
                who.bubble().сказать(фраза(who, Lines.ЕДА_НАПОМНИТЬ), "спокойно", this);
            }

            this.напомнил = true;
            this.спросил = true;
            this.спросилВ = сейчас;
            this.ждатьДо = сейчас + 600L;
            who.голод().ждать(ты.getUUID());
            McFriend.LOGGER.info("Боря: голоден — ты дал яблоко вместо еды: сберегу, жду обычную еду");
        }
    }

    private static ItemStack вМешке(BoryaEntity who, ItemStack как) {
        Container мешок = who.bag();

        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, как)) {
                return s;
            }
        }

        return ItemStack.EMPTY;
    }

    private boolean подойти(BoryaEntity who, BlockPos куда, double близко) {
        double dx = who.getX() - (куда.getX() + 0.5);
        double dz = who.getZ() - (куда.getZ() + 0.5);
        if (Math.hypot(dx, dz) <= близко && Math.abs(who.getY() - куда.getY()) < 2.5) {
            return true;
        }

        boolean идёт = this.trip >= 0 && who.trip() == this.trip;
        boolean ушла = this.послан == null || this.послан.distSqr(куда) > 9.0;
        if (!идёт || ушла) {
            who.вплавь(true);
            who.строить(false);
            who.hurry(true);
            if (who.sendTo(куда)) {
                this.trip = who.trip();
                this.послан = куда.immutable();
            }
        }

        return false;
    }

    private void попутно(BoryaEntity who, ServerLevel мир, double сыт) {
        if (who.tickCount % 20 == 0) {
            long сейчас = мир.getGameTime();
            if (who.getHealth() < who.getMaxHealth() * 0.35F && сейчас >= this.золотоВ) {
                for (int i = 0; i < who.bag().getContainerSize(); i++) {
                    ItemStack s = who.bag().getItem(i);
                    if (s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE)) {
                        who.eat(мир, s.copyWithCount(1), s.get(DataComponents.FOOD));
                        s.shrink(1);
                        this.золотоВ = сейчас + 600L;
                        Remark.сказать(who, Lines.ЕДА_ЗОЛОТО_СЪЕЛ, null);
                        McFriend.LOGGER.info("Боря: съел золотое яблоко от беды, здоровье {}", who.getHealth());
                        return;
                    }
                }
            }

            if (who.switched("ходить за мной") && сыт >= 5.0 && сыт < 7.0 && сейчас >= this.бурчитВ) {
                if (this.бурчитВ != 0L) {
                    Remark.сказать(who, Lines.ЕДА_БУРЧИТ, null);
                }

                this.бурчитВ = сейчас + (this.бурчитВ == 0L ? 600 + who.getRandom().nextInt(600) : 2400 + who.getRandom().nextInt(1200));
            }

            if (мир.getNearestPlayer(who, 8.0) instanceof ServerPlayer ты && !ты.isSpectator() && who.hasLineOfSight(ты)) {
                if (ты.getFoodData().getFoodLevel() <= 6 && сейчас >= this.отдалСвоюВ && !who.злится()) {
                    for (int i = 0; i < who.bag().getContainerSize(); i++) {
                        ItemStack s = who.bag().getItem(i);
                        if (s.has(DataComponents.FOOD) && !s.is(Items.GOLDEN_APPLE) && !s.is(Items.ENCHANTED_GOLDEN_APPLE)) {
                            this.отдалСвоюВ = сейчас + 6000L;
                            Remark.сказать(who, Lines.ЕДА_ОТДАЁТ_СВОЮ, null);
                            this.отложить(1, ты, сейчас);
                            McFriend.LOGGER.info("Боря: у тебя полоска еды почти пустая — отдал своё");
                            return;
                        }
                    }
                }

                if (тыЕшь(ты) && просилБыКусочек(who, сыт) && who.голод().можноКусочек(сейчас) && Remark.сказать(who, Lines.ЕДА_ТЫ_ЕШЬ, null)) {
                    who.голод().кусочек(ты.getUUID(), сейчас);
                }
            }
        }
    }

    static boolean тыЕшь(Player ты) {
        return ты.isUsingItem() && ты.getUseItem().has(DataComponents.FOOD);
    }

    static boolean просилБыКусочек(BoryaEntity who, double сыт) {
        return сыт < 7.0 && запас(who) <= 0.0 && !(who.tasks().current() instanceof Поесть п && п.шаг == Поесть.Шаг.ЕСТ);
    }

    private void отложить(int сколько, ServerPlayer кому, long сейчас) {
        this.отложено = сколько;
        this.отложеноКому = кому;
        this.отложеноС = сейчас;
    }

    private void отложенное(BoryaEntity who) {
        if (this.отложено != 0 && this.отложеноКому != null) {
            long сейчас = who.level().getGameTime();
            String текст = who.bubble().текст();
            boolean слово = текст != null && СЛОВО_ОТДАТЬ.matcher(текст.toLowerCase(Locale.ROOT)).find();
            if (сейчас - this.отложеноС >= 5L && (слово || !who.bubble().говорит() || сейчас - this.отложеноС >= 100L)) {
                for (int i = 0; i < who.bag().getContainerSize() && this.отложено != 0; i++) {
                    ItemStack s = who.bag().getItem(i);
                    if (s.has(DataComponents.FOOD) && !s.is(Items.GOLDEN_APPLE) && !s.is(Items.ENCHANTED_GOLDEN_APPLE)) {
                        int сколько = this.отложено < 0 ? s.getCount() : Math.min(this.отложено, s.getCount());
                        Toss.подНоги(who, s.split(сколько), this.отложеноКому.position());
                        if (this.отложено > 0) {
                            this.отложено -= сколько;
                        }
                    }
                }

                this.отложено = 0;
                this.отложеноКому = null;
            }
        }
    }

    private boolean заказ(BoryaEntity who, ServerLevel мир) {
        long сейчас = мир.getGameTime();
        ServerPlayer ты = мир.getServer().getPlayerList().getPlayer(who.найдиЕды());
        if (this.приВстрече && this.приВстречеДля != who.найдиЕдыС()) {
            this.приВстрече = false;
        }

        if (ты != null && (сейчас - who.найдиЕдыС() <= 12000L || this.приВстрече)) {
            if (this.приВстрече) {
                if (ты.level() == мир && !(who.distanceTo(ты) > 60.0)) {
                    this.приВстрече = false;
                    this.ты = ты;
                    this.план = Поесть.План.ОТДАТЬ;
                    McFriend.LOGGER.info("Боря: «Найди еды» — ты ближе {} блоков, несу и отдаю", 60);
                    return true;
                } else {
                    return false;
                }
            } else {
                if (who.найдиЕдыПозвал()) {
                    this.ты = ты;
                    this.план = Поесть.План.ОТДАТЬ;
                    return true;
                }

                if (who.погода().снаружиДождь()) {
                    return false;
                }

                if (сейчас < this.планДо) {
                    return this.план != Поесть.План.НИЧЕГО;
                }

                this.планДо = сейчас + 20L;
                if (this.заказС != who.найдиЕдыС()) {
                    this.заказС = who.найдиЕдыС();
                    this.заказГдеТы = ты.position();
                    this.заказЦель = 4 + who.getRandom().nextInt(4);
                    this.заказКругов = 0;
                    this.елСам = false;
                }

                this.ты = ты;
                if (еды(who) >= this.заказЦель) {
                    this.план = Поесть.План.ОТДАТЬ;
                    return true;
                }

                if (who.шахта().глубоко(who)) {
                    this.план = Поесть.План.ОТДАТЬ;
                    return true;
                }

                this.зверь = this.найтиЗверя(who, мир, 64, сейчас);
                Поесть.План п = this.зверь != null ? Поесть.План.ОХОТА : (this.заказКругов < 2 ? Поесть.План.ОБХОД : Поесть.План.ОТДАТЬ);
                if (this.сперваНаверх(who, мир, п)) {
                    this.план = Поесть.План.НАВЕРХ;
                    return true;
                }

                if (п == Поесть.План.ОБХОД) {
                    this.обходШире = this.заказКругов == 1;
                    this.заказКругов++;
                }

                this.план = п;
                return true;
            }
        } else {
            McFriend.LOGGER.info("Боря: «Найди еды» — тебя нет или ищу дольше 10 минут, бросаю");
            who.найдиЕды(null, 0L, false);
            this.приВстрече = false;
            return false;
        }
    }

    private void наверх(BoryaEntity who, ServerLevel мир, long сейчас) {
        if (this.trip < 0 || who.trip() != this.trip) {
            if (WalkerEntity.выбрался(мир, who.blockPosition())) {
                McFriend.LOGGER.info("Боря: голоден — выбрался наверх в {}, ищу еду отсюда", who.blockPosition().toShortString());
                this.кончил = true;
            } else {
                if (this.trip < 0) {
                    who.hurry(false);
                    who.вплавь(true);
                    who.строить(true);
                    if (who.выбратьсяНаверх()) {
                        this.trip = who.trip();
                        McFriend.LOGGER.info("Боря: голоден — под землёй ({}), за едой сперва наверх", who.blockPosition().toShortString());
                        return;
                    }
                }

                this.наверхНеДо = сейчас + 1200L;
                this.кончил = true;
                McFriend.LOGGER.info("Боря: голоден — наверх не выбрался ({}), решаю, как было", who.blockPosition().toShortString());
            }
        }
    }

    private static int еды(BoryaEntity who) {
        int всего = 0;

        for (int i = 0; i < who.bag().getContainerSize(); i++) {
            ItemStack s = who.bag().getItem(i);
            if (s.has(DataComponents.FOOD) && !s.is(Items.GOLDEN_APPLE) && !s.is(Items.ENCHANTED_GOLDEN_APPLE)) {
                всего += s.getCount();
            }
        }

        return всего;
    }

    private void отдать(BoryaEntity who, ServerLevel мир, long сейчас) {
        ServerPlayer ты = this.ты;
        if (ты != null && ты.isAlive() && ты.level() == мир) {
            if (this.отдатьС == 0L) {
                this.отдатьС = сейчас;
                this.далеко = this.заказГдеТы != null && ты.position().distanceTo(this.заказГдеТы) > 24.0;
            }

            if (this.кинутьВ != 0L || !(who.distanceTo(ты) > 3.5) && who.hasLineOfSight(ты)) {
                this.смотреть(who, ты);
                if (this.кинутьВ == 0L) {
                    if (this.trip >= 0 && who.trip() == this.trip) {
                        who.stop();
                        this.trip = -1;
                    }

                    int есть = еды(who);
                    ResourceLocation вид = who.найдиЕдыПозвал()
                        ? (есть == 0 ? Lines.НАЙДИ_ЗА_МНОЙ_ПУСТО : Lines.НАЙДИ_ЗА_МНОЙ_ДЕРЖИ)
                        : (
                            есть == 0
                                ? Lines.НАЙДИ_НИЧЕГО
                                : (this.далеко ? Lines.НАЙДИ_НАШЁЛ_ТЕБЯ : (ты.getInventory().getFreeSlot() < 0 ? Lines.НАЙДИ_ПОЛНЫЙ : Lines.НАЙДИ_ДЕРЖИ))
                        );
                    Set<String> метки = new HashSet<>();
                    метки.add("охота");

                    for (int i = 0; i < who.bag().getContainerSize(); i++) {
                        if (СЫРОЕ.contains(who.bag().getItem(i).getItem())) {
                            метки.add("сырое");
                        }
                    }

                    if (this.елСам) {
                        метки.add("ел сам");
                    }

                    Remark.сказать(who, вид, null, метки);
                    McFriend.LOGGER.info("Боря: «Найди еды» — принёс тебе {} ({})", есть, вид.getPath());
                    if (есть > 0) {
                        this.отложить(-1, ты, сейчас);
                    }

                    this.кинутьВ = сейчас;
                }

                if (who.найдиЕдыЗаМной()) {
                    who.flip("ходить за мной", true);
                }

                who.найдиЕды(null, 0L, false);
                this.кончил = true;
            } else if (who.distanceTo(ты) > 60.0) {
                this.приВстрече = true;
                this.приВстречеДля = who.найдиЕдыС();
                this.кончил = true;
                McFriend.LOGGER.info("Боря: «Найди еды» — ты дальше {} блоков, ношу с собой, отдам при встрече", 60);
            } else if (this.неБлиже(who, ты, сейчас) && Teleport.кТебеНетДороги(who, ты, "«Найди еды», несу тебе")) {
                this.ближеС = -1L;
            } else if (сейчас - this.отдатьС > 6000L) {
                McFriend.LOGGER.info("Боря: «Найди еды» — до тебя не дойти, бросаю");
                who.найдиЕды(null, 0L, false);
                this.кончил = true;
            } else {
                if (сейчас % 10L == 0L || this.взгляд instanceof Animal) {
                    this.смотреть(who, Sights.видитТебя(who, ты) ? ты : null);
                }

                this.идтиДалеко(who, ты.blockPosition(), сейчас);
            }
        } else {
            who.найдиЕды(null, 0L, false);
            this.кончил = true;
        }
    }

    private void просить(ResourceLocation вид, long до) {
        this.просьба = вид;
        this.просьбаДо = до;
    }

    private ResourceLocation просьба(BoryaEntity who, long сейчас) {
        ResourceLocation своя = this.просьба != null && сейчас <= this.просьбаДо ? this.просьба : null;
        this.просьба = null;
        if (Lines.ЕДА_ПРИШЁЛ.equals(своя)) {
            who.голод().дождался(who);
            return своя;
        }

        if (!who.голод().ждалТебя() && !who.голод().ждалБы(who, сейчас)) {
            return своя != null ? своя : Lines.ЕДА_ПРОСИТ;
        }

        who.голод().дождался(who);
        return Lines.ЕДА_ЖДАЛ;
    }

    private void неДостать(BoryaEntity who, Animal з, long сейчас) {
        ResourceLocation вид = з instanceof Cow
            ? Lines.ЕДА_НЕ_ДОСТАТЬ_КОРОВУ
            : (
                з instanceof Pig
                    ? Lines.ЕДА_НЕ_ДОСТАТЬ_СВИНЬЮ
                    : (з instanceof Sheep ? Lines.ЕДА_НЕ_ДОСТАТЬ_ОВЦУ : (з instanceof Chicken ? Lines.ЕДА_НЕ_ДОСТАТЬ_КУРИЦУ : null))
            );
        double выше = з.getY() - who.getY();
        String где = выше > 1.5 ? "выше" : (выше < -1.5 ? "ниже" : "за преградой");
        if (вид != null) {
            Remark.сказать(who, вид, null, Set.of(где));
        }

        this.просить(Lines.ЕДА_ОХОТА_НЕ_ВЫШЛА, сейчас + 600L);
    }

    private void показать(BoryaEntity who, ItemStack что, ServerPlayer ты, long сейчас) {
        this.отдатьНазад(who);
        if (!что.isEmpty()) {
            if (!who.getOffhandItem().isEmpty()) {
                Toss.toss(who, что, ты.getEyePosition());
            } else {
                this.назад = что;
                this.кому = ты;
                this.назадС = сейчас;
                who.setItemInHand(InteractionHand.OFF_HAND, что);
                who.показывать(true);
            }
        }
    }

    private void показ(BoryaEntity who, long сейчас) {
        if (!this.назад.isEmpty()) {
            Vec3 рука = who.position().add(0.0, 1.0, 0.0).add(Vec3.directionFromRotation(0.0F, who.yBodyRot).scale(0.6));
            Gaze.глазами(who, рука);
            if (сейчас - this.назадС > 20L && !who.bubble().говорит() || сейчас - this.назадС > 80L) {
                this.отдатьНазад(who);
            }
        }
    }

    private void отдатьНазад(BoryaEntity who) {
        if (!this.назад.isEmpty()) {
            ItemStack что = who.getOffhandItem();
            who.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            who.показывать(false);
            Gaze.отпустить(who, null);
            if (!что.isEmpty()) {
                Toss.toss(who, что, this.кому != null ? this.кому.getEyePosition() : who.getEyePosition());
            }

            this.назад = ItemStack.EMPTY;
            this.кому = null;
        }
    }

    private void смотреть(BoryaEntity who, Object на) {
        if (this.взгляд != null && this.взгляд != на) {
            Gaze.отпустить(who, this.взгляд);
        }

        this.взгляд = на;
        if (на instanceof Entity кто) {
            Gaze.глазами(who, кто);
        } else if (на instanceof Vec3 точка) {
            Gaze.глазами(who, точка);
        }
    }

    private record Загон(boolean да, BlockPos где, long до) {
    }

    private enum План {
        НИЧЕГО,
        СУНДУК,
        ОХОТА,
        ПРОСИТЬ,
        ОБХОД,
        ДОМОЙ,
        К_ТЕБЕ,
        ОТДАТЬ,
        ДЕРЕВНЯ,
        НАВЕРХ;
    }

    private enum Шаг {
        ЕСТ,
        К_СУНДУКУ,
        СУНДУК,
        ОХОТА,
        ПОДБИРАЕТ,
        ПРОСИТ,
        ОБХОДИТ,
        ДОМОЙ,
        К_ТЕБЕ,
        ОТДАЁТ,
        НАВЕРХ;
    }
}
