// 所属模块：common.codec / 职责：字节编码器（VarInt/字符串/UUID/数值），产出裸 byte[]，零 MC 依赖 / 依赖：ProtocolConstants / 线程约束：单次使用非线程安全
package com.chaos.ragdoll.common.codec;

import com.chaos.ragdoll.common.ProtocolConstants;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

/** 手写字节编码器。字段编码约定见 docs/字段编码对照表.md。 */
public final class ByteBufWriter {
    private final ByteArrayOutputStream out = new ByteArrayOutputStream(256);

    /** 写 VarInt（7-bit continuation，最多 5 字节）。 */
    public ByteBufWriter writeVarInt(int value) {
        int v = value;
        int count = 0;
        while ((v & ~0x7F) != 0 && count < ProtocolConstants.MAX_VARINT_BYTES) {
            out.write((v & 0x7F) | 0x80);
            v >>>= 7;
            count++;
        }
        out.write(v & 0x7F);
        return this;
    }

    /** 写 UTF-8 字符串：VarInt(字节数) + bytes；超长截断。 */
    public ByteBufWriter writeString(String s) {
        if (s == null) s = "";
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > ProtocolConstants.MAX_STRING_BYTES) {
            byte[] trimmed = new byte[ProtocolConstants.MAX_STRING_BYTES];
            System.arraycopy(bytes, 0, trimmed, 0, ProtocolConstants.MAX_STRING_BYTES);
            bytes = trimmed;
        }
        writeVarInt(bytes.length);
        out.write(bytes, 0, bytes.length);
        return this;
    }

    /** 写布尔：1 字节。 */
    public ByteBufWriter writeBoolean(boolean v) {
        out.write(v ? 1 : 0);
        return this;
    }

    /** 写 int（低字节在前，与 VarInt 不同；用于定长字段）。 */
    public ByteBufWriter writeInt(int v) {
        out.write(v & 0xFF);
        out.write((v >>> 8) & 0xFF);
        out.write((v >>> 16) & 0xFF);
        out.write((v >>> 24) & 0xFF);
        return this;
    }

    /** 写 long（big-endian，与 Java DataOutputStream 一致）。 */
    public ByteBufWriter writeLong(long v) {
        for (int i = 7; i >= 0; i--) out.write((int) (v >>> (i * 8)) & 0xFF);
        return this;
    }

    /** 写 float（IEEE754，big-endian）。 */
    public ByteBufWriter writeFloat(float v) {
        writeInt(Float.floatToRawIntBits(v));
        return this;
    }

    /** 写 double（IEEE754，big-endian）。 */
    public ByteBufWriter writeDouble(double v) {
        writeLong(Double.doubleToRawLongBits(v));
        return this;
    }

    /** 写 UUID：先 long(msb) 再 long(lsb)，高位在前。 */
    public ByteBufWriter writeUuid(java.util.UUID uuid) {
        writeLong(uuid.getMostSignificantBits());
        writeLong(uuid.getLeastSignificantBits());
        return this;
    }

    /** 写字符串数组：VarInt(count) + 每项 writeString；count 上限校验。 */
    public ByteBufWriter writeStringArray(java.util.List<String> list) {
        if (list == null) list = java.util.List.of();
        int count = Math.min(list.size(), ProtocolConstants.MAX_ARRAY_LENGTH);
        writeVarInt(count);
        for (int i = 0; i < count; i++) writeString(list.get(i));
        return this;
    }

    /** 写 float 数组：VarInt(count) + 每项 writeFloat。 */
    public ByteBufWriter writeFloatArray(float[] arr) {
        if (arr == null) arr = new float[0];
        int count = Math.min(arr.length, ProtocolConstants.MAX_ARRAY_LENGTH);
        writeVarInt(count);
        for (int i = 0; i < count; i++) writeFloat(arr[i]);
        return this;
    }

    public byte[] toByteArray() {
        return out.toByteArray();
    }
}
