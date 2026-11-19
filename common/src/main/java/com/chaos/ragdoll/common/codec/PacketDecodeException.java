// 所属模块：common.codec / 职责：解码异常（受检，隔离到单包不打断连接） / 依赖：无 / 线程约束：无
package com.chaos.ragdoll.common.codec;

/** 解码失败：越界、长度超限、版本不兼容等。解码器抛此异常，调用方隔离到单包。 */
public class PacketDecodeException extends Exception {
    public final int code;

    public PacketDecodeException(String message) {
        this(ProtocolErrors.ERR_DECODE, message);
    }

    public PacketDecodeException(int code, String message) {
        super(message);
        this.code = code;
    }
}
