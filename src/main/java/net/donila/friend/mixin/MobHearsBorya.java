package net.donila.friend.mixin;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.HearBorya;
import net.donila.friend.talk.Hears;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Threat;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobHearsBorya implements Hears {
    @Shadow
    @Final
    protected GoalSelector goalSelector;
    @Unique
    private BoryaEntity mcfriend$боря;
    @Unique
    private long mcfriend$до;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void mcfriend$замечатьБорю(EntityType<? extends Mob> type, Level level, CallbackInfo info) {
        Mob сам = (Mob)(Object)this;
        if (level != null && !level.isClientSide && Lines.знаем(сам)) {
            List<WrappedGoal> наИгрока = new ArrayList<>();

            for (WrappedGoal дело : this.goalSelector.getAvailableGoals()) {
                if (дело.getGoal().getClass() == LookAtPlayerGoal.class && ((LookAtPlayerGoalAccess)дело.getGoal()).mcfriend$наКого() == Player.class) {
                    наИгрока.add(дело);
                }
            }

            for (WrappedGoal дело : наИгрока) {
                LookAtPlayerGoalAccess числа = (LookAtPlayerGoalAccess)дело.getGoal();
                this.goalSelector
                    .addGoal(
                        дело.getPriority(),
                        new LookAtPlayerGoal(сам, BoryaEntity.class, числа.mcfriend$докуда(), числа.mcfriend$часто(), числа.mcfriend$толькоВбок())
                    );
            }

            this.goalSelector.addGoal(1, new HearBorya(сам));
        }
    }

    @Override
    public void mcfriend$слушать(BoryaEntity боря, long до) {
        this.mcfriend$боря = боря;
        this.mcfriend$до = до;
        Brain<?> мозг = ((Mob)(Object)this).getBrain();
        if (мозг.checkMemory(MemoryModuleType.LOOK_TARGET, MemoryStatus.REGISTERED) && !Threat.занят((Mob)(Object)this)) {
            мозг.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(боря, true));
        }
    }

    @Override
    public BoryaEntity mcfriend$кого() {
        Mob сам = (Mob)(Object)this;
        BoryaEntity боря = this.mcfriend$боря;
        if (боря != null && боря.isAlive() && боря.level() == сам.level() && сам.level().getGameTime() <= this.mcfriend$до) {
            return боря;
        }

        this.mcfriend$боря = null;
        return null;
    }
}
