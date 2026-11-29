package net.donila.friend.entity;

import net.donila.friend.McFriend;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;

public class ModEntities {
    public static final EntityType<FriendEntity> FRIEND = Registry.register(
        BuiltInRegistries.ENTITY_TYPE, McFriend.id("friend"), Builder.of(FriendEntity::new, MobCategory.CREATURE).sized(0.6F, 1.8F).build("friend")
    );
    public static final EntityType<WalkerEntity> WALKER = Registry.register(
        BuiltInRegistries.ENTITY_TYPE, McFriend.id("walker"), Builder.of(WalkerEntity::new, MobCategory.CREATURE).sized(0.6F, 1.8F).build("walker")
    );
    public static final EntityType<BoryaEntity> BORYA = Registry.register(
        BuiltInRegistries.ENTITY_TYPE,
        McFriend.id("borya"),
        Builder.of(BoryaEntity::new, MobCategory.CREATURE).sized(0.6F, 1.8F).clientTrackingRange(10).build("borya")
    );

    public static void register() {
        FabricDefaultAttributeRegistry.register(FRIEND, FriendEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(WALKER, WalkerEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(BORYA, WalkerEntity.createAttributes());
    }
}
