package net.donila.friend.debug;

import java.util.List;
import net.donila.friend.McFriend;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;

final class ПроверкаМысли {
    static final int X = -48;
    static final int Z = -240;
    static final long МОЛЧИТ = 3400L;
    static final List<Проверка.Пункт> ПУНКТЫ = List.of(
        new Проверка.Пункт(
            "Мысли вслух: ты рядом",
            "Стой в 5 блоках от Бори и смотри на него. Сцена ставит, будто он молчит почти 3 минуты.",
            "Секунд через 15 Боря говорит мысль вслух, одну из 8. Смотрит в сторону, вдаль, не на тебя. Лицо по фразе: «Рыбки бы сейчас» с улыбкой, «Одно зелье хозяйки» со страхом. Договорил: живёт дальше как обычно. Постой рядом ещё 3 минуты: будет другая мысль.",
            с -> луг(с, 5)
        ),
        new Проверка.Пункт(
            "Мысли вслух: ты далеко, потом подходишь",
            "Стой в 28 блоках от Бори. Сцена ставит, будто он молчит почти 3 минуты. Жди 20 секунд на месте, потом подойди к нему на 10 блоков.",
            "Пока ты дальше 16 блоков, Боря молчит. Подошёл ближе: через секунду-две говорит мысль вслух. Наоборот к сцене «ты рядом».",
            с -> луг(с, 28)
        )
    );

    private ПроверкаМысли() {
    }

    private static int земля(ServerLevel мир, int x, int z) {
        мир.getChunk(x >> 4, z >> 4);
        return мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    private static Проверка.Сцена луг(Проверка.Сцена с, int даль) {
        ServerLevel мир = с.мир;
        int y = земля(мир, -48 + даль, -240);
        с.наМесте(new BlockPos(-48 + даль, y, -240), 90.0F);

        for (Animal зверь : мир.getEntitiesOfClass(Animal.class, new AABB(-72.0, y - 16, -264.0, -48 + даль + 24, y + 16, -216.0))) {
            зверь.discard();
        }

        return с.потом(б -> б.teleportTo(-47.5, земля(мир, -48, -240), -239.5)).когда(б -> б.tickCount >= 100 && !б.bubble().говорит(), б -> {
            б.bubble().молчитДляПроверки(3400L);
            McFriend.LOGGER.info("ПРОВЕРКА | мысли: будто молчит {} с", 170L);
        });
    }
}
