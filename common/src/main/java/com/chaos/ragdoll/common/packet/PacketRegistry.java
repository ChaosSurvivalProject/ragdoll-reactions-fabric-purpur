// 所属模块：common.packet / 职责：包编解码注册中心（帧格式：VarInt(id) + 负载）、方向分类 / 依赖：codec + 全部包 / 线程约束：不可变注册表
package com.chaos.ragdoll.common.packet;

import com.chaos.ragdoll.common.codec.*;
import java.util.UUID;

/** 所有包的编解码入口。帧格式：VarInt(packetId) + 各包负载。 */
public final class PacketRegistry {
    private PacketRegistry() {}

    /** 编码：包 ID + 负载。 */
    public static byte[] encode(Packet packet) {
        ByteBufWriter w = new ByteBufWriter();
        w.writeVarInt(packet.id());
        packet.encode(w);
        return w.toByteArray();
    }

    /** 解码：先读包 ID，再分派到具体包；未知 ID 抛异常。 */
    public static Packet decode(byte[] data) throws PacketDecodeException {
        ByteBufReader r = new ByteBufReader(data);
        int id = r.readVarInt();
        return decodeBody(id, r);
    }

    /** 按 ID 解码负载（供已读过 ID 的场景）。 */
    public static Packet decodeBody(int id, ByteBufReader r) throws PacketDecodeException {
        return switch (id) {
            case PacketIds.SERVER_HELLO -> ServerHello.decode(r);
            case PacketIds.CONFIG_SYNC -> ConfigSync.decode(r);
            case PacketIds.RAGDOLL_START -> RagdollStart.decode(r);
            case PacketIds.RAGDOLL_STATE -> RagdollState.decode(r);
            case PacketIds.RAGDOLL_STOP -> RagdollStop.decode(r);
            case PacketIds.DUMMY_SPAWN -> DummySpawn.decode(r);
            case PacketIds.DUMMY_DESPAWN -> DummyDespawn.decode(r);
            case PacketIds.STATE_SNAPSHOT -> StateSnapshot.decode(r);
            case PacketIds.ACK -> Ack.decode(r);
            case PacketIds.ERROR -> ErrorPacket.decode(r);
            case PacketIds.CLIENT_HELLO -> ClientHello.decode(r);
            case PacketIds.INPUT_INTENT -> InputIntent.decode(r);
            case PacketIds.MOTION_TELEMETRY -> MotionTelemetry.decode(r);
            case PacketIds.CLIENT_ACK -> ClientAck.decode(r);
            case PacketIds.TELEMETRY -> Telemetry.decode(r);
            default -> throw new PacketDecodeException("未知包 ID：" + id);
        };
    }

    /** 仅读包 ID（用于先做方向/长度校验再决定是否解码）。 */
    public static int readId(byte[] data) throws PacketDecodeException {
        return new ByteBufReader(data).readVarInt();
    }
}
