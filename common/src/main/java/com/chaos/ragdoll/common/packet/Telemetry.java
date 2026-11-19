// 所属模块：common.packet / 职责：C2S Telemetry（可选性能指标） / 依赖：codec / 线程约束：不可变
package com.chaos.ragdoll.common.packet;

import com.chaos.ragdoll.common.codec.*;

/** C2S：可选性能指标，仅统计用，服务端不信任。 */
public record Telemetry(int renderMs, int droppedFrames, int poseCount) implements Packet {
    @Override public int id() { return PacketIds.TELEMETRY; }

    @Override public void encode(ByteBufWriter w) {
        w.writeInt(renderMs).writeInt(droppedFrames).writeInt(poseCount);
    }

    public static Telemetry decode(ByteBufReader r) throws PacketDecodeException {
        return new Telemetry(r.readInt(), r.readInt(), r.readInt());
    }
}
