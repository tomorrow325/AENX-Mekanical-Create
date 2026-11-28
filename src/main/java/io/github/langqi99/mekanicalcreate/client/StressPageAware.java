package io.github.langqi99.mekanicalcreate.client;

/** GuiSideConfiguration mixin 的鸭子接口：在原生侧配置窗口内切换"应力"子页面。 */
public interface StressPageAware {
    void aenx$setStressPage(boolean on);

    boolean aenx$isStressPage();
}
