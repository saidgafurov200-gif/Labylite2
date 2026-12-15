package ru.labylite.widgets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import ru.labylite.Config;
import ru.labylite.Gfx;

/** Инвентарь на экране: 3 ряда рюкзака и отдельно хотбар. Пустые клетки еле видны, занятые подсвечены. */
public class InventoryWidget extends Widget {
    public InventoryWidget() { super("inventory", "Инвентарь на экране", false, 0.5f, 0.78f); }

    @Override
    public void render(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Config c = Config.I;
        int s = c.compact ? 17 : 18; // размер клетки
        int pad = 2, gap = 3;        // отступ и зазор между рюкзаком и хотбаром
        w = 9 * s + pad * 2;
        h = 4 * s + pad * 2 + gap;
        if (c.panel) Gfx.rounded(g, x, y, w, h, Gfx.plate());
        var inv = mc.player.getInventory();
        for (int r = 0; r < 4; r++) {
            for (int col = 0; col < 9; col++) {
                int sx = x + pad + col * s, sy = y + pad + r * s + (r == 3 ? gap : 0);
                int idx = r == 3 ? col : 9 + r * 9 + col; // нижний ряд - хотбар
                ItemStack st = inv.getItem(idx);
                Gfx.fill(g, sx, sy, sx + s - 1, sy + s - 1, st.isEmpty() ? 0x14FFFFFF : 0x33FFFFFF);
                if (!st.isEmpty()) Gfx.item(g, st, sx + (s - 17) / 2 + 1, sy + (s - 17) / 2 + 1);
            }
        }
    }
}
