package net.donila.friend.task;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class Блоки implements Task {
    static final int RANK = 1;
    static final int СМОТРЕТЬ_КАЖДЫЕ = 20;
    static final int ИДТИ_ДОЛЬШЕ = 400;
    static final int ДОЙТИ_ДОЛЬШЕ = 1200;
    static final int МЕСТ = 3;
    static final double РУКА = 4.5;
    static final double ТЫ_УШЁЛ = 8.0;
    static final double ТЫ_ПРОПАЛ = 24.0;
    static final int У_СУНДУКА = 10;
    private Блоки.Шаг шаг;
    private Блоки.Шаг решено;
    private long смотрелВ = -20L;
    private boolean кончил;
    private Player ты;
    private ЗапасБлоков.Яма яма;
    private BlockPos цель;
    private BlockPos стать;
    private int мест;
    private final Set<BlockPos> неСтать = new HashSet<>();
    private int trip = -1;
    private BlockPos послан;
    private long идтиДо;
    private long шагС;
    private boolean пришёл;
    private BlockPos сундук;
    private BlockPos открыт;
    private boolean уСундука;
    private boolean переложил;
    private long паузаДо;
    private int выкопал;
    private long выкопалВ;
    static final int БЕЗ_ТОЛКУ = 600;
    private int дойти = 1200;
    private int неВышло;
    private double дальПослал = Double.MAX_VALUE;
    private long идтиНеРаньше;

    @Override
    public String name() {
        if (this.шаг == Блоки.Шаг.ВЗЯТЬ) {
            return "берёт блоки из сундука";
        } else {
            return this.шаг == Блоки.Шаг.ПОЛОЖИТЬ ? "кладёт лишние блоки в сундук" : "копает себе землю";
        }
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public String doing() {
        if (this.шаг == Блоки.Шаг.КОПАТЬ && !this.пришёл) {
            return "идёт на своё место";
        } else if (this.шаг == Блоки.Шаг.ВХОД && !this.пришёл) {
            return "идёт к месту у входа";
        } else {
            return this.цель == null ? "" : "копает " + this.цель.toShortString() + ", выкопал " + this.выкопал;
        }
    }

    static boolean копаетРядомСТобой(BoryaEntity who) {
        return who.tasks().current() instanceof Блоки б && б.шаг == Блоки.Шаг.РЯДОМ && б.ты != null;
    }

    static boolean копаетТут(BoryaEntity who) {
        return who.tasks().current() instanceof Блоки б && б.шаг == Блоки.Шаг.РЯДОМ && б.ты == null;
    }

    static boolean тыУшёл(BoryaEntity who) {
        return who.tasks().current() instanceof Блоки б && б.ты != null && !who.запасБлоков().отпущен() && who.distanceTo(б.ты) > 8.0;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!ЗапасБлоков.выключен() && !who.ordered() && !who.isSleeping() && !who.isInWater() && !who.вОбмороке() && who.level() instanceof ServerLevel мир) {
            Task сейчас = who.tasks().current();
            if (сейчас != null && !(сейчас instanceof NothingToDo) && !(сейчас instanceof HomeIdle) && !(сейчас instanceof УВхода)) {
                return false;
            } else {
                ЗапасБлоков запас = who.запасБлоков();
                if (сейчас instanceof УВхода) {
                    this.решено = запас.можноУВхода() ? Блоки.Шаг.ВХОД : null;
                    this.ты = null;
                    return this.решено != null;
                } else if (запас.можноРядом()) {
                    this.решено = Блоки.Шаг.РЯДОМ;
                    this.ты = запас.тыБлизко();
                    return this.ты != null;
                } else if (запас.можноТут()) {
                    this.решено = Блоки.Шаг.РЯДОМ;
                    this.ты = null;
                    return true;
                } else {
                    long t = мир.getGameTime();
                    if (t - this.смотрелВ >= 20L) {
                        this.смотрелВ = t;
                        this.решено = this.чтоДома(who, мир, запас);
                        this.ты = null;
                        return this.решено != null;
                    } else {
                        return this.решено != null && this.решено != Блоки.Шаг.РЯДОМ;
                    }
                }
            }
        } else {
            return false;
        }
    }

    private Блоки.Шаг чтоДома(BoryaEntity who, ServerLevel мир, ЗапасБлоков запас) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом != null && запас.уСвоегоДома(who) && who.bag() instanceof МешокБори мешок) {
            int var8 = ЗапасБлоков.всего(who);
            if (мешок.блоковВМешке() >= 64 && сундукДома(who, мир, дом, true) != null) {
                return Блоки.Шаг.ПОЛОЖИТЬ;
            } else if (var8 < 128 && мешок.canAddItem(new ItemStack(Items.DIRT)) && сундукДома(who, мир, дом, false) != null) {
                return Блоки.Шаг.ВЗЯТЬ;
            } else if (запас.нужда() && ЗапасБлоков.днём(мир) && !Sleep.тыЛёг(мир, who) && !(who.meters().value("энергия") < 5.0)) {
                ЗапасБлоков.Яма место = запас.место(who, мир, дом);
                return место != null && (!мир.isRaining() || !мир.isRainingAt(место.центр.above(2))) ? Блоки.Шаг.КОПАТЬ : null;
            } else {
                return null;
            }
        } else {
            return null;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.шаг = this.решено == null ? Блоки.Шаг.КОПАТЬ : this.решено;
        this.решено = null;
        this.смотрелВ = -20L;
        this.кончил = false;
        this.новая();
        this.trip = -1;
        this.послан = null;
        this.пришёл = false;
        this.сундук = null;
        this.открыт = null;
        this.уСундука = false;
        this.переложил = false;
        this.выкопал = 0;
        this.выкопалВ = who.level().getGameTime();
        this.яма = null;
        this.неВышло = 0;
        this.идтиНеРаньше = 0L;
        this.дойти = 1200;
        this.дальПослал = Double.MAX_VALUE;
        if (who.level() instanceof ServerLevel мир) {
            who.строить(who.естьЧемСтроить());
            who.копатьЗаБлоками(true);
            this.шагС = мир.getGameTime();
            ЗапасБлоков var6 = who.запасБлоков();
            HomeMemory.Дом дом = who.дом().дом();
            switch (this.шаг) {
                case ВЗЯТЬ:
                case ПОЛОЖИТЬ:
                    this.сундук = дом == null ? null : сундукДома(who, мир, дом, this.шаг == Блоки.Шаг.ПОЛОЖИТЬ);
                    this.кончил = this.сундук == null;
                    McFriend.LOGGER
                        .info(
                            "Боря: блоки — {} {}",
                            this.шаг == Блоки.Шаг.ВЗЯТЬ ? "иду взять из сундука" : "несу лишнее в сундук",
                            this.сундук == null ? "—" : this.сундук.toShortString()
                        );
                    break;
                case КОПАТЬ:
                    this.яма = дом == null ? null : var6.место(who, мир, дом);
                    this.кончил = this.яма == null;
                    if (this.яма != null && !var6.сказалУход()) {
                        Player ты = мир.getNearestPlayer(who, 16.0);
                        if (ты != null && !ты.isSpectator() && who.hasLineOfSight(ты)) {
                            who.ответить(var6.переехало() ? Lines.БЛОКИ_ПЕРЕЕХАЛ : Lines.БЛОКИ_ИДУ, ты);
                        }

                        var6.сказалУход(true);
                    }

                    McFriend.LOGGER
                        .info(
                            "Боря: блоки — иду копать землю на своё место {}, блоков {}",
                            this.яма == null ? "—" : this.яма.центр.toShortString(),
                            ЗапасБлоков.всего(who)
                        );
                    break;
                case РЯДОМ:
                    BlockPos где = this.ты != null ? this.ты.blockPosition() : (var6.тутГде() != null ? var6.тутГде() : who.blockPosition());
                    this.яма = ЗапасБлоков.Яма.рядом(мир, где);
                    if (this.ты != null && var6.рядомСказать(мир.getGameTime())) {
                        who.ответить(Lines.БЛОКИ_РЯДОМ, this.ты);
                    }

                    McFriend.LOGGER
                        .info("Боря: блоки — копаю рядом {}, блоков {}", this.ты != null ? "с тобой" : "с собой: ты отпустил", ЗапасБлоков.всего(who));
                    break;
                case ВХОД:
                    this.яма = var6.ямаУВхода(мир, who);
                    this.кончил = this.яма == null;
                    McFriend.LOGGER
                        .info(
                            "Боря: блоки — иду копать у входа в шахту {}, блоков {}",
                            this.яма == null ? "—" : this.яма.центр.toShortString(),
                            ЗапасБлоков.всего(who)
                        );
            }

            BlockPos куда = this.сундук != null ? this.сундук : (this.яма != null ? this.яма.центр : null);
            if (куда != null) {
                this.дойти = Math.max(1200, (int)(Math.sqrt(who.distanceToSqr(Vec3.atCenterOf(куда))) * 10.0));
            }
        } else {
            this.кончил = true;
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир && !this.кончил) {
            long сейчас = мир.getGameTime();
            switch (this.шаг) {
                case ВЗЯТЬ:
                case ПОЛОЖИТЬ:
                    this.уСундука(who, мир, сейчас);
                    break;
                case КОПАТЬ:
                case ВХОД:
                    this.копатьНаМесте(who, мир, сейчас);
                    break;
                case РЯДОМ:
                    this.копать(who, мир, сейчас, who.дом().дом());
                    if (this.кончил && this.ты != null) {
                        who.запасБлоков().рядомПусто();
                    } else if (this.кончил) {
                        who.запасБлоков().тутПусто(who);
                    }
            }
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        if (!(!this.кончил && who.level() instanceof ServerLevel мир)) {
            return true;
        }

        if (this.шаг == Блоки.Шаг.ВЗЯТЬ || this.шаг == Блоки.Шаг.ПОЛОЖИТЬ) {
            return false;
        }

        if (ЗапасБлоков.всего(who) >= 128 || ЗапасБлоков.закат(мир) || Sleep.тыЛёг(мир, who) || who.meters().value("энергия") < 3.0) {
            return true;
        }

        if (this.шаг == Блоки.Шаг.КОПАТЬ) {
            return this.яма != null && мир.isRaining() && мир.isRainingAt(this.яма.центр.above(2));
        }

        if (this.шаг == Блоки.Шаг.ВХОД) {
            return !who.шахта().ждётУВхода(who) || this.яма != null && мир.isRaining() && мир.isRainingAt(this.яма.центр.above(2));
        }

        if (this.ты != null && who.запасБлоков().отпущен()) {
            if (who.запасБлоков().уСвоегоДома(who)) {
                return true;
            }

            this.ты = null;
            McFriend.LOGGER.info("Боря: блоки — ты отпустил, пока копал рядом с тобой: копаю тут же, молча");
        }

        return this.ты == null
            ? !who.запасБлоков().отпущен() || мир.isRaining() && мир.isRainingAt(who.blockPosition().above())
            : !this.ты.isAlive()
                || this.ты.isSpectator()
                || who.distanceTo(this.ты) > 24.0
                || мир.isRaining() && мир.isRainingAt(this.ты.blockPosition().above());
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        if (this.цель != null) {
            who.level().destroyBlockProgress(who.getId(), this.цель, -1);
        }

        if (this.открыт != null) {
            Box.close(who.level(), this.открыт);
            this.открыт = null;
        }

        if (this.шаг == Блоки.Шаг.РЯДОМ && this.ты != null && who.tasks().вытесняет() instanceof Follow) {
            who.ответить(Lines.БЛОКИ_УБЕЖАЛ, this.ты);
        }

        if (this.выкопал > 0) {
            McFriend.LOGGER.info("Боря: блоки — выкопал {}, блоков {}", this.выкопал, ЗапасБлоков.всего(who));
        }

        who.hurry(false);
        who.строить(false);
        who.копатьЗаБлоками(false);
        this.новая();
        this.trip = -1;
        this.ты = null;
        this.яма = null;
    }

    static BlockPos сундукДома(BoryaEntity who, ServerLevel мир, HomeMemory.Дом дом, boolean положить) {
        int cx = Mth.floor(дом.x());
        int cz = Mth.floor(дом.z());
        BlockPos лучший = null;
        double ближе = Double.MAX_VALUE;

        for (BlockPos p : BlockPos.betweenClosed(cx - 24, дом.низ() - 1, cz - 24, cx + 24, дом.верх() + 1, cz + 24)) {
            if (мир.isLoaded(p) && мир.getBlockState(p).getBlock() instanceof ChestBlock && !Box.trapped(мир, p) && BoryaBed.вДоме(дом, p)) {
                double d = who.distanceToSqr(Vec3.atCenterOf(p));
                if (!(d >= ближе)) {
                    Container ящик = Box.at(мир, p);
                    if (ящик != null && (положить ? местоЕсть(ящик) : Box.has(ящик, МешокБори::блок))) {
                        лучший = p.immutable();
                        ближе = d;
                    }
                }
            }
        }

        return лучший;
    }

    private static boolean местоЕсть(Container ящик) {
        for (int i = 0; i < ящик.getContainerSize(); i++) {
            ItemStack s = ящик.getItem(i);
            if (s.isEmpty() || МешокБори.блок(s) && s.getCount() < s.getMaxStackSize()) {
                return true;
            }
        }

        return false;
    }

    private void уСундука(BoryaEntity who, ServerLevel мир, long сейчас) {
        if (this.сундук == null || !(мир.getBlockState(this.сундук).getBlock() instanceof ChestBlock)) {
            this.кончил = true;
        } else if (this.уСундука) {
            Gaze.глазами(who, Vec3.atCenterOf(this.сундук));
            if (сейчас >= this.паузаДо) {
                if (!this.переложил) {
                    Container ящик = Box.at(мир, this.сундук);
                    if (ящик != null && who.bag() instanceof МешокБори мешок) {
                        int сколько = this.шаг == Блоки.Шаг.ВЗЯТЬ
                            ? взять(ящик, мешок, 128 - ЗапасБлоков.всего(who))
                            : положить(мешок, ящик, ЗапасБлоков.всего(who) - 128);
                        McFriend.LOGGER
                            .info(
                                "Боря: блоки — {} {} шт., блоков {}",
                                this.шаг == Блоки.Шаг.ВЗЯТЬ ? "взял из сундука" : "положил в сундук",
                                сколько,
                                ЗапасБлоков.всего(who)
                            );
                    }

                    who.swing(InteractionHand.MAIN_HAND);
                    this.переложил = true;
                    this.паузаДо = сейчас + 10L;
                } else {
                    Box.close(мир, this.сундук);
                    this.открыт = null;
                    this.кончил = true;
                }
            }
        } else if (this.подойти(who, this.сундук, 1.8)) {
            who.stop();
            this.trip = -1;
            Box.open(мир, this.сундук);
            this.открыт = this.сундук;
            Gaze.глазами(who, Vec3.atCenterOf(this.сундук));
            this.уСундука = true;
            this.паузаДо = сейчас + 10L;
        } else {
            if (сейчас - this.шагС > this.дойти || this.неВышло >= 3) {
                McFriend.LOGGER.info("Боря: блоки — до сундука {} не дошёл", this.сундук.toShortString());
                this.кончил = true;
            }
        }
    }

    private static int взять(Container ящик, МешокБори мешок, int надо) {
        int взял = 0;

        for (int i = 0; i < ящик.getContainerSize() && взял < надо; i++) {
            ItemStack s = ящик.getItem(i);
            if (МешокБори.блок(s)) {
                int n = Math.min(s.getCount(), надо - взял);
                ItemStack часть = s.copyWithCount(n);
                ItemStack ост = мешок.addItem(часть);
                int легло = n - ост.getCount();
                s.shrink(легло);
                взял += легло;
                if (s.isEmpty()) {
                    ящик.setItem(i, ItemStack.EMPTY);
                }

                if (легло < n) {
                    break;
                }
            }
        }

        ящик.setChanged();
        мешок.добратьБлоки();
        return взял;
    }

    private static int положить(МешокБори мешок, Container ящик, int лишнее) {
        int положил = 0;

        for (int i = 0; i < 27 && положил < лишнее; i++) {
            ItemStack s = мешок.getItem(i);
            if (МешокБори.блок(s)) {
                int n = Math.min(s.getCount(), лишнее - положил);
                ItemStack часть = s.copyWithCount(n);
                int легло = n - вЯщик(ящик, часть).getCount();
                s.shrink(легло);
                положил += легло;
                if (s.isEmpty()) {
                    мешок.setItem(i, ItemStack.EMPTY);
                }

                if (легло < n) {
                    break;
                }
            }
        }

        мешок.setChanged();
        ящик.setChanged();
        return положил;
    }

    private static ItemStack вЯщик(Container ящик, ItemStack s) {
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
                ящик.setItem(i, s.copy());
                s.setCount(0);
            }
        }

        return s;
    }

    private void копатьНаМесте(BoryaEntity who, ServerLevel мир, long сейчас) {
        if (this.яма == null) {
            this.кончил = true;
        } else {
            if (!this.пришёл) {
                double до = Math.hypot(who.getX() - (this.яма.центр.getX() + 0.5), who.getZ() - (this.яма.центр.getZ() + 0.5));
                if (до > this.яма.радиус + 3.0) {
                    if (!this.подойти(who, this.яма.центр.above(), this.яма.радиус + 2.0) && (сейчас - this.шагС > this.дойти || this.неВышло >= 3)) {
                        this.плохое(who);
                        this.кончил = true;
                    }

                    return;
                }

                if (this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                }

                this.trip = -1;
                this.пришёл = true;
                who.hurry(false);
                this.выкопалВ = сейчас;
            }

            this.копать(who, мир, сейчас, who.дом().дом());
        }
    }

    private void копать(BoryaEntity who, ServerLevel мир, long сейчас, HomeMemory.Дом дом) {
        if (this.яма == null) {
            this.кончил = true;
        } else {
            if (this.цель != null && !ЗапасБлоков.Яма.можноКопать(мир, this.цель, дом, this.ты)) {
                мир.destroyBlockProgress(who.getId(), this.цель, -1);
                this.новая();
            }

            if (this.цель == null) {
                if (!who.onGround()) {
                    return;
                }

                if (сейчас - this.выкопалВ > 600L) {
                    McFriend.LOGGER.info("Боря: блоки — {} с ни одного блока, тут не выходит", 30);
                    this.плохое(who);
                    this.кончил = true;
                    return;
                }

                this.цель = this.яма.следующая(мир, who, дом, this.ты);
                if (this.цель == null) {
                    McFriend.LOGGER.info("Боря: блоки — тут копать больше нечего, {}", this.яма.центр.toShortString());
                    this.кончил = true;
                    return;
                }
            }

            BlockPos б = this.цель;
            if (who.onGround() && достать(мир, who.position(), who.getEyePosition(), б)) {
                if (this.trip >= 0 && who.trip() == this.trip) {
                    who.stop();
                }

                this.trip = -1;
                who.копаетДелом();
                if (Burrow.выкопать(who, мир, б, this)) {
                    this.выкопал++;
                    this.выкопалВ = сейчас;
                    this.новая();
                }
            } else if (this.trip < 0 || who.trip() != this.trip || сейчас >= this.идтиДо) {
                if (this.стать != null) {
                    if (this.trip >= 0 && who.trip() == this.trip) {
                        who.stop();
                    }

                    this.неСтать.add(this.стать);
                    this.мест++;
                }

                this.trip = -1;
                this.стать = this.мест < 3 ? this.место(мир, who, б) : null;
                if (this.стать == null) {
                    this.яма.пропущено.add(б.asLong());
                    this.новая();
                } else {
                    who.строить(false);
                    who.вплавь(false);
                    who.hurry(false);
                    if (who.sendTo(this.стать)) {
                        this.trip = who.trip();
                    }

                    this.идтиДо = сейчас + 400L;
                }
            }
        }
    }

    private void плохое(BoryaEntity who) {
        if (this.шаг == Блоки.Шаг.КОПАТЬ) {
            who.запасБлоков().плохоеМесто();
        } else if (this.шаг == Блоки.Шаг.ВХОД) {
            who.запасБлоков().плохоеУВхода();
        }
    }

    private void новая() {
        this.цель = null;
        this.стать = null;
        this.мест = 0;
        this.неСтать.clear();
    }

    private boolean подойти(BoryaEntity who, BlockPos куда, double близко) {
        double dx = who.getX() - (куда.getX() + 0.5);
        double dz = who.getZ() - (куда.getZ() + 0.5);
        if (Math.hypot(dx, dz) <= близко && Math.abs(who.getY() - куда.getY()) < 2.5) {
            return true;
        }

        boolean идёт = this.trip >= 0 && who.trip() == this.trip;
        boolean ушла = this.послан == null || this.послан.distSqr(куда) > 9.0;
        long сейчас = who.level().getGameTime();
        if ((!идёт || ушла) && сейчас >= this.идтиНеРаньше) {
            double даль = Math.hypot(dx, dz);
            if (!идёт && !ушла && this.trip >= 0 && даль > this.дальПослал - 1.0) {
                this.неВышло++;
            }

            who.вплавь(true);
            who.строить(who.естьЧемСтроить());
            who.копатьЗаБлоками(true);
            who.hurry(даль > 16.0);
            if (who.sendTo(куда)) {
                this.trip = who.trip();
                this.послан = куда.immutable();
            } else {
                this.неВышло++;
            }

            this.дальПослал = даль;
            this.идтиНеРаньше = сейчас + 20L;
        }

        return false;
    }

    private BlockPos место(ServerLevel мир, BoryaEntity who, BlockPos б) {
        double рост = who.getBbHeight();
        double глаза = who.getEyeHeight();
        BlockPos лучшее = null;
        double ближе = Double.MAX_VALUE;

        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = -3; dy <= 2; dy++) {
                    BlockPos м = б.offset(dx, dy, dz);
                    if (!this.неСтать.contains(м) && мир.hasChunkAt(м) && !Terrain.wet(мир, м) && Terrain.standable(мир, м, рост)) {
                        Vec3 ноги = Vec3.atBottomCenterOf(м);
                        if (достать(мир, ноги, ноги.add(0.0, глаза, 0.0), б)) {
                            double д = who.position().distanceToSqr(ноги);
                            if (д < ближе) {
                                ближе = д;
                                лучшее = м;
                            }
                        }
                    }
                }
            }
        }

        return лучшее;
    }

    static boolean достать(ServerLevel мир, Vec3 ноги, Vec3 глаза, BlockPos б) {
        if (глаза.distanceTo(Vec3.atCenterOf(б)) > 4.5) {
            return false;
        } else {
            return BlockPos.containing(ноги.x, ноги.y - 0.01, ноги.z).equals(б) ? true : видно(мир, глаза, б);
        }
    }

    private static boolean видно(ServerLevel мир, Vec3 глаза, BlockPos б) {
        double[] к = new double[]{0.05, 0.5, 0.95};

        for (double x : к) {
            for (double y : к) {
                for (double z : к) {
                    if ((x == 0.5 ? 0 : 1) + (y == 0.5 ? 0 : 1) + (z == 0.5 ? 0 : 1) != 2) {
                        Vec3 точка = new Vec3(б.getX() + x, б.getY() + y, б.getZ() + z);
                        BlockHitResult луч = мир.clip(new ClipContext(глаза, точка, Block.COLLIDER, Fluid.NONE, CollisionContext.empty()));
                        if (луч.getType() == Type.MISS || луч.getBlockPos().equals(б)) {
                            return true;
                        }
                    }
                }
            }
        }

        return false;
    }

    private enum Шаг {
        ВЗЯТЬ,
        ПОЛОЖИТЬ,
        КОПАТЬ,
        РЯДОМ,
        ВХОД;
    }
}
