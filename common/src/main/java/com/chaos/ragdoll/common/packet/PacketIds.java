// 所属模块：common.packet / 职责：包 ID 常量表（两端逐字一致） / 依赖：无 / 线程约束：不可变
package com.chaos.ragdoll.common.packet;

/** 包 ID。1-99 = S2C，100-199 = C2S。 */
public final class PacketIds {
    private PacketIds() {}

    // S2C
    public static final int SERVER_HELLO = 1;
    public static final int CONFIG_SYNC = 2;
    public static final int RAGDOLL_START = 3;
    public static final int RAGDOLL_STATE = 4;
    public static final int RAGDOLL_STOP = 5;
    public static final int DUMMY_SPAWN = 6;
    public static final int DUMMY_DESPAWN = 7;
    public static final int STATE_SNAPSHOT = 8;
    public static final int ACK = 9;
    public static final int ERROR = 10;

    // C2S
    public static final int CLIENT_HELLO = 100;
    public static final int INPUT_INTENT = 101;
    public static final int MOTION_TELEMETRY = 102;
    public static final int CLIENT_ACK = 103;
    public static final int TELEMETRY = 104;

    public static boolean isClientbound(int id) {
        return id >= 1 && id < 100;
    }

    public static boolean isServerbound(int id) {
        return id >= 100 && id < 200;
    }
}
