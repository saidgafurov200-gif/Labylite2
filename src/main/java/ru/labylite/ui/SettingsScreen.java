package ru.labylite.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import ru.labylite.Compat;
import ru.labylite.Config;
import ru.labylite.DiscordRpc;
import ru.labylite.Gfx;
import ru.labylite.Updater;
import ru.labylite.Waypoints;
import ru.labylite.widgets.Widget;
import ru.labylite.widgets.Widgets;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * Компактное меню: слева колонка значков-вкладок, справа список настроек
 * (переключатели-«пилюли», значения, кнопки), сверху поиск по всем настройкам.
 */
public class SettingsScreen extends Screen {
    private static final int SB = 38, HH = 30, FH = 26;
    private static final String[] TAB_NAMES = {"HUD", "Вид", "Игра", "Виджеты", "Метки", "Discord"};
    private static int lastTab = 0;

    // ---------- строки меню ----------
    private static final int HEADER = 0, TOGGLE = 1, VALUE = 2, ACTION = 3, COLORS = 4, INFO = 5, WIDGET = 6, DELETE = 7;

    private static final class Row {
        int kind;
        Supplier<String> label;
        BooleanSupplier on;
        Supplier<String> value;
        Runnable act, act2;
        IntConsumer pick;
        boolean danger;
        float anim, sw = -1f;
        int y, h, sy; // y - в списке, sy - на экране в прошлом кадре
    }

    private static Row row(int kind, int h, Supplier<String> label) {
        Row r = new Row(); r.kind = kind; r.h = h; r.label = label; return r;
    }
    private static Row header(String s) { return row(HEADER, 20, () -> s); }
    private static Row info(Supplier<String> s) { return row(INFO, 14, s); }
    private static Row toggle(String s, BooleanSupplier on, Runnable act) { Row r = row(TOGGLE, 20, () -> s); r.on = on; r.act = act; return r; }
    private static Row value(String s, Supplier<String> v, Runnable act) { Row r = row(VALUE, 20, () -> s); r.value = v; r.act = act; return r; }
    private static Row action(String s, Runnable act) { Row r = row(ACTION, 20, () -> s); r.act = act; return r; }

    // ---------- состояние ----------
    private final Screen parent;
    private final List<List<Row>> tabs = new ArrayList<>();
    private List<Row> searchRows = new ArrayList<>();
    private int tab = lastTab;
    private EditBox search;
    private Btn done;
    private String query = "";
    private String status = "";
    private long statusUntil, tabChanged = System.currentTimeMillis();
    private final long opened = System.currentTimeMillis();
    private float scroll, scrollTarget;
    private final float[] tabAnim = new float[TAB_NAMES.length];
    private Item[] icons;
    private int px, py, pw, ph;

    public SettingsScreen(Screen parent) {
        super(Component.literal("LabyLite"));
        this.parent = parent;
    }

    private void say(String s) { status = s; statusUntil = System.currentTimeMillis() + 2500; }

    private List<Row> current() { return query.isEmpty() ? tabs.get(tab) : searchRows; }

    // ---------- построение вкладок ----------

