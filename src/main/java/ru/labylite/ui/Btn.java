package ru.labylite.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import ru.labylite.Gfx;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Кнопка: скруглённая, плавная подсветка, опциональная иконка-предмет, переключатель-«пилюля» */
public final class Btn {
    public int x, y, w, h;
    private final Supplier<String> label;
    private final Runnable action;
    private final BooleanSupplier state; // null = обычная кнопка, иначе переключатель
    private Item icon;
    private boolean iconOnly, danger;
    private float anim, sw = -1f;

    public Btn(Supplier<String> label, Runnable action) { this(label, null, action); }

    public Btn(Supplier<String> label, BooleanSupplier state, Runnable action) {
        this.label = label; this.state = state; this.action = action;
    }

    /** Иконка слева; iconOnly - только значок (название покажется подсказкой при наведении) */
    public Btn icon(Item it, boolean iconOnly) { this.icon = it; this.iconOnly = iconOnly; return this; }
    public Btn danger() { this.danger = true; return this; }

    public String text() { return label.get(); }

    public boolean hit(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    public void render(GuiGraphicsExtractor g, int mx, int my) {
        boolean hov = hit(mx, my);
        anim += ((hov ? 1f : 0f) - anim) * 0.3f;
        int base = danger ? 0xFF2A1A1E : 0xFF1F1F26, hi = danger ? 0xFF3A2128 : 0xFF2C2C37;
        int bg = (0xF0 << 24) | (Gfx.lerp(base, hi, anim) & 0xFFFFFF);
        Gfx.rrect(g, x, y, w, h, 3, bg);
        int border = Gfx.lerpA(0x22FFFFFF, Gfx.alpha(danger ? 0xFF6B6B : Gfx.accent(), 0xE0), anim);
        Gfx.rborder(g, x, y, w, h, 3, border);
        int ty = y + (h - 8) / 2;
        int tcol = danger ? 0xFFFFB0B0 : Gfx.TEXT;
        if (icon != null) {
            int ix = iconOnly ? x + (w - 16) / 2 : x + 5;
            ItemStack st = Gfx.icon(icon);
            if (st != null) Gfx.item(g, st, ix, y + (h - 16) / 2);
            else if (iconOnly) Gfx.centered(g, label.get().substring(0, 1), x + w / 2, ty, tcol, true); // запасной вариант: буква
        }
        if (iconOnly) return;
        int tx0 = icon != null ? x + 25 : x;
        if (state == null) {
            int cx = icon != null ? tx0 + (x + w - tx0) / 2 : x + w / 2;
            Gfx.centered(g, label.get(), cx, ty, tcol, true);
        } else {
            Gfx.text(g, label.get(), icon != null ? tx0 : x + 7, ty, tcol, true);
            boolean on = state.getAsBoolean();
            if (sw < 0) sw = on ? 1f : 0f;
            sw += ((on ? 1f : 0f) - sw) * 0.35f;
            Gfx.toggle(g, x + w - 7 - 22, y + (h - 10) / 2, sw);
        }
    }

    /** Подсказка для кнопок-иконок; вызывать после отрисовки всех кнопок */
    public void tip(GuiGraphicsExtractor g, int mx, int my) {
        if (iconOnly && hit(mx, my)) Gfx.tooltip(g, label.get(), mx + 8, my - 18);
    }

    public boolean click(double mx, double my) {
        if (hit(mx, my)) { action.run(); return true; }
        return false;
    }
}
