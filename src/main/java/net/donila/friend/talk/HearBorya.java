package net.donila.friend.talk;

import java.util.EnumSet;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Threat;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;

public final class HearBorya extends Goal {
    private final Mob зверь;
    private BoryaEntity боря;

    public HearBorya(Mob зверь) {
        this.зверь = зверь;
        this.setFlags(EnumSet.of(Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (Threat.занят(this.зверь)) {
            this.боря = null;
            return false;
        } else {
            this.боря = ((Hears)this.зверь).mcfriend$кого();
            return this.боря != null;
        }
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }

    @Override
    public void start() {
        this.зверь.getNavigation().stop();
    }

    @Override
    public void stop() {
        this.боря = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (this.боря != null) {
            this.зверь.getLookControl().setLookAt(this.боря.getX(), this.боря.getEyeY(), this.боря.getZ());
        }
    }
}
