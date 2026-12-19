package ru.labylite.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.entity.player.Player;
import ru.labylite.Gfx;
import ru.labylite.PlayerPreview;

/**
 * Обычный инвентарь + слева панель с твоей моделью: тяни ЛКМ - крутишь вокруг себя,
 * колесо - зум, двойной клик - вернуть лицом. Если не трогать, модель медленно вращается сама.
 */
public class LabyInventoryScreen extends InventoryScreen {
    private static float spin = 20f, zoom = 1f;
    private boolean dragging;
    private long idleSince = System.currentTimeMillis(), lastFrame = System.currentTimeMillis(), lastClick;
    private int bx, by, bw = 100, bh = 144;
    private boolean show;

    public LabyInventoryScreen(Player player) { super(player); }

    private void layout() {
        int left = (width - 176) / 2;
        bx = left - bw - 6;
        by = (height - 166) / 2 + 11;
        show = bx >= 4;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        super.extractRenderState(g, mx, my, pt);
        layout();
        if (!show || minecraft == null || minecraft.player == null) return;
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        if (!dragging && now - idleSince > 3500) spin = (spin + dt * 18f) % 360f; // медленно крутится сам

        boolean hov = mx >= bx && mx < bx + bw && my >= by && my < by + bh;
        Gfx.shadow(g, bx, by, bw, bh, 5);
        Gfx.rrect(g, bx, by, bw, bh, 5, 0xE0141418);
        Gfx.rborder(g, bx, by, bw, bh, 5, hov || dragging ? Gfx.alpha(Gfx.accent(), 0xAA) : 0x30FFFFFF);
        Gfx.rrect(g, bx + 6, by + bh - 22, bw - 12, 3, 1, 0x30000000); // «пол» под моделью
        PlayerPreview.render(g, bx + 4, by + 8, bx + bw - 4, by + bh - 24, 56f * zoom, spin, mx, my, 0.8f, minecraft.player);
        Gfx.centered(g, "Ты", bx + bw / 2, by + 4, Gfx.MUTED, false);
        Gfx.centered(g, "тяни - крутить", bx + bw / 2, by + bh - 14, Gfx.MUTED, false);
    }

    private boolean inBox(double x, double y) { return show && x >= bx && x < bx + bw && y >= by && y < by + bh; }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean dbl) {
        if (event.button() == 0 && inBox(event.x(), event.y())) {
            long now = System.currentTimeMillis();
            if (now - lastClick < 300) { spin = 0f; zoom = 1f; }
            lastClick = now;
            dragging = true;
            idleSince = now;
            return true;
        }
        return super.mouseClicked(event, dbl);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging) {
            spin = (spin + (float) dx * 1.1f) % 360f;
            idleSince = System.currentTimeMillis();
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging) { dragging = false; idleSince = System.currentTimeMillis(); return true; }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (inBox(mx, my)) {
            zoom = Math.max(0.6f, Math.min(1.8f, zoom + (float) sy * 0.1f));
            idleSince = System.currentTimeMillis();
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }
}
