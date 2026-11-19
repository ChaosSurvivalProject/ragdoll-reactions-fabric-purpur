// 所属模块：fabric-client.client / 职责：处理服务端下发的 S2C 包，驱动物理后端与渲染 / 依赖：common + physics + ClientState / 线程约束：客户端主线程
package com.chaos.ragdoll.fabric.client;

import com.chaos.ragdoll.common.*;
import com.chaos.ragdoll.common.packet.*;
import com.chaos.ragdoll.fabric.physics.RagdollPhysicsBackend;
import java.util.UUID;

/**
 * S2C 包处理器。纯逻辑，不直接引用 MC 类（便于单测）；渲染/相机副作用通过回调接口注入。
 */
public final class PacketHandler {
    private final ClientState state;
    private final RagdollPhysicsBackend physics;
    private final Effects effects;

    /** 渲染/相机副作用回调（由 MC 侧实现）。 */
    public interface Effects {
        void onServerHello(ServerHello hello);
        void onConfigSync(ConfigSync cfg);
        void onRagdollStart(RagdollStart start, int instanceId);
        void onRagdollStop(RagdollStop stop);
        void onDummySpawn(DummySpawn spawn);
        void onDummyDespawn(DummyDespawn despawn);
        void onError(ErrorPacket error);
    }

    public PacketHandler(ClientState state, RagdollPhysicsBackend physics, Effects effects) {
        this.state = state;
        this.physics = physics;
        this.effects = effects;
    }

    /** 处理一个已解码的 S2C 包。 */
    public void handle(Packet packet) {
        if (packet instanceof ServerHello hello) {
            state.handshaked = true;
            state.serverProtocol = hello.protocolVersion();
            state.serverCapabilities = hello.capabilities();
            state.firstPersonCamera = (hello.capabilities() & ProtocolConstants.CAP_FIRST_PERSON_CAMERA) != 0;
            effects.onServerHello(hello);
        } else if (packet instanceof ConfigSync cfg) {
            state.config = cfg;
            effects.onConfigSync(cfg);
        } else if (packet instanceof RagdollStart start) {
            if (!state.isNewer(start.seq())) return; // 乱序丢弃
            int id = physics.begin(start);
            state.ragdollIds.put(start.targetUuid(), id);
            effects.onRagdollStart(start, id);
        } else if (packet instanceof RagdollState snap) {
            Integer id = state.ragdollIds.get(snap.targetUuid());
            if (id != null) physics.correct(id, snap.x(), snap.y(), snap.z(), snap.quaternion());
        } else if (packet instanceof RagdollStop stop) {
            Integer id = state.ragdollIds.remove(stop.targetUuid());
            if (id != null) physics.finish(id);
            effects.onRagdollStop(stop);
        } else if (packet instanceof DummySpawn spawn) {
            effects.onDummySpawn(spawn);
        } else if (packet instanceof DummyDespawn despawn) {
            effects.onDummyDespawn(despawn);
        } else if (packet instanceof ErrorPacket error) {
            effects.onError(error);
        } else if (packet instanceof StateSnapshot snapshot) {
            for (RagdollState s : snapshot.players()) handle(s);
        }
        // Ack 忽略
    }

    /** 断线/切世界时清理全部状态与物理对象。 */
    public void clear() {
        physics.clearAll();
        state.reset();
    }
}
