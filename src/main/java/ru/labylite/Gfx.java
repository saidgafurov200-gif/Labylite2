package ru.labylite;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * ВСЕ обращения к рисованию Minecraft собраны здесь.
 * Если в 26.2 что-то называется иначе - правится только этот файл.
 */
public final class Gfx {
    public static final int[] ACCENTS = {0xFF8B7BFF, 0xFF3CD07A, 0xFF3CA0FF, 0xFFFF5C8A, 0xFFFFA83C, 0xFF35D6D0, 0xFFFFFFFF};
    public static final String[] ACCENT_NAMES = {"фиолетовый", "зелёный", "синий", "розовый", "оранжевый", "бирюзовый", "белый"};

    // единая палитра интерфейса
    public static final int BG = 0xF2141418, BG_SIDE = 0xFF0F0F13, ROW = 0xFF1F1F26, ROW_HOV = 0xFF2A2A34,
            TEXT = 0xFFEDEDF2, MUTED = 0xFF8D8D9B, GOOD = 0xFF55E08A, BAD = 0xFFFF6B6B, WARN = 0xFFFFD25A;
    public static final int[] PLATES = {0x33, 0x66, 0x88, 0xAA, 0xDD};

    public static final String[] WCOLOR_NAMES = {"авто", "белый", "акцент", "жёлтый", "красный", "голубой", "розовый"};
    public static final int[] WCOLORS = {0, 0xFFFFFFFF, 0, 0xFFFFFF55, 0xFFFF5555, 0xFF55FFFF, 0xFFFF77CC};

    public static int widgetColor(int idx, int auto) {
        idx = Math.floorMod(idx, WCOLORS.length);
        if (idx == 0) return auto;
        if (idx == 2) return accent();
        return WCOLORS[idx];
    }

    public static int accent() { return ACCENTS[Math.floorMod(Config.I.accent, ACCENTS.length)]; }
    public static String accentName() { return ACCENT_NAMES[Math.floorMod(Config.I.accent, ACCENTS.length)]; }
    public static int plate() { return (PLATES[Math.floorMod(Config.I.plateIdx, PLATES.length)] << 24) | 0x17171C; }
    public static int platePercent() { return Math.round(PLATES[Math.floorMod(Config.I.plateIdx, PLATES.length)] * 100f / 255f); }

    private static Minecraft mc() { return Minecraft.getInstance(); }

    public static void fill(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int argb) {
        g.fill(x1, y1, x2, y2, argb);
    }

    public static void outline(GuiGraphicsExtractor g, int x, int y, int w, int h, int argb) {
        g.outline(x, y, w, h, argb);
    }

