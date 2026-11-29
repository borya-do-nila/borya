package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.move.Route;
import net.donila.friend.move.Terrain;
import net.donila.friend.move.Thinker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class BedShelter {
    static final int ДАЛЬ = 50;
    static final int ЗА_ТИК = 400;
    static final int ВНИЗ = 12;
    static final int ПО_ВЫСОТЕ = 24;
    static final int ПУТЕЙ = 8;
    static final int РЯДОМ_С_НЕУДАЧЕЙ = 3;
    private BedShelter.Шаг шаг = BedShelter.Шаг.НЕ_ИЩЕТ;
    private BlockPos откуда;
    private HomeMemory.Дом дом;
    private int кольцо;
    private int вКольце;
    private final List<BedShelter.Место> кандидаты = new ArrayList<>();
    private final List<BlockPos> неудачи = new ArrayList<>();
    private Thinker дорога;
    private BedShelter.Место пробуем;
    private BedShelter.Место нашёл;
    private int путей;
    private int столбов;
    private String итог = "";

    BedShelter.Место место() {
        return this.шаг == BedShelter.Шаг.НАШЁЛ ? this.нашёл : null;
    }

    boolean нет() {
        return this.шаг == BedShelter.Шаг.НЕТ;
    }

    String итог() {
        return this.итог;
    }

    void искать(BoryaEntity who, BlockPos откуда, Set<BlockPos> кроме) {
        this.бросить();
        this.откуда = откуда.immutable();
        this.дом = who.дом().дом();
        this.кольцо = 0;
        this.вКольце = 0;
        this.путей = 0;
        this.столбов = 0;
        this.кандидаты.clear();
        this.неудачи.clear();
        this.неудачи.addAll(кроме);
        this.нашёл = null;
        this.итог = "";
        this.шаг = BedShelter.Шаг.КОЛЬЦА;
    }

    void бросить() {
        if (this.дорога != null) {
            this.дорога.drop();
            this.дорога = null;
        }

        this.шаг = BedShelter.Шаг.НЕ_ИЩЕТ;
    }

    void tick(BoryaEntity who) {
        if (who.level() instanceof ServerLevel мир) {
            switch (this.шаг) {
                case КОЛЬЦА:
                    this.кольца(who, мир);
                    break;
                case ПУТЬ:
                    this.ждатьДорогу(who);
            }
        }
    }

    private void кольца(BoryaEntity who, ServerLevel мир) {
        int осталось = 400;

        while (осталось > 0) {
            if (this.кольцо > 50) {
                this.кандидаты.sort(Comparator.<BedShelter.Место, Boolean>comparing(мx -> !мx.вДоме()).thenComparingDouble(BedShelter.Место::даль));
                this.следующий(who);
                return;
            }

            int r = this.кольцо;

            int длина;
            for (длина = r == 0 ? 1 : 8 * r; this.вКольце < длина && осталось > 0; осталось--) {
                int[] dxz = наКольце(r, this.вКольце);
                if (dxz[0] * dxz[0] + dxz[1] * dxz[1] <= 2500) {
                    this.столбов++;
                    BedShelter.Место м = this.вСтолбе(мир, this.откуда.getX() + dxz[0], this.откуда.getZ() + dxz[1], who.getBbHeight());
                    if (м != null) {
                        this.кандидаты.add(м);
                    }
                }

                this.вКольце++;
            }

            if (this.вКольце < длина) {
                return;
            }

            this.кольцо++;
            this.вКольце = 0;
        }
    }

    private static int[] наКольце(int r, int i) {
        if (r == 0) {
            return new int[]{0, 0};
        }

        int сторона = 2 * r;
        int грань = i / сторона;
        int шаг = i % сторона;

        return switch (грань) {
            case 0 -> new int[]{-r + шаг, -r};
            case 1 -> new int[]{r, -r + шаг};
            case 2 -> new int[]{r - шаг, r};
            default -> new int[]{-r, r - шаг};
        };
    }

    private BedShelter.Место вСтолбе(ServerLevel мир, int x, int z, double рост) {
        if (!мир.hasChunk(x >> 4, z >> 4)) {
            return null;
        }

        int верх = мир.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        int низ = Math.max(верх - 12, this.откуда.getY() - 24);
        MutableBlockPos где = new MutableBlockPos();

        for (int y = Math.min(верх, this.откуда.getY() + 24); y >= низ; y--) {
            где.set(x, y, z);
            if (!(где.distSqr(this.откуда) > 2500.0)) {
                BedShelter.Место м = место(мир, где.immutable(), рост, this.дом, this.откуда);
                if (м != null) {
                    return м;
                }
            }
        }

        return null;
    }

    static BedShelter.Место место(ServerLevel мир, BlockPos голова, double рост, HomeMemory.Дом дом, BlockPos откуда) {
        if (!клетка(мир, голова)) {
            return null;
        }

        BedShelter.Место наКровать = null;

        for (Direction смотрит : Plane.HORIZONTAL) {
            BlockPos встать = годится(мир, голова, смотрит, рост);
            if (встать != null) {
                BedShelter.Место м = new BedShelter.Место(
                    голова, смотрит, встать, дом != null && BoryaBed.вДоме(дом, голова), Math.sqrt(голова.distSqr(откуда))
                );
                if (!встать.equals(голова)) {
                    return м;
                }

                if (наКровать == null) {
                    наКровать = м;
                }
            }
        }

        return наКровать;
    }

    public static BlockPos годится(ServerLevel мир, BlockPos голова, Direction смотрит, double рост) {
        BlockPos ноги = голова.relative(смотрит.getOpposite());
        if (клетка(мир, голова) && клетка(мир, ноги)) {
            for (BlockPos половина : new BlockPos[]{голова, ноги}) {
                for (Direction d : Plane.HORIZONTAL) {
                    BlockPos рядом = половина.relative(d);
                    if (!рядом.equals(голова) && !рядом.equals(ноги) && мир.getFluidState(рядом).isEmpty() && Terrain.standable(мир, рядом, рост)) {
                        return рядом.immutable();
                    }
                }
            }

            return пусто(мир, голова.above()) && пусто(мир, голова.above(2)) ? голова.immutable() : null;
        } else {
            return null;
        }
    }

    static boolean клетка(ServerLevel мир, BlockPos к) {
        BlockState s = мир.getBlockState(к);
        if (s.getFluidState().isEmpty() && !s.is(BlockTags.FIRE) && (s.isAir() || s.canBeReplaced())) {
            BlockPos под = к.below();
            return !мир.getBlockState(под).isFaceSturdy(мир, под, Direction.UP) ? false : подКрышей(мир, к) && !уДвери(мир, к);
        } else {
            return false;
        }
    }

    static boolean подКрышей(ServerLevel мир, BlockPos к) {
        return мир.getHeightmapPos(Types.MOTION_BLOCKING, к).getY() > к.getY() + 1;
    }

    private static boolean уДвери(ServerLevel мир, BlockPos к) {
        for (Direction d : Plane.HORIZONTAL) {
            BlockState s = мир.getBlockState(к.relative(d));
            if (s.getBlock() instanceof DoorBlock || s.getBlock() instanceof FenceGateBlock || s.getBlock() instanceof TrapDoorBlock) {
                return true;
            }
        }

        return false;
    }

    private static boolean пусто(ServerLevel мир, BlockPos к) {
        return мир.getBlockState(к).getCollisionShape(мир, к).isEmpty() && мир.getFluidState(к).isEmpty();
    }

    private void следующий(BoryaEntity who) {
        this.кандидаты.removeIf(м -> this.уНеудачи(м.голова()));
        if (this.кандидаты.isEmpty()) {
            this.кончить(String.format(Locale.ROOT, "под крышей мест нет до %d бл, столбов %d, путей %d", 50, this.столбов, this.путей));
        } else if (this.путей >= 8) {
            this.кончить(String.format(Locale.ROOT, "до %d ближних не дойти, столбов %d", this.путей, this.столбов));
        } else {
            this.пробуем = this.кандидаты.remove(0);
            this.путей++;
            this.дорога = Thinker.start(who.level(), who.blockPosition(), this.пробуем.встать(), who.body(), 0.0, false);
            this.шаг = BedShelter.Шаг.ПУТЬ;
        }
    }

    private void ждатьДорогу(BoryaEntity who) {
        if (this.дорога != null && this.дорога.ready()) {
            Route ответ = this.дорога.answer();
            this.дорога = null;
            if (ответ.reached()) {
                this.нашёл = this.пробуем;
                this.шаг = BedShelter.Шаг.НАШЁЛ;
                McFriend.LOGGER.info("Боря: навес для кровати — {} (столбов {}, путей {})", this.нашёл.словами(), this.столбов, this.путей);
            } else {
                McFriend.LOGGER.info("Боря: навес для кровати {} — не дойти: {}", this.пробуем.голова().toShortString(), ответ.why());
                this.неудачи.add(this.пробуем.голова());
                this.следующий(who);
            }
        }
    }

    private boolean уНеудачи(BlockPos где) {
        for (BlockPos н : this.неудачи) {
            if (н.distManhattan(где) <= 3) {
                return true;
            }
        }

        return false;
    }

    private void кончить(String почему) {
        this.шаг = BedShelter.Шаг.НЕТ;
        this.итог = почему;
        McFriend.LOGGER.info("Боря: навеса для кровати нет — {}", почему);
    }

    record Место(BlockPos голова, Direction смотрит, BlockPos встать, boolean вДоме, double даль) {
        BlockPos ноги() {
            return this.голова.relative(this.смотрит.getOpposite());
        }

        String словами() {
            return String.format(
                Locale.ROOT,
                "%s%s, %.0f бл от старой, встать %s",
                this.голова.toShortString(),
                this.вДоме ? " в доме" : "",
                this.даль,
                this.встать.equals(this.голова) ? "на кровать" : "рядом"
            );
        }
    }

    private enum Шаг {
        НЕ_ИЩЕТ,
        КОЛЬЦА,
        ПУТЬ,
        НАШЁЛ,
        НЕТ;
    }
}
