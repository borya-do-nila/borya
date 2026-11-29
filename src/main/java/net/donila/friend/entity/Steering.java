package net.donila.friend.entity;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;

final class Steering extends MoveControl {
    private boolean свойХод;

    Steering(Mob mob) {
        super(mob);
    }

    void ходом(float вперёд, float вбок, double скорость) {
        this.strafeForwards = вперёд;
        this.strafeRight = вбок;
        this.speedModifier = скорость;
        this.operation = Operation.STRAFE;
        this.свойХод = true;
    }

    @Override
    public void setWantedPosition(double x, double y, double z, double speed) {
        super.setWantedPosition(x, y, z, speed);
        if (this.afloat()) {
            this.operation = Operation.MOVE_TO;
        }
    }

    @Override
    public void tick() {
        if (this.operation == Operation.JUMPING && this.afloat()) {
            this.operation = Operation.WAIT;
        }

        Hop hop = this.mob.getJumpControl() instanceof Hop own ? own : null;
        boolean ours = hop != null && hop.pressed();
        boolean moving = this.operation == Operation.MOVE_TO;
        boolean вбок = this.operation == Operation.STRAFE;
        if (вбок && this.свойХод) {
            this.mob.setSpeed((float)(this.speedModifier * this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED)));
            this.mob.setZza(this.strafeForwards);
            this.mob.setXxa(this.strafeRight);
            this.operation = Operation.WAIT;
        } else {
            super.tick();
        }

        this.свойХод = false;
        if (!вбок) {
            this.mob.setXxa(0.0F);
        }

        if (hop != null && moving && !ours && this.operation == Operation.JUMPING && Hop.needless(this.mob, this.wantedY)) {
            hop.release();
            this.operation = Operation.MOVE_TO;
        }
    }

    private boolean afloat() {
        return this.mob.isInWater() || this.mob.isInLava() || this.mob.onClimbable();
    }
}
