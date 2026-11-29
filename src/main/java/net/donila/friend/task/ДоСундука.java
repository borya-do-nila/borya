package net.donila.friend.task;

import java.util.function.Consumer;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.phys.Vec3;

final class ДоСундука {
    static final int ДОЙТИ = 1200;
    static final int ПАУЗА = 10;
    private BlockPos сундук;
    private int шаг;
    private int пауза;
    private int начал;
    private final Посылка посылка = new Посылка();

    void начать(BoryaEntity who, BlockPos сундук) {
        this.сундук = сундук;
        this.шаг = 0;
        this.пауза = 0;
        this.начал = who.tickCount;
        this.посылка.сброс();
    }

    BlockPos сундук() {
        return this.сундук;
    }

    ДоСундука.Итог тик(ServerLevel мир, BoryaEntity who, Consumer<Container> дело) {
        if (this.сундук == null) {
            return ДоСундука.Итог.НЕ_ДОШЁЛ;
        }

        if (this.шаг == 0) {
            double dx = who.getX() - (this.сундук.getX() + 0.5);
            double dz = who.getZ() - (this.сундук.getZ() + 0.5);
            if (Math.hypot(dx, dz) <= 1.8 && Math.abs(who.getY() - this.сундук.getY()) < 2.5) {
                this.стоп(who);
                if (мир.getBlockState(this.сундук).getBlock() instanceof ChestBlock && Box.at(мир, this.сундук) != null) {
                    Box.open(мир, this.сундук);
                    Gaze.глазами(who, Vec3.atCenterOf(this.сундук));
                    this.шаг = 1;
                    this.пауза = 10;
                    return ДоСундука.Итог.ИДЁТ;
                } else {
                    return ДоСундука.Итог.НЕ_ДОШЁЛ;
                }
            } else {
                if (who.tickCount - this.начал > 1200) {
                    return ДоСундука.Итог.НЕ_ДОШЁЛ;
                }

                this.посылка.к(who, this.сундук, Vec3.atCenterOf(this.сундук), 1.5);
                return ДоСундука.Итог.ИДЁТ;
            }
        } else {
            Gaze.глазами(who, Vec3.atCenterOf(this.сундук));
            if (this.пауза > 0) {
                this.пауза--;
                return ДоСундука.Итог.ИДЁТ;
            }

            if (this.шаг == 1) {
                Container ящик = Box.at(мир, this.сундук);
                if (ящик != null) {
                    дело.accept(ящик);
                    ящик.setChanged();
                    who.bag().setChanged();
                }

                who.swing(InteractionHand.MAIN_HAND);
                this.шаг = 2;
                this.пауза = 10;
                return ДоСундука.Итог.ИДЁТ;
            } else {
                Box.close(мир, this.сундук);
                this.шаг = 3;
                return ДоСундука.Итог.ГОТОВО;
            }
        }
    }

    void закрыть(ServerLevel мир) {
        if (this.сундук != null && (this.шаг == 1 || this.шаг == 2)) {
            Box.close(мир, this.сундук);
        }

        this.шаг = 0;
    }

    void стоп(BoryaEntity who) {
        if (this.посылка.идёт(who)) {
            who.stop();
        }
    }

    enum Итог {
        ИДЁТ,
        ГОТОВО,
        НЕ_ДОШЁЛ;
    }
}
