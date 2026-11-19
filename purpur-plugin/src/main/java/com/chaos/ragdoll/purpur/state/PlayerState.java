// 所属模块：purpur-plugin.state / 职责：单个玩家的权威状态记录 / 依赖：common / 线程约束：仅 Bukkit 主线程访问
package com.chaos.ragdoll.purpur.state;

import com.chaos.ragdoll.common.RagdollPhase;
import com.chaos.ragdoll.common.TriggerReason;

/** 权威状态记录（内存态，下线即清；无 sub-level 持久化方块）。 */
public final class PlayerState {
    public RagdollPhase phase = RagdollPhase.IDLE;
    public TriggerReason reason;
    public long startedAt;          // 触发时的 gameTime（tick）
    public long lastTriggerTick;    // 上次触发布娃娃的 tick（冷却用）
    public long seq;                // 递增序列号（去重/乱序丢弃）
    public boolean handshaked;      // 是否完成能力握手
    public int clientCapabilities;  // 客户端能力位
    public int clientProtocol;      // 客户端协议版本
    public long lastMotionNanos;    // 最近一次遥测时间（防伪造频率）
    public float lastAccel;         // 最近一次上报的水平加速度
    public float lastSpeed;         // 最近一次上报的水平速度
    public long lastSeenNanos;      // 限流窗口

    public boolean isRagdolled() {
        return phase == RagdollPhase.RAGDOLL || phase == RagdollPhase.GETTING_UP;
    }
}
