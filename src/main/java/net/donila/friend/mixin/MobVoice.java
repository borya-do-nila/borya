package net.donila.friend.mixin;

import net.donila.friend.task.Enemies;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobVoice implements Enemies.Голос {
    @Unique
    private long mcfriend$звучал = Long.MIN_VALUE;

    @Shadow
    protected abstract SoundEvent getAmbientSound();

    @Inject(method = "playAmbientSound", at = @At("HEAD"))
    private void mcfriend$подалГолос(CallbackInfo info) {
        Mob сам = (Mob)(Object)this;
        if (!сам.level().isClientSide && !сам.isSilent() && this.getAmbientSound() != null) {
            this.mcfriend$звучал = сам.level().getGameTime();
        }
    }

    @Inject(method = "playHurtSound", at = @At("HEAD"))
    private void mcfriend$крикнул(DamageSource откуда, CallbackInfo info) {
        Mob сам = (Mob)(Object)this;
        if (!сам.level().isClientSide && !сам.isSilent()) {
            this.mcfriend$звучал = сам.level().getGameTime();
        }
    }

    @Override
    public long mcfriend$звучал() {
        return this.mcfriend$звучал;
    }
}
