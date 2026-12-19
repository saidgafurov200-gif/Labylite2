package ru.labylite.widgets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import ru.labylite.Compat;
import ru.labylite.Config;
import ru.labylite.Gfx;

/** Инвентарь на экране: рюкзак + отдельно хотбар. Пустые клетки едва видны, выбранный слот подсвечен акцентом. */
public class InventoryWidget extends Widget {
    public InventoryWidget() { super("inventory", "Инвентарь на экране", false, 0.5f, 0.78f); }

    @Override
    public void render(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Config c = Config.I;
        int s = c.compact ? 17 : 18; // размер клетки
        int pad = 3, gap = 4;
        w = 9 * s + pad * 2 - 1;
        h = 4 * s + pad * 2 + gap - 1;
        if (c.panel) Gfx.rrect(g, x, y, w, h, 4, Gfx.plate());
        var inv = mc.player.getInventory();
        int sel = Compat.selectedSlot(inv);
        for (int r = 0; r < 4; r++) {
            for (int col = 0; col < 9; col++) {
                int sx = x + pad + col * s, sy = y + pad + r * s + (r == 3 ? gap : 0);
                int idx = r == 3 ? col : 9 + r * 9 + col; // нижний ряд - хотбар
                ItemStack st = inv.getItem(idx);
                boolean cur = r == 3 && col == sel;
                Gfx.rrect(g, sx, sy, s - 1, s - 1, 2, cur ? Gfx.alpha(Gfx.accent(), 0x55) : st.isEmpty() ? 0x12FFFFFF : 0x30FFFFFF);
                if (cur) Gfx.rborder(g, sx, sy, s - 1, s - 1, 2, Gfx.alpha(Gfx.accent(), 0xDD));
                if (!st.isEmpty()) Gfx.item(g, st, sx + (s - 17) / 2 + 1, sy + (s - 17) / 2 + 1);
            }
        }
        // тонкий разделитель между рюкзаком и хотбаром
        Gfx.fill(g, x + pad + 2, y + pad + 3 * s + 1, x + w - pad - 2, y + pad + 3 * s + 2, 0x18FFFFFF);
    }
}
