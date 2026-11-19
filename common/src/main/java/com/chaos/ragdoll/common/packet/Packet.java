// 所属模块：common.packet / 职责：所有包的公共接口（包 ID + 编解码） / 依赖：codec / 线程约束：不可变
package com.chaos.ragdoll.common.packet;

import com.chaos.ragdoll.common.codec.ByteBufWriter;
import com.chaos.ragdoll.common.codec.ByteBufReader;
import com.chaos.ragdoll.common.codec.PacketDecodeException;

/** 所有网络包的公共契约。方向由 PacketRegistry 按 ID 分类。 */
public interface Packet {
    /** 包类型 ID（唯一）。 */
    int id();

    /** 编码到字节流。 */
    void encode(ByteBufWriter w);

    /** 从字节流解码（静态方法在各实现类，接口仅作标记；见 PacketRegistry.decode）。 */
}
