package io.github.langqi99.mekanicalcreate.content;

import java.util.Locale;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

/** 应力输入面（相对机器正面）。正面是操作面，不参与选择；NONE 表示未耦合任何面。 */
public enum StressSocket implements StringRepresentable {
    NONE,
    BACK,
    LEFT,
    RIGHT,
    TOP,
    BOTTOM;

    /** 新放置机器的默认输入面：朝向右侧（与可配置化之前的行为一致）。 */
    public static final StressSocket DEFAULT = RIGHT;

    /** 把相对面换算为绝对方向；NONE 返回 null。 */
    @Nullable
    public Direction absolute(Direction front) {
        return switch (this) {
            case NONE -> null;
            case BACK -> front.getOpposite();
            case LEFT -> front.getCounterClockWise();
            case RIGHT -> front.getClockWise();
            case TOP -> Direction.UP;
            case BOTTOM -> Direction.DOWN;
        };
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
