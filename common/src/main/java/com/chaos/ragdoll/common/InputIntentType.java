// 所属模块：common / 职责：客户端按键意图类型（仅意图，不是判定结果） / 依赖：无 / 线程约束：不可变
package com.chaos.ragdoll.common;

/** 客户端上报的按键意图。注意：任何 C2S 意图都不会直接触发布娃娃（服务端权威）。 */
public enum InputIntentType {
    TUMBLE,   // H 翻滚（意图）
    GETUP,    // Shift 站起（意图，服务端同意后下发 RagdollStop）
    GRAB,     // 抓取肢体（意图，本地表现）
    UNKNOWN;

    public static InputIntentType fromWire(String s) {
        if (s == null) return UNKNOWN;
        for (InputIntentType t : values()) {
            if (t.name().equalsIgnoreCase(s)) return t;
        }
        return UNKNOWN;
    }
}
