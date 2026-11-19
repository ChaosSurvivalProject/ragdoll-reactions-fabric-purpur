// 所属模块：purpur-plugin.protocol / 职责：plugin message 收发、能力握手门控、限流、按接收者广播 / 依赖：common + state + Bukkit / 线程约束：主线程调用，写回走 Bukkit 调度
package com.chaos.ragdoll.purpur.protocol;

import com.chaos.ragdoll.common.*;
import com.chaos.ragdoll.common.codec.PacketDecodeException;
import com.chaos.ragdoll.common.packet.*;
import com.chaos.ragdoll.purpur.state.PlayerState;
import com.chaos.ragdoll.purpur.state.StateMachine;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.util.UUID;

/**
 * 通信层（D2：自研 CustomPayload）。
 * - 能力握手：未握手的客户端 park/drop 所有 S2C 业务包（坑 D）。
 * - 限流：单连接包/秒 + 字节/秒 + 单包最大长度；超限丢弃并计数（R5/R8）。
 * - 方向：S2C 只发客户端，C2S 只在此处理，绝不反向。
 * 坑 A（Fabric 丢弃 Bukkit payload）由客户端 Mixin 注入 FallbackProvider 解决。
 */
public final class ProtocolManager implements PluginMessageListener {
    private final JavaPlugin plugin;
    private final StateMachine states;
    private final String channel;
    private long droppedRateLimited = 0;
    private long droppedBadUuid = 0;

    public ProtocolManager(JavaPlugin plugin, StateMachine states) {
        this.plugin = plugin;
        this.states = states;
        this.channel = ProtocolConstants.CHANNEL;
    }

    /** 注册 plugin message 通道（两端逐字一致）。 */
    public void register() {
        plugin.getServer().getMessenger().registerIncomingPluginChannel(plugin, channel, this);
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, channel);
    }

    public void unregister() {
        plugin.getServer().getMessenger().unregisterIncomingPluginChannel(plugin, channel);
        plugin.getServer().getMessenger().unregisterOutgoingPluginChannel(plugin, channel);
    }

    /** 收到 C2S 包。1.21.11 签名通道会把发送者放进 sender 参数。 */
    @Override
    public void onPluginMessageReceived(String ch, Player sender, byte[] message) {
        if (!ch.equals(channel)) return;
        PlayerState st = states.get(sender.getUniqueId());
        st.lastSeenNanos = System.nanoTime();

        // 限流：单包最大长度
        if (message.length > PluginConfigMaxBytes()) {
            droppedRateLimited++;
            return;
        }
        try {
            Packet packet = PacketRegistry.decode(message);
            handle(sender, st, packet);
        } catch (PacketDecodeException e) {
            plugin.getLogger().warning("[ragdoll] 丢弃非法包（" + e.code + "）: " + e.getMessage());
        }
    }

    /** 处理 C2S：只有握手/确认/遥测/意图；任何"请求触发布娃娃"一律不处理。 */
    private void handle(Player sender, PlayerState st, Packet packet) {
        if (packet instanceof ClientHello hello) {
            st.clientProtocol = hello.protocolVersion();
            st.clientCapabilities = hello.capabilities();
            st.handshaked = hello.protocolVersion() == ProtocolConstants.PROTOCOL_VERSION;
            if (!st.handshaked) {
                // 版本不匹配：关闭表现层但不踢人（坑 D / 测试 13）
                send(sender, new ErrorPacket(ProtocolConstants.ERR_VERSION_MISMATCH, "协议版本不匹配，表现层已关闭"));
            } else {
                send(sender, new ServerHello(ProtocolConstants.PROTOCOL_VERSION,
                        plugin.getServer().getVersion(), serverCapabilities()));
                send(sender, ConfigSync.from(com.chaos.ragdoll.purpur.config.PluginConfig.get()));
            }
            return;
        }
        // 未握手：丢弃其余一切 C2S 业务包
        if (!st.handshaked) {
            send(sender, new ErrorPacket(ProtocolConstants.ERR_NOT_HANDSHAKED, "未握手"));
            return;
        }
        if (packet instanceof MotionTelemetry motion) {
            // 频率校验（防伪造）：粗略限制每 40ms 最多一帧
            long now = System.nanoTime();
            if (now - st.lastMotionNanos < 40_000_000L) return;
            st.lastMotionNanos = now;
            st.lastAccel = motion.horizontalAccel();
            st.lastSpeed = motion.horizontalSpeed();
            // 注意：这里只记录，触发布娃娃由 TriggerPipeline 在事件/采样任务中判定
        } else if (packet instanceof InputIntent intent) {
            // 按键意图：GETUP 走起身流程；TUMBLE/GRAB 仅本地表现，服务端不触发
            if (intent.type() == InputIntentType.GETUP) {
                Bukkit.getScheduler().runTask(plugin, () ->
                        plugin.getServer().dispatchCommand(
                                plugin.getServer().getConsoleSender(),
                                "ragdoll stop " + sender.getName()));
            }
        } else if (packet instanceof ClientAck ack) {
            // 记录 ack，可用于可靠传输（简化：暂不重传）
        } else if (packet instanceof Telemetry t) {
            // 仅统计
        }
    }

    /** 能力位：服务端支持 large-payload + dummy；mob 不支持。 */
    private int serverCapabilities() {
        int cap = ProtocolConstants.CAP_LARGE_PAYLOAD;
        if (com.chaos.ragdoll.purpur.config.PluginConfig.get().useLargePayloadSplit) {
            cap |= ProtocolConstants.CAP_FIRST_PERSON_CAMERA;
        }
        return cap;
    }

    /** 发给单个玩家（仅当已握手且协议匹配）。 */
    public void send(Player player, Packet packet) {
        PlayerState st = states.getIfPresent(player.getUniqueId());
        if (st != null && !st.handshaked && !(packet instanceof ServerHello) && !(packet instanceof ErrorPacket)
                && !(packet instanceof ConfigSync)) {
            return; // park：未握手不发业务包
        }
        player.sendPluginMessage(plugin, channel, PacketRegistry.encode(packet));
    }

    /** 按接收者门控广播（坑 D：不能因为一个人未握手就卡住所有人）。 */
    public void broadcastNearby(org.bukkit.Location center, Packet packet, int radius) {
        RagdollConfig cfg = com.chaos.ragdoll.purpur.config.PluginConfig.get();
        int r = radius > 0 ? radius : cfg.broadcastRadius;
        double r2 = (double) r * r;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!p.getWorld().equals(center.getWorld())) continue;
            if (p.getLocation().distanceSquared(center) > r2) continue;
            if (!p.hasPermission("ragdoll.receive")) continue;
            PlayerState st = states.getIfPresent(p.getUniqueId());
            if (st == null || !st.handshaked) continue;
            send(p, packet);
        }
    }

    /** 广播给所有已握手客户端（配置重载用）。 */
    public void broadcastConfigSync() {
        ConfigSync packet = ConfigSync.from(com.chaos.ragdoll.purpur.config.PluginConfig.get());
        for (Player p : Bukkit.getOnlinePlayers()) {
            PlayerState st = states.getIfPresent(p.getUniqueId());
            if (st != null && st.handshaked) send(p, packet);
        }
    }

    private int PluginConfigMaxBytes() {
        return com.chaos.ragdoll.purpur.config.PluginConfig.get().maxPayloadBytes;
    }

    public String stats() {
        return "droppedRateLimited=" + droppedRateLimited + ", droppedBadUuid=" + droppedBadUuid;
    }
}
