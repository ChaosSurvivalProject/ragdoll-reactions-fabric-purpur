// 所属模块：fabric-client.physics / 职责：物理后端接口（表现层与物理实现解耦，可替换） / 依赖：common / 线程约束：客户端渲染线程
package com.chaos.ragdoll.fabric.physics;

import com.chaos.ragdoll.common.packet.RagdollStart;

/**
 * 物理后端接口。方案 C 提供 Verlet 实现；将来可替换为方案 B（第三方 ragdolls）或方案 A（Sable）。
 * 表现层只依赖此接口，不依赖具体物理实现。
 */
public interface RagdollPhysicsBackend {
    /** 用 RagdollStart 的初速度/初始姿态创建一个新的布娃娃，返回实例 id。 */
    int begin(RagdollStart start);

    /** 固定步长推进所有布娃娃（帧率无关）。返回是否仍有活动布娃娃。 */
    boolean propagate(float deltaSeconds);

    /** 用周期状态包校正某个布娃娃的姿态。 */
    void correct(int id, float x, float y, float z, float[] quaternion);

    /** 结束某个布娃娃（起身/中断），播放收拢动画。 */
    void finish(int id);

    /** 释放全部对象（断线/切世界/资源重载）。 */
    void clearAll();

    /** 读取某个布娃娃的骨骼节点位置（供渲染使用），返回 float[]{x,y,z, x,y,z, ...}。 */
    float[] limbPositions(int id);

    /** 当前活动布娃娃数量。 */
    int activeCount();
}
