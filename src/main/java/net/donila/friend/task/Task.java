package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

public interface Task {
    String name();

    int rank();

    boolean claims(BoryaEntity var1);

    void begin(BoryaEntity var1);

    void tick(BoryaEntity var1);

    void end(BoryaEntity var1);

    boolean done(BoryaEntity var1);

    default String doing() {
        return "";
    }

    default String откуда() {
        return null;
    }

    default boolean держит(BoryaEntity who) {
        return false;
    }
}
