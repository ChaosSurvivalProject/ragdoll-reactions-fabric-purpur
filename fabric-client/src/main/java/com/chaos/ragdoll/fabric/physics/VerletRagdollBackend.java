// 所属模块：fabric-client.physics / 职责：自研最小 Verlet 骨骼布娃娃（方案 C，不依赖 Rapier） / 依赖：common + physics 接口 / 线程约束：客户端渲染线程单线程
package com.chaos.ragdoll.fabric.physics;

import com.chaos.ragdoll.common.packet.RagdollStart;
import java.util.*;

/**
 * 纯 Java Verlet 布娃娃：头 + 躯干 + 上/下臂 + 上/下腿 共 9 节点，骨骼用距离约束。
 * 固定步长（1/120s，帧率无关）+ 对象池 + 地面约束，落地渐止。
 * 完全不依赖 Minecraft / Rapier，可独立单测。
 */
public final class VerletRagdollBackend implements RagdollPhysicsBackend {
    private static final float FIXED_STEP = 1.0f / 120.0f;
    private static final float GRAVITY = -20.0f;   // 格/秒²（略强于原版便于观感）
    private static final float DAMPING = 0.99f;
    private static final float GROUND_Y = 0.0f;
    private static final int MAX_ACTIVE = 16;      // 单客户端并发布娃娃上限（可配置）

    // 骨骼连接（节点索引对）+ 静止长度（格）
    private static final int[][] BONES = {
            {0, 1}, {1, 2},             // 头-胸-盆
            {1, 3}, {3, 4},             // 左臂
            {1, 5}, {5, 6},             // 右臂
            {2, 7}, {7, 8},             // 左腿
            {2, 9}                      // 右腿（占位，见 NODE_COUNT）
    };
    private static final int NODE_COUNT = 10;

    private static final class Ragdoll {
        int id;
        final Vec[] pos = new Vec[NODE_COUNT];
        final Vec[] prev = new Vec[NODE_COUNT];
        final float[] restLen = new float[BONES.length];
        long startMs;
        boolean finishing;
        float finishT;

        Ragdoll() {
            for (int i = 0; i < NODE_COUNT; i++) { pos[i] = new Vec(); prev[i] = new Vec(); }
        }
    }

    private static final class Vec {
        float x, y, z;
        void set(float x, float y, float z) { this.x = x; this.y = y; this.z = z; }
    }

    private final Map<Integer, Ragdoll> active = new LinkedHashMap<>();
    private final Deque<Ragdoll> pool = new ArrayDeque<>();
    private int nextId = 1;
    private float accumulator = 0f;

    /** 静止骨架（相对根节点偏移，格）。 */
    private static final float[][] REST_OFFSETS = {
            {0, 1.6f, 0},   // 0 头
            {0, 1.2f, 0},   // 1 胸
            {0, 0.8f, 0},   // 2 盆
            {-0.4f, 1.2f, 0}, {-0.6f, 0.7f, 0}, // 3,4 左臂
            {0.4f, 1.2f, 0},  {0.6f, 0.7f, 0},  // 5,6 右臂
            {-0.2f, 0.8f, 0}, {-0.2f, 0.2f, 0}, // 7,8 左腿
            {0.2f, 0.2f, 0}                       // 9 右腿
    };

