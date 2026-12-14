package ru.labylite.widgets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import ru.labylite.Config;
import ru.labylite.Gfx;

/** Твой инвентарь прямо на экране: 3 ряда рюкзака и хотбар */
public class InventoryWidget extends Widget {
    public InventoryWidget() { super("inventory", "Инвентарь на экране", false, 0.5f, 0.78f); }

    @Override
    public void render(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Config c = Config.I;
        w = 9 * 18 + 4;
        h = 4 * 18 + 4 + 2;
        if (c.panel) Gfx.rounded(g, x, y, w, h, Gfx.plate());
        var inv = mc.player.getInventory();
        for (int r = 0; r < 4; r++) {
            for (int col = 0; col < 9; col++) {
                int sx = x + 2 + col * 18, sy = y + 2 + r * 18 + (r == 3 ? 2 : 0);
                Gfx.fill(g, sx, sy, sx + 17, sy + 17, 0x22FFFFFF);
                int idx = r == 3 ? col : 9 + r * 9 + col; // нижний ряд - хотбар
                ItemStack st = inv.getItem(idx);
                if (!st.isEmpty()) Gfx.item(g, st, sx + 1, sy + 1);
            }
        }
    }
}
