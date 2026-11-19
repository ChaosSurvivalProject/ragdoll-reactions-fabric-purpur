// 所属模块：common.packet / 职责：S2C DummySpawn（生成 dummy ragdoll） / 依赖：codec / 线程约束：不可变
package com.chaos.ragdoll.common.packet;

import com.chaos.ragdoll.common.codec.*;
import java.util.UUID;

/** S2C：生成 dummy ragdoll（皮肤/profile、位置、消失策略）。M3 使用。 */
public record DummySpawn(
        UUID dummyId, String profileJson, float x, float y, float z, String despawnPolicy) implements Packet {
    @Override public int id() { return PacketIds.DUMMY_SPAWN; }

    @Override public void encode(ByteBufWriter w) {
        w.writeUuid(dummyId).writeString(profileJson).writeFloat(x).writeFloat(y).writeFloat(z).writeString(despawnPolicy);
    }

    public static DummySpawn decode(ByteBufReader r) throws PacketDecodeException {
        return new DummySpawn(r.readUuid(), r.readString(), r.readFloat(), r.readFloat(), r.readFloat(), r.readString());
    }
}
