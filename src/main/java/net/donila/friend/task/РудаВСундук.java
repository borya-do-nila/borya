package net.donila.friend.task;

import java.util.LinkedHashMap;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.Vec3;

public final class РудаВСундук implements Task {
    static final int RANK = 1;
    static final int СМОТРЕТЬ_КАЖДЫЕ = 40;
    static final int НЕТ_СУНДУКА = 200;
    static final double ДАЛЬ = 64.0;
    static final int ДОЙТИ = 1200;
    static final int У_СУНДУКА = 10;
    static final int СУНДУКОВ = 4;
    private BlockPos решено;
    private long смотрелВ = -4611686018427387904L;
    private boolean кончил;
    private BlockPos сундук;
    private BlockPos открыт;
    private int шаг;
    private long паузаДо;
    private long с;
    private int trip = -1;
    private int послалВ = -1073741824;
    private int сундуков;
    private int положено;

    @Override
    public String name() {
        return "кладёт руду в сундук";
    }

    @Override
    public String doing() {
        return this.сундук == null ? "" : "сундук " + this.сундук.toShortString();
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) {
            return !this.кончил;
        }

        if (Кирка.умеет() && !who.ordered() && !who.isSleeping() && !who.isInWater() && !who.вОбмороке() && who.level() instanceof ServerLevel мир) {
            Task сейчас = who.tasks().current();
            if (сейчас != null && !(сейчас instanceof NothingToDo) && !(сейчас instanceof HomeIdle)) {
                return false;
            }

            long t = мир.getGameTime();
            if (t - this.смотрелВ < 40L) {
                return this.решено != null;
            }

            this.смотрелВ = t;
            this.решено = null;
            if (who.дом().дом() != null && who.запасБлоков().уСвоегоДома(who) && !нести(who).isEmpty()) {
                this.решено = сундук(who, мир);
                if (this.решено == null) {
                    this.смотрелВ = t + 200L;
                }

                return this.решено != null;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    static Map<Item, Integer> нести(BoryaEntity who) {
        Map<Item, Integer> есть = new LinkedHashMap<>();
        Container мешок = who.bag();

        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            if (ПодЗемлёй.рудное(s)) {
                есть.merge(s.getItem(), s.getCount(), Integer::sum);
            }
        }

        есть.replaceAll((что, n) -> n - who.подЗемлёй().твоей(что));
        есть.values().removeIf(n -> n <= 0);
        ЖелезныеВещи.оставитьСебе(who, есть);
        return есть;
    }

    static BlockPos сундук(BoryaEntity who, ServerLevel мир) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом != null && !(Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > 88.0)) {
            Map<Item, Integer> руда = нести(who);
            if (руда.isEmpty()) {
                return null;
            }

            int cx = Mth.floor(дом.x());
            int cz = Mth.floor(дом.z());
            BlockPos лучший = null;
            int лучшийРод = Integer.MAX_VALUE;
            double ближе = 4096.0;

            for (BlockPos p : BlockPos.betweenClosed(cx - 24, дом.низ() - 1, cz - 24, cx + 24, дом.верх() + 1, cz + 24)) {
                if (мир.isLoaded(p) && мир.getBlockState(p).getBlock() instanceof ChestBlock && !Box.trapped(мир, p) && BoryaBed.вДоме(дом, p)) {
                    double d = who.distanceToSqr(Vec3.atCenterOf(p));
                    if (!(d > 4096.0)) {
                        Container ящик = Box.at(мир, p);
                        if (ящик != null && местоЕсть(ящик, руда)) {
                            int род = род(ящик, руда);
                            if (род < лучшийРод || род == лучшийРод && d < ближе) {
                                лучший = p.immutable();
                                лучшийРод = род;
                                ближе = d;
                            }
                        }
                    }
                }
            }

            return лучший;
        } else {
            return null;
        }
    }

    static int род(Container ящик, Map<Item, Integer> руда) {
        int род = 2;

        for (int i = 0; i < ящик.getContainerSize(); i++) {
            ItemStack s = ящик.getItem(i);
            if (!s.isEmpty()) {
                if (руда.containsKey(s.getItem())) {
                    return 0;
                }

                if (ПодЗемлёй.рудное(s)) {
                    род = 1;
                }
            }
        }

        return род;
    }

    static boolean местоЕсть(Container ящик, Map<Item, Integer> руда) {
        for (int i = 0; i < ящик.getContainerSize(); i++) {
            ItemStack s = ящик.getItem(i);
            if (s.isEmpty() || руда.containsKey(s.getItem()) && s.getCount() < s.getMaxStackSize()) {
                return true;
            }
        }

        return false;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.решено == null;
        this.сундук = this.решено;
        this.решено = null;
        this.шаг = 0;
        this.с = who.level().getGameTime();
        this.trip = -1;
        this.послалВ = -1073741824;
        this.сундуков = 1;
        this.положено = 0;
        if (!this.кончил) {
            McFriend.LOGGER.info("Боря: дома — несу руду в сундук {}: {}", this.сундук.toShortString(), нести(who));
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.кончил && who.level() instanceof ServerLevel мир) {
            long var9 = мир.getGameTime();
            if (this.сундук == null || !(мир.getBlockState(this.сундук).getBlock() instanceof ChestBlock)) {
                this.дальше(who, мир);
            } else if (this.шаг == 0) {
                double dx = who.getX() - (this.сундук.getX() + 0.5);
                double dz = who.getZ() - (this.сундук.getZ() + 0.5);
                if (Math.hypot(dx, dz) <= 1.8 && Math.abs(who.getY() - this.сундук.getY()) < 2.5) {
                    this.стоп(who);
                    Box.open(мир, this.сундук);
                    this.открыт = this.сундук;
                    Gaze.глазами(who, Vec3.atCenterOf(this.сундук));
                    this.шаг = 1;
                    this.паузаДо = var9 + 10L;
                } else if (var9 - this.с > 1200L) {
                    McFriend.LOGGER.info("Боря: дома — до сундука {} с рудой не дошёл", this.сундук.toShortString());
                    this.кончил = true;
                } else {
                    if (who.tickCount - this.послалВ >= 20) {
                        this.послалВ = who.tickCount;
                        if (who.sendTo(this.сундук)) {
                            this.trip = who.trip();
                        }
                    }
                }
            } else {
                Gaze.глазами(who, Vec3.atCenterOf(this.сундук));
                if (var9 >= this.паузаДо) {
                    if (this.шаг == 1) {
                        Container ящик = Box.at(мир, this.сундук);
                        int n = ящик == null ? 0 : положить(who, ящик);
                        this.положено += n;
                        McFriend.LOGGER.info("Боря: дома — положил руду в сундук {}: {} шт.", this.сундук.toShortString(), n);
                        who.swing(InteractionHand.MAIN_HAND);
                        this.шаг = 2;
                        this.паузаДо = var9 + 10L;
                    } else {
                        this.закрыть(мир);
                        this.дальше(who, мир);
                    }
                }
            }
        }
    }

    private void дальше(BoryaEntity who, ServerLevel мир) {
        this.закрыть(мир);
        if (this.сундуков < 4 && !нести(who).isEmpty()) {
            BlockPos другой = сундук(who, мир);
            if (другой != null && !другой.equals(this.сундук)) {
                this.сундук = другой;
                this.сундуков++;
                this.шаг = 0;
                this.с = мир.getGameTime();
                this.послалВ = -1073741824;
            } else {
                this.кончил = true;
            }
        } else {
            this.кончил = true;
        }
    }

    static int положить(BoryaEntity who, Container ящик) {
        Map<Item, Integer> нести = нести(who);
        Container мешок = who.bag();
        int положил = 0;

        for (int i = 0; i < мешок.getContainerSize(); i++) {
            ItemStack s = мешок.getItem(i);
            Integer можно = s.isEmpty() ? null : нести.get(s.getItem());
            if (можно != null && можно > 0) {
                int сколько = Math.min(можно, s.getCount());
                ItemStack кладу = s.copyWithCount(сколько);
                ItemStack не = HopperBlockEntity.addItem(мешок, ящик, кладу, Direction.UP);
                int легло = сколько - не.getCount();
                if (легло > 0) {
                    s.shrink(легло);
                    мешок.setItem(i, s.isEmpty() ? ItemStack.EMPTY : s);
                    нести.put(кладу.getItem(), можно - легло);
                    who.кирка().отдал(кладу.getItem(), легло);
                    положил += легло;
                }
            }
        }

        ящик.setChanged();
        мешок.setChanged();
        return положил;
    }

    private void стоп(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        this.trip = -1;
    }

    private void закрыть(ServerLevel мир) {
        if (this.открыт != null) {
            Box.close(мир, this.открыт);
            this.открыт = null;
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }

    @Override
    public void end(BoryaEntity who) {
        this.стоп(who);
        if (who.level() instanceof ServerLevel мир) {
            this.закрыть(мир);
        }

        this.сундук = null;
        this.смотрелВ = who.level().getGameTime();
    }
}
