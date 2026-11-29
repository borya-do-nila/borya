package net.donila.friend.skills;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class MineProgress {
    public static final int[] НУЖНО = new int[]{1, 2, 4, 7};
    private static final int[] ЦЕНЫ = new int[]{30, 40, 54, 72, 96, 128, 170, 226, 300};
    public static final int ПОСЛЕДНИЙ = ЦЕНЫ.length + 1;
    public static final String КИРКА = "к1";
    public static final String КАМЕННАЯ = "к2";
    public static final long ПЕРВОЕ_ЖДЁТ_МС = 30000L;
    public static final long ПЕРВОЕ_БЕЗ_ОКНА_МС = 120000L;

    private MineProgress() {
    }

    public static int очки() {
        return Math.max(0, WorldSkills.get().очкиШахты);
    }

    public static int уровень() {
        return Math.max(0, WorldSkills.get().уровеньШахты);
    }

    public static int опыт() {
        return Math.max(0, WorldSkills.get().опытШахты);
    }

    public static int нужноОпыта() {
        int у = уровень();
        return у >= ПОСЛЕДНИЙ ? 0 : ЦЕНЫ[Math.max(0, у - 1)];
    }

    public static float доля() {
        int нужно = нужноОпыта();
        return нужно <= 0 ? 1.0F : Math.min(1.0F, (float)опыт() / нужно);
    }

    public static boolean взят(String id) {
        return OpenSkills.открыт("mine", id);
    }

    public static boolean естьНаЧтоПотратить() {
        return очки() > 0 && OpenSkills.шахта();
    }

    public static boolean скоро(String id) {
        return "находки".equals(id);
    }

    public static synchronized boolean взять(String id) {
        WorldSkills н = WorldSkills.get();
        if (!"к1".equals(id) && !скоро(id) && н.очкиШахты > 0 && !взят(id)) {
            н.очкиШахты--;
            OpenSkills.открыть("mine", id);
            н.изменено();
            return true;
        } else {
            return false;
        }
    }

    public static synchronized int добавитьОпыт(int сколько) {
        WorldSkills н = WorldSkills.get();
        if (н.уровеньШахты < ПОСЛЕДНИЙ && сколько > 0) {
            int был = н.уровеньШахты;
            н.опытШахты += сколько;
            поднять(н);
            н.изменено();
            return н.уровеньШахты > был ? н.уровеньШахты : 0;
        } else {
            return 0;
        }
    }

    private static void поднять(WorldSkills н) {
        while (н.уровеньШахты >= 1 && н.уровеньШахты < ПОСЛЕДНИЙ && н.опытШахты >= ЦЕНЫ[н.уровеньШахты - 1]) {
            н.опытШахты = н.опытШахты - ЦЕНЫ[н.уровеньШахты - 1];
            н.уровеньШахты++;
            н.очкиШахты++;
        }

        if (н.уровеньШахты >= ПОСЛЕДНИЙ) {
            н.опытШахты = 0;
        }
    }

    public static synchronized void плюсУровень() {
        WorldSkills н = WorldSkills.get();
        if (н.уровеньШахты < ПОСЛЕДНИЙ) {
            if (н.уровеньШахты == 0) {
                н.уровеньШахты = 1;
                OpenSkills.открыть("mine", "к1");
            } else {
                н.уровеньШахты++;
                н.очкиШахты++;
            }

            поднять(н);
            н.изменено();
        }
    }

    public static synchronized void сброс() {
        WorldSkills н = WorldSkills.get();
        OpenSkills.закрытьВетку("mine");
        н.очкиШахты = 0;
        н.уровеньШахты = 0;
        н.опытШахты = 0;
        н.стенкиШахтыПоказаны = null;
        н.узлыШахтыПоказаны = null;
        н.ступеньШахтыПоказана = null;
        н.киркаШахтыПоказана = false;
        н.вместеВШахте = 0L;
        н.рудыУчёбы = List.of();
        н.первыйУголь = false;
        н.первоеЖелезо = false;
        н.первыйЛазурит = false;
        н.первыеРуды = List.of();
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
        Integer п = WorldSkills.get().ступеньШахтыПоказана;
        return п == null ? 1 : п;
    }

    public static synchronized void показатьСтупень(int n) {
        WorldSkills н = WorldSkills.get();
        н.ступеньШахтыПоказана = n;
        н.изменено();
    }

    public static List<Integer> показСтенки() {
        return WorldSkills.get().стенкиШахтыПоказаны;
    }

    public static List<String> показУзлы() {
        return WorldSkills.get().узлыШахтыПоказаны;
    }

    public static synchronized void показать(List<Integer> стенки, List<String> узлы) {
        WorldSkills н = WorldSkills.get();
        н.стенкиШахтыПоказаны = List.copyOf(стенки);
        н.узлыШахтыПоказаны = List.copyOf(узлы);
        н.изменено();
    }

    public static boolean киркаПоказана() {
        return WorldSkills.get().киркаШахтыПоказана;
    }

    public static synchronized void ждатьПервоеКопание() {
        WorldSkills н = WorldSkills.get();
        н.первоеКопаниеЖдёт = true;
        н.окноШахтыОткрылосьМс = 0L;
        н.вернулсяВИгру = false;
        н.первоеКопаниеЖдётСМс = System.currentTimeMillis();
        н.изменено();
    }

    public static boolean первоеКопаниеМожно() {
        WorldSkills н = WorldSkills.get();
        if (!н.первоеКопаниеЖдёт) {
            return true;
        }

        long сейчас = System.currentTimeMillis();
        if (н.первоеКопаниеЖдётСМс == 0L) {
            н.первоеКопаниеЖдётСМс = сейчас;
        }

        return н.окноШахтыОткрылосьМс <= 0L ? сейчас - н.первоеКопаниеЖдётСМс >= 120000L : н.вернулсяВИгру || сейчас - н.окноШахтыОткрылосьМс >= 30000L;
    }

    public static synchronized void первоеКопаниеБыло() {
        WorldSkills н = WorldSkills.get();
        if (н.первоеКопаниеЖдёт) {
            н.первоеКопаниеЖдёт = false;
            н.изменено();
        }
    }

    public static void окноШахтыОткрылось() {
        WorldSkills н = WorldSkills.get();
        if (н != null && н.первоеКопаниеЖдёт) {
            н.окноШахтыОткрылосьМс = System.currentTimeMillis();
            н.вернулсяВИгру = false;
        }
    }

    public static void вИгре() {
        WorldSkills н = WorldSkills.get();
        if (н != null && н.первоеКопаниеЖдёт && н.окноШахтыОткрылосьМс > 0L && !н.вернулсяВИгру) {
            н.вернулсяВИгру = true;
        }
    }

    public static synchronized void показатьКирку() {
        WorldSkills н = WorldSkills.get();
        if (!н.киркаШахтыПоказана) {
            н.киркаШахтыПоказана = true;
            н.изменено();
        }
    }

    public static long вместеВШахте() {
        return Math.max(0L, WorldSkills.get().вместеВШахте);
    }

    public static synchronized long плюсВместе(long тиков) {
        WorldSkills н = WorldSkills.get();
        н.вместеВШахте = Math.max(0L, н.вместеВШахте) + тиков;
        н.изменено();
        return н.вместеВШахте;
    }

    public static synchronized void вместеСтало(long тиков) {
        WorldSkills н = WorldSkills.get();
        н.вместеВШахте = Math.max(0L, тиков);
        н.изменено();
    }

    public static List<String> рудыУчёбы() {
        List<String> р = WorldSkills.get().рудыУчёбы;
        return р == null ? List.of() : р;
    }

    public static synchronized boolean плюсРуда(String метка) {
        WorldSkills н = WorldSkills.get();
        List<String> было = н.рудыУчёбы == null ? List.of() : н.рудыУчёбы;
        if (было.contains(метка)) {
            return false;
        }

        List<String> стало = new ArrayList<>(было);
        стало.add(метка);
        н.рудыУчёбы = List.copyOf(стало);
        н.изменено();
        return true;
    }

    public static boolean первыйУголь() {
        return WorldSkills.get().первыйУголь;
    }

    public static synchronized void первыйУгольСказан() {
        WorldSkills н = WorldSkills.get();
        н.первыйУголь = true;
        н.изменено();
    }

    public static boolean первоеЖелезо() {
        return WorldSkills.get().первоеЖелезо;
    }

    public static synchronized void первоеЖелезоСказано() {
        WorldSkills н = WorldSkills.get();
        н.первоеЖелезо = true;
        н.изменено();
    }

    public static boolean первыйЛазурит() {
        return WorldSkills.get().первыйЛазурит;
    }

    public static synchronized void первыйЛазуритСказан() {
        WorldSkills н = WorldSkills.get();
        н.первыйЛазурит = true;
        н.изменено();
    }

    public static synchronized void первыеРуды(boolean железоБыло, boolean лазуритБыл) {
        WorldSkills н = WorldSkills.get();
        н.первоеЖелезо = железоБыло;
        н.первыйЛазурит = лазуритБыл;
        н.изменено();
    }

    public static boolean перваяБыла(String руда) {
        return WorldSkills.get().первыеРуды.contains(руда);
    }

    public static synchronized void перваяСказана(String руда) {
        WorldSkills н = WorldSkills.get();
        if (!н.первыеРуды.contains(руда)) {
            List<String> стало = new ArrayList<>(н.первыеРуды);
            стало.add(руда);
            н.первыеРуды = List.copyOf(стало);
            н.изменено();
        }
    }

    public static synchronized void первыеБыли(Collection<String> были) {
        WorldSkills н = WorldSkills.get();
        н.первыеРуды = List.copyOf(были);
        н.изменено();
    }

    public static int удача() {
        return взят("удача3") ? 3 : (взят("удача2") ? 2 : (взят("удача1") ? 1 : 0));
    }
}
