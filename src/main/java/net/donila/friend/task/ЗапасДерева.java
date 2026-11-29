package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class ЗапасДерева {
    static final int СЧИТАТЬ = 20;
    static final long НЕТ_ДЕРЕВЬЕВ = 12000L;
    private final List<ДеревянныеВещи.Заказ> нужны = new ArrayList<>();
    private long камняНетДо = -1L;
    static final long НЕТ_КАМНЯ = 12000L;
    private boolean камняПросил;
    private int копатьКамня;
    private boolean камняРядом;
    private BlockPos лесенка;
    private Direction лесенкаКуда = Direction.NORTH;
    private int лесенкаГлубже;
    final List<BlockPos> безКамня = new ArrayList<>();
    private Player тыСтоишь;
    private Vec3 тыГде;
    private long тыСтоишьС;
    private Vec3 рядомПустоГде;
    private BoryaEntity.Подобрал видел;
    private long нетДеревьевДо = -1L;
    private boolean просилДерево;
    private BlockPos уличныйВерстак;
    String вопрос = "";
    String ответ = "";
    public static final String ВЕРСТАК = "верстак";
    public static final String ПОКАЖУ = "покажу";
    public static final String ГДЕ_ХОЧЕШЬ = "где хочешь";
    private UUID показывает;
    private BlockPos показано;
    private int вОкне;
    private int перемен;
    private boolean делатьРядом;
    private static final double ТЫ_РЯДОМ = 16.0;

    public boolean камняНет(ServerLevel мир) {
        return мир.getGameTime() < this.камняНетДо;
    }

    public void камняНетРядом(ServerLevel мир) {
        this.камняНетДо = мир.getGameTime() + 12000L;
        McFriend.LOGGER.info("Боря: добыча — камня до 64 блоков от дома нет, не ищу до {}", this.камняНетДо);
    }

    boolean камняПросил() {
        return this.камняПросил;
    }

    void попросилКамень() {
        this.камняПросил = true;
    }

    int копатьКамня() {
        return this.копатьКамня;
    }

    void копатьКамня(int сколько) {
        this.копатьКамня = Math.max(0, сколько);
    }

    boolean камняРядом() {
        return this.камняРядом;
    }

    void камняРядомПусто() {
        this.рядомПустоГде = this.тыГде;
        this.камняРядом = false;
    }

    void камняРядомХватит() {
        this.камняРядом = false;
    }

    Player тыСтоишь() {
        return this.тыСтоишь;
    }

    BlockPos лесенка() {
        return this.лесенка;
    }

    Direction лесенкаКуда() {
        return this.лесенкаКуда;
    }

    int лесенкаГлубже() {
        return this.лесенкаГлубже;
    }

    void лесенка(BlockPos верх, Direction куда, int глубже) {
        this.лесенка = верх == null ? null : верх.immutable();
        this.лесенкаКуда = куда;
        this.лесенкаГлубже = глубже;
    }

    public boolean ждётПоказа(UUID кто) {
        return кто != null && кто.equals(this.показывает) && this.показано == null;
    }

    public boolean показЖдёт() {
        return this.показывает != null && this.показано == null || "верстак".equals(this.вопрос) && "покажу".equals(this.ответ);
    }

    void ждатьПоказа(UUID кто) {
        this.показывает = кто;
        this.показано = null;
    }

    public void показал(BlockPos где) {
        this.показано = где.immutable();
    }

    BlockPos показано() {
        return this.показано;
    }

    void показКончен() {
        this.показывает = null;
        this.показано = null;
    }

    public List<ДеревянныеВещи.Заказ> нужны() {
        return this.нужны;
    }

    public int вещиВОкне() {
        return this.вОкне;
    }

    private static int маска(List<ДеревянныеВещи.Заказ> вещи) {
        int маска = 0;

        for (ДеревянныеВещи.Заказ в : вещи) {
            маска |= в.бит();
        }

        return маска;
    }

    public int перемен() {
        return this.перемен;
    }

    public boolean ждётОтвета() {
        return "верстак".equals(this.вопрос);
    }

    public boolean ждётТвоегоОтвета() {
        return "верстак".equals(this.вопрос) && this.ответ.isEmpty();
    }

    public void ответил(String что) {
        if (this.ждётОтвета()) {
            this.ответ = что;
        }
    }

    public boolean просит(BoryaEntity who, ItemStack s) {
        if (!this.нужны.isEmpty() && ДеревянныеВещи.добыча()) {
            for (ДеревянныеВещи.Заказ з : this.нужны) {
                if (ДеревянныеВещи.годна(з.вещь(), s)
                    && (з.ступень() == ДеревянныеВещи.Ступень.ДЕРЕВО || !ДеревянныеВещи.хуже(з.вещь(), List.of(s), з.ступень()))) {
                    return true;
                }
            }

            return ДеревянныеВещи.камень(s)
                ? ДеревянныеВещи.камняУНего(who) < ДеревянныеВещи.камняНа(ДеревянныеВещи.каменные(this.нужны))
                : ДеревянныеВещи.дерево(s) && !ДеревянныеВещи.хватит(ДеревянныеВещи.вМешке(who), this.нужны, false);
        } else {
            return false;
        }
    }

    boolean деревьевНет(ServerLevel мир) {
        return мир.getGameTime() < this.нетДеревьевДо;
    }

    public void нетДеревьев(ServerLevel мир) {
        this.нетДеревьевДо = мир.getGameTime() + 12000L;
        McFriend.LOGGER.info("Боря: добыча — деревьев нет, в поход не раньше {}", this.нетДеревьевДо);
    }

    boolean просилДерево() {
        return this.просилДерево;
    }

    void попросилДерево() {
        this.просилДерево = true;
    }

    BlockPos уличныйВерстак() {
        return this.уличныйВерстак;
    }

    void уличныйВерстак(BlockPos где) {
        this.уличныйВерстак = где == null ? null : где.immutable();
    }

    public void тик(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир) {
            List<ДеревянныеВещи.Заказ> теперь = who.tickCount % 20 == 0 ? ДеревянныеВещи.нужныВсегда(who) : null;
            if (теперь != null) {
                this.вОкне = маска(теперь);
            }

            if (!ДеревянныеВещи.добыча()) {
                this.нужны.clear();
                this.вопрос = "";
                this.ответ = "";
            } else {
                BoryaEntity.Подобрал п = who.подобрал();
                if (п != null && п != this.видел) {
                    this.видел = п;
                    this.подарок(who, п);
                    if (п.от() != null && (ДеревянныеВещи.дерево(п.что()) || ДеревянныеВещи.камень(п.что()) || ДеревянныеВещи.Вещь.из(п.что()) != null)) {
                        this.перемен++;
                    }
                }

                if (теперь != null) {
                    if (!теперь.equals(this.нужны)) {
                        McFriend.LOGGER.info("Боря: добыча — нужно {} (было {})", теперь, this.нужны);
                        this.нужны.clear();
                        this.нужны.addAll(теперь);
                        this.перемен++;
                    }

                    if (!this.деревьевНет(мир)) {
                        this.просилДерево = false;
                    }

                    if (ДеревянныеВещи.каменные(this.нужны).isEmpty()
                        || ДеревянныеВещи.камняУНего(who) >= ДеревянныеВещи.камняНа(ДеревянныеВещи.каменные(this.нужны))) {
                        this.камняПросил = false;
                        this.копатьКамня = 0;
                    }

                    this.тыСтоишь(мир, who);
                    this.камняРядом = this.считатьКамняРядом(мир, who);
                    this.делатьРядом = !this.камняРядом && this.считатьДелатьРядом(мир, who);
                }
            }
        }
    }

    boolean делатьРядом() {
        return this.делатьРядом;
    }

    private boolean считатьДелатьРядом(ServerLevel мир, BoryaEntity who) {
        if (who.дом().дом() == null
            && !this.нужны.isEmpty()
            && this.тыСтоишь != null
            && мир.getGameTime() - this.тыСтоишьС >= 60L
            && !who.ordered()
            && !who.isSleeping()
            && !who.isInWater()
            && !who.вОбмороке()
            && !who.злится()
            && !(who.distanceTo(this.тыСтоишь) > 16.0)) {
            if (who.tasks().current() instanceof Follow за && за.стоитРядом(who)) {
                List<ДеревянныеВещи.Заказ> делать = ДеревянныеВещи.сделаетИз(who, мир, this.нужны, ДеревянныеВещи.камняУНего(who));
                boolean верстак = ДеревянныеВещи.верстакВМешке(who) || ДеревянныеВещи.верстакРядом(мир, who.blockPosition()) != null;
                return !делать.isEmpty() && ДеревянныеВещи.хватит(ДеревянныеВещи.вМешке(who), делать, !верстак);
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private void тыСтоишь(ServerLevel мир, BoryaEntity who) {
        Player ты = мир.getNearestPlayer(who, 16.0);
        if (ты != null && !ты.isSpectator()) {
            if (ты != this.тыСтоишь || this.тыГде == null || ты.position().distanceTo(this.тыГде) > 1.0) {
                this.тыСтоишь = ты;
                this.тыГде = ты.position();
                this.тыСтоишьС = мир.getGameTime();
            }
        } else {
            this.тыСтоишь = null;
            this.тыГде = null;
        }
    }

    private boolean считатьКамняРядом(ServerLevel мир, BoryaEntity who) {
        if (who.дом().дом() != null
            || this.тыСтоишь == null
            || мир.getGameTime() - this.тыСтоишьС < 60L
            || this.тыГде == this.рядомПустоГде
            || who.запасБлоков().отпущен()) {
            return false;
        } else if (who.ordered()
            || who.isSleeping()
            || who.isInWater()
            || who.вОбмороке()
            || who.злится()
            || who.distanceTo(this.тыСтоишь) > 16.0
            || Кирка.ступеньКирки() < 1
            || !who.естьКирка()) {
            return false;
        } else if (ЗапасБлоков.днём(мир)
            && !Sleep.тыЛёг(мир, who)
            && !(who.meters().value("энергия") < 5.0)
            && (!мир.isRaining() || !мир.isRainingAt(this.тыСтоишь.blockPosition().above()))) {
            Task дело = who.tasks().current();
            return дело == null || дело instanceof NothingToDo || дело instanceof КопаетКамень || дело instanceof Follow за && за.стоитРядом(who)
                ? !ДеревянныеВещи.ждутКамня(this.нужны, ДеревянныеВещи.камняУНего(who)).isEmpty()
                : false;
        } else {
            return false;
        }
    }

    private void подарок(BoryaEntity who, BoryaEntity.Подобрал п) {
        if (п.от() != null && !this.нужны.isEmpty()) {
            if (ДеревянныеВещи.камень(п.что())) {
                if (камняНеХватало(who, п, this.нужны)) {
                    who.ответить(Lines.КАМЕНЬ_СПАСИБО, п.от());
                }

                McFriend.LOGGER
                    .info("Боря: добыча — ты дал камня {} {}, у меня теперь {}", п.что().getCount(), п.что().getItem(), ДеревянныеВещи.камняУНего(who));
            } else if (ДеревянныеВещи.дерево(п.что())) {
                ДеревянныеВещи.Дерево сейчас = ДеревянныеВещи.вМешке(who);
                int было = Math.max(0, сейчас.вДосках() - вДосках(п.что()));
                if (было < ДеревянныеВещи.досокНа(this.нужны, false, сейчас.палок())) {
                    who.ответить(Lines.ИНСТР_СПАСИБО, п.от());
                }

                McFriend.LOGGER.info("Боря: добыча — ты дал {} {}, досок было {}", п.что().getCount(), п.что().getItem(), было);
            }
        }
    }

    static boolean камняНеХватало(BoryaEntity who, BoryaEntity.Подобрал п, List<ДеревянныеВещи.Заказ> нужны) {
        if (ДеревянныеВещи.добыча() && ДеревянныеВещи.камень(п.что())) {
            int было = Math.max(0, ДеревянныеВещи.камняУНего(who) - п.что().getCount());
            return было < ДеревянныеВещи.камняНа(ДеревянныеВещи.каменные(нужны));
        } else {
            return false;
        }
    }

    private static int вДосках(ItemStack s) {
        if (ДеревянныеВещи.бревно(s)) {
            return s.getCount() * 4;
        } else {
            return ДеревянныеВещи.доска(s) ? s.getCount() : 0;
        }
    }

    public void сохранить(CompoundTag t) {
        t.putLong("ДеревоНетДо", this.нетДеревьевДо);
        t.putBoolean("ДеревоПросил", this.просилДерево);
        if (this.уличныйВерстак != null) {
            t.putLong("ДеревоУличныйВерстак", this.уличныйВерстак.asLong());
        }

        t.putLong("КаменьНетДо", this.камняНетДо);
        t.putBoolean("КаменьПросил", this.камняПросил);
        if (this.лесенка != null) {
            t.putLong("КаменьЛесенка", this.лесенка.asLong());
            t.putInt("КаменьЛесенкаКуда", this.лесенкаКуда.get2DDataValue());
            t.putInt("КаменьЛесенкаГлубже", this.лесенкаГлубже);
        }
    }

    public void прочитать(CompoundTag t, long сейчас) {
        this.нетДеревьевДо = t.contains("ДеревоНетДо") ? Math.min(t.getLong("ДеревоНетДо"), сейчас + 12000L) : -1L;
        this.просилДерево = t.getBoolean("ДеревоПросил");
        this.уличныйВерстак = t.contains("ДеревоУличныйВерстак") ? BlockPos.of(t.getLong("ДеревоУличныйВерстак")) : null;
        this.камняНетДо = t.contains("КаменьНетДо") ? Math.min(t.getLong("КаменьНетДо"), сейчас + 12000L) : -1L;
        this.камняПросил = t.getBoolean("КаменьПросил");
        this.лесенка = t.contains("КаменьЛесенка") ? BlockPos.of(t.getLong("КаменьЛесенка")) : null;
        this.лесенкаКуда = Direction.from2DDataValue(t.getInt("КаменьЛесенкаКуда"));
        this.лесенкаГлубже = t.getInt("КаменьЛесенкаГлубже");
    }
}
