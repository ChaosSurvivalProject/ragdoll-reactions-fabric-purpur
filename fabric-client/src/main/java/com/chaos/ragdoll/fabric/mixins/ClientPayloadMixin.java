// 所属模块：fabric-client.mixins / 职责：坑 A —— 让 Fabric 客户端接受来自 Bukkit/Purpur 的 custom payload / 依赖：Mixin + MC / 线程约束：客户端网络线程
package com.chaos.ragdoll.fabric.mixins;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 坑 A（提示文 11.4）：Fabric 客户端默认丢弃来自 Bukkit/Paper/Purpur 插件的
 * ClientboundCustomPayloadPacket —— 因为它不在 vanilla/已知 payload registry 中，
 * FallbackProvider 返回 null，导致"服务端发得出去、客户端永远收不到"。
 *
 * 为什么必须 mixin：这是 ClientboundCustomPayloadPacket 构造期对 FallbackProvider 的行为，
 * 无法用公开 Fabric API 覆盖。
 * 失效降级：若注入未命中（defaultRequire=1 会报错），表现为客户端收不到任何 S2C 包，
 * 布娃娃完全不工作 —— 属于阻塞级，必须修复而非静默。
 *
 * TODO(需核实)：1.21.11 Mojang Mappings 下
 *   - ClientboundCustomPayloadPacket 的构造签名与 payload() 访问器名
 *   - FallbackProvider 的确切类型（CustomPacketPayload.FallbackProvider）
 *   - handle(ClientPacketListener, ...) 的方法名与描述符
 * 须对照 1.21.11 Javadoc 逐项确认后再落笔，勿凭记忆照抄。
 */
@Mixin(ClientboundCustomPayloadPacket.class)
public abstract class ClientPayloadMixin {

    /**
     * 方案（二选一，按 1.21.11 实际 API 决定）：
     * (1) 在 <init> 注入，把 ragdoll:main 的 ResourceLocation 映射到一个自定义 StreamCodec，
     *     使 payload 能被反序列化为 RagdollPayload（而非 unknown）。
     * (2) 在 handle 的 HEAD 判断 payload instanceof RagdollPayload，提前消费并 ci.cancel()。
     *
     * 这里给出骨架与注释，具体 Inject 目标 TODO(需核实)。
     */
    @Inject(method = "handle", at = @At("HEAD"), cancellable = true)
    private void onHandle(Object listener, CallbackInfo ci) {
        // TODO(需核实)：
        //   CustomPacketPayload p = ((ClientboundCustomPayloadPacket)(Object)this).payload();
        //   if (p instanceof RagdollPayload rp) {
        //       ClientPacketHandlerBridge.receive(rp.bytes());   // 转给 PacketRegistry.decode
        //       ci.cancel();
        //   }
    }

    /** 占位：ragdoll:main 的 ResourceLocation 常量（两端逐字一致）。 */
    static final ResourceLocation CHANNEL_ID =
            ResourceLocation.fromNamespaceAndPath("ragdoll", "main");
}