    @Override
    protected void init() {
        icons = new Item[]{Items.COMPASS, Items.PAINTING, Items.DIAMOND_SWORD, Items.CLOCK, Items.ENDER_EYE, Items.NAME_TAG};
        tabs.clear();
        Config c = Config.I;

        List<Row> hud = new ArrayList<>();
        hud.add(header("Основное"));
        hud.add(toggle("Безопасный режим (для строгих серверов)", () -> c.safeMode, () -> c.safeMode = !c.safeMode));
        hud.add(toggle("HUD включён", () -> c.hud, () -> c.hud = !c.hud));
        hud.add(value("Профиль HUD", () -> (c.profileIdx + 1) + " из 3", () -> c.switchProfile((c.profileIdx + 1) % 3)));
        hud.add(value("Масштаб HUD", () -> String.format(Locale.ROOT, "x%.2f", c.scale), () -> c.scale = c.scale >= 1.5f ? 0.75f : c.scale + 0.25f));
        hud.add(toggle("Компактный HUD", () -> c.compact, () -> c.compact = !c.compact));
        hud.add(toggle("Компас сверху (с метками)", () -> c.compass, () -> c.compass = !c.compass));
        hud.add(action("Редактор HUD (перетаскивание)", () -> minecraft.gui.setScreen(new HudEditorScreen(this))));
        hud.add(action("Быстрая панель (клавиша K)", () -> minecraft.gui.setScreen(new QuickPanelScreen(this))));
        hud.add(header("Предупреждения"));
        hud.add(toggle("Звуки уведомлений", () -> c.sounds, () -> c.sounds = !c.sounds));
        hud.add(toggle("Уведомления на экране", () -> c.notify, () -> c.notify = !c.notify));
        hud.add(toggle("Пульсация при низком HP", () -> c.lowHpWarn, () -> c.lowHpWarn = !c.lowHpWarn));
        hud.add(header("Раскладка"));
        hud.add(action("Копировать раскладку HUD", () -> { minecraft.keyboardHandler.setClipboard(c.exportHud()); say("Раскладка скопирована в буфер"); }));
        hud.add(action("Вставить раскладку HUD", () -> say(c.importHud(minecraft.keyboardHandler.getClipboard()) ? "Раскладка применена" : "В буфере нет раскладки")));
        tabs.add(hud);

        List<Row> look = new ArrayList<>();
        look.add(header("Цвета"));
        look.add(value("Тема", () -> Config.THEMES[Math.floorMod(c.theme, Config.THEMES.length)], () -> c.applyTheme(c.theme + 1)));
        Row colors = row(COLORS, 24, () -> "Цвет акцента");
        colors.pick = i -> c.accent = i;
        look.add(colors);
        look.add(header("Плашки HUD"));
        look.add(toggle("Плашки-фон", () -> c.panel, () -> c.panel = !c.panel));
        look.add(value("Прозрачность плашек", () -> Gfx.platePercent() + "%", () -> c.plateIdx = (c.plateIdx + 1) % Gfx.PLATES.length));
        look.add(toggle("Акцентная полоска", () -> c.plateAccent, () -> c.plateAccent = !c.plateAccent));
        look.add(toggle("Тень текста", () -> c.shadow, () -> c.shadow = !c.shadow));
        look.add(toggle("Радужный текст", () -> c.rainbow, () -> c.rainbow = !c.rainbow));
        look.add(header("Меню и инвентарь"));
        look.add(toggle("Новое главное меню", () -> c.customMenu, () -> c.customMenu = !c.customMenu));
        look.add(toggle("Фон меню из ресурспака", () -> c.menuPackBg, () -> c.menuPackBg = !c.menuPackBg));
        look.add(toggle("Своя модель в инвентаре", () -> c.invModel, () -> c.invModel = !c.invModel));
        tabs.add(look);

        List<Row> game = new ArrayList<>();
        game.add(header("Движение"));
        game.add(toggle("Авто-спринт", () -> c.toggleSprint, () -> c.toggleSprint = !c.toggleSprint));
        game.add(toggle("Зум (клавиша C)", () -> c.zoom, () -> c.zoom = !c.zoom));
        game.add(toggle("Постоянный FOV", () -> c.constFov, () -> c.constFov = !c.constFov));
        game.add(toggle("Фуллбрайт", () -> c.fullbright, () -> c.fullbright = !c.fullbright));
        game.add(header("Экран"));
        game.add(toggle("Без тряски при уроне", () -> c.noHurtShake, () -> c.noHurtShake = !c.noHurtShake));
        game.add(header("Информация"));
        game.add(toggle("Пинг цифрами в табе", () -> c.tabPing, () -> c.tabPing = !c.tabPing));
        game.add(toggle("Метка на месте смерти (компас ведёт)", () -> c.deathWp, () -> c.deathWp = !c.deathWp));
        game.add(toggle("Сообщение о смерти в чат", () -> c.deathNotify, () -> c.deathNotify = !c.deathNotify));
        game.add(toggle("Проверять обновления мода", () -> c.checkUpdates, () -> c.checkUpdates = !c.checkUpdates));
        game.add(header("Друзья (подсветка в табе)"));
        game.add(info(() -> "Друзей: " + c.friends.size() + ".  /lf add Ник,  /lf remove Ник,  /lf list"));
        game.add(header("Команды"));
        game.add(action("Бинды команд...", () -> minecraft.gui.setScreen(new BindsScreen(this))));
        tabs.add(game);

        List<Row> wd = new ArrayList<>();
        wd.add(info(() -> "Переключатель - вкл/выкл, кнопка .. - настройки виджета"));
        for (Widget w : Widgets.ALL) {
            Row r = row(WIDGET, 20, () -> w.title);
            r.on = () -> w.cfg().on;
            r.act = () -> w.cfg().on = !w.cfg().on;
            r.act2 = () -> minecraft.gui.setScreen(new WidgetSettingsScreen(this, w));
            wd.add(r);
        }
        tabs.add(wd);

        tabs.add(waypointRows());

        List<Row> dc = new ArrayList<>();
        dc.add(header("Статус в профиле Discord"));
        dc.add(toggle("Rich Presence включён", () -> c.discord, () -> c.discord = !c.discord));
        dc.add(value("Application ID", () -> c.discordAppId == null || c.discordAppId.isBlank() ? "не задан" : "задан",
                () -> minecraft.gui.setScreen(new PromptScreen(this, "Discord Application ID",
                        "Число из discord.com/developers -> твоё приложение", c.discordAppId,
                        s -> { c.discordAppId = s.trim(); Config.save(); }))));
        dc.add(value("Картинка", () -> c.discordImage.length() > 14 ? c.discordImage.substring(0, 13) + "…" : c.discordImage,
                () -> minecraft.gui.setScreen(new PromptScreen(this, "Картинка статуса",
                        "Ключ (logo) или ссылка https://...png", c.discordImage,
                        s -> { c.discordImage = s.trim().isEmpty() ? "logo" : s.trim(); Config.save(); }))));
        dc.add(toggle("Голова скина в углу", () -> c.dcHead, () -> c.dcHead = !c.dcHead));
        dc.add(header("Что показывать"));
        dc.add(toggle("Сервер (IP)", () -> c.dcServer, () -> c.dcServer = !c.dcServer));
        dc.add(toggle("Ник", () -> c.dcNick, () -> c.dcNick = !c.dcNick));
        dc.add(toggle("Измерение", () -> c.dcDim, () -> c.dcDim = !c.dcDim));
        dc.add(header("Состояние"));
        dc.add(info(() -> "Связь: " + DiscordRpc.status()));
        dc.add(info(() -> "Название игры в профиле = имя твоего приложения Discord"));
        dc.add(info(() -> "Картинка: Rich Presence -> Art Assets -> загрузи под именем logo"));
        tabs.add(dc);

        // поиск по всем настройкам
        done = new Btn(() -> "Готово", this::onClose);
        layoutBox();
        search = new EditBox(this.font, px + pw - 124, py + 7, 116, 16, Component.literal("Поиск"));
        search.setMaxLength(40);
        search.setResponder(s -> { query = s.toLowerCase(Locale.ROOT).trim(); scroll = scrollTarget = 0; rebuildSearch(); });
        search.setValue(query);
        this.addRenderableWidget(search);
        rebuildSearch();
    }

