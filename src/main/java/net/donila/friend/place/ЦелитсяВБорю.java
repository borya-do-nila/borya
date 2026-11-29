package net.donila.friend.place;

import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.phys.AABB;

public final class ЦелитсяВБорю {
    private ЦелитсяВБорю() {
    }

    public static void register() {
        UseBlockCallback.EVENT
            .register(
                (игрок, мир, рука, куда) -> {
                    if (!мир.isClientSide && мир instanceof ServerLevel сервер && игрок.getItemInHand(рука).getItem() instanceof BlockItem) {
                        BlockPos клетка = сервер.getBlockState(куда.getBlockPos()).canBeReplaced()
                            ? куда.getBlockPos()
                            : куда.getBlockPos().relative(куда.getDirection());

                        for (BoryaEntity боря : сервер.getEntitiesOfClass(BoryaEntity.class, new AABB(клетка))) {
                            боря.целишьсяВ(клетка);
                        }

                        return InteractionResult.PASS;
                    } else {
                        return InteractionResult.PASS;
                    }
                }
            );
        PlayerBlockBreakEvents.AFTER.register((мир, игрок, где, что, блок) -> {
            if (мир instanceof ServerLevel сервер) {
                for (BoryaEntity боря : сервер.getEntitiesOfClass(BoryaEntity.class, new AABB(где).inflate(2.0))) {
                    боря.сломалРядом(где);
                }
            }
        });
    }
}
