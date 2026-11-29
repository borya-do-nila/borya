package net.donila.friend.move;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public record Danger(List<Vec3> где) implements Hazard {
    public static final Danger NONE = new Danger(List.of());
    public static final double РАДИУС = 16.0;
    static final double ЗА_БЛОК = 2.0;

    public boolean есть() {
        return !this.где.isEmpty();
    }

    private double ближе(BlockPos feet) {
        double лучше = Double.MAX_VALUE;

        for (Vec3 з : this.где) {
            double д = Math.hypot(feet.getX() + 0.5 - з.x, feet.getZ() + 0.5 - з.z);
            if (д < лучше) {
                лучше = д;
            }
        }

        return лучше;
    }

    public double дальность(BlockPos feet) {
        return this.ближе(feet);
    }

    @Override
    public int body(BlockPos feet) {
        double д = this.ближе(feet);
        return д >= 2.147483647E9 ? Integer.MAX_VALUE : (int)Math.floor(д);
    }

    @Override
    public double toll(BlockPos feet, double walkCost) {
        if (this.где.isEmpty()) {
            return 0.0;
        }

        double д = this.ближе(feet);
        return д >= 16.0 ? 0.0 : (16.0 - д) * 2.0 * walkCost;
    }
}
