package ru.labylite.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import ru.labylite.Config;
import ru.labylite.Gfx;

import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** Плашка "ЛЕЙБЛ значение" - как FPS/Ping в LabyMod. Подпись, цвет и масштаб настраиваются. */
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
        Config.WCfg wc = cfg();
        String lab = wc.label ? label + " " : "";
        String val = value.get();
        int lw = Gfx.width(lab), vw = Gfx.width(val);
        boolean cp = c.compact;
        int pad = cp ? 3 : 4, ty = cp ? 2 : 3;
        w = lw + vw + pad * 2;
        h = cp ? 12 : 14;
        float off = Math.floorMod(id.hashCode(), 50) / 100f;
        if (c.panel) Gfx.rounded(g, x, y, w, h, Gfx.plate());
        if (!lab.isEmpty()) {
            Gfx.text(g, lab, x + pad, y + ty, c.rainbow ? Gfx.rainbow(off) : 0xFFB8B8B8, c.shadow);
        }
        int valCol = c.rainbow ? Gfx.rainbow(off + 0.12f) : Gfx.widgetColor(wc.color, color.getAsInt());
        Gfx.text(g, val, x + pad + lw, y + ty, valCol, c.shadow);
    }
}
