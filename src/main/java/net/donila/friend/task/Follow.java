package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Появление;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Terrain;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.wood.Request;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

final class Follow implements Task {
    static final int RANK = 10;
    static final int INNER = 2;
    static final int OUTER = 4;
    static final double CLOSE = 4.5;
    static final double REAIM = 3.0;
    static final int CHECK = 10;
    static final int GIVE_UP = 1200;
    static final double МИНУТА_БЛИЖЕ = 30.0;
    static final int REST = 40;
    static final int НЕ_ДОШЁЛ = 3;
    static final int REST_ДОЛГО = 200;
    static final int DOWN = 4;
    static final int UP = 3;
    static final int ПОГЛЯДЕТЬ_ОТ = 100;
    static final int ПОГЛЯДЕТЬ_ДО = 240;
    static final int ГЛЯДИТ_ОТ = 30;
    static final int ГЛЯДИТ_ДО = 60;
    static final int ЗАМЕТИЛ = 40;
    static final double БЕГОМ_ДАЛЬШЕ = 6.0;
    static final int ДОСМОТРЕТЬ = 20;
    static final double ОТСТАЛ_ДАЛЬ = 20.0;
    static final int ОТСТАЛ_ТИКОВ = 60;
    static final long ОТСТАЛ_ПОМНИТ = 6000L;
    static final double ТЫ_ИДЁШЬ = 0.5;
    static final int ТЫ_ШЁЛ_НЕДАВНО = 20;
    static final int ГЛЯНУЛ = 20;
    static final int НЕ_ДОЙТИ_ТИКОВ = 300;
    static final double НЕ_ДОЙТИ_СДВИГ = 3.0;
    static final int НЕ_ДОЙТИ_СМОТРЕТЬ = 20;
    private long неДойтиС = -1L;
    private Vec3 неДойтиГде;
    private boolean неДойтиНаверняка;
    private boolean уТвоихНог;
    private Player player;
    private boolean догнать;
    private BlockPos aim;
    private Vec3 aimedFrom;
    private int trip = -1;
    private int walked;
    private double минутаДаль = -1.0;
    private int rest;
    private int неДошёл;
    private int nextCheck;
    private final Survey осмотр = new Survey();
    private int поглядеть;
    private int глядитДо;
    private boolean наВзглядСказал;
    private boolean walking;
    private long отсталС = -1L;
    private Vec3 тыБыл;
    private int тыШёлТик = -1000;
    private Vec3 глянулКуда;
    private int глянулДо;
    static final double ПОВОДОК_ПЕРВЫЕ_ДНИ = 16.0;
    static final double ПОВОДОК_ТРЕНИРОВКА = 8.0;
    static final long ОТПУСТИТЬ_ТИКОВ = 600L;
    static final double ОТПУСТИТЬ_ДАЛЬ = 32.0;
    static final int ОТПУСТИТЬ_ВНИЗ = 5;
    private boolean просит;
    private int просилТик = -1000;
    static final double ТОННЕЛЬ_ДАЛЬ = 16.0;
    static final double ИДЁШЬ_НА_НЕГО = 2.0;
    static final int ВПЕРЁД = 3;
    static final int ТОННЕЛЬ_КОЛЬЦО = 3;
    static final double ТОННЕЛЬ_БЛИЖЕ = 3.5;
    static final int ИДЁШЬ_НА_НЕГО_ШАГОВ = 2;
    static final int ВБОК_ДАЛЬ = 4;
    static final int СБОКУ_ДОЛЬШЕ = 60;
    private BlockPos сбоку;
    private int сбокуДо;
    private Vec3 тыБылВТоннеле;
    private int тыБылТик;
    private int назадДо;
    private int назадВ;
    private final LongArrayList тыЛомал = new LongArrayList();
    static final int КОПАЕШЬ_ЛОМОК = 3;
    static final int КОПАЕШЬ_ЗА = 200;
    static final double ШИРОКО_БЛИЖЕ = 7.0;
    static final int ШИРОКО_ОТ = 4;
    static final int ШИРОКО_ДО = 6;
    private boolean подЗемлёй;
    private int впередиДо;
    private boolean тыНаВоде;
    private boolean видит = true;
    private int видитПроверял = -1000;
    static final int ВИДИТ_РАЗ_В = 10;
    private long неРядомС = -1L;
    private BlockPos столбБыл;
    private int nextLook;

