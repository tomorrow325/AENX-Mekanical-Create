package io.github.langqi99.mekanicalcreate.content;

import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

/**
 * 在多个可接入传动的候选源之间选出唯一的应力上报者。
 * <p>判据顺序固定为 {@code |RPM| → 网络容量 → 坐标}：
 * 先取转速绝对值更大者，再取网络容量更大者，最后按方块坐标稳定排序取其一。
 * 单方块并联组与多方块应力接口共用这一份逻辑。</p>
 */
public final class StressSourceElection {
    /** 一个已接入 Create 网络的候选源。 */
    public record Candidate(BlockPos pos, double rpm, long capacity) {
    }

    /** 判据的固定顺序；{@link #elect} 取排序后的第一个。 */
    public static final Comparator<Candidate> ORDER = (left, right) -> {
        int byRpm = Double.compare(Math.abs(right.rpm()), Math.abs(left.rpm()));
        if (byRpm != 0) {
            return byRpm;
        }
        int byCapacity = Long.compare(Math.max(0, right.capacity()), Math.max(0, left.capacity()));
        if (byCapacity != 0) {
            return byCapacity;
        }
        int byX = Integer.compare(left.pos().getX(), right.pos().getX());
        if (byX != 0) {
            return byX;
        }
        int byY = Integer.compare(left.pos().getY(), right.pos().getY());
        if (byY != 0) {
            return byY;
        }
        return Integer.compare(left.pos().getZ(), right.pos().getZ());
    };

    private StressSourceElection() {
    }

    /**
     * 返回唯一胜者；传入的候选必须都已接入网络。
     * <p>停转（含过载归零）的网络仍可能当选：若这时把锚点让给"没有候选"，
     * 整组会瞬间释放需求使网络恢复，随后又重新计费，形成每几 tick 一次的抖动。
     * 保留锚点让网络维持过载状态，全组按"网络未转动"统一停工才是稳定行为。</p>
     */
    public static Optional<Candidate> elect(Collection<Candidate> candidates) {
        return candidates.stream().min(ORDER);
    }

    /** 从一根已接入网络的轴构造候选；未入网时返回 null。取的是该轴自身的网络，不含组锚点转发。 */
    @Nullable
    public static Candidate of(BlockPos pos, MachineShaft shaft) {
        if (!shaft.hasNetwork()) {
            return null;
        }
        return new Candidate(pos.immutable(), shaft.ownRpm(), shaft.ownCapacitySu());
    }
}