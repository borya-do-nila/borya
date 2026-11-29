package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;

public final class Шахта {
    private static final int КАЖДЫЕ = 10;
    private static final int СПУСТИЛСЯ_ЧЕРЕЗ = 2;
    private static final int ВЫШЕЛ_ЧЕРЕЗ = 6;
    private static final long ПОДОЖДАТЬ = 600L;
    public static final int ГЛУБЖЕ = 15;
    public static final int ГЛУБЖЕ_ПРОСИТСЯ = 10;
    public static final int ГЛУБОКО = 20;
    private static final int ЗЕМЛЯ_НЕ_НИЖЕ = 3;
    private static final int ЗЕМЛЯ_НЕ_ВЫШЕ = 2;
    private static final double ОПОВЕСТИТЬ_БЛИЖЕ = 64.0;
    private static final double СКАЗАТЬ_БЛИЖЕ = 32.0;
    private static final long ОПОВЕЩАТЬ_НЕ_ЧАЩЕ = 1200L;
    private static final long ДОЛГО = 600L;
    private static final long ВСТРЕТИТЬ_ПОМНИТ = 24000L;
    private boolean внизу;
    private boolean онПодЗемлёй;
    private boolean онГлубоко;
    private int подряд;
    private BlockPos вход;
    private long спустилсяВ;
    private long ждатьДо = -1L;
    private boolean рядомПриСпуске;
    private boolean занятПриСпуске;
    private long прыгнутьДо = -1L;
    private long оповестилВ = -4611686018427387904L;
    private long встретитьДо = -1L;
    private boolean вместе;
    private boolean просится;
    private boolean ждётОтвета;
    private long непроситьДо = -1L;
    public static final long НЕ_ПРОСИТЬ = 6000L;
    private final СамПросится сам = new СамПросится();
    private long ждётОтветаС = -1L;
    static final long НЕ_ОТВЕТИЛ_ЗА = 400L;

    public СамПросится сам() {
        return this.сам;
    }

    public boolean заперта() {
        return this.вместе;
    }

    public boolean нельзяЗаТобой() {
        return this.внизу;
    }

    public boolean просится() {
        return this.просится && this.внизу && OpenSkills.шахта();
    }

    public boolean ждётОтвета() {
        return this.просится() && this.ждётОтвета || this.сам.ждётОтветаВШахту();
    }

    public void попросился() {
        this.ждётОтвета = true;
        this.ждётОтветаС = -1L;
    }

    public boolean ждётДолго(long сейчас) {
        if (!this.ждётОтвета) {
            return false;
        }

        if (this.ждётОтветаС < 0L) {
            this.ждётОтветаС = сейчас;
        }

        return сейчас - this.ждётОтветаС >= 400L;
    }

    public void проситьСнова() {
        this.ждётОтвета = false;
    }

    public boolean непросит(BoryaEntity who) {
        return who.level().getGameTime() < this.непроситьДо;
    }

    public void недавноОтказал(BoryaEntity who) {
        this.непроситьДо = who.level().getGameTime() + 6000L;
    }

    public void ответ(BoryaEntity who, boolean пошли) {
        if (this.сам.ждётОтветаВШахту()) {
            this.сам.ответ(who, пошли);
        } else if (this.ждётОтвета()) {
            long сейчас = who.level().getGameTime();
            this.просится = false;
            this.ждётОтвета = false;
            if (пошли) {
                this.позвал(who);
                who.flip("ходить за мной", true);
                Remark.сказать(who, Lines.ШАХТА_ПОШЛИ, null);
                McFriend.LOGGER.info("Боря: колесо — «Пошли»: иду с тобой в шахту, кнопка заперта, пока оба не выйдем");
            } else {
                this.непроситьДо = сейчас + 6000L;
                this.ждатьДо = сейчас + 600L;
                Remark.сказать(who, Lines.ШАХТА_НЕ_ВЗЯЛ, null);
                McFriend.LOGGER.info("Боря: колесо — «Нет»: поднимаюсь, жду у входа; 5 минут не прошусь");
            }
        }
    }

