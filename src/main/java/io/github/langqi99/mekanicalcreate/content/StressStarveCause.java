package io.github.langqi99.mekanicalcreate.content;

/**
 * 应力不足的成因，供客户端界面给出针对性提示。
 * <p>当前应力门槛只有两道判定：未接入传动网络、网络未转动（含过载停转）。
 * 过载时 Create 会把网络转速归零，因此"容量不足"无法与"未转动"稳定区分，二者合并为 {@link #NO_ROTATION}。</p>
 */
public enum StressStarveCause {
    /** 未出现应力不足。 */
    NONE("gui.aenx_mekanical_create.stress_config.warning"),
    /** 应力输入面为"无"，未接入任何传动网络。 */
    NO_NETWORK("gui.aenx_mekanical_create.stress_config.warning.no_network"),
    /** 已接入网络，但网络没有转动（过载停转也归入此档）。 */
    NO_ROTATION("gui.aenx_mekanical_create.stress_config.warning.no_rotation"),
    /** 多方块结构内没有任何应力接口，结构可以成形但无法取得应力。 */
    NO_INTERFACE("gui.aenx_mekanical_create.stress_config.warning.no_interface");

    private final String translationKey;

    StressStarveCause(String translationKey) {
        this.translationKey = translationKey;
    }

    public String translationKey() {
        return translationKey;
    }

    public static StressStarveCause byOrdinal(int ordinal) {
        StressStarveCause[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : NONE;
    }
}
