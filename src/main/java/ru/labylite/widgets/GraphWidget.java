package ru.labylite.widgets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import ru.labylite.Config;
import ru.labylite.Gfx;

/** График FPS или пинга за последние ~15 секунд */
public class GraphWidget extends Widget {
    private static final int N = 60, BAR_W = 2, GH = 30;
    private final boolean pingMode;
    private final int[] hist = new int[N];
    private int filled;
    private long last;

    public GraphWidget(String id, String title, boolean pingMode, float dx, float dy) {
        super(id, title, false, dx, dy);
        this.pingMode = pingMode;
    }

    @Override
    public void render(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        Config c = Config.I;
        long now = System.currentTimeMillis();
        if (now - last >= 250) {
            last = now;
            int v = pingMode ? Math.max(0, Widgets.ping()) : mc.getFps();
            System.arraycopy(hist, 1, hist, 0, N - 1);
            hist[N - 1] = v;
            filled = Math.min(N, filled + 1);
        }
        int cur = hist[N - 1];
        w = N * BAR_W + 8;
        h = GH + 16;
        if (c.panel) Gfx.rounded(g, x, y, w, h, Gfx.plate());
        int max = pingMode ? 100 : 60;
        for (int v : hist) max = Math.max(max, v);
        String head = (pingMode ? "Ping " : "FPS ") + cur;
        Gfx.text(g, head, x + 4, y + 3, Gfx.widgetColor(cfg().color, 0xFFFFFFFF), c.shadow);
        for (int i = N - filled; i < N; i++) {
            int v = hist[i];
            int bh = Math.max(1, Math.round(v * (float) GH / max));
            int col;
            if (pingMode) col = v < 80 ? 0xFF55FF55 : v < 150 ? 0xFFFFFF55 : 0xFFFF5555;
            else col = v >= 60 ? 0xFF55FF55 : v >= 30 ? 0xFFFFFF55 : 0xFFFF5555;
            int bx = x + 4 + i * BAR_W;
            Gfx.fill(g, bx, y + h - 4 - bh, bx + BAR_W, y + h - 4, col);
        }
    }
}
