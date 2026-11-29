package net.donila.friend.skills;

import net.minecraft.server.level.ServerLevel;

public final class BoryaProgress {
    static final long ШАГ = 6000L;
    private static final boolean СТЕНД = System.getProperty("fabric-api.gametest") != null;
    private static final String[] ЗА_ОЧКО = new String[]{"и1", "и2", "и3", "и4", "и5", "бой", "шахта", "добыча"};

    private BoryaProgress() {
    }

    static long нужно(int очков) {
        return 6000L * очков * (очков + 1) / 2L;
    }

    public static void боряЕсть(ServerLevel мир) {
        WorldSkills п = WorldSkills.get();
        if (!СТЕНД && п.прожито < 0L) {
            п.прожито = 0L;
            п.часыБыли = мир.getDayTime();
            п.изменено();
        }
    }

    static void тик(ServerLevel мир) {
        WorldSkills п = WorldSkills.get();
        if (п.прожито >= 0L) {
            long часы = мир.getDayTime();
            long прошло = часы - п.часыБыли;
            п.часыБыли = часы;
            if (прошло > 0L) {
                п.прожито += прошло;
                п.изменено();
            }
        }
    }

    public static void часыСдвинули(ServerLevel мир) {
        WorldSkills п = WorldSkills.get();
        if (п.прожито >= 0L) {
            п.часыБыли = мир.getDayTime();
            п.изменено();
        }
    }

    public static int заработано() {
        long прожито = WorldSkills.get().прожито;
        int очков = 0;

        while (прожито >= нужно(очков + 1)) {
            очков++;
        }

        return очков;
    }

    public static float доля() {
        long прожито = WorldSkills.get().прожито;
        if (прожито <= 0L) {
            return 0.0F;
        }

        long было = нужно(заработано());
        return (float)(прожито - было) / (float)(нужно(заработано() + 1) - было);
    }

    public static int очки() {
        return Math.max(0, заработано() - WorldSkills.get().очкиБориВзято);
    }

    public static boolean естьЧтоВзять() {
        for (String id : ЗА_ОЧКО) {
            if (доступен(id)) {
                return true;
            }
        }

        return false;
    }

    public static boolean естьНаЧтоПотратить() {
        return очки() > 0 && естьЧтоВзять();
    }

    public static boolean доступен(String id) {
        if (OpenSkills.открыт("borya", id)) {
            return false;
        } else if (id.length() == 2 && id.charAt(0) == 1080 && Character.isDigit(id.charAt(1))) {
            int ст = id.charAt(1) - '0';
            return ст == 1 || OpenSkills.открыт("borya", "и" + (ст - 1));
        } else {
            return true;
        }
    }

    public static synchronized boolean взять(String id) {
        if (очки() > 0 && доступен(id)) {
            WorldSkills п = WorldSkills.get();
            п.очкиБориВзято++;
            OpenSkills.открыть("borya", id);
            п.изменено();
            return true;
        } else {
            return false;
        }
    }

    public static synchronized int новоеОчко() {
        WorldSkills п = WorldSkills.get();
        int заработано = заработано();
        if (заработано <= п.очкиБориПоказано) {
            return 0;
        }

        п.очкиБориПоказано = заработано;
        п.изменено();
        return заработано;
    }
}
