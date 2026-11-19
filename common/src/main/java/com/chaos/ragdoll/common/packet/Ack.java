// 所属模块：common.packet / 职责：S2C Ack（确认包） / 依赖：codec / 线程约束：不可变
package com.chaos.ragdoll.common.packet;

import com.chaos.ragdoll.common.codec.*;

/** S2C：对客户端包的确认。 */
public record Ack(long seq, int code) implements Packet {
    @Override public int id() { return PacketIds.ACK; }

    @Override public void encode(ByteBufWriter w) {
        w.writeLong(seq).writeInt(code);
    }

    public static Ack decode(ByteBufReader r) throws PacketDecodeException {
        return new Ack(r.readLong(), r.readInt());
    }
}
