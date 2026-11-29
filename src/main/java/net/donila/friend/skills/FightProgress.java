package net.donila.friend.skills;

import java.util.List;

public final class FightProgress {
    public static final int[] НУЖНО = new int[]{2, 5, 9, 12};
    private static final int[] ЗОМБИ_НА_УРОВЕНЬ = new int[]{2, 3, 4, 5, 6, 8, 11, 15, 20, 27, 36, 47, 63, 84, 112};
    public static final int ПОСЛЕДНИЙ = ЗОМБИ_НА_УРОВЕНЬ.length;

    private FightProgress() {
    }

    public static int очки() {
        return Math.max(0, WorldSkills.get().очкиБоя);
    }

    public static int уровень() {
        return Math.max(0, WorldSkills.get().уровеньБоя);
    }

    public static boolean естьНаЧтоПотратить() {
        return очки() > 0 && OpenSkills.бой();
    }

    public static boolean взят(String id) {
        return OpenSkills.открыт("fight", id);
    }

    public static synchronized boolean взять(String id) {
        WorldSkills н = WorldSkills.get();
        if (н.очкиБоя > 0 && !взят(id)) {
            н.очкиБоя--;
            OpenSkills.открыть("fight", id);
            н.изменено();
            return true;
        } else {
            return false;
        }
    }

    public static int опыт() {
        return Math.max(0, WorldSkills.get().опытБоя);
    }

    public static int нужноОпыта() {
        return уровень() >= ПОСЛЕДНИЙ ? 0 : ЗОМБИ_НА_УРОВЕНЬ[уровень()] * 6;
    }

    public static float доля() {
        int нужно = нужноОпыта();
        return нужно <= 0 ? 1.0F : Math.min(1.0F, (float)опыт() / нужно);
    }

    public static synchronized int добавитьОпыт(int сколько) {
        WorldSkills н = WorldSkills.get();
        if (н.уровеньБоя >= ПОСЛЕДНИЙ) {
            return 0;
        }

        н.опытБоя += сколько;
        int был = н.уровеньБоя;

        while (н.уровеньБоя < ПОСЛЕДНИЙ && н.опытБоя >= ЗОМБИ_НА_УРОВЕНЬ[н.уровеньБоя] * 6) {
            н.опытБоя = н.опытБоя - ЗОМБИ_НА_УРОВЕНЬ[н.уровеньБоя] * 6;
            н.уровеньБоя++;
            н.очкиБоя++;
        }

        if (н.уровеньБоя >= ПОСЛЕДНИЙ) {
            н.опытБоя = 0;
        }

        н.изменено();
        return н.уровеньБоя > был ? н.уровеньБоя : 0;
    }

    public static synchronized void плюсУровень() {
        WorldSkills н = WorldSkills.get();
        н.уровеньБоя++;
        н.очкиБоя++;
        н.изменено();
    }

    public static synchronized void сброс() {
        WorldSkills н = WorldSkills.get();
        OpenSkills.закрытьВетку("fight");
        н.очкиБоя = 0;
        н.уровеньБоя = 0;
        н.опытБоя = 0;
        н.стенкиПоказаны = null;
        н.узлыПоказаны = null;
        н.ступеньБояПоказана = null;
        н.изменено();
    }

    public static int ступень() {
        List<Integer> с = показСтенки();
        int выше = 0;
        if (с != null) {
            for (int после : с) {
                выше = Math.max(выше, после);
            }
        }

        return Math.min(5, 1 + выше);
    }

    public static int показаннаяСтупень() {
        Integer п = WorldSkills.get().ступеньБояПоказана;
        return п == null ? 1 : п;
    }

    public static synchronized void показатьСтупень(int n) {
        WorldSkills н = WorldSkills.get();
        н.ступеньБояПоказана = n;
        н.изменено();
    }

    public static List<Integer> показСтенки() {
        return WorldSkills.get().стенкиПоказаны;
    }

    public static List<String> показУзлы() {
        return WorldSkills.get().узлыПоказаны;
    }

    public static synchronized void показать(List<Integer> стенки, List<String> узлы) {
        WorldSkills н = WorldSkills.get();
        н.стенкиПоказаны = List.copyOf(стенки);
        н.узлыПоказаны = List.copyOf(узлы);
        н.изменено();
    }

    public static boolean замокСломан() {
        return WorldSkills.get().замокБояСломан;
    }

    public static synchronized void замокСломан(boolean сломан) {
        WorldSkills н = WorldSkills.get();
        if (н.замокБояСломан != сломан) {
            н.замокБояСломан = сломан;
            н.изменено();
        }
    }
}
