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
    public static final int[] ACCENTS = {0xFFFFFFFF, 0xFF3CD07A, 0xFF3CA0FF, 0xFFB06CFF, 0xFFFF5555, 0xFFFFA83C};
    public static final String[] ACCENT_NAMES = {"белый", "зелёный", "синий", "фиолетовый", "красный", "оранжевый"};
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
    public static int plate() { return (PLATES[Math.floorMod(Config.I.plateIdx, PLATES.length)] << 24) | 0x1C1C1C; }
    public static int platePercent() { return Math.round(PLATES[Math.floorMod(Config.I.plateIdx, PLATES.length)] * 100f / 255f); }

    private static Minecraft mc() { return Minecraft.getInstance(); }

    public static void fill(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int argb) {
        g.fill(x1, y1, x2, y2, argb);
    }

    public static void outline(GuiGraphicsExtractor g, int x, int y, int w, int h, int argb) {
        g.outline(x, y, w, h, argb);
    }

    /** Плашка в стиле рп: прямоугольник с тонкой тёмной рамкой */
    public static void rounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int argb) {
        g.fill(x, y, x + w, y + h, argb);
        g.outline(x, y, w, h, 0x99000000);
    }

    public static int width(String s) { return mc().font.width(s); }

    public static void text(GuiGraphicsExtractor g, String s, int x, int y, int argb, boolean shadow) {
        g.text(mc().font, s, x, y, argb, shadow);
    }

    public static void centered(GuiGraphicsExtractor g, String s, int cx, int y, int argb, boolean shadow) {
        text(g, s, cx - width(s) / 2, y, argb, shadow);
    }

    public static void item(GuiGraphicsExtractor g, ItemStack st, int x, int y) {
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
