// 所属模块：fabric-client / 职责：Fabric 客户端入口（注册 payload、网络处理器、按键、渲染钩子） / 依赖：Fabric API + common + physics / 线程约束：客户端
package com.chaos.ragdoll.fabric;

import com.chaos.ragdoll.common.*;
import com.chaos.ragdoll.common.codec.ByteBufWriter;
import com.chaos.ragdoll.common.packet.*;
import com.chaos.ragdoll.fabric.client.ClientState;
import com.chaos.ragdoll.fabric.client.PacketHandler;
import com.chaos.ragdoll.fabric.input.Keybindings;
import com.chaos.ragdoll.fabric.physics.RagdollPhysicsBackend;
import com.chaos.ragdoll.fabric.physics.VerletRagdollBackend;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 客户端入口。environment=client，无服务端 entrypoint。
 * 注册 ragdoll:main 通道的 payload，收到后解码交给 PacketHandler（纯逻辑）。
 *
 * TODO(需核实)：1.21.11 下
 *   - PayloadTypeRegistry.playS2C().register(ID, CODEC) 的确切签名
 *   - CustomPacketPayload.Type + StreamCodec<RegistryFriendlyByteBuf, RagdollPayload> 构造
 *   - ClientPlayNetworking.registerGlobalReceiver(Type, handler) 的参数顺序
 *   - 大包用 registerLarge(ID, CODEC, maxPacketSize)
 * 须对照 Fabric API（0.139.4+1.21.11 级）文档确认。
 */
public final class RagdollFabricClient implements ClientModInitializer {
    public static final String MODID = "ragdoll_fabric_client";
    public static final ResourceLocation CHANNEL_ID =
            ResourceLocation.fromNamespaceAndPath("ragdoll", "main");

    private static ClientState state = new ClientState();
    private static RagdollPhysicsBackend physics = new VerletRagdollBackend();
    private static PacketHandler handler;

    @Override
    public void onInitializeClient() {
        // 渲染/相机副作用的空实现骨架（MC 侧按需填充）
        handler = new PacketHandler(state, physics, new NoopEffects());

        // 构建 payload 类型与 codec（把裸 byte[] 包进 custom payload）
        CustomPacketPayload.Type<RagdollPayload> type = new CustomPacketPayload.Type<>(CHANNEL_ID);
        StreamCodec<RegistryFriendlyByteBuf, RagdollPayload> codec = StreamCodec.ofMember(
                RagdollPayload::write, RagdollPayload::read);

        // 收发两端都要注册（1.21.11 PayloadTypeRegistry 四阶段方法）
        PayloadTypeRegistry.playS2C().register(type, codec);
        // configuration 阶段握手可选：TODO(需核实) 是否需要 configurationS2C 注册

        ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) -> {
            // 解码在客户端主线程完成，交给纯逻辑处理器
            context.client().execute(() -> {
                try {
                    Packet packet = PacketRegistry.decode(payload.bytes);
                    handler.handle(packet);
                } catch (Exception e) {
                    System.err.println("[ragdoll] 丢弃非法 S2C 包: " + e.getMessage());
                }
            });
        });

        // 按键意图上报：把意图编码成 C2S ClientHello/InputIntent 发送
        Keybindings.register(intent -> {
            byte[] bytes = PacketRegistry.encode(new InputIntent(intent, System.currentTimeMillis()));
            ClientPlayNetworking.send(new RagdollPayload(bytes));
        });

        // 断线清理
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register(
                (netHandler, client) -> handler.clear());
    }

    /** 自定义 payload：承载 ragdoll 协议字节。 */
    public static final class RagdollPayload implements CustomPacketPayload {
        final byte[] bytes;
        RagdollPayload(byte[] bytes) { this.bytes = bytes; }
        static RagdollPayload read(RegistryFriendlyByteBuf buf) {
            return new RagdollPayload(buf.readByteArray(ProtocolConstants.DEFAULT_MAX_PAYLOAD_BYTES));
        }
        void write(RegistryFriendlyByteBuf buf) {
            buf.writeByteArray(bytes);
        }
        @Override public Type<? extends CustomPacketPayload> type() {
            return new CustomPacketPayload.Type<>(CHANNEL_ID);
        }
    }

    /** 渲染/相机副作用的空实现（占位，后续里程碑填充真实渲染）。 */
    private static final class NoopEffects implements PacketHandler.Effects {
        public void onServerHello(ServerHello h) {}
        public void onConfigSync(ConfigSync c) {}
        public void onRagdollStart(RagdollStart s, int id) {}
        public void onRagdollStop(RagdollStop s) {}
        public void onDummySpawn(DummySpawn s) {}
        public void onDummyDespawn(DummyDespawn s) {}
        public void onError(ErrorPacket e) {}
    }

    public static ClientState getState() { return state; }
    public static RagdollPhysicsBackend getPhysics() { return physics; }
}
