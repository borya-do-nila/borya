package net.donila.friend.talk;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.task.Постройки;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

public final class Sounds {
    private static final Map<String, List<SoundEvent>> ГОЛОСА = new LinkedHashMap<>();
    private static final Map<String, Integer> ПРОШЛЫЙ = new LinkedHashMap<>();
    private static final Map<String, String> ПОКА = Map.of("злой", "ворчит");
    public static final String УРОН = "урон";
    public static final String МУРЧИТ = "мурчит";

    private Sounds() {
    }

    public static void register() {
        завести("спокойно", "calm", 6);
        завести("радость", "joy", 0);
        завести("испуг", "fear", 0);
        завести("вопрос", "ask", 0);
        завести("ворчит", "mad", 5);
        завести("злой", "angry", 0);
    }

    private static String какое(String настроение) {
        if (есть(настроение)) {
            return настроение;
        }

        String замена = ПОКА.get(настроение);
        return замена != null && есть(замена) ? замена : "спокойно";
    }

    private static boolean есть(String настроение) {
        return ГОЛОСА.containsKey(настроение) && !ГОЛОСА.get(настроение).isEmpty();
    }

    public static void ай(Entity who) {
        who.level().playSound(null, who, SoundEvents.CAT_HURT, SoundSource.NEUTRAL, Постройки.тише(who), 1.0F);
    }

    public static void голосом(Entity who, String настроение) {
        if ("урон".equals(настроение)) {
            ай(who);
        } else {
            List<SoundEvent> голоса = ГОЛОСА.get(какое(настроение));
            if (голоса != null && !голоса.isEmpty()) {
                who.level().playSound(null, who, голоса.get(who.getRandom().nextInt(голоса.size())), SoundSource.NEUTRAL, Постройки.тише(who), 1.0F);
            }
        }
    }

    public static boolean знаю(String настроение) {
        return "урон".equals(настроение) || ГОЛОСА.containsKey(настроение);
    }

    private static void завести(String настроение, String файл, int сколько) {
        List<SoundEvent> голоса = new ArrayList<>();

        for (int номер = 1; номер <= сколько; номер++) {
            ResourceLocation имя = McFriend.id(файл + номер);
            голоса.add(Registry.register(BuiltInRegistries.SOUND_EVENT, имя, SoundEvent.createVariableRangeEvent(имя)));
        }

        ГОЛОСА.put(настроение, голоса);
    }

    public static void мяу(Entity who, String настроение) {
        float громкость = Постройки.тише(who);
        if ("урон".equals(настроение)) {
            who.level().playLocalSound(who, SoundEvents.CAT_HURT, SoundSource.NEUTRAL, громкость, 1.0F);
        } else if ("мурчит".equals(настроение)) {
            who.level().playLocalSound(who, SoundEvents.CAT_PURR, SoundSource.NEUTRAL, громкость, 1.0F);
        } else {
            String какое = какое(настроение);
            List<SoundEvent> голоса = ГОЛОСА.get(какое);
            if (голоса != null && !голоса.isEmpty()) {
                who.level().playLocalSound(who, выбрать(какое, голоса), SoundSource.NEUTRAL, громкость, 1.0F);
            }
        }
    }

    private static SoundEvent выбрать(String настроение, List<SoundEvent> голоса) {
        if (голоса.size() == 1) {
            return голоса.get(0);
        }

        Integer прошлый = ПРОШЛЫЙ.get(настроение);
        int взят = (int)(Math.random() * (голоса.size() - (прошлый == null ? 0 : 1)));
        if (прошлый != null && взят >= прошлый) {
            взят++;
        }

        ПРОШЛЫЙ.put(настроение, взят);
        return голоса.get(взят);
    }
}
