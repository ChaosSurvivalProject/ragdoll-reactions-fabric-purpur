// 所属模块：common.packet / 职责：S2C ServerHello（协议版本/服务端版本/能力位） / 依赖：codec / 线程约束：不可变
package com.chaos.ragdoll.common.packet;

import com.chaos.ragdoll.common.codec.*;

/** S2C：服务端握手响应。能力位见 ProtocolConstants.CAP_*。 */
public record ServerHello(int protocolVersion, String serverVersion, int capabilities) implements Packet {
    @Override public int id() { return PacketIds.SERVER_HELLO; }

    @Override public void encode(ByteBufWriter w) {
        w.writeInt(protocolVersion).writeString(serverVersion).writeInt(capabilities);
    }

    public static ServerHello decode(ByteBufReader r) throws PacketDecodeException {
        return new ServerHello(r.readInt(), r.readString(), r.readInt());
    }
}
