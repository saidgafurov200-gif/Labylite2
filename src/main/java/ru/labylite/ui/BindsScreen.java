package ru.labylite.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import ru.labylite.Compat;
import ru.labylite.Config;
import ru.labylite.Gfx;
import ru.labylite.LabyLiteClient;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Экран биндов: клавиша -> команда или сообщение. Сами клавиши меняются в Настройки -> Управление. */
public class BindsScreen extends Screen {
    private static final int ROWS = 8, ROW_H = 26;
    private final Screen parent;
    private Btn done;
    private final List<EditBox> boxes = new ArrayList<>();

    public BindsScreen(Screen parent) {
        super(Component.literal("Бинды команд"));
        this.parent = parent;
    }

    private int top() { return 62; }

    @Override
    protected void init() {
        Config c = Config.I;
        if (c.bindCmds == null || c.bindCmds.length < ROWS) {
            String[] n = new String[ROWS];
            Arrays.fill(n, "");
            if (c.bindCmds != null) System.arraycopy(c.bindCmds, 0, n, 0, c.bindCmds.length);
            c.bindCmds = n;
        }
        boxes.clear();
        int fieldW = 250, x = width / 2 - 60;
        for (int i = 0; i < ROWS; i++) {
            final int idx = i;
            EditBox box = new EditBox(this.font, x, top() + i * ROW_H, fieldW, 20, Component.literal("Команда " + (i + 1)));
            box.setMaxLength(256);
            box.setValue(c.bindCmds[i] == null ? "" : c.bindCmds[i]);
            box.setResponder(s -> Config.I.bindCmds[idx] = s);
            this.addRenderableWidget(box);
            boxes.add(box);
        }
        done = new Btn(() -> "Готово", this::onClose);
        done.w = 120; done.h = 20; done.x = width / 2 - 60; done.y = top() + ROWS * ROW_H + 8;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        Gfx.fill(g, 0, 0, width, height, 0xB0000000);
        Gfx.window(g, width / 2 - 215, 6, 430, top() + ROWS * ROW_H + 40);
        for (EditBox b : boxes) Compat.renderChild(b, g, mx, my, pt);
        Gfx.centered(g, "Бинды команд", width / 2, 14, Gfx.accent(), true);
        Gfx.centered(g, "Впиши команду (например /clan home mist) или текст для чата.", width / 2, 30, 0xFFB8B8B8, true);
        Gfx.centered(g, "Одно нажатие = одна отправка. Клавиши меняются в Настройки - Управление.", width / 2, 42, 0xFF9AA0A6, true);
        for (int i = 0; i < ROWS; i++) {
            var km = LabyLiteClient.bindKeys[i];
            String key = km == null ? "-" : km.getTranslatedKeyMessage().getString();
            Gfx.text(g, (i + 1) + ". [" + key + "]", width / 2 - 60 - 8 - Gfx.width((i + 1) + ". [" + key + "]"),
                    top() + i * ROW_H + 6, 0xFFFFFFFF, true);
        }
        done.render(g, mx, my);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean dbl) {
        if (event.button() == 0 && done.click(event.x(), event.y())) return true;
        return super.mouseClicked(event, dbl);
    }

    @Override
    public void onClose() { Config.save(); minecraft.gui.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
