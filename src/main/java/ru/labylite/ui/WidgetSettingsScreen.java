package ru.labylite.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import ru.labylite.Config;
import ru.labylite.Gfx;
import ru.labylite.widgets.TextWidget;
import ru.labylite.widgets.Widget;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Настройки одного виджета: вкл/выкл, подпись, цвет, масштаб */
public class WidgetSettingsScreen extends Screen {
    private static final float[] SCALES = {0.75f, 1f, 1.25f, 1.5f, 2f};
    private final Screen parent;
    private final Widget widget;
    private final List<Btn> btns = new ArrayList<>();

    public WidgetSettingsScreen(Screen parent, Widget widget) {
        super(Component.literal(widget.title));
        this.parent = parent;
        this.widget = widget;
    }

    @Override
    protected void init() {
        btns.clear();
        Config.WCfg c = widget.cfg();
        btns.add(new Btn(() -> "Включён", () -> c.on, () -> { c.on = !c.on; Config.save(); }));
        if (widget instanceof TextWidget) {
            btns.add(new Btn(() -> "Подпись", () -> c.label, () -> { c.label = !c.label; Config.save(); }));
        }
        btns.add(new Btn(() -> "Цвет текста: " + Gfx.WCOLOR_NAMES[Math.floorMod(c.color, Gfx.WCOLORS.length)], () -> {
            c.color = (c.color + 1) % Gfx.WCOLORS.length; Config.save();
        }));
        btns.add(new Btn(() -> String.format(Locale.ROOT, "Масштаб: x%.2f", c.scale), () -> {
            int idx = 0;
            for (int i = 0; i < SCALES.length; i++) if (Math.abs(SCALES[i] - c.scale) < 0.01f) idx = i;
            c.scale = SCALES[(idx + 1) % SCALES.length];
            Config.save();
        }));
        btns.add(new Btn(() -> "Назад", this::onClose));
        int bw = 200, bh = 18, gap = 4;
        int total = btns.size() * (bh + gap);
        int y = (height - total) / 2 + 10;
        for (Btn b : btns) {
            b.x = (width - bw) / 2; b.y = y; b.w = bw; b.h = bh;
            y += bh + gap;
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        Gfx.fill(g, 0, 0, width, height, 0xB0000000);
        int top = btns.get(0).y, bot = btns.get(btns.size() - 1).y + btns.get(btns.size() - 1).h;
        Gfx.window(g, (width - 224) / 2, top - 34, 224, bot - top + 46);
        Gfx.centered(g, widget.title, width / 2, top - 22, Gfx.accent(), true);
        for (Btn b : btns) b.render(g, mx, my);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean dbl) {
        if (event.button() == 0) for (Btn b : btns) if (b.click(event.x(), event.y())) return true;
        return super.mouseClicked(event, dbl);
    }

    @Override
    public void onClose() { Config.save(); minecraft.gui.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
