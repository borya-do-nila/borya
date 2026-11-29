package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.food.Food;
import net.donila.friend.meter.Meter;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class Голод {
    static final long ПРОСИТ_НЕ_ЧАЩЕ = 6000L;
    static final long ЖДАЛ_ДОЛЬШЕ = 2400L;
    public static final String ЖДАЛ_БЫСТРО = "голод_ждал_быстро";
    static final long ЖДАЛ_БЫСТРО_ТИКОВ = 400L;
    public static final String ПРОСИТ_БЫСТРО = "голод_просит_быстро";
    static final long ПРОСИТ_БЫСТРО_ТИКОВ = 500L;
    private long безТебяС = -1L;
    private boolean ждалТебя;
    public static final double СОВСЕМ = 2.0;
    static final int ТЕРЯЕТ_КАЖДЫЕ = 80;
    public static final String БЕЗ_ОБХОДА = "голод_без_обхода";
    public static final String БЕЗ_ЖРЕБИЯ = "голод_без_жребия";
    private long просилВ = -1L;
    private boolean сообщил;
    private boolean голоден;
    private boolean сразуПросит;
    private boolean ушёлСКнопки;
    private boolean поелСКнопки;
    private long обошёлВ = -1L;
    static final long ОБХОД_НЕ_ЧАЩЕ = 6000L;
    static final double ПОЕЛ_РЯДОМ = 8.0;
    private boolean некуда;
    private UUID ждётОт;
    private boolean ответилНет;
    private UUID кусочекОт;
    private long кусочекВ = -4611686018427387904L;
    private BoryaEntity.Подобрал кусочекДали;
    static final long КУСОЧЕК_ЖДЁТ = 600L;
    static final long КУСОЧЕК_НЕ_ЧАЩЕ = 1200L;
    private long виделДо = Long.MIN_VALUE;
    static final double ПОЛОСКА = 10.0;

    public void tick(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир) {
            BoryaEntity.Подобрал подобрал = who.подобрал();
            if (подобрал != null && подобрал.когда() > this.виделДо) {
                List<BoryaEntity.Подобрал> новое = new ArrayList<>();

                for (BoryaEntity.Подобрал п : who.подобрано()) {
                    if (п.когда() > this.виделДо) {
                        новое.add(п);
                    }
                }

                this.виделДо = подобрал.когда();
                this.дали(who, новое, мир.getGameTime());
            }

            double сыт = who.meters().value("сытость");
            Meter сытость = who.meters().get("сытость");
            if (сытость != null) {
                сытость.speed(who.isSleeping() ? 0.5 : 1.0);
            }

            if (сыт < 5.0) {
                if (!this.голоден) {
                    this.голоден = true;
                    this.сразуПросит = !who.getTags().contains("голод_без_жребия") && who.getRandom().nextInt(10) == 0;
                    this.поелСКнопки = false;
                }

                if (who.tickCount % 20 == 0) {
                    this.безТебя(who, мир);
                }
            } else {
                this.голоден = false;
                this.сразуПросит = false;
                this.обошёлВ = -1L;
                this.некуда = false;
                this.безТебяС = -1L;
                this.ждалТебя = false;
            }

            if (сыт >= 2.0) {
                this.сообщил = false;
            } else if (!this.сообщил && this.некуда && !who.погиб() && Поесть.выбрать(who, сыт).isEmpty() && !(who.tasks().current() instanceof Поесть)) {
                this.сообщил = true;
                McFriend.LOGGER.info("Боря: голоден, сытость {}, еды не достать — в чат", String.format(Locale.ROOT, "%.1f", сыт));

                for (ServerPlayer ты : мир.getServer().getPlayerList().getPlayers()) {
                    ты.displayClientMessage(Component.translatable("mcfriend.hungry").withStyle(ChatFormatting.RED), false);
                }
            }

            if (сыт <= 0.0 && who.isAlive() && !who.погиб() && !who.isSleeping() && who.getHealth() > 1.0F && who.tickCount % 80 == 0) {
                who.hurt(who.damageSources().starve(), Math.min(1.0F, who.getHealth() - 1.0F));
            }

            if (this.поелСКнопки && !(who.tasks().current() instanceof Поесть)) {
                if (!who.switched("ходить за мной")) {
                    this.поелСКнопки = false;
                } else {
                    Player ты = мир.getNearestPlayer(who.getX(), who.getY(), who.getZ(), 8.0, кто -> !кто.isSpectator() && кто.isAlive());
                    if (ты != null && who.hasLineOfSight(ты)) {
                        this.поелСКнопки = false;
                        Remark.сказать(who, Lines.ЕДА_ПОЕЛ, null);
                    }
                }
            }
        }
    }

    private void дали(BoryaEntity who, List<BoryaEntity.Подобрал> новое, long сейчас) {
        Player от = null;
        List<BoryaEntity.Подобрал> еда = new ArrayList<>();

        for (BoryaEntity.Подобрал п : новое) {
            if (п.от() != null && !п.от().isSpectator() && Поесть.можноИзРук(п.что()) && (от == null || п.от() == от)) {
                if (who.рыба().дело(п)) {
                    McFriend.LOGGER.info("Боря: {} — рыба в минуту после «сколько дашь рыбы», про еду молчу", п.что().getHoverName().getString());
                } else {
                    от = п.от();
                    еда.add(п);
                }
            }
        }

        if (!еда.isEmpty() && this.ждётОт == null && !(who.tasks().current() instanceof Поесть поесть && поесть.просит())) {
            BoryaEntity.Подобрал первая = еда.get(0);
            if (this.кусочекОт != null && this.кусочекОт.equals(от.getUUID()) && первая.когда() - this.кусочекВ <= 600L) {
                this.кусочекОт = null;
                this.кусочекДали = первая;
                McFriend.LOGGER.info("Боря: ты дал {} на «дашь откусить?» — съем сразу и спасибо", первая.что().getHoverName().getString());
            } else {
                StringBuilder что = new StringBuilder();
                double прибыло = 0.0;

                for (BoryaEntity.Подобрал п : еда) {
                    что.append(что.isEmpty() ? "" : ", ").append(п.что().getCount()).append(' ').append(п.что().getHoverName().getString());
                    if (Поесть.можноСамому(п.что())) {
                        прибыло += Food.restores(п.что()) * п.что().getCount();
                    }
                }

                if (!who.злится() && !who.isSleeping() && !who.вОбмороке() && !Foe.рядомОпасно(who)) {
                    double было = Поесть.запас(who) - прибыло;
                    if (было < 10.0) {
                        who.ответить(Lines.ЕДА_БЕЗ_ПРОСЬБЫ, от);
                    } else if (было >= 30.0) {
                        who.ответить(Lines.ЕДА_БЕЗ_ПРОСЬБЫ_МНОГО, от);
                    }

                    McFriend.LOGGER
                        .info(
                            "Боря: ты дал {} без просьбы, еды у меня было на {} — {}",
                            что,
                            String.format(Locale.ROOT, "%.1f", было),
                            было < 10.0 ? "спасибо" : (было >= 30.0 ? "и так много" : "молча")
                        );
                } else {
                    McFriend.LOGGER.info("Боря: ты дал {} без просьбы — не до того, молча", что);
                }
            }
        }
    }

    boolean кусочекЖдёт(long сейчас) {
        return this.кусочекОт != null && сейчас - this.кусочекВ <= 600L;
    }

    boolean можноКусочек(long сейчас) {
        return сейчас - this.кусочекВ >= 1200L;
    }

    void кусочек(UUID кому, long сейчас) {
        this.кусочекОт = кому;
        this.кусочекВ = сейчас;
    }

    BoryaEntity.Подобрал кусочекДали() {
        return this.кусочекДали;
    }

    BoryaEntity.Подобрал взятьКусочек() {
        BoryaEntity.Подобрал п = this.кусочекДали;
        this.кусочекДали = null;
        return п;
    }

    boolean можноПросить(BoryaEntity who, long сейчас) {
        return this.просилВ < 0L || сейчас - this.просилВ >= (who.getTags().contains("голод_просит_быстро") ? 500L : 6000L);
    }

    private void безТебя(BoryaEntity who, ServerLevel мир) {
        long сейчас = мир.getGameTime();
        if (Поесть.рядом(who, мир) == null) {
            if (this.безТебяС < 0L) {
                this.безТебяС = сейчас;
            }
        } else {
            if (this.ждалБы(who, сейчас)) {
                this.ждалТебя = true;
                McFriend.LOGGER.info("Боря: голоден, тебя не было {} с, ты вернулся — попрошу «наконец-то!»", (сейчас - this.безТебяС) / 20L);
                безВышел(who);
            }

            this.безТебяС = -1L;
        }
    }

    private static void безВышел(BoryaEntity who) {
        if (Lines.ШАХТА_ВЫШЕЛ.equals(who.скажуКогдаПодойдёшь())) {
            who.скажуКогдаПодойдёшь(null, null, 0L);
        }
    }

    boolean ждалБы(BoryaEntity who, long сейчас) {
        return this.голоден && this.безТебяС >= 0L && сейчас - this.безТебяС >= (who.getTags().contains("голод_ждал_быстро") ? 400L : 2400L);
    }

    boolean ждалТебя() {
        return this.ждалТебя;
    }

    void дождался(BoryaEntity who) {
        this.ждалТебя = false;
        this.безТебяС = -1L;
        безВышел(who);
    }

    void непросил() {
        this.просилВ = -1L;
    }

    void попросил(long сейчас) {
        this.просилВ = сейчас;
    }

    boolean сразуПросит() {
        return this.сразуПросит;
    }

    void некуда(boolean некуда) {
        this.некуда = некуда;
    }

    public boolean ждётОтвета() {
        return this.ждётОт != null;
    }

    public void ответНет(Player ты) {
        if (this.ждётОт != null && this.ждётОт.equals(ты.getUUID())) {
            this.ответилНет = true;
        }
    }

    void ждать(UUID кого) {
        this.ждётОт = кого;
        this.ответилНет = false;
    }

    void неЖдать() {
        this.ждётОт = null;
        this.ответилНет = false;
    }

    boolean ответилНет() {
        return this.ответилНет;
    }

    boolean ушёлСКнопки() {
        return this.ушёлСКнопки;
    }

    void ушёлСКнопки(boolean ушёл) {
        this.ушёлСКнопки = ушёл;
    }

    void поелСКнопки(boolean поел) {
        this.поелСКнопки = поел;
    }

    boolean обошёлНедавно(long сейчас) {
        return this.обошёлВ >= 0L && сейчас - this.обошёлВ < 6000L;
    }

    void обошёл(long сейчас) {
        this.обошёлВ = сейчас;
    }

    public void save(CompoundTag tag) {
        tag.putLong("ГолодПросилВ", this.просилВ);
        tag.putBoolean("ГолодСообщил", this.сообщил);
        tag.putLong("ГолодБезТебяС", this.безТебяС);
        tag.putBoolean("ГолодЖдалТебя", this.ждалТебя);
    }

    public void load(CompoundTag tag, long сейчас) {
        this.просилВ = tag.contains("ГолодПросилВ") ? Math.min(tag.getLong("ГолодПросилВ"), сейчас) : -1L;
        this.сообщил = tag.getBoolean("ГолодСообщил");
        this.безТебяС = tag.contains("ГолодБезТебяС") && tag.getLong("ГолодБезТебяС") >= 0L ? Math.min(tag.getLong("ГолодБезТебяС"), сейчас) : -1L;
        this.ждалТебя = tag.getBoolean("ГолодЖдалТебя");
    }
}
