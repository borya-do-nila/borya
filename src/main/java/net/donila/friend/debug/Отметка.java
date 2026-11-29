package net.donila.friend.debug;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.HomeEvents;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Meter;
import net.donila.friend.talk.Bubble;
import net.donila.friend.task.Threat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

public final class Отметка {
    private static final double ВОКРУГ = 40.0;
    private static final AtomicInteger НОМЕР = new AtomicInteger();

    private Отметка() {
    }

    public static int следующая() {
        return НОМЕР.incrementAndGet();
    }

    public static void снимок(MinecraftServer сервер, int номер) {
        for (ServerPlayer игрок : сервер.getPlayerList().getPlayers()) {
            ServerLevel мир = игрок.serverLevel();
            строка(
                номер,
                String.format(
                    Locale.ROOT,
                    "ты: %s, %s, здоровье %.1f, режим %s; день %d, время %d, %s",
                    место(игрок),
                    мир.dimension().location(),
                    игрок.getHealth(),
                    игрок.gameMode.getGameModeForPlayer().getName(),
                    мир.getDayTime() / 24000L,
                    мир.getDayTime() % 24000L,
                    мир.isThundering() ? "гроза" : (мир.isRaining() ? "дождь" : "ясно")
                )
            );
        }

        int борь = 0;

        for (ServerLevel мир : сервер.getAllLevels()) {
            for (BoryaEntity боря : мир.getEntities(ModEntities.BORYA, кто -> true)) {
                борь++;
                боря(номер, мир, боря);
            }
        }

        if (борь == 0) {
            строка(номер, "Боря: рядом с тобой его нет, мир вокруг него не загружен");
        }

        ОтметкаМир.сохранить(сервер, номер);
    }

    public static void текст(int номер, String текст) {
        String слова = текст.strip().replaceAll("\\s*\\R\\s*", " / ");
        строка(номер, слова.isEmpty() ? "окно закрыто без слов" : "написал: " + слова);
    }

    private static void боря(int номер, ServerLevel мир, BoryaEntity боря) {
        HomeMemory.Дом дом = боря.дом().дом();
        StringBuilder показатели = new StringBuilder();

        for (Meter показатель : боря.meters().all()) {
            показатели.append(String.format(Locale.ROOT, " %s %.1f", показатель.name(), показатель.value()));
        }

        строка(
            номер,
            String.format(
                Locale.ROOT,
                "Боря: %s, %s, дело «%s», здоровье %.1f,%s",
                место(боря),
                мир.dimension().location(),
                боря.tasks().now(),
                боря.getHealth(),
                показатели
            )
        );
        строка(
            номер,
            String.format(
                Locale.ROOT,
                "Боря: дом %s, у дома %s, проводы %s, по приказу %s, дорога ходов %d, бил его %s; в мешке: %s",
                дом == null ? "нет" : String.format(Locale.ROOT, "%.0f %.0f", дом.x(), дом.z()),
                боря.уДома(),
                боря.проводить(),
                боря.ordered(),
                боря.getRoute().moves().size(),
                имя(боря.getLastHurtByMob()),
                мешок(боря)
            )
        );
        строка(номер, дом(мир, боря));
        long молчит = боря.bubble().молчит() / 20L;
        StringBuilder фразы = new StringBuilder();

        for (Bubble.Прозвучала ф : боря.bubble().прозвучали()) {
            фразы.append(фразы.isEmpty() ? "" : "; ")
                .append(
                    String.format(
                        Locale.ROOT, "«%s» %d с назад%s", ф.текст(), (мир.getGameTime() - ф.когда()) / 20L, ф.место() == null ? "" : " (" + ф.место() + ")"
                    )
                );
        }

        строка(номер, String.format(Locale.ROOT, "Боря: молчит %d с; последние фразы: %s", молчит, фразы.isEmpty() ? "нет" : фразы));
        строка(номер, "Боря: " + боря.роща().дляОтметки(мир, боря));
        строка(номер, ЛогБеты.строка(мир, боря));
        List<Mob> злые = мир.getEntitiesOfClass(Mob.class, боря.getBoundingBox().inflate(40.0), м -> м.isAlive() && м != боря && Threat.угроза(м));

        for (Mob злой : злые) {
            строка(
                номер,
                String.format(
                    Locale.ROOT,
                    "злой: %s%s в %.1f бл от Бори, %s, идёт на: %s",
                    имя(злой),
                    злой.isBaby() ? " (мелкий)" : "",
                    злой.distanceTo(боря),
                    место(злой),
                    имя(Threat.наКого(злой))
                )
            );
        }

        if (злые.isEmpty()) {
            строка(номер, "злых ближе 40 блоков к Боре нет");
        }
    }

    private static String дом(ServerLevel мир, BoryaEntity боря) {
        ServerPlayer ты = мир.getNearestPlayer(боря, 512.0) instanceof ServerPlayer игрок ? игрок : null;
        List<HomeGuess.Оценка> все = HomeGuess.оценить(мир, ты != null ? ты.blockPosition() : боря.blockPosition(), 48, ты);
        HomeEvents события = боря.событияДома();
        String было = события.пункт() == null ? "событий дома не было" : "последнее событие дома: «" + события.пункт().name() + "»";
        if (все.isEmpty()) {
            return "Боря: дом на F9 — построек рядом с тобой нет; " + было;
        }

        HomeGuess.Оценка о = все.get(0);
        return String.format(
            Locale.ROOT,
            "Боря: дом на F9 — %.0f %%, ступень «%s»; улики: %s; материал: %s; зон %d; %s",
            100.0 * о.вероятность(),
            о.ступень().слово,
            о.словами(),
            о.материалом(),
            все.size(),
            было
        );
    }

    private static String мешок(BoryaEntity боря) {
        StringBuilder что = new StringBuilder();

        for (int i = 0; i < боря.bag().getContainerSize(); i++) {
            ItemStack вещь = боря.bag().getItem(i);
            if (!вещь.isEmpty()) {
                что.append(что.isEmpty() ? "" : ", ").append(вещь.getHoverName().getString()).append(" ").append(вещь.getCount());
            }
        }

        return что.isEmpty() ? "пусто" : что.toString();
    }

    private static String место(Entity кто) {
        return String.format(Locale.ROOT, "%.1f %.1f %.1f", кто.getX(), кто.getY(), кто.getZ());
    }

    private static String имя(LivingEntity кто) {
        return кто == null ? "никто" : кто.getName().getString();
    }

    private static void строка(int номер, String что) {
        McFriend.LOGGER.info("ОТМЕТКА {} | {}", номер, что);
    }
}
