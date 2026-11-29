package net.donila.friend.task;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

public final class ЗаСаженцами implements Task {
    static final int RANK = 1;
    public static final String ИМЯ = "собирает саженцы";
    static final int СМОТРЕТЬ_КАЖДЫЕ = 40;
    static final int СОБИРАТЬ = 1200;
    static final int ЕЩЁ_ДЕРЕВО = 600;
    static final int СОБИРАТЬ_ДОЛЬШЕ = 3600;
    private List<Роща.Срубленное> решено = List.of();
    private List<Роща.Срубленное> цель = List.of();
    private ЗаСаженцами.Шаг шаг = ЗаСаженцами.Шаг.СОБИРАТЬ;
    private long смотрелВ = -4611686018427387904L;
    private boolean кончил;
    private int начал;
    private int собирать;
    private final Посылка посылка = new Посылка();
    private final Сажалка сажалка = new Сажалка();
    private final ИзРощиДомой домой = new ИзРощиДомой();

    @Override
    public String name() {
        return switch (this.шаг) {
            case САЖАТЬ -> "сажает рощу";
            case ДОМОЙ -> "идёт домой";
            default -> "собирает саженцы";
        };
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) {
            return !this.кончил;
        }

        if (who.level() instanceof ServerLevel мир && Роща.свободен(who)) {
            long сейчас = мир.getGameTime();
            if (сейчас - this.смотрелВ < 40L) {
                return !this.решено.isEmpty();
            }

            this.смотрелВ = сейчас;
            this.решено = List.of();
            HomeMemory.Дом дом = who.дом().дом();
            if (дом != null && Роща.можноИдти(мир, who) && Роща.сундукСМестом(мир, who, дом) != null) {
                List<Роща.Срубленное> к = who.роща().заход(мир, who);
                if (к.stream().anyMatch(с -> Роща.льёт(мир, с.низ()))) {
                    return false;
                }

                this.решено = к;
                return !this.решено.isEmpty();
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.цель = this.решено;
        this.решено = List.of();
        this.кончил = this.цель.isEmpty();
        this.шаг = ЗаСаженцами.Шаг.СОБИРАТЬ;
        this.начал = who.tickCount;
        this.собирать = Math.min(3600, 1200 + Math.max(0, this.цель.size() - 1) * 600);
        this.посылка.сброс();
        this.сажалка.сброс();
        if (!this.кончил && who.level() instanceof ServerLevel мир) {
            who.роща().отпустить();
            var var5 = this.цель.stream().map(Роща.Срубленное::рамка).toList();
            who.хочу(
                "собирает саженцы",
                e -> var5.stream().anyMatch(р -> р.contains(e.position())) && Wood.упавшееСДерева(e.getItem()) && !(e.getOwner() instanceof Player),
                мир.getGameTime() + this.собирать + 200L
            );
            boolean ещёРаз = this.цель.stream().allMatch(с -> с.заходов() > 0);
            McFriend.LOGGER
                .info(
                    "Боря: роща — иду за саженцами к деревьям ({}): {}{}{}",
                    this.цель.size(),
                    this.цель.stream().map(с -> с.низ().toShortString()).collect(Collectors.joining("; ")),
                    ещёРаз ? ", ещё раз: нападало после" : "",
                    this.цель.stream().anyMatch(Роща.Срубленное::вРоще) ? " (есть в роще)" : ""
                );
            if (!ещёРаз && Роща.тыРядом(who)) {
                Remark.сказать(who, Lines.САЖЕНЦЫ_ИДУ, this, who.роща().метки());
            }
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.кончил && who.level() instanceof ServerLevel мир) {
            switch (this.шаг) {
                case САЖАТЬ:
                    if (this.сажалка.тик(мир, who, who.роща())) {
                        McFriend.LOGGER.info("Боря: роща — посадил у срубленного {}, саженцев с собой {}", this.сажалка.посадил(), Роща.вМешке(who));
                        this.дальше(мир, who);
                    }
                    break;
                case ДОМОЙ:
                    if (this.домой.тик(мир, who)) {
                        this.кончил = true;
                    }
                    break;
                default:
                    List<ItemEntity> лежит = this.цель.stream().flatMap(с -> Роща.лежит(мир, с).stream()).distinct().toList();
                    if (!лежит.isEmpty() && who.tickCount - this.начал <= this.собирать) {
                        ItemEntity ближе = лежит.stream().min(Comparator.comparingDouble(who::distanceToSqr)).orElseThrow();
                        this.посылка.к(who, ближе.blockPosition(), ближе.position(), 1.5);
                        return;
                    }

                    who.неХочу("собирает саженцы");
                    who.роща().собрал(this.цель);
                    if (this.посылка.идёт(who)) {
                        who.stop();
                    }

                    McFriend.LOGGER
                        .info(
                            "Боря: роща — собрал у деревьев ({}), саженцев с собой {}{}",
                            this.цель.size(),
                            Роща.вМешке(who),
                            лежит.isEmpty() ? "" : ", остальное не достал"
                        );
                    if (this.цель.stream().anyMatch(Роща.Срубленное::вРоще) && Роща.вМешке(who) > 0) {
                        this.сажалка.начать(мир, who, who.роща());
                        if (!this.сажалка.пусто()) {
                            this.шаг = ЗаСаженцами.Шаг.САЖАТЬ;
                            return;
                        }
                    }

                    this.дальше(мир, who);
            }
        }
    }

    private void дальше(ServerLevel мир, BoryaEntity who) {
        if (Роща.вМешке(who) > 0) {
            who.роща().держать(мир.getGameTime());
            this.кончил = true;
        } else if (this.шаг == ЗаСаженцами.Шаг.САЖАТЬ && !who.запасБлоков().уСвоегоДома(who)) {
            this.шаг = ЗаСаженцами.Шаг.ДОМОЙ;
            this.домой.начать(who);
        } else {
            this.кончил = true;
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        if (!(!this.кончил && who.level() instanceof ServerLevel мир)) {
            return true;
        } else {
            return this.шаг == ЗаСаженцами.Шаг.ДОМОЙ ? false : Роща.пораБросить(мир, who) || Роща.льёт(мир, who.blockPosition());
        }
    }

    @Override
    public void end(BoryaEntity who) {
        who.неХочу("собирает саженцы");
        if (this.посылка.идёт(who)) {
            who.stop();
        }

        this.сажалка.стоп(who);
        this.сажалка.сброс();
        this.домой.стоп(who);
        if (who.level() instanceof ServerLevel мир) {
            if (!this.кончил && Роща.льёт(мир, who.blockPosition())) {
                who.роща().держать(мир.getGameTime());
            }

            this.смотрелВ = мир.getGameTime();
        }

        this.цель = List.of();
        this.шаг = ЗаСаженцами.Шаг.СОБИРАТЬ;
        this.кончил = false;
    }

    @Override
    public String doing() {
        return switch (this.шаг) {
            case САЖАТЬ -> "сажает у срубленного";
            case ДОМОЙ -> "домой";
            default -> this.цель.isEmpty() ? "" : "к деревьям " + this.цель.size();
        };
    }

    private enum Шаг {
        СОБИРАТЬ,
        САЖАТЬ,
        ДОМОЙ;
    }
}
