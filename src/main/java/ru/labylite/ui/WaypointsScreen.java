package ru.labylite.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import ru.labylite.Compat;
import ru.labylite.Config;
import ru.labylite.Gfx;
import ru.labylite.Notify;
import ru.labylite.Waypoints;

import java.util.ArrayList;
import java.util.List;

/** Все метки в одном окне (клавиша J): дистанция, таймер ивента, кнопки «В чат» и удаление */
public class WaypointsScreen extends Screen {
    private static final int ROW = 28;
    private final Screen parent;
    private Btn add, close;
    private float scroll, target;
    private final long opened = System.currentTimeMillis();

    public WaypointsScreen(Screen parent) {
        super(Component.literal("Метки"));
        this.parent = parent;
    }

    private int pw() { return Math.min(width - 16, 380); }
    private int ph() { return Math.min(height - 16, 250); }
    private int px() { return (width - pw()) / 2; }
    private int py() { return (height - ph()) / 2; }
    private int top() { return py() + 34; }
    private int bottom() { return py() + ph() - 30; }

    @Override
    protected void init() {
        add = new Btn(() -> "+ Добавить метку", () -> minecraft.gui.setScreen(new PromptScreen(this, "Новая метка",
                "200 20 200 Название [20:30 - время ивента]", "", s -> {
                    if (Waypoints.add(s) == null) Notify.push("Не понял координаты");
                })));
        close = new Btn(() -> "Закрыть", this::onClose);
        layoutBtns();
    }

    private void layoutBtns() {
        add.w = 130; add.h = 18; add.x = px() + 10; add.y = py() + ph() - 25;
        close.w = 80; close.h = 18; close.x = px() + pw() - 90; close.y = py() + ph() - 25;
    }

    private List<Waypoints.WP> list() { return new ArrayList<>(Config.I.waypoints); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        float e = Gfx.ease((System.currentTimeMillis() - opened) / 200.0);
        Gfx.fill(g, 0, 0, width, height, (int) (0xA8 * e) << 24);
        layoutBtns();
        Gfx.window(g, px(), py(), pw(), ph());
        Gfx.text(g, "Метки", px() + 12, py() + 11, Gfx.accent(), true);
        Gfx.text(g, "J - открыть   |   в чат: 200 20 200 Арена 20:30", px() + 56, py() + 11, Gfx.MUTED, false);
        Gfx.fill(g, px() + 10, py() + 26, px() + pw() - 10, py() + 27, 0x22FFFFFF);

        List<Waypoints.WP> l = list();
        int viewH = bottom() - top();
        float max = Math.max(0, l.size() * ROW - viewH);
        target = Math.max(0, Math.min(max, target));
        scroll += (target - scroll) * 0.35f;
        Gfx.scissorOn(g, px() + 6, top(), px() + pw() - 6, bottom());
        if (l.isEmpty()) {
            Gfx.centered(g, "Меток пока нет", px() + pw() / 2, top() + 30, Gfx.MUTED, true);
            Gfx.centered(g, "Напиши в чат координаты: 200 20 200 Арена 20:30", px() + pw() / 2, top() + 44, 0xFF6C6C7A, false);
        }
        for (int i = 0; i < l.size(); i++) {
            Waypoints.WP w = l.get(i);
            int ry = top() + i * ROW - (int) scroll, x = px() + 10, rw = pw() - 20;
            if (ry + ROW < top() || ry > bottom()) continue;
            boolean hov = mx >= x && mx < x + rw && my >= ry && my < ry + ROW - 3 && my >= top() && my < bottom();
            Gfx.rrect(g, x, ry, rw, ROW - 3, 4, hov ? Gfx.ROW_HOV : Gfx.ROW);
            Gfx.rrect(g, x + 5, ry + 5, 4, ROW - 13, 2, Waypoints.COLORS[i % Waypoints.COLORS.length]);
            Gfx.text(g, w.name, x + 15, ry + 5, Gfx.TEXT, true);
            double d = Waypoints.distance(w);
            String sub = Waypoints.fmt(w) + "  |  " + (d < 0 ? "другое измерение" : (int) d + " м");
            String cd = Waypoints.countdown(w);
            Gfx.text(g, sub, x + 15, ry + 15, Gfx.MUTED, false);
            if (!cd.isEmpty()) {
                String t = "ивент: " + cd;
                Gfx.text(g, t, x + rw - 100 - Gfx.width(t), ry + 9, cd.equals("идёт!") ? Gfx.GOOD : Gfx.WARN, true);
            }
            boolean hs = mx >= x + rw - 92 && mx < x + rw - 34 && hov;
            boolean hd = mx >= x + rw - 28 && mx < x + rw - 4 && hov;
            Gfx.rrect(g, x + rw - 92, ry + 4, 58, ROW - 11, 3, hs ? Gfx.alpha(Gfx.accent(), 0x70) : 0xFF2C2C37);
            Gfx.centered(g, "В чат", x + rw - 63, ry + 9, Gfx.TEXT, false);
            Gfx.rrect(g, x + rw - 28, ry + 4, 24, ROW - 11, 3, hd ? 0xFF7A2A32 : 0xFF2C2C37);
            Gfx.centered(g, "x", x + rw - 16, ry + 9, hd ? 0xFFFFFFFF : 0xFFFF8888, false);
        }
        Gfx.scissorOff(g);
        add.render(g, mx, my);
        close.render(g, mx, my);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        target -= (float) (sy * 28);
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean dbl) {
        double mx = event.x(), my = event.y();
        if (event.button() == 0) {
            if (add.click(mx, my) || close.click(mx, my)) return true;
            List<Waypoints.WP> l = list();
            for (int i = 0; i < l.size(); i++) {
                int ry = top() + i * ROW - (int) scroll, x = px() + 10, rw = pw() - 20;
                if (my < top() || my >= bottom() || my < ry || my >= ry + ROW - 3) continue;
                if (mx >= x + rw - 28 && mx < x + rw - 4) { Waypoints.remove(l.get(i)); return true; }
                if (mx >= x + rw - 92 && mx < x + rw - 34) {
                    Waypoints.WP w = l.get(i);
                    String t = w.name + ": " + Waypoints.fmt(w);
                    Compat.sendChat(t);
                    Notify.push("Отправлено в чат");
                    return true;
                }
            }
        }
        return super.mouseClicked(event, dbl);
    }

    @Override
    public void onClose() { Config.save(); minecraft.gui.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
