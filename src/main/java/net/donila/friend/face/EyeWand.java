package net.donila.friend.face;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class EyeWand extends Item {
    private static volatile Vec3 target;
    private static volatile ResourceKey<Level> where;
    private static volatile Entity живое;

    public EyeWand(Properties properties) {
        super(properties);
    }

    public static Vec3 target(Level level) {
        ResourceKey<Level> мир = where;
        if (мир != null && мир.equals(level.dimension())) {
            Entity кто = живое;
            if (кто != null) {
                if (!кто.isRemoved() && кто.level() == level) {
                    return кто.getEyePosition();
                }

                живое = null;
            }

            return target;
        } else {
            return null;
        }
    }

    public static boolean alive() {
        Entity кто = живое;
        return кто != null && !кто.isRemoved();
    }

    public static void forget() {
        target = null;
        where = null;
        живое = null;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        target = context.getClickLocation();
        where = level.dimension();
        живое = null;
        сказать(context.getPlayer(), String.format("[глаза] смотрит сюда: %.1f %.1f %.1f", target.x, target.y, target.z));
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity кто, InteractionHand hand) {
        Level level = player.level();
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        живое = кто;
        target = кто.getEyePosition();
        where = level.dimension();
        сказать(player, "[глаза] смотрит на " + кто.getName().getString() + " — цель живая, плавание слабее");
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide) {
            forget();
            сказать(player, "[глаза] отпустил, взгляд снова по ползункам");
        }

        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    private static void сказать(Player кому, String что) {
        if (кому != null) {
            кому.displayClientMessage(Component.literal(что).withStyle(ChatFormatting.GRAY), true);
        }
    }

    public static float[] aim(Vec3 eye, Vec3 at, float headYaw, float headPitch, float sweep) {
        return Aim.pupil(eye.x, eye.y, eye.z, at.x, at.y, at.z, headYaw, headPitch, sweep);
    }
}
