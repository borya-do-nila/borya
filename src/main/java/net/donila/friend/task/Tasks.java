package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.nodes.built.Built;

public final class Tasks {
    private static final int BROKEN_TICKS = 600;
    static final Set<String> ВЫКЛЮЧЕНЫ = Set.of("Поесть");
    private final List<Task> all;
    private Task current;
    private Task вытесняет;
    private int broken;

    private Tasks(List<Task> tasks) {
        this.all = new ArrayList<>(tasks);
        this.all.sort(Comparator.comparingInt(Task::rank).reversed());
    }

    public static Tasks forBorya() {
        List<Task> tasks = new ArrayList<>(
            List.of(
                new Fallen(),
                new Faint(),
                new Тушится(),
                new Fight(),
                new Foe(),
                new Замурован(),
                new Разгрузиться(),
                new ДомойПешком(),
                new УчитсяКопать(),
                new ГрустьОКирке(),
                new НоваяКирка(),
                new РудуТебе(),
                new ПослеСна(),
                new Уступает(),
                new Цветок(),
                new ПоказываетРуду(),
                new ПодбираетРуду(),
                new Добывает(),
                new Прислушивается(),
                new ОтдаётРуду(),
                new Разглядывает(),
                new ИграетСКристаллами(),
                new Ягоды(),
                new ДержитРыбу(),
                new ЗаПодарком(),
                new Получил(),
                new Вернуть(),
                new Инструмент(),
                new ДержитЦенное(),
                new Поесть(),
                new ПроситКусочек(),
                new ПроситсяВШахту(),
                new ПроситсяДнём(),
                new ПроситсяНочью(),
                new Follow(),
                new Boom(),
                new Ashore(),
                new Fear(),
                new Sleep(),
                new Pickup(),
                new BedCarry(),
                new Grumble(),
                new Tell(),
                new Hide(),
                new Wood(),
                new СамВШахту(),
                new Afar(),
                new Разобрать(),
                new Разгрузка(),
                new РудаВСундук(),
                new ЗаСаженцами(),
                new СажаетРощу(),
                new СаженцыВСундук(),
                new КопаетКамень(),
                new Блоки(),
                new ДелаетВещи(),
                new HomeIdle(),
                new УВхода(),
                new NothingToDo()
            )
        );

        for (Task нарисованное : Built.all()) {
            if (!ВЫКЛЮЧЕНЫ.contains(нарисованное.name())) {
                tasks.add(нарисованное);
            }
        }

        return new Tasks(tasks);
    }

    public boolean безДела() {
        return this.current == null
            || this.current instanceof Follow
            || this.current instanceof NothingToDo
            || this.current instanceof HomeIdle
            || this.current instanceof УВхода
            || this.current instanceof Блоки;
    }

    public boolean стоитЗаТобой(BoryaEntity who) {
        return this.current instanceof Follow за && за.стоитРядом(who);
    }

    public boolean ведётВТоннеле(BoryaEntity who) {
        return this.current instanceof Follow за && за.ведётВТоннеле(who);
    }

    public boolean заТобой() {
        return this.current instanceof Follow;
    }

    public Task current() {
        return this.current;
    }

    public Task вытесняет() {
        return this.вытесняет;
    }

    public String откуда() {
        if (this.current == null) {
            return null;
        }

        String где = this.current.откуда();
        return где != null ? где : this.current.getClass().getSimpleName() + ".claims";
    }

    public String now() {
        if (this.current == null) {
            return "—";
        }

        String doing = this.current.doing();
        return doing.isEmpty() ? this.current.name() : this.current.name() + " · " + doing;
    }

    public void tick(BoryaEntity who) {
        if (this.broken > 0) {
            this.broken--;
        } else {
            try {
                this.step(who);
            } catch (RuntimeException fault) {
                this.fault(who, fault);
            }
        }
    }

    private void step(BoryaEntity who) {
        if (who.ordered()) {
            this.drop(who, "приказ человека", true);
        } else if (who.fleeing()) {
            this.drop(who, "жар — отходит", true);
        } else if (who.выбирается()) {
            this.drop(who, "застрял — выбирается", true);
        } else {
            Task ended = null;
            if (this.current != null && this.current.done(who)) {
                ended = this.current;
                this.drop(who, "кончилось само", false);
                who.освободился();
            }

            for (Task task : this.all) {
                if (this.current != null && task.rank() <= this.current.rank()) {
                    break;
                }

                if (task != ended && task.claims(who)) {
                    if (this.current != null && this.current.держит(who) && task.rank() < 60) {
                        break;
                    }

                    this.вытесняет = task;

                    try {
                        this.drop(who, "важнее «" + task.name() + "»", true);
                    } finally {
                        this.вытесняет = null;
                    }

                    this.current = task;
                    McFriend.LOGGER.info("Боря: взялся за «{}»", task.name());
                    task.begin(who);
                    break;
                }
            }

            if (this.current != null) {
                this.current.tick(who);
            }
        }
    }

    public void прервать(BoryaEntity who, String why) {
        try {
            this.drop(who, why, true);
        } catch (RuntimeException fault) {
            this.fault(who, fault);
        }
    }

    private void drop(BoryaEntity who, String why, boolean прервали) {
        if (this.current != null) {
            Task was = this.current;
            this.current = null;
            McFriend.LOGGER.info("Боря: бросил «{}» — {}", was.name(), why);
            if (прервали && (!(was instanceof Foe) || !(this.вытесняет instanceof Fight))) {
                who.bubble().оборвать(was);
            }

            was.end(who);
        }
    }

    private void fault(BoryaEntity who, RuntimeException fault) {
        Task was = this.current;
        this.current = null;
        this.broken = 600;
        McFriend.LOGGER.error("Боря: ДЕЛО УПАЛО{} — дела стоят {} с", was == null ? "" : " в «" + was.name() + "»", 30, fault);
        if (was != null) {
            who.bubble().оборвать(was);

            try {
                was.end(who);
            } catch (RuntimeException again) {
                McFriend.LOGGER.error("Боря: и убрать за делом не вышло", again);
            }
        }
    }
}
