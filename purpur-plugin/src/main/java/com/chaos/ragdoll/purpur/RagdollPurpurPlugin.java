// 所属模块：purpur-plugin / 职责：插件入口，装配状态机/协议/判定/命令/任务，处理生命周期 / 依赖：Bukkit + common / 线程约束：onEnable/onDisable 主线程
package com.chaos.ragdoll.purpur;

import com.chaos.ragdoll.common.RagdollPhase;
import com.chaos.ragdoll.common.packet.RagdollState;
import com.chaos.ragdoll.common.packet.RagdollStop;
import com.chaos.ragdoll.common.GetupReason;
import com.chaos.ragdoll.purpur.command.RagdollCommand;
import com.chaos.ragdoll.purpur.config.PluginConfig;
import com.chaos.ragdoll.purpur.protocol.ProtocolManager;
import com.chaos.ragdoll.purpur.state.PlayerState;
import com.chaos.ragdoll.purpur.state.StateMachine;
import com.chaos.ragdoll.purpur.trigger.RagdollListener;
import com.chaos.ragdoll.purpur.trigger.TriggerPipeline;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;

/** Purpur 插件主类。权威判定全部在服务端；客户端只做表现。 */
public final class RagdollPurpurPlugin extends JavaPlugin {
    private StateMachine states;
    private ProtocolManager protocol;
    private TriggerPipeline triggers;
    private int snapshotTaskId = -1;
    private int cooldownTaskId = -1;

    @Override
    public void onEnable() {
        // R/Folia：明确不支持，友好报错并禁用，不打补丁、不装混合核心
        if (isFolia()) {
            getLogger().severe("[ragdoll] 检测到 Folia，本插件暂不支持 Folia 调度器，已禁用。");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        PluginConfig.load(this);
        states = new StateMachine();
        protocol = new ProtocolManager(this, states);
        triggers = new TriggerPipeline(states);

        protocol.register();
        getServer().getPluginManager().registerEvents(new RagdollListener(triggers, protocol, states), this);

        var cmd = getCommand("ragdoll");
        if (cmd != null) {
            RagdollCommand rc = new RagdollCommand(this, states, protocol, triggers);
            cmd.setExecutor(rc);
            cmd.setTabCompleter(rc);
        }

        startTasks();
        getLogger().info("[ragdoll] 已启用：协议 v" + com.chaos.ragdoll.common.ProtocolConstants.PROTOCOL_VERSION
                + "，MC " + getServer().getMinecraftVersion() + "（Java 21，Purpur/Paper）");
    }

    /** 周期任务：姿态快照（10Hz）+ 超时强制起身 + 冷却回 IDLE。 */
    private void startTasks() {
        long hz = Math.max(1, PluginConfig.get().stateHz);
        long period = Math.max(1L, 20L / hz); // 20 tick/秒

        // 快照任务：只对 RAGDOLL 玩家发送表现包（简化：客户端本地 Verlet，服务端只发初速度后静默）
        snapshotTaskId = Bukkit.getScheduler().runTaskTimer(this, () -> {
            long gameTime = getServer().getCurrentTick();
            for (Player p : Bukkit.getOnlinePlayers()) {
                PlayerState st = states.getIfPresent(p.getUniqueId());
                if (st == null || !st.handshaked) continue;
                if (st.phase == RagdollPhase.RAGDOLL) {
                    // 仅表现：服务端不接管实体位置；客户端本地演算。
                    // 姿态快照用当前实体位置 + 上报速度，10Hz 下发做校正。
                    RagdollState snap = new RagdollState(
                            p.getUniqueId(), st.seq, gameTime,
                            (float) p.getLocation().getX(), (float) p.getLocation().getY(), (float) p.getLocation().getZ(),
                            p.getLocation().getYaw(), p.getLocation().getPitch(),
                            new float[]{0, 0, 0, 1}, new float[0],
                            new float[]{st.lastAccel, 0f, st.lastSpeed});
                    protocol.send(p, snap);
                }
            }
        }, period, period).getTaskId();

        // 超时/冷却任务：每 10 tick 检查
        cooldownTaskId = Bukkit.getScheduler().runTaskTimer(this, () -> {
            long gameTime = getServer().getCurrentTick();
            for (Player p : Bukkit.getOnlinePlayers()) {
                java.util.UUID uuid = p.getUniqueId();
                if (states.isTimedOut(uuid, gameTime)) {
                    states.beginGetup(uuid);
                    protocol.send(p, new RagdollStop(uuid, states.get(uuid).seq, GetupReason.TIMEOUT, new float[0]));
                    states.finishGetup(uuid);
                } else {
                    states.tickCooldown(uuid, gameTime);
                }
            }
        }, 10L, 10L).getTaskId();
    }

    @Override
    public void onDisable() {
        // 取消全部周期任务，清理状态，避免幽灵布娃娃 / 重启残留
        if (snapshotTaskId >= 0) Bukkit.getScheduler().cancelTask(snapshotTaskId);
        if (cooldownTaskId >= 0) Bukkit.getScheduler().cancelTask(cooldownTaskId);
        if (protocol != null) protocol.unregister();
        if (states != null) states.clear();
        getLogger().info("[ragdoll] 已禁用，任务与状态已清理");
    }

    /** 重载入口（供 /ragdoll reload 之外调用）。 */
    public void reload() {
        PluginConfig.load(this);
        protocol.broadcastConfigSync();
    }

    private static boolean isFolia() {
        try {
            String scheduler = Bukkit.getServer().getScheduler().getClass().getName();
            return scheduler.contains("folia") || scheduler.toLowerCase().contains("folia");
        } catch (Throwable t) {
            return false;
        }
    }
}
