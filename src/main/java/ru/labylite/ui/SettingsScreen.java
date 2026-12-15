package ru.labylite.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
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

/** Компактные настройки с поиском: слева общие, справа виджеты (.. - настройки виджета) */
public class SettingsScreen extends Screen {
    private static final int COL_W = 168, GAP = 10, ROW_H = 18, BTN_H = 16, GEAR_W = 20, HEADER_H = 26;
    private final Screen parent;
    private final List<Btn> general = new ArrayList<>(), toggles = new ArrayList<>(), gears = new ArrayList<>();
    private Btn edit, done;
    private EditBox search;
    private String query = "";
    private String status = "";
    private long statusUntil;
    private int scroll;

    public SettingsScreen(Screen parent) {
        super(Component.literal("LabyLite"));
        this.parent = parent;
    }

    private void say(String s) { status = s; statusUntil = System.currentTimeMillis() + 2500; }

    @Override
    protected void init() {
        general.clear(); toggles.clear(); gears.clear();
        Config c = Config.I;
        general.add(new Btn(() -> "Профиль HUD: " + (c.profileIdx + 1) + " из 3", () -> {
            c.switchProfile((c.profileIdx + 1) % 3); Config.save();
        }));
        general.add(new Btn(() -> "Тема: " + Config.THEMES[Math.floorMod(c.theme, Config.THEMES.length)], () -> {
            c.applyTheme(c.theme + 1); Config.save();
        }));
        general.add(new Btn(() -> "Копировать раскладку HUD", () -> {
            minecraft.keyboardHandler.setClipboard(c.exportHud()); say("Раскладка скопирована в буфер");
        }));
        general.add(new Btn(() -> "Вставить раскладку HUD", () -> {
            say(c.importHud(minecraft.keyboardHandler.getClipboard()) ? "Раскладка применена" : "В буфере нет раскладки");
        }));
        general.add(new Btn(() -> "Бинды команд...", () -> minecraft.gui.setScreen(new BindsScreen(this))));
        general.add(new Btn(() -> "HUD", () -> c.hud, () -> { c.hud = !c.hud; Config.save(); }));
        general.add(new Btn(() -> "Компактный HUD", () -> c.compact, () -> { c.compact = !c.compact; Config.save(); }));
        general.add(new Btn(() -> "Плашки-фон", () -> c.panel, () -> { c.panel = !c.panel; Config.save(); }));
        general.add(new Btn(() -> "Тень текста", () -> c.shadow, () -> { c.shadow = !c.shadow; Config.save(); }));
        general.add(new Btn(() -> "Радужный текст", () -> c.rainbow, () -> { c.rainbow = !c.rainbow; Config.save(); }));
        general.add(new Btn(() -> String.format(Locale.ROOT, "Масштаб HUD: x%.2f", c.scale), () -> {
            c.scale = c.scale >= 1.5f ? 0.75f : c.scale + 0.25f; Config.save();
        }));
        general.add(new Btn(() -> "Цвет акцента: " + Gfx.accentName(), () -> {
            c.accent = (c.accent + 1) % Gfx.ACCENTS.length; Config.save();
        }));
        general.add(new Btn(() -> "Прозрачность плашек: " + Gfx.platePercent() + "%", () -> {
            c.plateIdx = (c.plateIdx + 1) % Gfx.PLATES.length; Config.save();
        }));
        general.add(new Btn(() -> "Уведомления на экране", () -> c.notify, () -> { c.notify = !c.notify; Config.save(); }));
        general.add(new Btn(() -> "Проверять обновления мода", () -> c.checkUpdates, () -> { c.checkUpdates = !c.checkUpdates; Config.save(); }));
        general.add(new Btn(() -> "Пульсация при низком HP", () -> c.lowHpWarn, () -> { c.lowHpWarn = !c.lowHpWarn; Config.save(); }));
        general.add(new Btn(() -> "Сообщение о смерти в чат", () -> c.deathNotify, () -> { c.deathNotify = !c.deathNotify; Config.save(); }));
        general.add(new Btn(() -> "Без тряски при уроне", () -> c.noHurtShake, () -> { c.noHurtShake = !c.noHurtShake; Config.save(); }));
        general.add(new Btn(() -> "Постоянный FOV (без эффектов)", () -> c.constFov, () -> { c.constFov = !c.constFov; Config.save(); }));
        general.add(new Btn(() -> "Зум (клавиша C)", () -> c.zoom, () -> { c.zoom = !c.zoom; Config.save(); }));
        general.add(new Btn(() -> "Новое главное меню", () -> c.customMenu, () -> { c.customMenu = !c.customMenu; Config.save(); }));
        general.add(new Btn(() -> "Фон меню из рп", () -> c.menuPackBg, () -> { c.menuPackBg = !c.menuPackBg; Config.save(); }));
        general.add(new Btn(() -> "Авто-спринт (Toggle)", () -> c.toggleSprint, () -> { c.toggleSprint = !c.toggleSprint; Config.save(); }));
        general.add(new Btn(() -> "Фуллбрайт", () -> c.fullbright, () -> { c.fullbright = !c.fullbright; Config.save(); }));
        for (Widget wd : Widgets.ALL) {
            toggles.add(new Btn(() -> wd.title, () -> wd.cfg().on, () -> { wd.cfg().on = !wd.cfg().on; Config.save(); }));
            gears.add(new Btn(() -> "..", () -> minecraft.gui.setScreen(new WidgetSettingsScreen(this, wd))));
        }
        edit = new Btn(() -> "Редактор HUD", () -> minecraft.gui.setScreen(new HudEditorScreen(this)));
        done = new Btn(() -> "Готово", this::onClose);

        search = new EditBox(this.font, leftX(), HEADER_H + 4, COL_W * 2 + GAP, 16, Component.literal("Поиск"));
        search.setMaxLength(40);
        search.setResponder(s -> { query = s.toLowerCase(Locale.ROOT).trim(); scroll = 0; });
        search.setValue(query);
        this.addRenderableWidget(search);
    }