    private List<Row> waypointRows() {
        Config c = Config.I;
        List<Row> l = new ArrayList<>();
        l.add(info(() -> "Напиши в чат координаты: 200 20 200 [название]"));
        l.add(info(() -> "Две цифры = X и Z. Команды: /wp 200 20 200, /wp clear"));
        l.add(header("Настройки"));
        l.add(toggle("Метки из чата", () -> c.wpChat, () -> c.wpChat = !c.wpChat));
        l.add(toggle("Показывать метки на экране", () -> c.wpShow, () -> c.wpShow = !c.wpShow));
        l.add(toggle("Убирать метку, когда подошёл", () -> c.wpAutoRemove, () -> c.wpAutoRemove = !c.wpAutoRemove));
        l.add(action("Открыть список меток (клавиша J)", () -> minecraft.gui.setScreen(new WaypointsScreen(this))));
        l.add(info(() -> "Время ивента: 200 20 200 Арена 20:30 - напомню за 5 и 1 мин"));
        l.add(action("Добавить метку...", () -> minecraft.gui.setScreen(new PromptScreen(this, "Новая метка",
                "Формат: 200 20 200 Название", "", s -> {
                    if (Waypoints.add(s) == null) say("Не понял координаты");
                }))));
        l.add(header("Мои метки (" + c.waypoints.size() + ")"));
        for (Waypoints.WP w : new ArrayList<>(c.waypoints)) {
            Row r = row(DELETE, 20, () -> w.name + "  " + Waypoints.fmt(w));
            r.act = () -> { Waypoints.remove(w); tabs.set(4, waypointRows()); rebuildSearch(); };
            l.add(r);
        }
        if (!c.waypoints.isEmpty()) {
            Row r = action("Удалить все метки", () -> { Waypoints.clear(); tabs.set(4, waypointRows()); rebuildSearch(); });
            r.danger = true;
            l.add(r);
        }
        return l;
    }

