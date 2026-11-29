package net.donila.friend.mixin;

import net.donila.friend.entity.ЗлыеВокругБори;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Mob.class)
public abstract class DespawnNearBorya {
    @Redirect(
        method = "checkDespawn",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;distanceToSqr(Lnet/minecraft/world/entity/Entity;)D")
    )
    private double mcfriend$иДоБори(Entity игрок, Entity я) {
        return ЗлыеВокругБори.ближе(игрок.distanceToSqr(я), я.level(), я.getX(), я.getY(), я.getZ());
    }
}
