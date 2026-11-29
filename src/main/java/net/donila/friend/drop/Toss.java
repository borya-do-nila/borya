package net.donila.friend.drop;

import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class Toss {
    public static final float SPEED = 0.3F;
    public static final float LIFT = 0.1F;
    public static final int DELAY = 40;
    static final double ДАЛЬ_НА_СКОРОСТЬ = 11.1;
    static final int ПОД_НОГИ_ЖДАТЬ = 10;
    static final float ПОД_НОГИ_ДАЛЬШЕ = 0.5F;
    static final double ВВЕРХ_ВПЛОТНУЮ = 1.2;
    static final double ВВЕРХ_НЕ_РЕЗЧЕ = 1.0;
    static final double ВВЕРХ_ВБОК_НЕ_РЕЗЧЕ = 0.6;

    private Toss() {
    }

    public static ItemEntity toss(LivingEntity who, ItemStack what, Vec3 where) {
        return бросить(who, what, where, 0.3F, 40);
    }

    public static ItemEntity подНоги(LivingEntity who, ItemStack what, Vec3 where) {
        double даль = Math.hypot(where.x - who.getX(), where.z - who.getZ());
        return бросить(who, what, where, (float)Math.min(0.5, даль / 11.1), 10);
    }

    public static ItemEntity вверх(LivingEntity who, ItemStack what, Vec3 where) {
        if (what != null && !what.isEmpty()) {
            Vec3 рука = new Vec3(who.getX(), who.getEyeY() - 0.3, who.getZ());
            Vec3 дуга = дугаВверх(who, рука, where);
            if (дуга == null) {
                return null;
            }

            ItemEntity thrown = new ItemEntity(who.level(), рука.x, рука.y, рука.z, what.copy());
            thrown.setDeltaMovement(дуга);
            thrown.setThrower(who);
            thrown.setPickUpDelay(0);
            who.level().addFreshEntity(thrown);
            who.swing(InteractionHand.MAIN_HAND);
            return thrown;
        } else {
            return null;
        }
    }

    public static boolean можноВверх(LivingEntity who, Vec3 where) {
        return дугаВверх(who, new Vec3(who.getX(), who.getEyeY() - 0.3, who.getZ()), where) != null;
    }

    private static Vec3 дугаВверх(LivingEntity who, Vec3 рука, Vec3 where) {
        boolean вплотную = Math.hypot(where.x - рука.x, where.z - рука.z) <= 1.2;
        Vec3 куда = вплотную ? new Vec3(рука.x, where.y + 0.3, рука.z) : where.add(0.0, 0.3, 0.0);
        double вбокX = куда.x - рука.x;
        double вбокZ = куда.z - рука.z;
        double вбок = Math.hypot(вбокX, вбокZ);
        double вверх = куда.y - рука.y;
        double g = 0.04;
        double d = 0.98;
        double предел = -g / (1.0 - d);

        for (int тиков = 6; тиков <= 40; тиков++) {
            double сумма = (1.0 - Math.pow(d, тиков)) / (1.0 - d);
            double v0 = g + предел + (вверх - тиков * предел) / сумма;
            double w0 = вбок / сумма;
            double подлёт = предел + (v0 - g - предел) * Math.pow(d, тиков - 1);
            if (!(подлёт > -0.05) && !(v0 > 1.0) && !(w0 > 0.6)) {
                double wx = вбок < 1.0E-4 ? 0.0 : вбокX / вбок * w0;
                double wz = вбок < 1.0E-4 ? 0.0 : вбокZ / вбок * w0;
                if (чисто(who, рука, wx, v0, wz, тиков)) {
                    return new Vec3(wx, v0, wz);
                }
            }
        }

        return null;
    }

    private static boolean чисто(LivingEntity who, Vec3 от, double wx, double vy, double wz, int тиков) {
        Vec3 было = от;
        double x = wx;
        double y = vy;
        double z = wz;
        if (!who.level().noCollision(AABB.ofSize(от, 0.25, 0.25, 0.25))) {
            return false;
        }

        for (int т = 0; т < тиков; т++) {
            y -= 0.04;
            Vec3 стало = было.add(x, y, z);
            if (who.level().clip(new ClipContext(было, стало, Block.COLLIDER, Fluid.NONE, who)).getType() != Type.MISS
                || !who.level().noCollision(AABB.ofSize(стало, 0.25, 0.25, 0.25))) {
                return false;
            }

            было = стало;
            x *= 0.98;
            y *= 0.98;
            z *= 0.98;
        }

        return true;
    }

    private static ItemEntity бросить(LivingEntity who, ItemStack what, Vec3 where, float скорость, int ждать) {
        if (what != null && !what.isEmpty()) {
            ItemEntity thrown = new ItemEntity(who.level(), who.getX(), who.getEyeY() - 0.3, who.getZ(), what.copy());
            Vec3 aim = where == null ? who.getLookAngle() : where.subtract(who.getX(), who.getEyeY() - 0.3, who.getZ());
            Vec3 flat = new Vec3(aim.x, 0.0, aim.z);
            Vec3 push = flat.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.1F, 0.0) : flat.normalize().scale(скорость).add(0.0, 0.1F, 0.0);
            thrown.setDeltaMovement(push);
            thrown.setThrower(who);
            thrown.setPickUpDelay(ждать);
            who.level().addFreshEntity(thrown);
            who.swing(InteractionHand.MAIN_HAND);
            return thrown;
        } else {
            return null;
        }
    }

    public static ItemStack take(Container bag, ItemStack like, int howMany) {
        if (bag != null && like != null && !like.isEmpty() && howMany > 0) {
            ItemStack out = ItemStack.EMPTY;
            int left = howMany;

            for (int slot = 0; slot < bag.getContainerSize() && left > 0; slot++) {
                ItemStack there = bag.getItem(slot);
                if (!there.isEmpty() && ItemStack.isSameItemSameComponents(there, like)) {
                    int taken = Math.min(left, there.getCount());
                    if (out.isEmpty()) {
                        out = there.copyWithCount(taken);
                    } else {
                        out.grow(taken);
                    }

                    there.shrink(taken);
                    left -= taken;
                    if (there.isEmpty()) {
                        bag.setItem(slot, ItemStack.EMPTY);
                    }
                }
            }

            if (!out.isEmpty()) {
                bag.setChanged();
            }

            return out;
        } else {
            return ItemStack.EMPTY;
        }
    }

    public static String name(ItemStack what) {
        if (what != null && !what.isEmpty()) {
            String label = what.getHoverName().getString();
            return what.getCount() > 1 ? label + " ×" + what.getCount() : label;
        } else {
            return "ничего";
        }
    }
}