    public void промолчал(BoryaEntity who) {
        if (this.просится) {
            boolean сказал = Remark.сказать(who, Lines.ШАХТА_НЕ_ВЗЯЛ, null);
            this.отказ(who, "не ответил за 20 секунд", сказал ? "фраза, как на «Нет»" : "фразу сказать не вышло");
        }
    }

    public void неОтветил(BoryaEntity who, String почему) {
        this.отказ(who, почему, "молча");
    }

    private void отказ(BoryaEntity who, String почему, String как) {
        if (this.просится) {
            long сейчас = who.level().getGameTime();
            this.просится = false;
            this.ждётОтвета = false;
            this.непроситьДо = сейчас + 6000L;
            this.ждатьДо = сейчас + 600L;
            McFriend.LOGGER.info("Боря: просился — {}: как «Нет», {}; поднимаюсь, жду у входа; 5 минут не прошусь", почему, как);
        }
    }

    public void позвал(BoryaEntity who) {
        if (this.внизу && OpenSkills.шахта()) {
            this.внизу = false;
            this.вместе = true;
            this.просится = false;
            this.ждётОтвета = false;
            this.подряд = 0;
            this.ждатьДо = -1L;
            this.встретитьДо = -1L;
            this.прыгнутьДо = -1L;
            if (Lines.ШАХТА_ВЫШЕЛ.equals(who.скажуКогдаПодойдёшь())) {
                who.скажуКогдаПодойдёшь(null, null, 0L);
            }

            McFriend.LOGGER.info("Боря: ты позвал «Иди за мной», а ты уже под землёй — иду к тебе, кнопка заперта, пока оба не выйдем");
        }
    }

    public boolean тыНедоступен() {
        return this.нельзяЗаТобой() && !this.онГлубоко;
    }

    public boolean можноТуда(BoryaEntity who, BlockPos куда) {
        if (Теснота.подЗемлёй(who.level(), who.blockPosition()) && Теснота.подСталактитом(who.level(), куда)) {
            return false;
        } else if (this.онГлубоко || !(who.level() instanceof ServerLevel мир && Where.вШахте(мир, куда))) {
            return true;
        } else {
            return !this.вместе && !this.просится ? this.онПодЗемлёй && !this.ниже(куда) : true;
        }
    }

