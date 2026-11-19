// 所属模块：common.codec / 职责：协议错误码（避免循环依赖，镜像 ProtocolConstants 的错误码） / 依赖：无 / 线程约束：无
package com.chaos.ragdoll.common.codec;

/** 错误码，数值与 ProtocolConstants.ERR_* 一致。 */
public final class ProtocolErrors {
    private ProtocolErrors() {}
    public static final int ERR_NONE = 0;
    public static final int ERR_VERSION_MISMATCH = 1;
    public static final int ERR_RATE_LIMITED = 2;
    public static final int ERR_BAD_UUID = 3;
    public static final int ERR_DECODE = 4;
    public static final int ERR_NOT_HANDSHAKED = 5;
}
