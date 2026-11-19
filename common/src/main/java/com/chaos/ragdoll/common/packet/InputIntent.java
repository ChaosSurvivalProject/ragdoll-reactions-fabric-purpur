// 所属模块：common.packet / 职责：C2S InputIntent（按键意图，非判定结果） / 依赖：codec / 线程约束：不可变
package com.chaos.ragdoll.common.packet;

import com.chaos.ragdoll.common.codec.*;
import com.chaos.ragdoll.common.InputIntentType;

/** C2S：按键意图。服务端收到后只记录或发起"起身"流程，绝不据此触发布娃娃。 */
public record InputIntent(InputIntentType type, long timestamp) implements Packet {
    @Override public int id() { return PacketIds.INPUT_INTENT; }

    @Override public void encode(ByteBufWriter w) {
        w.writeString(type.name()).writeLong(timestamp);
    }

    public static InputIntent decode(ByteBufReader r) throws PacketDecodeException {
        return new InputIntent(InputIntentType.fromWire(r.readString()), r.readLong());
    }
}
