package net.donila.friend.face;

import net.donila.friend.McFriend;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;

public final class Peepers {
    public static final EntityType<Peeper> PEEPER = Registry.register(
        BuiltInRegistries.ENTITY_TYPE, McFriend.id("lupoglazych"), Builder.of(Peeper::new, MobCategory.CREATURE).sized(0.6F, 1.8F).build("lupoglazych")
    );
    public static final Item GAZE = Registry.register(BuiltInRegistries.ITEM, McFriend.id("gaze"), new EyeWand(new Properties().stacksTo(1)));
    private static final ResourceKey<CreativeModeTab> TOOLS = ResourceKey.create(
        Registries.CREATIVE_MODE_TAB, ResourceLocation.withDefaultNamespace("tools_and_utilities")
    );

    private Peepers() {
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(PEEPER, Peeper.createAttributes());
        ItemGroupEvents.modifyEntriesEvent(TOOLS).register(entries -> entries.accept(GAZE));
        FacePanel.start();
    }
}