    static boolean наХоду(BoryaEntity who) {
        return who.tasks().current() instanceof Follow дело && !дело.догнать && (дело.walking && дело.mine(who) || who.tickCount - дело.тыШёлТик <= 20);
    }

    static boolean стоитСТобой(BoryaEntity who) {
        return who.tasks().current() instanceof Follow дело && !дело.догнать && !наХоду(who);
    }

    static boolean самСтоит(BoryaEntity who) {
        return who.tasks().current() instanceof Follow дело && !дело.догнать && (!дело.walking || !дело.mine(who));
    }

    @Override
    public String name() {
        return "ходить за мной";
    }

    @Override
    public int rank() {
        return 10;
    }

    boolean стоитРядом(BoryaEntity who) {
        if (this.ведётВТоннеле(who)) {
            return false;
        } else {
            return !this.walking && !this.догнать ? true : !this.догнать && this.player != null && who.distanceTo(this.player) <= 4.5;
        }
    }

    @Override
    public String doing() {
        if (this.rest > 0) {
            return "пережидает";
        } else if (this.догнать) {
            return "догоняет тебя";
        } else {
            return this.walking ? "идёт за тобой" : "рядом";
        }
    }

    private boolean заТобой(BoryaEntity who) {
        if (who.switched("ходить за мной")) {
            return true;
        }

        if (who.вПутиДомой()) {
            return false;
        }

        if (this.вТоннеле(who) && !дроваПоПросьбе(who) && !(who.tasks().current() instanceof КопаетКамень)) {
            return true;
        }

        if (who.tickCount - this.просилТик >= 20) {
            this.просилТик = who.tickCount;
            this.просит = Tiredness.отдыхает(who) && !Sleep.естьГдеЛечь(who);
        }

        return this.просит;
    }

    private static boolean дроваПоПросьбе(BoryaEntity who) {
        Request р = who.дрова();
        return р != null && (р.идёт() || Wood.отдастСейчас(who));
    }

    private boolean вТоннеле(BoryaEntity who) {
        return this.player != null && who.тесно() && who.distanceTo(this.player) <= 16.0;
    }

    public boolean ведётВТоннеле(BoryaEntity who) {
        return who.tickCount < this.впередиДо && this.walking;
    }

