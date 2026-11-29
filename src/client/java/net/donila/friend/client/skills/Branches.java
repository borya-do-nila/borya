package net.donila.friend.client.skills;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@Environment(EnvType.CLIENT)
final class Branches {
    static final Set<String> ЗАБАГОВАНЫ = Set.of("шахта", "добыча");
    static final String ЗАБАГОВАНО = "Пока очень забаговано";
    static final int ЗАБАГОВАНО_ЦВЕТ = 16733525;
    private static final String[] МАТЕРИАЛ = new String[]{"Деревянные", "Каменные и золотые", "Железные", "Алмазные", "Незеритовые"};
    private static final String[] ЧЕМ = new String[]{"деревянными", "каменными и золотыми", "железными", "алмазными", "незеритовыми"};
    private static final Item[][] ИНСТРУМЕНТЫ = new Item[][]{
        {Items.WOODEN_AXE, Items.WOODEN_SHOVEL, Items.WOODEN_HOE},
        {Items.STONE_AXE, Items.STONE_SHOVEL, Items.STONE_HOE},
        {Items.IRON_AXE, Items.IRON_SHOVEL, Items.IRON_HOE},
        {Items.DIAMOND_AXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_HOE},
        {Items.NETHERITE_AXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_HOE}
    };
    static final Branches.Ветка БОРЯ;

    private Branches() {
    }

    static {
        List<Branches.Узел> узлы = new ArrayList<>();

        for (int i = 0; i < 5; i++) {
            Item[] и = ИНСТРУМЕНТЫ[i];
            узлы.add(
                new Branches.Узел(
                    "и" + (i + 1),
                    0,
                    i + 1,
                    Branches.Вид.МОЖНО,
                    new ItemStack(и[0]),
                    -1.0F,
                    -2.0F,
                    -11.0F,
                    13.0F,
                    List.of(new Branches.Веер(new ItemStack(и[1]), -38.0F), new Branches.Веер(new ItemStack(и[2]), 38.0F)),
                    true,
                    Branches.Знак.НИЧЕГО,
                    МАТЕРИАЛ[i] + " инструменты",
                    "Работает " + ЧЕМ[i] + " инструментами."
                )
            );
        }

        узлы.add(
            new Branches.Узел(
                "бой",
                1,
                1,
                Branches.Вид.МОЖНО,
                new ItemStack(Items.IRON_SWORD),
                -1.0F,
                -2.0F,
                -11.0F,
                13.0F,
                List.of(),
                true,
                Branches.Знак.НИЧЕГО,
                "Бой",
                "Учится драться. Открывает ветку боя."
            )
        );
        узлы.add(
            new Branches.Узел(
                "шахта",
                1,
                2,
                Branches.Вид.МОЖНО,
                new ItemStack(Items.LANTERN),
                -1.0F,
                -2.0F,
                -11.0F,
                13.0F,
                List.of(),
                true,
                Branches.Знак.НИЧЕГО,
                "Шахта",
                "Ходит с тобой в шахту."
            )
        );
        узлы.add(
            new Branches.Узел(
                "добыча",
                1,
                4,
                Branches.Вид.МОЖНО,
                new ItemStack(Items.CRAFTING_TABLE),
                -1.0F,
                -2.0F,
                -11.0F,
                13.0F,
                List.of(),
                true,
                Branches.Знак.НИЧЕГО,
                "Добыча",
                "Сам делает себе вещи."
            )
        );
        int[][] пустые = new int[][]{{1, 5}, {2, 1}, {2, 3}, {2, 5}, {3, 2}, {3, 3}, {3, 5}};

        for (int[] п : пустые) {
            узлы.add(
                new Branches.Узел(
                    "?" + п[0] + п[1], п[0], п[1], Branches.Вид.ПУСТО, ItemStack.EMPTY, 0.0F, 0.0F, 0.0F, 0.0F, List.of(), true, Branches.Знак.НИЧЕГО, "", ""
                )
            );
        }

        БОРЯ = new Branches.Ветка(
            "borya",
            "Боря",
            McFriend.id("textures/gui/skills/branch_borya.png"),
            List.copyOf(узлы),
            List.of("Инструменты", "Ловкость", "Выносливость", "Мешок"),
            Set.of()
        );
    }

    @Environment(EnvType.CLIENT)
    record Веер(ItemStack что, float угол) {
    }

    @Environment(EnvType.CLIENT)
    record Ветка(String id, String название, ResourceLocation окно, List<Branches.Узел> узлы, List<String> ряды, Set<Integer> безСвязей) {
    }

    @Environment(EnvType.CLIENT)
    enum Вид {
        ЕСТЬ,
        МОЖНО,
        ПУСТО;
    }

    @Environment(EnvType.CLIENT)
    enum Знак {
        НИЧЕГО,
        КРИТ,
        ВЗМАХ;
    }

    @Environment(EnvType.CLIENT)
    record Узел(
        String id,
        int ряд,
        int ст,
        Branches.Вид вид,
        ItemStack значок,
        float sx,
        float sy,
        float рукX,
        float рукY,
        List<Branches.Веер> веер,
        boolean место,
        Branches.Знак знак,
        String имя,
        String что
    ) {
    }
}