    private void rebuildSearch() {
        searchRows = new ArrayList<>();
        if (query.isEmpty()) return;
        for (List<Row> t : tabs) {
            for (Row r : t) {
                if (r.kind == HEADER || r.kind == INFO) continue;
                if (r.label.get().toLowerCase(Locale.ROOT).contains(query)) searchRows.add(r);
            }
        }
    }

    // ---------- раскладка ----------

    private void layoutBox() {
        pw = Math.min(width - 16, 470);
        ph = Math.min(height - 16, 290);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
    }

    private int top() { return py + HH; }
    private int bottom() { return py + ph - FH; }
    private int cx() { return px + SB + 10; }
    private int cw() { return pw - SB - 22; }

    private int layoutRows(List<Row> list) {
        int y = 2;
        for (Row r : list) {
            r.y = y;
            y += r.h + (r.kind == HEADER || r.kind == INFO ? 0 : 2);
        }
        return y;
    }

    private float maxScroll(int contentH) { return Math.max(0, contentH - (bottom() - top())); }

    // ---------- рисование ----------

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        long now = System.currentTimeMillis();
        float open = Gfx.ease((now - opened) / 220.0);
        Gfx.fill(g, 0, 0, width, height, (int) (0xA8 * open) << 24);
        layoutBox();
        search.setX(px + pw - 124); search.setY(py + 7);
        Gfx.window(g, px, py, pw, ph);

        // боковая колонка
        Gfx.rrect(g, px + 4, py + 4, SB - 6, ph - 8, 5, Gfx.BG_SIDE);
        int hoveredTab = -1;
        for (int i = 0; i < TAB_NAMES.length; i++) {
            int bx = px + 7, by = py + 10 + i * 30, bw = SB - 12, bh = 26;
            boolean hov = mx >= bx && mx < bx + bw && my >= by && my < by + bh;
            tabAnim[i] += ((i == tab && query.isEmpty() ? 1f : hov ? 0.5f : 0f) - tabAnim[i]) * 0.25f;
            if (tabAnim[i] > 0.02f) {
                Gfx.rrect(g, bx, by, bw, bh, 4, Gfx.alpha(Gfx.accent(), (int) (0x44 * tabAnim[i])));
                if (i == tab && query.isEmpty()) Gfx.rrect(g, bx - 2, by + 6, 2, bh - 12, 1, Gfx.accent());
            }
            ItemStack ist = Gfx.icon(icons[i]);
            if (ist != null) Gfx.item(g, ist, bx + (bw - 16) / 2, by + (bh - 16) / 2);
            else Gfx.centered(g, TAB_NAMES[i].substring(0, 1), bx + bw / 2, by + (bh - 8) / 2, Gfx.TEXT, true);
            if (hov) hoveredTab = i;
        }

        // шапка
        Gfx.text(g, query.isEmpty() ? TAB_NAMES[tab] : "Поиск", cx(), py + 11, Gfx.accent(), true);
        String ver = "LabyLite " + Updater.current();
        Gfx.text(g, ver, cx() + Gfx.width(TAB_NAMES[tab]) + 10, py + 11, Gfx.MUTED, false);
        Gfx.fill(g, cx(), py + HH - 2, cx() + cw(), py + HH - 1, 0x22FFFFFF);
        Compat.renderChild(search, g, mx, my, pt);
        if (search.getValue().isEmpty() && !search.isFocused()) {
            Gfx.text(g, "Поиск...", search.getX() + 5, search.getY() + 4, 0xFF666672, false);
        }

