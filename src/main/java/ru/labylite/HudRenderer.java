package ru.labylite;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import ru.labylite.ui.HudEditorScreen;
import ru.labylite.widgets.Widget;
import ru.labylite.widgets.Widgets;

public final class HudRenderer {
    public static int sw() { return (int) (Minecraft.getInstance().getWindow().getGuiScaledWidth() / Config.I.scale); }
    public static int sh() { return (int) (Minecraft.getInstance().getWindow().getGuiScaledHeight() / Config.I.scale); }
    public static int px(Widget w) { return Math.round(w.cfg().x * Math.max(0, sw() - w.scaledW())); }
    public static int py(Widget w) { return Math.round(w.cfg().y * Math.max(0, sh() - w.scaledH())); }

    /** Вызывается из HudElementRegistry каждый кадр */
    public static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (!Config.I.hud || mc.gui.hud.isHidden() || mc.player == null || mc.level == null) return;
        if (mc.gui.screen() instanceof HudEditorScreen) return;
        Stats.poll(mc);
        // красная пульсация по краям, когда мало здоровья (только визуально)
        if (Config.I.lowHpWarn && mc.player.isAlive() && mc.player.getHealth() <= 6f) {
            double pulse = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 220.0);
            Gfx.vignette(g, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(),
                    0xCC0000, 60 + (int) (70 * pulse));
        }
        if (mc.gui.screen() == null) { Waypoints.render(g); Waypoints.renderCompass(g); }
        draw(g, false);
        Notify.draw(g);
    }

    public static void draw(GuiGraphicsExtractor g, boolean preview) {
        Gfx.push(g, 0, 0, Config.I.scale);
        for (Widget wd : Widgets.ALL) {
            if (!wd.enabled()) continue;
            // у каждого виджета свой масштаб: рисуем его в локальных координатах (0,0)
            Gfx.push(g, px(wd), py(wd), wd.cfg().scale);
            wd.render(g, 0, 0, preview);
            Gfx.pop(g);
        }
        Gfx.pop(g);
    }
}
