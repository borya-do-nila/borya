package net.donila.friend.item;

import java.util.List;
import net.donila.friend.skills.MineProgress;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

public final class КиркаХозяйки {
    private static final String МЕТКА = "mcfriend_kirka_hozyaiki";
    public static final int БЛОКОВ = 40;
    public static final int ТРЕЩИТ = 5;

    private КиркаХозяйки() {
    }

    public static ItemStack новая() {
        ItemStack s = new ItemStack(Items.WOODEN_PICKAXE);
        s.set(DataComponents.ITEM_NAME, Component.literal("Кирка прежней хозяйки"));
        s.set(
            DataComponents.LORE,
            new ItemLore(
                List.of(
                    Component.literal("Досталась Боре от прежней хозяйки. Совсем старая.")
                        .withStyle(стиль -> стиль.withColor(ChatFormatting.GRAY).withItalic(false))
                )
            )
        );
        CompoundTag метка = new CompoundTag();
        метка.putBoolean("mcfriend_kirka_hozyaiki", true);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(метка));
        s.setDamageValue(Math.max(0, s.getMaxDamage() - 40));
        return s;
    }

    public static boolean она(ItemStack s) {
        if (!s.isEmpty() && s.is(Items.WOODEN_PICKAXE)) {
            CustomData д = s.get(DataComponents.CUSTOM_DATA);
            return д != null && д.copyTag().getBoolean("mcfriend_kirka_hozyaiki");
        } else {
            return false;
        }
    }

    public static boolean спрятана(ItemStack s) {
        return она(s) && !MineProgress.взят("к1");
    }

    public static int осталось(ItemStack s) {
        return s.getMaxDamage() - s.getDamageValue();
    }
}
