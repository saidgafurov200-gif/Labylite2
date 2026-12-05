package ru.labylite.widgets;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import ru.labylite.Config;

public abstract class Widget {
    public final String id, title;
    public final boolean defOn;
    public final float dx, dy;
    public int w, h; // размеры с прошлого кадра, нужны для позиционирования и редактора

    protected Widget(String id, String title, boolean defOn, float dx, float dy) {
        this.id = id; this.title = title; this.defOn = defOn; this.dx = dx; this.dy = dy;
    }

    public Config.WCfg cfg() { return Config.I.of(id, defOn, dx, dy); }
    public int scaledW() { return Math.round(w * cfg().scale); }
    public int scaledH() { return Math.round(h * cfg().scale); }
    public boolean enabled() { return cfg().on; }

    /** Рисует виджет в (x,y) и обновляет w/h. preview=true в редакторе HUD. */
    public abstract void render(GuiGraphicsExtractor g, int x, int y, boolean preview);
}