    private boolean вперёдВТоннеле(BoryaEntity who) {
        if (!this.вТоннеле(who)) {
            this.тыБылВТоннеле = null;
            this.впередиДо = 0;
            this.сбоку = null;
            return false;
        }

        boolean ведёт = who.tickCount < this.впередиДо && this.walking && this.mine(who);
        Vec3 ты = this.player.position();
        if (this.тыБылВТоннеле != null && who.tickCount - this.тыБылТик < 5) {
            return ведёт;
        }

        Vec3 был = this.тыБылВТоннеле;
        this.тыБылВТоннеле = ты;
        this.тыБылТик = who.tickCount;
        if (был != null && (!this.walking || ведёт)) {
            if (!ведёт || this.сбоку == null) {
                Vec3 кНему = who.position().subtract(ты).multiply(1.0, 0.0, 1.0);
                Vec3 шаг = ты.subtract(был).multiply(1.0, 0.0, 1.0);
                boolean идёшь = шаг.length() >= 0.2;
                boolean отНего = идёшь && кНему.length() > 0.001 && шаг.normalize().dot(кНему.normalize()) < -0.3;
                if (!ведёт || идёшь && !отНего) {
                    if (!идёшь || шаг.dot(кНему) <= 0.0 || кНему.length() > 4.5) {
                        return ведёт;
                    }

                    if (ведёт && this.aim != null && who.position().distanceTo(Vec3.atBottomCenterOf(this.aim)) > 1.5) {
                        this.впередиДо = who.tickCount + 40;
                        return true;
                    }

                    double рост = who.getBbHeight();
                    BlockPos твоя = ПоТоннелю.клетка(who.level(), this.player.blockPosition(), рост);
                    BlockPos его = ПоТоннелю.клетка(who.level(), who.blockPosition(), рост);
                    ПоТоннелю дорога = твоя != null && его != null ? ПоТоннелю.от(who.level(), твоя, его, рост) : null;
                    int доНего = дорога == null ? -1 : дорога.шагов(его);
                    if (доНего >= 0 && доНего <= (ведёт ? 3 : 2)) {
                        List<BlockPos> путь = дорога.путьМимо(шаг);
                        int он = путь.indexOf(его);
                        if (он >= 0 && он < путь.size() - 1) {
                            BlockPos сбоку = дорога.сбоку(путь, он, 4);
                            BlockPos цель = сбоку != null ? сбоку : путь.get(Math.min(он + 3, путь.size() - 1));
                            if (сбоку != null) {
                                McFriend.LOGGER.info("Боря: в тоннеле ты идёшь на меня — отхожу в сторону, {}, пропущу тебя", сбоку.toShortString());
                            } else if (!ведёт) {
                                McFriend.LOGGER.info("Боря: в тоннеле ты идёшь на меня — иду к выходу первым, {}", цель.toShortString());
                            }

                            who.hurry(false);
                            who.sendTo(цель);
                            this.aim = цель;
                            this.aimedFrom = ты;
                            this.trip = who.trip();
                            this.walking = true;
                            this.walked = 0;
                            this.минутаДаль = this.player != null ? who.distanceTo(this.player) : -1.0;
                            this.nextCheck = who.tickCount + 10;
                            this.впередиДо = who.tickCount + 40;
                            this.сбоку = сбоку;
                            this.сбокуДо = who.tickCount + 60;
                            return true;
                        } else {
                            if (ведёт) {
                                who.stop();
                                this.walking = false;
                            }

                            this.впередиДо = 0;
                            return false;
                        }
                    } else {
                        return ведёт;
                    }
                } else {
                    McFriend.LOGGER.info("Боря: в тоннеле ты встал — встал и я");
                    who.stop();
                    this.walking = false;
                    this.впередиДо = 0;
                    return false;
                }
            } else if (who.position().distanceTo(Vec3.atBottomCenterOf(this.сбоку)) > 0.7 && who.tickCount < this.сбокуДо) {
                this.впередиДо = who.tickCount + 40;
                return true;
            } else {
                McFriend.LOGGER.info("Боря: в тоннеле встал сбоку, {} — пропускаю тебя", this.сбоку.toShortString());
                this.сбоку = null;
                who.stop();
                this.walking = false;
                this.впередиДо = 0;
                return false;
            }
        } else {
            return ведёт;
        }
    }

    private boolean глазаВТоннеле(BoryaEntity who) {
        if (this.вТоннеле(who) && !this.walking) {
            long мир = who.level().getGameTime();

            while (
                who.уши().взять(мир, з -> з.кто() == this.player && з.это(GameEvent.BLOCK_DESTROY) && з.где().distanceTo(who.getEyePosition()) <= 8.0) != null
            ) {
                this.тыЛомал.add(мир);
            }

            while (!this.тыЛомал.isEmpty() && мир - this.тыЛомал.getLong(0) > 200L) {
                this.тыЛомал.removeLong(0);
            }

            if (this.тыЛомал.size() >= 3) {
                who.присесть(true);
            } else if (this.тыЛомал.isEmpty()) {
                who.присесть(false);
            }

            int сейчас = who.tickCount;
            if (this.назадВ == 0) {
                this.назадВ = сейчас + this.между(who, 60, 120);
            }

            if (сейчас >= this.назадВ) {
                Vec3 отТебя = who.position().subtract(this.player.position()).multiply(1.0, 0.0, 1.0);
                if (отТебя.length() > 0.001) {
                    who.eyes().смотреть(who.getEyePosition().add(отТебя.normalize().scale(8.0)), false);
                    this.назадДо = сейчас + this.между(who, 25, 40);
                }

                this.назадВ = сейчас + this.между(who, 80, 140);
            }

            return сейчас < this.назадДо;
        } else {
            return false;
        }
    }

