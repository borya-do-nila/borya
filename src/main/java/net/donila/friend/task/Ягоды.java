package net.donila.friend.task;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.food.Food;
import net.donila.friend.meter.Meter;
import net.donila.friend.mind.Settings;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class Ягоды implements Task {
    static final int RANK = 11;
    static final int ЛОЗА_ДАЛЬ = 8;
    static final double ДОТЯНЕТСЯ = 2.6;
    static final int ДОЛЬШЕ = 800;
    static final int ПОТОМ_РАЗ_ИЗ = 3;
    static final int СТОЛБ_ДО = 6;
    static final long НЕ_ДОСТАТЬ_ТИКОВ = 1200L;
    private static final Map<BlockPos, Long> НЕ_ДОСТАТЬ = new HashMap<>();
    private Ягоды.Шаг шаг = Ягоды.Шаг.ИДЁТ;
    private BlockPos лоза;
    private Player ты;
    private int с;
    private final Посылка посылка = new Посылка();
    private int trip = -1;
    private boolean впервые;
    private boolean спросил;
    private boolean засвечусь;
    private boolean съел;
    private boolean кончил;
    private Pillar столб;
    private BlockPos низ;
    private int съедено;
    private boolean ест;
    private int наВерху;
    static final int НА_ВЕРХУ = 15;
    static final int ПОДНЯТЬ_ТИКОВ = 160;
    static final double ПОДНЯТЬ_ДАЛЬ = 6.0;
    static final String ХОЧУ = "ягоды";
    private long сбилВ = -1L;
    private long поднимаетС = -1L;
    private boolean ягодаВнизу;
    private ItemStack вМешке = ItemStack.EMPTY;
    private ItemStack костюм = ItemStack.EMPTY;
    private boolean вРуке;
    private int ждал;
    private int пауза;
    private int жевал;
    private int жевать;
    private static final Map<BoryaEntity, long[]> РЯДОМ = new WeakHashMap<>();
    private int искалВ = -1073741824;
    private boolean нашёл;

    @Override
    public String name() {
        return "рвёт ягоды";
    }

    @Override
    public String doing() {
        return switch (this.шаг) {
            case ИДЁТ -> "идёт к ягодам";
            case СТРОИТ -> "строит столб к ягодам";
            case РВЁТ -> this.съел ? "съел ягоду" : "рвёт";
            case ПОДБИРАЕТ -> "поднимает ягоду";
            case ЖУЁТ -> "жуёт ягоду";
            case РАЗБИРАЕТ -> "разбирает столб";
        };
    }

    @Override
    public int rank() {
        return 11;
    }

    static boolean впервые(BoryaEntity who) {
        return who.met().встреч(Lines.ШАХТА_ЯГОДЫ_ЧТО) == 0;
    }

    static boolean голоден(BoryaEntity who) {
        double сыт = Поесть.сытость(who);
        return сыт < 5.0 && Поесть.выбрать(who, сыт).isEmpty();
    }

    static boolean голодКЯгодам(BoryaEntity who, ServerLevel мир) {
        if (голоден(who) && Теснота.подЗемлёй(мир, who.blockPosition())) {
            long[] было = РЯДОМ.get(who);
            if (было != null && who.tickCount - было[0] < 10L && who.tickCount >= было[0]) {
                return было[1] != 0L;
            }

            boolean есть = лоза(мир, who) != null;
            РЯДОМ.put(who, new long[]{who.tickCount, есть ? 1L : 0L});
            return есть;
        } else {
            return false;
        }
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) {
            return !this.кончил;
        } else if (!(who.level() instanceof ServerLevel мир && Теснота.подЗемлёй(мир, who.blockPosition()) && ПодЗемлёй.свободен(who))) {
            return false;
        } else {
            if (Lines.ШАХТА_ПЫШНАЯ.equals(ПодЗемлёй.пещера(мир, who.blockPosition())) && who.met().встреч(Lines.ШАХТА_ПЫШНАЯ) == 0) {
                return false;
            }

            Player ты = ПодЗемлёй.ты(who);
            boolean попробовать = впервые(who) && ты != null && who.distanceTo(ты) <= 8.0;
            if (!попробовать && !голоден(who)) {
                return false;
            }

            if (who.tickCount - this.искалВ >= 10 || who.tickCount < this.искалВ) {
                this.искалВ = who.tickCount;
                this.нашёл = лоза(мир, who) != null;
            }

            return this.нашёл;
        }
    }

    static BlockPos лоза(ServerLevel мир, BoryaEntity who) {
        long сейчас = мир.getGameTime();
        НЕ_ДОСТАТЬ.values().removeIf(до -> до <= сейчас);
        BlockPos я = who.blockPosition();
        Vec3 глаза = who.getEyePosition();
        BlockPos лучшая = null;
        double ближе = Double.MAX_VALUE;

        for (BlockPos к : BlockPos.betweenClosed(я.offset(-8, -2, -8), я.offset(8, 9, 8))) {
            BlockState что = мир.getBlockState(к);
            if (что.getBlock() instanceof CaveVines && CaveVines.hasGlowBerries(что) && !НЕ_ДОСТАТЬ.containsKey(к)) {
                Vec3 ягода = Vec3.atCenterOf(к);
                double даль = ягода.distanceToSqr(глаза);
                if (!(даль >= ближе) && мир.clip(new ClipContext(глаза, ягода, Block.COLLIDER, Fluid.NONE, who)).getType() == Type.MISS) {
                    ближе = даль;
                    лучшая = к.immutable();
                }
            }
        }

        return лучшая;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.лоза = who.level() instanceof ServerLevel мир ? лоза(мир, who) : null;
        this.ты = ПодЗемлёй.ты(who);
        this.с = who.tickCount;
        this.впервые = впервые(who);
        this.ест = голоден(who);
        this.съедено = 0;
        this.кончил = this.лоза == null;
        this.кЛозе();
        if (this.кончил) {
            this.нашёл = false;
            this.искалВ = who.tickCount;
        }

        if (!this.кончил) {
            who.строить(true);
            who.копатьЗаБлоками(true);
            McFriend.LOGGER.info("Боря: под землёй {} — рву светящиеся ягоды, {}", this.впервые ? "впервые вижу" : "голоден", this.лоза.toShortString());
        }
    }

    private void кЛозе() {
        this.шаг = Ягоды.Шаг.ИДЁТ;
        this.посылка.сброс();
        this.trip = -1;
        this.спросил = false;
        this.засвечусь = false;
        this.съел = false;
        this.низ = null;
        this.наВерху = 0;
        this.сбилВ = -1L;
        this.поднимаетС = -1L;
        this.ягодаВнизу = false;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.кончил && who.level() instanceof ServerLevel мир) {
            if (who.tickCount - this.с > 800 && this.шаг != Ягоды.Шаг.РАЗБИРАЕТ) {
                this.ест = false;
                if (this.столб != null) {
                    this.шаг = Ягоды.Шаг.РАЗБИРАЕТ;
                } else {
                    this.кончил = true;
                }
            } else if (this.шаг == Ягоды.Шаг.РАЗБИРАЕТ) {
                if (this.столб == null || this.столб.разобрать(who, мир)) {
                    this.столб = null;
                    if (this.ягодаВнизу) {
                        this.ягодаВнизу = false;
                        this.шаг = Ягоды.Шаг.ПОДБИРАЕТ;
                        this.поднимаетС = мир.getGameTime();
                        return;
                    }

                    this.дальше(who, мир);
                }
            } else if (this.съел) {
                if (!who.bubble().моя(this)) {
                    this.слезтьИли(who, мир);
                }
            } else if (this.шаг == Ягоды.Шаг.ПОДБИРАЕТ) {
                this.подбирать(who, мир);
            } else if (this.шаг == Ягоды.Шаг.ЖУЁТ) {
                this.жевать(who, мир);
            } else if (this.впервые && this.ты != null && who.distanceTo(this.ты) > 8.0 && !who.bubble().моя(this)) {
                McFriend.LOGGER.info("Боря: ягоды впервые — ты в {} бл, бросаю, иду к тебе", String.format(Locale.ROOT, "%.0f", who.distanceTo(this.ты)));
                this.бросить(who, мир);
            } else {
                BlockState что = мир.getBlockState(this.лоза);
                if (что.getBlock() instanceof CaveVines && CaveVines.hasGlowBerries(что)) {
                    Vec3 ягода = Vec3.atCenterOf(this.лоза);
                    Gaze.глазами(who, ягода);
                    if (who.getEyePosition().distanceTo(ягода) <= 2.6 && (this.шаг != Ягоды.Шаг.СТРОИТ || who.onGround())) {
                        this.рвать(who, мир, что);
                    } else if (this.шаг == Ягоды.Шаг.СТРОИТ) {
                        if (this.столб.готов()) {
                            this.столб.держать(who);
                            if (++this.наВерху > 15) {
                                this.недостать(who, мир, "достроил столб, а не дотянуться");
                            }
                        } else if (!this.столб.строить(who, мир)) {
                            this.недостать(who, мир, "столб не строится");
                        }
                    } else if (this.посылка.пора(who, ягода, 1.5)) {
                        this.посылка.отметить(who);
                        BlockPos к = this.низ == null ? this.гдеВстать(мир, who) : null;
                        if (к != null && who.sendTo(к)) {
                            this.trip = who.trip();
                            this.посылка.послал(who, ягода);
                        } else {
                            if (this.низ == null) {
                                this.низ = this.подЛозой(мир, who);
                                if (this.низ == null) {
                                    this.недостать(who, мир, "под лозой встать негде");
                                    return;
                                }
                            }

                            if (who.blockPosition().equals(this.низ) && who.onGround()) {
                                int высота = Mth.ceil(this.лоза.getY() + 0.5 - 2.3000000000000003 - (this.низ.getY() + who.getEyeHeight()));
                                this.столб = высота > 6 ? null : Pillar.вверх(who, мир, Math.max(1, высота));
                                if (this.столб == null) {
                                    this.недостать(who, мир, высота > 6 ? "высоко, столб в " + высота : "столб не поставить");
                                } else {
                                    who.stop();
                                    this.шаг = Ягоды.Шаг.СТРОИТ;
                                    McFriend.LOGGER.info("Боря: ягоды высоко — строю столб в {} под лозой, {}", высота, this.низ.toShortString());
                                }
                            } else if (!who.sendTo(this.низ)) {
                                this.недостать(who, мир, "под лозу не дойти");
                            } else {
                                this.trip = who.trip();
                                this.посылка.послал(who, ягода);
                            }
                        }
                    }
                } else {
                    this.слезтьИли(who, мир);
                }
            }
        }
    }

    private void рвать(BoryaEntity who, ServerLevel мир, BlockState что) {
        if (this.шаг == Ягоды.Шаг.СТРОИТ && this.столб != null) {
            this.столб.держать(who);
        } else {
            who.stop();
        }

        if (!this.спросил) {
            this.спросил = true;
            if (впервые(who)) {
                this.засвечусь = who.getRandom().nextInt(6) == 0;
                Set<String> метки = this.засвечусь ? Set.of("засвечусь") : Set.of();
                if (Remark.сказать(who, Lines.ШАХТА_ЯГОДЫ_ЧТО, this, метки, метки)) {
                    return;
                }

                this.засвечусь = false;
            }
        }

        if (!who.bubble().моя(this)) {
            this.сбить(мир, who, что);
        }
    }

    private void слезтьИли(BoryaEntity who, ServerLevel мир) {
        if (this.столб != null) {
            this.шаг = Ягоды.Шаг.РАЗБИРАЕТ;
        } else {
            this.дальше(who, мир);
        }
    }

    private void дальше(BoryaEntity who, ServerLevel мир) {
        double сыт = Поесть.сытость(who);
        boolean ещё = this.ест && сыт < 7.0 && Поесть.выбрать(who, сыт).isEmpty() && who.tickCount - this.с < 800;
        BlockPos следующая = ещё ? лоза(мир, who) : null;
        if (следующая == null) {
            this.кончил = true;
        } else {
            this.лоза = следующая;
            this.впервые = false;
            this.кЛозе();
        }
    }

    private void бросить(BoryaEntity who, ServerLevel мир) {
        this.впервые = false;
        this.ест = false;
        if (this.столб != null) {
            this.шаг = Ягоды.Шаг.РАЗБИРАЕТ;
        } else {
            this.кончил = true;
        }
    }

    private void недостать(BoryaEntity who, ServerLevel мир, String почему) {
        НЕ_ДОСТАТЬ.put(this.лоза, мир.getGameTime() + 1200L);
        McFriend.LOGGER.info("Боря: до ягод в {} не достать — {}", this.лоза.toShortString(), почему);
        if (this.столб != null && !this.столб.блоки.isEmpty()) {
            this.шаг = Ягоды.Шаг.РАЗБИРАЕТ;
        } else {
            this.столб = null;
            this.дальше(who, мир);
        }
    }

    private BlockPos гдеВстать(ServerLevel мир, BoryaEntity who) {
        BlockPos лучшая = null;

        for (BlockPos к : BlockPos.betweenClosed(this.лоза.offset(-2, -4, -2), this.лоза.offset(2, 0, 2))) {
            if (Terrain.standable(мир, к, who.getBbHeight())
                && !(Vec3.atBottomCenterOf(к).add(0.0, who.getEyeHeight(), 0.0).distanceTo(Vec3.atCenterOf(this.лоза)) > 2.4)
                && (лучшая == null || к.distSqr(who.blockPosition()) < лучшая.distSqr(who.blockPosition()))) {
                лучшая = к.immutable();
            }
        }

        return лучшая;
    }

    private BlockPos подЛозой(ServerLevel мир, BoryaEntity who) {
        for (int dy = 1; dy <= 12; dy++) {
            BlockPos к = this.лоза.below(dy);
            if (Terrain.standable(мир, к, who.getBbHeight())) {
                return к.immutable();
            }

            if (!мир.getBlockState(к).getCollisionShape(мир, к).isEmpty()) {
                return null;
            }
        }

        return null;
    }

    private void сбить(ServerLevel мир, BoryaEntity who, BlockState что) {
        who.swing(InteractionHand.MAIN_HAND);
        CaveVines.use(who, что, мир, this.лоза);
        this.сбилВ = мир.getGameTime();
        this.поднимаетС = this.сбилВ;
        this.ягодаВнизу = false;
        this.шаг = Ягоды.Шаг.ПОДБИРАЕТ;
        Vec3 откуда = Vec3.atCenterOf(this.лоза);
        who.хочу("ягоды", лежит -> лежит.getItem().is(Items.GLOW_BERRIES) && лежит.position().distanceTo(откуда) <= 6.0, this.сбилВ + 800L);
        McFriend.LOGGER.info("Боря: сбил светящуюся ягоду с лозы {} — подниму и съем", this.лоза.toShortString());
    }

    private ItemEntity упавшая(ServerLevel мир, BoryaEntity who) {
        Vec3 откуда = Vec3.atCenterOf(this.лоза);
        ItemEntity лучшая = null;

        for (ItemEntity лежит : мир.getEntitiesOfClass(
            ItemEntity.class,
            new AABB(this.лоза).inflate(6.0),
            л -> л.isAlive() && л.getItem().is(Items.GLOW_BERRIES) && л.position().distanceTo(откуда) <= 6.0
        )) {
            if (лучшая == null || лежит.distanceToSqr(who) < лучшая.distanceToSqr(who)) {
                лучшая = лежит;
            }
        }

        return лучшая;
    }

    private void подбирать(BoryaEntity who, ServerLevel мир) {
        if (this.столб != null) {
            this.столб.держать(who);
        }

        BoryaEntity.Подобрал п = who.подобрал();
        if (п != null && п.что().is(Items.GLOW_BERRIES) && п.когда() >= this.сбилВ) {
            who.неХочу("ягоды");
            this.начатьЖевать(who, мир);
        } else {
            ItemEntity лежит = this.упавшая(мир, who);
            long ждёт = мир.getGameTime() - this.поднимаетС;
            if ((лежит != null || ждёт <= 20L) && ждёт <= 160L) {
                if (лежит != null) {
                    Gaze.глазами(who, лежит);
                    if (лежит.onGround()) {
                        if (this.столб != null) {
                            if (лежит.getY() < who.getY() - 0.6) {
                                McFriend.LOGGER.info("Боря: ягода упала мимо столба — слезаю за ней");
                                this.ягодаВнизу = true;
                                this.шаг = Ягоды.Шаг.РАЗБИРАЕТ;
                            }
                        } else {
                            if (who.distanceTo(лежит) > 1.2 && this.посылка.пора(who, лежит.position(), 1.5)) {
                                this.посылка.отметить(who);
                                if (who.sendTo(лежит.blockPosition())) {
                                    this.trip = who.trip();
                                    this.посылка.послал(who, лежит.position());
                                }
                            }
                        }
                    }
                }
            } else {
                who.неХочу("ягоды");
                McFriend.LOGGER.info("Боря: сбитую ягоду не поднял — {}", лежит == null ? "её нет" : "не достать, в " + лежит.blockPosition().toShortString());
                this.слезтьИли(who, мир);
            }
        }
    }

    private void начатьЖевать(BoryaEntity who, ServerLevel мир) {
        this.вМешке = ItemStack.EMPTY;
        Container мешок = who.bag();

        for (int i = 0; i < мешок.getContainerSize(); i++) {
            if (мешок.getItem(i).is(Items.GLOW_BERRIES)) {
                this.вМешке = мешок.getItem(i);
                break;
            }
        }

        if (this.вМешке.isEmpty()) {
            McFriend.LOGGER.info("Боря: поднятой ягоды в мешке нет — без неё");
            this.слезтьИли(who, мир);
        } else {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
                this.trip = -1;
            }

            this.шаг = Ягоды.Шаг.ЖУЁТ;
            this.вРуке = false;
            this.костюм = ItemStack.EMPTY;
            ItemStack держал = who.getMainHandItem();
            ItemStack неВлезло = держал.isEmpty() ? ItemStack.EMPTY : who.stow(держал);
            if (неВлезло.isEmpty()) {
                this.костюм = this.вМешке.copyWithCount(1);
                who.setItemInHand(InteractionHand.MAIN_HAND, this.костюм);
                who.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
                this.вРуке = true;
            } else {
                who.setItemInHand(InteractionHand.MAIN_HAND, неВлезло);
            }

            this.пауза = Settings.get().eatPause();
            this.ждал = 0;
            this.жевал = 0;
            this.жевать = Math.max(1, Food.chewTicks(this.вМешке) - 1);
            McFriend.LOGGER.info("Боря: поднял светящуюся ягоду — жую");
        }
    }

    private void жевать(BoryaEntity who, ServerLevel мир) {
        if (this.столб != null) {
            this.столб.держать(who);
        }

        if (this.ждал < this.пауза) {
            this.ждал++;
            if (this.ждал == this.пауза && this.вРуке) {
                who.startUsingItem(InteractionHand.MAIN_HAND);
            }
        } else if (++this.жевал >= this.жевать) {
            if (this.вРуке && !who.isUsingItem()) {
                this.снятьКостюм(who);
                this.съел = true;
                this.шаг = Ягоды.Шаг.РВЁТ;
            } else {
                if (this.вРуке) {
                    who.stopUsingItem();
                }

                double даёт = Food.eat(who.bag(), this.вМешке);
                Meter сытость = who.meters().get("сытость");
                if (сытость != null) {
                    сытость.add(даёт);
                }

                who.усталость().поел(who);
                мир.playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.PLAYER_BURP, SoundSource.NEUTRAL, 0.4F, 1.0F);
                this.снятьКостюм(who);
                this.съел = true;
                this.съедено++;
                this.шаг = Ягоды.Шаг.РВЁТ;
                McFriend.LOGGER
                    .info(
                        "Боря: съел светящуюся ягоду — сытости прибыло {}, стало {}",
                        String.format(Locale.ROOT, "%.1f", даёт),
                        String.format(Locale.ROOT, "%.1f", Поесть.сытость(who))
                    );
                boolean послеВопроса = who.met().встреч(Lines.ШАХТА_ЯГОДЫ_СЪЕЛ) == 0 || this.засвечусь;
                if (послеВопроса || who.getRandom().nextInt(3) == 0) {
                    Set<String> метки = this.засвечусь ? Set.of("засвечусь") : Set.of();
                    Remark.сказать(who, Lines.ШАХТА_ЯГОДЫ_СЪЕЛ, this, метки, метки);
                }
            }
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || who.tickCount - this.с > 800 && this.столб == null;
    }

    private void снятьКостюм(BoryaEntity who) {
        this.вМешке = ItemStack.EMPTY;
        if (this.вРуке) {
            this.вРуке = false;
            if (who.isUsingItem()) {
                who.stopUsingItem();
            }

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

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        who.неХочу("ягоды");
        this.снятьКостюм(who);
        who.строить(false);
        who.копатьЗаБлоками(false);
        if (this.лоза != null) {
            Gaze.отпустить(who, Vec3.atCenterOf(this.лоза));
        }

        this.лоза = null;
        this.ты = null;
        this.trip = -1;
        this.столб = null;
        this.низ = null;
    }

    private enum Шаг {
        ИДЁТ,
        СТРОИТ,
        РВЁТ,
        ПОДБИРАЕТ,
        ЖУЁТ,
        РАЗБИРАЕТ;
    }
}
