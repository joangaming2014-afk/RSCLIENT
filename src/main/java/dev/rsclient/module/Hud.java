package dev.rsclient.module;

import dev.rsclient.setting.BoolSetting;
import dev.rsclient.setting.NumSetting;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

public class Hud extends Module {
    public final BoolSetting watermark = add(new BoolSetting("Watermark", true));
    public final BoolSetting coords = add(new BoolSetting("Coordinates", true));
    public final BoolSetting fps = add(new BoolSetting("FPS", true));
    public final BoolSetting moduleList = add(new BoolSetting("Module list", true));
    public final BoolSetting baseList = add(new BoolSetting("Base finder list", true));
    public final NumSetting alpha = add(new NumSetting("Text alpha", 255, 80, 255, 15));

    public Hud() {
        super("HUD", "On-screen overlay.", Category.RENDER);
        setEnabledSilently(true);
    }

    private int color(int rgb) { return (alpha.asInt() << 24) | (rgb & 0xFFFFFF); }

    public void render(DrawContext ctx) {
        if (mc.player == null || mc.options.hudHidden) return;
        var tr = mc.textRenderer;
        int y = 4;
        if (watermark.get()) { ctx.drawTextWithShadow(tr, "RS Client", 4, y, color(0x55FFFF)); y += 11; }
        if (coords.get()) {
            ctx.drawTextWithShadow(tr, "XYZ " + mc.player.getBlockX() + " " + mc.player.getBlockY()
                    + " " + mc.player.getBlockZ(), 4, y, color(0xFFFFFF));
            y += 11;
        }
        if (fps.get()) { ctx.drawTextWithShadow(tr, mc.getCurrentFps() + " FPS", 4, y, color(0xAAAAAA)); y += 11; }

        BaseFinder bf = ModuleManager.get(BaseFinder.class);
        if (baseList.get() && bf.isEnabled()) {
            y += 4;
            ctx.drawTextWithShadow(tr, "Base finder", 4, y, color(0xFFAA00));
            y += 11;
            int n = 0;
            for (BaseFinder.Hit h : bf.sorted()) {
                if (n++ >= bf.maxResults.asInt()) break;
                int bx = h.sample != null ? h.sample.getX() : h.cx * 16 + 8;
                int bz = h.sample != null ? h.sample.getZ() : h.cz * 16 + 8;
                double dist = Math.sqrt(Math.pow(bx - mc.player.getX(), 2) + Math.pow(bz - mc.player.getZ(), 2));
                ctx.drawTextWithShadow(tr, "X " + bx + "  Z " + bz + "  [" + h.score + "]  " + (int) dist + "m",
                        4, y, color(0xFFDD88));
                y += 10;
            }
            if (n == 0) { ctx.drawTextWithShadow(tr, "(nothing found yet)", 4, y, color(0x888888)); }
        }

        if (moduleList.get()) {
            List<String> names = new ArrayList<>();
            for (Module m : ModuleManager.all()) if (m.isEnabled() && m != this) names.add(m.name);
            names.sort((a, b) -> tr.getWidth(b) - tr.getWidth(a));
            int ry = 4, w = ctx.getScaledWindowWidth();
            for (String s : names) {
                ctx.drawTextWithShadow(tr, s, w - tr.getWidth(s) - 4, ry, color(0x55FF55));
                ry += 10;
            }
        }
    }
}
