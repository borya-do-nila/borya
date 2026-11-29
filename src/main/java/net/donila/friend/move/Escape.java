package net.donila.friend.move;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;

public final class Escape {
    private static final int NODES = 800;
    private static final int RADIUS = 10;

    private Escape() {
    }

    public static Route find(BlockGetter level, BlockPos start, Moves.Body body, Heat heat) {
        return find(level, start, body, heat, 5);
    }

    public static Route find(BlockGetter level, BlockPos start, Moves.Body body, Hazard heat, int enough) {
        return find(level, start, body, heat, enough, 10, 800);
    }

    public static Route find(BlockGetter level, BlockPos start, Moves.Body body, Hazard heat, int enough, int радиус, int клеток) {
        return find(level, start, body, heat, enough, радиус, клеток, Set.of());
    }

    public static Route find(BlockGetter level, BlockPos start, Moves.Body body, Hazard heat, int enough, int радиус, int клеток, Set<Router.Leap> нельзя) {
        Moves.Body light = new Moves.Body(
            body.walkCost(), body.stepHeight(), body.height(), false, body.width(), body.honest(), body.airKeep(), Moves.Digging.NO, Moves.Laying.NO, false
        );
        Set<BlockPos> burning = new HashSet<>();

        for (BlockPos cell : List.of(start, start.above())) {
            if (Terrain.burning(level, cell)
                || level.getBlockState(cell).is(Blocks.FIRE)
                || level.getBlockState(cell).is(Blocks.SOUL_FIRE)
                || Terrain.litCampfire(level.getBlockState(cell))) {
                burning.add(cell.immutable());
            }
        }

        if (!burning.isEmpty()) {
            for (BlockPos cell : BlockPos.betweenClosed(start.offset(-3, -1, -3), start.offset(3, 2, 3))) {
                FluidState fluid = level.getFluidState(cell);
                boolean flowing = fluid.is(FluidTags.LAVA) && !fluid.isSource();
                if (flowing || level.getBlockState(cell).is(Blocks.FIRE) || level.getBlockState(cell).is(Blocks.SOUL_FIRE)) {
                    burning.add(cell.immutable());
                }
            }

            level = new Carved(level, burning);
        }

        PriorityQueue<Escape.Node> open = new PriorityQueue<>(Comparator.comparingDouble(Escape.Node::cost));
        Map<BlockPos, Double> best = new HashMap<>();
        List<Move> moves = new ArrayList<>(16);
        Escape.Node first = new Escape.Node(start, 0.0, null, null);
        open.add(first);
        best.put(start, 0.0);
        int startHeat = heat.body(start);
        Escape.Node warmer = null;
        int warmerHeat = startHeat;
        int visited = 0;

        while (!open.isEmpty() && visited < клеток) {
            Escape.Node node = open.poll();
            if (!(node.cost() > best.get(node.pos()))) {
                visited++;
                int here = heat.body(node.pos());
                if (node != first && here >= enough) {
                    return route(node, visited);
                }

                if (node != first && here > warmerHeat) {
                    warmer = node;
                    warmerHeat = here;
                }

                moves.clear();
                Moves.from(level, node.pos(), light, moves);

                for (Move move : moves) {
                    if (move.kind() != Move.Kind.JUMP
                        && move.kind() != Move.Kind.DROP
                        && (нельзя.isEmpty() || !нельзя.contains(new Router.Leap(move.from(), move.to())))
                        && start.closerThan(move.to(), радиус)) {
                        double cost = node.cost() + move.cost() + heat.toll(move.to(), light.walkCost());
                        Double known = best.get(move.to());
                        if (known == null || !(known <= cost)) {
                            best.put(move.to(), cost);
                            open.add(new Escape.Node(move.to(), cost, node, move));
                        }
                    }
                }
            }
        }

        return warmer == null ? Route.NONE : route(warmer, visited);
    }

    private static Route route(Escape.Node end, int visited) {
        List<Move> moves = new ArrayList<>();

        for (Escape.Node node = end; node.move() != null; node = node.parent()) {
            moves.add(node.move());
        }

        Collections.reverse(moves);
        return new Route(moves, true, visited, false, 0);
    }

    private record Node(BlockPos pos, double cost, Escape.Node parent, Move move) {
    }
}
