package net.donila.friend.client.skills;

import net.donila.friend.McFriend;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;

@Environment(EnvType.CLIENT)
final class SkillSounds {
    static final RandomSource СЛУЧАЙ = RandomSource.create();
    static final SoundEvent МУРЧАНИЕ = SoundEvent.createVariableRangeEvent(McFriend.id("skills.purr"));
    static final SoundEvent АМЕТИСТ = SoundEvent.createVariableRangeEvent(McFriend.id("skills.amethyst"));
    static final SoundEvent РАЙЗЕР = SoundEvent.createVariableRangeEvent(McFriend.id("skills.riser"));
    static final SoundEvent СТУК = SoundEvent.createVariableRangeEvent(McFriend.id("skills.stone_hit"));
    static SkillSounds.Слух слух;

    private SkillSounds() {
    }

    static float случ(double a, double b) {
        return (float)(a + СЛУЧАЙ.nextDouble() * (b - a));
    }

    static float разброс() {
        return СЛУЧАЙ.nextFloat() - СЛУЧАЙ.nextFloat();
    }

    static void звук(SoundEvent з, double громкость, double высота) {
        if (слух != null) {
            слух.звук(з.getLocation().toString(), громкость, высота);
        } else {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(з, (float)высота, (float)громкость));
        }
    }

    @Environment(EnvType.CLIENT)
    interface Слух {
        void звук(String var1, double var2, double var4);
    }
}
