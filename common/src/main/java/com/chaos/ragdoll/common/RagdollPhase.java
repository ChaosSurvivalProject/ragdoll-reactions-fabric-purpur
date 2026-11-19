// 所属模块：common / 职责：布娃娃状态机阶段枚举 / 依赖：无 / 线程约束：不可变
package com.chaos.ragdoll.common;

/** 状态机阶段：DISABLED → IDLE → RAGDOLL → GETTING_UP → COOLDOWN → IDLE，另有 DESYNC。 */
public enum RagdollPhase {
    DISABLED,     // 总开关关 / 世界禁用
    IDLE,         // 空闲，可被触发
    RAGDOLL,      // 布娃娃进行中
    GETTING_UP,   // 起身中，禁止二次触发
    COOLDOWN,     // 冷却中
    DESYNC;       // 握手丢失 / 重连中

    public static RagdollPhase fromWire(String s) {
        if (s == null) return DESYNC;
        for (RagdollPhase p : values()) {
            if (p.name().equalsIgnoreCase(s)) return p;
        }
        return DESYNC;
    }

    /** 是否允许进入新的布娃娃。 */
    public boolean canTrigger() {
        return this == IDLE;
    }
}
