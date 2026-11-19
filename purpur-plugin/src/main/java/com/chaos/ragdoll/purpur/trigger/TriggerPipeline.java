// 所属模块：purpur-plugin.trigger / 职责：判定管线（单 tick 内完成冲击计算→冷却→原子写入状态机） / 依赖：common + state + config / 线程约束：Bukkit 主线程
package com.chaos.ragdoll.purpur.trigger;

import com.chaos.ragdoll.common.*;
import com.chaos.ragdoll.purpur.config.PluginConfig;
import com.chaos.ragdoll.purpur.state.PlayerState;
import com.chaos.ragdoll.purpur.state.StateMachine;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

import org.joml.Vector3f;

/**
 * 判定管线：事件采样 → 门槛检查 → 冲击强度计算 → 冷却 → 初速度 clamp → 写入状态机。
 * 反作弊：客户端上报只作为采样数据；客户端无权触发布娃娃。
 */
public final class TriggerPipeline {
    private final StateMachine states;

    public TriggerPipeline(StateMachine states) {
        this.states = states;
    }

    /** 伤害类事件入口（受击/撞墙/摔落/碾压/弹射物）。 */
    public TriggerResult onDamage(Player player, DamageCause cause, double finalDamage, Vector3f awayDirection) {
        RagdollConfig cfg = PluginConfig.get();
        if (!isCauseAllowed(cfg, cause)) return TriggerResult.reject("cause 不在白名单: " + cause);
        return evaluate(player, TriggerReason.forCause(cause.name()), finalDamage, awayDirection, false);
    }

    /** 爆炸类事件入口。 */
    public TriggerResult onExplosion(Player player, double power, Vector3f awayDirection) {
        return evaluate(player, TriggerReason.EXPLOSION, power * cfg().impactDamageMultiplier, awayDirection, false);
    }

    /** 客户端运动遥测驱动的急转/冲击判定（对齐源端 ClientMotionSampler）。 */
    public TriggerResult onMotion(Player player, float accel, float speed) {
        RagdollConfig cfg = cfg();
        if (accel < cfg.minImpact * 10.0f) return TriggerResult.reject("加速度未达阈值");
        // 方向未知，用玩家视线前方作为初速度方向（可配置）
        org.bukkit.util.Vector look = player.getLocation().getDirection();
        Vector3f dir = new Vector3f((float) look.getX(), 0.2f, (float) look.getZ()).normalize();
        return evaluate(player, TriggerReason.SHARP_TURN, accel, dir, true);
    }

    /** 手动 / API 触发（CUSTOM_API），跳过冲击阈值但仍走冷却与状态机。 */
    public TriggerResult onManual(Player player, TriggerReason reason, Vector3f direction) {
        return evaluate(player, reason, Double.MAX_VALUE, direction, true /*force*/);
    }

    /** 核心判定。force=true 时跳过 impact 阈值（手动触发）。 */
    private TriggerResult evaluate(Player player, TriggerReason reason, double magnitude,
                                   Vector3f direction, boolean force) {
        long gameTime = player.getServer().getCurrentTick();
        boolean bypass = player.hasPermission("ragdoll.bypass.cooldown");
        if (player.hasPermission("ragdoll.exempt")) return TriggerResult.reject("玩家豁免");
        if (player.getGameMode() == org.bukkit.GameMode.SPECTATOR) return TriggerResult.reject("旁观模式");
        if (!states.canTrigger(player.getUniqueId(), gameTime,
                player.getGameMode() == org.bukkit.GameMode.CREATIVE,
                bypass || player.hasPermission("ragdoll.bypass.creative"))) {
            return TriggerResult.reject("状态机/冷却/创造模式拒绝");
        }

        RagdollConfig cfg = cfg();
        // 冲击强度 = magnitude / sensitivity（灵敏度越高阈值越低）
        double impact = magnitude / Math.max(0.1, cfg.sensitivity);
        if (!force && impact < cfg.minImpact) {
            return TriggerResult.reject("冲击强度不足: " + String.format("%.2f", impact));
        }

        // 初速度：方向 × clamp(impact, launch-speed-clamp)
        float speed = (float) Math.min(cfg.launchSpeedClamp, Math.max(0.0, impact));
        Vector3f impulse = (direction == null ? new Vector3f(0, 1, 0) : direction).normalize().mul(speed);

        long seq = states.enterRagdoll(player.getUniqueId(), reason, gameTime);
        return TriggerResult.accepted(reason, seq, impulse, gameTime);
    }

    private RagdollConfig cfg() {
        return PluginConfig.get();
    }

    /** DamageCause 白名单（普通扣血默认不触发）。 */
    static boolean isCauseAllowed(RagdollConfig cfg, DamageCause cause) {
        for (String s : cfg.damageCauses) {
            if (s.equalsIgnoreCase(cause.name())) return true;
        }
        return false;
    }

    /** 判定结果。 */
    public static final class TriggerResult {
        public final boolean accepted;
        public final TriggerReason reason;
        public final long seq;
        public final Vector3f impulse;
        public final long gameTime;
        public final String rejectReason;

        private TriggerResult(boolean accepted, TriggerReason reason, long seq,
                              Vector3f impulse, long gameTime, String rejectReason) {
            this.accepted = accepted;
            this.reason = reason;
            this.seq = seq;
            this.impulse = impulse;
            this.gameTime = gameTime;
            this.rejectReason = rejectReason;
        }

        static TriggerResult accepted(TriggerReason reason, long seq, Vector3f impulse, long gameTime) {
            return new TriggerResult(true, reason, seq, impulse, gameTime, null);
        }

        static TriggerResult reject(String why) {
            return new TriggerResult(false, null, 0L, null, 0L, why);
        }
    }
}
