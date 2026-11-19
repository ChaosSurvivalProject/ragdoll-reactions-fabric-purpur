// 所属模块：common.packet / 职责：C2S ClientAck（客户端确认） / 依赖：codec / 线程约束：不可变
package com.chaos.ragdoll.common.packet;

import com.chaos.ragdoll.common.codec.*;

/** C2S：客户端对服务端包的确认（seq）。 */
public record ClientAck(long seq) implements Packet {
    @Override public int id() { return PacketIds.CLIENT_ACK; }

    @Override public void encode(ByteBufWriter w) {
        w.writeLong(seq);
    }

    public static ClientAck decode(ByteBufReader r) throws PacketDecodeException {
        return new ClientAck(r.readLong());
    }
}
