package net.donila.friend.client.mixin;

import net.donila.friend.client.okno.МирКопия;
import net.donila.friend.client.okno.ОкноБориScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(Particle.class)
public abstract class ParticleLightFromWindow {
    @Shadow
    protected double x;
    @Shadow
    protected double y;
    @Shadow
    protected double z;
    @Shadow
    @Final
    protected ClientLevel level;

    @Inject(method = "getLightColor", at = @At("HEAD"), cancellable = true)
    private void mcfriend$светОкна(float доля, CallbackInfoReturnable<Integer> ответ) {
        if (Minecraft.getInstance().screen instanceof ОкноБориScreen) {
            BlockPos где = BlockPos.containing(this.x, this.y, this.z);
            if (!this.level.hasChunkAt(где) && МирКопия.ОН.есть(где)) {
                ответ.setReturnValue(LevelRenderer.getLightColor(МирКопия.ОН, где));
            }
        }
    }
}
