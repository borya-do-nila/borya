package net.donila.friend.mixin;

import net.donila.friend.okno.ЧастицыОкну;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
public abstract class ServerLevelToWindow {
    @Inject(method = "sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I", at = @At("HEAD"))
    private void mcfriend$частицыОкну(
        ParticleOptions что, double x, double y, double z, int сколько, double dx, double dy, double dz, double скорость, CallbackInfoReturnable<Integer> ответ
    ) {
        ЧастицыОкну.частицы((ServerLevel)(Object)this, что, x, y, z, сколько, dx, dy, dz, скорость);
    }

    @Inject(method = "levelEvent", at = @At("HEAD"))
    private void mcfriend$событиеОкну(@Nullable Player кто, int вид, BlockPos где, int данные, CallbackInfo ответ) {
        ЧастицыОкну.событие((ServerLevel)(Object)this, вид, где, данные);
    }
}
