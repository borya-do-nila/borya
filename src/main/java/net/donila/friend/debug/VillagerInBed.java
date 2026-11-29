package net.donila.friend.debug;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Comparator;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;

public final class VillagerInBed {
    private static final double БОРЯ_БЛИЖЕ = 64.0;
    private static final double ПРИЦЕЛ = 6.0;

    private VillagerInBed() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT
            .register(
                (dispatcher, registry, environment) -> dispatcher.register(
                    Commands.literal("житель").requires(кто -> кто.hasPermission(2)).executes(c -> положить(c.getSource()))
                )
            );
    }

    private static int положить(CommandSourceStack откуда) throws CommandSyntaxException {
        ServerPlayer ты = откуда.getPlayerOrException();
        ServerLevel мир = ты.serverLevel();
        BlockPos кровать = подПрицелом(мир, ты);
        boolean смотришь = кровать != null;
        if (кровать == null) {
            BoryaEntity боря = мир.getEntitiesOfClass(BoryaEntity.class, ты.getBoundingBox().inflate(64.0), LivingEntity::isAlive)
                .stream()
                .min(Comparator.comparingDouble(ты::distanceToSqr))
                .orElse(null);
            if (боря == null) {
                откуда.sendFailure(Component.literal("Бори рядом нет (или посмотри на кровать)"));
                return 0;
            }

            кровать = боря.кровать().где();
            if (кровать == null) {
                откуда.sendFailure(Component.literal("У Бори нет своей кровати — назначь колесом «Это твоя кровать» или посмотри на кровать"));
                return 0;
            }
        }

        BlockState s = мир.getBlockState(кровать);
        if (s.getBlock() instanceof BedBlock && !s.getValue(BedBlock.OCCUPIED)) {
            Villager житель = EntityType.VILLAGER.create(мир);
            if (житель == null) {
                return 0;
            }

            житель.moveTo(кровать.getX() + 0.5, кровать.getY(), кровать.getZ() + 0.5, 0.0F, 0.0F);
            мир.addFreshEntity(житель);
            BlockPos место = кровать;
            мир.getPoiManager().take(тип -> тип.is(PoiTypes.HOME), (тип, где) -> где.equals(место), место, 1);
            житель.getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(мир.dimension(), кровать));
            житель.startSleeping(кровать);
            McFriend.LOGGER.info("Боря: /житель — житель лёг в {} {}", смотришь ? "кровать под прицелом" : "кровать Бори", кровать.toShortString());
            откуда.sendSuccess(
                () -> Component.literal(смотришь ? "Житель лёг в эту кровать." : "Житель лёг в кровать Бори. Ночью Боря придёт и прогонит его."), false
            );
            return 1;
        } else {
            откуда.sendFailure(Component.literal(смотришь ? "Эта кровать занята" : "Кровать Бори занята или её нет"));
            return 0;
        }
    }

    private static BlockPos подПрицелом(ServerLevel мир, ServerPlayer ты) {
        if (ты.pick(6.0, 1.0F, false) instanceof BlockHitResult попал && попал.getType() == Type.BLOCK) {
            BlockPos где = попал.getBlockPos();
            BlockState s = мир.getBlockState(где);
            if (!(s.getBlock() instanceof BedBlock)) {
                return null;
            } else {
                return s.getValue(BedBlock.PART) == BedPart.HEAD ? где : где.relative(s.getValue(BedBlock.FACING));
            }
        } else {
            return null;
        }
    }
}
