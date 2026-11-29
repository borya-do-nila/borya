package net.donila.friend.debug;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.MineProgress;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class SkillsCommand {
    private SkillsCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT
            .register(
                (dispatcher, registry, environment) -> dispatcher.register(
                    Commands.literal("навыки")
                        .requires(кто -> кто.hasPermission(2))
                        .then(
                            Commands.literal("уровень")
                                .executes(c -> уровни(c.getSource(), 1))
                                .then(
                                    Commands.argument("сколько", IntegerArgumentType.integer(1, 100))
                                        .executes(c -> уровни(c.getSource(), IntegerArgumentType.getInteger(c, "сколько")))
                                )
                        )
                        .then(Commands.literal("сброс").executes(c -> {
                            FightProgress.сброс();
                            return сказать(c.getSource());
                        }))
                        .then(
                            Commands.literal("шахта")
                                .then(
                                    Commands.literal("уровень")
                                        .executes(c -> уровниШахты(c.getSource(), 1))
                                        .then(
                                            Commands.argument("сколько", IntegerArgumentType.integer(1, 100))
                                                .executes(c -> уровниШахты(c.getSource(), IntegerArgumentType.getInteger(c, "сколько")))
                                        )
                                )
                                .then(Commands.literal("опыт").then(Commands.argument("сколько", IntegerArgumentType.integer(1, 100000)).executes(c -> {
                                    MineProgress.добавитьОпыт(IntegerArgumentType.getInteger(c, "сколько"));
                                    return сказатьШахта(c.getSource());
                                })))
                                .then(Commands.literal("сброс").executes(c -> {
                                    MineProgress.сброс();
                                    return сказатьШахта(c.getSource());
                                }))
                        )
                )
            );
    }

    private static int уровни(CommandSourceStack откуда, int сколько) {
        for (int i = 0; i < сколько; i++) {
            FightProgress.плюсУровень();
        }

        return сказать(откуда);
    }

    private static int сказать(CommandSourceStack откуда) {
        откуда.sendSuccess(() -> Component.literal("Бой: уровень " + FightProgress.уровень() + ", очков " + FightProgress.очки()), false);
        return 1;
    }

    private static int уровниШахты(CommandSourceStack откуда, int сколько) {
        for (int i = 0; i < сколько; i++) {
            MineProgress.плюсУровень();
        }

        return сказатьШахта(откуда);
    }

    private static int сказатьШахта(CommandSourceStack откуда) {
        откуда.sendSuccess(
            () -> Component.literal(
                "Шахта: уровень "
                    + MineProgress.уровень()
                    + ", очков "
                    + MineProgress.очки()
                    + ", опыт "
                    + MineProgress.опыт()
                    + " из "
                    + MineProgress.нужноОпыта()
            ),
            false
        );
        return 1;
    }
}
