// 所属模块：purpur-plugin.command / 职责：/ragdoll 命令与权限、Tab 补全 / 依赖：state + protocol + trigger + config / 线程约束：主线程
package com.chaos.ragdoll.purpur.command;

import com.chaos.ragdoll.common.*;
import com.chaos.ragdoll.common.packet.RagdollStart;
import com.chaos.ragdoll.common.packet.RagdollStop;
import com.chaos.ragdoll.purpur.config.PluginConfig;
import com.chaos.ragdoll.purpur.protocol.ProtocolManager;
import com.chaos.ragdoll.purpur.state.PlayerState;
import com.chaos.ragdoll.purpur.state.StateMachine;
import com.chaos.ragdoll.purpur.trigger.TriggerPipeline;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /ragdoll 命令实现。权限节点见 README / paper-plugin.yml。 */
public final class RagdollCommand implements CommandExecutor, TabCompleter {
    private final StateMachine states;
    private final ProtocolManager protocol;
    private final TriggerPipeline triggers;
    private final org.bukkit.plugin.java.JavaPlugin plugin;

    public RagdollCommand(org.bukkit.plugin.java.JavaPlugin plugin, StateMachine states,
                          ProtocolManager protocol, TriggerPipeline triggers) {
        this.plugin = plugin;
        this.states = states;
        this.protocol = protocol;
        this.triggers = triggers;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("§e[ragdoll] /ragdoll reload|trigger|stop|dummy|config|debug|version");
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "version" -> sender.sendMessage("§a[ragdoll] 移植版 0.1.0-M1 | 协议 v" + ProtocolConstants.PROTOCOL_VERSION
                    + " | MC 1.21.11 | 兼容 Fabric companion mod");
            case "reload" -> {
                if (!checkPerm(sender, "ragdoll.admin.reload")) return true;
                long t0 = System.currentTimeMillis();
                PluginConfig.load(plugin);
                protocol.broadcastConfigSync();
                int affected = 0;
                for (Player p : Bukkit.getOnlinePlayers()) {
                    PlayerState st = states.getIfPresent(p.getUniqueId());
                    if (st != null && st.handshaked) affected++;
                }
                sender.sendMessage("§a[ragdoll] 重载完成，耗时 " + (System.currentTimeMillis() - t0)
                        + " ms，同步 " + affected + " 人，回退默认值 " + PluginConfig.lastFallbackCount() + " 项");
            }
            case "trigger" -> {
                if (!checkPerm(sender, "ragdoll.admin.trigger")) return true;
                if (args.length < 2) { sender.sendMessage("§c用法: /ragdoll trigger <player> [reason]"); return true; }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) { sender.sendMessage("§c玩家不在线: " + args[1]); return true; }
                TriggerReason reason = args.length >= 3
                        ? TriggerReason.fromWire(args[2]) : TriggerReason.CUSTOM_API;
                org.bukkit.util.Vector look = target.getLocation().getDirection();
                Vector3f dir = new Vector3f((float) look.getX(), 0.3f, (float) look.getZ()).normalize();
                TriggerPipeline.TriggerResult res = triggers.onManual(target, reason, dir);
                if (res.accepted) {
                    protocol.send(target, new RagdollStart(target.getUniqueId(), res.reason, res.seq,
                            res.impulse.x, res.impulse.y, res.impulse.z,
                            new float[0], RagdollConfigLikeDuration(), res.gameTime));
                    sender.sendMessage("§a[ragdoll] 已触发 " + target.getName());
                } else {
                    sender.sendMessage("§c[ragdoll] 触发被拒绝: " + res.rejectReason);
                }
            }
            case "stop" -> {
                if (!checkPerm(sender, "ragdoll.admin.stop")) return true;
                if (args.length < 2) { sender.sendMessage("§c用法: /ragdoll stop <player>"); return true; }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) { sender.sendMessage("§c玩家不在线: " + args[1]); return true; }
                states.interrupt(target.getUniqueId(), GetupReason.COMMAND);
                protocol.send(target, new RagdollStop(target.getUniqueId(),
                        states.get(target.getUniqueId()).seq, GetupReason.COMMAND, new float[0]));
                sender.sendMessage("§a[ragdoll] 已强制 " + target.getName() + " 起身");
            }
            case "dummy" -> sender.sendMessage("§e[ragdoll] dummy 将在 M3 实现（TODO）");
            case "config" -> sender.sendMessage("§e[ragdoll] config get/set 将在 M3 实现（TODO）");
            case "debug" -> {
                if (!checkPerm(sender, "ragdoll.admin.debug")) return true;
                if (args.length < 2) { sender.sendMessage("§c用法: /ragdoll debug <player>"); return true; }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) { sender.sendMessage("§c玩家不在线: " + args[1]); return true; }
                PlayerState st = states.get(target.getUniqueId());
                sender.sendMessage("§e[ragdoll] " + target.getName()
                        + " phase=" + st.phase + " reason=" + st.reason
                        + " seq=" + st.seq + " protocol=" + st.clientProtocol
                        + " handshaked=" + st.handshaked + " | " + protocol.stats());
            }
            default -> sender.sendMessage("§c[ragdoll] 未知子命令: " + args[0]);
        }
        return true;
    }

    private static long RagdollConfigLikeDuration() {
        return com.chaos.ragdoll.common.RagdollConfig.defaults().maxDurationMs;
    }

    private boolean checkPerm(CommandSender sender, String node) {
        if (!sender.hasPermission(node)) {
            sender.sendMessage("§c[ragdoll] 无权限: " + node);
            return false;
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            out.addAll(List.of("reload", "trigger", "stop", "dummy", "config", "debug", "version"));
        } else if (args.length == 2 && (args[0].equals("trigger") || args[0].equals("stop") || args[0].equals("debug"))) {
            for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
        } else if (args.length == 3 && args[0].equals("trigger")) {
            for (TriggerReason r : TriggerReason.values()) out.add(r.name());
        }
        return out;
    }
}
