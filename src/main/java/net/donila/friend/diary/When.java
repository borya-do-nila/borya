package net.donila.friend.diary;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome.Precipitation;

public final class When {
    private When() {
    }

    public static String словами(Level мир, BlockPos где) {
        String пора = пора(мир.getDayTime());
        String погода = погода(мир, где);
        return погода.isEmpty() ? пора : пора + ", " + погода;
    }

    public static String пора(long часы) {
        long т = Math.floorMod(часы, 24000L);
        if (т < 500L || т >= 23000L) {
            return "рассвет";
        } else if (т < 4000L) {
            return "утро";
        } else if (т < 5500L) {
            return "почти день";
        } else if (т < 7500L) {
            return "день";
        } else if (т < 10500L) {
            return "вторая половина дня";
        } else if (т < 13000L) {
            return "вечер";
        } else {
            return т < 22000L ? "ночь" : "перед рассветом";
        }
    }

    static String погода(Level мир, BlockPos где) {
        if (!мир.getLevelData().isRaining()) {
            return "";
        } else {
            Precipitation осадки = мир.getBiome(где).value().getPrecipitationAt(где);
            if (осадки == Precipitation.NONE) {
                return "";
            } else if (осадки == Precipitation.SNOW) {
                return "снег";
            } else {
                return мир.getLevelData().isThundering() ? "гроза" : "дождь";
            }
        }
    }
}