    @Override
    public boolean claims(BoryaEntity who) {
        this.look(who);
        if (this.player == null) {
            return false;
        }

        if (who.шахта().нельзяЗаТобой()) {
            return false;
        }

        if (who.вПутиДомой()) {
            return false;
        }

        if (!who.switched("ходить за мной") && Wood.отдастСейчас(who)) {
            return false;
        }

        if (who.свояШахта().вПоходе()) {
            return false;
        }

        if (this.заТобой(who)) {
            if (Блоки.копаетРядомСТобой(who) && !Блоки.тыУшёл(who)) {
                return false;
            } else if ((!КопаетКамень.копаетРядомСТобой(who) || КопаетКамень.тыУшёл(who))
                && !who.запасДерева().делатьРядом()
                && (!ДелаетВещи.делаетРядомСТобой(who) || ДелаетВещи.тыУшёл(who))) {
                return Hide.сТобойПрячется(who) ? false : !Sleep.пораСпать(who);
            } else {
                return false;
            }
        } else if (!Блоки.тыУшёл(who) && !КопаетКамень.тыУшёл(who)) {
            Task сейчас = who.tasks().current();
            double поводок = who.шахта().встретить(who)
                ? 4.5
                : (this.подЗемлёй ? 7.0 : (who.шахта().сам().тренировочнаяНочь(who) ? 8.0 : (Появление.первыеДни(who.level()) ? 16.0 : 32.0)));
            return (сейчас == null || сейчас instanceof NothingToDo)
                && !who.уДома()
                && who.distanceTo(this.player) > поводок
                && !who.погода().вУкрытии()
                && (!who.погода().вСухомУДождя() || !who.level().isRainingAt(this.player.blockPosition().above()))
                && !Sleep.пораСпать(who)
                && !who.запасБлоков().держитТут(who.level().getGameTime())
                && !who.роща().держит(who.level().getGameTime());
        } else {
            return !Sleep.пораСпать(who);
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.aim = null;
        this.aimedFrom = null;
        this.trip = -1;
        this.walked = 0;
        this.минутаДаль = -1.0;
        this.rest = 0;
        this.неДошёл = 0;
        this.nextCheck = 0;
        this.walking = false;
        this.неДойтиС = -1L;
        this.неДойтиНаверняка = false;
        this.неРядомС = -1L;
        this.уТвоихНог = false;
        this.догнать = !this.заТобой(who);
        this.поглядеть = 0;
        this.глядитДо = 0;
        this.отсталС = -1L;
        this.глянулКуда = null;
        if (this.догнать) {
            McFriend.LOGGER.info("Боря: догоняю тебя — ты в {} бл", String.format("%.0f", who.distanceTo(this.player)));
        } else {
            McFriend.LOGGER.info("Боря: иду за тобой");
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        if (this.player == null || who.шахта().нельзяЗаТобой()) {
            return true;
        } else if (this.заТобой(who)) {
            return Sleep.пораСпать(who)
                || who.запасБлоков().можноРядом()
                || who.запасДерева().камняРядом()
                || who.запасДерева().делатьРядом()
                || Hide.сТобойПрячется(who);
        } else {
            return this.плывётСТобой(who) && !Sleep.пораСпать(who)
                ? false
                : !this.догнать || who.distanceTo(this.player) <= (this.подЗемлёй && !this.вТоннеле(who) ? 7.0 : 4.5) || Sleep.пораСпать(who);
        }
    }

    private boolean плывётСТобой(BoryaEntity who) {
        return this.тыНаВоде && мокрый(who) && !Tiredness.устал(who);
    }

    private static boolean мокрый(BoryaEntity who) {
        return who.isInWater() || Terrain.wet(who.level(), who.blockPosition()) || Terrain.wet(who.level(), who.blockPosition().below());
    }

    private BlockPos водаНадТобой(BoryaEntity who) {
        BlockPos ноги = this.player.blockPosition();

        for (BlockPos вода : List.of(ноги, ноги.below())) {
            if (Terrain.wet(who.level(), вода)) {
                BlockPos верх = вода;

                while (Terrain.wet(who.level(), верх.above())) {
                    верх = верх.above();
                }

                return верх;
            }
        }

        return null;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.mine(who)) {
            who.stop();
        }

        who.hurry(false);
        who.догоняет(false);
        who.вплавь(false);
        who.строить(false);
        this.осмотр.сброс(who);
        Gaze.отпустить(who, this.player);
        Gaze.отпустить(who, this.глянулКуда);
        this.глянулКуда = null;
        this.aim = null;
        this.aimedFrom = null;
        this.trip = -1;
        this.walking = false;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.player != null && this.player.level() != who.level()) {
            McFriend.LOGGER.info("Боря: ты в другом мире — к тебе не иду");
            this.player = null;
            this.nextLook = who.tickCount;
        }

        this.look(who);
        if (this.player != null) {
            if (this.догнать && this.заТобой(who)) {
                this.догнать = false;
            }

            if (this.плывётСТобой(who)) {
                who.вплавьДо(who.level().getGameTime() + 40L);
            }

            if (!this.отстал(who)) {
                if (!this.отпустить(who)) {
                    if (this.догнать || !Wood.помочьПоКнопке(who)) {
                        if (!this.вперёдВТоннеле(who)) {
                            this.ноги(who);
                        }

                        this.заметить(who);
                        this.глаза(who);
                    }
                }
            }
        }
    }

