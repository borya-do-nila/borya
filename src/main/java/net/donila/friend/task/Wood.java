package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.food.Food;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Moves;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.wood.Axes;
import net.donila.friend.wood.Chops;
import net.donila.friend.wood.Request;
import net.donila.friend.wood.Trees;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class Wood implements Task {
    static final int RANK = 2;
    static final double РУКА = 4.5;
    static final double ПОДОЙТИ = 2.5;
    static final int ЖДАТЬ_ТОПОР = 600;
    static final int ЖДАТЬ_ОТВЕТ = 1200;
    static final int РАДИУС = 128;
    public static int радиус = 128;
    static final int ДАЛЬШЕ = 256;
    static final double ТЫ_ДАЛЕКО = 60.0;
    static final double ПОДОШЁЛ = 60.0;
    static final double ДОЖДЬ_ТЫ_РЯДОМ = 16.0;
    static final double ДОМ_ДАЛЕКО = 100.0;
    static final double К_УКРЫТИЮ = 6.0;
    static final int СТОЛБ_МАКС = 32;
    private static final int ВЗМАХ = 5;
    static final double ПЕРЕПОСЛАТЬ_ДАЛЬШЕ = 3.0;
    private Trees.Поиск поиск;
    private int trip = -1;
    private int наверхТрип = -1;
    private long наверхНеДо;
    static final long НАВЕРХ_СНОВА = 1200L;
    private BlockPos послан;
    private long идтиДо;
    private BlockPos стоять;
    private Trees.Дерево дерево;
    private BlockPos рублю;
    private BlockPos бьёт;
    private double сделано;
    private int взмах;
    private BlockPos прыгнулС;
    private boolean сидит;
    private long прыгнулВ;
    private int неНаЗемле;
    private long паузаДо;
    private Vec3 шагОт;
    private Vec3 шагКуда;
    private int шагТик;
    private int шагТиков;
    private final List<ItemEntity> брошено = new ArrayList<>();
    private long бросилВ = -1L;
    private long подбираюДо = -1L;
    private boolean отдатьСнова;
    private int снова;
    private BoryaEntity.Подобрал виделПодобранное;
    private boolean кончил;
    private boolean уступил;
    private Request просьба;
    static final double ДОСТАЁТ_ВЫСОТА = 2.0;
    static final double ДОСТАЁТ_РЯДОМ = 3.0;
    static final double ДОСТАЁТ_ПАУК = 4.0;
    public static int кубикСтенда = 0;
    private Мастерская мастерская;
    private BlockPos свойВерстак;
    private boolean крафтИдёт;
    private int брёвенДоКрафта;
    private int палокДоКрафта;
    private Request.Шаг послеКрафта;
    private long крафтНеРаньше;
    private int крафтНеВышло;
    static final int КРАФТ_ПОПЫТОК = 2;
    static final double ИДУ_ОТОШЁЛ = 1.5;
    static final double СЕБЕ_ТЫ_ДАЛЕКО = 48.0;
    static final int СЕБЕ_БЕЗ_ДОМА = 32;
    private Request переменДля;
    private int виделПеремен;
    private final LongOpenHashSet плохиеМеста = new LongOpenHashSet();
    private int неДошёл;
    private static final Vec3[] МИМО = new Vec3[]{
        new Vec3(0.35, 0.0, 0.0),
        new Vec3(-0.35, 0.0, 0.0),
        new Vec3(0.0, 0.0, 0.35),
        new Vec3(0.0, 0.0, -0.35),
        new Vec3(0.0, 0.35, 0.0),
        new Vec3(0.0, -0.35, 0.0)
    };
    private final Set<BlockPos> недостать = new HashSet<>();
    private BlockPos недостатьОткуда;
    public static final String ЗА_МНОЙ = "за мной";
    static final int ПОМОЩЬ_БЕЗ_СЧЁТА = 100000;
    static final int РЯДОМ_С_ТОБОЙ = 16;
    static final double ВИДИТ_РУБКУ = 24.0;
    static final long РУБИШЬ_СЕЙЧАС = 100L;
    static final double УХОДИТ_ДАЛЕКО = 20.0;
    static final int ПОСЛЕ_ЗАГРУЗКИ = 200;
    static final int ДАЛЬШЕ_ОТ_ТЕБЯ = 64;
    private long отказалВСерии = -1L;
    static final double ЖДАТЬ_РЯДОМ = 3.0;
    static final int ПОИСКАТЬ_СНОВА = 40;
    private boolean поискДальше;
    private boolean подождуСказал;
    private long ждуИскатьВ;
    private final List<BlockPos> твоёБрёвна = new ArrayList<>();
    static final int ТВОЁ_ВБОК = 2;
    static final int ТВОЁ_ВВЕРХ = 14;
    static final double ШАГ_СКОРОСТЬ = 0.216;
    static final int МОСТ_МАКС = 4;
    private long остатокДо = -1L;
    private BlockPos уОстатка;
    private Object взгляд;
    private Request.Шаг взглядШаг;
    static final double ГЛЯДИТ_НА_ПОДХОДЕ = 32.0;
    static final double СМОТРЕТЬ_НА_ДЕРЕВО = 5.0;
    static final double ДЕРЕВО_ВПЕРЕДИ = 60.0;
    static final int ЗАРАНЕЕ_ОСТАЛОСЬ = 3;
    static final double ВЫШЕ = 1.0;
    static final long ЖДАТЬ_СПУСКА = 1200L;
    static final long ПОПРОБОВАТЬ_СНОВА = 400L;
    private boolean вверхБросал;
    private boolean сказалОтдаю;
    private Vec3 тыГдеБросил;
    static final double ТЫ_НЕ_УБЕЖАЛ = 3.0;
    static final long БРОСИТЬ_НЕ_РАНЬШЕ = 20L;
    static final long БРОСИТЬ_НЕ_ПОЗЖЕ = 40L;
    private long броситьНеРаньше;
    private long броситьНеПозже;
    private long дойтиВ;
    static final double БРОСИТЬ_ОТСЮДА = 5.0;
    private long рядомС = -1L;
    static final int БРОСИТЬ_ЧЕРЕЗ = 20;
    static final int БРОСИТЬ_НА_ХОДУ = 100;
    static final int КТЕБЕ_МАКС = 16;
    static final int КТЕБЕ_ИСКАТЬ = 6;
    static final int ДАЛЕКО_СТОИТ = 40;
    static final int КВЕРХУ_ЖДАТЬ = 600;
    private BlockPos кТебеНиз;
    private int кТебеВерх;
    private long кВерхуС = -1L;
    private long стоитС = -1L;
    private Vec3 стоитГде;
    private long стоитТик = -1L;
    private boolean издали;
    private boolean мешокПолон;
    static final double МЕСТО_РЯДОМ = 16.0;
    private BlockPos сундукКуда;
    private int сундукШаг;
    private boolean домойНекуда;
    private int домойТрип = -1;
    private long домойНеРаньше;
    private int домойПослал;
    static final double ДОМА = 4.0;
    static final double ДОМА_У_СТЕНЫ = 16.0;
    static final int ДОМОЙ_ПОПЫТОК = 5;
    private int лежалоПриВопросе = -1;
    private int заглянуть;
    private static final int ЗАГЛЯНУТЬ_ИДЁТ = 1;
    private static final int ЗАГЛЯНУТЬ_СМОТРИТ = 2;
    private static final int ПУСТО_К_ТЕБЕ = 3;
    private static final double У_СУНДУКА = 5.0;
    private static final long ПУСТО_ИДТИ_ДОЛЬШЕ = 400L;
    private long пустоИдётС = -1L;
    private BlockPos укрытие;

    @Override
    public String name() {
        Request р = this.просьба;
        if (р != null && р.шаг == Request.Шаг.КРАФТ) {
            return "делает топор";
        } else {
            return р == null || !р.себе && (р.тебе < 0 || !топорВДеле(р.шаг)) ? "добыть дерево" : "рубит себе дерево";
        }
    }

    @Override
    public int rank() {
        return 2;
    }

    @Override
    public String doing() {
        Request р = this.просьба;
        if (р == null) {
            return "";
        }

        return switch (р.шаг) {
            case ТОПОР -> р.просилТопор ? "ждёт топор" : "идёт просить топор";
            case ИСКАТЬ -> р.далеко ? "ищет лес" : "ищет дерево";
            case СПРОСИТЬ -> "спрашивает про твоё дерево";
            case ИДТИ -> "идёт к дереву";
            case РУБИТЬ -> (р.помощь ? "помогает, " + р.нарублено : "рубит " + р.нарублено + "/" + р.сколько)
                + (р.столб.isEmpty() ? "" : ", на столбе " + р.столб.size());
            case СПУСК -> "слезает";
            case ОТДАТЬ -> "несёт тебе";
            case СУНДУК -> "несёт в сундук";
            case ПРЯТАТЬСЯ -> "прячется от дождя";
            case ДОЛОЖИТЬ -> "говорит про сундук";
            case ПРИ_ВСТРЕЧЕ -> "отдаёт при встрече";
            case МЕСТО -> "ждёт, когда у тебя будет место";
            case ЖДАТЬ -> "ждёт тебя";
            case КРАФТ -> "делает топор";
        };
    }

    @Override
    public boolean claims(BoryaEntity who) {
        Request р = who.дрова();
        if (!(who.level() instanceof ServerLevel мир && !who.isSleeping() && !who.вОбмороке())) {
            return false;
        } else {
            if (р == null) {
                return помочь(who, мир);
            }

            if (Tiredness.отдыхает(who)) {
                return false;
            }

            if (р.идёт()) {
                return !Sleep.тыЛёг(мир, who) || наВысоте(р);
            }

            ServerPlayer ты = кому(who, мир, р);
            return р.шаг == Request.Шаг.МЕСТО
                ? ты != null && ты.distanceTo(who) <= 16.0 && мир.getGameTime() >= р.ждётДо && влезетЧтоНесёт(who, ты)
                : ты != null && ты.distanceTo(who) <= 60.0 && мир.getGameTime() >= р.неРаньше;
        }
    }

    static boolean отдастСейчас(BoryaEntity who) {
        Request р = who.дрова();
        if (р != null && !р.идёт() && who.level() instanceof ServerLevel мир && !who.isSleeping() && !who.вОбмороке() && !Tiredness.отдыхает(who)) {
            ServerPlayer ты = кому(who, мир, р);
            return р.шаг == Request.Шаг.МЕСТО
                ? ты != null && ты.distanceTo(who) <= 16.0 && мир.getGameTime() >= р.ждётДо && влезетЧтоНесёт(who, ты)
                : р.шаг == Request.Шаг.ПРИ_ВСТРЕЧЕ && ты != null && ты.distanceTo(who) <= 60.0 && мир.getGameTime() >= р.неРаньше;
        } else {
            return false;
        }
    }

    static boolean наВысоте(Request р) {
        return !р.столб.isEmpty() || !р.мост.isEmpty();
    }

    @Override
    public void begin(BoryaEntity who) {
        boolean таЖе = this.просьба != null && this.просьба == who.дрова();
        this.просьба = who.дрова();
        this.поиск = null;
        this.trip = -1;
        this.наверхТрип = -1;
        this.стоять = null;
        this.дерево = null;
        this.рублю = null;
        this.прыгнулС = null;
        this.шагКуда = null;
        this.сидит = false;
        this.паузаДо = 0L;
        this.брошено.clear();
        this.бросилВ = -1L;
        this.подбираюДо = -1L;
        this.отдатьСнова = false;
        this.снова = 0;
        this.рядомС = -1L;
        this.издали = false;
        this.мешокПолон = false;
        this.остатокДо = -1L;
        this.уОстатка = null;
        this.лежалоПриВопросе = -1;
        this.заглянуть = 0;
        this.пустоИдётС = -1L;
        this.взгляд = null;
        this.взглядШаг = null;
        this.недостать.clear();
        this.недостатьОткуда = null;
        this.поискДальше = false;
        this.подождуСказал = false;
        this.ждуИскатьВ = 0L;
        this.твоёБрёвна.clear();
        this.домойТрип = -1;
        this.стоитТик = -1L;
        this.кВерхуС = -1L;
        this.броситьНеПозже = 0L;
        if (!таЖе) {
            this.сказалОтдаю = false;
            this.виделПодобранное = who.подобрал();
            this.домойНекуда = false;
            this.домойПослал = 0;
            this.кТебеНиз = null;
            this.крафтИдёт = false;
            this.крафтНеВышло = 0;
            this.крафтНеРаньше = 0L;
            this.послеКрафта = null;
        }

        this.кончил = false;
        this.уступил = false;
        Request р = this.просьба;
        if (р != null && (р.шаг == Request.Шаг.МЕСТО || р.шаг == Request.Шаг.ПРИ_ВСТРЕЧЕ)) {
            this.сказалОтдаю = false;
        }

        if (р != null && р.спал && р.идёт()) {
            р.спал = false;
            Remark.сказать(who, Lines.ДРОВА_ДОРУБЛЮ, this);
        }

        if (р != null && (р.шаг == Request.Шаг.ИДТИ || р.шаг == Request.Шаг.РУБИТЬ) && !наВысоте(р)) {
            р.шаг = Request.Шаг.ИДТИ;
        }

        McFriend.LOGGER.info("Боря: дрова — {} ({}/{})", р == null ? "?" : р.шаг, р == null ? 0 : р.нарублено, р == null ? 0 : р.сколько);
    }

    @Override
    public void end(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир && this.рублю != null) {
            мир.destroyBlockProgress(who.getId(), this.рублю, -1);
        }

        if (who.level() instanceof ServerLevel мир2) {
            this.бросьКрафт(who, мир2);
        }

        this.рублю = null;
        this.прыгнулС = null;
        this.шагКуда = null;
        this.сидит = false;
        if (this.trip >= 0 && who.trip() == this.trip || this.наверхТрип >= 0 && who.trip() == this.наверхТрип) {
            who.stop();
        }

        who.вплавь(false);
        who.hurry(false);
        who.строить(false);
        this.trip = -1;
        this.наверхТрип = -1;
        this.послан = null;
        this.отпуститьВзгляд(who);
        this.взглядШаг = null;
        убратьТопор(who);
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || this.уступил || who.дрова() == null;
    }

    @Override
    public boolean держит(BoryaEntity who) {
        Request р = who.дрова();
        if (р != null && наВысоте(р)) {
            BlockPos под = who.blockPosition().below();
            boolean наСтолбе = this.прыгнулС != null || р.столб.contains(под) || р.мост.contains(под);
            return наСтолбе && (this.прыгнулС != null || достаёт(who) == null);
        } else {
            return false;
        }
    }

    static Mob достаёт(BoryaEntity who) {
        Enemies враги = who.враги();
        Mob крипер = враги.шипит(who, 8.0);
        if (крипер != null) {
            return крипер;
        }

        Mob стрелок = враги.стрелок(who);
        if (стрелок != null) {
            return стрелок;
        }

        Mob м = враги.нацелился(who);
        if (м == null) {
            return null;
        }

        double поЗемле = Math.hypot(who.getX() - м.getX(), who.getZ() - м.getZ());
        if (м instanceof Spider && поЗемле <= 4.0) {
            return м;
        }

        double рост = м.getBbHeight() > 0.0F ? м.getBbHeight() : 2.0;
        return !(who.getY() - м.getY() >= рост) && !(поЗемле > 3.0) ? м : null;
    }

    @Override
    public void tick(BoryaEntity who) {
        Request р = who.дрова();
        if (р != null && who.level() instanceof ServerLevel мир) {
            this.просьба = р;
            if (who.tickCount >= 200 || (р.себе ? !мир.players().isEmpty() : игрок(мир, р) != null)) {
                this.подобранное(who, р);
                if (!this.шагает(who)) {
                    if (this.держит(who) && this.прыгнулС == null) {
                        Mob внизу = who.враги().нацелился(who);
                        if (внизу != null) {
                            if (!this.сидит) {
                                this.сидит = true;
                                McFriend.LOGGER.info("Боря: на столбе, внизу {} — сижу", внизу.getType().getDescription().getString());
                                Remark.сказать(who, Lines.БОЙ_НА_СТОЛБЕ, this, Enemies.про(внизу));
                            }

                            Gaze.глазами(who, внизу);
                            return;
                        }

                        if (this.сидит) {
                            this.сидит = false;
                            who.eyes().отпустить();
                        }
                    }

                    if (мир.getGameTime() >= this.паузаДо) {
                        if (р.идёт()) {
                            this.бросить(who, мир, р);
                            if (this.уступил) {
                                return;
                            }
                        }

                        if (!р.себе && р.тебе < 0 && !р.сменилась || !this.себе(who, мир, р)) {
                            this.идуСказать(who, р);
                            if (р.шаг != Request.Шаг.КРАФТ && (this.мастерская != null || this.свойВерстак != null)) {
                                this.бросьКрафт(who, мир);
                            }

                            if (р.шаг != this.взглядШаг) {
                                this.отпуститьВзгляд(who);
                                this.взглядШаг = р.шаг;
                            }

                            if (!топорВДеле(р.шаг)) {
                                убратьТопор(who);
                            }

                            switch (р.шаг) {
                                case ТОПОР:
                                    this.топор(who, мир, р);
                                    break;
                                case ИСКАТЬ:
                                    this.искать(who, мир, р);
                                    break;
                                case СПРОСИТЬ:
                                    this.спросить(who, мир, р);
                                    break;
                                case ИДТИ:
                                    this.идти(who, мир, р);
                                    break;
                                case РУБИТЬ:
                                    this.рубить(who, мир, р);
                                    break;
                                case СПУСК:
                                    this.спуск(who, мир, р);
                                    break;
                                case ОТДАТЬ:
                                case ПРИ_ВСТРЕЧЕ:
                                case МЕСТО:
                                    this.отдать(who, мир, р);
                                    break;
                                case СУНДУК:
                                    this.вСундук(who, мир, р);
                                    break;
                                case ПРЯТАТЬСЯ:
                                    this.прятаться(who, мир, р);
                                    break;
                                case ДОЛОЖИТЬ:
                                    this.доложить(who, мир, р);
                                    break;
                                case ЖДАТЬ:
                                    this.ждать(who, мир, р);
                                    break;
                                case КРАФТ:
                                    this.крафт(who, мир, р);
                            }
                        }
                    }
                }
            }
        } else {
            this.кончил = true;
        }
    }

    private void бросить(BoryaEntity who, ServerLevel мир, Request р) {
        if (р.шаг != Request.Шаг.ОТДАТЬ && р.шаг != Request.Шаг.СУНДУК && р.шаг != Request.Шаг.ПРЯТАТЬСЯ) {
            if (Sleep.тыЛёг(мир, who)) {
                if (наВысоте(р)) {
                    р.шаг = Request.Шаг.СПУСК;
                } else {
                    р.спал = true;
                    this.уступил = true;
                    McFriend.LOGGER.info("Боря: дрова — ты лёг, иду спать; утром дорублю ({}/{})", р.нарублено, р.сколько);
                }
            } else {
                if (р.помощь && р.заМной && р.бросил.isEmpty() && ушёлОтРубки(мир, р)) {
                    р.бросил = "за мной";
                    р.ушёл = р.взялсяРядом;
                    McFriend.LOGGER.info("Боря: дрова — кнопка нажата, ты ушёл: бросаю и догоняю ({})", р.нарублено);
                }

                String почему = "";
                if ("хватит".equals(р.бросил) || "не надо".equals(р.бросил) || "за мной".equals(р.бросил)) {
                    почему = р.бросил;
                } else if (дождь(мир, who)) {
                    почему = "дождь";
                } else if (Tiredness.устал(who)) {
                    почему = "устал";
                }

                if (!почему.isEmpty() && (!почему.equals(р.бросил) || р.шаг != Request.Шаг.СПУСК)) {
                    if (!почему.equals(р.бросил)) {
                        р.бросил = почему;
                        McFriend.LOGGER.info("Боря: дрова — бросаю: {} ({}/{})", почему, р.нарублено, р.сколько);
                        if ("дождь".equals(почему)) {
                            Remark.сказать(who, Lines.ДРОВА_ДОЖДЬ_ПОШЁЛ, this);
                        }
                    }

                    this.отпуститьРубку(who, мир);
                    р.шаг = наВысоте(р) ? Request.Шаг.СПУСК : this.кудаНести(who, мир, р);
                }
            }
        }
    }

    private int вернутьНеУмею(BoryaEntity who, ServerPlayer ты) {
        Container мешок = who.bag();
        int вернул = 0;

        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (Axes.ступень(s) > 0 && !Axes.годится(s)) {
                мешок.setItem(i, ItemStack.EMPTY);
                Toss.подНоги(who, s, ты.position());
                вернул++;
            }
        }

        ItemStack вРуке = who.getMainHandItem();
        if (Axes.ступень(вРуке) > 0 && !Axes.годится(вРуке)) {
            who.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            Toss.подНоги(who, вРуке, ты.position());
            вернул++;
        }

        return вернул;
    }

    private static boolean топорВДеле(Request.Шаг шаг) {
        return шаг == Request.Шаг.ТОПОР
            || шаг == Request.Шаг.ИСКАТЬ
            || шаг == Request.Шаг.СПРОСИТЬ
            || шаг == Request.Шаг.ИДТИ
            || шаг == Request.Шаг.РУБИТЬ
            || шаг == Request.Шаг.СПУСК;
    }

    private static void убратьТопор(BoryaEntity who) {
        ItemStack вРуке = who.getMainHandItem();
        if (Axes.ступень(вРуке) > 0) {
            who.setItemInHand(InteractionHand.MAIN_HAND, who.stow(вРуке));
        }
    }

    private void отпуститьРубку(BoryaEntity who, ServerLevel мир) {
        if (this.рублю != null) {
            мир.destroyBlockProgress(who.getId(), this.рублю, -1);
            this.рублю = null;
        }
    }

    public static boolean дождь(ServerLevel мир, BoryaEntity who) {
        BlockPos где = who.blockPosition().above();
        return мир.isRaining() && мир.getBiome(где).value().getPrecipitationAt(где) == Precipitation.RAIN;
    }

    public static boolean будетПроситьТопор(BoryaEntity who) {
        if (Axes.лучший(who).isEmpty() && Axes.умеет() > 0) {
            Request р = who.дрова();
            if (добычаТопор(who, р)) {
                бросьКубик(who, р);
                return р.кубик == 1;
            } else {
                return true;
            }
        } else {
            return false;
        }
    }

    static boolean добычаТопор(BoryaEntity who, Request р) {
        return р != null && !р.помощь && Axes.лучший(who).isEmpty() && Axes.умеет() > 0 && ДеревянныеВещи.добыча();
    }

    static void бросьКубик(BoryaEntity who, Request р) {
        if (р.кубик == 0) {
            if (р.себе || !(who.level() instanceof ServerLevel мир && игрок(мир, р) != null)) {
                р.кубик = 2;
            } else if (кубикСтенда != 1 && кубикСтенда != 2) {
                р.кубик = who.getRandom().nextInt(6) == 0 ? 1 : 2;
            } else {
                р.кубик = кубикСтенда;
            }

            McFriend.LOGGER.info("Боря: дрова — топора нет, «Добыча»: {}", р.кубик == 1 ? "попрошу (1 из 6)" : "сделаю сам в лесу");
        }
    }

    public static boolean отдастКогдаВылезешь(BoryaEntity who) {
        return who.дрова() != null && who.дом().дом() == null;
    }

    private void топор(BoryaEntity who, ServerLevel мир, Request р) {
        if (р.помощь && Axes.лучший(who).isEmpty()) {
            р.руками = true;
        }

        if (!р.руками && !р.делаетТопор && добычаТопор(who, р)) {
            бросьКубик(who, р);
            if (р.кубик == 2) {
                if (ДеревянныеВещи.топорСейчас(who, мир) != null) {
                    р.делаетТопор = true;
                    McFriend.LOGGER.info("Боря: дрова — топора нет: сделаю сам в лесу");
                } else {
                    р.руками = true;
                    McFriend.LOGGER.info("Боря: дрова — топора нет, а лучший здесь не сделать (камня при мне нет): рублю руками, топор потом сразу каменный");
                }
            }
        }

        if (Axes.лучший(who).isEmpty() && !р.руками && !р.делаетТопор && Axes.умеет() > 0) {
            ServerPlayer ты = игрок(мир, р);
            if (ты == null) {
                р.руками = true;
            } else if (!р.просилТопор) {
                if (this.подойти(who, ты.blockPosition(), 4.0) && this.видитТебя(who, ты)) {
                    р.просилТопор = true;
                    р.вопрос = "топор";
                    р.ждётДо = мир.getGameTime() + 600L;
                    int вернул = this.вернутьНеУмею(who, ты);
                    Remark.сказать(who, вернул > 0 ? Lines.ДРОВА_НЕ_УМЕЮ : Lines.ДРОВА_НЕТ_ТОПОРА, this);
                    McFriend.LOGGER.info("Боря: дрова — топора нет{}, прошу", вернул > 0 ? " (таким не умею, вернул " + вернул + ")" : "");
                }
            } else {
                this.смотреть(who, ты.getEyePosition());
                if ("руками".equals(р.ответ) || мир.getGameTime() > р.ждётДо) {
                    р.ответ = "";
                    р.вопрос = "";
                    if (добычаТопор(who, р) && ДеревянныеВещи.топорСейчас(who, мир) != null) {
                        р.делаетТопор = true;
                        Remark.сказать(who, Lines.ИНСТР_САМ_ТОПОР, this);
                        McFriend.LOGGER.info("Боря: дрова — топора не дали: сделаю сам в лесу");
                        return;
                    }

                    р.руками = true;
                    Remark.сказать(who, Lines.ДРОВА_РУКАМИ, this);
                    McFriend.LOGGER.info("Боря: дрова — топора не дали, руками");
                }
            }
        } else {
            this.решитьСколько(who, р);
            this.своиВМешке(who, р);
            р.шаг = Request.Шаг.ИСКАТЬ;
            this.кКрафту(who, мир, р, Request.Шаг.ИСКАТЬ);
        }
    }

    private static boolean полезное(ItemStack s) {
        return s.getItem() instanceof TieredItem || Food.edible(s);
    }

    private void решитьСколько(BoryaEntity who, Request р) {
        if (!р.себе) {
            int ступень = р.руками ? 0 : Axes.ступеньУ(who);
            р.сколько = р.помощь ? 100000 : Axes.сколько(ступень, р.выбрано);
        }

        р.вопрос = "";
    }

    private void своиВМешке(BoryaEntity who, Request р) {
        boolean добыча = ДеревянныеВещи.добыча();
        р.своих = добыча ? ДеревянныеВещи.брёвенВМешке(who) : 0;
        р.своихПалок = добыча ? Box.count(who.bag(), ДеревянныеВещи::палка) : 0;
        if (р.своих > 0 || р.своихПалок > 0) {
            McFriend.LOGGER.info("Боря: дрова — своих в мешке: брёвен {}, палок {} (их не отдам)", р.своих, р.своихПалок);
        }
    }

    private boolean кКрафту(BoryaEntity who, ServerLevel мир, Request р, Request.Шаг после) {
        if (р.делаетТопор
            && Axes.лучший(who).isEmpty()
            && !наВысоте(р)
            && this.прыгнулС == null
            && мир.getGameTime() >= this.крафтНеРаньше
            && ДеревянныеВещи.добыча()) {
            ДеревянныеВещи.Заказ какой = ДеревянныеВещи.топорСейчас(who, мир);
            if (какой == null) {
                return false;
            }

            List<ДеревянныеВещи.Заказ> топор = List.of(какой);
            ДеревянныеВещи.Дерево есть = ДеревянныеВещи.вМешке(who);
            if (ДеревянныеВещи.хватит(есть, топор, false)
                && (
                    ДеревянныеВещи.хватит(есть, топор, true)
                        || ДеревянныеВещи.верстакРядом(мир, who.blockPosition()) != null
                        || ДеревянныеВещи.верстакВМешке(who)
                )) {
                this.отпуститьРубку(who, мир);
                if (this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                }

                this.trip = -1;
                this.послеКрафта = после;
                р.шаг = Request.Шаг.КРАФТ;
                McFriend.LOGGER.info("Боря: дрова — дерева на топор хватает ({}): делаю топор", есть);
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private void крафт(BoryaEntity who, ServerLevel мир, Request р) {
        if (this.мастерская == null) {
            if (!Axes.лучший(who).isEmpty()) {
                McFriend.LOGGER.info("Боря: дрова — топор уже есть");
                this.учестьКрафт(who, р);
                р.делаетТопор = false;
                this.послеКрафта(р);
                return;
            }

            ДеревянныеВещи.Заказ какой = ДеревянныеВещи.топорСейчас(who, мир);
            if (какой == null) {
                McFriend.LOGGER.info("Боря: дрова — лучший топор здесь уже не сделать: рублю руками");
                this.учестьКрафт(who, р);
                р.делаетТопор = false;
                р.руками = true;
                this.послеКрафта(р);
                return;
            }

            if (!this.крафтИдёт) {
                this.крафтИдёт = true;
                this.брёвенДоКрафта = ДеревянныеВещи.брёвенВМешке(who);
                this.палокДоКрафта = Box.count(who.bag(), ДеревянныеВещи::палка);
            }

            BlockPos верстак = ДеревянныеВещи.верстакРядом(мир, who.blockPosition());
            if (верстак == null) {
                if (!ДеревянныеВещи.верстакВМешке(who) && !ДеревянныеВещи.сделатьВерстак(who, мир)) {
                    this.крафтНеВышел(who, мир, р, "на верстак не хватило досок");
                    return;
                }

                верстак = ДеревянныеВещи.гдеПоставить(мир, who, who.blockPosition());
                if (верстак == null || !ДеревянныеВещи.поставитьВерстак(who, мир, верстак)) {
                    this.крафтНеВышел(who, мир, р, "верстак поставить негде");
                    return;
                }

                this.свойВерстак = верстак;
            }

            this.мастерская = new Мастерская(верстак, List.of(какой));
            this.мастерская.безФразы = true;
            if (ДеревянныеВещи.тыРядом(who) != null) {
                Remark.сказать(who, Lines.ИНСТР_ТОПОР_В_ЛЕСУ, this);
            }

            McFriend.LOGGER.info("Боря: дрова — делаю топор у верстака {}{}", верстак.toShortString(), this.свойВерстак != null ? " (свой, поставил)" : "");
        }

        if (this.мастерская.тик(who, мир, this)) {
            boolean сделал = !this.мастерская.сделал.isEmpty();
            String почему = this.мастерская.почему;
            this.мастерская = null;
            this.забратьСвойВерстак(who, мир);
            if (сделал && !Axes.лучший(who).isEmpty()) {
                this.учестьКрафт(who, р);
                р.делаетТопор = false;
                McFriend.LOGGER.info("Боря: дрова — сделал топор в лесу ({}/{})", р.нарублено, р.сколько);
                this.послеКрафта(р);
            } else {
                this.крафтНеВышел(who, мир, р, почему.isEmpty() ? "топора нет" : почему);
            }
        }
    }

    private void учестьКрафт(BoryaEntity who, Request р) {
        if (this.крафтИдёт) {
            this.крафтИдёт = false;
            int ушло = Math.max(0, this.брёвенДоКрафта - ДеревянныеВещи.брёвенВМешке(who));
            if (!р.себе) {
                int изСвоих = Math.min(р.своих, ушло);
                р.своих -= изСвоих;
                р.нарублено = Math.max(0, р.нарублено - (ушло - изСвоих));
            }

            р.своихПалок = Math.max(0, р.своихПалок + Box.count(who.bag(), ДеревянныеВещи::палка) - this.палокДоКрафта);
            McFriend.LOGGER.info("Боря: дрова — на топор и верстак ушло брёвен {}", ушло);
        }
    }

    private void крафтНеВышел(BoryaEntity who, ServerLevel мир, Request р, String почему) {
        this.забратьСвойВерстак(who, мир);
        this.учестьКрафт(who, р);
        this.крафтНеВышло++;
        this.крафтНеРаньше = мир.getGameTime() + 400L;
        if (this.крафтНеВышло >= 2) {
            р.делаетТопор = false;
            р.руками = true;
        }

        McFriend.LOGGER.info("Боря: дрова — топор в лесу не вышел ({}){}", почему, р.руками ? ": рублю руками" : ": попробую у другого дерева");
        this.послеКрафта(р);
    }

    private void послеКрафта(Request р) {
        р.шаг = this.послеКрафта != null ? this.послеКрафта : Request.Шаг.ИДТИ;
        this.послеКрафта = null;
        this.дерево = null;
        this.стоять = null;
    }

    private void забратьСвойВерстак(BoryaEntity who, ServerLevel мир) {
        BlockPos где = this.свойВерстак;
        this.свойВерстак = null;
        if (где != null && мир.getBlockState(где).is(Blocks.CRAFTING_TABLE)) {
            if (где.distToCenterSqr(who.position()) <= 36.0 && ДеревянныеВещи.забратьВерстак(who, мир, где)) {
                McFriend.LOGGER.info("Боря: дрова — забрал свой верстак {}", где.toShortString());
            } else {
                who.запасДерева().уличныйВерстак(где);
                McFriend.LOGGER.info("Боря: дрова — свой верстак {} остался, заберу потом", где.toShortString());
            }
        }
    }

    private void бросьКрафт(BoryaEntity who, ServerLevel мир) {
        if (this.мастерская != null) {
            this.мастерская.бросить(who);
            this.мастерская = null;
        }

        this.забратьСвойВерстак(who, мир);
    }

    private void идуСказать(BoryaEntity who, Request р) {
        if (р.идуОткуда != null) {
            if (р.себе && !бросил(р) && р.шаг != Request.Шаг.РУБИТЬ && топорВДеле(р.шаг)) {
                if (р.шаг == Request.Шаг.ИДТИ && !(Math.hypot(who.getX() - р.идуОткуда.x, who.getZ() - р.идуОткуда.z) < 1.5)) {
                    р.идуОткуда = null;
                    if (ДеревянныеВещи.тыРядом(who) != null) {
                        Vec3 куда = this.дерево != null
                            ? Vec3.atCenterOf(this.дерево.низ()).add(0.0, 1.0, 0.0)
                            : who.getEyePosition().add(Vec3.directionFromRotation(0.0F, who.getYRot()).scale(8.0));
                        Object знак = new Object();
                        who.смотретьПокаГоворит(куда, знак);
                        Remark.сказать(who, Lines.ИНСТР_ИДУ, знак);
                    }
                }
            } else {
                р.идуОткуда = null;
            }
        }
    }

    private boolean себе(BoryaEntity who, ServerLevel мир, Request р) {
        if (р.сменилась) {
            р.сменилась = false;
            this.поиск = null;
            this.переменДля = null;
            return false;
        }

        if (р.себе
            && (
                р.шаг == Request.Шаг.ОТДАТЬ
                    || р.шаг == Request.Шаг.ПРИ_ВСТРЕЧЕ
                    || р.шаг == Request.Шаг.МЕСТО
                    || р.шаг == Request.Шаг.ДОЛОЖИТЬ
                    || р.шаг == Request.Шаг.ЖДАТЬ
            )) {
            р.шаг = Request.Шаг.СУНДУК;
        }

        if (р.себе && "за мной".equals(р.бросил) && !наВысоте(р)) {
            McFriend.LOGGER.info("Боря: дрова себе — «Иди за мной»: бросил ({}/{}), брёвна при мне", р.нарублено, р.сколько);
            this.готово(who, р, true);
            return true;
        }

        if (!топорВДеле(р.шаг) || бросил(р)) {
            return false;
        }

        if (р.себе && who.дом().дом() == null && мир.getNearestPlayer(who, 48.0) == null) {
            McFriend.LOGGER.info("Боря: дрова себе — дома нет, а ты ушёл: бросаю ({}/{})", р.нарублено, р.сколько);
            р.бросил = "хватит";
            return false;
        }

        int перемен = who.запасДерева().перемен();
        if (this.переменДля != р) {
            this.переменДля = р;
            this.виделПеремен = р.переменБыло >= 0 ? р.переменБыло : перемен;
        }

        if (перемен == this.виделПеремен) {
            return false;
        }

        this.виделПеремен = перемен;
        List<ДеревянныеВещи.Заказ> нужны = ДеревянныеВещи.наДерево(who, мир);
        if (р.себе && р.нарублено == 0 && !наВысоте(р) && ДеревянныеВещи.хватит(ДеревянныеВещи.своё(who, мир, 0), нужны, !ДеревянныеВещи.верстакЕсть(who, мир))
            )
         {
            McFriend.LOGGER.info("Боря: дрова себе — пересчёт в голове: на вещи уже хватает, а я ещё не рубил — в лес не иду");
            this.готово(who, р, true);
            return true;
        }

        int ещё = ДеревянныеВещи.брёвенСебе(who, мир, нужны, р.себе ? 0 : Math.max(0, р.тебе));
        if (ещё == 0) {
            McFriend.LOGGER
                .info(
                    "Боря: дрова себе — пересчёт в голове: запаса хватает ({}/{}){}",
                    р.нарублено,
                    р.сколько,
                    р.себе ? ", бросаю" : ", дорублю это дерево и несу тебе"
                );
            if (р.себе) {
                р.бросил = "хватит";
            } else {
                р.сколько = р.нарублено;
            }

            return false;
        } else {
            int сколько = р.нарублено + ещё;
            if (сколько != р.сколько) {
                McFriend.LOGGER.info("Боря: дрова себе — пересчёт в голове: {} → {} брёвен ({} нарублено), иду дальше", р.сколько, сколько, р.нарублено);
                р.сколько = сколько;
                р.себеНадо = ещё;
            }

            return false;
        }
    }

    private void себеПослеТвоих(BoryaEntity who, ServerLevel мир, Request р) {
        if (!р.себе && !р.помощь && р.тебе < 0 && ДеревянныеВещи.добыча() && ЗапасБлоков.днём(мир)) {
            List<ДеревянныеВещи.Заказ> нужны = ДеревянныеВещи.наДерево(who, мир);
            if (!нужны.isEmpty()) {
                int себе = ДеревянныеВещи.брёвенСебе(who, мир, нужны, р.нарублено);
                if (себе > 0) {
                    р.тебе = р.нарублено;
                    р.себеНадо = себе;
                    р.сколько = р.нарублено + себе;
                    р.переменБыло = who.запасДерева().перемен();
                    McFriend.LOGGER.info("Боря: дрова — твоих {} набрал; рублю себе ещё {} (нужно {})", р.тебе, себе, нужны);
                }
            }
        }
    }

    private void рубитьДальше(BoryaEntity who, ServerLevel мир, Request р) {
        if (р.нарублено >= р.сколько && !бросил(р)) {
            this.себеПослеТвоих(who, мир, р);
        }

        if (р.нарублено < р.сколько && !бросил(р)) {
            if (!this.кКрафту(who, мир, р, Request.Шаг.ИСКАТЬ)) {
                р.шаг = Request.Шаг.ИСКАТЬ;
            }
        } else {
            р.шаг = this.кудаНести(who, мир, р);
        }
    }

    public static void себеВТвою(BoryaEntity who, Request р, ServerPlayer ты, int выбрано) {
        boolean добыча = ДеревянныеВещи.добыча();
        р.себе = false;
        р.сменилась = true;
        р.чей = ты.getUUID();
        р.откуда = ты.blockPosition();
        р.выбрано = выбрано;
        р.нарублено = 0;
        р.тебе = -1;
        р.себеНадо = 0;
        р.бросил = "";
        р.далеко = false;
        р.ужеГоворил = false;
        р.своих = добыча ? ДеревянныеВещи.брёвенВМешке(who) : 0;
        р.своихПалок = добыча ? Box.count(who.bag(), ДеревянныеВещи::палка) : 0;
        р.сколько = Axes.сколько(р.руками ? 0 : Axes.ступеньУ(who), выбрано);
        if (!топорВДеле(р.шаг) && р.шаг != Request.Шаг.КРАФТ) {
            р.шаг = наВысоте(р) ? Request.Шаг.СПУСК : Request.Шаг.ИСКАТЬ;
        }

        McFriend.LOGGER.info("Боря: дрова — рубил себе, ты попросил: теперь рублю тебе {} (своих брёвен {}, шаг {})", р.сколько, р.своих, р.шаг);
    }

    public static void себеБросить(BoryaEntity who) {
        Request р = who.дрова();
        if (р != null && р.себе) {
            if (!наВысоте(р)) {
                who.дрова(null);
                McFriend.LOGGER.info("Боря: дрова себе — «Иди за мной»: бросил ({}/{}), брёвна при мне", р.нарублено, р.сколько);
            } else {
                р.бросил = "за мной";
                р.заМной = false;
                McFriend.LOGGER.info("Боря: дрова себе — «Иди за мной»: слезу со столба и брошу");
            }
        }
    }

    private void домойСебе(BoryaEntity who, ServerLevel мир, Request р) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || this.дошёлДомой(who, мир, дом) || this.домойПослал > 5) {
            McFriend.LOGGER.info("Боря: дрова себе — {}: брёвен в мешке {}", дом == null ? "дома нет, ношу с собой" : "дома", ДеревянныеВещи.брёвенВМешке(who));
            this.готово(who, р, true);
        }
    }

    static int своихБрёвен(Request р) {
        return р != null && ДеревянныеВещи.добыча() ? Math.max(0, р.своих) + (р.тебе >= 0 ? Math.max(0, р.нарублено - р.тебе) : 0) : 0;
    }

    static int своихПалок(Request р) {
        return р != null && ДеревянныеВещи.добыча() ? Math.max(0, р.своихПалок) : 0;
    }

    private static List<ItemStack> отложитьСвои(BoryaEntity who, Request р) {
        List<ItemStack> отложено = new ArrayList<>();
        отложить(who.bag(), ДеревянныеВещи::бревно, своихБрёвен(р), отложено);
        отложить(who.bag(), ДеревянныеВещи::палка, своихПалок(р), отложено);
        return отложено;
    }

    private static void отложить(Container мешок, Predicate<ItemStack> что, int сколько, List<ItemStack> куда) {
        int осталось = сколько;

        for (int i = мешок.getContainerSize() - 1; i >= 0 && осталось > 0; i--) {
            ItemStack s = мешок.getItem(i);
            if (!s.isEmpty() && что.test(s)) {
                int взять = Math.min(осталось, s.getCount());
                куда.add(s.split(взять));
                осталось -= взять;
            }
        }

        мешок.setChanged();
    }

    private static void вернутьСвои(BoryaEntity who, List<ItemStack> отложено) {
        for (ItemStack s : отложено) {
            ItemStack остаток = who.stow(s);
            if (!остаток.isEmpty()) {
                who.spawnAtLocation(остаток);
            }
        }
    }

    static int несётТвоего(BoryaEntity who, Request р) {
        int брёвен = 0;
        int палок = 0;
        int прочего = 0;
        Container мешок = who.bag();

        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (!s.isEmpty() && упавшееСДерева(s)) {
                if (ДеревянныеВещи.бревно(s)) {
                    брёвен += s.getCount();
                } else if (ДеревянныеВещи.палка(s)) {
                    палок += s.getCount();
                } else {
                    прочего += s.getCount();
                }
            }
        }

        return Math.max(0, брёвен - своихБрёвен(р)) + Math.max(0, палок - своихПалок(р)) + прочего;
    }

    private void подобранное(BoryaEntity who, Request р) {
        BoryaEntity.Подобрал п = who.подобрал();
        if (п != null && п != this.виделПодобранное) {
            this.виделПодобранное = п;
            if (п.что().is(Items.APPLE)) {
                Remark.сказать(who, Lines.ДРОВА_ЯБЛОКО, this);
            } else if (р.шаг == Request.Шаг.ТОПОР && "топор".equals(р.вопрос) && п.от() != null) {
                if (Axes.годится(п.что())) {
                    if (!who.снаряжение().показать(who, п.что(), п.от(), Lines.ДРОВА_ВЗЯЛ_ТОПОР, Set.of())) {
                        Remark.сказать(who, Lines.ДРОВА_ВЗЯЛ_ТОПОР, this);
                    }

                    McFriend.LOGGER.info("Боря: дрова — ты дал топор: {}", п.что().getItem());
                } else if (Axes.ступень(п.что()) > 0) {
                    boolean подержит = false;
                    if (who.level() instanceof ServerLevel мир && игрок(мир, р) instanceof ServerPlayer ты) {
                        подержит = who.снаряжение().подержатьИВернуть(who, п.что(), ты);
                        if (!подержит) {
                            this.вернутьНеУмею(who, ты);
                        }

                        ты.displayClientMessage(Component.translatable("mcfriend.gear.no_axe").withStyle(ChatFormatting.GRAY), false);
                    }

                    р.ждётДо = who.level().getGameTime() + 600L;
                    if (!подержит) {
                        Remark.сказать(who, Lines.ДРОВА_НЕ_УМЕЮ, this);
                    }

                    McFriend.LOGGER
                        .info("Боря: дрова — ты дал топор {}, таким не умею — {}", п.что().getItem(), подержит ? "подержу, скажу и верну" : "вернул");
                } else if (полезное(п.что())) {
                    р.ждётДо = who.level().getGameTime() + 600L;
                    Remark.сказать(who, Lines.ДРОВА_СПАСИБО_А_ТОПОР, this);
                }
            }
        }
    }

    private void искать(BoryaEntity who, ServerLevel мир, Request р) {
        if (this.поиск != null || !this.наверх(who, мир, р)) {
            if (р.помощь && this.поиск == null) {
                if (this.сессияКончилась(who, мир, р)) {
                    р.шаг = Request.Шаг.ОТДАТЬ;
                    return;
                }

                Chops.Рубка ты = Chops.последняя(р.чей);
                this.твоёСейчас(мир, р, ты.где());
                this.поиск = new Trees.Поиск(ты.где(), this.поискДальше ? 64 : 16);
            }

            if (р.помощь && this.подождуСказал && игрок(мир, р) instanceof ServerPlayer тыЖдал) {
                this.смотретьНа(who, тыЖдал);
            }

            if (this.поиск == null) {
                BlockPos где = р.далеко ? who.blockPosition() : р.откуда;
                this.поиск = new Trees.Поиск(где, радиусПоиска(who, р));
            }

            if (this.поиск.шаг(мир)) {
                Trees.Дерево д = this.выбрать(who, мир, р, this.поиск.найдено());
                McFriend.LOGGER
                    .info(
                        "Боря: дрова — найдено деревьев {}, негодных {} — выбрал {}",
                        this.поиск.найдено().size(),
                        this.поиск.негодные(),
                        д == null ? "никакое" : д.порода() + " у " + д.низ().toShortString() + (д.гигант() ? " (гигант)" : "") + (д.твоё() ? " (твоё)" : "")
                    );
                this.поиск = null;
                if (д != null || !р.помощь) {
                    this.поискДальше = false;
                    this.подождуСказал = false;
                    if (д == null) {
                        this.нетДеревьев(who, мир, р);
                    } else {
                        р.дерево = д.низ();
                        this.дерево = д;
                        this.запомнить(р, д);
                        if (р.помощь) {
                            this.сказатьПроДерево(who, мир, р, д);
                        }

                        if (д.твоё() && !р.можноТвоё) {
                            р.шаг = Request.Шаг.СПРОСИТЬ;
                        } else {
                            р.шаг = Request.Шаг.ИДТИ;
                        }
                    }
                } else if (!this.поискДальше) {
                    this.поискДальше = true;
                } else {
                    this.поискДальше = false;
                    if (!this.сессияКончилась(who, мир, р) && this.твоёСтоит(мир)) {
                        р.шаг = Request.Шаг.ЖДАТЬ;
                        this.ждуИскатьВ = мир.getGameTime() + 40L;
                    } else {
                        р.шаг = Request.Шаг.ОТДАТЬ;
                    }
                }
            }
        }
    }

    private boolean наверх(BoryaEntity who, ServerLevel мир, Request р) {
        if (this.наверхТрип >= 0 && who.trip() == this.наверхТрип) {
            return true;
        }

        BlockPos ноги = who.blockPosition();
        if (WalkerEntity.выбрался(мир, ноги)) {
            if (this.наверхТрип >= 0) {
                who.строить(false);
                this.наверхТрип = -1;
                р.откуда = who.blockPosition();
                McFriend.LOGGER.info("Боря: дрова — выбрался наверх в {}, ищу дерево отсюда", р.откуда.toShortString());
            }

            return false;
        } else if (this.наверхТрип >= 0) {
            who.строить(false);
            this.наверхТрип = -1;
            this.наверхНеДо = мир.getGameTime() + 1200L;
            McFriend.LOGGER.info("Боря: дрова — наверх не выбрался ({}), ищу дерево, как было", who.blockPosition().toShortString());
            return false;
        } else if (мир.getGameTime() < this.наверхНеДо) {
            return false;
        } else {
            who.вплавь(true);
            who.hurry(true);
            who.строить(true);
            if (!who.выбратьсяНаверх()) {
                who.строить(false);
                this.наверхНеДо = мир.getGameTime() + 1200L;
                return false;
            } else {
                this.наверхТрип = who.trip();
                McFriend.LOGGER.info("Боря: дрова — под землёй ({}), сперва наверх", who.blockPosition().toShortString());
                return true;
            }
        }
    }

    private Trees.Дерево выбрать(BoryaEntity who, ServerLevel мир, Request р, List<Trees.Дерево> найдено) {
        List<Trees.Дерево> годные = new ArrayList<>();

        for (Trees.Дерево д : найдено) {
            if (!р.нельзя.contains(д.низ().asLong()) && д.брёвна().stream().noneMatch(б -> р.нельзя.contains(б.asLong()))) {
                годные.add(д);
            }
        }

        Роща роща = who.роща();
        if (!р.помощь && Роща.уДома(who)) {
            List<Trees.Дерево> изРощи = годные.stream().filter(роща::своё).toList();
            if (!изРощи.isEmpty()) {
                годные = new ArrayList<>(изРощи);
            }
        }

        List<Trees.Дерево> обычные = годные.stream().filter(д -> !роща.гигант(д)).toList();
        List<Trees.Дерево> выбор = обычные.isEmpty() ? годные : обычные;
        if (выбор.isEmpty()) {
            return null;
        }

        Set<Block> твоя = Chops.породы(мир, р.чей);
        List<Trees.Дерево> твоейПороды = выбор.stream().filter(д -> твоя.contains(д.порода())).toList();
        if (!твоейПороды.isEmpty()) {
            выбор = твоейПороды;
        } else if (!твоя.isEmpty() && !р.другаяСказал) {
            р.другаяСказал = true;
            Remark.сказать(who, Lines.ДРОВА_ДРУГАЯ_ПОРОДА, this);
        }

        return выбор.stream().min(Comparator.comparingDouble(д -> д.низ().distSqr(who.blockPosition()))).orElse(null);
    }

    private static int радиусПоиска(BoryaEntity who, Request р) {
        if (р.далеко) {
            return 64;
        } else {
            return р.себе && who.дом().дом() == null ? Math.min(радиус, 32) : радиус;
        }
    }

    private void нетДеревьев(BoryaEntity who, ServerLevel мир, Request р) {
        boolean себеБезДома = р.себе && who.дом().дом() == null;
        if (!р.далеко && !себеБезДома) {
            BlockPos лес = лесПоКарте(мир, р.откуда);
            if (лес != null) {
                р.далеко = true;
                Remark.сказать(who, Lines.ДРОВА_ИЩУ_ДАЛЬШЕ, this);
                McFriend.LOGGER.info("Боря: дрова — рядом нет, иду к лесу у {}", лес.toShortString());
                if (this.послать(who, лес)) {
                    this.идтиДо = мир.getGameTime() + 2400L;
                }

                return;
            }
        }

        if (р.далеко && this.trip >= 0 && who.trip() == this.trip && мир.getGameTime() < this.идтиДо) {
            this.паузаДо = мир.getGameTime() + 40L;
        } else {
            McFriend.LOGGER.info("Боря: дрова — деревьев нет и в {} блоках", себеБезДома ? 32 : 256);
            р.бросил = "нет деревьев";
            if (р.себе) {
                who.запасДерева().нетДеревьев(мир);
                р.шаг = Request.Шаг.СУНДУК;
            } else {
                р.шаг = Request.Шаг.ОТДАТЬ;
            }
        }
    }

    static BlockPos лесПоКарте(ServerLevel мир, BlockPos откуда) {
        BlockPos лучший = null;
        double ближе = Double.MAX_VALUE;

        for (int dx = -256; dx <= 256; dx += 16) {
            for (int dz = -256; dz <= 256; dz += 16) {
                double d = Math.hypot(dx, dz);
                if (!(d > 256.0) && !(d < 32.0) && !(d >= ближе)) {
                    BlockPos где = new BlockPos(откуда.getX() + dx, откуда.getY(), откуда.getZ() + dz);
                    Holder<Biome> местность = мир.getBiome(где);
                    if (местность.is(BiomeTags.IS_FOREST)
                        || местность.is(BiomeTags.IS_TAIGA)
                        || местность.is(BiomeTags.IS_JUNGLE)
                        || местность.is(BiomeTags.IS_SAVANNA)) {
                        лучший = где;
                        ближе = d;
                    }
                }
            }
        }

        return лучший;
    }

    private void спросить(BoryaEntity who, ServerLevel мир, Request р) {
        ServerPlayer ты = игрок(мир, р);
        if (ты == null) {
            this.нельзяЭто(р);
        } else if (!"твоё".equals(р.вопрос)) {
            if (this.подойти(who, ты.blockPosition(), 4.0) && this.видитТебя(who, ты)) {
                р.вопрос = "твоё";
                р.ответ = "";
                р.ждётДо = мир.getGameTime() + 1200L;
                Remark.сказать(who, Lines.ДРОВА_МОЖНО_ТВОЁ, this);
                McFriend.LOGGER.info("Боря: дрова — спрашиваю про твоё дерево у {}", р.дерево == null ? "?" : р.дерево.toShortString());
            }
        } else {
            this.смотреть(who, ты.getEyePosition());
            if ("можно".equals(р.ответ)) {
                р.можноТвоё = true;
                р.вопрос = "";
                р.ответ = "";
                Remark.сказать(who, Lines.ДРОВА_МОЖНО, this);
                р.шаг = Request.Шаг.ИДТИ;
            } else {
                if ("нельзя".equals(р.ответ) || мир.getGameTime() > р.ждётДо) {
                    Remark.сказать(who, Lines.ДРОВА_НЕЛЬЗЯ, this);
                    this.нельзяЭто(р);
                }
            }
        }
    }

    private void нельзяЭто(Request р) {
        if (р.дерево != null) {
            р.нельзя.add(р.дерево.asLong());
        }

        р.дерево = null;
        р.брёвнаДерева.clear();
        р.вопрос = "";
        р.ответ = "";
        this.дерево = null;
        р.шаг = Request.Шаг.ИСКАТЬ;
    }

    private void идти(BoryaEntity who, ServerLevel мир, Request р) {
        if (this.дерево == null) {
            this.дерево = this.изПамяти(мир, р);
            if (this.дерево == null || this.дерево.осталось(мир) == 0) {
                this.нельзяЭто(р);
                return;
            }
        }

        if (this.стоять != null) {
            double доМеста = Math.hypot(who.getX() - (this.стоять.getX() + 0.5), who.getZ() - (this.стоять.getZ() + 0.5));
            boolean идёт = this.trip >= 0 && who.trip() == this.trip;
            boolean дошёл = доМеста < 0.6 && Math.abs(who.getY() - this.стоять.getY()) < 1.0
                || !идёт && доМеста < 1.6 && who.onGround() && this.следующееБревно(who, мир) != null;
            if (дошёл) {
                who.stop();
                this.trip = -1;
                who.вплавь(false);
                р.шаг = Request.Шаг.РУБИТЬ;
                this.хочуУпавшее(who, мир);
            } else if (this.trip >= 0 && who.trip() == this.trip && мир.getGameTime() < this.идтиДо) {
                Vec3 ствол = Vec3.atCenterOf(this.дерево.низ()).add(0.0, 1.0, 0.0);
                if (доМеста < 5.0 && Gaze.вбокДо(who, ствол) < 60.0) {
                    this.смотреть(who, ствол);
                } else {
                    this.отпуститьВзгляд(who);
                }
            } else {
                who.stop();
                this.trip = -1;
                this.плохиеМеста.add(this.стоять.asLong());
                this.стоять = null;
                if (++this.неДошёл >= 2) {
                    McFriend.LOGGER.info("Боря: дрова — до дерева {} не дошёл", this.дерево.низ().toShortString());
                    this.неДошёл = 0;
                    this.плохиеМеста.clear();
                    this.нельзяЭто(р);
                }
            }
        } else if (!who.отвечает()) {
            this.стоять = гдеСтоять(мир, this.дерево, who, this.плохиеМеста);
            if (this.стоять == null) {
                McFriend.LOGGER.info("Боря: дрова — встать у дерева {} негде", this.дерево.низ().toShortString());
                this.нельзяЭто(р);
            } else {
                this.отпуститьВзгляд(who);
                if (!this.послать(who, this.стоять)) {
                    this.нельзяЭто(р);
                } else {
                    this.идтиДо = мир.getGameTime() + 400L + (long)(Math.sqrt(this.стоять.distSqr(who.blockPosition())) * 10.0);
                }
            }
        }
    }

    static BlockPos гдеСтоять(ServerLevel мир, Trees.Дерево д, BoryaEntity who, LongOpenHashSet плохие) {
        BlockPos низ = д.низ();

        while (низ.getY() > мир.getMinBuildHeight() && мир.getBlockState(низ.below()).getCollisionShape(мир, низ.below()).isEmpty()) {
            низ = низ.below();
        }

        List<BlockPos> ствол = new ArrayList<>();
        ствол.add(низ);
        if (д.гигант()) {
            ствол.add(низ.east());
            ствол.add(низ.south());
            ствол.add(низ.east().south());
        }

        int рост = (int)Math.ceil(who.getBbHeight());
        BlockPos лучшее = null;
        double лучше = Double.MAX_VALUE;

        for (BlockPos б : ствол) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        BlockPos ноги = б.offset(dx, dy, dz);
                        if (!ствол.contains(ноги.atY(б.getY())) && !плохие.contains(ноги.asLong()) && можноСтоять(мир, ноги, рост)) {
                            double доСтвола = Double.MAX_VALUE;

                            for (BlockPos с : ствол) {
                                доСтвола = Math.min(доСтвола, Math.hypot(ноги.getX() - с.getX(), ноги.getZ() - с.getZ()));
                            }

                            double оценка = доСтвола * 100.0 + Math.sqrt(ноги.distSqr(who.blockPosition()));
                            if (оценка < лучше) {
                                лучшее = ноги;
                                лучше = оценка;
                            }
                        }
                    }
                }
            }
        }

        if (лучшее != null && лучше >= 150.0) {
            McFriend.LOGGER
                .info(
                    "Боря: дрова — встать вплотную нельзя ({}), встану в {} от ствола",
                    почемуНеВплотную(мир, ствол, рост),
                    String.format("%.1f", Math.floor(лучше / 100.0 * 10.0) / 10.0)
                );
        }

        return лучшее;
    }

    static String почемуНеВплотную(ServerLevel мир, List<BlockPos> ствол, int рост) {
        BlockPos б = ствол.get(0);

        for (Direction к : Plane.HORIZONTAL) {
            BlockPos ноги = б.relative(к);
            if (!ствол.contains(ноги)) {
                return к
                    + ": под ногами "
                    + мир.getBlockState(ноги.below()).getBlock()
                    + ", в ногах "
                    + мир.getBlockState(ноги).getBlock()
                    + ", выше "
                    + мир.getBlockState(ноги.above()).getBlock()
                    + ", рост "
                    + рост;
            }
        }

        return "?";
    }

    static boolean можноСтоять(ServerLevel мир, BlockPos ноги, int рост) {
        if (!мир.getBlockState(ноги.below()).isFaceSturdy(мир, ноги.below(), Direction.UP)) {
            return false;
        }

        for (int i = 0; i < рост; i++) {
            BlockState s = мир.getBlockState(ноги.above(i));
            if (!s.getCollisionShape(мир, ноги.above(i)).isEmpty() || !s.getFluidState().isEmpty()) {
                return false;
            }
        }

        return true;
    }

    private void хочуУпавшее(BoryaEntity who, ServerLevel мир) {
        if (this.дерево != null) {
            AABB рамка = this.дерево.рамка();
            who.хочу("дерево", лежит -> рамка.contains(лежит.position()) && упавшееСДерева(лежит.getItem()), мир.getGameTime() + 6000L);
        }
    }

    static boolean упавшееСДерева(ItemStack s) {
        return s.is(ItemTags.LOGS) || s.is(ItemTags.SAPLINGS) || s.is(Items.APPLE) || s.is(Items.STICK);
    }

    private void рубить(BoryaEntity who, ServerLevel мир, Request р) {
        if (who.tickCount % 200 == 0 && this.дерево != null) {
            McFriend.LOGGER
                .info(
                    "Боря: дрова — рублю {}/{}: бревно {}, прыжок {}, на земле {}, столб {}, осталось {}, выше есть {}",
                    р.нарублено,
                    р.сколько,
                    this.рублю == null ? "—" : this.рублю.toShortString(),
                    this.прыгнулС != null,
                    who.onGround(),
                    р.столб.size(),
                    this.дерево.осталось(мир),
                    this.вышеЕсть(who, мир)
                );
        }

        if (this.дерево == null) {
            this.дерево = this.изПамяти(мир, р);
            if (this.дерево == null) {
                р.шаг = наВысоте(р) ? Request.Шаг.СПУСК : Request.Шаг.ИСКАТЬ;
                return;
            }
        }

        this.искатьЗаранее(who, мир, р);
        if (this.прыгнулС != null) {
            this.прыжок(who, мир, р);
        } else if (!р.делаетТопор || who.tickCount % 10 != 0 || !this.кКрафту(who, мир, р, Request.Шаг.ИДТИ)) {
            if (!who.отвечает()) {
                if (who.роща().гигант(this.дерево) && р.нарублено >= р.сколько) {
                    this.деревоКончилось(who, мир, р);
                } else {
                    if (this.рублю == null) {
                        this.рублю = this.следующееБревно(who, мир);
                    }

                    if (this.рублю == null) {
                        if (!р.мост.isEmpty() || !this.вышеЕсть(who, мир) || р.столб.size() >= 32 || !this.начатьПрыжок(who, мир, р)) {
                            if (р.столб.isEmpty() || !this.мостик(who, мир, р)) {
                                if (!this.наСвоём(who, р) && this.дерево.осталось(мир) > 0 && this.неДошёл < 2) {
                                    this.неДошёл++;
                                    this.плохиеМеста.add(who.blockPosition().asLong());
                                    this.стоять = null;
                                    р.шаг = Request.Шаг.ИДТИ;
                                } else {
                                    this.неДошёл = 0;
                                    this.плохиеМеста.clear();
                                    this.деревоКончилось(who, мир, р);
                                }
                            }
                        }
                    } else {
                        BlockState s = мир.getBlockState(this.рублю);
                        if (!s.is(this.дерево.порода())) {
                            мир.destroyBlockProgress(who.getId(), this.рублю, -1);
                            this.рублю = null;
                        } else {
                            BlockPos мешает = this.наПути(who, мир, this.рублю);
                            if (мешает != null) {
                                BlockState м = мир.getBlockState(мешает);
                                if (мягкое(мир, мешает, м)) {
                                    this.удар(who, мир, мешает, м);
                                } else {
                                    мир.destroyBlockProgress(who.getId(), this.рублю, -1);
                                    if (м.is(this.дерево.порода()) && this.дерево.брёвна().contains(мешает) && !this.недостать.contains(мешает)) {
                                        this.рублю = мешает;
                                    } else {
                                        this.недостать.add(this.рублю);
                                        this.рублю = null;
                                    }
                                }
                            } else {
                                this.взятьТопор(who);
                                if (this.удар(who, мир, this.рублю, s)) {
                                    this.срубил(who, мир, р);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private BlockPos следующееБревно(BoryaEntity who, ServerLevel мир) {
        Vec3 глаза = who.getEyePosition();
        BlockPos лучшее = null;
        double лучше = Double.MAX_VALUE;
        if (!who.blockPosition().equals(this.недостатьОткуда)) {
            this.недостать.clear();
            this.недостатьОткуда = who.blockPosition().immutable();
        }

        for (BlockPos б : this.дерево.брёвна()) {
            if (мир.getBlockState(б).is(this.дерево.порода()) && !this.недостать.contains(б)) {
                double d = глаза.distanceTo(Vec3.atCenterOf(б));
                double оценка = б.getY() * 100.0 + d;
                if (d <= 4.5 && оценка < лучше && this.можноДостать(who, мир, б)) {
                    лучшее = б;
                    лучше = оценка;
                }
            }
        }

        return лучшее;
    }

    private BlockPos наПути(BoryaEntity who, ServerLevel мир, BlockPos цель) {
        BlockPos мешает = this.луч(who, мир, цель, Vec3.atCenterOf(цель));
        if (мешает == null) {
            return null;
        }

        BlockState м = мир.getBlockState(мешает);
        boolean своё = this.дерево != null && м.is(this.дерево.порода()) && this.дерево.брёвна().contains(мешает);
        if (!мягкое(мир, мешает, м) && !своё) {
            for (Vec3 сдвиг : МИМО) {
                if (this.луч(who, мир, цель, Vec3.atCenterOf(цель).add(сдвиг)) == null) {
                    return null;
                }
            }
        }

        return мешает;
    }

    private BlockPos луч(BoryaEntity who, ServerLevel мир, BlockPos цель, Vec3 куда) {
        BlockHitResult луч = мир.clip(new ClipContext(who.getEyePosition(), куда, net.minecraft.world.level.ClipContext.Block.OUTLINE, Fluid.NONE, who));
        return луч.getType() != Type.MISS && !луч.getBlockPos().equals(цель) ? луч.getBlockPos().immutable() : null;
    }

    private boolean можноДостать(BoryaEntity who, ServerLevel мир, BlockPos бревно) {
        BlockPos мешает = this.наПути(who, мир, бревно);
        if (мешает == null) {
            return true;
        }

        BlockState s = мир.getBlockState(мешает);
        return мягкое(мир, мешает, s) || s.is(this.дерево.порода()) && this.дерево.брёвна().contains(мешает);
    }

    static boolean мягкое(ServerLevel мир, BlockPos где, BlockState s) {
        return Placed.of(мир).есть(где)
            ? false
            : s.getBlock() instanceof LeavesBlock
                || s.canBeReplaced()
                || s.is(Blocks.COCOA)
                || s.is(Blocks.MANGROVE_PROPAGULE)
                || s.is(Blocks.MANGROVE_ROOTS)
                || s.is(Blocks.MUDDY_MANGROVE_ROOTS)
                || s.is(Blocks.MOSS_CARPET)
                || s.is(Blocks.SNOW);
    }

    private void запомнить(Request р, Trees.Дерево д) {
        р.брёвнаДерева.clear();

        for (BlockPos б : д.брёвна()) {
            р.брёвнаДерева.add(б.asLong());
        }

        р.деревоГигант = д.гигант();
        р.деревоТвоё = д.твоё();
    }

    private Trees.Дерево изПамяти(ServerLevel мир, Request р) {
        if (р.брёвнаДерева.isEmpty()) {
            Trees.Дерево д = р.дерево == null ? null : Trees.разглядеть(мир, р.дерево, null, р.нарублено > 0);
            if (д != null) {
                this.запомнить(р, д);
            }

            return д;
        } else {
            List<BlockPos> стоят = new ArrayList<>();
            Block порода = null;

            for (long к : р.брёвнаДерева) {
                BlockPos б = BlockPos.of(к);
                BlockState s = мир.getBlockState(б);
                if (Trees.бревно(s) && (порода == null || s.is(порода))) {
                    порода = s.getBlock();
                    стоят.add(б);
                }
            }

            if (стоят.isEmpty()) {
                return null;
            }

            стоят.sort(Comparator.<BlockPos>comparingInt(бx -> бx.getY()).thenComparingInt(бx -> бx.getX()).thenComparingInt(бx -> бx.getZ()));
            return new Trees.Дерево(стоят.get(0), порода, List.copyOf(стоят), р.деревоГигант, р.деревоТвоё);
        }
    }

    private boolean вышеЕсть(BoryaEntity who, ServerLevel мир) {
        double голова = who.getEyeY();

        for (BlockPos б : this.дерево.брёвна()) {
            if (мир.getBlockState(б).is(this.дерево.порода())
                && б.getY() + 0.5 > голова
                && Math.hypot(б.getX() + 0.5 - who.getX(), б.getZ() + 0.5 - who.getZ()) <= 4.5) {
                return true;
            }
        }

        return false;
    }

    private void взятьТопор(BoryaEntity who) {
        ItemStack вРуке = who.getMainHandItem();
        if (Axes.ступень(вРуке) > 0 && !Axes.годится(вРуке)) {
            Container мешок = who.bag();

            for (int i = 0; i < мешок.getContainerSize(); i++) {
                if (мешок.getItem(i).isEmpty()) {
                    мешок.setItem(i, вРуке);
                    who.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    break;
                }
            }
        }

        ItemStack лучший = Axes.лучший(who);
        if (!лучший.isEmpty() && лучший != who.getMainHandItem()) {
            Container мешок = who.bag();

            for (int i = 0; i < мешок.getContainerSize(); i++) {
                if (мешок.getItem(i) == лучший) {
                    ItemStack в_руке = who.getMainHandItem();
                    who.setItemInHand(InteractionHand.MAIN_HAND, лучший);
                    мешок.setItem(i, в_руке);
                    return;
                }
            }
        }
    }

    private boolean удар(BoryaEntity who, ServerLevel мир, BlockPos где, BlockState s) {
        if (!где.equals(this.бьёт)) {
            this.бьёт = где.immutable();
            this.сделано = 0.0;
            this.взмах = 0;
        }

        Vec3 середина = Vec3.atCenterOf(где);
        Vec3 куда = середина;
        if (Math.hypot(середина.x - who.getX(), середина.z - who.getZ()) < 0.3) {
            double поворот = Math.toRadians(who.getYHeadRot());
            куда = new Vec3(середина.x - Math.sin(поворот) * 0.35, где.getY() + 1.0, середина.z + Math.cos(поворот) * 0.35);
        }

        this.смотреть(who, куда);
        who.eyes().ноги(куда, true);
        if (this.взмах++ % 5 == 0) {
            who.swing(InteractionHand.MAIN_HAND);
            SoundType звук = s.getSoundType();
            мир.playSound((Player)null, где, звук.getHitSound(), SoundSource.BLOCKS, (звук.getVolume() + 1.0F) / 8.0F, звук.getPitch() * 0.5F);
            мир.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), середина.x, середина.y, середина.z, 6, 0.3, 0.3, 0.3, 0.02);
        }

        double тиков = Math.max(1.0, Breaking.ticks(мир, где, s, who));
        this.сделано += 1.0 / тиков;
        мир.destroyBlockProgress(who.getId(), где, Math.min(9, (int)(this.сделано * 10.0)));
        if (this.сделано < 1.0) {
            return false;
        }

        мир.destroyBlockProgress(who.getId(), где, -1);
        мир.destroyBlock(где, true, who);
        who.подобрать(где);
        this.бьёт = null;
        return true;
    }

    private void срубил(BoryaEntity who, ServerLevel мир, Request р) {
        this.рублю = null;
        р.нарублено++;

        for (BlockPos б : this.дерево.брёвна()) {
            if (мир.getBlockState(б).is(this.дерево.порода())) {
                р.дерево = б;
                break;
            }
        }

        ItemStack топор = who.getMainHandItem();
        if (Axes.ступень(топор) > 0) {
            топор.hurtAndBreak(1, who, EquipmentSlot.MAINHAND);
            if (who.getMainHandItem().isEmpty() && Axes.лучший(who).isEmpty()) {
                р.сколько = Math.min(р.сколько, 16);
                р.бросил = "топор";
                McFriend.LOGGER.info("Боря: дрова — топор сломался, запасного нет ({}/{})", р.нарублено, р.сколько);
            }
        }
    }

    private void деревоКончилось(BoryaEntity who, ServerLevel мир, Request р) {
        McFriend.LOGGER
            .info(
                "Боря: дрова — дерево у {} всё ({}/{}), осталось брёвен {}{}",
                this.дерево.низ().toShortString(),
                р.нарублено,
                р.сколько,
                this.дерево.осталось(мир),
                this.дерево.осталось(мир) == 0
                    ? ""
                    : " "
                        + this.дерево.брёвна().stream().filter(б -> мир.getBlockState(б).is(this.дерево.порода())).limit(4L).map(Vec3i::toShortString).toList()
                        + ", стою "
                        + who.blockPosition().toShortString()
            );
        who.роща().срубил(мир, this.дерево);
        р.нельзя.add(this.дерево.низ().asLong());

        for (long к : р.брёвнаДерева) {
            р.нельзя.add(к);
        }

        р.брёвнаДерева.clear();
        this.дерево = null;
        this.стоять = null;
        р.дерево = null;
        if (наВысоте(р)) {
            р.шаг = Request.Шаг.СПУСК;
        } else if (!р.помощь) {
            this.рубитьДальше(who, мир, р);
        } else {
            р.шаг = !this.сессияКончилась(who, мир, р) && !бросил(р) ? Request.Шаг.ИСКАТЬ : this.кудаНести(who, мир, р);
        }
    }

    private static boolean бросил(Request р) {
        return !р.бросил.isEmpty() && !"топор".equals(р.бросил);
    }

    private static boolean помочь(BoryaEntity who, ServerLevel мир) {
        if (who.tickCount % 20 != 0) {
            return false;
        }

        Task сейчас = who.tasks().current();
        if ((сейчас == null || сейчас instanceof NothingToDo || сейчас instanceof Follow)
            && !who.злится()
            && !Tiredness.устал(who)
            && !дождь(мир, who)
            && !who.ordered()) {
            for (ServerPlayer ты : мир.players()) {
                Chops.Рубка р = Chops.последняя(ты.getUUID());
                if (р != null
                    && мир.getGameTime() - р.когда() <= 100L
                    && р.топор() <= 2
                    && !(who.distanceToSqr(Vec3.atCenterOf(р.где())) > 576.0)
                    && Chops.серия(ты.getUUID()) != who.помощьНеНадо()) {
                    Request помощь = new Request(ты.getUUID(), р.где());
                    помощь.помощь = true;
                    помощь.сколько = 100000;
                    помощь.заМной = who.switched("ходить за мной");
                    if (помощь.заМной) {
                        who.flip("ходить за мной", false);
                    }

                    who.дрова(помощь);
                    McFriend.LOGGER.info("Боря: дрова — ты рубишь {} {}, ищу дерево рядом", р.порода(), р.топор() == 0 ? "руками" : "топором " + р.топор());
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    public static boolean помочьПоКнопке(BoryaEntity who) {
        return who.level() instanceof ServerLevel мир && who.дрова() == null && !who.шахта().заперта() && помочь(who, мир);
    }

    private void сказатьПроДерево(BoryaEntity who, ServerLevel мир, Request р, Trees.Дерево д) {
        ServerPlayer ты = игрок(мир, р);
        boolean далеко = ты != null && Math.hypot(ты.getX() - д.низ().getX(), ты.getZ() - д.низ().getZ()) > 20.0;
        if (далеко && !р.далекоСказал) {
            р.далекоСказал = true;
            р.взялсяРядом = true;
            who.ответить(Lines.ДРОВА_ДАЛЕКО, ты);
            McFriend.LOGGER.info("Боря: дрова — дерево вдали, говорю и иду");
        } else if (!р.взялсяРядом) {
            р.взялсяРядом = true;
            if (ты != null) {
                who.ответить(Lines.ДРОВА_ПОМОГУ, ты);
            }
        }
    }

    private boolean твоёСтоит(ServerLevel мир) {
        for (BlockPos б : this.твоёБрёвна) {
            if (Trees.бревно(мир.getBlockState(б))) {
                return true;
            }
        }

        return false;
    }

    private void ждать(BoryaEntity who, ServerLevel мир, Request р) {
        ServerPlayer ты = игрок(мир, р);
        if (ты != null && !this.сессияКончилась(who, мир, р) && this.твоёСтоит(мир)) {
            if (!this.подождуСказал) {
                this.подождуСказал = true;
                long серия = Chops.серия(р.чей);
                if (р.нарублено > 0) {
                    Remark.сказать(who, Lines.ДРОВА_ПОДОЖДУ, this);
                } else if (серия != this.отказалВСерии) {
                    this.отказалВСерии = серия;
                    Remark.сказать(who, Lines.ДРОВА_ДЕРЕВЬЕВ_НЕТ, this);
                }

                McFriend.LOGGER.info("Боря: дрова — помогаю, а деревьев и в {} блоках нет; жду тебя", 64);
            }

            this.смотретьНа(who, ты);
            if (мир.getGameTime() >= this.ждуИскатьВ) {
                this.ждуИскатьВ = мир.getGameTime() + 40L;
                р.шаг = Request.Шаг.ИСКАТЬ;
            } else {
                if (this.подойти(who, ты.blockPosition(), 3.0) && this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                    this.trip = -1;
                }
            }
        } else {
            р.шаг = this.кудаНести(who, мир, р);
        }
    }

    private boolean сессияКончилась(BoryaEntity who, ServerLevel мир, Request р) {
        Chops.Рубка ты = Chops.последняя(р.чей);
        ServerPlayer игрок = игрок(мир, р);
        return ты == null || игрок == null || мир.getGameTime() - ты.когда() > 600L || игрок.distanceToSqr(Vec3.atCenterOf(ты.где())) > 1024.0;
    }

    private static boolean ушёлОтРубки(ServerLevel мир, Request р) {
        Chops.Рубка рубка = Chops.последняя(р.чей);
        ServerPlayer игрок = игрок(мир, р);
        return рубка != null && игрок != null && игрок.distanceToSqr(Vec3.atCenterOf(рубка.где())) > 1024.0;
    }

    private void твоёСейчас(ServerLevel мир, Request р, BlockPos гдеРубишь) {
        this.твоёБрёвна.clear();

        for (BlockPos p : BlockPos.betweenClosed(гдеРубишь.offset(-2, -2, -2), гдеРубишь.offset(2, 14, 2))) {
            if (Trees.бревно(мир.getBlockState(p)) && !this.твоёБрёвна.contains(p)) {
                Trees.Дерево твоё = Trees.разглядеть(мир, p.immutable(), null, true);
                if (твоё == null) {
                    р.нельзя.add(p.asLong());
                } else {
                    this.твоёБрёвна.addAll(твоё.брёвна());
                    р.нельзя.add(твоё.низ().asLong());

                    for (BlockPos б : твоё.брёвна()) {
                        р.нельзя.add(б.asLong());
                    }
                }
            }
        }
    }

    private boolean начатьПрыжок(BoryaEntity who, ServerLevel мир, Request р) {
        if (!who.onGround() && this.неНаЗемле++ < 20) {
            return true;
        }

        this.неНаЗемле = 0;
        BlockPos ноги = who.blockPosition();
        int рост = (int)Math.ceil(who.getBbHeight());

        for (int i = 1; i <= рост; i++) {
            BlockPos над = ноги.above(i);
            BlockState s = мир.getBlockState(над);
            if (s.getBlock() instanceof LeavesBlock) {
                this.удар(who, мир, над, s);
                return true;
            }

            if (!s.getCollisionShape(мир, над).isEmpty()) {
                return false;
            }
        }

        if (чемСтавить(who, !р.столбКТебе).isEmpty()) {
            McFriend.LOGGER.info("Боря: дрова — столб ставить нечем");
            return false;
        } else {
            who.stop();
            Vec3 середина = new Vec3(ноги.getX() + 0.5, who.getY(), ноги.getZ() + 0.5);
            if (who.position().distanceTo(середина) > 0.05) {
                this.шагнуть(who, мир, середина, false);
                return true;
            } else {
                who.moveTo(середина.x, середина.y, середина.z, who.getYRot(), who.getXRot());
                who.getJumpControl().jump();
                this.прыгнулС = ноги.immutable();
                this.прыгнулВ = мир.getGameTime();
                return true;
            }
        }
    }

    private void прыжок(BoryaEntity who, ServerLevel мир, Request р) {
        BlockPos клетка = this.прыгнулС;
        Vec3 v = who.getDeltaMovement();
        who.setDeltaMovement(0.0, v.y, 0.0);
        who.moveTo(клетка.getX() + 0.5, who.getY(), клетка.getZ() + 0.5, who.getYRot(), who.getXRot());
        boolean выше = who.getY() >= клетка.getY() + 1.0;
        boolean долго = мир.getGameTime() - this.прыгнулВ > 12L;
        if (выше || долго) {
            BlockState вНогах = мир.getBlockState(клетка);
            if (!вНогах.isAir() && вНогах.canBeReplaced()) {
                мир.destroyBlock(клетка, false, who);
            }

            if (мир.getBlockState(клетка).isAir() && this.поставить(who, мир, клетка, р.столб)) {
                McFriend.LOGGER
                    .info(
                        "Боря: дрова — столб: блок {} в {} ({}, тиков {})",
                        р.столб.size(),
                        клетка.toShortString(),
                        выше ? "в прыжке" : "подставил",
                        мир.getGameTime() - this.прыгнулВ
                    );
                if (!выше) {
                    who.moveTo(клетка.getX() + 0.5, клетка.getY() + 1.0, клетка.getZ() + 0.5, who.getYRot(), who.getXRot());
                }

                this.прыгнулС = null;
                this.паузаДо = мир.getGameTime() + 4L;
            } else {
                McFriend.LOGGER
                    .info(
                        "Боря: дрова — столб: не поставил в {} ({}), выше {}, тиков {}",
                        клетка.toShortString(),
                        мир.getBlockState(клетка).getBlock(),
                        выше,
                        мир.getGameTime() - this.прыгнулВ
                    );
                this.прыгнулС = null;
            }
        }
    }

    static ItemStack чемСтавить(BoryaEntity who) {
        return чемСтавить(who, true);
    }

    static ItemStack чемСтавить(BoryaEntity who, boolean брёвна) {
        Container мешок = who.bag();
        if (брёвна) {
            for (int i = 0; i < мешок.getContainerSize(); i++) {
                if (мешок.getItem(i).is(ItemTags.LOGS)) {
                    return мешок.getItem(i);
                }
            }
        }

        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (Moves.canLayWith(s) && (брёвна || !s.is(ItemTags.LOGS))) {
                return s;
            }
        }

        return ItemStack.EMPTY;
    }

    static int сколькоНеБрёвен(BoryaEntity who) {
        Container мешок = who.bag();
        int n = 0;

        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (Moves.canLayWith(s) && !s.is(ItemTags.LOGS)) {
                n += s.getCount();
            }
        }

        return n;
    }

    private boolean безБрёвен() {
        return this.просьба != null && this.просьба.столбКТебе;
    }

    private boolean наСвоём(BoryaEntity who, Request р) {
        BlockPos под = who.blockPosition().below();
        return р.столб.contains(под) || р.мост.contains(под);
    }

    private void неДерево(Request р, BlockPos где) {
        if (this.дерево != null && this.дерево.брёвна().contains(где)) {
            List<BlockPos> без = new ArrayList<>(this.дерево.брёвна());
            без.remove(где);
            this.дерево = new Trees.Дерево(this.дерево.низ(), this.дерево.порода(), List.copyOf(без), this.дерево.гигант(), this.дерево.твоё());
        }

        р.брёвнаДерева.rem(где.asLong());
    }

    private boolean поставить(BoryaEntity who, ServerLevel мир, BlockPos где, List<BlockPos> куда) {
        ItemStack чем = чемСтавить(who, !this.безБрёвен());
        if (!чем.isEmpty() && чем.getItem() instanceof BlockItem блок) {
            BlockState var8 = блок.getBlock().defaultBlockState();
            мир.setBlock(где, var8, 3);
            мир.playSound((Player)null, где, var8.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
            мир.gameEvent(GameEvent.BLOCK_PLACE, где, Context.of(who, var8));
            who.swing(InteractionHand.MAIN_HAND);
            чем.shrink(1);
            куда.add(где.immutable());
            if (this.просьба != null) {
                this.неДерево(this.просьба, где);
            }

            return true;
        } else {
            return false;
        }
    }

    private void спуск(BoryaEntity who, ServerLevel мир, Request р) {
        if (this.поиск != null && !this.поиск.готов()) {
            this.поиск.шаг(мир);
        }

        if (!р.мост.isEmpty()) {
            this.назадПоМосту(who, мир, р);
        } else if (р.столб.isEmpty()) {
            this.слез(who, мир, р);
        } else if (who.onGround()) {
            BlockPos под = who.blockPosition().below();
            int i = р.столб.indexOf(под);
            if (i < 0 && р.столбКТебе) {
                BlockPos наВерх = р.столб.get(р.столб.size() - 1).above();
                if (this.кВерхуС < 0L) {
                    this.кВерхуС = мир.getGameTime();
                }

                if (Math.hypot(who.getX() - наВерх.getX() - 0.5, who.getZ() - наВерх.getZ() - 0.5) <= 1.5 && Math.abs(who.getY() - наВерх.getY()) < 0.6) {
                    this.шагнуть(who, мир, new Vec3(наВерх.getX() + 0.5, наВерх.getY(), наВерх.getZ() + 0.5), true);
                    return;
                }

                if (мир.getGameTime() - this.кВерхуС < 600L) {
                    this.подойти(who, наВерх, 0.45);
                    return;
                }

                if (мир.getGameTime() - this.кВерхуС == 600L) {
                    McFriend.LOGGER.info("Боря: дрова — к верху столба не вернуться: разбираю, что достану");
                }
            } else if (i >= 0) {
                this.кВерхуС = -1L;
            }

            if (i < 0) {
                if (this.разобратьСЗемли(who, мир, р)) {
                    this.слез(who, мир, р);
                }
            } else {
                if (this.рублю == null || !this.рублю.equals(под)) {
                    this.рублю = под;
                }

                BlockState s = мир.getBlockState(под);
                if (s.isAir() || this.удар(who, мир, под, s)) {
                    р.столб.remove(i);
                    this.рублю = null;
                }
            }
        }
    }

    private void шагнуть(BoryaEntity who, ServerLevel мир, Vec3 куда, boolean лицом) {
        who.stop();
        this.trip = -1;
        Vec3 от = who.position();
        double вбок = Math.hypot(куда.x - от.x, куда.z - от.z);
        double даль = вбок + Math.abs(куда.y - от.y);
        this.шагОт = от;
        this.шагКуда = куда;
        this.шагТик = 0;
        this.шагТиков = Math.max(2, (int)Math.ceil(даль / 0.144));
        this.паузаДо = мир.getGameTime() + this.шагТиков + 2L;
        if (лицом && вбок > 0.3) {
            float угол = (float)(Math.atan2(куда.z - от.z, куда.x - от.x) * (180.0 / Math.PI)) - 90.0F;
            who.setYRot(угол);
            who.setYBodyRot(угол);
            who.setYHeadRot(угол);
        }
    }

    private boolean шагает(BoryaEntity who) {
        if (this.шагКуда == null) {
            return false;
        }

        this.шагТик++;
        double t = Math.min(1.0, (double)this.шагТик / this.шагТиков);
        double вбок = плавно(t);
        double вверх = this.шагКуда.y >= this.шагОт.y ? плавно(Math.min(1.0, 2.0 * t)) : плавно(Math.max(0.0, 2.0 * t - 1.0));
        double x = this.шагОт.x + (this.шагКуда.x - this.шагОт.x) * вбок;
        double y = this.шагОт.y + (this.шагКуда.y - this.шагОт.y) * вверх;
        double z = this.шагОт.z + (this.шагКуда.z - this.шагОт.z) * вбок;
        who.setDeltaMovement(Vec3.ZERO);
        who.setPos(x, y, z);
        if (t < 1.0) {
            return true;
        }

        this.шагКуда = null;
        this.шагОт = null;
        return false;
    }

    private static double плавно(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    private boolean мостик(BoryaEntity who, ServerLevel мир, Request р) {
        if (р.мост.size() >= 4 || this.дерево == null) {
            return false;
        }

        if (!who.onGround()) {
            if (this.неНаЗемле >= 20) {
                McFriend.LOGGER.info("Боря: дрова — мостик: секунду не на земле, стою в {}", who.position());
            }

            return this.неНаЗемле++ < 20;
        } else {
            this.неНаЗемле = 0;
            BlockPos ноги = who.blockPosition();
            BlockPos цель = null;
            double ближе = Double.MAX_VALUE;

            for (BlockPos б : this.дерево.брёвна()) {
                if (мир.getBlockState(б).is(this.дерево.порода()) && Math.abs(б.getY() - ноги.getY()) <= 3) {
                    double d = Math.hypot(б.getX() - ноги.getX(), б.getZ() - ноги.getZ());
                    if (d < ближе) {
                        цель = б;
                        ближе = d;
                    }
                }
            }

            if (цель != null && !(ближе < 1.5)) {
                int dx = цель.getX() - ноги.getX();
                int dz = цель.getZ() - ноги.getZ();
                Direction к = Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
                BlockPos куда = ноги.relative(к);
                int рост = (int)Math.ceil(who.getBbHeight());

                for (int k = 0; k < рост; k++) {
                    BlockPos c = куда.above(k);
                    BlockState s = мир.getBlockState(c);
                    if (s.getBlock() instanceof LeavesBlock) {
                        this.удар(who, мир, c, s);
                        return true;
                    }

                    if (!s.getCollisionShape(мир, c).isEmpty()) {
                        McFriend.LOGGER.info("Боря: дрова — мостик: дальше {} ({})", c.toShortString(), s.getBlock());
                        return false;
                    }
                }

                BlockPos опора = куда.below();
                BlockState под = мир.getBlockState(опора);
                if (под.getBlock() instanceof LeavesBlock) {
                    this.удар(who, мир, опора, под);
                    return true;
                }

                if (!под.isAir() && !под.canBeReplaced()) {
                    if (!под.isFaceSturdy(мир, опора, Direction.UP)) {
                        McFriend.LOGGER.info("Боря: дрова — мостик: не на что встать у {} ({})", опора.toShortString(), под.getBlock());
                        return false;
                    }
                } else {
                    if (!под.isAir()) {
                        мир.destroyBlock(опора, false, who);
                    }

                    if (!this.поставить(who, мир, опора, р.мост)) {
                        return false;
                    }
                }

                this.шагнуть(who, мир, new Vec3(куда.getX() + 0.5, куда.getY(), куда.getZ() + 0.5), true);
                McFriend.LOGGER.info("Боря: дрова — мостик: блок {} к ветке у {}, шагаю {} тиков", р.мост.size(), цель.toShortString(), this.шагТиков);
                return true;
            } else {
                if (цель == null && this.дерево.осталось(мир) > 0) {
                    McFriend.LOGGER.info("Боря: дрова — мостик: веток на высоте ног ±3 нет (ноги {})", ноги.toShortString());
                } else if (цель != null) {
                    McFriend.LOGGER.info("Боря: дрова — мостик: ветка у {} рядом, а не достать", цель.toShortString());
                }

                return false;
            }
        }
    }

    private void назадПоМосту(BoryaEntity who, ServerLevel мир, Request р) {
        if (who.onGround()) {
            BlockPos под = who.blockPosition().below();
            BlockPos последний = р.мост.get(р.мост.size() - 1);
            if (!р.мост.contains(под) && !р.столб.contains(под)) {
                р.столб.addAll(р.мост);
                р.мост.clear();
            } else if (под.equals(последний)) {
                BlockPos назад = р.мост.size() >= 2 ? р.мост.get(р.мост.size() - 2) : (р.столб.isEmpty() ? null : р.столб.get(р.столб.size() - 1));
                if (назад == null) {
                    р.столб.addAll(р.мост);
                    р.мост.clear();
                } else {
                    this.шагнуть(who, мир, new Vec3(назад.getX() + 0.5, назад.getY() + 1.0, назад.getZ() + 0.5), true);
                }
            } else {
                BlockState s = мир.getBlockState(последний);
                if (s.isAir() || this.удар(who, мир, последний, s)) {
                    р.мост.remove(р.мост.size() - 1);
                    this.рублю = null;
                }
            }
        }
    }

    private boolean разобратьСЗемли(BoryaEntity who, ServerLevel мир, Request р) {
        р.столб.removeIf(б -> мир.getBlockState(б).isAir());
        if (р.столб.isEmpty()) {
            this.остатокДо = -1L;
            this.уОстатка = null;
            return true;
        }

        if (this.остатокДо < 0L) {
            this.остатокДо = мир.getGameTime() + 400L;
            McFriend.LOGGER.info("Боря: дрова — сбили со столба, разберу остаток с земли ({} бл)", р.столб.size());
        }

        BlockPos цель = this.достать(who, р.столб);
        if (цель != null) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
                this.trip = -1;
            }

            BlockState s = мир.getBlockState(цель);
            if (this.удар(who, мир, цель, s)) {
                р.столб.remove(цель);
            }

            return false;
        } else {
            if (this.уОстатка == null) {
                BlockPos низ = р.столб.stream().min(Comparator.comparingInt(Vec3i::getY)).orElseThrow();
                this.уОстатка = рядомСНизом(мир, низ, who);
            }

            boolean дошёл = this.уОстатка != null && this.подойти(who, this.уОстатка, 0.6);
            if (this.уОстатка != null && мир.getGameTime() <= this.остатокДо && !дошёл) {
                return false;
            }

            McFriend.LOGGER.info("Боря: дрова — остаток столба не достать, оставляю {} бл", р.столб.size());
            р.столб.clear();
            this.остатокДо = -1L;
            this.уОстатка = null;
            return true;
        }
    }

    private BlockPos достать(BoryaEntity who, List<BlockPos> что) {
        Vec3 глаза = who.getEyePosition();
        return что.stream().filter(б -> глаза.distanceTo(Vec3.atCenterOf(б)) <= 4.5).min(Comparator.comparingInt(Vec3i::getY)).orElse(null);
    }

    private static BlockPos рядомСНизом(ServerLevel мир, BlockPos низ, BoryaEntity who) {
        int рост = (int)Math.ceil(who.getBbHeight());
        BlockPos лучшее = null;
        double ближе = Double.MAX_VALUE;

        for (Direction к : Plane.HORIZONTAL) {
            for (int dy = -1; dy <= 1; dy++) {
                BlockPos ноги = низ.relative(к).above(dy);
                if (можноСтоять(мир, ноги, рост)) {
                    double d = ноги.distSqr(who.blockPosition());
                    if (d < ближе) {
                        лучшее = ноги.immutable();
                        ближе = d;
                    }
                }
            }
        }

        return лучшее;
    }

    private void смотреть(BoryaEntity who, Vec3 куда) {
        Gaze.глазами(who, куда);
        this.взгляд = куда;
    }

    private void смотретьНа(BoryaEntity who, Entity кто) {
        Gaze.глазами(who, кто);
        this.взгляд = кто;
    }

    private void отпуститьВзгляд(BoryaEntity who) {
        if (this.взгляд != null) {
            Gaze.отпустить(who, this.взгляд);
            this.взгляд = null;
        }
    }

    private void глядетьНаПодходе(BoryaEntity who, ServerPlayer ты) {
        if (ты.distanceTo(who) <= 32.0 && who.hasLineOfSight(ты) && Gaze.вбокДо(who, ты.getEyePosition()) < 60.0) {
            this.смотретьНа(who, ты);
        } else {
            this.отпуститьВзгляд(who);
        }
    }

    private void искатьЗаранее(BoryaEntity who, ServerLevel мир, Request р) {
        if (!р.помощь && this.дерево != null && !who.роща().гигант(this.дерево)) {
            if (this.поиск == null) {
                int осталось = this.дерево.осталось(мир);
                if (осталось > 3 || р.нарублено + осталось >= р.сколько || !р.бросил.isEmpty() && !"топор".equals(р.бросил)) {
                    return;
                }

                BlockPos где = р.далеко ? who.blockPosition() : р.откуда;
                this.поиск = new Trees.Поиск(где, радиусПоиска(who, р));
            }

            if (!this.поиск.готов()) {
                this.поиск.шаг(мир);
            }
        }
    }

    private void слез(BoryaEntity who, ServerLevel мир, Request р) {
        if (р.столбКТебе) {
            р.столбКТебе = false;
            this.кВерхуС = -1L;
            if (!this.несётДрова(who)) {
                McFriend.LOGGER.info("Боря: дрова — столб к тебе разобрал, всё");
                this.готово(who, р, true);
            } else {
                McFriend.LOGGER.info("Боря: дрова — столб к тебе разобрал, брёвна при мне: {}", who.дом().дом() != null ? "несу в сундук" : "ношу с собой");
                р.мимоТебя = true;
                this.вСундукИлиССобой(who, мир, р);
            }
        } else if (Sleep.тыЛёг(мир, who)) {
            р.спал = true;
            р.шаг = Request.Шаг.ИДТИ;
            this.уступил = true;
        } else {
            this.рубитьДальше(who, мир, р);
        }
    }

    private Request.Шаг кудаНести(BoryaEntity who, ServerLevel мир, Request р) {
        ServerPlayer ты = кому(who, мир, р);
        HomeMemory.Дом дом = who.дом().дом();
        if (р.себе) {
            return "дождь".equals(р.бросил) && дом != null && Math.hypot(дом.x() - who.getX(), дом.z() - who.getZ()) > 100.0
                ? Request.Шаг.ПРЯТАТЬСЯ
                : Request.Шаг.СУНДУК;
        }

        if ("дождь".equals(р.бросил)) {
            if (ты != null && ты.distanceTo(who) <= 16.0) {
                return Request.Шаг.ОТДАТЬ;
            } else if (дом != null && Math.hypot(дом.x() - who.getX(), дом.z() - who.getZ()) <= 100.0) {
                return ты != null && BoryaBed.вДоме(дом, ты.blockPosition()) ? Request.Шаг.ОТДАТЬ : Request.Шаг.СУНДУК;
            } else {
                return Request.Шаг.ПРЯТАТЬСЯ;
            }
        } else if (ты == null || !р.помощь && !(ты.distanceTo(who) <= 60.0)) {
            return дом != null ? Request.Шаг.СУНДУК : Request.Шаг.ПРИ_ВСТРЕЧЕ;
        } else {
            return Request.Шаг.ОТДАТЬ;
        }
    }

    private void отдать(BoryaEntity who, ServerLevel мир, Request р) {
        ServerPlayer ты = кому(who, мир, р);
        if (р.шаг == Request.Шаг.ОТДАТЬ && who.isInWater() && !Tiredness.устал(who)) {
            who.вплавьДо(мир.getGameTime() + 40L);
        }

        if (this.бросилВ >= 0L) {
            if (мир.getGameTime() - this.бросилВ < 60L) {
                if (ты != null) {
                    this.смотреть(who, ты.getEyePosition());
                }
            } else {
                if (this.подбираюДо < 0L) {
                    McFriend.LOGGER
                        .info(
                            "Боря: дрова — брошено {}: {}",
                            this.брошено.size(),
                            this.брошено.stream().map(e -> e.getItem() + (e.isAlive() ? " лежит у " + e.blockPosition().toShortString() : " поднято")).toList()
                        );
                }

                this.брошено.removeIf(e -> !e.isAlive());
                boolean подбирал = this.подбираюДо >= 0L;
                if (!this.брошено.isEmpty() && (!подбирал || мир.getGameTime() < this.подбираюДо)) {
                    if (!подбирал) {
                        List<ItemEntity> лежат = new ArrayList<>(this.брошено);
                        who.хочу("обратно", лежит -> лежат.contains(лежит), мир.getGameTime() + 600L);
                        this.подбираюДо = мир.getGameTime() + 200L;
                        this.отдатьСнова = ты != null && this.снова < 2 && лежат.stream().anyMatch(e -> влезет(ты, e.getItem()));
                        this.мешокПолон = ты != null && лежат.stream().noneMatch(e -> влезет(ты, e.getItem()));
                        if (this.вверхБросал && ты != null) {
                            this.отдатьСнова = false;
                            this.мешокПолон = false;
                            this.спускайся(who, мир, р, ты);
                        } else if (this.отдатьСнова) {
                            this.снова++;
                            if (this.тыГдеБросил == null || ты.position().distanceTo(this.тыГдеБросил) < 3.0) {
                                Remark.сказать(who, Lines.ДРОВА_ОТДАМ_СНОВА, this);
                            }

                            McFriend.LOGGER.info("Боря: дрова — не дотянулся до {} — подберу и отдам ещё раз", лежат.size());
                        } else {
                            Remark.сказать(who, Lines.ДРОВА_НЕ_ПОДНЯЛ, this);
                            McFriend.LOGGER.info("Боря: дрова — ты не поднял {} — подберу", лежат.size());
                        }
                    }

                    this.подойти(who, this.брошено.get(0).blockPosition(), 0.6);
                } else {
                    boolean снова = this.отдатьСнова;
                    this.брошено.clear();
                    this.бросилВ = -1L;
                    this.подбираюДо = -1L;
                    this.отдатьСнова = false;
                    this.вверхБросал = false;
                    if (р.ждуСпускаДо < 0L) {
                        if (!снова) {
                            if (р.столбКТебе && !р.столб.isEmpty()) {
                                this.мешокПолон = false;
                                р.шаг = Request.Шаг.СПУСК;
                            } else if (подбирал && this.мешокПолон && this.несётДрова(who)) {
                                if (р.заМной) {
                                    who.flip("ходить за мной", true);
                                    р.заМной = false;
                                }

                                this.мешокПолон = false;
                                р.шаг = Request.Шаг.МЕСТО;
                                р.ждётДо = мир.getGameTime() + 200L;
                                this.кончил = true;
                                McFriend.LOGGER.info("Боря: дрова — держу у себя, отдам, когда у тебя будет место");
                            } else {
                                this.готово(who, р, !подбирал);
                            }
                        }
                    }
                }
            }
        } else if (р.шаг != Request.Шаг.МЕСТО || ты != null && !(ты.distanceTo(who) > 16.0) && влезетЧтоНесёт(who, ты)) {
            if (р.шаг != Request.Шаг.ПРИ_ВСТРЕЧЕ || ты != null && !(ты.distanceTo(who) > 60.0)) {
                if (р.помощь && ты != null && р.шаг == Request.Шаг.ОТДАТЬ && ты.distanceTo(who) > 60.0 && who.tickCount % 20 == 0 && Teleport.поближе(who, ты)) {
                    this.trip = -1;
                    this.послан = null;
                    р.убежал = true;
                }

                if (ты != null && (р.помощь || !(ты.distanceTo(who) > 60.0) || р.шаг != Request.Шаг.ОТДАТЬ)) {
                    if (this.кТебеНиз == null || this.столбКТебе(who, мир, р, ты)) {
                        if (р.ждуСпускаДо >= 0L) {
                            if (мир.getGameTime() > р.ждуСпускаДо) {
                                р.ждуСпускаДо = -1L;
                                р.шаг = who.дом().дом() != null ? Request.Шаг.СУНДУК : Request.Шаг.ПРИ_ВСТРЕЧЕ;
                                this.отпуститьВзгляд(who);
                                McFriend.LOGGER
                                    .info(
                                        "Боря: дрова — не спустился за минуту: {}",
                                        р.шаг == Request.Шаг.СУНДУК ? "несу в сундук" : "ношу с собой, отдам, когда до тебя можно будет дойти"
                                    );
                                return;
                            }

                            this.смотретьНа(who, ты);
                            if (!this.подойтиРаз(who, мир, ты.blockPosition(), 2.5)) {
                                return;
                            }

                            р.ждуСпускаДо = -1L;
                        } else if (!this.подойти(who, ты.blockPosition(), 2.5)) {
                            this.глядетьНаПодходе(who, ты);
                            if (р.ждалСпуска) {
                                if (this.неПодойти(who, мир, ты)) {
                                    this.рядомС = -1L;
                                    р.шаг = Request.Шаг.ПРИ_ВСТРЕЧЕ;
                                    р.неРаньше = мир.getGameTime() + 400L;
                                    this.кончил = true;
                                    McFriend.LOGGER.info("Боря: дрова — до тебя не дойти, ношу с собой, попробую позже");
                                }

                                return;
                            }

                            if (!this.неПодойти(who, мир, ты)) {
                                if (Math.hypot(ты.getX() - who.getX(), ты.getZ() - who.getZ()) > 5.0 && this.стоитНаМесте(who, мир, 40) && тупик(who)) {
                                    this.кТебеИлиСундук(who, мир, р, ты);
                                }

                                return;
                            }

                            this.издали = true;
                        }

                        this.рядомС = -1L;
                        if (this.trip >= 0) {
                            who.stop();
                            this.trip = -1;
                        }

                        this.смотреть(who, ты.getEyePosition());
                        long сейчас = мир.getGameTime();
                        if (this.броситьНеПозже > 0L) {
                            if (сейчас < this.броситьНеРаньше || сейчас < this.броситьНеПозже && who.bubble().говорит()) {
                                return;
                            }

                            this.броситьНеПозже = 0L;
                        } else if (who.bubble().говорит()) {
                            return;
                        }

                        boolean вверх = ты.getY() - who.getY() > 1.0;
                        if (вверх && this.несётДрова(who) && !Toss.можноВверх(who, ты.position())) {
                            this.издали = false;
                            this.спускайся(who, мир, р, ты);
                        } else {
                            if (!this.сказалОтдаю) {
                                this.сказалОтдаю = true;
                                ResourceLocation что = this.чтоСказать(who, р, вверх);
                                this.издали = false;
                                if (что != null && Remark.сказать(who, что, this)) {
                                    this.броситьНеРаньше = сейчас + 20L;
                                    this.броситьНеПозже = сейчас + 40L;
                                    return;
                                }
                            }

                            List<ItemStack> свои = отложитьСвои(who, р);
                            int бросил = вверх ? this.бросьВверх(who, ты) : this.бросьТебе(who, ты);
                            вернутьСвои(who, свои);
                            if (вверх && бросил == 0 && this.несётДрова(who)) {
                                this.спускайся(who, мир, р, ты);
                            } else {
                                this.вверхБросал = вверх && бросил > 0;
                                McFriend.LOGGER
                                    .info("Боря: дрова — отдал тебе {} шт. ({}/{}, {})", бросил, р.нарублено, р.сколько, р.бросил.isEmpty() ? "всё" : р.бросил);
                                if (бросил != 0) {
                                    this.бросилВ = мир.getGameTime();
                                    this.тыГдеБросил = ты.position();
                                } else if (р.столбКТебе && !р.столб.isEmpty()) {
                                    р.шаг = Request.Шаг.СПУСК;
                                } else {
                                    this.готово(who, р, true);
                                }
                            }
                        }
                    }
                } else {
                    this.кТебеНиз = null;
                    if (р.столбКТебе && !р.столб.isEmpty()) {
                        р.шаг = Request.Шаг.СПУСК;
                    } else {
                        р.столбКТебе = false;
                        р.шаг = who.дом().дом() != null ? Request.Шаг.СУНДУК : Request.Шаг.ПРИ_ВСТРЕЧЕ;
                        р.ждуСпускаДо = -1L;
                    }
                }
            } else {
                this.кончил = true;
            }
        } else {
            this.кончил = true;
        }
    }

    private ResourceLocation чтоСказать(BoryaEntity who, Request р, boolean тыВыше) {
        if (р.шаг == Request.Шаг.МЕСТО) {
            return Lines.ДРОВА_МЕСТО_ЕСТЬ;
        }

        if (р.ушёл) {
            р.ушёл = false;
            return this.несётДрова(who) ? Lines.ДРОВА_ТЫ_УШЁЛ : (р.нарублено == 0 ? Lines.ДРОВА_НЕ_УСПЕЛ : null);
        }

        if (р.убежал && this.несётДрова(who)) {
            р.убежал = false;
            return Lines.ДРОВА_ТЫ_УБЕЖАЛ;
        }

        if (р.помощь && !this.несётДрова(who)) {
            return null;
        }

        if ("топор".equals(р.бросил)) {
            return Lines.ДРОВА_ТОПОР_СЛОМАЛСЯ;
        }

        if (this.издали) {
            return тыВыше ? Lines.ДРОВА_БРОСАЮ_СНИЗУ : Lines.ДРОВА_БРОСАЮ_ОТСЮДА;
        }

        if ("нет деревьев".equals(р.бросил) && р.нарублено == 0) {
            return Lines.ДРОВА_НЕ_НАШЁЛ;
        }

        if (р.шаг == Request.Шаг.ПРИ_ВСТРЕЧЕ) {
            return Lines.ДРОВА_ПРИ_ВСТРЕЧЕ;
        }

        if ("за мной".equals(р.бросил)) {
            return this.несётДрова(who) ? Lines.ДРОВА_ДЕРЖИ : null;
        }

        if ("нет деревьев".equals(р.бросил)) {
            return Lines.ДРОВА_БОЛЬШЕ_НЕТ;
        }

        return switch (р.бросил) {
            case "хватит", "не надо" -> Lines.ДРОВА_ХВАТИТ;
            case "устал" -> Tiredness.устал(who) ? Lines.ДРОВА_УСТАЛ : Lines.ДРОВА_ВЫСПАЛСЯ;
            case "дождь" -> Lines.ДРОВА_ДОЖДЬ_ДЕРЖИ;
            case "укрытие" -> Lines.ДРОВА_УКРЫТИЕ_ДЕРЖИ;
            case "из сундука" -> Lines.ДРОВА_ИЗ_СУНДУКА;
            default -> р.помощь ? Lines.ДРОВА_ПОМОГ_ДЕРЖИ : Lines.ДРОВА_ДЕРЖИ;
        };
    }

    private int бросьВверх(BoryaEntity who, ServerPlayer ты) {
        Container мешок = who.bag();
        int всего = 0;

        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (!s.isEmpty() && упавшееСДерева(s)) {
                ItemEntity e = Toss.вверх(who, s, ты.position());
                if (e == null) {
                    break;
                }

                мешок.setItem(i, ItemStack.EMPTY);
                всего += s.getCount();
                this.брошено.add(e);
            }
        }

        return всего;
    }

    private void спускайся(BoryaEntity who, ServerLevel мир, Request р, ServerPlayer ты) {
        р.ждалСпуска = true;
        р.ждуСпускаДо = мир.getGameTime() + 1200L;
        this.дойтиВ = мир.getGameTime() + 40L;
        this.смотретьНа(who, ты);
        Remark.сказать(who, Lines.ДРОВА_СПУСКАЙСЯ, this);
        McFriend.LOGGER.info("Боря: дрова — тебе наверх не докинуть: «спускайся», жду минуту");
    }

    private boolean подойтиРаз(BoryaEntity who, ServerLevel мир, BlockPos куда, double близко) {
        double dx = who.getX() - (куда.getX() + 0.5);
        double dz = who.getZ() - (куда.getZ() + 0.5);
        if (Math.hypot(dx, dz) <= близко && Math.abs(who.getY() - куда.getY()) < 2.5) {
            return true;
        }

        boolean идёт = this.trip >= 0 && who.trip() == this.trip;
        if (!идёт && мир.getGameTime() >= this.дойтиВ) {
            this.дойтиВ = мир.getGameTime() + 40L;
            this.послать(who, куда);
        }

        return false;
    }

    private boolean неПодойти(BoryaEntity who, ServerLevel мир, ServerPlayer ты) {
        double даль = Math.hypot(ты.getX() - who.getX(), ты.getZ() - who.getZ());
        if (!(даль > 5.0) && who.onGround() && !who.вода().мнётся() && "НЕТ".equals(who.вода().наБерегу())) {
            if (this.рядомС < 0L) {
                this.рядомС = мир.getGameTime();
            }

            long рядом = мир.getGameTime() - this.рядомС;
            boolean стоит = this.стоитНаМесте(who, мир, 20);
            if (рядом >= 20L && (стоит || рядом >= 100L)) {
                McFriend.LOGGER.info("Боря: дрова — ближе к тебе не подойти, бросаю отсюда ({} бл)", String.format("%.1f", даль));
                return true;
            } else {
                return false;
            }
        } else {
            this.рядомС = -1L;
            return false;
        }
    }

    private boolean стоитНаМесте(BoryaEntity who, ServerLevel мир, int тиков) {
        long сейчас = мир.getGameTime();
        boolean подряд = this.стоитТик == сейчас - 1L;
        this.стоитТик = сейчас;
        if (!who.вода().мнётся() && подряд && who.onGround() && this.стоитГде != null && !(who.position().distanceTo(this.стоитГде) > 0.5)) {
            return сейчас - this.стоитС >= тиков;
        }

        this.стоитС = сейчас;
        this.стоитГде = who.position();
        return false;
    }

    private static boolean тупик(BoryaEntity who) {
        return true;
    }

    private void кТебеИлиСундук(BoryaEntity who, ServerLevel мир, Request р, ServerPlayer ты) {
        this.стоитТик = -1L;
        if (р.мимоТебя) {
            McFriend.LOGGER.info("Боря: дрова — до тебя всё ещё не дойти: ношу с собой, попробую позже");
            this.ношуССобой(мир, р);
        } else if (р.столбКТебе) {
            this.неВышлоСтолбом(who, мир, р, "с крыши к тебе не дойти");
        } else {
            BlockPos низ = местоДляСтолба(мир, who, ты);
            int высота = низ == null ? 0 : ты.blockPosition().getY() - низ.getY();
            int блоков = сколькоНеБрёвен(who);
            if (низ != null && блоков >= высота) {
                McFriend.LOGGER
                    .info(
                        "Боря: дрова — до тебя не дойти ({} бл): ставлю столб к тебе у {}, высота {}, блоков {}",
                        Math.round(ты.distanceTo(who)),
                        низ.toShortString(),
                        высота,
                        блоков
                    );
                р.столбКТебе = true;
                this.кТебеНиз = низ;
                this.кТебеВерх = ты.blockPosition().getY();
            } else {
                McFriend.LOGGER
                    .info(
                        "Боря: дрова — до тебя не дойти ({} бл), столб не поставить ({}): {}",
                        Math.round(ты.distanceTo(who)),
                        низ == null ? "негде" : "блоков " + блоков + " из " + высота,
                        who.дом().дом() != null ? "несу в сундук" : "ношу с собой"
                    );
                р.мимоТебя = true;
                this.вСундукИлиССобой(who, мир, р);
            }
        }
    }

    private boolean столбКТебе(BoryaEntity who, ServerLevel мир, Request р, ServerPlayer ты) {
        if (ты.blockPosition().getY() < this.кТебеВерх) {
            McFriend.LOGGER.info("Боря: дрова — ты спустился: столб к тебе не нужен");
            this.кТебеНиз = null;
            if (р.столб.isEmpty()) {
                р.столбКТебе = false;
            } else {
                р.шаг = Request.Шаг.СПУСК;
            }

            return false;
        } else {
            if (this.прыгнулС != null) {
                this.прыжок(who, мир, р);
                return false;
            }

            BlockPos ноги = who.blockPosition();
            boolean наСтолбе = р.столб.contains(ноги.below());
            if (наСтолбе && ноги.getY() >= this.кТебеВерх) {
                McFriend.LOGGER.info("Боря: дрова — столб к тебе: поднялся ({} бл), иду к тебе", р.столб.size());
                this.кТебеНиз = null;
                this.стоитТик = -1L;
                return true;
            }

            if (наСтолбе || ноги.getX() == this.кТебеНиз.getX() && ноги.getZ() == this.кТебеНиз.getZ()) {
                who.stop();
                this.trip = -1;
                if (!this.начатьПрыжок(who, мир, р)) {
                    this.неВышлоСтолбом(who, мир, р, чемСтавить(who, false).isEmpty() ? "блоки кончились" : "выше не подняться");
                }

                return false;
            } else if (this.стоитНаМесте(who, мир, 80) && тупик(who)) {
                this.неВышлоСтолбом(who, мир, р, "до подножия не дойти");
                return false;
            } else {
                this.подойти(who, this.кТебеНиз, 0.3);
                return false;
            }
        }
    }

    private void неВышлоСтолбом(BoryaEntity who, ServerLevel мир, Request р, String почему) {
        McFriend.LOGGER
            .info(
                "Боря: дрова — столб к тебе не вышел ({}): {}",
                почему,
                р.столб.isEmpty() ? (who.дом().дом() != null ? "несу в сундук" : "ношу с собой") : "разбираю"
            );
        this.кТебеНиз = null;
        р.мимоТебя = true;
        if (!р.столб.isEmpty()) {
            р.шаг = Request.Шаг.СПУСК;
        } else {
            р.столбКТебе = false;
            this.вСундукИлиССобой(who, мир, р);
        }
    }

    private void вСундукИлиССобой(BoryaEntity who, ServerLevel мир, Request р) {
        if (who.дом().дом() != null) {
            р.шаг = Request.Шаг.СУНДУК;
        } else {
            this.ношуССобой(мир, р);
        }
    }

    private void ношуССобой(ServerLevel мир, Request р) {
        р.шаг = Request.Шаг.ПРИ_ВСТРЕЧЕ;
        р.неРаньше = мир.getGameTime() + 400L;
        this.кончил = true;
    }

    static BlockPos местоДляСтолба(ServerLevel мир, BoryaEntity who, ServerPlayer ты) {
        BlockPos б = who.blockPosition();
        int верх = ты.blockPosition().getY();
        BlockPos лучшее = null;
        double дешевле = Double.MAX_VALUE;

        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                for (int dy = 2; dy >= -2; dy--) {
                    BlockPos низ = б.offset(dx, dy, dz);
                    if (встать(мир, низ)) {
                        int высота = верх - низ.getY();
                        if (высота >= 1 && высота <= 16 && пусто(мир, низ, верх + 1) && естьКрыша(мир, низ.atY(верх))) {
                            double цена = высота * 2.0 + Math.hypot(dx, dz) + 0.5 * Math.hypot(ты.getX() - низ.getX() - 0.5, ты.getZ() - низ.getZ() - 0.5);
                            if (цена < дешевле) {
                                дешевле = цена;
                                лучшее = низ.immutable();
                            }
                        }
                        break;
                    }
                }
            }
        }

        return лучшее;
    }

    private static boolean встать(ServerLevel мир, BlockPos ноги) {
        BlockPos под = ноги.below();
        return мир.getBlockState(под).isFaceSturdy(мир, под, Direction.UP) && проходимо(мир, ноги) && проходимо(мир, ноги.above());
    }

    private static boolean проходимо(ServerLevel мир, BlockPos p) {
        BlockState s = мир.getBlockState(p);
        return s.getCollisionShape(мир, p).isEmpty() && s.getFluidState().isEmpty();
    }

    private static boolean пусто(ServerLevel мир, BlockPos низ, int доY) {
        for (int y = низ.getY(); y <= доY; y++) {
            if (!проходимо(мир, низ.atY(y))) {
                return false;
            }
        }

        return true;
    }

    private static boolean естьКрыша(ServerLevel мир, BlockPos верх) {
        for (Direction к : Plane.HORIZONTAL) {
            if (встать(мир, верх.relative(к))) {
                return true;
            }
        }

        return false;
    }

    private boolean несётДрова(BoryaEntity who) {
        return несётТвоего(who, who.дрова()) > 0;
    }

    private static boolean влезетЧтоНесёт(BoryaEntity who, ServerPlayer ты) {
        if (несётТвоего(who, who.дрова()) <= 0) {
            return false;
        }

        for (int i = 0; i < who.bag().getContainerSize(); i++) {
            ItemStack s = who.bag().getItem(i);
            if (!s.isEmpty() && упавшееСДерева(s) && влезет(ты, s)) {
                return true;
            }
        }

        return false;
    }

    private static boolean влезет(ServerPlayer ты, ItemStack s) {
        return ты.getInventory().getFreeSlot() >= 0 || ты.getInventory().getSlotWithRemainingSpace(s) >= 0;
    }

    private int бросьТебе(BoryaEntity who, ServerPlayer ты) {
        Container мешок = who.bag();
        int всего = 0;

        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (!s.isEmpty() && упавшееСДерева(s)) {
                ItemStack вРуку = s.copy();
                мешок.setItem(i, ItemStack.EMPTY);
                всего += вРуку.getCount();
                ItemEntity e = Toss.подНоги(who, вРуку, ты.position());
                if (e != null) {
                    this.брошено.add(e);
                }
            }
        }

        return всего;
    }

    private void готово(BoryaEntity who, Request р, boolean чисто) {
        if (р.заМной) {
            who.flip("ходить за мной", true);
        }

        who.дрова(null);
        this.кончил = true;
        McFriend.LOGGER.info("Боря: дрова — просьба кончилась{}", чисто ? "" : " (не всё ты поднял)");
    }

    private boolean дошёлДомой(BoryaEntity who, ServerLevel мир, HomeMemory.Дом дом) {
        double отДома = Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z());
        if (!(отДома <= 4.0) && !BoryaBed.вДоме(дом, who.blockPosition())) {
            if (this.домойТрип >= 0 && who.trip() == this.домойТрип) {
                return false;
            }

            if (this.домойТрип >= 0 && отДома <= 16.0) {
                this.домойТрип = -1;
                return true;
            }

            if (мир.getGameTime() >= this.домойНеРаньше) {
                this.домойПослал++;
                this.домойНеРаньше = мир.getGameTime() + 40L;
                this.домойТрип = this.послать(who, BlockPos.containing(дом.x(), дом.низ(), дом.z())) ? who.trip() : -1;
            }

            return false;
        } else {
            this.домойТрип = -1;
            return true;
        }
    }

    private void вСундук(BoryaEntity who, ServerLevel мир, Request р) {
        HomeMemory.Дом дом = who.дом().дом();
        if (р.себе) {
            this.домойСебе(who, мир, р);
        } else if (дом == null) {
            р.шаг = Request.Шаг.ПРИ_ВСТРЕЧЕ;
        } else {
            ServerPlayer ты = кому(who, мир, р);
            if (!р.мимоТебя && !"дождь".equals(р.бросил) && (this.сундукКуда == null || this.сундукШаг == 0) && ты != null && ты.distanceTo(who) <= 60.0) {
                McFriend.LOGGER.info("Боря: дрова — нёс в сундук, а ты в {} бл: несу тебе", Math.round(ты.distanceTo(who)));
                this.сундукКуда = null;
                р.шаг = Request.Шаг.ОТДАТЬ;
            } else if (!р.мимоТебя && ты != null && BoryaBed.вДоме(дом, ты.blockPosition()) && ты.distanceTo(who) <= 60.0) {
                р.шаг = Request.Шаг.ОТДАТЬ;
            } else {
                if (this.сундукКуда == null) {
                    if (this.домойНекуда) {
                        if (this.домойПослал > 5) {
                            McFriend.LOGGER.info("Боря: дрова — домой не дойти: ношу с собой");
                            this.домойНекуда = false;
                            this.домойПослал = 0;
                            р.шаг = Request.Шаг.ПРИ_ВСТРЕЧЕ;
                            return;
                        }

                        if (!this.дошёлДомой(who, мир, дом)) {
                            return;
                        }

                        this.домойНекуда = false;
                        this.домойПослал = 0;
                    }

                    this.сундукКуда = сундукВДоме(мир, дом, who);
                    if (this.сундукКуда == null) {
                        if (!this.дошёлДомой(who, мир, дом)) {
                            this.домойНекуда = true;
                            McFriend.LOGGER.info("Боря: дрова — в доме нет сундука с местом: несу домой, там решу");
                            return;
                        }

                        McFriend.LOGGER.info("Боря: дрова — дома, сундука с местом нет, тебя нет: ношу с собой, жду у дома");
                        р.шаг = Request.Шаг.ПРИ_ВСТРЕЧЕ;
                        return;
                    }

                    this.сундукШаг = 0;
                }

                if (this.сундукШаг == 0) {
                    if (!this.подойти(who, this.сундукКуда, 1.8)) {
                        if (this.стоитНаМесте(who, мир, 80) && тупик(who)) {
                            McFriend.LOGGER.info("Боря: дрова — до сундука у {} не дойти: ношу с собой", this.сундукКуда.toShortString());
                            this.сундукКуда = null;
                            this.ношуССобой(мир, р);
                        }
                    } else {
                        who.stop();
                        this.смотреть(who, Vec3.atCenterOf(this.сундукКуда));
                        Box.open(мир, this.сундукКуда);
                        this.сундукШаг = 1;
                        this.паузаДо = мир.getGameTime() + 10L;
                    }
                } else if (this.сундукШаг == 1) {
                    Container ящик = Box.at(мир, this.сундукКуда);
                    List<ItemStack> свои = отложитьСвои(who, р);
                    int брёвен = ящик == null ? 0 : Box.move(who.bag(), ящик, s -> s.is(ItemTags.LOGS), Integer.MAX_VALUE);
                    if (ящик != null) {
                        Box.move(who.bag(), ящик, Wood::упавшееСДерева, Integer.MAX_VALUE);
                    }

                    вернутьСвои(who, свои);
                    who.swing(InteractionHand.MAIN_HAND);
                    р.сундук = this.сундукКуда;
                    р.вСундуке += брёвен;
                    this.сундукШаг = 2;
                    this.паузаДо = мир.getGameTime() + 10L;
                    McFriend.LOGGER.info("Боря: дрова — положил в сундук {} брёвен у {}", брёвен, this.сундукКуда.toShortString());
                } else {
                    Box.close(мир, this.сундукКуда);
                    this.сундукКуда = null;
                    if (р.заМной) {
                        who.flip("ходить за мной", true);
                        р.заМной = false;
                    }

                    р.шаг = р.вСундуке > 0 ? Request.Шаг.ДОЛОЖИТЬ : Request.Шаг.ПРИ_ВСТРЕЧЕ;
                    р.вопрос = "";
                    this.кончил = true;
                }
            }
        }
    }

    static BlockPos сундукВДоме(ServerLevel мир, HomeMemory.Дом дом, BoryaEntity who) {
        BlockPos лучший = null;
        double ближе = Double.MAX_VALUE;
        int cx = (int)Math.floor(дом.x());
        int cz = (int)Math.floor(дом.z());
        int видел = 0;
        int вне = 0;

        for (BlockPos p : BlockPos.betweenClosed(cx - 24, дом.низ() - 1, cz - 24, cx + 24, дом.верх() + 1, cz + 24)) {
            BlockState s = мир.getBlockState(p);
            if (s.getBlock() instanceof ChestBlock && !Box.trapped(мир, p)) {
                видел++;
                if (!BoryaBed.вДоме(дом, p)) {
                    вне++;
                } else {
                    Container ящик = Box.at(мир, p);
                    if (ящик != null && естьМесто(ящик, who.bag())) {
                        double d = p.distSqr(who.blockPosition());
                        if (d < ближе) {
                            лучший = p.immutable();
                            ближе = d;
                        }
                    }
                }
            }
        }

        if (лучший == null) {
            McFriend.LOGGER
                .info(
                    "Боря: дрова — сундуков у дома {}, вне дома {}; дом {}–{} по высоте, середина {}, {}",
                    видел,
                    вне,
                    дом.низ(),
                    дом.верх(),
                    String.format("%.1f", дом.x()),
                    String.format("%.1f", дом.z())
                );
        }

        return лучший;
    }

    static boolean естьМесто(Container ящик, Container мешок) {
        for (int j = 0; j < мешок.getContainerSize(); j++) {
            ItemStack бревно = мешок.getItem(j);
            if (!бревно.isEmpty() && бревно.is(ItemTags.LOGS)) {
                for (int i = 0; i < ящик.getContainerSize(); i++) {
                    ItemStack s = ящик.getItem(i);
                    if (s.isEmpty() || ItemStack.isSameItemSameComponents(s, бревно) && s.getCount() < s.getMaxStackSize()) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private void доложить(BoryaEntity who, ServerLevel мир, Request р) {
        ServerPlayer ты = кому(who, мир, р);
        if (ты == null) {
            this.кончил = true;
        } else if ("отдай".equals(р.ответ)) {
            this.изСундука(who, мир, р);
        } else if ("пусть".equals(р.ответ)) {
            if (this.заглянуть == 2 && р.сундук != null) {
                Box.close(мир, р.сундук);
            }

            McFriend.LOGGER.info("Боря: дрова — пусть лежит в сундуке");
            who.дрова(null);
            this.кончил = true;
        } else if (!"сундук".equals(р.вопрос)) {
            if (ты.distanceTo(who) > 60.0) {
                this.кончил = true;
            } else if (!this.подойти(who, ты.blockPosition(), 3.5)) {
                if (this.стоитНаМесте(who, мир, 40) && тупик(who)) {
                    McFriend.LOGGER.info("Боря: дрова — сказать про сундук: до тебя не дойти, скажу позже");
                    р.неРаньше = мир.getGameTime() + 400L;
                    this.кончил = true;
                }
            } else if (this.видитТебя(who, ты)) {
                who.stop();
                this.лежалоПриВопросе = брёвенВСундуке(мир, р);
                р.вопрос = "сундук";
                р.ждётДо = мир.getGameTime() + 1200L;
                Remark.сказать(who, Lines.ДРОВА_В_СУНДУКЕ, this);
            }
        } else if (this.заглянуть != 0) {
            this.заглянуть(who, мир, р, ты);
        } else {
            this.смотреть(who, ты.getEyePosition());
            if (мир.getGameTime() % 10L == 0L && this.тыБрал(мир, р, ты)) {
                McFriend.LOGGER.info("Боря: дрова — ты брал из сундука, пока я спрашивал: загляну");
                this.отпуститьВзгляд(who);
                this.заглянуть = 1;
            } else {
                if (мир.getGameTime() > р.ждётДо) {
                    who.дрова(null);
                    this.кончил = true;
                }
            }
        }
    }

    private static int брёвенВСундуке(ServerLevel мир, Request р) {
        Container ящик = р.сундук == null ? null : Box.at(мир, р.сундук);
        if (ящик == null) {
            return -1;
        }

        int всего = 0;

        for (int i = 0; i < ящик.getContainerSize(); i++) {
            if (ящик.getItem(i).is(ItemTags.LOGS)) {
                всего += ящик.getItem(i).getCount();
            }
        }

        return всего;
    }

    private boolean тыБрал(ServerLevel мир, Request р, ServerPlayer ты) {
        if (р.сундук != null && this.лежалоПриВопросе >= 0 && !(ты.distanceToSqr(Vec3.atCenterOf(р.сундук)) > 25.0)) {
            int сейчас = брёвенВСундуке(мир, р);
            return сейчас >= 0 && сейчас < this.лежалоПриВопросе;
        } else {
            return false;
        }
    }

    private void заглянуть(BoryaEntity who, ServerLevel мир, Request р, ServerPlayer ты) {
        switch (this.заглянуть) {
            case 1:
                if (р.сундук == null || Box.at(мир, р.сундук) == null) {
                    this.заглянуть = 0;
                    return;
                }

                if (!this.подойти(who, р.сундук, 1.8)) {
                    return;
                }

                who.stop();
                Box.open(мир, р.сундук);
                this.смотреть(who, Vec3.atCenterOf(р.сундук));
                this.заглянуть = 2;
                this.паузаДо = мир.getGameTime() + 10L;
                break;
            case 2:
                Box.close(мир, р.сундук);
                int осталось = брёвенВСундуке(мир, р);
                if (осталось == 0) {
                    McFriend.LOGGER.info("Боря: дрова — заглянул в сундук: пусто, ты уже забрал");
                    this.заглянуть = 3;
                    return;
                }

                McFriend.LOGGER.info("Боря: дрова — заглянул в сундук: осталось {}", осталось);
                р.вСундуке = Math.min(р.вСундуке, Math.max(осталось, 0));
                this.лежалоПриВопросе = осталось;
                this.заглянуть = 0;
                break;
            case 3:
                this.пустоКТебе(who, мир, ты);
                break;
            default:
                this.заглянуть = 0;
        }
    }

    private void пустоКТебе(BoryaEntity who, ServerLevel мир, ServerPlayer ты) {
        long сейчас = мир.getGameTime();
        if (this.пустоИдётС < 0L) {
            this.пустоИдётС = сейчас;
        }

        if (ты == null || !(ты.distanceTo(who) > 3.5) || сейчас - this.пустоИдётС >= 400L || this.подойти(who, ты.blockPosition(), 3.5)) {
            who.stop();
            if (ты != null) {
                this.смотреть(who, ты.getEyePosition());
            }

            McFriend.LOGGER.info("Боря: дрова — сундук пуст, сказал тебе");
            Remark.сказать(who, Lines.ДРОВА_ТЫ_ЗАБРАЛ, this);
            who.дрова(null);
            this.кончил = true;
            this.пустоИдётС = -1L;
            this.заглянуть = 0;
        }
    }

    private void изСундука(BoryaEntity who, ServerLevel мир, Request р) {
        if (this.сундукШаг == 13) {
            this.пустоКТебе(who, мир, кому(who, мир, р));
            if (this.кончил) {
                this.сундукШаг = 0;
            }
        } else if (р.сундук == null) {
            р.шаг = Request.Шаг.ОТДАТЬ;
        } else {
            if (this.сундукШаг < 10) {
                this.сундукШаг = 10;
                this.отпуститьВзгляд(who);
            }

            if (this.сундукШаг == 10) {
                if (this.подойти(who, р.сундук, 1.8)) {
                    who.stop();
                    Box.open(мир, р.сундук);
                    this.смотреть(who, Vec3.atCenterOf(р.сундук));
                    this.сундукШаг = 11;
                    this.паузаДо = мир.getGameTime() + 10L;
                }
            } else if (this.сундукШаг == 11) {
                Container ящик = Box.at(мир, р.сундук);
                int взял = ящик == null ? 0 : Box.move(ящик, who.bag(), s -> s.is(ItemTags.LOGS), р.вСундуке);
                who.swing(InteractionHand.MAIN_HAND);
                McFriend.LOGGER.info("Боря: дрова — взял из сундука {} брёвен", взял);
                if (взял == 0) {
                    Box.close(мир, р.сундук);
                    this.сундукШаг = 13;
                    this.пустоИдётС = -1L;
                    McFriend.LOGGER.info("Боря: дрова — пришёл к сундуку, а там пусто: иду сказать тебе");
                } else {
                    this.сундукШаг = 12;
                    this.паузаДо = мир.getGameTime() + 10L;
                }
            } else {
                Box.close(мир, р.сундук);
                р.сундук = null;
                р.вСундуке = 0;
                р.ответ = "";
                р.вопрос = "";
                р.бросил = "из сундука";
                р.шаг = Request.Шаг.ОТДАТЬ;
                this.сундукШаг = 0;
            }
        }
    }

    private void прятаться(BoryaEntity who, ServerLevel мир, Request р) {
        ServerPlayer ты = кому(who, мир, р);
        if (ты != null && ты.distanceTo(who) <= 6.0) {
            р.бросил = "укрытие";
            р.шаг = Request.Шаг.ОТДАТЬ;
        } else if (!дождь(мир, who) && !мир.isRaining()) {
            р.бросил = "дождь";
            р.шаг = this.кудаНести(who, мир, р) == Request.Шаг.ПРЯТАТЬСЯ ? Request.Шаг.ОТДАТЬ : this.кудаНести(who, мир, р);
            this.укрытие = null;
        } else {
            if (this.укрытие == null) {
                this.укрытие = гдеСухо(мир, who);
                if (this.укрытие == null) {
                    return;
                }

                Remark.сказать(who, Lines.ДРОВА_ПРЯЧУСЬ, this);
            }

            this.подойти(who, this.укрытие, 0.8);
        }
    }

    static BlockPos гдеСухо(ServerLevel мир, BoryaEntity who) {
        BlockPos лучший = null;
        double ближе = Double.MAX_VALUE;
        int рост = (int)Math.ceil(who.getBbHeight());

        for (BlockPos p : BlockPos.betweenClosed(who.blockPosition().offset(-12, -3, -12), who.blockPosition().offset(12, 3, 12))) {
            if (!мир.isRainingAt(p.above(рост)) && !мир.canSeeSky(p.above(рост)) && можноСтоять(мир, p, рост)) {
                double d = p.distSqr(who.blockPosition());
                if (d < ближе) {
                    лучший = p.immutable();
                    ближе = d;
                }
            }
        }

        return лучший;
    }

    private boolean видитТебя(BoryaEntity who, Player ты) {
        if (Sights.видитТебя(who, ты)) {
            return true;
        }

        BlockPos откуда = Sights.откудаВидно(who, ты);
        if (откуда != null) {
            this.подойти(who, откуда, 1.0);
        }

        return false;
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
            this.послать(who, куда);
        }

        return false;
    }

    private boolean послать(BoryaEntity who, BlockPos куда) {
        who.вплавь(true);
        who.hurry(true);
        if (!who.sendTo(куда)) {
            return false;
        }

        this.trip = who.trip();
        this.послан = куда.immutable();
        return true;
    }

    static ServerPlayer игрок(ServerLevel мир, Request р) {
        return р.чей != null && мир.getPlayerByUUID(р.чей) instanceof ServerPlayer п && п.isAlive() ? п : null;
    }

    private static ServerPlayer кому(BoryaEntity who, ServerLevel мир, Request р) {
        return who.шахта().тыНедоступен() ? null : игрок(мир, р);
    }
}
