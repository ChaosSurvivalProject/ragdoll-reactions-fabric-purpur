// 所属模块：common.packet / 职责：C2S ClientHello（客户端版本/协议版本/能力位） / 依赖：codec / 线程约束：不可变
package com.chaos.ragdoll.common.packet;

import com.chaos.ragdoll.common.codec.*;

/** C2S：客户端握手请求。 */
public record ClientHello(String modVersion, int protocolVersion, int capabilities) implements Packet {
    @Override public int id() { return PacketIds.CLIENT_HELLO; }

    @Override public void encode(ByteBufWriter w) {
        w.writeString(modVersion).writeInt(protocolVersion).writeInt(capabilities);
    }

    public static ClientHello decode(ByteBufReader r) throws PacketDecodeException {
        return new ClientHello(r.readString(), r.readInt(), r.readInt());
    }
}
