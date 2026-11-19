// 所属模块：common.packet / 职责：C2S MotionTelemetry（客户端运动遥测，对齐源端 ClientMotionPacket） / 依赖：codec / 线程约束：不可变
package com.chaos.ragdoll.common.packet;

import com.chaos.ragdoll.common.codec.*;

/**
 * C2S：客户端每 tick 上报的水平加速度 / 水平速度（米每秒）。
 * 对齐源端 A 的 ClientMotionPacket（A:.../ClientMotionPacket.java:14）。
 * 注意：这是"采样数据"，服务端据此算冲击强度，客户端无权决定触发。
 */
public record MotionTelemetry(float horizontalAccel, float horizontalSpeed) implements Packet {
    @Override public int id() { return PacketIds.MOTION_TELEMETRY; }

    @Override public void encode(ByteBufWriter w) {
        w.writeFloat(horizontalAccel).writeFloat(horizontalSpeed);
    }

    public static MotionTelemetry decode(ByteBufReader r) throws PacketDecodeException {
        return new MotionTelemetry(r.readFloat(), r.readFloat());
    }
}
