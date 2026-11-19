// 所属模块：common.packet / 职责：S2C RagdollStop（起身/超时/中断） / 依赖：codec / 线程约束：不可变
package com.chaos.ragdoll.common.packet;

import com.chaos.ragdoll.common.codec.*;
import com.chaos.ragdoll.common.GetupReason;
import java.util.Arrays;
import java.util.UUID;

/** S2C：命令客户端结束布娃娃表现。 */
public record RagdollStop(
        UUID targetUuid, long seq, GetupReason getupReason, float[] finalPose) implements Packet {
    @Override public int id() { return PacketIds.RAGDOLL_STOP; }

    @Override public void encode(ByteBufWriter w) {
        w.writeUuid(targetUuid).writeLong(seq).writeString(getupReason.name()).writeFloatArray(finalPose);
    }

    public static RagdollStop decode(ByteBufReader r) throws PacketDecodeException {
        return new RagdollStop(r.readUuid(), r.readLong(), GetupReason.fromWire(r.readString()), r.readFloatArray());
    }

    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RagdollStop p)) return false;
        return seq == p.seq && getupReason == p.getupReason
                && targetUuid.equals(p.targetUuid) && Arrays.equals(finalPose, p.finalPose);
    }
    @Override public int hashCode() {
        return 31 * java.util.Objects.hash(targetUuid, seq, getupReason) + Arrays.hashCode(finalPose);
    }
}
