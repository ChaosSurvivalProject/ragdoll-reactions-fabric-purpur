// 所属模块：common / 职责：起身/中断原因枚举 / 依赖：无 / 线程约束：不可变
package com.chaos.ragdoll.common;

/** RagdollStop 的起身 / 中断原因。 */
public enum GetupReason {
    SHIFT,        // 玩家按 Shift 起身（意图，服务端下令）
    TIMEOUT,      // 超时自动起身
    COMMAND,      // /ragdoll stop
    DEATH,        // 死亡
    LOGOUT,       // 下线
    WORLD_CHANGE, // 切世界
    TELEPORT,     // 传送
    MOUNT,        // 进入载具
    SPECTATOR,    // 切旁观
    DISABLED,     // 被插件 / 配置禁用
    RELOAD,       // 配置重载
    UNKNOWN;

    public static GetupReason fromWire(String s) {
        if (s == null) return UNKNOWN;
        for (GetupReason r : values()) {
            if (r.name().equalsIgnoreCase(s)) return r;
        }
        return UNKNOWN;
    }
}