    private void заметить(BoryaEntity who) {
        if (наХоду(who)) {
            Vec3 туда = Foe.заметилНаБегу(who, this);
            if (туда != null && !this.взглядДержат(who)) {
                this.глянулКуда = Gaze.вПределахЗрачков(who, туда);
                this.глянулДо = who.tickCount + 20;
                this.осмотр.сброс(who);
                who.eyes().глянуть(this.глянулКуда);
            }
        }
    }

    private boolean взглядДержат(BoryaEntity who) {
        return who.оДожде().держитВзгляд() || who.вода().мнётся() || !"НЕТ".equals(who.вода().наБерегу());
    }

    private boolean отпустить(BoryaEntity who) {
        if (!this.догнать && who.switched("ходить за мной")) {
            long сейчас = who.level().getGameTime();
            if (!who.шахта().заперта() && !who.заМнойДалеко()) {
                BlockPos где = who.заМнойМесто();
                if (где != null && !(Math.hypot(this.player.getX() - где.getX(), this.player.getZ() - где.getZ()) > 32.0)) {
                    if (OpenSkills.шахта()) {
                        if (this.player.getBlockY() > где.getY()) {
                            who.заМнойОтсюда(new BlockPos(где.getX(), this.player.getBlockY(), где.getZ()), who.заМнойС());
                            где = who.заМнойМесто();
                        }

                        if (где.getY() - this.player.getBlockY() >= 5) {
                            who.заМнойОтсюда(this.player.blockPosition(), сейчас);
                            return false;
                        }
                    }

                    if (сейчас - who.заМнойС() < 600L) {
                        return false;
                    }

                    who.flip("ходить за мной", false);
                    Remark.сказать(who, Lines.ЗА_МНОЙ_ХВАТИТ, this);
                    McFriend.LOGGER.info("Боря: ты остановился — «иди за мной» выключилась, живу рядом сам");
                    return true;
                } else {
                    who.заМнойОтсюда(this.player.blockPosition(), сейчас);
                    return false;
                }
            } else {
                who.заМнойОтсюда(this.player.blockPosition(), сейчас);
                return false;
            }
        } else {
            return false;
        }
    }

    private boolean отстал(BoryaEntity who) {
        if (!this.догнать
            && who.switched("ходить за мной")
            && Tiredness.шагом(who)
            && !(who.distanceTo(this.player) <= 20.0)
            && !who.шахта().заперта()
            && !who.заМнойДалеко()) {
            long сейчас = who.level().getGameTime();
            if (this.отсталС < 0L) {
                this.отсталС = сейчас;
                return false;
            }

            if (сейчас - this.отсталС < 60L) {
                return false;
            }

            this.отсталС = -1L;
            who.flip("ходить за мной", false);
            who.скажуКогдаПодойдёшь(Lines.ОТСТАЛ, this.player, 6000L);
            this.player.displayClientMessage(Component.translatable("mcfriend.follow.tired", who.getBlockX(), who.getBlockY(), who.getBlockZ()), false);
            McFriend.LOGGER
                .info("Боря: ты убежал — отстал, за тобой больше не иду (ты в {} бл)", String.format(Locale.ROOT, "%.0f", who.distanceTo(this.player)));
            return true;
        } else {
            this.отсталС = -1L;
            return false;
        }
    }

    private void ноги(BoryaEntity who) {
        double away = who.distanceTo(this.player);
        this.сверитьДорогу(who, away);
        if (this.rest > 0) {
            this.rest--;
        } else if (this.рядом(who, away)) {
            this.неДошёл = 0;
            this.arrived(who);
        } else if (this.walking && !this.mine(who) && this.aim != null && who.position().distanceTo(Vec3.atBottomCenterOf(this.aim)) > 1.5) {
            this.неДойтиОтсюда(who);
            this.pause(who);
            if (++this.неДошёл >= 3) {
                this.rest = 200;
            }
        } else if (this.walking && this.mine(who)) {
            this.onTheWay(who);
        } else {
            this.aimAt(who);
        }
    }

