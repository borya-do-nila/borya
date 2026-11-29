package net.donila.friend.diary;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;

public final class Trifles {
    public static final String СОБЫТИЕ = "мелочи";
    public static final long ПОТОЛОК = 6000L;
    public static final long НЕ_КОРОЧЕ = 600L;
    static final int НЕ_МЕНЬШЕ = 20;
    private final Map<String, Trifles.Кусок> куски = new LinkedHashMap<>();
    private long начало = -1L;
    private long тиков;
    private String глава = "";

    public long начало() {
        return this.начало;
    }

    public String глава() {
        return this.глава;
    }

    void тик(long сейчас, String что, String про, String глава) {
        if (this.начало < 0L) {
            this.начало = сейчас;
        }

        Trifles.Кусок кусок = this.куски.computeIfAbsent(что, новый -> new Trifles.Кусок());
        кусок.тиков++;
        if (про != null && !про.isEmpty()) {
            кусок.про.add(про);
        }

        this.тиков++;
        this.глава = глава == null ? "" : глава;
    }

    String сжать() {
        List<String> части = new ArrayList<>();

        for (Entry<String, Trifles.Кусок> одна : this.куски.entrySet()) {
            if (одна.getValue().тиков >= 20) {
                Set<String> про = одна.getValue().про;
                части.add(про.isEmpty() ? одна.getKey() : одна.getKey() + ": " + String.join(", ", про));
            }
        }

        long было = this.тиков;
        this.куски.clear();
        this.начало = -1L;
        this.тиков = 0L;
        return было >= 600L && !части.isEmpty() ? сколько(было) + " — " + String.join("; ", части) : null;
    }

    private static String сколько(long тиков) {
        long минут = Math.round(тиков / 1200.0);
        return минут < 1L ? тиков / 20L + " с" : минут + " мин";
    }

    private static final class Кусок {
        int тиков;
        final Set<String> про = new LinkedHashSet<>();
    }
}