        // список
        List<Row> list = current();
        int contentH = layoutRows(list);
        scrollTarget = Math.max(0, Math.min(maxScroll(contentH), scrollTarget));
        scroll += (scrollTarget - scroll) * 0.35f;
        if (Math.abs(scrollTarget - scroll) < 0.2f) scroll = scrollTarget;
        float slide = (now - tabChanged) / 1000f;

        Gfx.scissorOn(g, px + SB, top(), px + pw - 4, bottom());
        int rowIdx = 0;
        for (Row r : list) {
            r.sy = top() + r.y - (int) scroll;
            rowIdx++;
            if (r.sy + r.h < top() || r.sy > bottom()) continue;
            float k = Gfx.ease(slide * 4.5 - rowIdx * 0.06);
            drawRow(g, r, cx() + (int) ((1 - k) * 14), r.sy, cw(), mx, my, now);
        }
        if (list.isEmpty()) Gfx.centered(g, "Ничего не найдено", cx() + cw() / 2, top() + 24, Gfx.MUTED, true);
        Gfx.scissorOff(g);

        // полоса прокрутки
        if (contentH > bottom() - top()) {
            int trackH = bottom() - top(), barH = Math.max(14, trackH * trackH / contentH);
            int barY = top() + (int) ((trackH - barH) * (scroll / Math.max(1f, maxScroll(contentH))));
            Gfx.rrect(g, px + pw - 7, barY, 3, barH, 1, 0x55FFFFFF);
        }

        // подвал
        Gfx.fill(g, cx(), bottom() + 2, cx() + cw(), bottom() + 3, 0x22FFFFFF);
        done.w = 70; done.h = 16; done.x = px + pw - 78; done.y = py + ph - FH + 5;
        done.render(g, mx, my);
        if (now < statusUntil) Gfx.text(g, status, cx(), done.y + 4, Gfx.WARN, true);
        else if (Updater.newer) Gfx.text(g, "Доступна версия " + Updater.latest + " (GitHub)", cx(), done.y + 4, Gfx.WARN, true);
        else Gfx.text(g, "Right Shift - открыть меню", cx(), done.y + 4, 0xFF5E5E6B, false);

