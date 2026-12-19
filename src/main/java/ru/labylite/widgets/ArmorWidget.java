package ru.labylite.widgets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import ru.labylite.Config;
import ru.labylite.Gfx;

/** Броня и предмет в руке: «пилюли» с иконкой, числом прочности и тонкой цветной полоской */
public class ArmorWidget extends Widget {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND
    };
    private static final int ROW = 19;

    public ArmorWidget() { super("armor", "Броня (Armor HUD)", true, 1.0f, 0.55f); }

    @Override
    public void render(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Config c = Config.I;
        int rows = 0, maxW = 0;
        String[] txt = new String[SLOTS.length];
        ItemStack[] st = new ItemStack[SLOTS.length];
        for (int i = 0; i < SLOTS.length; i++) {
            st[i] = mc.player.getItemBySlot(SLOTS[i]);
            if (st[i].isEmpty()) continue;
            txt[i] = st[i].isDamageableItem() ? Integer.toString(st[i].getMaxDamage() - st[i].getDamageValue()) : "";
            maxW = Math.max(maxW, Gfx.width(txt[i]));
            rows++;
        }
        if (rows == 0) {
            if (preview) {
                w = 62; h = 17;
                Gfx.rounded(g, x, y, w, h, Gfx.plate());
                Gfx.text(g, "Броня", x + 6, y + 5, 0xFFFFFFFF, c.shadow);
            } else { w = 0; h = 0; }
            return;
        }
        w = 24 + maxW + 6;
        h = rows * ROW - 2;
        int row = 0;
        for (int i = 0; i < SLOTS.length; i++) {
            if (st[i].isEmpty()) continue;
            int ry = y + row * ROW;
            if (c.panel) Gfx.rrect(g, x, ry, w, ROW - 2, 3, Gfx.plate());
            Gfx.item(g, st[i], x + 2, ry + 0);
            if (!txt[i].isEmpty()) {
                float f = 1f - (float) st[i].getDamageValue() / Math.max(1, st[i].getMaxDamage());
                int col = c.rainbow ? Gfx.rainbow(ry * 0.004f) : Gfx.lerp(0xFFFF5555, 0xFF55FF77, f);
                Gfx.text(g, txt[i], x + 22, ry + 5, col, c.shadow);
                int bw = Math.max(1, Math.round((w - 6) * f));
                Gfx.fill(g, x + 3, ry + ROW - 4, x + w - 3, ry + ROW - 3, 0x30FFFFFF);
                Gfx.fill(g, x + 3, ry + ROW - 4, x + 3 + bw, ry + ROW - 3, col);
            }
            row++;
        }
    }
}