    private void глаза(BoryaEntity who) {
        if (!this.взглядДержат(who)) {
            if (this.глянулКуда != null) {
                if (who.tickCount < this.глянулДо) {
                    return;
                }

                Gaze.отпустить(who, this.глянулКуда);
                this.глянулКуда = null;
            }

            if (this.walking && this.mine(who)) {
                this.наТебя(who);
            } else {
                int сейчас = who.tickCount;
                Watched взгляд = who.watched();
                if (взгляд.смотрит() && взгляд.кто() == this.player && взгляд.копилка() >= 40) {
                    this.глядитДо = Math.max(this.глядитДо, сейчас + 20);
                    if (!this.наВзглядСказал && взгляд.копилка() >= 120) {
                        this.наВзглядСказал = true;
                        Remark.сказать(who, Lines.УСТАВИЛСЯ, this);
                    }
                } else if (взгляд.копилка() < 40) {
                    this.наВзглядСказал = false;
                }

                if (this.поглядеть == 0) {
                    this.поглядеть = сейчас + this.между(who, 100, 240);
                }

                if (сейчас >= this.поглядеть) {
                    this.глядитДо = Math.max(this.глядитДо, сейчас + this.между(who, 30, 60));
                    this.поглядеть = сейчас + this.между(who, 100, 240);
                }

                if (сейчас < this.глядитДо) {
                    this.наТебя(who);
                } else {
                    Gaze.отпустить(who, this.player);
                    if (!this.глазаВТоннеле(who)) {
                        this.осмотр.tick(who);
                    }
                }
            }
        }
    }

    private void наТебя(BoryaEntity who) {
        if (!this.видитТебя(who)) {
            Gaze.отпустить(who, this.player);
            if (!this.walking) {
                this.осмотр.tick(who);
            } else {
                this.осмотр.сброс(who);
            }
        } else {
            this.осмотр.сброс(who);
            Gaze.глазами(who, this.player);
        }
    }

    private boolean видитТебя(BoryaEntity who) {
        if (who.tickCount - this.видитПроверял >= 10 || who.tickCount < this.видитПроверял) {
            this.видитПроверял = who.tickCount;
            this.видит = this.player != null && Sights.видитТебя(who, this.player);
        }

        return this.видит;
    }

    private int между(BoryaEntity who, int least, int most) {
        return least + who.getRandom().nextInt(most - least + 1);
    }

    private void arrived(BoryaEntity who) {
        if (this.walking) {
            if (this.mine(who)) {
                who.stop();
            }

            who.hurry(false);
            who.догоняет(false);
            this.walking = false;
            this.aim = null;
            this.aimedFrom = null;
            this.trip = -1;
        }
    }

    private void onTheWay(BoryaEntity who) {
        if (++this.walked > 1200) {
            double даль = who.distanceTo(this.player);
            if (!(this.минутаДаль >= 0.0) || !(this.минутаДаль - даль >= 30.0)) {
                McFriend.LOGGER
                    .info(
                        "Боря: за тобой не поспеть, пережду (за минуту ближе на {} бл)",
                        this.минутаДаль >= 0.0 ? String.valueOf((int)(this.минутаДаль - даль)) : "?"
                    );
                this.pause(who);
                return;
            }

            McFriend.LOGGER.info("Боря: минуту иду за тобой, стал ближе на {} бл — иду дальше", (int)(this.минутаДаль - даль));
            this.walked = 0;
            this.минутаДаль = даль;
        }

        if (who.tickCount >= this.nextCheck) {
            this.nextCheck = who.tickCount + 10;
            if (this.aimedFrom != null && this.player.position().distanceToSqr(this.aimedFrom) > 9.0) {
                this.aimAt(who);
            }
        }
    }

    private BlockPos тыСтоишь(BoryaEntity who) {
        BlockPos ноги = this.player.blockPosition();
        return !this.player.onGround() && !летит(this.player) && !this.player.isInWater() && !this.player.onClimbable() && !this.player.isPassenger()
            ? Terrain.footing(who.level(), ноги, this.player.getBbHeight())
            : ноги;
    }

    private double тыВысота(BoryaEntity who) {
        BlockPos где = this.тыСтоишь(who);
        return где.equals(this.player.blockPosition()) ? this.player.getY() : Terrain.footHeight(who.level(), где);
    }

