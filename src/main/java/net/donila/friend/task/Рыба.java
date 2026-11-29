package net.donila.friend.task;

import java.util.Locale;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Drops;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class Рыба {
    public static final long МИНУТА = 1200L;
    static final long ЖДЁТ = 300L;
    private long ждётДо = -1L;
    private Рыба.Подарок подарок;
    private long взялаВ = Long.MIN_VALUE;
    private UUID взялаОт;

    public boolean дело(BoryaEntity.Подобрал п) {
        return рыба(п.что()) && п.от() != null && п.от().getUUID().equals(this.взялаОт) && п.когда() >= this.взялаВ && п.когда() - this.взялаВ <= 1200L;
    }

    public static boolean рыба(ItemStack что) {
        return что.is(Items.COD) || что.is(Items.COOKED_COD) || что.is(Items.SALMON) || что.is(Items.COOKED_SALMON) || что.is(Items.TROPICAL_FISH);
    }

    public static boolean проРыбу(Lines.Фраза фраза) {
        return фраза != null && !фраза.пусто() && фраза.текст().toLowerCase(Locale.ROOT).contains("сколько дашь рыбы");
    }

    public void сказал(BoryaEntity who, Lines.Фраза фраза) {
        if (проРыбу(фраза)) {
            this.ждётДо = who.level().getGameTime() + Math.round(фраза.длится() * 20.0F) + 1200L;
            this.подарок = null;
            McFriend.LOGGER.info("Боря: сказал про рыбу — минуту жду рыбу, до тика {}", this.ждётДо);
        }
    }

    public boolean ждёт(long сейчас) {
        return this.ждётДо >= 0L && сейчас <= this.ждётДо;
    }

    public void подобрал(BoryaEntity who, Drops.Taken взято) {
        long сейчас = who.level().getGameTime();
        if (this.ждёт(сейчас) && взято.from() != null && рыба(взято.what())) {
            this.ждётДо = -1L;
            this.взялаВ = сейчас;
            this.взялаОт = взято.from().getUUID();
            Task дело = who.tasks().current();
            if (дело instanceof Поесть еда && еда.просит()) {
                McFriend.LOGGER.info("Боря: рыба — ответ на просьбу еды, без «я в деле»");
            } else if (Цветы.беда(who)) {
                McFriend.LOGGER.info("Боря: рыба молча, беда: {}", дело == null ? "-" : дело.name());
            } else if (дело instanceof Follow && !Цветы.свободен(who)) {
                who.eyes().выходка(9, 1.5F);
                this.подарок = new Рыба.Подарок(взято.what().copyWithCount(1), взято.from(), сейчас + 200L);
                McFriend.LOGGER.info("Боря: рыба на ходу: улыбка, встанете за 10 с — «я в деле»");
            } else if (!Цветы.свободен(who) && !(дело instanceof Grumble) && !(дело instanceof Уступает)) {
                who.eyes().выходка(9, 1.5F);
                McFriend.LOGGER.info("Боря: рыба молча, занят: {}", дело == null ? "-" : дело.name());
            } else {
                this.подарок = new Рыба.Подарок(взято.what().copyWithCount(1), взято.from(), сейчас + 300L);
                McFriend.LOGGER.info("Боря: рыба — сейчас «я в деле»");
            }
        }
    }

    boolean естьПодарок(long сейчас) {
        if (this.подарок != null && сейчас > this.подарок.до()) {
            this.подарок = null;
        }

        return this.подарок != null;
    }

    Рыба.Подарок подарок() {
        return this.подарок;
    }

    void забыть() {
        this.подарок = null;
    }

    public void сброс() {
        this.ждётДо = -1L;
        this.подарок = null;
    }

    public void save(CompoundTag tag) {
        tag.putLong("РыбаДо", this.ждётДо);
    }

    public void load(CompoundTag tag) {
        this.ждётДо = tag.contains("РыбаДо") ? tag.getLong("РыбаДо") : -1L;
        this.подарок = null;
    }

    record Подарок(ItemStack что, Player от, long до) {
    }
}
