package ru.labylite.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import ru.labylite.Compat;
import ru.labylite.Gfx;

import java.util.function.Consumer;

/** Маленькое окошко «впиши текст»: используется для меток и Discord Application ID */
public class PromptScreen extends Screen {
    private final Screen parent;
    private final String title, hint, initial;
    private final Consumer<String> ok;
    private EditBox box;
    private Btn okBtn, cancel;
    private final long opened = System.currentTimeMillis();

    public PromptScreen(Screen parent, String title, String hint, String initial, Consumer<String> ok) {
        super(Component.literal(title));
        this.parent = parent; this.title = title; this.hint = hint; this.initial = initial == null ? "" : initial; this.ok = ok;
    }

    private int pw() { return Math.min(width - 20, 300); }
    private int px() { return (width - pw()) / 2; }
    private int py() { return height / 2 - 40; }

    @Override
    protected void init() {
        box = new EditBox(this.font, px() + 10, py() + 40, pw() - 20, 18, Component.literal(title));
        box.setMaxLength(160);
        box.setValue(initial);
        this.addRenderableWidget(box);
        this.setFocused(box);
        okBtn = new Btn(() -> "Готово", () -> { ok.accept(box.getValue()); minecraft.gui.setScreen(parent); });
        cancel = new Btn(() -> "Отмена", () -> minecraft.gui.setScreen(parent));
        okBtn.w = 100; okBtn.h = 18; okBtn.x = px() + pw() - 110; okBtn.y = py() + 66;
        cancel.w = 100; cancel.h = 18; cancel.x = px() + 10; cancel.y = py() + 66;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        float e = Gfx.ease((System.currentTimeMillis() - opened) / 180.0);
        Gfx.fill(g, 0, 0, width, height, ((int) (0xA0 * e) << 24));
        int oy = 0;
        Gfx.window(g, px(), py() + oy, pw(), 92);
        Gfx.text(g, title, px() + 10, py() + 10 + oy, Gfx.accent(), true);
        Gfx.text(g, hint, px() + 10, py() + 24 + oy, Gfx.MUTED, false);
        Compat.renderChild(box, g, mx, my, pt);
        okBtn.render(g, mx, my);
        cancel.render(g, mx, my);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean dbl) {
        if (event.button() == 0 && (okBtn.click(event.x(), event.y()) || cancel.click(event.x(), event.y()))) return true;
        return super.mouseClicked(event, dbl);
    }

    @Override
    public void onClose() { minecraft.gui.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
