// 所属模块：fabric-client.client / 职责：客户端内存态（握手、配置、当前布娃娃 id 映射） / 依赖：common / 线程约束：客户端主线程
package com.chaos.ragdoll.fabric.client;

import com.chaos.ragdoll.common.packet.ConfigSync;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** 客户端会话状态：重连时重置。 */
public final class ClientState {
    public boolean handshaked = false;
    public int serverProtocol = -1;
    public int serverCapabilities = 0;
    public ConfigSync config;
    public boolean firstPersonCamera = false;

    /** 目标 UUID → 物理后端实例 id（其他玩家的布娃娃表现）。 */
    public final ConcurrentHashMap<UUID, Integer> ragdollIds = new ConcurrentHashMap<>();

    /** 本地玩家自己的布娃娃实例 id（-1 表示无）。 */
    public int selfRagdollId = -1;

    /** 最近收到的 seq（去重/乱序丢弃）。 */
    public long lastSeq = -1;

    public void reset() {
        handshaked = false;
        serverProtocol = -1;
        serverCapabilities = 0;
        config = null;
        ragdollIds.clear();
        selfRagdollId = -1;
        lastSeq = -1;
    }

    /** 处理乱序：返回 true 表示这是更新的包。 */
    public boolean isNewer(long seq) {
        if (seq <= lastSeq) return false;
        lastSeq = seq;
        return true;
    }
}
