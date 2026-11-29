package net.donila.friend.mixin;

import java.util.List;
import net.donila.friend.home.NightSkip;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.SleepStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerLevel.class)
public abstract class SkipNightWithBorya {
    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/SleepStatus;areEnoughDeepSleeping(ILjava/util/List;)Z"))
    private boolean mcfriend$иБоряСпит(SleepStatus статус, int процент, List<ServerPlayer> игроки) {
        boolean игрокиСпят = статус.areEnoughDeepSleeping(процент, игроки);
        boolean боряСпит = NightSkip.можно((ServerLevel)(Object)this);
        return игрокиСпят && боряСпит;
    }
}
