// 所属模块：purpur-plugin.config / 职责：解析 config.yml 为 common.RagdollConfig，校验并回退 / 依赖：Bukkit ConfigurationSection + common / 线程约束：加载/重载时主线程
package com.chaos.ragdoll.purpur.config;

import com.chaos.ragdoll.common.RagdollConfig;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

/** 配置加载器：结构定义在 common，此处只解析 + 校验 + 回退。 */
public final class PluginConfig {
    private static RagdollConfig current = RagdollConfig.defaults();
    private static int fallbackCount = 0;

    private PluginConfig() {}

    public static RagdollConfig get() {
        return current;
    }

    public static int lastFallbackCount() {
        return fallbackCount;
    }

    /** 从插件的 config.yml 重新加载。非法值回退默认并 WARN，不让插件崩。 */
    public static RagdollConfig load(JavaPlugin plugin) {
        fallbackCount = 0;
        plugin.saveDefaultConfig();
        FileConfiguration c = plugin.getConfig();

        int version = clampInt(c.getInt("version", 1), 1, 1, "version", plugin);
        boolean enabled = c.getBoolean("enabled", true);
        double sensitivity = clampDouble(c.getDouble("sensitivity", 1.0), 0.1, 10.0, "sensitivity", plugin);
        double launchClamp = clampDoubleNonNeg(c.getDouble("launch-speed-clamp", 3.0), 3.0, "launch-speed-clamp", plugin);
        long cooldown = clampLongNonNeg(c.getLong("re-trigger-cooldown-ms", 3000L), 3000L, "re-trigger-cooldown-ms", plugin);
        boolean creative = c.getBoolean("affect-creative", false);
        long maxDuration = clampLongNonNeg(c.getLong("max-ragdoll-duration-ms", 15000L), 15000L, "max-ragdoll-duration-ms", plugin);
        int stateHz = clampInt(c.getInt("sync.state-hz", 10), 1, 30, "sync.state-hz", plugin);
        int maxPayload = clampInt(c.getInt("sync.max-payload-bytes", 32767), 256, 32767, "sync.max-payload-bytes", plugin);
        int radius = Math.max(0, c.getInt("sync.broadcast-radius", 64));
        double minImpact = clampDouble(c.getDouble("min-impact", 0.5), 0.0, 100.0, "min-impact", plugin);
        double impactMul = clampDoubleNonNeg(c.getDouble("impact-damage-multiplier", 1.0), 1.0, "impact-damage-multiplier", plugin);

        List<String> causes = sanitizeNamespacedList(c.getStringList("damage-causes"), plugin, "damage-causes");
        if (causes.isEmpty()) {
            causes = new ArrayList<>(RagdollConfig.defaults().damageCauses);
        }
        List<String> items = sanitizeNamespacedList(c.getStringList("ragdoll-on-hit-items"), plugin, "ragdoll-on-hit-items");

        current = new RagdollConfig(
                version, enabled, sensitivity, launchClamp, cooldown, creative,
                causes, items, maxDuration, stateHz, minImpact,
                c.getBoolean("auto-getup-on-timeout", true), impactMul,
                c.getBoolean("apply-impact-damage", false), radius, maxPayload,
                c.getBoolean("sync.use-large-payload-split", true));
        return current;
    }

    /**
     * 每世界覆盖：worlds.<name>.* 优先级高于全局。
     * TODO(需核实)：在 StateMachine 判定时读取 Bukkit config 的 worlds 段并接入。
     * 当前返回全局 enabled，保证行为正确（只是不支持逐世界覆写）。
     */
    public static boolean worldEnabled(String worldName) {
        return current.enabled;
    }

    private static int clampInt(int v, int min, int max, String key, JavaPlugin plugin) {
        if (v < min || v > max) {
            int fixed = Math.max(min, Math.min(max, v));
            plugin.getLogger().log(Level.WARNING, "[ragdoll] 配置项 {0}={1} 越界，回退为 {2}", new Object[]{key, v, fixed});
            fallbackCount++;
            return fixed;
        }
        return v;
    }

    private static double clampDouble(double v, double min, double max, String key, JavaPlugin plugin) {
        if (v < min || v > max || Double.isNaN(v)) {
            double fixed = Math.max(min, Math.min(max, v));
            if (Double.isNaN(fixed) || Double.isInfinite(fixed)) fixed = 1.0;
            plugin.getLogger().log(Level.WARNING, "[ragdoll] 配置项 {0}={1} 越界，回退为 {2}", new Object[]{key, v, fixed});
            fallbackCount++;
            return fixed;
        }
        return v;
    }

    private static double clampDoubleNonNeg(double v, double def, String key, JavaPlugin plugin) {
        if (v < 0 || Double.isNaN(v) || Double.isInfinite(v)) {
            plugin.getLogger().log(Level.WARNING, "[ragdoll] 配置项 {0} 非法，回退为 {1}", new Object[]{key, def});
            fallbackCount++;
            return def;
        }
        return v;
    }

    private static long clampLongNonNeg(long v, long def, String key, JavaPlugin plugin) {
        if (v < 0) {
            plugin.getLogger().log(Level.WARNING, "[ragdoll] 配置项 {0} 非法，回退为 {1}", new Object[]{key, def});
            fallbackCount++;
            return def;
        }
        return v;
    }

    /** 过滤非法 namespaced id（大写、非法字符）。 */
    private static List<String> sanitizeNamespacedList(List<String> in, JavaPlugin plugin, String key) {
        List<String> out = new ArrayList<>();
        for (String s : in) {
            if (s != null && s.matches(com.chaos.ragdoll.common.ProtocolConstants.NAMESPACED_ID_REGEX)) {
                out.add(s);
            } else if (s != null && key.equals("damage-causes") && s.matches("[A-Z_]+")) {
                out.add(s); // DamageCause 全大写枚举名
            } else {
                plugin.getLogger().warning("[ragdoll] 配置项 " + key + " 含非法值，已丢弃: " + s);
                fallbackCount++;
            }
        }
        return out;
    }
}
