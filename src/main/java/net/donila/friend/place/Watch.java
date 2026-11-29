package net.donila.friend.place;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.EntityBlock;

public final class Watch {
    private static final List<Watch.Pending> waiting = new ArrayList<>();

    private Watch() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!level.isClientSide && level instanceof ServerLevel server) {
                ItemStack held = player.getItemInHand(hand);
                if (held.getItem() instanceof BlockItem item && item.getBlock() instanceof EntityBlock) {
                    watch(server, hit.getBlockPos(), player);
                    watch(server, hit.getBlockPos().relative(hit.getDirection()), player);
                    return InteractionResult.PASS;
                } else {
                    return InteractionResult.PASS;
                }
            } else {
                return InteractionResult.PASS;
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> look());
    }

    private static void watch(ServerLevel level, BlockPos where, Player who) {
        if (box(level, where) == null) {
            waiting.add(new Watch.Pending(level, where.immutable(), who));
        }
    }

    private static void look() {
        if (!waiting.isEmpty()) {
            for (Watch.Pending one : waiting) {
                if (box(one.level(), one.where()) != null) {
                    Book.of(one.level()).own(one.where(), Book.Whose.OWN);
                    McFriend.LOGGER.info("Места: {} поставил ящик в {} — теперь он хозяйский", one.who().getName().getString(), one.where().toShortString());
                }
            }

            waiting.clear();
        }
    }

    private static Container box(ServerLevel level, BlockPos where) {
        return level.getBlockEntity(where) instanceof Container container ? container : null;
    }

    private record Pending(ServerLevel level, BlockPos where, Player who) {
    }
}