        if (hoveredTab >= 0) Gfx.tooltip(g, TAB_NAMES[hoveredTab], px + SB + 2, py + 14 + hoveredTab * 30);
    }

    private void drawRow(GuiGraphicsExtractor g, Row r, int x, int y, int w, int mx, int my, long now) {
        if (r.kind == HEADER) {
            String s = r.label.get();
            Gfx.text(g, s.toUpperCase(Locale.ROOT), x + 2, y + 10, Gfx.MUTED, false);
            Gfx.fill(g, x + 6 + Gfx.width(s.toUpperCase(Locale.ROOT)), y + 14, x + w, y + 15, 0x18FFFFFF);
            return;
        }
        if (r.kind == INFO) { Gfx.text(g, r.label.get(), x + 2, y + 3, 0xFF7C7C8A, false); return; }

        boolean hov = mx >= x && mx < x + w && my >= y && my < y + r.h && my >= top() && my < bottom();
        r.anim += ((hov ? 1f : 0f) - r.anim) * 0.3f;
        int bg = r.danger ? Gfx.lerpA(0xFF2A1A1E, 0xFF3A2128, r.anim) : Gfx.lerpA(Gfx.ROW, Gfx.ROW_HOV, r.anim);
        Gfx.rrect(g, x, y, w, r.h, 3, bg);
        if (r.anim > 0.05f) Gfx.rborder(g, x, y, w, r.h, 3, Gfx.alpha(r.danger ? 0xFF6B6B : Gfx.accent(), (int) (0x70 * r.anim)));
        int ty = y + (r.h - 8) / 2;
        Gfx.text(g, r.label.get(), x + 8, ty, r.danger ? 0xFFFFB0B0 : Gfx.TEXT, true);

        switch (r.kind) {
            case TOGGLE, WIDGET -> {
                boolean on = r.on.getAsBoolean();
                if (r.sw < 0) r.sw = on ? 1f : 0f;
                r.sw += ((on ? 1f : 0f) - r.sw) * 0.35f;
                int rx = x + w - 8 - 22 - (r.kind == WIDGET ? 24 : 0);
                Gfx.toggle(g, rx, y + (r.h - 10) / 2, r.sw);
                if (r.kind == WIDGET) {
                    boolean gh = mx >= x + w - 24 && mx < x + w - 4 && hov;
                    Gfx.rrect(g, x + w - 24, y + 3, 20, r.h - 6, 3, gh ? Gfx.alpha(Gfx.accent(), 0x60) : 0xFF2C2C37);
                    Gfx.centered(g, "..", x + w - 14, y + (r.h - 8) / 2 - 2, Gfx.TEXT, false);
                }
            }
            case VALUE -> {
                String v = r.value.get();
                int vw = Gfx.width(v) + 12;
                Gfx.rrect(g, x + w - 6 - vw, y + 3, vw, r.h - 6, 3, 0xFF14141A);
                Gfx.centered(g, v, x + w - 6 - vw / 2, ty, Gfx.accent(), false);
            }
            case ACTION -> Gfx.text(g, ">", x + w - 14, ty, r.danger ? 0xFFFF8888 : Gfx.MUTED, false);
            case DELETE -> {
                String s = "удалить";
                Gfx.text(g, s, x + w - 8 - Gfx.width(s), ty, Gfx.lerp(0xFF6A6A76, 0xFFFF6B6B, r.anim), false);
            }
            case COLORS -> {
                int n = Gfx.ACCENTS.length, sz = 13, gap = 4;
                int sx = x + w - 8 - n * (sz + gap) + gap;
                for (int i = 0; i < n; i++) {
                    int cxp = sx + i * (sz + gap), cyp = y + (r.h - sz) / 2;
                    Gfx.rrect(g, cxp, cyp, sz, sz, 4, Gfx.ACCENTS[i]);
                    if (i == Math.floorMod(Config.I.accent, n)) Gfx.rborder(g, cxp - 2, cyp - 2, sz + 4, sz + 4, 5, 0xFFFFFFFF);
                }
            }
            default -> { }
        }
    }

    // ---------- ввод ----------

    private void switchTab(int i) {
        if (i == tab && query.isEmpty()) return;
        tab = i; lastTab = i;
        tabChanged = System.currentTimeMillis();
        scroll = scrollTarget = 0;
        if (!query.isEmpty()) search.setValue("");
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scrollTarget -= (float) (sy * 26);
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean dbl) {
        double mx = event.x(), my = event.y();
        if (event.button() == 0) {
            if (done.click(mx, my)) return true;
            for (int i = 0; i < TAB_NAMES.length; i++) {
                int bx = px + 7, by = py + 10 + i * 30;
                if (mx >= bx && mx < bx + SB - 12 && my >= by && my < by + 26) { switchTab(i); return true; }
            }
            if (my >= top() && my < bottom() && mx >= cx() && mx < cx() + cw()) {
                for (Row r : new ArrayList<>(current())) {
                    if (r.kind == HEADER || r.kind == INFO) continue;
                    if (my < r.sy || my >= r.sy + r.h) continue;
                    if (r.kind == COLORS) {
                        int n = Gfx.ACCENTS.length, sz = 13, gap = 4;
                        int sx = cx() + cw() - 8 - n * (sz + gap) + gap;
                        int idx = (int) Math.floor((mx - sx) / (sz + gap));
                        if (idx >= 0 && idx < n && mx - sx - idx * (sz + gap) <= sz) { r.pick.accept(idx); Config.save(); }
                        return true;
                    }
                    if (r.kind == WIDGET && mx >= cx() + cw() - 24) { r.act2.run(); return true; }
                    r.act.run();
                    Config.save();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, dbl);
    }

    @Override
    public void onClose() { Config.save(); minecraft.gui.setScreen(parent); }

    @Override
    public boolean isPauseScreen() { return false; }
}
