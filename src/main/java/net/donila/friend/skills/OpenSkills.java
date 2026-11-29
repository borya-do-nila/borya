package net.donila.friend.skills;

import java.util.ArrayList;
import java.util.List;

public final class OpenSkills {
    public static final String БОРЯ = "borya";
    public static final String БОЙ = "fight";
    public static final String ШАХТА = "mine";

    private OpenSkills() {
    }

    public static boolean открыт(String ветка, String id) {
        return список().contains(ветка + "." + id);
    }

    public static synchronized boolean переключить(String ветка, String id) {
        List<String> новые = new ArrayList<>(список());
        String ключ = ветка + "." + id;
        boolean открыт = !новые.remove(ключ);
        if (открыт) {
            новые.add(ключ);
        }

        сохранить(новые);
        return открыт;
    }

    public static synchronized void открыть(String ветка, String id) {
        String ключ = ветка + "." + id;
        if (!список().contains(ключ)) {
            List<String> новые = new ArrayList<>(список());
            новые.add(ключ);
            сохранить(новые);
        }
    }

    public static synchronized void закрытьВетку(String ветка) {
        List<String> новые = new ArrayList<>(список());
        новые.removeIf(к -> к.startsWith(ветка + "."));
        сохранить(новые);
    }

    public static int инструменты() {
        for (int ст = 5; ст >= 1; ст--) {
            if (открыт("borya", "и" + ст)) {
                return ст;
            }
        }

        return 0;
    }

    public static boolean бой() {
        return открыт("borya", "бой");
    }

    public static boolean шахта() {
        return открыт("borya", "шахта");
    }

    public static boolean добыча() {
        return открыт("borya", "добыча");
    }

    private static List<String> список() {
        return WorldSkills.get().открытые;
    }

    private static void сохранить(List<String> новые) {
        WorldSkills п = WorldSkills.get();
        п.открытые = List.copyOf(новые);
        п.изменено();
    }
}
