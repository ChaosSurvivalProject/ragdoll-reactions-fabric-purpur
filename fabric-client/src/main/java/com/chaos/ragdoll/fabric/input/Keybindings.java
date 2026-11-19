// 所属模块：fabric-client.input / 职责：客户端按键绑定（H 翻滚 / Shift 起身 / 抓取） / 依赖：Fabric API + MC / 线程约束：客户端主线程
package com.chaos.ragdoll.fabric.input;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** 键位：只上报 InputIntent（意图），本地不直接改变服务端状态。 */
public final class Keybindings {
    private static final KeyBinding TUMBLE = new KeyBinding(
            "key.ragdoll.tumble", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "category.ragdoll");
    private static final KeyBinding GETUP = new KeyBinding(
            "key.ragdoll.getup", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_SHIFT, "category.ragdoll");
    private static final KeyBinding GRAB = new KeyBinding(
            "key.ragdoll.grab", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.ragdoll");

    /** 意图上报回调（由入口注入，发送到服务端）。 */
    public interface IntentSender {
        void send(com.chaos.ragdoll.common.InputIntentType type);
    }

    public static void register(IntentSender sender) {
        KeyBindingHelper.registerKeyBinding(TUMBLE);
        KeyBindingHelper.registerKeyBinding(GETUP);
        KeyBindingHelper.registerKeyBinding(GRAB);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (TUMBLE.wasPressed()) sender.send(com.chaos.ragdoll.common.InputIntentType.TUMBLE);
            if (GETUP.wasPressed()) sender.send(com.chaos.ragdoll.common.InputIntentType.GETUP);
            if (GRAB.wasPressed()) sender.send(com.chaos.ragdoll.common.InputIntentType.GRAB);
        });
    }

    /** 默认键必须合法（避免 26.3 的 "-1 默认 keybind 崩溃" 类问题）：上面用具体 GLFW 键，不用 -1。 */
}
