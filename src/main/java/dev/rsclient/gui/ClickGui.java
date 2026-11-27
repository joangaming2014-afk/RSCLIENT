package dev.rsclient.gui;

import dev.rsclient.Config;
import dev.rsclient.module.Category;
import dev.rsclient.module.Module;
import dev.rsclient.module.ModuleManager;
import dev.rsclient.setting.Setting;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntConsumer;

/**
 * Left click a module = toggle. Right click a module = show/hide its settings.
 * Settings: left click = toggle / increase / next, right click = decrease / previous.
 */
public class ClickGui extends Screen {
    private record Zone(int x1, int y1, int x2, int y2, IntConsumer action) {}

    private static final Set<String> EXPANDED = new HashSet<>();
    private final List<Zone> zones = new ArrayList<>();

    public ClickGui() { super(Text.literal("RS Client")); }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void removed() { Config.save(); }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        zones.clear();
        ctx.fill(0, 0, width, height, 0x88000000);

        int panelW = 128, gap = 8, x = 10;
        for (Category cat : Category.values()) {
            int y = 10;
            ctx.fill(x, y, x + panelW, y + 14, 0xFF1F6FEB);
            ctx.drawTextWithShadow(textRenderer, cat.label, x + 4, y + 3, 0xFFFFFFFF);
            y += 14;

            for (Module m : ModuleManager.in(cat)) {
                final Module mod = m;
                boolean hover = mouseX >= x && mouseX < x + panelW && mouseY >= y && mouseY < y + 13;
                int bg = m.isEnabled() ? 0xFF2D7D46 : (hover ? 0xFF3A3A3A : 0xFF262626);
                ctx.fill(x, y, x + panelW, y + 13, bg);
                ctx.drawTextWithShadow(textRenderer, m.name, x + 4, y + 3, 0xFFFFFFFF);
                if (!m.settings.isEmpty()) {
                    ctx.drawTextWithShadow(textRenderer, EXPANDED.contains(m.name) ? "-" : "+",
                            x + panelW - 10, y + 3, 0xFFAAAAAA);
                }
                zones.add(new Zone(x, y, x + panelW, y + 13, btn -> {
                    if (btn == 0) mod.toggle();
                    else if (btn == 1 && !mod.settings.isEmpty()) {
                        if (!EXPANDED.remove(mod.name)) EXPANDED.add(mod.name);
                    }
                }));
                if (hover) ctx.drawTooltip(textRenderer, Text.literal(m.description), mouseX, mouseY);
                y += 13;

                if (EXPANDED.contains(m.name)) {
                    for (Setting<?> s : m.settings) {
                        final Setting<?> set = s;
                        ctx.fill(x, y, x + panelW, y + 12, 0xFF181818);
                        ctx.drawTextWithShadow(textRenderer, s.name, x + 8, y + 2, 0xFFCCCCCC);
                        String v = s.display();
                        ctx.drawTextWithShadow(textRenderer, v, x + panelW - 4 - textRenderer.getWidth(v), y + 2,
                                v.equals("ON") ? 0xFF55FF55 : v.equals("OFF") ? 0xFFFF5555 : 0xFFFFDD66);
                        zones.add(new Zone(x, y, x + panelW, y + 12, btn -> set.click(btn == 1)));
                        y += 12;
                    }
                }
            }
            x += panelW + gap;
        }

        ctx.drawTextWithShadow(textRenderer, "Right Shift: close  |  Left click: toggle  |  Right click: settings",
                10, height - 14, 0xFFAAAAAA);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int btn = click.button();
        for (Zone z : zones) {
            if (mx >= z.x1 && mx < z.x2 && my >= z.y1 && my < z.y2) {
                z.action.accept(btn);
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }
}