    /** Плашка HUD: мягко скруглённый прямоугольник без грубой рамки */
    public static void rounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int argb) {
        rrect(g, x, y, w, h, 2, argb);
        if (Config.I.plateAccent && w > 8 && h > 6) {
            int a = ((argb >>> 24) > 0x40 ? 0xCC : 0x88) << 24;
            g.fill(x, y + 2, x + 1, y + h - 2, a | (accent() & 0xFFFFFF));
        }
    }

    // ---------- скругления и эффекты ----------

    private static int inset(int d, int r) {
        if (d >= r) return 0;
        double dy = r - d - 0.5, dx = Math.sqrt(Math.max(0, r * (double) r - dy * dy));
        int v = (int) Math.ceil(r - dx - 0.2);
        return Math.max(d == 0 ? 1 : 0, v);
    }

    /** Заливка со скруглёнными углами (радиус до ~6 px) */
    public static void rrect(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int argb) {
        if (w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) { g.fill(x, y, x + w, y + h, argb); return; }
        for (int d = 0; d < r; d++) {
            int in = inset(d, r);
            g.fill(x + in, y + d, x + w - in, y + d + 1, argb);
            g.fill(x + in, y + h - 1 - d, x + w - in, y + h - d, argb);
        }
        if (h - 2 * r > 0) g.fill(x, y + r, x + w, y + h - r, argb);
    }

    /** Тонкая скруглённая рамка 1 px */
    public static void rborder(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int argb) {
        if (w <= 2 || h <= 2) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) { g.outline(x, y, w, h, argb); return; }
        int prev = inset(0, r);
        g.fill(x + prev, y, x + w - prev, y + 1, argb);
        g.fill(x + prev, y + h - 1, x + w - prev, y + h, argb);
        for (int d = 1; d < r; d++) {
            int in = inset(d, r), end = Math.max(prev, in + 1);
            g.fill(x + in, y + d, x + end, y + d + 1, argb);
            g.fill(x + w - end, y + d, x + w - in, y + d + 1, argb);
            g.fill(x + in, y + h - 1 - d, x + end, y + h - d, argb);
            g.fill(x + w - end, y + h - 1 - d, x + w - in, y + h - d, argb);
            prev = in;
        }
        if (h - 2 * r > 0) {
            g.fill(x, y + r, x + 1, y + h - r, argb);
            g.fill(x + w - 1, y + r, x + w, y + h - r, argb);
        }
    }

    /** Вертикальный градиент прямоугольником (полосами) */
    public static void gradV(GuiGraphicsExtractor g, int x, int y, int w, int h, int top, int bottom) {
        int step = Math.max(1, h / 40);
        for (int i = 0; i < h; i += step) {
            float t = h <= 1 ? 0 : (float) i / (h - 1);
            g.fill(x, y + i, x + w, y + Math.min(h, i + step), lerpA(top, bottom, t));
        }
    }

    /** Мягкая тень под окном */
    public static void shadow(GuiGraphicsExtractor g, int x, int y, int w, int h, int r) {
        for (int i = 6; i >= 1; i--) {
            rrect(g, x - i, y - i + 3, w + i * 2, h + i * 2, r + i, (0x0C) << 24);
        }
    }

    /** Окно: тень, фон, тонкая светлая рамка и акцентный блик сверху */
    public static void window(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        shadow(g, x, y, w, h, 6);
        rrect(g, x, y, w, h, 6, BG);
        rborder(g, x, y, w, h, 6, 0x26FFFFFF);
        g.fill(x + 8, y, x + w - 8, y + 1, (0x90 << 24) | (accent() & 0xFFFFFF));
    }

    /** Переключатель-«пилюля» с плавной анимацией (t: 0..1) */
    public static void toggle(GuiGraphicsExtractor g, int x, int y, float t) {
        rrect(g, x, y, 22, 10, 4, lerpA(0xFF3A3A46, (0xFF << 24) | (accent() & 0xFFFFFF), t));
        int kx = x + 2 + Math.round(t * 12);
        rrect(g, kx, y + 2, 6, 6, 2, lerpA(0xFFB8B8C4, 0xFFFFFFFF, t));
    }

    /** Подсказка рядом с курсором */
    public static void tooltip(GuiGraphicsExtractor g, String s, int x, int y) {
        int tw = width(s);
        shadow(g, x, y, tw + 10, 14, 3);
        rrect(g, x, y, tw + 10, 14, 3, 0xF0101014);
        rborder(g, x, y, tw + 10, 14, 3, 0x30FFFFFF);
        text(g, s, x + 5, y + 3, TEXT, true);
    }

    public static float ease(double k) {
        k = Math.max(0, Math.min(1, k));
        return (float) (1 - Math.pow(1 - k, 3));
    }

    /** Смешивание цветов вместе с альфой */
    public static int lerpA(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = a >>> 24, ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
        int ba = b >>> 24, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16)
                | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    public static int alpha(int rgb, int a) { return (a << 24) | (rgb & 0xFFFFFF); }

    private static final java.util.Map<net.minecraft.world.item.Item, ItemStack> ICONS = new java.util.HashMap<>();
    private static long nextTry;
    /**
     * Иконка-предмет для интерфейса. В главном меню данные предметов в 26.2 ещё могут быть не готовы
     * (ItemStack падает с "Components not bound yet"), поэтому при неудаче вернёт null и повторит позже.
     */
    public static ItemStack icon(net.minecraft.world.item.Item item) {
        ItemStack st = ICONS.get(item);
        if (st != null) return st;
        long now = System.currentTimeMillis();
        if (now < nextTry) return null;
        try {
            st = new ItemStack(item);
            ICONS.put(item, st);
            return st;
        } catch (Throwable t) {
            nextTry = now + 1000;
            return null;
        }
    }

    private static Minecraft mc() { return Minecraft.getInstance(); }

    public static void fill(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int argb) {
        g.fill(x1, y1, x2, y2, argb);
    }

    public static void outline(GuiGraphicsExtractor g, int x, int y, int w, int h, int argb) {
        g.outline(x, y, w, h, argb);
    }

    /** Плашка HUD: мягко скруглённый прямоугольник без грубой рамки */
    public static void rounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int argb) {
        rrect(g, x, y, w, h, 2, argb);
        if (Config.I.plateAccent && w > 8 && h > 6) {
            int a = ((argb >>> 24) > 0x40 ? 0xCC : 0x88) << 24;
            g.fill(x, y + 2, x + 1, y + h - 2, a | (accent() & 0xFFFFFF));
        }
    }

    // ---------- скругления и эффекты ----------

    private static int inset(int d, int r) {
        if (d >= r) return 0;
        double dy = r - d - 0.5, dx = Math.sqrt(Math.max(0, r * (double) r - dy * dy));
        int v = (int) Math.ceil(r - dx - 0.2);
        return Math.max(d == 0 ? 1 : 0, v);
    }

    /** Заливка со скруглёнными углами (радиус до ~6 px) */
    public static void rrect(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int argb) {
        if (w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) { g.fill(x, y, x + w, y + h, argb); return; }
        for (int d = 0; d < r; d++) {
            int in = inset(d, r);
            g.fill(x + in, y + d, x + w - in, y + d + 1, argb);
            g.fill(x + in, y + h - 1 - d, x + w - in, y + h - d, argb);
        }
        if (h - 2 * r > 0) g.fill(x, y + r, x + w, y + h - r, argb);
    }

    /** Тонкая скруглённая рамка 1 px */
    public static void rborder(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int argb) {
        if (w <= 2 || h <= 2) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) { g.outline(x, y, w, h, argb); return; }
        int prev = inset(0, r);
        g.fill(x + prev, y, x + w - prev, y + 1, argb);
        g.fill(x + prev, y + h - 1, x + w - prev, y + h, argb);
        for (int d = 1; d < r; d++) {
            int in = inset(d, r), end = Math.max(prev, in + 1);
            g.fill(x + in, y + d, x + end, y + d + 1, argb);
            g.fill(x + w - end, y + d, x + w - in, y + d + 1, argb);
            g.fill(x + in, y + h - 1 - d, x + end, y + h - d, argb);
            g.fill(x + w - end, y + h - 1 - d, x + w - in, y + h - d, argb);
            prev = in;
        }
        if (h - 2 * r > 0) {
            g.fill(x, y + r, x + 1, y + h - r, argb);
            g.fill(x + w - 1, y + r, x + w, y + h - r, argb);
        }
    }

    /** Вертикальный градиент прямоугольником (полосами) */
    public static void gradV(GuiGraphicsExtractor g, int x, int y, int w, int h, int top, int bottom) {
        int step = Math.max(1, h / 40);
        for (int i = 0; i < h; i += step) {
            float t = h <= 1 ? 0 : (float) i / (h - 1);
            g.fill(x, y + i, x + w, y + Math.min(h, i + step), lerpA(top, bottom, t));
        }
    }

    /** Мягкая тень под окном */
    public static void shadow(GuiGraphicsExtractor g, int x, int y, int w, int h, int r) {
        for (int i = 6; i >= 1; i--) {
            rrect(g, x - i, y - i + 3, w + i * 2, h + i * 2, r + i, (0x0C) << 24);
        }
    }

    /** Окно: тень, фон, тонкая светлая рамка и акцентный блик сверху */
    public static void window(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        shadow(g, x, y, w, h, 6);
        rrect(g, x, y, w, h, 6, BG);
        rborder(g, x, y, w, h, 6, 0x26FFFFFF);
        g.fill(x + 8, y, x + w - 8, y + 1, (0x90 << 24) | (accent() & 0xFFFFFF));
    }

    /** Переключатель-«пилюля» с плавной анимацией (t: 0..1) */
    public static void toggle(GuiGraphicsExtractor g, int x, int y, float t) {
        rrect(g, x, y, 22, 10, 4, lerpA(0xFF3A3A46, (0xFF << 24) | (accent() & 0xFFFFFF), t));
        int kx = x + 2 + Math.round(t * 12);
        rrect(g, kx, y + 2, 6, 6, 2, lerpA(0xFFB8B8C4, 0xFFFFFFFF, t));
    }

    /** Подсказка рядом с курсором */
    public static void tooltip(GuiGraphicsExtractor g, String s, int x, int y) {
        int tw = width(s);
        shadow(g, x, y, tw + 10, 14, 3);
        rrect(g, x, y, tw + 10, 14, 3, 0xF0101014);
        rborder(g, x, y, tw + 10, 14, 3, 0x30FFFFFF);
        text(g, s, x + 5, y + 3, TEXT, true);
    }

    public static float ease(double k) {
        k = Math.max(0, Math.min(1, k));
        return (float) (1 - Math.pow(1 - k, 3));
    }

    /** Смешивание цветов вместе с альфой */
    public static int lerpA(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aa = a >>> 24, ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
        int ba = b >>> 24, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16)
                | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }

    public static int alpha(int rgb, int a) { return (a << 24) | (rgb & 0xFFFFFF); }

    private static final java.util.Map<net.minecraft.world.item.Item, ItemStack> ICONS = new java.util.HashMap<>();
    /** Кэшированная иконка-предмет для интерфейса */
    public static ItemStack icon(net.minecraft.world.item.Item item) {
        return ICONS.computeIfAbsent(item, ItemStack::new);
    }

    public static int width(String s) { return mc().font.width(s); }

    public static void text(GuiGraphicsExtractor g, String s, int x, int y, int argb, boolean shadow) {
        g.text(mc().font, s, x, y, argb, shadow);
    }

    public static void centered(GuiGraphicsExtractor g, String s, int cx, int y, int argb, boolean shadow) {
        text(g, s, cx - width(s) / 2, y, argb, shadow);
    }

    public static void item(GuiGraphicsExtractor g, ItemStack st, int x, int y) {
        if (st == null) return;
        g.item(st, x, y);
        g.itemDecorations(mc().font, st, x, y);
    }

    public static void push(GuiGraphicsExtractor g, float tx, float ty, float s) {
        var p = g.pose();
        p.pushMatrix();
        p.translate(tx, ty);
        p.scale(s, s);
    }

    public static void pop(GuiGraphicsExtractor g) { g.pose().popMatrix(); }

    public static void scissorOn(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2) { g.enableScissor(x1, y1, x2, y2); }
    public static void scissorOff(GuiGraphicsExtractor g) { g.disableScissor(); }

    /** Рисует текстуру на весь экран с обрезкой по краям (cover), параллаксом и зумом */
    public static void blitCover(GuiGraphicsExtractor g, Identifier tex, int texW, int texH, int sw, int sh, float pan, float zoom) {
        float screenR = (float) sw / sh, texR = (float) texW / texH;
        float rw, rh;
        if (texR > screenR) { rh = texH; rw = texH * screenR; } else { rw = texW; rh = texW / screenR; }
        rw /= zoom; rh /= zoom;
        float u = (texW - rw) * pan, v = (texH - rh) * 0.5f;
        g.blit(RenderPipelines.GUI_TEXTURED, tex, 0, 0, u, v, sw, sh, (int) rw, (int) rh, texW, texH);
    }

    /** Затемнение по краям экрана (виньетка) */
    public static void vignette(GuiGraphicsExtractor g, int sw, int sh) { vignette(g, sw, sh, 0x000000, 110); }

    public static void vignette(GuiGraphicsExtractor g, int sw, int sh, int rgb, int maxAlpha) {
        int steps = 14;
        for (int i = 0; i < steps; i++) {
            int a = (int) (maxAlpha * Math.pow((steps - i) / (double) steps, 2));
            int c = (a << 24) | (rgb & 0xFFFFFF);
            int bx = sw * i / (steps * 4), by = sh * i / (steps * 4);
            int bw = Math.max(1, sw / (steps * 4)), bh = Math.max(1, sh / (steps * 4));
            fill(g, 0, by, sw, by + bh, c);
            fill(g, 0, sh - by - bh, sw, sh - by, c);
            fill(g, bx, 0, bx + bw, sh, c);
            fill(g, sw - bx - bw, 0, sw - bx, sh, c);
        }
    }

    /** Размеры текстуры из ресурспака, 0 если нет */
    public static int[] textureSize(Identifier id) {
        try {
            var res = mc().getResourceManager().getResource(id);
            if (res.isPresent()) {
                try (var in = res.get().open(); NativeImage img = NativeImage.read(in)) {
                    return new int[]{img.getWidth(), img.getHeight()};
                }
            }
        } catch (Exception ignored) { }
        return new int[]{0, 0};
    }

    public static int rainbow(float offset) {
        float h = ((System.currentTimeMillis() % 6000L) / 6000f + offset) % 1f;
        if (h < 0) h += 1f;
        return java.awt.Color.HSBtoRGB(h, 0.55f, 1f) | 0xFF000000;
    }

    public static int lerp(int a, int b, float t) {
        int ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
        int br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
        return 0xFF000000 | ((int) (ar + (br - ar) * t) << 16) | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }
}
