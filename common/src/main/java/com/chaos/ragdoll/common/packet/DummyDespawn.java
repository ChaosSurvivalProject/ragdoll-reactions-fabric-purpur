// 所属模块：common.packet / 职责：S2C DummyDespawn（移除 dummy ragdoll） / 依赖：codec / 线程约束：不可变
package com.chaos.ragdoll.common.packet;

import com.chaos.ragdoll.common.codec.*;
import java.util.UUID;

/** S2C：移除 dummy ragdoll。 */
public record DummyDespawn(UUID dummyId, String reason) implements Packet {
    @Override public int id() { return PacketIds.DUMMY_DESPAWN; }

    @Override public void encode(ByteBufWriter w) {
        w.writeUuid(dummyId).writeString(reason);
    }

    public static DummyDespawn decode(ByteBufReader r) throws PacketDecodeException {
        return new DummyDespawn(r.readUuid(), r.readString());
    }
}
