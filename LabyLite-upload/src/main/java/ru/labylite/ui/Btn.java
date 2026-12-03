package ru.labylite.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import ru.labylite.Gfx;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Минимальная кнопка в стиле LabyMod (без vanilla-виджетов, чтобы меньше зависеть от API) */
public final class Btn {
    public int x, y, w, h;
    private final Supplier<String> label;
    private final Runnable action;
    private final BooleanSupplier state; // null = обычная кнопка, иначе переключатель

    public Btn(Supplier<String> label, Runnable action) { this(label, null, action); }

    public Btn(Supplier<String> label, BooleanSupplier state, Runnable action) {
        this.label = label; this.state = state; this.action = action;
    }

    public boolean hit(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    public void render(GuiGraphicsExtractor g, int mx, int my) {
        boolean hov = hit(mx, my);
        Gfx.rounded(g, x, y, w, h, hov ? 0xDD2E3A34 : 0xCC181A1F);
        if (hov) Gfx.outline(g, x, y, w, h, Gfx.ACCENT);
        int ty = y + (h - 8) / 2;
        if (state == null) {
            Gfx.centered(g, label.get(), x + w / 2, ty, 0xFFFFFFFF, true);
        } else {
            Gfx.text(g, label.get(), x + 6, ty, 0xFFFFFFFF, true);
            boolean on = state.getAsBoolean();
            String s = on ? "ВКЛ" : "ВЫКЛ";
            Gfx.text(g, s, x + w - 6 - Gfx.width(s), ty, on ? 0xFF55FF55 : 0xFFFF5555, true);
        }
    }

    public boolean click(double mx, double my) {
        if (hit(mx, my)) { action.run(); return true; }
        return false;
    }
}
