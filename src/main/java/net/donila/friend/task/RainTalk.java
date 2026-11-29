package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Weather;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class RainTalk {
    static final int МЕЖДУ = 80;
    static final double БЕЖАТЬ_ЕЩЁ = 5.0;
    static final int ПЕРЕЖДАТЬ_ОТ = 2400;
    static final int ПЕРЕЖДАТЬ_ДО = 3600;
    static final int ЖДАТЬ_СКАЗАТЬ = 160;
    static final int ЖДАТЬ_ВЫСОХ = 400;
    static final int ЖДАТЬ_НАЧАЛО = 100;
    static final int НОВЫЙ_ДОЖДЬ = 600;
    static final int ГЛЯДЕТЬ = 20;
    static final int ДОВЕСТИ = 20;
    static final int ИСКАТЬ_УЛИЦУ = 8;
    static final double ТЫ_РЯДОМ = 16.0;
    public static final String ПРО_ПОГОДУ = "сказал про погоду";
    private static final AtomicInteger СБРОС = new AtomicInteger();
    private int сброшено = СБРОС.get();
    private boolean дождь;
    private long дождьБыл = -1L;
    private boolean началоГотово;
    private long началоЖдётС = -1L;
    private boolean бегСказан;
    private boolean прятался;
    private Shelter.Вид добежалДо;
    private long добежалКогда = -1L;
    private long пережидатьС = -1L;
    private boolean негдеСказано;
    private long негдеС = -1L;
    private boolean высохСказано;
    private long высохЖдётС = -1L;
    private boolean мокВЭтотДождь;
    private long конецЖдётС = -1L;
    private long снегБыл = -1L;
    private boolean снегЖдёт;
    private RainTalk.Сценка сценка;
    private Vec3 смотрелНаТочку;
    private Player смотрелНаТебя;
    private long последняя = -1L;
    private Lines.Фраза говорит;
    private int кусок = -1;
    private int взгляд = Integer.MIN_VALUE;
    private final List<ResourceLocation> история = new ArrayList<>();
    private Lines.Фраза последняяФраза;

    public static void сброс() {
        СБРОС.incrementAndGet();
    }

    public void tick(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир) {
            long var9 = мир.getGameTime();
            if (this.сброшено != СБРОС.get()) {
                this.сброшено = СБРОС.get();
                this.сбросить(who, var9);
            }

            this.лицоПоКуску(who);
            if (who.bubble().моя(this)) {
                this.последняя = var9;
            }

            Weather погода = who.погода();
            boolean снаружи = погода.снаружиДождь();
            boolean наНём = снаружи && погода.сейчас().где() == Weather.Где.НА_НЁМ;
            boolean прячется = who.tasks().current() instanceof Hide;
            if (снаружи) {
                if (!this.дождь || var9 - this.дождьБыл > 600L) {
                    this.новыйДождь();
                }

                this.дождь = true;
                this.дождьБыл = var9;
            } else if (this.дождь && !мир.isRaining()) {
                this.дождь = false;
                this.кончился(who, var9);
            }

            this.сценка(who, var9, прячется);
            if (this.дождь) {
                this.началоИБег(who, var9, наНём, прячется);
                this.добежал(who, var9);
                this.высох(who, var9, прячется);
                this.пережидает(who, var9, прячется);
                this.негде(who, var9, наНём, прячется);
            } else {
                this.конец(who, var9);
            }

            this.снег(who, var9);
            this.прятался = прячется;
        }
    }

    private void новыйДождь() {
        this.началоГотово = false;
        this.началоЖдётС = -1L;
        this.пережидатьС = -1L;
        this.негдеСказано = false;
        this.негдеС = -1L;
        this.высохСказано = false;
        this.высохЖдётС = -1L;
        this.мокВЭтотДождь = false;
        this.конецЖдётС = -1L;
    }

    private void началоИБег(BoryaEntity who, long сейчас, boolean наНём, boolean прячется) {
        if (!this.началоГотово && наНём) {
            if (this.началоЖдётС < 0L) {
                this.началоЖдётС = сейчас;
            }

            if (!who.said().можно(Lines.ДОЖДЬ_НАЧАЛСЯ, сейчас) || сейчас - this.началоЖдётС > 100L) {
                this.началоГотово = true;
            } else if (this.можно(who, сейчас) && this.сразу(who, Lines.ДОЖДЬ_НАЧАЛСЯ, "первые капли", сейчас)) {
                this.началоГотово = true;
            }
        }

        if (прячется && !this.прятался) {
            this.бегСказан = false;
        }

        if (прячется && !this.бегСказан && who.said().можно(Lines.ДОЖДЬ_БЕЖИТ, сейчас)) {
            Shelter.Место м = who.укрытие().место();
            if (м != null && Math.sqrt(who.blockPosition().distSqr(м.где())) > 5.0 && this.можно(who, сейчас)) {
                this.бегСказан = this.сразу(who, Lines.ДОЖДЬ_БЕЖИТ, "бежит в укрытие: " + м.словами(), сейчас);
            }
        }
    }

    void спрятался(BoryaEntity who, Shelter.Вид вид) {
        this.добежалДо = вид;
        this.добежалКогда = who.level().getGameTime();
    }

    private void добежал(BoryaEntity who, long сейчас) {
        if (this.добежалДо != null) {
            if (сейчас - this.добежалКогда > 160L) {
                this.добежалДо = null;
            } else if (this.можно(who, сейчас)) {
                boolean дом = this.добежалДо == Shelter.Вид.ДОМ || this.добежалДо == Shelter.Вид.ДОМ_У_ПЕЧКИ;
                ResourceLocation вид = дом ? Lines.ДОЖДЬ_ДОМА : Lines.ДОЖДЬ_УКРЫЛСЯ;
                if (who.said().можно(вид, сейчас)) {
                    this.глядя(who, вид, Set.of(), "спрятался: " + this.добежалДо.слово, false, сейчас);
                }

                this.добежалДо = null;
                this.пережидатьС = сейчас + this.через(who);
            }
        }
    }

    private void высох(BoryaEntity who, long сейчас, boolean прячется) {
        int уровень = who.вода().уровень();
        if (уровень > 0) {
            this.мокВЭтотДождь = true;
        }

        if (!this.высохСказано && this.высохЖдётС < 0L && this.мокВЭтотДождь && уровень == 0 && who.погода().вСухомУДождя() && !прячется) {
            this.высохЖдётС = сейчас;
            this.мокВЭтотДождь = false;
            this.добежалДо = null;
        }

        if (this.высохЖдётС >= 0L) {
            if (сейчас - this.высохЖдётС <= 400L && who.погода().вСухомУДождя()) {
                if (this.можно(who, сейчас)) {
                    ResourceLocation вид = Shelter.дома(who) ? Lines.ДОЖДЬ_ДОМА : Lines.ДОЖДЬ_УКРЫЛСЯ;
                    this.глядя(who, вид, Set.of("сухой"), "высох в укрытии", false, сейчас);
                    this.высохСказано = true;
                    this.высохЖдётС = -1L;
                }
            } else {
                this.высохЖдётС = -1L;
            }
        }
    }

    private void пережидает(BoryaEntity who, long сейчас, boolean прячется) {
        if (who.погода().вСухомУДождя() && !прячется) {
            if (this.пережидатьС < 0L) {
                this.пережидатьС = сейчас + this.через(who);
            } else {
                if (сейчас >= this.пережидатьС && this.можно(who, сейчас) && who.said().можно(Lines.ДОЖДЬ_ЖДЁТ, сейчас)) {
                    this.глядя(who, Lines.ДОЖДЬ_ЖДЁТ, Set.of(), "пережидает дождь", false, сейчас);
                    this.пережидатьС = сейчас + this.через(who);
                }
            }
        }
    }

    private void негде(BoryaEntity who, long сейчас, boolean наНём, boolean прячется) {
        if (наНём && !прячется && who.укрытие().нет()) {
            boolean пора = !this.негдеСказано || сейчас >= this.негдеС;
            if (пора && this.можно(who, сейчас) && who.said().можно(Lines.ДОЖДЬ_НЕГДЕ, сейчас)) {
                this.сразу(who, Lines.ДОЖДЬ_НЕГДЕ, "укрытия нет", сейчас);
                this.негдеСказано = true;
                this.негдеС = сейчас + this.через(who);
            }
        }
    }

    private void кончился(BoryaEntity who, long сейчас) {
        this.добежалДо = null;
        this.высохЖдётС = -1L;
        if (this.сценка != null && this.сценка.шаг != RainTalk.Шаг.ГОВОРИТ) {
            this.бросить(who);
        }

        if (who.said().можно(Lines.ДОЖДЬ_КОНЧИЛСЯ, сейчас)) {
            this.конецЖдётС = сейчас;
        }
    }

    private void конец(BoryaEntity who, long сейчас) {
        if (this.конецЖдётС >= 0L) {
            if (сейчас - this.конецЖдётС > 160L) {
                this.конецЖдётС = -1L;
            } else {
                if (this.можно(who, сейчас)) {
                    this.конецЖдётС = -1L;
                    this.глядя(who, Lines.ДОЖДЬ_КОНЧИЛСЯ, Set.of(), "дождь кончился", true, сейчас);
                }
            }
        }
    }

    private void снег(BoryaEntity who, long сейчас) {
        Weather.Сводка с = who.погода().сейчас();
        boolean наНём = с.что() == Weather.Осадки.СНЕГ && с.где() == Weather.Где.НА_НЁМ;
        if (наНём) {
            if (this.снегБыл < 0L || сейчас - this.снегБыл > 600L) {
                this.снегЖдёт = true;
            }

            this.снегБыл = сейчас;
        }

        if (this.снегЖдёт) {
            if (наНём && who.said().можно(Lines.СНЕГ, сейчас)) {
                if (this.можно(who, сейчас)) {
                    this.сразу(who, Lines.СНЕГ, "пошёл снег", сейчас);
                    this.снегЖдёт = false;
                }
            } else {
                this.снегЖдёт = false;
            }
        }
    }

    private boolean сразу(BoryaEntity who, ResourceLocation вид, String почему, long сейчас) {
        Lines.Фраза ф = Lines.про(вид, who, who.met(), who.getRandom(), this.есть(who));
        if (ф.пусто()) {
            return false;
        }

        RainTalk.Сценка с = new RainTalk.Сценка(вид, ф, почему);
        с.ты = ф.тебе() ? this.ты(who) : null;
        this.говорить(who, с, сейчас);
        return true;
    }

    private void глядя(BoryaEntity who, ResourceLocation вид, Set<String> нужно, String почему, boolean поглядеть, long сейчас) {
        Lines.Фраза ф = Lines.про(вид, who, who.met(), who.getRandom(), this.есть(who), нужно);
        if (!ф.пусто()) {
            RainTalk.Сценка с = new RainTalk.Сценка(вид, ф, почему);
            Player ты = this.ты(who);
            Vec3 улица = улица(who);
            if (поглядеть && улица != null) {
                с.шаг = RainTalk.Шаг.УЛИЦА;
                с.точка = улица;
                с.ты = ф.тебе() ? ты : null;
            } else {
                с.шаг = RainTalk.Шаг.ПОВОРОТ;
                if (ф.тебе() && ты != null) {
                    с.ты = ты;
                } else if (улица != null) {
                    с.точка = улица;
                } else {
                    с.ты = ты;
                }
            }

            if (!с.естьКуда()) {
                this.говорить(who, с, сейчас);
            } else {
                с.с = сейчас;
                this.сценка = с;
                this.смотреть(who, с);
            }
        }
    }

    private void сценка(BoryaEntity who, long сейчас, boolean прячется) {
        RainTalk.Сценка с = this.сценка;
        if (с != null) {
            Task дело = who.tasks().current();
            if (!(дело instanceof Boom)
                && !(дело instanceof Fear)
                && !(дело instanceof Foe)
                && !(дело instanceof Fallen)
                && !who.ordered()
                && !прячется
                && !занятКроватью(дело)
                && who.ворчитНа() == null) {
                long прошло = сейчас - с.с;
                switch (с.шаг) {
                    case УЛИЦА:
                        this.смотреть(who, с);
                        if ((!who.eyes().наЦели() || прошло < 20L) && прошло < 40L) {
                            return;
                        }

                        if (с.ты != null) {
                            с.точка = null;
                            с.шаг = RainTalk.Шаг.ПОВОРОТ;
                            с.с = сейчас;
                            this.смотреть(who, с);
                            return;
                        }

                        this.говоритьВСценке(who, с, сейчас);
                        break;
                    case ПОВОРОТ:
                        this.смотреть(who, с);
                        if (who.eyes().наЦели() || прошло >= 20L) {
                            this.говоритьВСценке(who, с, сейчас);
                        }
                        break;
                    case ГОВОРИТ:
                        if (who.bubble().моя(this)) {
                            this.смотреть(who, с);
                            return;
                        }

                        this.бросить(who);
                }
            } else {
                this.бросить(who);
            }
        }
    }

    private void говоритьВСценке(BoryaEntity who, RainTalk.Сценка с, long сейчас) {
        if (who.bubble().говорит()) {
            if (сейчас - с.с > 160L) {
                this.бросить(who);
            }
        } else {
            this.говорить(who, с, сейчас);
        }
    }

    private void смотреть(BoryaEntity who, RainTalk.Сценка с) {
        if (с.шаг == RainTalk.Шаг.УЛИЦА && с.точка != null) {
            who.eyes().смотреть(с.точка, false);
        } else if (с.ты != null) {
            who.eyes().смотреть(с.ты);
        } else if (с.точка != null) {
            who.eyes().смотреть(с.точка, false);
        }
    }

    private void бросить(BoryaEntity who) {
        RainTalk.Сценка с = this.сценка;
        this.сценка = null;
        if (с != null) {
            boolean наш = с.ты != null && who.eyes().кто() == с.ты || с.точка != null && who.eyes().точка() == с.точка;
            if (наш) {
                who.eyes().отпустить();
            }
        }
    }

    public boolean держитВзгляд() {
        return this.сценка != null && this.сценка.естьКуда();
    }

    private boolean можно(BoryaEntity who, long сейчас) {
        if (this.сценка == null && !who.bubble().говорит() && (this.последняя < 0L || сейчас - this.последняя >= 80L)) {
            Water вода = who.вода();
            if (!вода.вВоде() && !вода.мнётся() && "НЕТ".equals(вода.наБерегу())) {
                Task дело = who.tasks().current();
                return !(дело instanceof Boom)
                    && !(дело instanceof Fear)
                    && !(дело instanceof Foe)
                    && !(дело instanceof Fallen)
                    && !(дело instanceof Tell)
                    && !(дело instanceof Ashore)
                    && !занятКроватью(дело)
                    && who.ворчитНа() == null;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private static boolean занятКроватью(Task дело) {
        return дело instanceof BedCarry || дело instanceof Sleep сон && сон.занятКроватью();
    }

    private void говорить(BoryaEntity who, RainTalk.Сценка с, long сейчас) {
        Lines.Фраза ф = с.ф;
        who.bubble().сказать(ф, this);
        who.said().сказал(с.вид, сейчас);
        who.met().встретил(с.вид);
        this.говорит = ф;
        this.кусок = -1;
        this.взгляд = Integer.MIN_VALUE;
        this.последняя = сейчас;
        this.история.add(с.вид);
        this.последняяФраза = ф;
        this.смотрелНаТочку = с.ты == null ? с.точка : null;
        this.смотрелНаТебя = с.ты;
        if (с.естьКуда()) {
            с.шаг = RainTalk.Шаг.ГОВОРИТ;
            с.с = сейчас;
            this.сценка = с;
            this.смотреть(who, с);
        }

        who.diary()
            .write(
                сейчас,
                ф.тебе() ? "сказал игроку" : "сказал про погоду",
                "«" + ф.текст() + "»",
                "",
                1,
                who.ordered() ? "приказ человека" : who.tasks().now(),
                с.почему
            );
        McFriend.LOGGER
            .info(
                "Боря: погода — «{}» ({}, {}; глядя {})",
                ф.текст(),
                с.вид.getPath(),
                с.почему,
                с.ты != null ? "на тебя" : (с.точка != null ? "на улицу" : "как есть")
            );
    }

    private Set<String> есть(BoryaEntity who) {
        Set<String> есть = new HashSet<>();
        ServerLevel мир = (ServerLevel)who.level();
        if (who.вода().уровень() == 0 && !who.вода().вВоде()) {
            есть.add("сухой");
        } else {
            есть.add("мокрый");
        }

        Player ты = this.ты(who);
        if (ты != null && (мир.isRainingAt(ты.blockPosition()) || мир.isRainingAt(BlockPos.containing(ты.getX(), ты.getBoundingBox().maxY, ты.getZ())))) {
            есть.add("ты под дождём");
        }

        if (!Shelter.дома(who)) {
            есть.add("не дома");
        }

        BlockPos печка = Shelter.печкаДома(who);
        if (печка != null) {
            есть.add("есть печка");
            BlockState блок = мир.getBlockState(печка);
            if (блок.hasProperty(BlockStateProperties.LIT) && блок.getValue(BlockStateProperties.LIT)) {
                есть.add("печка горит");
            }
        }

        Weather.Крыша чем = who.погода().сейчас().чем();
        if (чем == Weather.Крыша.ЛИСТВА) {
            есть.add("под деревом");
        } else if (чем == Weather.Крыша.КРЫША || чем == Weather.Крыша.ВОДА) {
            есть.add("не под деревом");
        }

        return есть;
    }

    private Player ты(BoryaEntity who) {
        return who.level().getNearestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, кто -> EntitySelector.NO_SPECTATORS.test(кто) && кто.isAlive());
    }

    private int через(BoryaEntity who) {
        return 2400 + who.getRandom().nextInt(1201);
    }

    static Vec3 улица(BoryaEntity who) {
        ServerLevel мир = (ServerLevel)who.level();
        Vec3 глаза = who.getEyePosition();
        BlockPos ноги = who.blockPosition();
        if (!Shelter.подКрышей(мир, ноги)) {
            return глаза.add(Vec3.directionFromRotation(-45.0F, who.getYHeadRot()).scale(6.0));
        }

        List<BlockPos> открытые = new ArrayList<>();

        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                if (dx != 0 || dz != 0) {
                    int x = ноги.getX() + dx;
                    int z = ноги.getZ() + dz;
                    if (мир.getHeight(Types.MOTION_BLOCKING, x, z) <= ноги.getY() + 1) {
                        открытые.add(new BlockPos(x, ноги.getY(), z));
                    }
                }
            }
        }

        открытые.sort(Comparator.comparingDouble(кx -> кx.distSqr(ноги)));

        for (BlockPos к : открытые) {
            Vec3 цель = new Vec3(к.getX() + 0.5, глаза.y, к.getZ() + 0.5);
            HitResult удар = мир.clip(new ClipContext(глаза, цель, Block.VISUAL, Fluid.NONE, who));
            if (удар.getType() == Type.MISS) {
                return цель.add(цель.subtract(глаза).normalize().scale(2.0));
            }
        }

        return null;
    }

    private void сбросить(BoryaEntity who, long сейчас) {
        who.said().забыть();
        this.последняя = -1L;
        this.началоГотово = false;
        this.началоЖдётС = -1L;
        this.высохСказано = false;
        this.негдеСказано = false;
        this.снегЖдёт = this.снегБыл >= 0L;
        this.пережидатьС = сейчас + 100L;
        this.негдеС = сейчас + 100L;
        McFriend.LOGGER.info("Боря: молчание сброшено — из окна");
    }

    private void лицоПоКуску(BoryaEntity who) {
        if (this.говорит != null) {
            if (who.bubble().чья() != this) {
                this.говорит = null;
            } else {
                int сейчас = who.bubble().кусок();
                if (сейчас >= 0 && сейчас != this.кусок) {
                    this.кусок = сейчас;
                    if (сейчас < this.говорит.куски().size() && this.говорит.куски().get(сейчас).моргнуть()) {
                        who.eyes().моргнутьСейчас();
                    }

                    int лицо = this.говорит.взглядКуска(сейчас);
                    if (лицо != this.взгляд) {
                        this.взгляд = лицо;
                        if (лицо != 0) {
                            float секунд = this.говорит.держать(сейчас);
                            if (who.eyes().выходкаСейчас() == лицо) {
                                who.eyes().продлить(лицо, секунд);
                            } else {
                                who.eyes().выходка(лицо, секунд);
                            }
                        }
                    }
                }
            }
        }
    }

    public List<ResourceLocation> история() {
        return this.история;
    }

    public Vec3 улицаСейчас() {
        RainTalk.Сценка с = this.сценка;
        if (с == null) {
            return null;
        } else {
            return с.шаг != RainTalk.Шаг.УЛИЦА && с.ты != null ? null : с.точка;
        }
    }

    public Lines.Фраза последняяФраза() {
        return this.последняяФраза;
    }

    public Vec3 смотрелНаТочку() {
        return this.смотрелНаТочку;
    }

    public Player смотрелНаТебя() {
        return this.смотрелНаТебя;
    }

    static {
        Diary.класс("сказал про погоду", Diary.Класс.ВПЕЧАТЛЕНИЯ);
    }

    private static final class Сценка {
        final ResourceLocation вид;
        final Lines.Фраза ф;
        final String почему;
        RainTalk.Шаг шаг;
        long с;
        Vec3 точка;
        Player ты;

        Сценка(ResourceLocation вид, Lines.Фраза ф, String почему) {
            this.вид = вид;
            this.ф = ф;
            this.почему = почему;
        }

        boolean естьКуда() {
            return this.точка != null || this.ты != null;
        }
    }

    private enum Шаг {
        УЛИЦА,
        ПОВОРОТ,
        ГОВОРИТ;
    }
}
