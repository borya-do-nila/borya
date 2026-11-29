package net.donila.friend.okno;

import java.util.Map;
import java.util.function.Function;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Task;
import net.donila.friend.task.Мастерит;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ДелоСтрокой {
    public static final int БЕЗ = 0;
    public static final int СЕРДЦЕ = 1;
    public static final int МОЛНИЯ = 2;
    private static final Map<String, ДелоСтрокой.Как> ДЕЛА = Map.ofEntries(
        Map.entry("nothing to do", вещь("Ничего не делает", Items.CLOCK)),
        Map.entry("дома", вещь("Дома", Items.OAK_DOOR)),
        Map.entry("ходить за мной", вещь("Идёт за тобой", Items.COMPASS)),
        Map.entry("добыть дерево", вещь("Рубит дерево для тебя", Items.OAK_LOG)),
        Map.entry("Поесть", вещь("Ищет, что поесть", Items.COOKED_BEEF)),
        Map.entry("спать", вещь("Спит", Items.RED_BED)),
        Map.entry("нести кровать", вещь("Несёт кровать", Items.RED_BED)),
        Map.entry("дерётся", вещь("Дерётся", Items.IRON_SWORD)),
        Map.entry("враг атакует", вещь("Прячется от врага", Items.SHIELD)),
        Map.entry("страх", вещь("Боится", Items.RABBIT_FOOT)),
        Map.entry("грохот", вещь("Испугался грохота", Items.GUNPOWDER)),
        Map.entry("укрыться", вещь("Прячется от дождя", Items.WATER_BUCKET)),
        Map.entry("вылез из воды", вещь("Вылез из воды", Items.LILY_PAD)),
        Map.entry("цветок", вЛевой("Рассматривает цветок")),
        Map.entry("получил", вЛевой("Рассматривает подарок")),
        Map.entry("рыба", вЛевой("Рассматривает рыбу")),
        Map.entry("отдаёт обратно", вЛевой("Отдаёт тебе вещь")),
        Map.entry("поднимает, что ты бросил", new ДелоСтрокой.Как("Подбирает, что ты бросил", ДелоСтрокой::брошено, 0)),
        Map.entry("замурован", вещь("Выбирается из ловушки", Items.IRON_PICKAXE)),
        Map.entry("уступает", вещь("Уступает тебе место", Items.OAK_PLANKS)),
        Map.entry("ворчит на тебя", вещь("Ворчит на тебя", Items.GOAT_HORN)),
        Map.entry("сказать тебе", вещь("Хочет тебе что-то сказать", Items.WRITABLE_BOOK)),
        Map.entry("издали", вещь("Смотрит издали", Items.SPYGLASS)),
        Map.entry("разобрать стройку", вещь("Разбирает свою стройку", Items.COBBLESTONE)),
        Map.entry("копает себе землю", вещь("Копает себе землю", Items.DIRT)),
        Map.entry("рубит себе дерево", вещь("Рубит себе дерево", Items.OAK_LOG)),
        Map.entry("делает топор", делает("Делает топор", Items.WOODEN_AXE)),
        Map.entry("делает кирку", делает("Делает кирку", Items.WOODEN_PICKAXE)),
        Map.entry("делает лопату", делает("Делает лопату", Items.WOODEN_SHOVEL)),
        Map.entry("делает мотыгу", делает("Делает мотыгу", Items.WOODEN_HOE)),
        Map.entry("делает меч", делает("Делает меч", Items.WOODEN_SWORD)),
        Map.entry("идёт за камнем", вещь("Идёт за камнем", Items.COBBLESTONE)),
        Map.entry("копает себе камень", вещь("Копает себе камень", Items.COBBLESTONE)),
        Map.entry("просит булыжник", вещь("Просит булыжник", Items.COBBLESTONE)),
        Map.entry("берёт булыжник из сундука", вещь("Берёт булыжник из сундука", Items.CHEST)),
        Map.entry("берёт дерево из сундука", вещь("Берёт дерево из сундука", Items.CHEST)),
        Map.entry("кладёт дерево в сундук", вещь("Кладёт дерево в сундук", Items.CHEST)),
        Map.entry("берёт инструмент из сундука", вещь("Берёт инструмент из сундука", Items.CHEST)),
        Map.entry("ставит верстак", вещь("Ставит верстак", Items.CRAFTING_TABLE)),
        Map.entry("забирает свой верстак", вещь("Забирает свой верстак", Items.CRAFTING_TABLE)),
        Map.entry("делает себе вещи", вещь("Делает себе вещи", Items.CRAFTING_TABLE)),
        Map.entry("идёт за деревом", вещь("Идёт за деревом", Items.OAK_LOG)),
        Map.entry("просит дерево", вещь("Просит дерево", Items.OAK_LOG)),
        Map.entry("берёт железо из сундука", вещь("Берёт железо из сундука", Items.CHEST)),
        Map.entry("берёт топливо из сундука", вещь("Берёт топливо из сундука", Items.CHEST)),
        Map.entry("просит железо", вещь("Просит железо", Items.IRON_INGOT)),
        Map.entry("ставит печку", вещь("Ставит печку", Items.FURNACE)),
        Map.entry("плавит железо", вещь("Плавит железо", Items.FURNACE)),
        Map.entry("просит вернуть", вещь("Просит вернуть своё", Items.FURNACE)),
        Map.entry("подбирает своё у печки", вещь("Подбирает своё у печки", Items.FURNACE)),
        Map.entry("забирает свою печку", вещь("Забирает свою печку", Items.FURNACE)),
        Map.entry("делает нагрудник", делает("Делает нагрудник", Items.IRON_CHESTPLATE)),
        Map.entry("делает поножи", делает("Делает поножи", Items.IRON_LEGGINGS)),
        Map.entry("делает ботинки", делает("Делает ботинки", Items.IRON_BOOTS)),
        Map.entry("делает шлем", делает("Делает шлем", Items.IRON_HELMET)),
        Map.entry("делает щит", делает("Делает щит", Items.SHIELD)),
        Map.entry("берёт блоки из сундука", вещь("Берёт блоки из сундука", Items.CHEST)),
        Map.entry("кладёт лишние блоки в сундук", вещь("Кладёт лишние блоки в сундук", Items.CHEST)),
        Map.entry("собирает саженцы", вещь("Собирает саженцы", Items.OAK_SAPLING)),
        Map.entry("кладёт саженцы в сундук", вещь("Кладёт саженцы в сундук", Items.CHEST)),
        Map.entry("берёт саженцы из сундука", вещь("Берёт саженцы из сундука", Items.CHEST)),
        Map.entry("сажает рощу", вещь("Сажает рощу", Items.OAK_SAPLING)),
        Map.entry("идёт домой", вещь("Идёт домой", Items.OAK_DOOR)),
        Map.entry("ждёт у входа", вещь("Ждёт тебя у входа", Items.TORCH)),
        Map.entry("в своей шахте", вещь("В своей шахте", Items.IRON_PICKAXE)),
        Map.entry("обморок", new ДелоСтрокой.Как("В обмороке", б -> ItemStack.EMPTY, 2)),
        Map.entry("без сознания", new ДелоСтрокой.Как("Без сознания", б -> ItemStack.EMPTY, 1))
    );
    private static final ДелоСтрокой.Как ПРИКАЗ = вещь("Выполняет приказ", Items.MAP);
    private static final ДелоСтрокой.Как НИЧЕГО = ДЕЛА.get("nothing to do");

    private ДелоСтрокой() {
    }

    private static ДелоСтрокой.Как вещь(String строка, Item что) {
        return new ДелоСтрокой.Как(строка, б -> new ItemStack(что), 0);
    }

    private static ДелоСтрокой.Как вЛевой(String строка) {
        return new ДелоСтрокой.Как(строка, б -> б.getOffhandItem().copyWithCount(1), 0);
    }

    private static ДелоСтрокой.Как делает(String строка, Item обычно) {
        return new ДелоСтрокой.Как(строка, б -> {
            ItemStack что = б.tasks().current() instanceof Мастерит м ? м.мастерит() : ItemStack.EMPTY;
            return что.isEmpty() ? new ItemStack(обычно) : что.copyWithCount(1);
        }, 0);
    }

    private static ItemStack брошено(BoryaEntity б) {
        ItemEntity e = б.брошеноМне();
        return e != null && e.isAlive() ? e.getItem().copyWithCount(1) : б.getMainHandItem().copyWithCount(1);
    }

    public static ДелоСтрокой.Дело из(BoryaEntity б) {
        Task дело = б.tasks().current();
        ДелоСтрокой.Как как = б.ordered() ? ПРИКАЗ : (дело == null ? НИЧЕГО : ДЕЛА.get(дело.name()));
        if (как == null) {
            String имя = дело.name();
            return new ДелоСтрокой.Дело(имя.isEmpty() ? НИЧЕГО.строка() : Character.toUpperCase(имя.charAt(0)) + имя.substring(1), ItemStack.EMPTY, 0);
        } else {
            return new ДелоСтрокой.Дело(как.строка(), как.значок().apply(б), как.особый());
        }
    }

    public record Дело(String строка, ItemStack значок, int особый) {
    }

    private record Как(String строка, Function<BoryaEntity, ItemStack> значок, int особый) {
    }
}
