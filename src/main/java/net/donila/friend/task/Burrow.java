package net.donila.friend.task;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Zones;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Moves;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Burrow {
    static final double ДОМ_БЛИЖЕ = 16.0;
    static final int СТЕНА_БЛИЖЕ = 4;
    static final int ВНИЗ_БЛИЖЕ = 2;
    static final double КОПАТЬ_ДОЛЬШЕ = 60.0;
    static final int ИДТИ_ДОЛЬШЕ = 400;
    static final int СТАВИТЬ = 5;
    static final int ВЗМАХ = 6;
    final Burrow.Вид вид;
    final BlockPos стоять;
    final List<BlockPos> копать;
    final BlockPos лечь;
    final Direction вдоль;
    final List<BlockPos> закрыть;
    final List<BlockPos> открыть;
    Burrow.Шаг шаг = Burrow.Шаг.ИДЁТ;
    private int trip = -1;
    private int шёл;
    private int номер;
    private int пауза;
    static final double ЗЛОЙ_РЯДОМ = 5.0;
    private int толкнул;
    private long толкнутьВ;
    boolean лёг;
    private static final double ДОМ_НЕ_КОПАТЬ = 48.0;
    private static final Map<Object, Burrow.Ход> ХОДЫ = new WeakHashMap<>();

    private Burrow(Burrow.Вид вид, BlockPos стоять, List<BlockPos> копать, BlockPos лечь, Direction вдоль, List<BlockPos> закрыть, List<BlockPos> открыть) {
        this.вид = вид;
        this.стоять = стоять;
        this.копать = копать;
        this.лечь = лечь;
        this.вдоль = вдоль;
        this.закрыть = закрыть;
        this.открыть = открыть;
    }

    @Override
    public String toString() {
        return switch (this.вид) {
            case ДОМ -> "в дом, " + this.лечь.toShortString();
            case СТЕНА -> "ниша в стене у " + this.стоять.toShortString();
            case ВНИЗ -> "канава у " + this.стоять.toShortString();
        };
    }

    static Burrow найти(BoryaEntity who, ServerLevel мир) {
        Burrow дом = вДом(who, мир);
        return дом != null ? дом : найтиБезДома(who, мир);
    }

    static Burrow найтиБезДома(BoryaEntity who, ServerLevel мир) {
        Burrow стена = вСтену(who, мир);
        Burrow нора = стена != null ? стена : вниз(who, мир);
        return нора != null && нора.копаетДом(местаДома(who, мир, 48.0)) ? null : нора;
    }

    private boolean копаетДом(Set<BlockPos> дом) {
        if (дом.isEmpty()) {
            return false;
        }

        if (дом.contains(this.стоять)) {
            return true;
        }

        for (BlockPos к : this.копать) {
            if (дом.contains(к)) {
                return true;
            }

            for (Direction сторона : Direction.values()) {
                if (дом.contains(к.relative(сторона))) {
                    return true;
                }
            }
        }

        return false;
    }

    public static Set<BlockPos> местаДома(BoryaEntity who, ServerLevel мир, double радиус) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом != null && дом.углыX().length >= 3 && !(Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > радиус)) {
            double[] x = new double[дом.углыX().length];
            double[] z = new double[дом.углыZ().length];

            for (int i = 0; i < x.length; i++) {
                x[i] = дом.углыX()[i];
                z[i] = дом.углыZ()[i];
            }

            Set<BlockPos> места = new LinkedHashSet<>();

            for (BlockPos p : HomeGuess.места(мир, new Zones.Зона(x, z, дом.низ(), дом.верх(), 0), who.getBbHeight())) {
                if (!(мир.getBlockState(p).getBlock() instanceof DoorBlock) && !(мир.getBlockState(p.above()).getBlock() instanceof DoorBlock)) {
                    места.add(p.immutable());
                }
            }

            return места;
        } else {
            return Set.of();
        }
    }

    static BlockPos серединаДома(Set<BlockPos> места) {
        if (места.isEmpty()) {
            return null;
        }

        double сx = 0.0;
        double сz = 0.0;

        for (BlockPos p : места) {
            сx += p.getX() + 0.5;
            сz += p.getZ() + 0.5;
        }

        сx /= места.size();
        сz /= места.size();
        BlockPos лучше = null;
        double ближе = Double.MAX_VALUE;

        for (BlockPos p : места) {
            double даль = Math.pow(p.getX() + 0.5 - сx, 2.0) + Math.pow(p.getZ() + 0.5 - сz, 2.0);
            if (даль < ближе) {
                ближе = даль;
                лучше = p;
            }
        }

        return лучше;
    }

    private static Burrow вДом(BoryaEntity who, ServerLevel мир) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом != null && дом.углыX().length >= 3 && !(Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > 32.0)) {
            double[] x = new double[дом.углыX().length];
            double[] z = new double[дом.углыZ().length];

            for (int i = 0; i < x.length; i++) {
                x[i] = дом.углыX()[i];
                z[i] = дом.углыZ()[i];
            }

            List<BlockPos> места = HomeGuess.места(мир, new Zones.Зона(x, z, дом.низ(), дом.верх(), 0), who.getBbHeight());
            BlockPos лучше = null;
            double ближе = 256.0;

            for (BlockPos p : места) {
                double даль = p.distToCenterSqr(who.position());
                if (даль < ближе) {
                    ближе = даль;
                    лучше = p;
                }
            }

            if (лучше == null) {
                return null;
            }

            Direction вдоль = Direction.NORTH;

            for (Direction d : Plane.HORIZONTAL) {
                if (места.contains(лучше.relative(d))) {
                    вдоль = d;
                    break;
                }
            }

            return new Burrow(Burrow.Вид.ДОМ, лучше.immutable(), List.of(), лучше.immutable(), вдоль, List.of(), List.of());
        } else {
            return null;
        }
    }

    private static Burrow вСтену(BoryaEntity who, ServerLevel мир) {
        BlockPos у = who.blockPosition();
        Burrow лучше = null;
        double дешевле = Double.MAX_VALUE;
        int есть = блоков(who);

        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos ф1 = у.offset(dx, dy, dz);
                    if (стоятьМожно(мир, ф1)) {
                        for (Direction вглубь : Plane.HORIZONTAL) {
                            Direction вбок = вглубь.getClockWise();
                            BlockPos ф2 = ф1.relative(вбок);
                            BlockPos н1 = ф1.relative(вглубь);
                            BlockPos н2 = н1.relative(вбок);
                            if (стоятьМожно(мир, ф2) && никого(мир, who, List.of(ф1, ф2, ф1.above(), ф2.above()))) {
                                List<BlockPos> копать = List.of(н1.above(), н1, н2.above(), н2);
                                double время = время(who, мир, копать);
                                if (!(время < 0.0)) {
                                    List<BlockPos> вокруг = List.of(
                                        н1.relative(вглубь),
                                        н1.above().relative(вглубь),
                                        н2.relative(вглубь),
                                        н2.above().relative(вглубь),
                                        н1.relative(вбок.getOpposite()),
                                        н1.above().relative(вбок.getOpposite()),
                                        н2.relative(вбок),
                                        н2.above().relative(вбок),
                                        н1.above(2),
                                        н2.above(2),
                                        н1.below(),
                                        н2.below()
                                    );
                                    if (твёрдое(мир, вокруг) && сухо(мир, копать) && есть + выпадет(who, мир, копать) >= 4) {
                                        double цена = время + Math.sqrt(ф1.distSqr(у)) * 5.0;
                                        if (цена < дешевле) {
                                            дешевле = цена;
                                            лучше = new Burrow(
                                                Burrow.Вид.СТЕНА,
                                                ф1.immutable(),
                                                копать,
                                                н1.immutable(),
                                                вбок,
                                                List.of(ф1, ф2, ф1.above(), ф2.above()),
                                                List.of(ф1.above(), ф1)
                                            );
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        return лучше;
    }

    private static Burrow вниз(BoryaEntity who, ServerLevel мир) {
        BlockPos у = who.blockPosition();
        Burrow лучше = null;
        double дешевле = Double.MAX_VALUE;
        int есть = блоков(who);

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos р1 = у.offset(dx, dy, dz);
                    if (стоятьМожно(мир, р1)) {
                        for (Direction вдоль : Plane.HORIZONTAL) {
                            Direction вбок = вдоль.getClockWise();
                            BlockPos р2 = р1.relative(вдоль);
                            BlockPos т1 = р1.below();
                            BlockPos т2 = р2.below();
                            if (пусто(мир, р2) && пусто(мир, р2.above()) && никого(мир, who, List.of(р1, р2))) {
                                List<BlockPos> копать = List.of(т1, т2);
                                double время = время(who, мир, копать);
                                if (!(время < 0.0)) {
                                    List<BlockPos> вокруг = List.of(
                                        т1.relative(вдоль.getOpposite()),
                                        т2.relative(вдоль),
                                        т1.relative(вбок),
                                        т1.relative(вбок.getOpposite()),
                                        т2.relative(вбок),
                                        т2.relative(вбок.getOpposite()),
                                        т1.below(),
                                        т2.below()
                                    );
                                    if (твёрдое(мир, вокруг) && сухо(мир, копать) && есть + выпадет(who, мир, копать) >= 2) {
                                        double цена = время + Math.sqrt(р1.distSqr(у)) * 5.0;
                                        if (цена < дешевле) {
                                            дешевле = цена;
                                            лучше = new Burrow(Burrow.Вид.ВНИЗ, р1.immutable(), копать, т1.immutable(), вдоль, List.of(р1, р2), List.of(р1, р2));
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        return лучше;
    }

    boolean ниша() {
        return this.вид == Burrow.Вид.СТЕНА;
    }

    static boolean вРост(BoryaEntity who) {
        BlockPos ноги = who.blockPosition();
        return who.level().getBlockState(ноги).getCollisionShape(who.level(), ноги).isEmpty()
            && who.level().getBlockState(ноги.above()).getCollisionShape(who.level(), ноги.above()).isEmpty();
    }

    void лицомКВыходу(BoryaEntity who) {
        for (Direction к : Plane.HORIZONTAL) {
            if (this.лечь.relative(к).equals(this.стоять)) {
                уложить(who, this.лечь, к);
                return;
            }
        }
    }

    private static boolean стоятьМожно(ServerLevel мир, BlockPos p) {
        return пусто(мир, p) && пусто(мир, p.above()) && мир.getBlockState(p.below()).isFaceSturdy(мир, p.below(), Direction.UP);
    }

    private static boolean никого(ServerLevel мир, BoryaEntity who, List<BlockPos> где) {
        for (BlockPos p : где) {
            if (!мир.getEntitiesOfClass(LivingEntity.class, new AABB(p), е -> е != who).isEmpty()) {
                return false;
            }
        }

        return true;
    }

    private static Mob злойВ(ServerLevel мир, BlockPos где) {
        List<Mob> злые = мир.getEntitiesOfClass(Mob.class, new AABB(где), кто -> кто.isAlive() && Enemies.злой(кто));
        return злые.isEmpty() ? null : злые.get(0);
    }

    private static boolean пусто(ServerLevel мир, BlockPos p) {
        BlockState s = мир.getBlockState(p);
        return s.getFluidState().isEmpty() && (s.isAir() || s.canBeReplaced());
    }

    private static boolean твёрдое(ServerLevel мир, List<BlockPos> где) {
        for (BlockPos p : где) {
            BlockState s = мир.getBlockState(p);
            if (!s.getFluidState().isEmpty() || !s.isCollisionShapeFullBlock(мир, p)) {
                return false;
            }
        }

        return true;
    }

    private static boolean сухо(ServerLevel мир, List<BlockPos> где) {
        for (BlockPos p : где) {
            for (Direction d : Direction.values()) {
                if (!мир.getFluidState(p.relative(d)).isEmpty()) {
                    return false;
                }
            }
        }

        return true;
    }

    private static double время(BoryaEntity who, ServerLevel мир, List<BlockPos> где) {
        double всего = 0.0;

        for (BlockPos p : где) {
            BlockState s = мир.getBlockState(p);
            if (s.isAir() || мир.getBlockEntity(p) != null || !s.isCollisionShapeFullBlock(мир, p)) {
                return -1.0;
            }

            double тиков = Breaking.ticks(мир, p, s, лучшийДля(who, s));
            if (тиков > 60.0) {
                return -1.0;
            }

            всего += тиков;
        }

        return всего;
    }

    static ItemStack лучшийДля(BoryaEntity who, BlockState s) {
        ItemStack лучше = who.getMainHandItem();
        double дешевле = Breaking.perHardness(s, лучше, 0.0, 1.0, true);
        boolean добыча = Breaking.сДобычей(s, лучше);

        for (int i = 0; i < who.bag().getContainerSize(); i++) {
            ItemStack с = who.bag().getItem(i);
            double цена = Breaking.perHardness(s, с, 0.0, 1.0, true);
            boolean сДобычей = Breaking.сДобычей(s, с);
            if (Breaking.лучшеДляДобычи(сДобычей, цена, добыча, дешевле)) {
                дешевле = цена;
                лучше = с;
                добыча = сДобычей;
            }
        }

        return лучше;
    }

    private static int выпадет(BoryaEntity who, ServerLevel мир, List<BlockPos> где) {
        int всего = 0;

        for (BlockPos p : где) {
            BlockState s = мир.getBlockState(p);
            ItemStack чем = лучшийДля(who, s);
            if ((!s.requiresCorrectToolForDrops() || чем.isCorrectToolForDrops(s)) && Moves.canLayWith(new ItemStack(s.getBlock().asItem()))) {
                всего++;
            }
        }

        return всего;
    }

    static int блоков(BoryaEntity who) {
        int всего = Moves.canLayWith(who.getMainHandItem()) ? who.getMainHandItem().getCount() : 0;

        for (int i = 0; i < who.bag().getContainerSize(); i++) {
            ItemStack с = who.bag().getItem(i);
            if (Moves.canLayWith(с)) {
                всего += с.getCount();
            }
        }

        return всего;
    }

    boolean tick(BoryaEntity who, ServerLevel мир) {
        switch (this.шаг) {
            case ИДЁТ:
                return this.идёт(who);
            case КОПАЕТ:
                return this.копает(who, мир);
            case ЗАХОДИТ:
                return this.заходит(who);
            case ЗАКРЫВАЕТ:
                return this.закрывает(who, мир);
            default:
                return true;
        }
    }

    private boolean идёт(BoryaEntity who) {
        if (дошёл(who, this.стоять)) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }

            this.шаг = this.вид == Burrow.Вид.ДОМ ? Burrow.Шаг.ЗАХОДИТ : Burrow.Шаг.КОПАЕТ;
            this.номер = 0;
            return true;
        } else {
            if (this.trip < 0 || who.trip() != this.trip) {
                if (this.trip >= 0 || !who.sendTo(this.стоять)) {
                    McFriend.LOGGER.info("Боря: прячусь — до {} не дойти", this);
                    return false;
                }

                this.trip = who.trip();
            }

            if (++this.шёл > 400) {
                who.stop();
                McFriend.LOGGER.info("Боря: прячусь — до {} не дошёл за {} с", this, 20);
                return false;
            } else {
                return true;
            }
        }
    }

    private boolean копает(BoryaEntity who, ServerLevel мир) {
        while (this.номер < this.копать.size() && мир.getBlockState(this.копать.get(this.номер)).isAir()) {
            this.номер++;
        }

        if (this.номер >= this.копать.size()) {
            this.шаг = this.вид == Burrow.Вид.ВНИЗ ? Burrow.Шаг.ЗАКРЫВАЕТ : Burrow.Шаг.ЗАХОДИТ;
            this.номер = 0;
            this.trip = -1;
            this.шёл = 0;
            if (this.вид == Burrow.Вид.ВНИЗ) {
                уложить(who, this.лечь, this.вдоль);
                this.лёг = true;
            }

            return true;
        } else {
            BlockPos где = this.копать.get(this.номер);
            if (выкопать(who, мир, где, this)) {
                this.номер++;
            }

            return true;
        }
    }

    private boolean заходит(BoryaEntity who) {
        if (дошёл(who, this.лечь)) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }

            who.moveTo(this.лечь.getX() + 0.5, this.лечь.getY(), this.лечь.getZ() + 0.5, who.getYRot(), who.getXRot());
            who.setDeltaMovement(Vec3.ZERO);
            if (this.вид == Burrow.Вид.ДОМ) {
                уложить(who, this.лечь, this.вдоль);
                this.лёг = true;
                this.шаг = Burrow.Шаг.ЛЕЖИТ;
            } else {
                this.шаг = Burrow.Шаг.ЗАКРЫВАЕТ;
                this.номер = 0;
            }

            return true;
        } else {
            if (this.trip < 0 || who.trip() != this.trip) {
                if (this.trip >= 0 || !who.sendTo(this.лечь)) {
                    McFriend.LOGGER.info("Боря: прячусь — в {} не зайти", this);
                    return false;
                }

                this.trip = who.trip();
            }

            if (++this.шёл > 400) {
                who.stop();
                return false;
            } else {
                return true;
            }
        }
    }

    private boolean закрывает(BoryaEntity who, ServerLevel мир) {
        if (this.пауза > 0) {
            this.пауза--;
            return true;
        }

        while (this.номер < this.закрыть.size() && !пусто(мир, this.закрыть.get(this.номер))) {
            this.номер++;
        }

        if (this.номер >= this.закрыть.size()) {
            who.нораОткрыть(this.открыть);
            who.нораВход(this.закрыть);
            if (!this.лёг) {
                уложить(who, this.лечь, this.вдоль);
                this.лёг = true;
            }

            this.шаг = Burrow.Шаг.ЛЕЖИТ;
            McFriend.LOGGER.info("Боря: спрятался — {}", this);
            return true;
        } else {
            BlockPos куда = null;

            for (int i = this.номер; i < this.закрыть.size() && куда == null; i++) {
                BlockPos где = this.закрыть.get(i);
                if (пусто(мир, где) && злойВ(мир, где) == null) {
                    куда = где;
                }
            }

            if (куда == null) {
                long сейчас = мир.getGameTime();
                if (this.толкнул < 2 && сейчас >= this.толкнутьВ) {
                    for (int i = this.номер; i < this.закрыть.size(); i++) {
                        Mob злой = злойВ(мир, this.закрыть.get(i));
                        if (злой != null) {
                            this.толкнул++;
                            this.толкнутьВ = сейчас + 12L;
                            Bunker.оттолкнуть(who, злой);
                            break;
                        }
                    }
                }

                return true;
            } else {
                if (who.getBoundingBox().intersects(new AABB(куда))) {
                    BlockPos своя = who.blockPosition();
                    who.moveTo(своя.getX() + 0.5, who.getY(), своя.getZ() + 0.5, who.getYRot(), who.getXRot());
                    if (who.getBoundingBox().intersects(new AABB(куда))) {
                        McFriend.LOGGER.info("Боря: прячусь — блок встал бы в меня, {}", this);
                        return false;
                    }
                }

                if (!поставить(who, мир, куда)) {
                    McFriend.LOGGER.info("Боря: закрыться нечем — лежу как есть, {}", this);
                    who.нораОткрыть(this.открыть);
                    who.нораВход(this.закрыть);
                    this.шаг = Burrow.Шаг.ЛЕЖИТ;
                    return true;
                } else {
                    this.пауза = who.hurtTime <= 0 && !who.враги().рядом(who, 5.0) ? 5 : 0;
                    return true;
                }
            }
        }
    }

    static boolean выкопать(BoryaEntity who, ServerLevel мир, BlockPos где, Object чей) {
        BlockState s = мир.getBlockState(где);
        if (!s.isAir() && !(s.getDestroySpeed(мир, где) < 0.0F)) {
            Burrow.Ход ход = ходы(чей);
            if (!где.equals(ход.где)) {
                ход.где = где;
                ход.сделано = 0.0;
                ход.взмах = 0;
                who.инструментДля(s);
            }

            Vec3 середина = Vec3.atCenterOf(где);
            Gaze.глазами(who, середина);
            if (ход.взмах++ % 6 == 0) {
                who.swing(InteractionHand.MAIN_HAND);
                SoundType звук = s.getSoundType();
                мир.playSound((Player)null, где, звук.getHitSound(), SoundSource.BLOCKS, (звук.getVolume() + 1.0F) / 8.0F, звук.getPitch() * 0.5F);
                мир.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), середина.x, середина.y, середина.z, 6, 0.3, 0.3, 0.3, 0.02);
            }

            double тиков = Math.max(1.0, Breaking.ticksКакНаЗемле(мир, где, s, who));
            ход.сделано += 1.0 / тиков;
            мир.destroyBlockProgress(who.getId(), где, Math.min(9, (int)(ход.сделано * 10.0)));
            if (ход.сделано < 1.0) {
                return false;
            }

            мир.destroyBlockProgress(who.getId(), где, -1);
            мир.destroyBlock(где, true, who);
            who.подобрать(где);
            ход.где = null;
            return true;
        } else {
            мир.destroyBlockProgress(who.getId(), где, -1);
            return true;
        }
    }

    private static Burrow.Ход ходы(Object чей) {
        return ХОДЫ.computeIfAbsent(чей, к -> new Burrow.Ход());
    }

    static boolean поставить(BoryaEntity who, ServerLevel мир, BlockPos где) {
        ItemStack чем = Moves.canLayWith(who.getMainHandItem()) ? who.getMainHandItem() : ItemStack.EMPTY;
        if (чем.isEmpty() && who.bag() instanceof МешокБори мешок) {
            мешок.дополнитьБлоки();

            for (int i : МешокБори.БЛОКИ) {
                if (чем.isEmpty() && Moves.canLayWith(мешок.getItem(i))) {
                    чем = мешок.getItem(i);
                }
            }
        }

        for (int i = 0; чем.isEmpty() && i < who.bag().getContainerSize(); i++) {
            if (Moves.canLayWith(who.bag().getItem(i))) {
                чем = who.bag().getItem(i);
            }
        }

        if (чем.isEmpty()) {
            return false;
        }

        BlockState s = ((BlockItem)чем.getItem()).getBlock().defaultBlockState();
        мир.setBlock(где, s, 3);
        мир.playSound((Player)null, где, s.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
        мир.gameEvent(GameEvent.BLOCK_PLACE, где, Context.of(who, s));
        who.swing(InteractionHand.MAIN_HAND);
        Gaze.глазами(who, Vec3.atCenterOf(где));
        чем.shrink(1);
        return true;
    }

    static void уложить(BoryaEntity who, BlockPos где, Direction вдоль) {
        who.stop();
        who.setDeltaMovement(Vec3.ZERO);
        who.moveTo(где.getX() + 0.5, где.getY(), где.getZ() + 0.5, вдоль.toYRot(), 0.0F);
        who.setYBodyRot(вдоль.toYRot());
        who.setYHeadRot(вдоль.toYRot());
    }

    private static boolean дошёл(BoryaEntity who, BlockPos где) {
        double dx = who.getX() - (где.getX() + 0.5);
        double dz = who.getZ() - (где.getZ() + 0.5);
        return dx * dx + dz * dz <= 0.2025 && Math.abs(who.getY() - где.getY()) < 1.0;
    }

    static boolean открыть(BoryaEntity who, ServerLevel мир, Object чей) {
        List<BlockPos> что = new ArrayList<>(who.нораОткрыть());

        while (!что.isEmpty() && мир.getBlockState(что.get(0)).isAir()) {
            что.remove(0);
        }

        who.нораОткрыть(что);
        if (что.isEmpty()) {
            return true;
        }

        if (выкопать(who, мир, что.get(0), чей)) {
            что.remove(0);
            who.нораОткрыть(что);
        }

        return что.isEmpty();
    }

    enum Вид {
        ДОМ,
        СТЕНА,
        ВНИЗ;
    }

    private static final class Ход {
        BlockPos где;
        double сделано;
        int взмах;
    }

    enum Шаг {
        ИДЁТ,
        КОПАЕТ,
        ЗАХОДИТ,
        ЗАКРЫВАЕТ,
        ЛЕЖИТ;
    }
}
