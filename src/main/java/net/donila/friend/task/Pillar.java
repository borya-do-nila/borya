package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

final class Pillar {
    static final int НАД_ЗОМБИ = 3;
    static final int НЕ_ВЫШЕ = 5;
    static final int ПОДСТАВИТЬ = 12;
    static final int ПАУЗА = 4;
    static final int НЕ_НА_ЗЕМЛЕ = 20;
    static final double НА_СТОЛБЕ = 0.8;
    final BlockPos низ;
    final int высота;
    final List<BlockPos> блоки = new ArrayList<>();
    boolean сказал;
    private BlockPos прыгнулС;
    private long прыгнулВ;
    private long паузаДо;
    private int неНаЗемле;

    private Pillar(BlockPos низ, int высота) {
        this.низ = низ.immutable();
        this.высота = высота;
    }

    static Pillar под(BoryaEntity who, ServerLevel мир, Mob от) {
        if (!who.isInWater() && !who.isInLava()) {
            BlockPos низ = who.blockPosition();

            for (int i = 0; i < 3 && мир.getBlockState(низ.below()).getCollisionShape(мир, низ.below()).isEmpty(); i++) {
                низ = низ.below();
            }

            double злой = Math.max(от.getY(), ступенька(мир, низ, от));
            int высота = Math.max(3, Mth.ceil(злой + 3.0 - низ.getY() - 0.01));
            if (высота <= 5 && Burrow.блоков(who) >= высота) {
                BlockState вНогах = мир.getBlockState(низ);
                if (!вНогах.isAir() && !вНогах.canBeReplaced()) {
                    return null;
                }

                int рост = Mth.ceil(who.getBbHeight());

                for (int i = 1; i <= высота + рост; i++) {
                    BlockPos над = низ.above(i);
                    if (!мир.getBlockState(над).getCollisionShape(мир, над).isEmpty()) {
                        return null;
                    }
                }

                return new Pillar(низ, высота);
            } else {
                return null;
            }
        } else {
            return null;
        }
    }

    static Pillar вверх(BoryaEntity who, ServerLevel мир, int высота) {
        if (!who.isInWater() && !who.isInLava() && высота > 0 && Burrow.блоков(who) >= высота) {
            BlockPos низ = who.blockPosition();
            BlockState вНогах = мир.getBlockState(низ);
            if (!вНогах.isAir() && !вНогах.canBeReplaced()) {
                return null;
            }

            int рост = Mth.ceil(who.getBbHeight());

            for (int i = 1; i <= высота + рост; i++) {
                BlockPos над = низ.above(i);
                if (!мир.getBlockState(над).getCollisionShape(мир, над).isEmpty()) {
                    return null;
                }
            }

            return new Pillar(низ, высота);
        } else {
            return null;
        }
    }

