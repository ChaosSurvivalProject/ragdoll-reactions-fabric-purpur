// 所属模块：common / 职责：协议全局常量（版本、通道、能力位、上限） / 依赖：无 / 线程约束：不可变，线程安全
package com.chaos.ragdoll.common;

/**
 * 协议全局常量。
 * 两端（Purpur 插件与 Fabric 客户端）必须逐字一致，改动需同步 protocol_version。
 */
public final class ProtocolConstants {
    private ProtocolConstants() {}

    /** 当前协议版本。不匹配时插件侧关闭表现层但不踢人。 */
    public static final int PROTOCOL_VERSION = 1;

    /** plugin message 通道名（Bukkit NamespacedKey 与 Fabric Identifier 字符串统一）。 */
    public static final String CHANNEL = "ragdoll:main";

    /** 能力位（ServerHello.capabilities / ClientHello.capabilities 使用位掩码）。 */
    public static final int CAP_LARGE_PAYLOAD = 1 << 0;
    public static final int CAP_DUMMY = 1 << 1;
    public static final int CAP_FIRST_PERSON_CAMERA = 1 << 2;
    public static final int CAP_MOB_RAGDOLL = 1 << 3;

    /** VarInt 最大字节数。 */
    public static final int MAX_VARINT_BYTES = 5;

    /** 字符串最大字节长度（vanilla CustomPayload 上限）。 */
    public static final int MAX_STRING_BYTES = 32767;

    /** 数组元素最大数量（防止内存放大攻击）。 */
    public static final int MAX_ARRAY_LENGTH = 64;

    /** 姿态快照默认频率（Hz）。 */
    public static final int DEFAULT_STATE_HZ = 10;

    /** 单次状态包最大字节数（可配置，超过用 registerLarge）。 */
    public static final int DEFAULT_MAX_PAYLOAD_BYTES = 32767;

    /** 握手超时（毫秒）。 */
    public static final long HANDSHAKE_TIMEOUT_MS = 5000L;

    /** 错误码。 */
    public static final int ERR_NONE = 0;
    public static final int ERR_VERSION_MISMATCH = 1;
    public static final int ERR_RATE_LIMITED = 2;
    public static final int ERR_BAD_UUID = 3;
    public static final int ERR_DECODE = 4;
    public static final int ERR_NOT_HANDSHAKED = 5;

    /** 有符号 UUID 校验正则（namespaced id 白名单用）。 */
    public static final String NAMESPACED_ID_REGEX = "[a-z0-9_.-]+:[a-z0-9_/.-]+";
}
