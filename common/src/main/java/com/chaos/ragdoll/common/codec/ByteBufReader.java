// 所属模块：common.codec / 职责：字节解码器（与 ByteBufWriter 对称，含边界校验） / 依赖：ProtocolConstants / 线程约束：单次使用非线程安全
package com.chaos.ragdoll.common.codec;

import com.chaos.ragdoll.common.ProtocolConstants;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 手写字节解码器。所有读操作带边界校验，越界抛 PacketDecodeException。 */
public final class ByteBufReader {
    private final byte[] data;
    private int index;

    public ByteBufReader(byte[] data) {
        this.data = data;
        this.index = 0;
    }

    private void require(int bytes) throws PacketDecodeException {
        if (bytes < 0 || index + bytes > data.length) {
            throw new PacketDecodeException("解码越界：需要 " + bytes + " 字节，剩余 " + (data.length - index));
        }
    }

    public int readVarInt() throws PacketDecodeException {
        int value = 0;
        int size = 0;
        int b;
        do {
            require(1);
            b = data[index++] & 0xFF;
            value |= (b & 0x7F) << (size * 7);
            size++;
            if (size > ProtocolConstants.MAX_VARINT_BYTES) {
                throw new PacketDecodeException("VarInt 超过 5 字节");
            }
        } while ((b & 0x80) != 0);
        return value;
    }

    public String readString() throws PacketDecodeException {
        int len = readVarInt();
        if (len < 0) throw new PacketDecodeException("字符串长度为负");
        if (len > ProtocolConstants.MAX_STRING_BYTES) {
            throw new PacketDecodeException("字符串过长：" + len);
        }
        require(len);
        String s = new String(data, index, len, StandardCharsets.UTF_8);
        index += len;
        return s;
    }

    public boolean readBoolean() throws PacketDecodeException {
        require(1);
        return data[index++] != 0;
    }

    public int readInt() throws PacketDecodeException {
        require(4);
        int v = (data[index] & 0xFF)
              | ((data[index + 1] & 0xFF) << 8)
              | ((data[index + 2] & 0xFF) << 16)
              | ((data[index + 3] & 0xFF) << 24);
        index += 4;
        return v;
    }

    public long readLong() throws PacketDecodeException {
        require(8);
        long v = 0;
        for (int i = 0; i < 8; i++) v = (v << 8) | (data[index++] & 0xFFL);
        return v;
    }

    public float readFloat() throws PacketDecodeException {
        return Float.intBitsToFloat(readInt());
    }

    public double readDouble() throws PacketDecodeException {
        return Double.longBitsToDouble(readLong());
    }

    public UUID readUuid() throws PacketDecodeException {
        long msb = readLong();
        long lsb = readLong();
        return new UUID(msb, lsb);
    }

    public List<String> readStringArray() throws PacketDecodeException {
        int count = readVarInt();
        if (count < 0 || count > ProtocolConstants.MAX_ARRAY_LENGTH) {
            throw new PacketDecodeException("数组长度非法：" + count);
        }
        List<String> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) list.add(readString());
        return list;
    }

    public float[] readFloatArray() throws PacketDecodeException {
        int count = readVarInt();
        if (count < 0 || count > ProtocolConstants.MAX_ARRAY_LENGTH) {
            throw new PacketDecodeException("数组长度非法：" + count);
        }
        float[] arr = new float[count];
        for (int i = 0; i < count; i++) arr[i] = readFloat();
        return arr;
    }

    /** 是否还有未读字节（用于测试严格性校验）。 */
    public boolean hasRemaining() {
        return index < data.length;
    }

    public int remaining() {
        return data.length - index;
    }
}
