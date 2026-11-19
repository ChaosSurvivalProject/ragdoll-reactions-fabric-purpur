// 所属模块：purpur-plugin.trigger / 职责：Bukkit 事件监听 → 判定管线 → 广播 / 依赖：trigger + protocol + state / 线程约束：Bukkit 主线程
package com.chaos.ragdoll.purpur.trigger;

import com.chaos.ragdoll.common.*;
import com.chaos.ragdoll.common.packet.RagdollStart;
import com.chaos.ragdoll.common.packet.RagdollStop;
import com.chaos.ragdoll.purpur.protocol.ProtocolManager;
import com.chaos.ragdoll.purpur.state.StateMachine;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.*;
import org.joml.Vector3f;

/**
 * Bukkit 事件监听：把源端（A/B）的 NeoForge 事件映射到 Paper/Purpur 事件。
 * 死亡/下线/切世界/传送/进载具/旁观 → 8 类中断边界。
 */
public final class RagdollListener implements Listener {
    private final TriggerPipeline triggers;
    private final ProtocolManager protocol;
    private final StateMachine states;

    public RagdollListener(TriggerPipeline triggers, ProtocolManager protocol, StateMachine states) {
        this.triggers = triggers;
        this.protocol = protocol;
        this.states = states;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player player)) return;
        // 用最终伤害；排除无敌帧（源端 graceTicks 语义）
        if (player.isInvulnerable() || e.getFinalDamage() <= 0) return;
        org.bukkit.util.Vector v = player.getLocation().toVector();
        Vector3f away = new Vector3f((float) v.getX(), 0.35f, (float) v.getZ()).normalize();
        TriggerPipeline.TriggerResult r = triggers.onDamage(player, e.getCause(), e.getFinalDamage(), away);
        if (r.accepted) emitStart(player, r);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onExplosion(EntityExplodeEvent e) {
        float power = 1.0f; // TODO(需核实)：从爆炸源提取真实 power（Paper API 字段）
        for (var ent : e.getEntity().getNearbyEntities(8, 8, 8)) {
            if (!(ent instanceof Player player)) continue;
            Vector3f away = toAway(player, e.getLocation());
            TriggerPipeline.TriggerResult r = triggers.onExplosion(player, power, away);
            if (r.accepted) emitStart(player, r);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent e) {
        if (e.getEntity() instanceof Player player) interrupt(player, GetupReason.DEATH);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) {
        interrupt(e.getPlayer(), GetupReason.LOGOUT);
        states.remove(e.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent e) {
        interrupt(e.getPlayer(), GetupReason.WORLD_CHANGE);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onTeleport(PlayerTeleportEvent e) {
        if (e.getFrom().getWorld().equals(e.getTo().getWorld())
                && e.getFrom().distanceSquared(e.getTo()) < 1e-6) return;
        interrupt(e.getPlayer(), GetupReason.TELEPORT);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        // 重连补发：先标记 DESYNC，握手后补 StateSnapshot（简化：握手在 ProtocolManager 完成）
        states.markDesync(e.getPlayer().getUniqueId());
    }

    private void emitStart(Player player, TriggerPipeline.TriggerResult r) {
        RagdollStart start = new RagdollStart(player.getUniqueId(), r.reason, r.seq,
                r.impulse.x, r.impulse.y, r.impulse.z, new float[0],
                com.chaos.ragdoll.common.RagdollConfig.defaults().maxDurationMs, r.gameTime);
        protocol.send(player, start);
        // 广播给可视范围内其他玩家（其他人也能看到布娃娃表现）
        protocol.broadcastNearby(player.getLocation(), start,
                com.chaos.ragdoll.purpur.config.PluginConfig.get().broadcastRadius);
    }

    private void interrupt(Player player, GetupReason why) {
        if (states.getIfPresent(player.getUniqueId()) == null) return;
        if (!states.get(player.getUniqueId()).isRagdolled()) return;
        states.interrupt(player.getUniqueId(), why);
        protocol.send(player, new RagdollStop(player.getUniqueId(),
                states.get(player.getUniqueId()).seq, why, new float[0]));
    }

    private static Vector3f toAway(Player player, org.bukkit.Location source) {
        org.bukkit.util.Vector a = player.getLocation().toVector().subtract(source.toVector());
        if (a.lengthSquared() < 1e-6) return new Vector3f(0, 1, 0);
        a.normalize();
        return new Vector3f((float) a.getX(), 0.35f, (float) a.getZ()).normalize();
    }
}
