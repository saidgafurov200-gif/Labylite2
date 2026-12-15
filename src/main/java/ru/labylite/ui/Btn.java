package ru.labylite.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import ru.labylite.Gfx;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Кнопка в стиле LabyMod с плавной анимацией наведения */
public final class Btn {
    public int x, y, w, h;
    private final Supplier<String> label;
    private final Runnable action;
    private final BooleanSupplier state; // null = обычная кнопка, иначе переключатель
    private float anim;

    public Btn(Supplier<String> label, Runnable action) { this(label, null, action); }

    public Btn(Supplier<String> label, BooleanSupplier state, Runnable action) {
        this.label = label; this.state = state; this.action = action;
    }

    public String text() { return label.get(); }

    public boolean hit(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    public void render(GuiGraphicsExtractor g, int mx, int my) {
        boolean hov = hit(mx, my);
        anim += ((hov ? 1f : 0f) - anim) * 0.3f;
        int bg = (0xF0 << 24) | (Gfx.lerp(0xFF1C1C1C, 0xFF2A2A2A, anim) & 0xFFFFFF);
        Gfx.fill(g, x, y, x + w, y + h, bg);
        Gfx.outline(g, x, y, w, h, 0xFF050505);
        if (anim > 0.05f) {
            int oc = ((int) (255 * anim) << 24) | (Gfx.accent() & 0xFFFFFF);
            Gfx.outline(g, x, y, w, h, oc);
        }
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
