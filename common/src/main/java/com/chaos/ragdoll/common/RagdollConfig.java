// 所属模块：common / 职责：配置 schema（协议与配置结构的唯一真源，防止插件/客户端漂移） / 依赖：java.util / 线程约束：不可变快照
package com.chaos.ragdoll.common;

import java.util.List;

/**
 * 配置 schema（对应 plugins/ragdoll-purpur/config.yml）。
 * 定义在 common，插件侧只做解析，客户端通过 ConfigSync 收到压缩后的字段子集。
 * 默认值为提示文第 9 节（非源端 A 的 128m/s / 60tick）。
 */
public final class RagdollConfig {
    // 同步到客户端的子集（ConfigSync 承载）
    public final int configVersion;
    public final boolean enabled;
    public final double sensitivity;
    public final double launchSpeedClamp;
    public final long cooldownMs;
    public final boolean affectCreative;
    public final List<String> damageCauses;
    public final List<String> ragdollOnHitItems;
    public final long maxDurationMs;
    public final int stateHz;

    // 仅服务端使用
    public final double minImpact;
    public final boolean autoGetupOnTimeout;
    public final double impactDamageMultiplier;
    public final boolean applyImpactDamage;
    public final int broadcastRadius;
    public final int maxPayloadBytes;
    public final boolean useLargePayloadSplit;

    public RagdollConfig(
            int configVersion, boolean enabled, double sensitivity, double launchSpeedClamp,
            long cooldownMs, boolean affectCreative, List<String> damageCauses, List<String> ragdollOnHitItems,
            long maxDurationMs, int stateHz, double minImpact, boolean autoGetupOnTimeout,
            double impactDamageMultiplier, boolean applyImpactDamage, int broadcastRadius,
            int maxPayloadBytes, boolean useLargePayloadSplit) {
        this.configVersion = configVersion;
        this.enabled = enabled;
        this.sensitivity = sensitivity;
        this.launchSpeedClamp = launchSpeedClamp;
        this.cooldownMs = cooldownMs;
        this.affectCreative = affectCreative;
        this.damageCauses = List.copyOf(damageCauses);
        this.ragdollOnHitItems = List.copyOf(ragdollOnHitItems);
        this.maxDurationMs = maxDurationMs;
        this.stateHz = stateHz;
        this.minImpact = minImpact;
        this.autoGetupOnTimeout = autoGetupOnTimeout;
        this.impactDamageMultiplier = impactDamageMultiplier;
        this.applyImpactDamage = applyImpactDamage;
        this.broadcastRadius = broadcastRadius;
        this.maxPayloadBytes = maxPayloadBytes;
        this.useLargePayloadSplit = useLargePayloadSplit;
    }

    /** 默认配置（config.yml 缺失 / 解析失败时回退）。 */
    public static RagdollConfig defaults() {
        return new RagdollConfig(
                1, true, 1.0, 3.0, 3000L, false,
                List.of("BLOCK_EXPLOSION", "ENTITY_EXPLOSION", "FLY_INTO_WALL", "FALLING_BLOCK", "CRAMMING"),
                List.of(), 15000L, 10,
                0.5, true, 1.0, false, 64, 32767, true);
    }
}
