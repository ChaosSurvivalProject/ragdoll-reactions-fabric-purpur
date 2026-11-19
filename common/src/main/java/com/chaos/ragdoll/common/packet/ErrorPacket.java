// 所属模块：common.packet / 职责：S2C Error（错误码与消息，限流/版本不匹配） / 依赖：codec / 线程约束：不可变
package com.chaos.ragdoll.common.packet;

import com.chaos.ragdoll.common.codec.*;

/** S2C：错误通知（不踢人，仅关闭表现层或提示）。 */
public record ErrorPacket(int code, String message) implements Packet {
    @Override public int id() { return PacketIds.ERROR; }

    @Override public void encode(ByteBufWriter w) {
        w.writeInt(code).writeString(message);
    }

    public static ErrorPacket decode(ByteBufReader r) throws PacketDecodeException {
        return new ErrorPacket(r.readInt(), r.readString());
    }
}
