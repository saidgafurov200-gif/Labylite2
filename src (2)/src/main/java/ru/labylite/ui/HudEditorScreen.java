package ru.labylite.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import ru.labylite.Config;
import ru.labylite.Gfx;
import ru.labylite.HudRenderer;
import ru.labylite.widgets.Widget;
import ru.labylite.widgets.Widgets;

/** Перетаскивание виджетов мышкой, как в редакторе LabyMod */
public class HudEditorScreen extends Screen {
    private final Screen parent;
    private Widget drag;
    private int grabX, grabY;
    private Btn reset, done;

    public HudEditorScreen(Screen parent) {
        super(Component.literal("HUD editor"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        reset = new Btn(() -> "Сбросить позиции", () -> {
            for (Widget w : Widgets.ALL) { var c = w.cfg(); c.x = w.dx; c.y = w.dy; }
            Config.save();
        });
        done = new Btn(() -> "Готово", this::onClose);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        Gfx.fill(g, 0, 0, width, height, 0x80000000);
        HudRenderer.draw(g, true);
        float s = Config.I.scale;
        Gfx.push(g, 0, 0, s);
        for (Widget w : Widgets.ALL) {
            if (!w.enabled() || w.w == 0) continue;
            boolean hov = w == drag || (drag == null && inside(w, mx / s, my / s));
            Gfx.outline(g, HudRenderer.px(w) - 1, HudRenderer.py(w) - 1, w.w + 2, w.h + 2, hov ? Gfx.ACCENT : 0x66FFFFFF);
        }
        Gfx.pop(g);
        Gfx.centered(g, "Перетаскивай виджеты мышкой. Включать/выключать - в настройках (Right Shift).", width / 2, 8, 0xFFFFFFFF, true);
        reset.w = 110; reset.h = 20; reset.x = width / 2 - 114; reset.y = height / 2;
        done.w = 110; done.h = 20; done.x = width / 2 + 4; done.y = height / 2;
        reset.render(g, mx, my);
        done.render(g, mx, my);
    }

    private boolean inside(Widget w, double mx, double my) {
        int x = HudRenderer.px(w), y = HudRenderer.py(w);
        return mx >= x && mx < x + w.w && my >= y && my < y + w.h;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean dbl) {
        double mx = event.x(), my = event.y();
        if (event.button() == 0) {
            if (reset.click(mx, my) || done.click(mx, my)) return true;
            float s = Config.I.scale;
            for (int i = Widgets.ALL.size() - 1; i >= 0; i--) {
                Widget w = Widgets.ALL.get(i);
                if (w.enabled() && inside(w, mx / s, my / s)) {
                    drag = w;
                    grabX = (int) (mx / s) - HudRenderer.px(w);
                    grabY = (int) (my / s) - HudRenderer.py(w);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, dbl);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (drag != null) {
            float s = Config.I.scale;
            int freeW = Math.max(1, HudRenderer.sw() - drag.w), freeH = Math.max(1, HudRenderer.sh() - drag.h);
            var c = drag.cfg();
            c.x = Math.max(0f, Math.min(1f, ((float) (event.x() / s) - grabX) / freeW));
            c.y = Math.max(0f, Math.min(1f, ((float) (event.y() / s) - grabY) / freeH));
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (drag != null) { drag = null; Config.save(); return true; }
        return super.mouseReleased(event);
    }

    @Override
    public void onClose() { Config.save(); minecraft.gui.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
