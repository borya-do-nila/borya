package net.donila.friend.perception;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.Holder.Reference;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import net.minecraft.world.level.gameevent.EntityPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.phys.Vec3;

public final class Ears implements GameEventListener {
    public static final int СЛЫШНО = 16;
    private static final int ПОМНИТ = 100;
    private static final int НЕ_БОЛЬШЕ = 32;
    private final PositionSource где;
    private final ArrayDeque<Ears.Звук> звуки = new ArrayDeque<>();
    private static final List<Reference<GameEvent>> СЛУШАЕМ = List.of(
        GameEvent.EXPLODE, GameEvent.PRIME_FUSE, GameEvent.BLOCK_DESTROY, GameEvent.BLOCK_PLACE, GameEvent.CONTAINER_OPEN, GameEvent.BLOCK_OPEN, GameEvent.EAT
    );
    public static final int МОЛНИЮ_СЛЫШНО = 48;
    public static final int ВЗРЫВ_СЛЫШНО = 25;
    private final List<Entity> вотВот = new ArrayList<>();
    private final LinkedHashSet<Integer> молнии = new LinkedHashSet<>();

    public Ears(Entity who) {
        this.где = new EntityPositionSource(who, 1.0F);
    }

    @Override
    public PositionSource getListenerSource() {
        return this.где;
    }

    @Override
    public int getListenerRadius() {
        return 16;
    }

    private static boolean слушаем(Holder<GameEvent> что) {
        for (Reference<GameEvent> какой : СЛУШАЕМ) {
            if (что.is(какой.key())) {
                return true;
            }
        }

        return false;
    }

    public void взрывы(Entity who) {
        if (who.level() instanceof ServerLevel мир) {
            long var8 = мир.getGameTime();

            for (Entity был : this.вотВот) {
                if (был.getRemovalReason() == RemovalReason.DISCARDED) {
                    Vec3 где = был.position();
                    if (!this.есть(var8, з -> з.это(GameEvent.EXPLODE) && var8 - з.когда() <= 2L && з.где().distanceTo(где) < 4.0)) {
                        this.запомнить(new Ears.Звук(GameEvent.EXPLODE, где, был, var8));
                    }
                }
            }

            this.вотВот.clear();
            this.вотВот.addAll(мир.getEntities(who, who.getBoundingBox().inflate(25.0), кто -> кто.distanceTo(who) <= 25.0F && рванёт(кто)));
        }
    }

    private static boolean рванёт(Entity кто) {
        if (!кто.isAlive()) {
            return false;
        } else if (кто instanceof PrimedTnt динамит) {
            return динамит.getFuse() <= 2;
        } else {
            return кто instanceof Creeper крипер
                ? крипер.getSwelling(1.0F) >= 1.0F
                : кто instanceof MinecartTNT вагонетка && вагонетка.isPrimed() && вагонетка.getFuse() <= 2;
        }
    }

    public void небо(Entity who) {
        if (who.level() instanceof ServerLevel мир) {
            for (LightningBolt удар : мир.getEntitiesOfClass(
                LightningBolt.class, who.getBoundingBox().inflate(48.0), ударx -> ударx.isAlive() && ударx.distanceTo(who) <= 48.0F
            )) {
                if (this.молнии.add(удар.getId())) {
                    while (this.молнии.size() > 16) {
                        Iterator<Integer> и = this.молнии.iterator();
                        и.next();
                        и.remove();
                    }

                    this.запомнить(new Ears.Звук(GameEvent.LIGHTNING_STRIKE, удар.position(), удар, мир.getGameTime()));
                }
            }
        }
    }

    @Override
    public boolean handleGameEvent(ServerLevel мир, Holder<GameEvent> что, Context откуда, Vec3 где) {
        if (!слушаем(что)) {
            return false;
        }

        this.запомнить(new Ears.Звук(что, где, откуда.sourceEntity(), мир.getGameTime()));
        return true;
    }

    private void запомнить(Ears.Звук з) {
        this.забыть(з.когда());
        this.звуки.addLast(з);

        while (this.звуки.size() > 32) {
            this.звуки.removeFirst();
        }
    }

    public boolean есть(long сейчас, Predicate<Ears.Звук> какой) {
        this.забыть(сейчас);

        for (Ears.Звук з : this.звуки) {
            if (какой.test(з)) {
                return true;
            }
        }

        return false;
    }

    public Ears.Звук найти(long сейчас, Predicate<Ears.Звук> какой) {
        this.забыть(сейчас);

        for (Ears.Звук з : this.звуки) {
            if (какой.test(з)) {
                return з;
            }
        }

        return null;
    }

    public Ears.Звук взять(long сейчас, Predicate<Ears.Звук> какой) {
        this.забыть(сейчас);
        Iterator<Ears.Звук> и = this.звуки.iterator();

        while (и.hasNext()) {
            Ears.Звук з = и.next();
            if (какой.test(з)) {
                и.remove();
                return з;
            }
        }

        return null;
    }

    private void забыть(long сейчас) {
        while (!this.звуки.isEmpty() && сейчас - this.звуки.peekFirst().когда() > 100L) {
            this.звуки.removeFirst();
        }
    }

    public static String словами(Holder<GameEvent> что) {
        return что.unwrapKey().map(ResourceKey::location).map(Object::toString).orElse("?");
    }

    public record Звук(Holder<GameEvent> что, Vec3 где, Entity кто, long когда) {
        public boolean это(Reference<GameEvent> какой) {
            return this.что.is(какой.key());
        }
    }
}
