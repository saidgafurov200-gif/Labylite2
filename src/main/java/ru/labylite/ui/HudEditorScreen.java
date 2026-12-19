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

import java.util.ArrayList;
import java.util.List;

/** Перетаскивание виджетов мышкой с привязкой к краям, центру и другим виджетам. ПКМ - настройки виджета. */
public class HudEditorScreen extends Screen {
    private static final int SNAP = 5;
    private final Screen parent;
    private Widget drag;
    private int grabX, grabY;
    private int guideX = -1, guideY = -1; // линии привязки (в координатах HUD)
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
        int sw = HudRenderer.sw(), sh = HudRenderer.sh();
        // линии привязки
        if (drag != null) {
            int ac = (0xAA << 24) | (Gfx.accent() & 0xFFFFFF);
            if (guideX >= 0) Gfx.fill(g, guideX, 0, guideX + 1, sh, ac);
            if (guideY >= 0) Gfx.fill(g, 0, guideY, sw, guideY + 1, ac);
        }
        for (Widget w : Widgets.ALL) {
            if (!w.enabled() || w.w == 0) continue;
            boolean hov = w == drag || (drag == null && inside(w, mx / s, my / s));
            Gfx.outline(g, HudRenderer.px(w) - 1, HudRenderer.py(w) - 1, w.scaledW() + 2, w.scaledH() + 2,
                    hov ? Gfx.accent() : 0x66FFFFFF);
        }
        Gfx.pop(g);
        Gfx.centered(g, "Тяни виджеты мышкой | ПКМ по виджету - его настройки", width / 2, 8, 0xFFFFFFFF, true);
        reset.w = 110; reset.h = 20; reset.x = width / 2 - 114; reset.y = height / 2;
        done.w = 110; done.h = 20; done.x = width / 2 + 4; done.y = height / 2;
        reset.render(g, mx, my);
        done.render(g, mx, my);
    }

    private boolean inside(Widget w, double mx, double my) {
        int x = HudRenderer.px(w), y = HudRenderer.py(w);
        return mx >= x && mx < x + w.scaledW() && my >= y && my < y + w.scaledH();
    }

    private Widget widgetAt(double mx, double my) {
        float s = Config.I.scale;
        for (int i = Widgets.ALL.size() - 1; i >= 0; i--) {
            Widget w = Widgets.ALL.get(i);
            if (w.enabled() && w.w > 0 && inside(w, mx / s, my / s)) return w;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean dbl) {
        double mx = event.x(), my = event.y();
        if (event.button() == 0) {
            if (reset.click(mx, my) || done.click(mx, my)) return true;
            Widget w = widgetAt(mx, my);
            if (w != null) {
                float s = Config.I.scale;
                drag = w;
                grabX = (int) (mx / s) - HudRenderer.px(w);
                grabY = (int) (my / s) - HudRenderer.py(w);
                return true;
            }
        } else if (event.button() == 1) {
            Widget w = widgetAt(mx, my);
            if (w != null) { minecraft.gui.setScreen(new WidgetSettingsScreen(this, w)); return true; }
        }
        return super.mouseClicked(event, dbl);
    }

    /** Ищет ближайшую линию привязки; возвращает {новая позиция, линия или -1} */
    private int[] snap(int pos, int size, int total, boolean horizontal) {
        List<int[]> targets = new ArrayList<>(); // {позиция левого края, линия}
        targets.add(new int[]{0, 0});
        targets.add(new int[]{(total - size) / 2, total / 2});
        targets.add(new int[]{total - size, total - 1});
        for (Widget o : Widgets.ALL) {
            if (o == drag || !o.enabled() || o.w == 0) continue;
            int op = horizontal ? HudRenderer.px(o) : HudRenderer.py(o);
            int os = horizontal ? o.scaledW() : o.scaledH();
            targets.add(new int[]{op, op});                    // левый край к левому
            targets.add(new int[]{op + os - size, op + os});   // правый край к правому
        }
        int best = pos, line = -1, bestD = SNAP + 1;
        for (int[] t : targets) {
            int d = Math.abs(t[0] - pos);
            if (d < bestD) { bestD = d; best = t[0]; line = t[1]; }
        }
        return new int[]{best, line};
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (drag != null) {
            float s = Config.I.scale;
            int sw = HudRenderer.sw(), sh = HudRenderer.sh();
            int ww = drag.scaledW(), hh = drag.scaledH();
            int nx = (int) (event.x() / s) - grabX, ny = (int) (event.y() / s) - grabY;
            int[] sx = snap(nx, ww, sw, true), sy = snap(ny, hh, sh, false);
            guideX = sx[1]; guideY = sy[1];
            int freeW = Math.max(1, sw - ww), freeH = Math.max(1, sh - hh);
            var c = drag.cfg();
            c.x = Math.max(0f, Math.min(1f, (float) sx[0] / freeW));
            c.y = Math.max(0f, Math.min(1f, (float) sy[0] / freeH));
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (drag != null) { drag = null; guideX = -1; guideY = -1; Config.save(); return true; }
        return super.mouseReleased(event);
    }

    @Override
    public void onClose() { Config.save(); minecraft.gui.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