    private int top() { return HEADER_H + 26; }
    private int bottom() { return height - 26; }
    private int leftX() { return (width - (COL_W * 2 + GAP)) / 2; }

    private boolean match(String s) { return query.isEmpty() || s.toLowerCase(Locale.ROOT).contains(query); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        super.extractRenderState(g, mx, my, pt); // фон и строка поиска
        // шапка
        Gfx.fill(g, 0, 0, width, HEADER_H, 0xFF101010);
        Gfx.fill(g, 0, HEADER_H - 1, width, HEADER_H, Gfx.accent());
        Gfx.centered(g, "LabyLite " + ru.labylite.Updater.current(), width / 2, 9, Gfx.accent(), true);
        if (ru.labylite.Updater.newer) {
            String u = "Доступна версия " + ru.labylite.Updater.latest + " (GitHub Releases)";
            Gfx.text(g, u, width - Gfx.width(u) - 6, 9, 0xFFFFFF55, true);
        }
        if (search.getValue().isEmpty() && !search.isFocused()) {
            Gfx.text(g, "Поиск по настройкам...", search.getX() + 4, search.getY() + 4, 0xFF777777, false);
        }
        // область списков
        Gfx.fill(g, 0, top() - 2, width, bottom() + 2, 0xE0141414);

        int lx = leftX(), rx = lx + COL_W + GAP;
        List<Btn> gl = new ArrayList<>();
        for (Btn b : general) if (match(b.text())) gl.add(b);
        List<Btn> tl = new ArrayList<>(), gr = new ArrayList<>();
        for (int i = 0; i < toggles.size(); i++) {
            if (match(Widgets.ALL.get(i).title)) { tl.add(toggles.get(i)); gr.add(gears.get(i)); }
        }
        layout(gl, lx, COL_W);
        layout(tl, rx, COL_W - GEAR_W - 2);
        for (int i = 0; i < gr.size(); i++) {
            Btn gb = gr.get(i), tb = tl.get(i);
            gb.x = rx + COL_W - GEAR_W; gb.y = tb.y; gb.w = GEAR_W; gb.h = BTN_H;
        }
        visibleGeneral = gl; visibleToggles = tl; visibleGears = gr;

        Gfx.scissorOn(g, 0, top(), width, bottom());
        for (Btn b : gl) b.render(g, mx, my);
        for (Btn b : tl) b.render(g, mx, my);
        for (Btn b : gr) b.render(g, mx, my);
        if (gl.isEmpty() && tl.isEmpty()) {
            Gfx.centered(g, "Ничего не найдено", width / 2, top() + 20, 0xFF9AA0A6, true);
        }
        Gfx.scissorOff(g);

        // подвал
        Gfx.fill(g, 0, bottom() + 2, width, height, 0xFF101010);
        edit.w = COL_W; edit.h = BTN_H; edit.x = lx; edit.y = height - 22;
        done.w = COL_W; done.h = BTN_H; done.x = rx; done.y = height - 22;
        edit.render(g, mx, my);
        done.render(g, mx, my);
        if (System.currentTimeMillis() < statusUntil) {
            Gfx.centered(g, status, width / 2, bottom() - 10, 0xFFFFFF55, true);
        }
    }

    private List<Btn> visibleGeneral = new ArrayList<>(), visibleToggles = new ArrayList<>(), visibleGears = new ArrayList<>();

    private void layout(List<Btn> list, int x, int w) {
        for (int i = 0; i < list.size(); i++) {
            Btn b = list.get(i);
            b.x = x; b.w = w; b.h = BTN_H;
            b.y = top() + i * ROW_H - scroll;
        }
    }

    private int maxScroll() {
        int rows = Math.max(visibleGeneral.size(), visibleToggles.size());
        return Math.max(0, rows * ROW_H - (bottom() - top()));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) (sy * 14)));
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean dbl) {
        double mx = event.x(), my = event.y();
        if (event.button() == 0) {
            if (edit.click(mx, my) || done.click(mx, my)) return true;
            if (my >= top() && my < bottom()) {
                for (Btn b : new ArrayList<>(visibleGeneral)) if (b.click(mx, my)) return true;
                for (Btn b : new ArrayList<>(visibleGears)) if (b.click(mx, my)) return true;
                for (Btn b : new ArrayList<>(visibleToggles)) if (b.click(mx, my)) return true;
            }
        }
        return super.mouseClicked(event, dbl);
    }

    @Override
    public void onClose() { Config.save(); minecraft.gui.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
