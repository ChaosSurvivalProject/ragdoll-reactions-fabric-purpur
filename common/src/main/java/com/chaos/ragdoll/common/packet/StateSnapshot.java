// 所属模块：common.packet / 职责：S2C StateSnapshot（重连补发当前所有布娃娃状态） / 依赖：codec / 线程约束：不可变
package com.chaos.ragdoll.common.packet;

import com.chaos.ragdoll.common.codec.*;
import java.util.ArrayList;
import java.util.List;

/** S2C：重连时补发当前所有布娃娃状态，保证状态一致。 */
public record StateSnapshot(List<RagdollState> players) implements Packet {
    @Override public int id() { return PacketIds.STATE_SNAPSHOT; }

    @Override public void encode(ByteBufWriter w) {
        int count = Math.min(players.size(), com.chaos.ragdoll.common.ProtocolConstants.MAX_ARRAY_LENGTH);
        w.writeVarInt(count);
        for (int i = 0; i < count; i++) players.get(i).encode(w);
    }

    public static StateSnapshot decode(ByteBufReader r) throws PacketDecodeException {
        int count = r.readVarInt();
        if (count < 0 || count > com.chaos.ragdoll.common.ProtocolConstants.MAX_ARRAY_LENGTH) {
            throw new PacketDecodeException("StateSnapshot 数量非法：" + count);
        }
        List<RagdollState> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) list.add(RagdollState.decode(r));
        return new StateSnapshot(list);
    }
}
