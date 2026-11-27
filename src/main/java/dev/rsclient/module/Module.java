package dev.rsclient.module;

import dev.rsclient.setting.Setting;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;

public abstract class Module {
    protected static final MinecraftClient mc = MinecraftClient.getInstance();

    public final String name;
    public final String description;
    public final Category category;
    public final List<Setting<?>> settings = new ArrayList<>();
    private boolean enabled;

    protected Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
    }

    protected <S extends Setting<?>> S add(S s) {
        settings.add(s);
        return s;
    }

    public boolean isEnabled() { return enabled; }

    public void setEnabled(boolean on) {
        if (on == enabled) return;
        enabled = on;
        if (mc.player != null) {
            if (on) onEnable(); else onDisable();
        }
    }

    public void toggle() { setEnabled(!enabled); }

    /** Used when loading config before a world exists (no onEnable call). */
    public void setEnabledSilently(boolean on) { enabled = on; }

    public void onEnable() {}
    public void onDisable() {}
    public void onTick() {}
}
