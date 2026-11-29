package net.donila.friend.okno;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;

public final class ОкноБори extends AbstractContainerMenu {
    public static final MenuType<ОкноБори> ТИП = Registry.register(
        BuiltInRegistries.MENU, McFriend.id("borya_window"), new MenuType<>(ОкноБори::new, FeatureFlags.VANILLA_SET)
    );
    public static final int БОРИНЫХ = 12;
    public static final int ПЕРВАЯ_БРОНЯ = 8;
    public static final EquipmentSlot[] БРОНЯ = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private final BoryaEntity чей;
    public final МирВокругБори.Послано мир = new МирВокругБори.Послано();

    public ОкноБори(int id, Inventory твой) {
        this(id, new МешокБори(), new ОкноБори.Броня(null), null);
    }

    public ОкноБори(int id, Inventory твой, BoryaEntity боря) {
        this(id, боря.bag(), new ОкноБори.Броня(боря), боря);
    }

    private ОкноБори(int id, Container мешок, Container броня, BoryaEntity боря) {
        super(ТИП, id);
        this.чей = боря;

        for (int i = 0; i < МешокБори.В_ОКНЕ.length; i++) {
            this.addSlot(new ОкноБори.Смотреть(мешок, МешокБори.В_ОКНЕ[i]));
        }

        for (int i = 0; i < БРОНЯ.length; i++) {
            this.addSlot(new ОкноБори.Смотреть(броня, i));
        }
    }

    public BoryaEntity чей() {
        return this.чей;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
    }

    @Override
    public boolean stillValid(Player player) {
        return this.чей == null || this.чей.isAlive() && !this.чей.isRemoved();
    }

    public static final class Броня implements Container {
        private final BoryaEntity боря;
        private final NonNullList<ItemStack> у_клиента = NonNullList.withSize(4, ItemStack.EMPTY);

        public Броня(BoryaEntity боря) {
            this.боря = боря;
        }

        @Override
        public int getContainerSize() {
            return 4;
        }

        @Override
        public boolean isEmpty() {
            for (int i = 0; i < 4; i++) {
                if (!this.getItem(i).isEmpty()) {
                    return false;
                }
            }

            return true;
        }

        @Override
        public ItemStack getItem(int i) {
            return this.боря == null ? this.у_клиента.get(i) : this.боря.getItemBySlot(ОкноБори.БРОНЯ[i]);
        }

        @Override
        public ItemStack removeItem(int i, int сколько) {
            ItemStack там = this.getItem(i);
            if (!там.isEmpty() && сколько > 0) {
                ItemStack взял = там.split(сколько);
                if (там.isEmpty()) {
                    this.setItem(i, ItemStack.EMPTY);
                }

                return взял;
            } else {
                return ItemStack.EMPTY;
            }
        }

        @Override
        public ItemStack removeItemNoUpdate(int i) {
            ItemStack там = this.getItem(i);
            this.setItem(i, ItemStack.EMPTY);
            return там;
        }

        @Override
        public void setItem(int i, ItemStack s) {
            if (this.боря == null) {
                this.у_клиента.set(i, s);
            } else {
                this.боря.setItemSlot(ОкноБори.БРОНЯ[i], s);
            }
        }

        @Override
        public boolean canPlaceItem(int i, ItemStack s) {
            Equipable в = Equipable.get(s);
            return в != null && в.getEquipmentSlot() == ОкноБори.БРОНЯ[i];
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
            for (int i = 0; i < 4; i++) {
                this.setItem(i, ItemStack.EMPTY);
            }
        }
    }

    private static final class Смотреть extends Slot {
        Смотреть(Container ящик, int место) {
            super(ящик, место, 0, 0);
        }

        @Override
        public boolean mayPlace(ItemStack s) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }
}
