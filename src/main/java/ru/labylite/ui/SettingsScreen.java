package ru.labylite.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import ru.labylite.Config;
import ru.labylite.Gfx;
import ru.labylite.widgets.Widget;
import ru.labylite.widgets.Widgets;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SettingsScreen extends Screen {
    private static final int COL_W = 180, GAP = 12, ROW_H = 24, BTN_H = 20, GEAR_W = 22;
    private final Screen parent;
    private final List<Btn> left = new ArrayList<>(), right = new ArrayList<>(), gears = new ArrayList<>();
    private Btn edit, done;
    private int scroll;

    public SettingsScreen(Screen parent) {
        super(Component.literal("LabyLite"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        left.clear(); right.clear(); gears.clear();
        Config c = Config.I;
        left.add(new Btn(() -> "Профиль HUD: " + (c.profileIdx + 1) + " из 3", () -> {
            c.switchProfile((c.profileIdx + 1) % 3); Config.save();
        }));
        left.add(new Btn(() -> "Бинды команд...", () -> minecraft.gui.setScreen(new BindsScreen(this))));
        left.add(new Btn(() -> "HUD", () -> c.hud, () -> { c.hud = !c.hud; Config.save(); }));
        left.add(new Btn(() -> "Плашки-фон", () -> c.panel, () -> { c.panel = !c.panel; Config.save(); }));
        left.add(new Btn(() -> "Тень текста", () -> c.shadow, () -> { c.shadow = !c.shadow; Config.save(); }));
        left.add(new Btn(() -> "Радужный текст", () -> c.rainbow, () -> { c.rainbow = !c.rainbow; Config.save(); }));
        left.add(new Btn(() -> String.format(Locale.ROOT, "Масштаб HUD: x%.2f", c.scale), () -> {
            c.scale = c.scale >= 1.5f ? 0.75f : c.scale + 0.25f; Config.save();
        }));
        left.add(new Btn(() -> "Цвет акцента: " + Gfx.accentName(), () -> {
            c.accent = (c.accent + 1) % Gfx.ACCENTS.length; Config.save();
        }));
        left.add(new Btn(() -> "Прозрачность плашек: " + Gfx.platePercent() + "%", () -> {
            c.plateIdx = (c.plateIdx + 1) % Gfx.PLATES.length; Config.save();
        }));
        left.add(new Btn(() -> "Без тряски при уроне", () -> c.noHurtShake, () -> { c.noHurtShake = !c.noHurtShake; Config.save(); }));
        left.add(new Btn(() -> "Пульсация при низком HP", () -> c.lowHpWarn, () -> { c.lowHpWarn = !c.lowHpWarn; Config.save(); }));
        left.add(new Btn(() -> "Постоянный FOV (без эффектов)", () -> c.constFov, () -> { c.constFov = !c.constFov; Config.save(); }));
        left.add(new Btn(() -> "Зум (клавиша C)", () -> c.zoom, () -> { c.zoom = !c.zoom; Config.save(); }));
        left.add(new Btn(() -> "Новое главное меню", () -> c.customMenu, () -> { c.customMenu = !c.customMenu; Config.save(); }));
        left.add(new Btn(() -> "Фон меню из рп", () -> c.menuPackBg, () -> { c.menuPackBg = !c.menuPackBg; Config.save(); }));
        left.add(new Btn(() -> "Авто-спринт (Toggle)", () -> c.toggleSprint, () -> { c.toggleSprint = !c.toggleSprint; Config.save(); }));
        left.add(new Btn(() -> "Фуллбрайт", () -> c.fullbright, () -> { c.fullbright = !c.fullbright; Config.save(); }));
        for (Widget wd : Widgets.ALL) {
            right.add(new Btn(() -> wd.title, () -> wd.cfg().on, () -> { wd.cfg().on = !wd.cfg().on; Config.save(); }));
            gears.add(new Btn(() -> "..", () -> minecraft.gui.setScreen(new WidgetSettingsScreen(this, wd))));
        }
        edit = new Btn(() -> "Редактор HUD (перетаскивание)", () -> minecraft.gui.setScreen(new HudEditorScreen(this)));
        done = new Btn(() -> "Готово", this::onClose);
    }

    private int top() { return 44; }
    private int bottom() { return height - 34; }
    private int leftX() { return (width - (COL_W * 2 + GAP)) / 2; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        Gfx.fill(g, 0, 0, width, height, 0xE0141414);
        Gfx.fill(g, 0, 0, width, 34, 0xFF101010);
        Gfx.fill(g, 0, 33, width, 34, Gfx.accent());
        Gfx.centered(g, "LabyLite - настройки", width / 2, 13, Gfx.accent(), true);

        int lx = leftX(), rx = lx + COL_W + GAP;
        Gfx.text(g, "Общие", lx, 36, 0xFF9AA0A6, false);
        Gfx.text(g, "Виджеты HUD (.. - настройки виджета)", rx, 36, 0xFF9AA0A6, false);

        Gfx.scissorOn(g, 0, top(), width, bottom());
        layout(left, lx, COL_W);
        layout(right, rx, COL_W - GEAR_W - 2);
        for (int i = 0; i < gears.size(); i++) {
            Btn gb = gears.get(i), tb = right.get(i);
            gb.x = rx + COL_W - GEAR_W; gb.y = tb.y; gb.w = GEAR_W; gb.h = BTN_H;
        }
        for (Btn b : left) b.render(g, mx, my);
        for (Btn b : right) b.render(g, mx, my);
        for (Btn b : gears) b.render(g, mx, my);
        Gfx.scissorOff(g);

        edit.w = COL_W; edit.h = BTN_H; edit.x = lx; edit.y = height - 28;
        done.w = COL_W; done.h = BTN_H; done.x = rx; done.y = height - 28;
        edit.render(g, mx, my);
        done.render(g, mx, my);
    }

    private void layout(List<Btn> list, int x, int w) {
        for (int i = 0; i < list.size(); i++) {
            Btn b = list.get(i);
            b.x = x; b.w = w; b.h = BTN_H;
            b.y = top() + i * ROW_H - scroll;
        }
    }

    private int maxScroll() {
        int rows = Math.max(left.size(), right.size());
        return Math.max(0, rows * ROW_H - (bottom() - top()));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) (sy * 16)));
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean dbl) {
        double mx = event.x(), my = event.y();
        if (event.button() == 0) {
            if (edit.click(mx, my) || done.click(mx, my)) return true;
            if (my >= top() && my < bottom()) {
                for (Btn b : left) if (b.click(mx, my)) return true;
                for (Btn b : gears) if (b.click(mx, my)) return true;
                for (Btn b : right) if (b.click(mx, my)) return true;
            }
        }
        return super.mouseClicked(event, dbl);
    }

    @Override
    public void onClose() { Config.save(); minecraft.gui.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
