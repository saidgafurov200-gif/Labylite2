package ru.labylite.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import ru.labylite.Config;
import ru.labylite.Gfx;

import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** Простая плашка "ЛЕЙБЛ значение" - как FPS/Ping в LabyMod */
public class TextWidget extends Widget {
    private final String label;
    private final Supplier<String> value;
    private final IntSupplier color;

    public TextWidget(String id, String title, String label, boolean defOn, float dx, float dy,
                      Supplier<String> value, IntSupplier color) {
        super(id, title, defOn, dx, dy);
        this.label = label; this.value = value; this.color = color;
    }

    @Override
    public void render(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        Config c = Config.I;
        String lab = label + " ";
        String val = value.get();
        int lw = Gfx.width(lab), vw = Gfx.width(val);
        w = lw + vw + 8;
        h = 14;
        if (c.panel) Gfx.rounded(g, x, y, w, h, 0x88000000);
        int labCol = c.rainbow ? Gfx.rainbow(x * 0.002f) : 0xFFB8B8B8;
        int valCol = c.rainbow ? Gfx.rainbow(x * 0.002f + 0.12f) : color.getAsInt();
        Gfx.text(g, lab, x + 4, y + 3, labCol, c.shadow);
        Gfx.text(g, val, x + 4 + lw, y + 3, valCol, c.shadow);
    }
}
