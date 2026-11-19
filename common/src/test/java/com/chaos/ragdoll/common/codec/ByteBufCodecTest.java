// 所属模块：common 测试 / 职责：基础类型编解码的往返与边界测试 / 依赖：JUnit / 线程约束：无
package com.chaos.ragdoll.common.codec;

import com.chaos.ragdoll.common.codec.ByteBufWriter;
import com.chaos.ragdoll.common.codec.ByteBufReader;
import com.chaos.ragdoll.common.codec.PacketDecodeException;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class ByteBufCodecTest {

    @Test
    void varIntRoundTrip() throws Exception {
        for (int v : new int[]{0, 1, 127, 128, 255, 300, 65535, 1_000_000, Integer.MAX_VALUE}) {
            ByteBufReader r = new ByteBufReader(new ByteBufWriter().writeVarInt(v).toByteArray());
            assertEquals(v, r.readVarInt(), "VarInt " + v);
            assertFalse(r.hasRemaining());
        }
    }

    @Test
    void primitivesRoundTrip() throws Exception {
        ByteBufWriter w = new ByteBufWriter();
        UUID uuid = UUID.randomUUID();
        w.writeBoolean(true).writeInt(-12345).writeLong(Long.MIN_VALUE + 7)
         .writeFloat(3.14159f).writeDouble(2.718281828).writeUuid(uuid);
        ByteBufReader r = new ByteBufReader(w.toByteArray());
        assertTrue(r.readBoolean());
        assertEquals(-12345, r.readInt());
        assertEquals(Long.MIN_VALUE + 7, r.readLong());
        assertEquals(3.14159f, r.readFloat(), 1e-6);
        assertEquals(2.718281828, r.readDouble(), 1e-9);
        assertEquals(uuid, r.readUuid());
        assertFalse(r.hasRemaining());
    }

    @Test
    void stringArrayRoundTrip() throws Exception {
        ByteBufWriter w = new ByteBufWriter().writeStringArray(java.util.List.of("a", "爆炸", "minecraft:stone"));
        ByteBufReader r = new ByteBufReader(w.toByteArray());
        assertEquals(java.util.List.of("a", "爆炸", "minecraft:stone"), r.readStringArray());
    }

    @Test
    void outOfBoundsThrows() {
        ByteBufReader r = new ByteBufReader(new byte[]{1, 2});
        assertThrows(PacketDecodeException.class, r::readLong); // 需要 8 字节，只有 2
    }

    @Test
    void oversizedStringTruncatedOnWrite() throws Exception {
        String huge = "x".repeat(40000);
        byte[] bytes = new ByteBufWriter().writeString(huge).toByteArray();
        ByteBufReader r = new ByteBufReader(bytes);
        String decoded = r.readString();
        assertEquals(32767, decoded.length());
        assertFalse(r.hasRemaining());
    }
}