    static double ступенька(ServerLevel мир, BlockPos низ, Mob от) {
        int рост = Math.max(1, Mth.ceil(от.getBbHeight()));
        double верх = Double.NEGATIVE_INFINITY;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx != 0 || dz != 0) {
                    BlockPos блок = низ.offset(dx, 0, dz);
                    VoxelShape форма = мир.getBlockState(блок).getCollisionShape(мир, блок);
                    if (!форма.isEmpty() && !(форма.max(Axis.Y) > 1.0)) {
                        boolean встанет = true;

                        for (int i = 1; i <= рост && встанет; i++) {
                            BlockPos над = блок.above(i);
                            встанет = мир.getBlockState(над).getCollisionShape(мир, над).isEmpty();
                        }

                        if (встанет) {
                            верх = Math.max(верх, блок.getY() + форма.max(Axis.Y));
                        }
                    }
                }
            }
        }

        return верх;
    }

    boolean готов() {
        return this.блоки.size() >= this.высота && this.прыгнулС == null;
    }

    boolean наСтолбе(BoryaEntity who) {
        double dx = who.getX() - (this.низ.getX() + 0.5);
        double dz = who.getZ() - (this.низ.getZ() + 0.5);
        double над = who.getY() - this.низ.getY();
        return dx * dx + dz * dz <= 0.6400000000000001 && над >= -0.1 && над <= this.блоки.size() + 1.5;
    }

    void держать(BoryaEntity who) {
        Vec3 v = who.getDeltaMovement();
        who.setDeltaMovement(0.0, v.y, 0.0);
        who.moveTo(this.низ.getX() + 0.5, who.getY(), this.низ.getZ() + 0.5, who.getYRot(), who.getXRot());
    }

    boolean строить(BoryaEntity who, ServerLevel мир) {
        long сейчас = мир.getGameTime();
        if (this.прыгнулС != null) {
            return this.прыжок(who, мир, сейчас);
        }

        this.держать(who);
        if (сейчас >= this.паузаДо && (who.onGround() || this.неНаЗемле++ >= 20)) {
            this.неНаЗемле = 0;
            BlockPos ноги = who.blockPosition();
            int рост = Mth.ceil(who.getBbHeight());

            for (int i = 1; i <= рост; i++) {
                BlockPos над = ноги.above(i);
                if (!мир.getBlockState(над).getCollisionShape(мир, над).isEmpty()) {
                    McFriend.LOGGER.info("Боря: столб от зомби — над головой {}", мир.getBlockState(над).getBlock());
                    return false;
                }
            }

            if (Burrow.блоков(who) == 0) {
                McFriend.LOGGER.info("Боря: столб от зомби — блоки кончились на {}", this.блоки.size());
                return false;
            } else {
                who.stop();
                who.getJumpControl().jump();
                this.прыгнулС = ноги.immutable();
                this.прыгнулВ = сейчас;
                return true;
            }
        } else {
            return true;
        }
    }

    private boolean прыжок(BoryaEntity who, ServerLevel мир, long сейчас) {
        BlockPos клетка = this.прыгнулС;
        Vec3 v = who.getDeltaMovement();
        who.setDeltaMovement(0.0, v.y, 0.0);
        who.moveTo(клетка.getX() + 0.5, who.getY(), клетка.getZ() + 0.5, who.getYRot(), who.getXRot());
        boolean выше = who.getY() >= клетка.getY() + 1.0;
        if (!выше && сейчас - this.прыгнулВ <= 12L) {
            return true;
        }

        this.прыгнулС = null;
        BlockState вНогах = мир.getBlockState(клетка);
        if (!вНогах.isAir() && вНогах.canBeReplaced()) {
            мир.destroyBlock(клетка, false, who);
        }

        if (мир.getBlockState(клетка).isAir() && Burrow.поставить(who, мир, клетка)) {
            this.блоки.add(клетка.immutable());
            McFriend.LOGGER
                .info("Боря: столб от зомби — блок {} из {} в {} ({})", this.блоки.size(), this.высота, клетка.toShortString(), выше ? "в прыжке" : "подставил");
            if (!выше) {
                who.moveTo(клетка.getX() + 0.5, клетка.getY() + 1.0, клетка.getZ() + 0.5, who.getYRot(), who.getXRot());
            }

            this.паузаДо = сейчас + 4L;
            return true;
        } else {
            McFriend.LOGGER.info("Боря: столб от зомби — не поставил в {} ({})", клетка.toShortString(), мир.getBlockState(клетка).getBlock());
            return false;
        }
    }

    boolean разобрать(BoryaEntity who, ServerLevel мир) {
        this.блоки.removeIf(б -> мир.getBlockState(б).isAir());
        if (this.блоки.isEmpty()) {
            return true;
        }

        if (!who.onGround()) {
            return false;
        }

        BlockPos под = who.blockPosition().below();
        int i = this.блоки.indexOf(под);
        if (i < 0) {
            McFriend.LOGGER.info("Боря: столб от зомби — стою не на нём, {} блоков осталось", this.блоки.size());
            this.блоки.clear();
            return true;
        }

        this.держать(who);
        if (Burrow.выкопать(who, мир, под, this)) {
            this.блоки.remove(i);
        }

        double поворот = Math.toRadians(who.getYHeadRot());
        who.eyes().ноги(new Vec3(под.getX() + 0.5 - Math.sin(поворот) * 0.35, под.getY() + 1.0, под.getZ() + 0.5 + Math.cos(поворот) * 0.35), true);
        return this.блоки.isEmpty();
    }
}