    private void aimAt(BoryaEntity who) {
        BlockPos тыСтоишь = this.тыСтоишь(who);
        Vec3 ты = this.player.position();
        BlockPos вода = Tiredness.устал(who) ? null : this.водаНадТобой(who);
        BlockPos spot = мокрый(who) ? вода : null;
        Predicate<BlockPos> вровень = Теснота.подЗемлёй(who.level(), who.blockPosition())
            ? this.вровень(who).and(место -> !Теснота.подСталактитом(who.level(), место)).and(место -> !Постройки.уСпавнера(who, место))
            : this.вровень(who);
        boolean столбом = false;
        if (spot == null && this.вТоннеле(who)) {
            spot = Spots.near(who.level(), Spots.of(who.level()), тыСтоишь, 2, 3, 4, 3, who.blockPosition(), who.getBbHeight(), вровень);
        }

        if (spot == null && this.подЗемлёй && !this.вТоннеле(who)) {
            spot = Spots.near(
                who.level(),
                Spots.of(who.level()),
                тыСтоишь,
                4,
                6,
                4,
                3,
                who.blockPosition(),
                who.getBbHeight(),
                место -> Vec3.atBottomCenterOf(место).distanceTo(ты) <= 7.0 && вровень.test(место)
            );
        }

        if (spot == null) {
            spot = Spots.near(
                who.level(),
                Spots.of(who.level()),
                тыСтоишь,
                2,
                4,
                4,
                3,
                who.blockPosition(),
                who.getBbHeight(),
                место -> Vec3.atBottomCenterOf(место).distanceTo(ты) <= 4.5 && вровень.test(место)
            );
        }

        if (spot == null) {
            spot = Spots.near(who.level(), Spots.of(who.level()), тыСтоишь, 2, 4, 4, 3, who.blockPosition(), who.getBbHeight(), вровень);
        }

        if (spot == null) {
            spot = Spots.near(who.level(), Spots.of(who.level()), тыСтоишь, 1, 4, 4, 3, who.blockPosition(), who.getBbHeight(), вровень);
        }

        if (spot == null && Постройки.уСпавнера(who, тыСтоишь)) {
            this.pause(who);
        } else {
            if (spot == null) {
                spot = вода;
            }

            if (spot == null) {
                this.неДойтиОтсюда(who);
                spot = this.столбКТебе(who);
                столбом = spot != null;
            }

            this.уТвоихНог = spot != null && spot.equals(who.blockPosition());
            if (spot != null && !this.уТвоихНог) {
                who.hurry(true);
                who.догоняет(who.distanceTo(this.player) > 6.0 || this.player.isSprinting());
                who.вплавь(true);
                who.строить(true);
                boolean наХоду = this.walking && this.mine(who) && who.перецелиться(spot, столбом);
                if (!наХоду) {
                    if (столбом) {
                        who.sendToExact(spot);
                    } else {
                        who.sendTo(spot);
                    }
                }

                this.aim = spot;
                this.aimedFrom = this.player.position();
                this.trip = who.trip();
                this.walking = true;
                this.walked = 0;
                this.минутаДаль = who.distanceTo(this.player);
                this.nextCheck = who.tickCount + 10;
            } else {
                this.pause(who);
            }
        }
    }

    private void сверитьДорогу(BoryaEntity who, double away) {
        if (!this.рядом(who, away) && !this.уТвоихНог) {
            if (who.tickCount % 20 == 0) {
                Дорога.Ответ дорога = Дорога.спросить(who, this.player);
                if (дорога == Дорога.Ответ.НЕТ) {
                    this.неДойтиОтсюда(who);
                    this.неДойтиНаверняка = true;
                } else if (дорога == Дорога.Ответ.ЕСТЬ && this.неДойтиНаверняка) {
                    this.неДойтиС = -1L;
                    this.неДойтиНаверняка = false;
                }
            }

            if (this.неДойтиС >= 0L && !this.неДойтиНаверняка && who.position().distanceTo(this.неДойтиГде) > 3.0) {
                this.неДойтиС = -1L;
            }

            long сейчас = who.level().getGameTime();
            if (!(away <= 8.0) && (Теснота.подЗемлёй(who.level(), who.blockPosition()) || Теснота.подЗемлёй(who.level(), this.player.blockPosition()))) {
                if (this.неРядомС < 0L) {
                    this.неРядомС = сейчас;
                } else if (сейчас - this.неРядомС >= 300L) {
                    if (this.неДойтиС < 0L || this.неДойтиС > this.неРядомС) {
                        this.неДойтиС = this.неРядомС;
                        this.неДойтиГде = who.position();
                        McFriend.LOGGER.info("Боря: под землёй дорога к тебе дольше {} с — как «дороги нет», телепорт", 15);
                    }

                    this.неДойтиНаверняка = true;
                }
            } else {
                this.неРядомС = -1L;
            }
        } else {
            this.неДойтиС = -1L;
            this.неДойтиНаверняка = false;
            this.неРядомС = -1L;
        }
    }

