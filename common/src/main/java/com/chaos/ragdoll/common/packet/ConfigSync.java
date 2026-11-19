// 所属模块：common.packet / 职责：S2C ConfigSync（压缩下发配置子集） / 依赖：codec / 线程约束：不可变
package com.chaos.ragdoll.common.packet;

import com.chaos.ragdoll.common.codec.*;
import com.chaos.ragdoll.common.RagdollConfig;
import java.util.List;

/** S2C：配置同步。字段与 RagdollConfig 的"同步子集"一一对应。 */
public record ConfigSync(
        int configVersion, boolean enabled, double sensitivity, double launchSpeedClamp,
        long cooldownMs, boolean affectCreative, List<String> damageCauses,
        List<String> ragdollOnHitItems, long maxDurationMs, int stateHz) implements Packet {
    @Override public int id() { return PacketIds.CONFIG_SYNC; }

    @Override public void encode(ByteBufWriter w) {
        w.writeInt(configVersion).writeBoolean(enabled).writeDouble(sensitivity).writeDouble(launchSpeedClamp)
         .writeLong(cooldownMs).writeBoolean(affectCreative).writeStringArray(damageCauses)
         .writeStringArray(ragdollOnHitItems).writeLong(maxDurationMs).writeInt(stateHz);
    }

    public static ConfigSync decode(ByteBufReader r) throws PacketDecodeException {
        return new ConfigSync(
                r.readInt(), r.readBoolean(), r.readDouble(), r.readDouble(),
                r.readLong(), r.readBoolean(), r.readStringArray(),
                r.readStringArray(), r.readLong(), r.readInt());
    }

    /** 从完整配置构造同步包（只取同步子集）。 */
    public static ConfigSync from(RagdollConfig c) {
        return new ConfigSync(c.configVersion, c.enabled, c.sensitivity, c.launchSpeedClamp,
                c.cooldownMs, c.affectCreative, c.damageCauses, c.ragdollOnHitItems,
                c.maxDurationMs, c.stateHz);
    }
}
