package ru.labylite.widgets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import ru.labylite.Config;
import ru.labylite.Gfx;

/** Броня и предмет в руке с прочностью */
public class ArmorWidget extends Widget {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND
    };
    private static final int ROW = 18;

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
                w = 62; h = 16;
                Gfx.rounded(g, x, y, w, h, Gfx.plate());
                Gfx.text(g, "Броня", x + 4, y + 4, 0xFFFFFFFF, c.shadow);
            } else { w = 0; h = 0; }
            return;
        }
        w = 22 + maxW + 4;
        h = rows * ROW;
        int row = 0;
        for (int i = 0; i < SLOTS.length; i++) {
            if (st[i].isEmpty()) continue;
            int ry = y + row * ROW;
            if (c.panel) Gfx.rounded(g, x, ry, w, ROW - 1, Gfx.plate());
            Gfx.item(g, st[i], x + 1, ry + 1);
            if (!txt[i].isEmpty()) {
                float f = 1f - (float) st[i].getDamageValue() / Math.max(1, st[i].getMaxDamage());
                int col = c.rainbow ? Gfx.rainbow(ry * 0.004f) : Gfx.lerp(0xFFFF5555, 0xFF55FF55, f);
                Gfx.text(g, txt[i], x + 20, ry + 5, col, c.shadow);
            }
            row++;
        }
    }
}
