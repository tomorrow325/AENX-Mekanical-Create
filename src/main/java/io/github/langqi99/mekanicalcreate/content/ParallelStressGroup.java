package io.github.langqi99.mekanicalcreate.content;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 并联应力组的现场解析：从给定坐标出发做 BFS，只穿行"通用动力工厂 + 并联开启"的相邻方块。
 * <p>组关系不持久化，每次由这里重建，因此相邻方块被破坏、替换或关闭开关后无需任何失效协议。
 * 未加载区块会被跳过（不构成连通），上限 {@link #MAX_MEMBERS} 台。</p>
 */
public final class ParallelStressGroup {
    /** 单组最多容纳的机器数，防止异常结构把 BFS 撑爆。 */
    public static final int MAX_MEMBERS = 64;

    private static final Direction[] DIRECTIONS = Direction.values();

    private ParallelStressGroup() {
    }

    /**
     * 收集与 {@code origin} 连通的全部并联成员（含自身）。
     * <p>若起点机器未开启并联，返回空列表：未开启的机器不构成任何组，
     * 也不切断别的组（它本身不属于任何组）。</p>
     */
    public static List<SimulationChamberBlockEntity> collect(Level level, BlockPos origin) {
        SimulationChamberBlockEntity start = memberAt(level, origin);
        if (start == null) {
            return List.of();
        }
        List<SimulationChamberBlockEntity> members = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        List<BlockPos> frontier = new ArrayList<>();
        visited.add(origin);
        frontier.add(origin.immutable());
        members.add(start);
        while (!frontier.isEmpty() && members.size() < MAX_MEMBERS) {
            BlockPos current = frontier.removeLast();
            for (Direction side : DIRECTIONS) {
                BlockPos next = current.relative(side);
                if (!visited.add(next)) {
                    continue;
                }
                SimulationChamberBlockEntity member = memberAt(level, next);
                if (member == null) {
                    // 并联关闭的机器同样返回 null：它切断两侧成员之间的连通。
                    continue;
                }
                members.add(member);
                frontier.add(next.immutable());
                if (members.size() >= MAX_MEMBERS) {
                    break;
                }
            }
        }
        return members;
    }

    /**
     * 相邻位点上的并联成员；非通用动力工厂、未加载、或并联关闭时返回 null。
     */
    private static SimulationChamberBlockEntity memberAt(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) {
            return null;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockMekanicalMachine)) {
            return null;
        }
        if (level.getBlockEntity(pos) instanceof SimulationChamberBlockEntity machine
                && machine.isStressParallel()) {
            return machine;
        }
        return null;
    }
}