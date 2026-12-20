package ru.labylite;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/** Короткие всплывающие уведомления вверху экрана: плавно выезжают сверху и гаснут */
public final class Notify {
    private static class Entry { String text; long start, until; }
    private static final List<Entry> LIST = new ArrayList<>();
    private static final long LIFE = 2800, FADE = 450, SLIDE = 260;

    public static void push(String text) {
        if (!Config.I.notify) return;
        Entry e = new Entry();
        e.text = text;
        e.start = System.currentTimeMillis();
        e.until = e.start + LIFE;
        LIST.add(e);
        if (LIST.size() > 4) LIST.remove(0);
    }

    /** уведомление со звуком */
    public static void alert(String text) {
        push(text);
        Compat.beep("NOTE_BLOCK_PLING", 1.3f);
    }

    public static void draw(GuiGraphicsExtractor g) {
        long now = System.currentTimeMillis();
        LIST.removeIf(e -> e.until <= now);
        if (LIST.isEmpty()) return;
        int sw = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int y = 14;
        for (Entry e : LIST) {
            float out = Math.min(1f, (e.until - now) / (float) FADE);
            float in = Gfx.ease((now - e.start) / (double) SLIDE);
            float k = Math.min(out, in);
            int a = Math.max(8, (int) (255 * k));
            int tw = Gfx.width(e.text);
            int w = tw + 18, x = (sw - w) / 2, yy = y - (int) ((1 - in) * 12);
            Gfx.rrect(g, x, yy, w, 16, 4, (Math.max(8, (int) (0xE0 * k)) << 24) | 0x131318);
            Gfx.rborder(g, x, yy, w, 16, 4, Gfx.alpha(Gfx.accent(), (int) (0x66 * k)));
            Gfx.rrect(g, x + 4, yy + 4, 2, 8, 1, Gfx.alpha(Gfx.accent(), a));
            Gfx.text(g, e.text, x + 11, yy + 4, (a << 24) | 0xFFFFFF, true);
            y += 19;
        }
    }
}
