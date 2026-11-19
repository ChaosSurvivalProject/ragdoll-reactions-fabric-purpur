// 所属模块：common.packet / 职责：S2C RagdollStart（进入布娃娃：初速度/初始姿态/时长） / 依赖：codec / 线程约束：不可变
package com.chaos.ragdoll.common.packet;

import com.chaos.ragdoll.common.codec.*;
import com.chaos.ragdoll.common.TriggerReason;
import java.util.Arrays;
import java.util.UUID;

/** S2C：命令客户端进入布娃娃表现。seq 用于去重与乱序丢弃。 */
public record RagdollStart(
        UUID targetUuid, TriggerReason reason, long seq,
        float impulseX, float impulseY, float impulseZ,
        float[] initialPose, long durationMs, long timestamp) implements Packet {
    @Override public int id() { return PacketIds.RAGDOLL_START; }

    @Override public void encode(ByteBufWriter w) {
        w.writeUuid(targetUuid).writeString(reason.name()).writeLong(seq)
         .writeFloat(impulseX).writeFloat(impulseY).writeFloat(impulseZ)
         .writeFloatArray(initialPose).writeLong(durationMs).writeLong(timestamp);
    }

    public static RagdollStart decode(ByteBufReader r) throws PacketDecodeException {
        return new RagdollStart(
                r.readUuid(), TriggerReason.fromWire(r.readString()), r.readLong(),
                r.readFloat(), r.readFloat(), r.readFloat(),
                r.readFloatArray(), r.readLong(), r.readLong());
    }

    // record 默认 equals 对 float[] 用引用比较；这里改为值比较（"只发变化的姿态"依赖值相等）
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RagdollStart p)) return false;
        return seq == p.seq && Float.compare(impulseX, p.impulseX) == 0
                && Float.compare(impulseY, p.impulseY) == 0 && Float.compare(impulseZ, p.impulseZ) == 0
                && durationMs == p.durationMs && timestamp == p.timestamp
                && reason == p.reason && targetUuid.equals(p.targetUuid)
                && Arrays.equals(initialPose, p.initialPose);
    }
    @Override public int hashCode() {
        int h = java.util.Objects.hash(targetUuid, reason, seq, durationMs, timestamp);
        return 31 * h + Arrays.hashCode(initialPose);
    }
}
