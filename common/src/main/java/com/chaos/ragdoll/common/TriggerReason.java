// 所属模块：common / 职责：触发布娃娃的原因枚举（字符串序列化，兼容版本增删） / 依赖：无 / 线程约束：不可变
package com.chaos.ragdoll.common;

/** 触发源。用字符串名序列化（非序号），兼容枚举项增删。 */
public enum TriggerReason {
    CRASH,        // 猛烈撞墙 / 撞地（FLY_INTO_WALL）
    RUN_OVER,     // 被载具 / 生物碾压
    SHARP_TURN,   // 高速急转向 / 速度突变
    EXPLOSION,    // 爆炸
    MELEE_HIT,    // 近战受击（白名单物品 tag）
    PROJECTILE,   // 弹射物
    FALL,         // 摔落
    LIGHTNING,    // 雷击（源端独立 handler）
    CUSTOM_API,   // 插件 API / 命令
    UNKNOWN;      // 未知降级值（反序列化兜底）

    /** 从字符串解析，未知返回 UNKNOWN（不抛异常）。 */
    public static TriggerReason fromWire(String s) {
        if (s == null) return UNKNOWN;
        for (TriggerReason r : values()) {
            if (r.name().equalsIgnoreCase(s)) return r;
        }
        return UNKNOWN;
    }

    /**
     * 由 Bukkit DamageCause 名映射到触发原因（插件侧调用，用字符串避免 common 依赖 Bukkit）。
     * 纯映射，不含 Bukkit 类型。
     */
    public static TriggerReason forCause(String causeName) {
        if (causeName == null) return UNKNOWN;
        return switch (causeName.toUpperCase()) {
            case "FLY_INTO_WALL", "CONTACT" -> CRASH;
            case "ENTITY_ATTACK", "ENTITY_SWEEP_ATTACK" -> MELEE_HIT;
            case "PROJECTILE" -> PROJECTILE;
            case "FALL" -> FALL;
            case "BLOCK_EXPLOSION", "ENTITY_EXPLOSION" -> EXPLOSION;
            case "LIGHTNING" -> LIGHTNING;
            default -> UNKNOWN;
        };
    }
}
