package net.donila.friend.item;

import java.util.Comparator;
import java.util.List;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.move.Surface;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class Exit extends Item {
    private static final double SEARCH = 256.0;

    public Exit(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(held);
        } else {
            List<WalkerEntity> walkers = level.getEntitiesOfClass(WalkerEntity.class, player.getBoundingBox().inflate(256.0));
            if (walkers.isEmpty()) {
                say(player, "Ходока рядом нет");
                return InteractionResultHolder.fail(held);
            } else {
                walkers.sort(Comparator.comparingDouble(player::distanceToSqr));
                WalkerEntity walker = walkers.get(0);
                BlockPos where = walker.blockPosition();
                if (Surface.outside((ServerLevel)level, where)) {
                    say(player, "Он и так под открытым небом");
                    return InteractionResultHolder.fail(held);
                } else {
                    Surface.Exit exit = Surface.near((ServerLevel)level, where);
                    if (exit != null) {
                        go(walker, player, where, exit);
                        return InteractionResultHolder.success(held);
                    } else {
                        say(player, "Рядом выхода нет — ищу сушу по карте мира…");
                        Surface.farLater((ServerLevel)level, where).thenAcceptAsync(far -> {
                            if (walker.isAlive() && !player.isRemoved()) {
                                if (far == null) {
                                    say(player, "Выхода наверх не нашёл даже по карте мира — вокруг вода");
                                } else {
                                    go(walker, player, where, far);
                                }
                            }
                        }, ((ServerLevel)level).getServer());
                        return InteractionResultHolder.success(held);
                    }
                }
            }
        }
    }

    private static void go(WalkerEntity walker, Player player, BlockPos where, Surface.Exit exit) {
        BlockPos top = exit.feet();
        walker.sendTo(top, player);
        say(player, "Наверх, до " + top.toShortString() + " (" + (top.getY() - where.getY()) + " блоков вверх, " + exit.how() + ")");
    }

    private static void say(Player player, String text) {
        player.displayClientMessage(Component.literal("[выход] " + text), true);
    }
}
