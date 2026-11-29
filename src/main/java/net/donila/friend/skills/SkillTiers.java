package net.donila.friend.skills;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class SkillTiers {
    public static final String[] ВЕТКИ = new String[]{"borya", "mine", "herd", "garden", "fight", "friend"};
    private static final Map<String, Integer> СТУПЕНЬ = new ConcurrentHashMap<>();
    private static final Map<String, Integer> ПОКАЗАНО = new ConcurrentHashMap<>();

    private SkillTiers() {
    }

    public static int ступень(String ветка) {
        if ("fight".equals(ветка)) {
            return FightProgress.ступень();
        } else if ("mine".equals(ветка)) {
            return MineProgress.ступень();
        } else {
            return "borya".equals(ветка) ? Math.max(1, OpenSkills.инструменты()) : СТУПЕНЬ.getOrDefault(ветка, 1);
        }
    }

    public static int показано(String ветка) {
        if ("fight".equals(ветка)) {
            return Math.min(ступень(ветка), FightProgress.показаннаяСтупень());
        } else if ("mine".equals(ветка)) {
            return Math.min(ступень(ветка), MineProgress.показаннаяСтупень());
        } else if ("borya".equals(ветка)) {
            Integer п = WorldSkills.get().ступеньБориПоказана;
            return Math.min(ступень(ветка), п == null ? 1 : п);
        } else {
            return Math.min(ступень(ветка), ПОКАЗАНО.getOrDefault(ветка, ступень(ветка)));
        }
    }

    private static boolean своя(String ветка) {
        return "fight".equals(ветка) || "borya".equals(ветка) || "mine".equals(ветка);
    }

    public static void поставить(String ветка, int n) {
        if (!своя(ветка)) {
            int ст = Math.max(1, Math.min(5, n));
            СТУПЕНЬ.put(ветка, ст);
            ПОКАЗАНО.put(ветка, ст);
        }
    }

    public static synchronized boolean повысить(String ветка) {
        if (своя(ветка)) {
            return false;
        }

        int ст = ступень(ветка);
        if (ст >= 5) {
            return false;
        }

        ПОКАЗАНО.putIfAbsent(ветка, ст);
        СТУПЕНЬ.put(ветка, ст + 1);
        return true;
    }

    public static void показать(String ветка, int n) {
        int ст = Math.max(1, Math.min(ступень(ветка), n));
        if ("fight".equals(ветка)) {
            FightProgress.показатьСтупень(ст);
        } else if ("mine".equals(ветка)) {
            MineProgress.показатьСтупень(ст);
        } else if ("borya".equals(ветка)) {
            WorldSkills п = WorldSkills.get();
            п.ступеньБориПоказана = ст;
            п.изменено();
        } else {
            ПОКАЗАНО.put(ветка, ст);
        }
    }

    public static boolean есть(String ветка) {
        for (String в : ВЕТКИ) {
            if (в.equals(ветка)) {
                return true;
            }
        }

        return false;
    }
}