    @Override
    public int begin(RagdollStart start) {
        if (active.size() >= MAX_ACTIVE) {
            // 回收最早的
            Integer first = active.keySet().iterator().next();
            finish(first);
        }
        Ragdoll r = pool.pollFirst();
        if (r == null) r = new Ragdoll();
        r.id = nextId++;
        r.finishing = false;
        r.finishT = 0f;
        r.startMs = start.timestamp();

        float baseX = 0f, baseY = 0f, baseZ = 0f; // 客户端用本地坐标；实际基线由 render 层传入（TODO(需核实)）
        for (int i = 0; i < NODE_COUNT; i++) {
            float[] off = REST_OFFSETS[i];
            // 初始姿态：若有 initialPose 则叠加（简化：取前三个分量作偏移）
            float px = baseX + off[0] + (start.initialPose().length > 0 ? start.initialPose()[0] : 0f);
            float py = baseY + off[1];
            float pz = baseZ + off[2];
            r.pos[i].set(px, py, pz);
            // Verlet：prev = pos - v*dt（初速度来自服务端 impulse）
            r.prev[i].set(px - start.impulseX() * FIXED_STEP,
                          py - start.impulseY() * FIXED_STEP,
                          pz - start.impulseZ() * FIXED_STEP);
        }
        // 计算静止长度
        for (int b = 0; b < BONES.length; b++) {
            int a = BONES[b][0], c = BONES[b][1];
            float dx = REST_OFFSETS[a][0] - REST_OFFSETS[c][0];
            float dy = REST_OFFSETS[a][1] - REST_OFFSETS[c][1];
            float dz = REST_OFFSETS[a][2] - REST_OFFSETS[c][2];
            r.restLen[b] = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
        active.put(r.id, r);
        return r.id;
    }

    @Override
    public boolean propagate(float deltaSeconds) {
        accumulator += Math.min(deltaSeconds, 0.1f); // 防止卡顿后大跳
        int steps = 0;
        while (accumulator >= FIXED_STEP && steps < 8) {
            for (Ragdoll r : active.values()) step(r, FIXED_STEP);
            accumulator -= FIXED_STEP;
            steps++;
        }
        // 清理已完成的
        Iterator<Map.Entry<Integer, Ragdoll>> it = active.entrySet().iterator();
        while (it.hasNext()) {
            Ragdoll r = it.next().getValue();
            if (r.finishing && r.finishT >= 1f) {
                it.remove();
                r.pos[0].x = 0; // 重置
                pool.addLast(r);
            }
        }
        return !active.isEmpty();
    }

    /** 单步 Verlet 积分 + 约束松弛。 */
    private void step(Ragdoll r, float dt) {
        if (r.finishing) r.finishT += dt * 2f;
        float dt2 = dt * dt;
        for (int i = 0; i < NODE_COUNT; i++) {
            Vec p = r.pos[i], prev = r.prev[i];
            float vx = (p.x - prev.x) * DAMPING;
            float vy = (p.y - prev.y) * DAMPING;
            float vz = (p.z - prev.z) * DAMPING;
            prev.set(p.x, p.y, p.z);
            p.x += vx;
            p.y += vy + GRAVITY * dt2;
            p.z += vz;
            // 地面约束（简单落地）
            if (p.y < GROUND_Y) { p.y = GROUND_Y; prev.y = GROUND_Y + vy * 0.3f; }
        }
        // 距离约束迭代（3 次足够稳定）
        for (int iter = 0; iter < 3; iter++) {
            for (int b = 0; b < BONES.length; b++) {
                int a = BONES[b][0], c = BONES[b][1];
                Vec pa = r.pos[a], pc = r.pos[c];
                float dx = pc.x - pa.x, dy = pc.y - pa.y, dz = pc.z - pa.z;
                float d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (d < 1e-5f) continue;
                float diff = (d - r.restLen[b]) / d * 0.5f;
                float ox = dx * diff, oy = dy * diff, oz = dz * diff;
                pa.x += ox; pa.y += oy; pa.z += oz;
                pc.x -= ox; pc.y -= oy; pc.z -= oz;
            }
            // 约束后再次钳制地面，避免骨骼松弛把节点拉到地下
            for (int i = 0; i < NODE_COUNT; i++) {
                if (r.pos[i].y < GROUND_Y) r.pos[i].y = GROUND_Y;
            }
        }
    }

    @Override
    public void correct(int id, float x, float y, float z, float[] quaternion) {
        Ragdoll r = active.get(id);
        if (r == null) return;
        // 轻量校正：把根节点拉向服务端位置（避免强校正导致抖动）
        Vec root = r.pos[1];
        root.x += (x - root.x) * 0.05f;
        root.y += (y - root.y) * 0.05f;
        root.z += (z - root.z) * 0.05f;
    }

    @Override
    public void finish(int id) {
        Ragdoll r = active.get(id);
        if (r != null) r.finishing = true;
    }

    @Override
    public void clearAll() {
        for (Ragdoll r : active.values()) pool.addLast(r);
        active.clear();
    }

    @Override
    public float[] limbPositions(int id) {
        Ragdoll r = active.get(id);
        if (r == null) return new float[0];
        float[] out = new float[NODE_COUNT * 3];
        for (int i = 0; i < NODE_COUNT; i++) {
            out[i * 3] = r.pos[i].x;
            out[i * 3 + 1] = r.pos[i].y;
            out[i * 3 + 2] = r.pos[i].z;
        }
        return out;
    }

    @Override
    public int activeCount() {
        return active.size();
    }
}
