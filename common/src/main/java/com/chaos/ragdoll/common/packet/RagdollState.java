// 所属模块：common.packet / 职责：S2C RagdollState（约 10Hz 姿态快照，仅表现） / 依赖：codec / 线程约束：不可变
package com.chaos.ragdoll.common.packet;

import com.chaos.ragdoll.common.codec.*;
import java.util.Arrays;
import java.util.UUID;

/** S2C：周期姿态快照。服务端只给表现，不接管实体位置。 */
public record RagdollState(
        UUID targetUuid, long seq, long tick,
        float x, float y, float z, float yaw, float pitch,
        float[] quaternion, float[] limbPose, float[] velocity) implements Packet {
    @Override public int id() { return PacketIds.RAGDOLL_STATE; }

    @Override public void encode(ByteBufWriter w) {
        w.writeUuid(targetUuid).writeLong(seq).writeLong(tick)
         .writeFloat(x).writeFloat(y).writeFloat(z).writeFloat(yaw).writeFloat(pitch)
         .writeFloatArray(quaternion).writeFloatArray(limbPose).writeFloatArray(velocity);
    }

    public static RagdollState decode(ByteBufReader r) throws PacketDecodeException {
        return new RagdollState(
                r.readUuid(), r.readLong(), r.readLong(),
                r.readFloat(), r.readFloat(), r.readFloat(), r.readFloat(), r.readFloat(),
                r.readFloatArray(), r.readFloatArray(), r.readFloatArray());
    }

    // 值比较（"只发变化的姿态"：服务端比较前后两帧是否相同）
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RagdollState p)) return false;
        return seq == p.seq && tick == p.tick
                && Float.compare(x, p.x) == 0 && Float.compare(y, p.y) == 0 && Float.compare(z, p.z) == 0
                && Float.compare(yaw, p.yaw) == 0 && Float.compare(pitch, p.pitch) == 0
                && targetUuid.equals(p.targetUuid)
                && Arrays.equals(quaternion, p.quaternion)
                && Arrays.equals(limbPose, p.limbPose)
                && Arrays.equals(velocity, p.velocity);
    }
    @Override public int hashCode() {
        int h = java.util.Objects.hash(targetUuid, seq, tick);
        h = 31 * h + Arrays.hashCode(quaternion);
        h = 31 * h + Arrays.hashCode(limbPose);
        return 31 * h + Arrays.hashCode(velocity);
    }
}
