package ru.labylite.widgets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import ru.labylite.Config;
import ru.labylite.Gfx;
import ru.labylite.Stats;

/** WASD + пробел + ЛКМ/ПКМ с CPS. Клавиши плавно «зажигаются» при нажатии. */
public class KeystrokesWidget extends Widget {
    private static final int GAP = 2;
    private final float[] anim = new float[7];

    public KeystrokesWidget() { super("keystrokes", "Клавиши (Keystrokes)", true, 0.01f, 0.62f); }

    private void key(GuiGraphicsExtractor g, int idx, int x, int y, int bw, int bh, String label, boolean down) {
        Config c = Config.I;
        anim[idx] += ((down ? 1f : 0f) - anim[idx]) * 0.4f;
        float t = anim[idx];
        int bg = Gfx.lerpA(Gfx.plate(), Gfx.alpha(0xFFFFFF, 0xC8), t);
        Gfx.rrect(g, x, y, bw, bh, 3, bg);
        if (t < 0.5f) Gfx.rborder(g, x, y, bw, bh, 3, 0x18FFFFFF);
        int col = Gfx.lerp(c.rainbow ? Gfx.rainbow(x * 0.004f) : 0xFFFFFFFF, 0xFF111111, t);
        Gfx.centered(g, label, x + bw / 2, y + (bh - 8) / 2, col, t < 0.5f && c.shadow);
    }

    @Override
    public void render(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        var o = mc.options;
        final boolean cp = Config.I.compact;
        final int K = cp ? 16 : 20;
        w = K * 3 + GAP * 2;
        h = K * 4 + GAP * 3;
        key(g, 0, x + K + GAP, y, K, K, "W", o.keyUp.isDown());
        key(g, 1, x, y + K + GAP, K, K, "A", o.keyLeft.isDown());
        key(g, 2, x + K + GAP, y + K + GAP, K, K, "S", o.keyDown.isDown());
        key(g, 3, x + (K + GAP) * 2, y + K + GAP, K, K, "D", o.keyRight.isDown());
        int half = (w - GAP) / 2;
        key(g, 4, x, y + (K + GAP) * 2, half, K, (cp ? "L " : "ЛКМ ") + Stats.cpsL(), Stats.leftDown());
        key(g, 5, x + half + GAP, y + (K + GAP) * 2, w - half - GAP, K, (cp ? "R " : "ПКМ ") + Stats.cpsR(), Stats.rightDown());
        key(g, 6, x, y + (K + GAP) * 3, w, K, "-----", o.keyJump.isDown());
    }
}