    private BlockPos столбКТебе(BoryaEntity who) {
        if (who.естьЧемСтроить() && !летит(this.player)) {
            BlockPos ты = this.тыСтоишь(who);
            BlockPos лучшее = null;
            double ближе = Double.MAX_VALUE;

            for (Direction сторона : Plane.HORIZONTAL) {
                BlockPos к = ты.relative(сторона);
                boolean пусто = true;

                for (int y = 0; y < Math.ceil(who.getBbHeight()) && пусто; y++) {
                    BlockPos клетка = к.above(y);
                    пусто = who.level().getBlockState(клетка).getCollisionShape(who.level(), клетка).isEmpty() && who.level().getFluidState(клетка).isEmpty();
                }

                double д = к.distSqr(who.blockPosition());
                if (пусто && д < ближе) {
                    ближе = д;
                    лучшее = к;
                }
            }

            if (лучшее != null && !лучшее.equals(this.столбБыл)) {
                McFriend.LOGGER.info("Боря: места у тебя нет — строю столб к тебе, в {}", лучшее.toShortString());
            }

            this.столбБыл = лучшее;
            return лучшее;
        } else {
            return null;
        }
    }

    private boolean рядом(BoryaEntity who, double away) {
        if (away > (this.вТоннеле(who) ? 3.5 : (this.подЗемлёй ? 7.0 : 4.5))) {
            return false;
        } else {
            return who.естьЧемСтроить() && !летит(this.player) ? who.onGround() && this.вровень(who).test(who.blockPosition()) : true;
        }
    }

    private Predicate<BlockPos> вровень(BoryaEntity who) {
        double ты = this.тыВысота(who);
        return who.естьЧемСтроить() && !летит(this.player) ? место -> место.getY() > ты - 1.0 : место -> true;
    }

    private static boolean летит(Player ты) {
        return ты.getAbilities().flying || ты.isFallFlying();
    }

    private void неДойтиОтсюда(BoryaEntity who) {
        if (this.неДойтиС < 0L) {
            this.неДойтиС = who.level().getGameTime();
            this.неДойтиГде = who.position();
            McFriend.LOGGER.info("Боря: дороги к тебе нет, через {} с телепорт", 15);
        }
    }

    boolean неДойти(BoryaEntity who) {
        return this.неДойтиС >= 0L && who.level().getGameTime() - this.неДойтиС >= 300L;
    }

    private void pause(BoryaEntity who) {
        if (this.mine(who)) {
            who.stop();
        }

        who.hurry(false);
        who.догоняет(false);
        this.walking = false;
        this.aim = null;
        this.aimedFrom = null;
        this.trip = -1;
        this.rest = 40;
    }

    private boolean mine(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }

    private void look(BoryaEntity who) {
        if (who.tickCount >= this.nextLook) {
            this.nextLook = who.tickCount + 10;
            this.player = who.level()
                .getNearestPlayer(who.getX(), who.getY(), who.getZ(), 64.0, entity -> EntitySelector.NO_SPECTATORS.test(entity) && entity.isAlive());
            if (this.player == null && !who.былРядом()) {
                this.player = who.level()
                    .getNearestPlayer(who.getX(), who.getY(), who.getZ(), -1.0, entity -> EntitySelector.NO_SPECTATORS.test(entity) && entity.isAlive());
            }

            this.тыНаВоде = this.player != null && this.водаНадТобой(who) != null;
            this.подЗемлёй = this.player != null && Теснота.подЗемлёй(who.level(), this.player.blockPosition());
            if (this.player != null) {
                Vec3 где = this.player.position();
                if (this.тыБыл != null && где.distanceTo(this.тыБыл) > 0.5) {
                    this.тыШёлТик = who.tickCount;
                }

                this.тыБыл = где;
            }
        }
    }
}
