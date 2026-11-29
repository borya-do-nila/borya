package net.donila.friend.face;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.level.Level;

public class Peeper extends PathfinderMob implements Faced {
    private static final EntityDataAccessor<CompoundTag> FACE = SynchedEntityData.defineId(Peeper.class, EntityDataSerializers.COMPOUND_TAG);
    private final Eyes eyes = new Eyes(this, FACE);

    public Peeper(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setCustomName(Component.literal("Лупоглазыч"));
        this.setCustomNameVisible(true);
    }

    public static Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    public Eyes eyes() {
        return this.eyes;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FACE, Eyes.начало());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        this.eyes.tick();
    }

    @Override
    public boolean hurt(DamageSource откуда, float сколько) {
        boolean больно = super.hurt(откуда, сколько);
        if (больно && !this.level().isClientSide) {
            this.eyes.ударили(откуда);
        }

        return больно;
    }

    @Override
    public int getHeadRotSpeed() {
        return this.eyes.getHeadRotSpeed();
    }

    @Override
    public int getMaxHeadYRot() {
        return this.eyes.getMaxHeadYRot();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> ключ) {
        super.onSyncedDataUpdated(ключ);
        if (this.eyes != null) {
            this.eyes.число(ключ);
        }
    }

    @Override
    public void onSyncedDataUpdated(List<DataValue<?>> список) {
        super.onSyncedDataUpdated(список);
        if (this.eyes != null) {
            this.eyes.числа(список);
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
