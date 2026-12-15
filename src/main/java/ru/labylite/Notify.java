package ru.labylite;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/** Короткие всплывающие уведомления вверху экрана ("Кулдаун закончился" и т.п.) */
public final class Notify {
    private static class Entry { String text; long until; }
    private static final List<Entry> LIST = new ArrayList<>();
    private static final long LIFE = 2500, FADE = 400;

    public static void push(String text) { push(text, LIFE); }

    public static void push(String text, long lifeMs) {
        if (!Config.I.notify) return;
        Entry e = new Entry();
        e.text = text;
        e.until = System.currentTimeMillis() + lifeMs;
        LIST.add(e);
        if (LIST.size() > 4) LIST.remove(0);
    }

    public static void draw(GuiGraphicsExtractor g) {
        long now = System.currentTimeMillis();
        LIST.removeIf(e -> e.until <= now);
        if (LIST.isEmpty()) return;
        int sw = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int y = 16;
        for (Entry e : LIST) {
            float k = Math.min(1f, (e.until - now) / (float) FADE);
            int a = Math.max(8, (int) (255 * k));
            int tw = Gfx.width(e.text);
            int x = (sw - tw) / 2;
            Gfx.fill(g, x - 5, y - 3, x + tw + 5, y + 11, (Math.max(8, (int) (170 * k)) << 24) | 0x1C1C1C);
            Gfx.outline(g, x - 5, y - 3, tw + 10, 14, (a << 24) | (Gfx.accent() & 0xFFFFFF));
            Gfx.text(g, e.text, x, y + 1, (a << 24) | 0xFFFFFF, true);
            y += 17;
        }
    }
}
