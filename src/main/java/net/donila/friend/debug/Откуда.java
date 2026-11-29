package net.donila.friend.debug;

import java.util.Set;
import java.util.stream.Collectors;

public final class Откуда {
    private static final Set<String> МИМО = Set.of(
        "net.donila.friend.debug.Откуда",
        "net.donila.friend.talk.Bubble",
        "net.donila.friend.talk.Remark",
        "net.donila.friend.face.Eyes",
        "net.donila.friend.task.Gaze"
    );
    private static final Set<String> МИМО_МЕТОДЫ = Set.of("наШаг");
    private static final StackWalker ХОДОК = StackWalker.getInstance();

    private Откуда() {
    }

    public static String где() {
        return где(Откуда.class);
    }

    public static String где(Class<?> мимо) {
        if (!ActionLog.пишет()) {
            return null;
        }

        String ещё = мимо.getName();
        return ХОДОК.walk(
            кадры -> кадры.filter(к -> !МИМО.contains(к.getClassName()) && !МИМО_МЕТОДЫ.contains(к.getMethodName()) && !к.getClassName().equals(ещё))
                .limit(2L)
                .map(к -> файл(к.getClassName()) + ":" + к.getLineNumber() + " " + к.getMethodName())
                .collect(Collectors.joining(" ← "))
        );
    }

    private static String файл(String класс) {
        String имя = класс.substring(класс.lastIndexOf(46) + 1);
        int вложен = имя.indexOf(36);
        return (вложен > 0 ? имя.substring(0, вложен) : имя) + ".java";
    }
}
