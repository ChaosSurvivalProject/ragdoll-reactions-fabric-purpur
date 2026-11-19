// 所属模块：common 测试 / 职责：配置默认值对齐提示文第 9 节 / 依赖：JUnit / 线程约束：无
package com.chaos.ragdoll.common;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConfigDefaultsTest {
    @Test
    void defaultsMatchSpec() {
        RagdollConfig c = RagdollConfig.defaults();
        assertTrue(c.enabled);
        assertEquals(1.0, c.sensitivity);
        assertEquals(3.0, c.launchSpeedClamp);
        assertEquals(3000L, c.cooldownMs);
        assertFalse(c.affectCreative);
        assertEquals(0.5, c.minImpact);
        assertEquals(15000L, c.maxDurationMs);
        assertEquals(10, c.stateHz);
        assertEquals(64, c.broadcastRadius);
        assertEquals(32767, c.maxPayloadBytes);
        assertFalse(c.applyImpactDamage);
        assertTrue(c.damageCauses.contains("FLY_INTO_WALL"));
    }

    @Test
    void configIsImmutable() {
        RagdollConfig c = RagdollConfig.defaults();
        assertThrows(UnsupportedOperationException.class, () -> c.damageCauses.add("X"));
    }
}
