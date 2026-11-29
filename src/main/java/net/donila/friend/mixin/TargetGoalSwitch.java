package net.donila.friend.mixin;

import net.donila.friend.task.Enemies;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TargetGoal.class)
public abstract class TargetGoalSwitch {
    @Shadow
    @Final
    protected Mob mob;
    @Unique
    private int mcfriend$проверял = -1073741824;

    @Inject(method = "canContinueToUse", at = @At("HEAD"), cancellable = true)
    private void mcfriend$кБлижнему(CallbackInfoReturnable<Boolean> info) {
        if (this instanceof Enemies.Цель цель
            && цель.mcfriend$наИгрока()
            && !this.mob.level().isClientSide
            && this.mob.tickCount - this.mcfriend$проверял >= 10) {
            this.mcfriend$проверял = this.mob.tickCount;
            LivingEntity сейчас = this.mob.getTarget();
            if (сейчас != null && Enemies.ближеДругой(this.mob, сейчас, цель.mcfriend$условия())) {
                info.setReturnValue(false);
            }
        }
    }
}
