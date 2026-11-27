package dev.rsclient;

import dev.rsclient.gui.ClickGui;
import dev.rsclient.module.Hud;
import dev.rsclient.module.Module;
import dev.rsclient.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class Client implements ClientModInitializer {
    private static boolean wasDown;

    @Override
    public void onInitializeClient() {
        ModuleManager.init();
        Config.load();

        ClientTickEvents.END_CLIENT_TICK.register(Client::tick);

        HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT,
                Identifier.of("rsclient", "hud"),
                (ctx, tickCounter) -> {
                    Hud hud = ModuleManager.get(Hud.class);
                    if (hud.isEnabled()) hud.render(ctx);
                    dev.rsclient.module.BlockEsp esp = ModuleManager.get(dev.rsclient.module.BlockEsp.class);
                    if (esp.isEnabled()) esp.render(ctx);
                });
    }

    private static void tick(MinecraftClient mc) {
        if (mc.getWindow() == null) return;

        // Right Shift opens/closes the ClickGUI (polled directly so it also closes the GUI).
        boolean down = GLFW.glfwGetKey(mc.getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        if (down && !wasDown) {
            if (mc.currentScreen == null) mc.setScreen(new ClickGui());
            else if (mc.currentScreen instanceof ClickGui) mc.setScreen(null);
        }
        wasDown = down;

        if (mc.player == null || mc.world == null) return;
        for (Module m : ModuleManager.all()) {
            if (m.isEnabled()) m.onTick();
        }
    }
}
