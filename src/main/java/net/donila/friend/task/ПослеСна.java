package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BedItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

public final class ПослеСна implements Task {
    static final int RANK = 12;
    static final double БЛИЖЕ = 3.0;
    static final int ПЕШКОМ = 300;
    static final long ЖИВЁТ = 2400L;
    static final double ЗА_СПИНОЙ = 6.0;
    private Player ты;
    private int с;
    private final Посылка посылка = new Посылка();
    private int trip = -1;
    private boolean кончил;
    private boolean вРуке;

    @Override
    public String name() {
        return "после сна в шахте";
    }

    @Override
    public String doing() {
        return "несёт тебе кровать";
    }

    @Override
    public int rank() {
        return 12;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) {
            return !this.кончил;
        }

        if (!who.isSleeping() && !who.вОбмороке() && who.level() instanceof ServerLevel мир) {
            Кирка к = who.кирка();
            boolean проснулся = к.проснулсяВ >= 0L && мир.getGameTime() - к.проснулсяВ <= 2400L;
            if (!проснулся && к.проснулсяВ >= 0L) {
                к.проснулсяВ = -1L;
            }

            return (к.несётКровать && естьКровать(who) || проснулся) && Кирка.ты(мир, who, 512.0) != null;
        } else {
            return false;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        this.с = who.tickCount;
        this.посылка.сброс();
        this.trip = -1;
        this.вРуке = false;
        if (!(who.level() instanceof ServerLevel мир)) {
            this.кончил = true;
        } else {
            Кирка var4 = who.кирка();
            this.ты = Кирка.ты(мир, who, 512.0);
            if (!var4.несётКровать) {
                var4.проснулсяВ = -1L;
                if (var4.тыБылТут || this.ты == null) {
                    if (this.ты != null) {
                        Remark.сказать(who, Lines.СОН_ТЫ_ТУТ, null);
                    }

                    McFriend.LOGGER.info("Боря: сон в шахте — проснулся, ты рядом: кровать оставил");
                    this.кончил = true;
                    return;
                }

                if (!this.снять(who, мир, var4.кроватьПослеСна)) {
                    McFriend.LOGGER.info("Боря: сон в шахте — проснулся, тебя нет, а кровати уже нет: иду к тебе");
                    this.кончил = true;
                    return;
                }

                var4.несётКровать = true;
            }

            this.показать(who);
            McFriend.LOGGER.info("Боря: сон в шахте — несу тебе кровать, ты в {} бл", String.format(Locale.ROOT, "%.0f", who.distanceTo(this.ты)));
            if (who.distanceTo(this.ты) > 60.0) {
                this.перенестись(who);
            }
        }
    }

    static boolean естьКровать(BoryaEntity who) {
        for (int i = 0; i < who.bag().getContainerSize(); i++) {
            if (who.bag().getItem(i).getItem() instanceof BedItem) {
                return true;
            }
        }

        return false;
    }

    static BlockPos изголовье(BlockPos где, BlockState s) {
        return s.getValue(BedBlock.PART) == BedPart.HEAD ? где.immutable() : где.relative(s.getValue(BedBlock.FACING)).immutable();
    }

    private boolean снять(BoryaEntity who, ServerLevel мир, BlockPos где) {
        if (где != null && мир.getBlockState(где).getBlock() instanceof BedBlock) {
            BlockState s = мир.getBlockState(где);
            BlockPos голова = изголовье(где, s);
            BlockState г = мир.getBlockState(голова);
            if (г.getBlock() instanceof BedBlock && !голова.equals(who.кровать().где())) {
                ItemStack кровать = new ItemStack(г.getBlock());
                if (who.bag() instanceof SimpleContainer мешок && мешок.canAddItem(кровать)) {
                    BlockPos ноги = голова.relative(г.getValue(BedBlock.FACING).getOpposite());
                    BlockState н = мир.getBlockState(ноги);
                    who.swing(InteractionHand.MAIN_HAND);
                    мир.destroyBlock(голова, false, who);
                    if (н.getBlock() instanceof BedBlock) {
                        мир.levelEvent(2001, ноги, Block.getId(н));
                        if (мир.getBlockState(ноги).getBlock() instanceof BedBlock) {
                            мир.removeBlock(ноги, false);
                        }
                    }

                    мешок.addItem(кровать);
                    McFriend.LOGGER.info("Боря: сон в шахте — снял кровать {}, несу тебе", голова.toShortString());
                    return true;
                } else {
                    return false;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private void показать(BoryaEntity who) {
        for (int i = 0; i < who.bag().getContainerSize(); i++) {
            ItemStack s = who.bag().getItem(i);
            if (s.getItem() instanceof BedItem) {
                who.setItemSlot(EquipmentSlot.OFFHAND, s.copyWithCount(1));
                who.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
                this.вРуке = true;
                return;
            }
        }
    }

    private void убрать(BoryaEntity who) {
        if (this.вРуке && who.getOffhandItem().getItem() instanceof BedItem) {
            who.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            who.setDropChance(EquipmentSlot.OFFHAND, 0.085F);
        }

        this.вРуке = false;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.кончил && this.ты != null) {
            if (!this.ты.isAlive()) {
                this.кончил = true;
            } else if (who.distanceTo(this.ты) <= 3.0) {
                who.stop();
                Gaze.at(who, this.ты.getEyePosition());
                Remark.сказать(who, Lines.СОН_ТЫ_НЕДАЛЕКО, null);
                this.кинуть(who);
            } else if (who.tickCount - this.с <= 300 && !(who.distanceTo(this.ты) > 60.0) || !this.перенестись(who)) {
                if (this.посылка.пора(who, this.ты.position(), 2.0)) {
                    BlockPos к = Spots.near(who.level(), Spots.of(who.level()), this.ты.blockPosition(), 1, 2, 2, 2, who.blockPosition(), who.getBbHeight());
                    this.посылка.кТебе(who, к != null ? к : this.ты.blockPosition(), this.ты.position(), 2.0);
                    this.trip = who.trip();
                }
            }
        }
    }

    private boolean перенестись(BoryaEntity who) {
        if (!Teleport.заСпину(who, this.ты, 6.0) && !Teleport.поближе(who, this.ты)) {
            return false;
        }

        Gaze.at(who, this.ты.getEyePosition());
        Remark.сказать(who, Lines.СОН_ОДИН_ДАЛЕКО, null);
        this.кинуть(who);
        McFriend.LOGGER.info("Боря: сон в шахте — проснулся один, ты далеко: перенёсся к тебе с кроватью");
        return true;
    }

    private void кинуть(BoryaEntity who) {
        this.убрать(who);

        for (int i = 0; i < who.bag().getContainerSize(); i++) {
            ItemStack s = who.bag().getItem(i);
            if (s.getItem() instanceof BedItem) {
                ItemStack одна = s.split(1);
                who.bag().setItem(i, s.isEmpty() ? ItemStack.EMPTY : s);
                ItemEntity лежит = Toss.подНоги(who, одна, this.ты.position());
                McFriend.LOGGER.info("Боря: сон в шахте — кинул тебе кровать {}", лежит == null ? "(не вышло)" : лежит.blockPosition().toShortString());
                break;
            }
        }

        who.кирка().несётКровать = false;
        this.кончил = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        this.убрать(who);
        Gaze.отпустить(who, this.ты != null ? this.ты.getEyePosition() : null);
        this.ты = null;
        this.trip = -1;
    }
}
