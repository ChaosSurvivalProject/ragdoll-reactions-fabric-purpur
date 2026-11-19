// 所属模块：fabric-client.render / 职责：布娃娃渲染钩子（1.21.11 World Render Events 提取/渲染分离） / 依赖：MC + physics / 线程约束：客户端渲染线程
package com.chaos.ragdoll.fabric.render;

import com.chaos.ragdoll.fabric.physics.RagdollPhysicsBackend;

/**
 * 从物理后端读取骨骼节点位置并渲染。
 * 1.21.10 起 World Render Events 回归，且改为"提取与渲染分离"——不能照抄 1.21.1 的旧回调。
 *
 * TODO(需核实)：1.21.11 下
 *   - 世界渲染事件的确切类/方法名（提示文提到 WorldRenderEvents → 26.1 改名 LevelRenderEvents）
 *   - 顶点消费 API（VertexConsumer / PoseStack 的 1.21.11 签名）
 *   - 如何从 ModelPart 分段读取玩家模型（资源包改模型时的降级路径）
 * 以下为骨架，主线逻辑（读 limbPositions → 画线段/骨骼）已抽象清楚。
 */
public final class RagdollRenderer {
    private final RagdollPhysicsBackend physics;

    public RagdollRenderer(RagdollPhysicsBackend physics) {
        this.physics = physics;
    }

    /** 每帧渲染入口（由 World Render Event 调用）。 */
    public void render(float tickDelta) {
        // TODO(需核实)：拿到渲染上下文（MatrixStack / VertexConsumer / camera）后：
        //   for (int id : activeIds) {
        //       float[] limbs = physics.limbPositions(id);
        //       // 每两根相邻节点画一段骨骼（头/躯干/四肢），用玩家皮肤纹理
        //       drawBones(limbs, playerSkinTexture);
        //   }
        // 性能预算：渲染不触发区块重建、不逐帧分配大对象。
    }

    /** 相机跟随（第一人称布娃娃相机，可开关，避免与 Shoulder Surfing 冲突）。 */
    public void updateCamera(boolean enabled) {
        // TODO(需核实)：1.21.11 camera API；enabled 来自 ClientState.firstPersonCamera
    }
}
