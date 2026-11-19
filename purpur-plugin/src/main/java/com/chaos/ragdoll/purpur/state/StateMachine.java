// 所属模块：purpur-plugin.state / 职责：玩家布娃娃状态机 + 8 类中断边界 + 并发 Map / 依赖：common + PluginConfig / 线程约束：全部方法在 Bukkit 主线程调用
package com.chaos.ragdoll.purpur.state;

import com.chaos.ragdoll.common.*;
import com.chaos.ragdoll.purpur.config.PluginConfig;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 状态机：DISABLED → IDLE → RAGDOLL → GETTING_UP → COOLDOWN → IDLE，另有 DESYNC。
 * 所有变更集中在此类，保证边界处理一致（起身过程禁止二次触发、超时强制回收等）。
 */
public final class StateMachine {
    private final ConcurrentHashMap<UUID, PlayerState> states = new ConcurrentHashMap<>();

    public PlayerState get(UUID uuid) {
        return states.computeIfAbsent(uuid, k -> new PlayerState());
    }

    public PlayerState getIfPresent(UUID uuid) {
        return states.get(uuid);
    }

    public void remove(UUID uuid) {
        states.remove(uuid);
    }

    public void clear() {
        states.clear();
    }

    /** 是否允许触发：总开关 / phase / 冷却 / 创造模式。 */
    public boolean canTrigger(UUID uuid, long gameTime, boolean isCreative, boolean hasBypass) {
        RagdollConfig cfg = PluginConfig.get();
        if (!cfg.enabled) return false;
        PlayerState s = get(uuid);
        if (!s.phase.canTrigger()) return false;
        if (isCreative && !cfg.affectCreative && !hasBypass) return false;
        if (!hasBypass && gameTime - s.lastTriggerTick < ticksFromMs(cfg.cooldownMs)) return false;
        return true;
    }

    /** 原子进入 RAGDOLL，返回本次 seq。 */
    public long enterRagdoll(UUID uuid, TriggerReason reason, long gameTime) {
        PlayerState s = get(uuid);
        s.phase = RagdollPhase.RAGDOLL;
        s.reason = reason;
        s.startedAt = gameTime;
        s.lastTriggerTick = gameTime;
        s.seq++;
        return s.seq;
    }

    /** 进入起身过程（禁止二次触发）。 */
    public void beginGetup(UUID uuid) {
        PlayerState s = get(uuid);
        if (s.phase == RagdollPhase.RAGDOLL) s.phase = RagdollPhase.GETTING_UP;
    }

    /** 完成起身 → COOLDOWN。 */
    public void finishGetup(UUID uuid) {
        PlayerState s = get(uuid);
        s.phase = RagdollPhase.COOLDOWN;
    }

    /** 冷却结束回到 IDLE（由 tick 任务在冷却到期时调用）。 */
    public void tickCooldown(UUID uuid, long gameTime) {
        PlayerState s = getIfPresent(uuid);
        if (s == null) return;
        RagdollConfig cfg = PluginConfig.get();
        if (s.phase == RagdollPhase.COOLDOWN
                && gameTime - s.lastTriggerTick >= ticksFromMs(cfg.cooldownMs)) {
            s.phase = RagdollPhase.IDLE;
        }
    }

    /** 超时检查：RAGDOLL 超过 maxDurationMs 强制起身。返回是否需要发 Stop。 */
    public boolean isTimedOut(UUID uuid, long gameTime) {
        PlayerState s = getIfPresent(uuid);
        if (s == null || s.phase != RagdollPhase.RAGDOLL) return false;
        RagdollConfig cfg = PluginConfig.get();
        return cfg.autoGetupOnTimeout
                && (gameTime - s.startedAt) >= ticksFromMs(cfg.maxDurationMs);
    }

    /** 中断：死亡/下线/切世界/传送/进载具/旁观/禁用/重载 —— 统一清回 IDLE(或 DISABLED)。 */
    public void interrupt(UUID uuid, GetupReason why) {
        PlayerState s = getIfPresent(uuid);
        if (s == null) return;
        s.phase = (why == GetupReason.DISABLED) ? RagdollPhase.DISABLED : RagdollPhase.IDLE;
        s.reason = null;
    }

    /** 重连：标记 DESYNC，等 StateSnapshot 补发后再允许触发。 */
    public void markDesync(UUID uuid) {
        PlayerState s = get(uuid);
        s.phase = RagdollPhase.DESYNC;
        s.handshaked = false;
    }

    public int onlineRagdollCount() {
        int n = 0;
        for (PlayerState s : states.values()) if (s.isRagdolled()) n++;
        return n;
    }

    public static long ticksFromMs(long ms) {
        return Math.max(0L, ms / 50L); // 1 tick = 50ms
    }
}