    public boolean глубоко(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир) {
            BlockPos var4 = who.blockPosition();
            if (!Where.вШахте(мир, var4)) {
                return false;
            } else {
                return this.вход != null ? this.ниже(var4, 20) : Where.нижеРельефа(мир, var4) >= 20;
            }
        } else {
            return false;
        }
    }

    private boolean ниже(BlockPos где) {
        return this.ниже(где, 15);
    }

    private boolean ниже(BlockPos где, int порог) {
        return this.вход != null && this.вход.getY() - где.getY() >= порог;
    }

    private static boolean наЗемле(ServerLevel мир, Player ты, BlockPos ноги) {
        int ниже = Where.нижеРельефа(мир, ноги);
        return ты.onGround() && ниже <= 3 && ниже >= -2 && !Where.подКрышей(мир, ноги);
    }

    public BlockPos вход() {
        return this.вход;
    }

    public boolean можноПрыгнуть(BoryaEntity who) {
        return this.прыгнутьДо >= 0L && !this.внизу && who.level().getGameTime() <= this.прыгнутьДо;
    }

    public boolean онГлубоко() {
        return this.онГлубоко;
    }

    public boolean пораДомой(BoryaEntity who) {
        return this.нельзяЗаТобой() && who.level().getGameTime() >= this.ждатьДо;
    }

    public boolean ждётУВхода(BoryaEntity who) {
        return this.нельзяЗаТобой() && this.вход != null && !who.уДома() && (who.дом().дом() == null || !this.пораДомой(who));
    }

    public boolean встретить(BoryaEntity who) {
        return this.встретитьДо >= 0L && !this.внизу && who.level().getGameTime() <= this.встретитьДо;
    }

    public void tick(BoryaEntity who) {
        if (who.tickCount % 10 == 0 && who.level() instanceof ServerLevel мир) {
            this.сам.tick(who, this.вместе);
            if (!OpenSkills.шахта() && (this.вместе || this.просится)) {
                this.вместе = false;
                this.просится = false;
                this.ждётОтвета = false;
            }

            Player ты = мир.getNearestPlayer(who.getX(), who.getY(), who.getZ(), -1.0, кто -> EntitySelector.NO_SPECTATORS.test(кто) && кто.isAlive());
            if (ты != null) {
                BlockPos ноги = ты.blockPosition();
                boolean подЗемлёй = Where.вШахте(мир, ноги) && !вДоме(who, ноги);
                BlockPos я = who.blockPosition();
                this.онПодЗемлёй = Where.вШахте(мир, я);
                this.онГлубоко = this.онПодЗемлёй && this.ниже(я);
                if (!подЗемлёй && наЗемле(мир, ты, ноги)) {
                    this.вход = ноги;
                }

                if (this.вместе) {
                    boolean оба = !подЗемлёй && (!this.онПодЗемлёй || вДоме(who, я));
                    if (!оба) {
                        this.подряд = 0;
                    } else if (++this.подряд >= 6) {
                        this.подряд = 0;
                        this.вместе = false;
                        who.заМнойОтсюда(ты.blockPosition(), мир.getGameTime());
                        McFriend.LOGGER.info("Боря: мы оба вышли из-под земли — «Иди за мной» снова можно выключить");
                    }
                } else {
                    boolean кнопка = кнопка(who);
                    int порог = OpenSkills.шахта() && !кнопка ? 10 : 15;
                    boolean глубоко = this.ниже(ноги, порог)
                        || this.вход == null && Where.нижеРельефа(мир, ноги) >= 15 && (OpenSkills.шахта() && кнопка || !this.онПодЗемлёй);
                    boolean другое = this.внизу ? !подЗемлёй : подЗемлёй && глубоко;
                    if (!другое) {
                        this.подряд = 0;
                    } else if (++this.подряд >= (this.внизу ? 6 : 2)) {
                        this.подряд = 0;
                        if (this.внизу) {
                            this.вышел(who, мир, ты);
                        } else if (OpenSkills.шахта() && кнопка) {
                            this.спустилсяВместе(ты);
                        } else {
                            this.спустился(who, мир, ты);
                        }
                    }

                    if (this.внизу && who.switched("ходить за мной")) {
                        who.flip("ходить за мной", false);
                    }

                    if (this.встретитьДо >= 0L && (мир.getGameTime() > this.встретитьДо || ты.distanceTo(who) <= 5.0)) {
                        this.встретитьДо = -1L;
                    }

                    if (this.прыгнутьДо >= 0L && (мир.getGameTime() > this.прыгнутьДо || ты.distanceTo(who) <= 60.0)) {
                        this.прыгнутьДо = -1L;
                    }
                }
            }
        }
    }

    static boolean кнопка(BoryaEntity who) {
        return who.switched("ходить за мной") || who.дрова() != null && who.дрова().заМной || who.найдиЕды() != null && who.найдиЕдыЗаМной();
    }

    private static boolean вДоме(BoryaEntity who, BlockPos ноги) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом != null && ноги.getY() >= дом.низ() - 2 && ноги.getY() <= дом.верх() + 2) {
            float[] х = дом.углыX();
            float[] з = дом.углыZ();
            if (х != null && з != null && х.length != 0 && з.length != 0) {
                float лево = Float.MAX_VALUE;
                float право = -Float.MAX_VALUE;
                float низ = Float.MAX_VALUE;
                float верх = -Float.MAX_VALUE;

                for (float к : х) {
                    лево = Math.min(лево, к);
                    право = Math.max(право, к);
                }

                for (float к : з) {
                    низ = Math.min(низ, к);
                    верх = Math.max(верх, к);
                }

                return ноги.getX() >= лево - 2.0F && ноги.getX() <= право + 2.0F && ноги.getZ() >= низ - 2.0F && ноги.getZ() <= верх + 2.0F;
            } else {
                return Math.hypot(ноги.getX() - дом.x(), ноги.getZ() - дом.z()) <= 8.0;
            }
        } else {
            return false;
        }
    }

    private void спустилсяВместе(Player ты) {
        this.вместе = true;
        this.встретитьДо = -1L;
        this.прыгнутьДо = -1L;
        McFriend.LOGGER
            .info("Боря: ты спустился под землю с «Иди за мной», {} — иду с тобой, кнопка заперта, пока оба не выйдем", ты.blockPosition().toShortString());
    }

    private void спустился(BoryaEntity who, ServerLevel мир, Player ты) {
        long сейчас = мир.getGameTime();
        double даль = ты.distanceTo(who);
        this.внизу = true;
        this.спустилсяВ = сейчас;
        this.встретитьДо = -1L;
        this.ждатьДо = даль <= 32.0 ? сейчас + 600L : -1L;
        this.рядомПриСпуске = даль <= 64.0;
        this.прыгнутьДо = -1L;
        if (Lines.ШАХТА_ВЫШЕЛ.equals(who.скажуКогдаПодойдёшь())) {
            who.скажуКогдаПодойдёшь(null, null, 0L);
        }

        boolean домЕсть = who.дом().дом() != null;
        Task дело = who.tasks().current();
        boolean свободен = дело == null || дело instanceof NothingToDo || дело instanceof Follow || дело instanceof HomeIdle;
        this.занятПриСпуске = !свободен;
        if (OpenSkills.шахта()) {
            who.flip("ходить за мной", false);
            if (свободен && даль <= 32.0 && !who.isSleeping() && !who.вОбмороке() && !Tiredness.безСил(who) && !who.злится() && сейчас >= this.непроситьДо) {
                this.просится = true;
                this.ждётОтвета = false;
                McFriend.LOGGER
                    .info(
                        "Боря: ты спустился под землю, {}, ты в {} бл — навык шахты есть, кнопки нет: спускаюсь к тебе, попрошусь с тобой",
                        ты.blockPosition().toShortString(),
                        String.format(Locale.ROOT, "%.0f", даль)
                    );
            } else {
                McFriend.LOGGER
                    .info(
                        "Боря: ты спустился под землю, {}, ты в {} бл — навык шахты есть, кнопки нет: без тебя не иду, жду у входа {}",
                        ты.blockPosition().toShortString(),
                        String.format(Locale.ROOT, "%.0f", даль),
                        this.вход == null ? "?" : this.вход.toShortString()
                    );
            }
        } else {
            McFriend.LOGGER
                .info(
                    "Боря: ты спустился под землю, {}, ты в {} бл — навыка шахты нет, не лезу: {}",
                    ты.blockPosition().toShortString(),
                    String.format(Locale.ROOT, "%.0f", даль),
                    домЕсть ? "домой" : "жду у входа " + (this.вход == null ? "?" : this.вход.toShortString())
                );
            if (даль <= 64.0 && сейчас - this.оповестилВ >= 1200L) {
                this.оповестилВ = сейчас;
                ты.displayClientMessage(Component.translatable(Wood.отдастКогдаВылезешь(who) ? "mcfriend.follow.mine.wood" : "mcfriend.follow.mine"), false);
            }

            who.flip("ходить за мной", false);
            if (свободен && даль <= 32.0 && !who.isSleeping()) {
                Remark.сказать(who, домЕсть ? Lines.ШАХТА_ДОМОЙ : Lines.ШАХТА_НЕ_ПОЛЕЗУ, null);
            }
        }
    }

    private void вышел(BoryaEntity who, ServerLevel мир, Player ты) {
        long сейчас = мир.getGameTime();
        long пробыл = сейчас - this.спустилсяВ;
        this.внизу = false;
        this.прыгнутьДо = !this.рядомПриСпуске && !this.занятПриСпуске ? -1L : сейчас + 24000L;
        if (this.просится) {
            this.просится = false;
            this.ждётОтвета = false;
            this.непроситьДо = сейчас + 6000L;
            McFriend.LOGGER.info("Боря: просился, а ты вышел, не ответив — как «Нет»; 5 минут не прошусь");
        }

        McFriend.LOGGER
            .info(
                "Боря: ты вышел из-под земли, {}, был внизу {} с, ты в {} бл",
                ты.blockPosition().toShortString(),
                пробыл / 20L,
                String.format(Locale.ROOT, "%.0f", ты.distanceTo(who))
            );
        if (пробыл >= 600L) {
            this.встретитьДо = сейчас + 24000L;
            if (who.дрова() == null && !who.голод().ждалБы(who, сейчас)) {
                who.скажуКогдаПодойдёшь(Lines.ШАХТА_ВЫШЕЛ, ты, 24000L);
            }
        }
    }

    public void save(CompoundTag tag) {
        tag.putBoolean("ШахтаВнизу", this.внизу);
        tag.putLong("ШахтаСпустилсяВ", this.спустилсяВ);
        tag.putLong("ШахтаЖдатьДо", this.ждатьДо);
        tag.putBoolean("ШахтаРядомПриСпуске", this.рядомПриСпуске);
        tag.putBoolean("ШахтаЗанятПриСпуске", this.занятПриСпуске);
        tag.putLong("ШахтаПрыгнутьДо", this.прыгнутьДо);
        tag.putLong("ШахтаВстретитьДо", this.встретитьДо);
        tag.putBoolean("ШахтаВместе", this.вместе);
        tag.putBoolean("ШахтаПросится", this.просится);
        tag.putBoolean("ШахтаЖдётОтвета", this.ждётОтвета);
        tag.putLong("ШахтаНеПроситьДо", this.непроситьДо);
        this.сам.save(tag);
        if (this.вход != null) {
            tag.putLong("ШахтаВход", this.вход.asLong());
        }
    }

    public void load(CompoundTag tag) {
        this.внизу = tag.getBoolean("ШахтаВнизу");
        this.спустилсяВ = tag.getLong("ШахтаСпустилсяВ");
        this.ждатьДо = tag.contains("ШахтаЖдатьДо") ? tag.getLong("ШахтаЖдатьДо") : -1L;
        this.рядомПриСпуске = tag.getBoolean("ШахтаРядомПриСпуске");
        this.занятПриСпуске = tag.getBoolean("ШахтаЗанятПриСпуске");
        this.прыгнутьДо = tag.contains("ШахтаПрыгнутьДо") ? tag.getLong("ШахтаПрыгнутьДо") : -1L;
        this.встретитьДо = tag.contains("ШахтаВстретитьДо") ? tag.getLong("ШахтаВстретитьДо") : -1L;
        this.вместе = tag.getBoolean("ШахтаВместе");
        this.просится = tag.getBoolean("ШахтаПросится");
        this.ждётОтвета = tag.getBoolean("ШахтаЖдётОтвета");
        this.непроситьДо = tag.contains("ШахтаНеПроситьДо") ? tag.getLong("ШахтаНеПроситьДо") : -1L;
        this.сам.load(tag);
        this.вход = tag.contains("ШахтаВход") ? BlockPos.of(tag.getLong("ШахтаВход")) : null;
    }
}
