// 所属模块：common 测试 / 职责：全部包的 encode→decode 往返、版本不兼容、未知枚举降级测试 / 依赖：JUnit / 线程约束：无
package com.chaos.ragdoll.common.packet;

import com.chaos.ragdoll.common.*;
import com.chaos.ragdoll.common.codec.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class PacketRoundTripTest {

    @Test
    void serverHelloRoundTrip() throws Exception {
        ServerHello p = new ServerHello(1, "purpur-1.21.11", ProtocolConstants.CAP_LARGE_PAYLOAD | ProtocolConstants.CAP_DUMMY);
        Packet decoded = PacketRegistry.decode(PacketRegistry.encode(p));
        assertInstanceOf(ServerHello.class, decoded);
        assertEquals(p, decoded);
    }

    @Test
    void configSyncRoundTrip() throws Exception {
        ConfigSync p = ConfigSync.from(RagdollConfig.defaults());
        Packet decoded = PacketRegistry.decode(PacketRegistry.encode(p));
        assertEquals(p, decoded);
    }

    @Test
    void ragdollStartRoundTrip() throws Exception {
        RagdollStart p = new RagdollStart(UUID.randomUUID(), TriggerReason.EXPLOSION, 42L,
                1.5f, 0.3f, -2.0f, new float[]{0, 0, 0, 1, 0.5f}, 15000L, System.currentTimeMillis());
        Packet decoded = PacketRegistry.decode(PacketRegistry.encode(p));
        assertInstanceOf(RagdollStart.class, decoded);
        RagdollStart d = (RagdollStart) decoded;
        assertEquals(p.targetUuid(), d.targetUuid());
        assertEquals(p.reason(), d.reason());
        assertEquals(p.seq(), d.seq());
        assertEquals(p.impulseX(), d.impulseX(), 1e-5);
        assertArrayEquals(p.initialPose(), d.initialPose());
    }

    @Test
    void ragdollStateRoundTrip() throws Exception {
        RagdollState p = new RagdollState(UUID.randomUUID(), 7L, 100L,
                1f, 2f, 3f, 0.5f, -0.2f, new float[]{0, 0, 0, 1}, new float[]{0.1f, 0.2f}, new float[]{1, 0, 0});
        Packet decoded = PacketRegistry.decode(PacketRegistry.encode(p));
        assertEquals(p, decoded);
    }

    @Test
    void ragdollStopRoundTrip() throws Exception {
        RagdollStop p = new RagdollStop(UUID.randomUUID(), 9L, GetupReason.TIMEOUT, new float[]{0, 1, 0, 1});
        Packet decoded = PacketRegistry.decode(PacketRegistry.encode(p));
        assertEquals(p, decoded);
    }

    @Test
    void allSmallPacketsRoundTrip() throws Exception {
        assertEqual(new ClientHello("0.1.0-M1", 1, 1));
        assertEqual(new InputIntent(InputIntentType.GETUP, 123L));
        assertEqual(new MotionTelemetry(2.5f, 8.0f));
        assertEqual(new ClientAck(55L));
        assertEqual(new Telemetry(12, 3, 100));
        assertEqual(new Ack(55L, 0));
        assertEqual(new ErrorPacket(ProtocolConstants.ERR_VERSION_MISMATCH, "版本不匹配"));
        assertEqual(new DummyDespawn(UUID.randomUUID(), "timeout"));
    }

    @Test
    void dummyAndSnapshotRoundTrip() throws Exception {
        assertEqual(new DummySpawn(UUID.randomUUID(), "{\"name\":\"Steve\"}", 1f, 2f, 3f, "TIMEOUT"));
        RagdollState s = new RagdollState(UUID.randomUUID(), 1L, 1L, 0,0,0,0,0,
                new float[]{0,0,0,1}, new float[0], new float[0]);
        assertEqual(new StateSnapshot(List.of(s, s)));
    }

    @Test
    void unknownEnumDegradesWithoutThrow() throws Exception {
        // 手工构造一个 reason 为未知字符串的 RagdollStart 负载
        ByteBufWriter w = new ByteBufWriter();
        w.writeVarInt(PacketIds.RAGDOLL_START).writeUuid(UUID.randomUUID()).writeString("FUTURE_REASON").writeLong(1L)
         .writeFloat(0).writeFloat(0).writeFloat(0).writeFloatArray(new float[0]).writeLong(0).writeLong(0);
        Packet p = PacketRegistry.decode(w.toByteArray());
        RagdollStart start = (RagdollStart) p;
        assertEquals(TriggerReason.UNKNOWN, start.reason());
    }

    @Test
    void versionMismatchErrorCodeStable() {
        assertEquals(1, ProtocolConstants.ERR_VERSION_MISMATCH);
        assertEquals(1, ProtocolErrors.ERR_VERSION_MISMATCH);
    }

    @Test
    void unknownPacketIdThrows() {
        ByteBufWriter w = new ByteBufWriter().writeVarInt(9999);
        assertThrows(PacketDecodeException.class, () -> PacketRegistry.decode(w.toByteArray()));
    }

    private static void assertEqual(Packet p) throws Exception {
        assertEquals(p, PacketRegistry.decode(PacketRegistry.encode(p)), p.getClass().getSimpleName());
    }
}
