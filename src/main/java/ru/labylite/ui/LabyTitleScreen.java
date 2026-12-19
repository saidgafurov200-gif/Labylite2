package ru.labylite.ui;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import ru.labylite.Config;
import ru.labylite.Gfx;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Главное меню в стиле LabyMod: логотип, кнопки, быстрый вход, избранные серверы, анимации */
public class LabyTitleScreen extends Screen {
    private static final Identifier BG = Identifier.withDefaultNamespace("textures/gui/title/background/panorama_overlay.png");
    private final List<Btn> btns = new ArrayList<>();
    private final List<Btn> serverBtns = new ArrayList<>();
    private int[] baseY = new int[0], serverBaseY = new int[0];
    private int top, cardH;
    private boolean hasQuick, showServers;
    private final int bgW, bgH;
    private final long opened = System.currentTimeMillis();

    public LabyTitleScreen() {
        super(Component.literal("LabyLite"));
        int[] sz = Gfx.textureSize(BG);
        boolean photo = Config.I.menuPackBg && sz[0] >= 512; // у ванильного overlay ширина 16
        bgW = photo ? sz[0] : 0;
        bgH = photo ? sz[1] : 0;
    }

    private void join(ServerData sd) {
        ConnectScreen.startConnecting(this, minecraft, ServerAddress.parseString(sd.ip), sd, false, null);
    }

    private static String shorten(String s) { return s.length() > 18 ? s.substring(0, 17) + "." : s; }

    @Override
    protected void init() {
        btns.clear(); serverBtns.clear();
        Config c = Config.I;
        hasQuick = c.lastIp != null && !c.lastIp.isEmpty();
        int cx = width / 2, bw = 200, small = (bw - 8) / 3;
        top = height / 2 - 14 - (hasQuick ? 15 : 0);
        int y = top;
        if (hasQuick) {
            String nm = c.lastName == null || c.lastName.isEmpty() ? c.lastIp : c.lastName;
            Btn q = new Btn(() -> "Быстрый вход: " + shorten(nm),
                    () -> join(new ServerData(nm, c.lastIp, ServerData.Type.OTHER))).icon(Gfx.icon(Items.ENDER_PEARL), false);
            place(q, cx - bw / 2, y, bw, 26);
            btns.add(q);
            y += 30;
        }
        Btn sp = new Btn(() -> "Одиночная игра", () -> minecraft.gui.setScreen(new SelectWorldScreen(this)))
                .icon(Gfx.icon(Items.GRASS_BLOCK), false);
        Btn mp = new Btn(() -> "Сетевая игра", () -> minecraft.gui.setScreen(new JoinMultiplayerScreen(this)))
                .icon(Gfx.icon(Items.COMPASS), false);
        Btn opt = new Btn(() -> "Настройки", () -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options, true)))
                .icon(Gfx.icon(Items.COMPARATOR), true);
        Btn ll = new Btn(() -> "LabyLite", () -> minecraft.gui.setScreen(new SettingsScreen(this)))
                .icon(Gfx.icon(Items.NETHER_STAR), true);
        Btn quit = new Btn(() -> "Выход", () -> minecraft.stop())
                .icon(Gfx.icon(Items.BARRIER), true).danger();
        place(sp, cx - bw / 2, y, bw, 26);
        place(mp, cx - bw / 2, y + 30, bw, 26);
        place(opt, cx - bw / 2, y + 62, small, 22);
        place(ll, cx - bw / 2 + small + 4, y + 62, small, 22);
        place(quit, cx - bw / 2 + (small + 4) * 2, y + 62, small, 22);
        btns.add(sp); btns.add(mp); btns.add(opt); btns.add(ll); btns.add(quit);
        cardH = (y + 62 + 22) - top + 20;
        baseY = new int[btns.size()];
        for (int i = 0; i < btns.size(); i++) baseY[i] = btns.get(i).y;

        // избранные серверы слева (из списка сетевой игры)
        showServers = width >= 560;
        if (showServers) {
            ServerList sl = new ServerList(minecraft);
            sl.load();
            int n = Math.min(5, sl.size());
            for (int i = 0; i < n; i++) {
                ServerData sd = sl.get(i);
                Btn b = new Btn(() -> shorten(sd.name), () -> join(sd));
                place(b, 26, top + 20 + i * 26, 146, 22);
                serverBtns.add(b);
            }
            serverBaseY = new int[serverBtns.size()];
            for (int i = 0; i < serverBtns.size(); i++) serverBaseY[i] = serverBtns.get(i).y;
        }
    }

    private static void place(Btn b, int x, int y, int w, int h) { b.x = x; b.y = y; b.w = w; b.h = h; }

    private static float ease(double k) {
        k = Math.max(0, Math.min(1, k));
        return (float) (1 - Math.pow(1 - k, 3));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        long t = System.currentTimeMillis(), age = t - opened;
        // фон
        if (bgW > 0) {
            float pan = 0.5f + 0.5f * (float) Math.sin(age / 12000.0);
            float zoom = 1.08f + 0.05f * (float) Math.sin(age / 9000.0);
            Gfx.blitCover(g, BG, bgW, bgH, width, height, pan, zoom);
            Gfx.fill(g, 0, 0, width, height, 0x44000000);
        } else {
            for (int y = 0; y < height; y += 4) {
                Gfx.fill(g, 0, y, width, y + 4, Gfx.lerp(0xFF202020, 0xFF080808, (float) y / height));
            }
        }
        // частицы
        for (int i = 0; i < 45; i++) {
            double r1 = frac(Math.sin(i * 12.9898) * 43758.5453), r2 = frac(Math.sin(i * 78.233) * 12543.1234);
            double sp = 6 + r2 * 18;
            int px = (int) ((r1 * width + Math.sin(t / 2000.0 + i) * 8 + width) % width);
            int py = (int) (((height + r2 * height - (t / 1000.0) * sp) % height + height) % height);
            int a = 40 + (int) (r2 * 90);
            int sz = r1 > 0.7 ? 2 : 1;
            Gfx.fill(g, px, py, px + sz, py + sz, (a << 24) | (Gfx.accent() & 0xFFFFFF));
        }
        // логотип (слегка плавает)
        String logo = "LABYLITE";
        float ls = 4f;
        int total = 0;
        for (char ch : logo.toCharArray()) total += Gfx.width(String.valueOf(ch)) + 1;
        float bob = (float) Math.sin(age / 900.0) * 1.5f;
        float logoFade = ease(age / 600.0);
        Gfx.push(g, width / 2f - total * ls / 2f, top - 70 + bob + (1 - logoFade) * -10, ls);
        int ax = 0;
        for (int i = 0; i < logo.length(); i++) {
            String s = String.valueOf(logo.charAt(i));
            int col = Gfx.lerp(Gfx.accent(), 0xFF8A8A8A, (float) (0.45 * (0.5 + 0.5 * Math.sin(t / 700.0 + i * 0.6))));
            Gfx.text(g, s, ax, 0, col, true);
            ax += Gfx.width(s) + 1;
        }
        Gfx.pop(g);
        Gfx.centered(g, "Fabric edition", width / 2, top - 26, 0xFFBFC7C2, true);

        // стеклянная карточка под кнопками
        int cardX = width / 2 - 108, cardY = top - 10, cardW = 216;
        Gfx.shadow(g, cardX, cardY, cardW, cardH, 6);
        Gfx.rrect(g, cardX, cardY, cardW, cardH, 6, 0x90101014);
        Gfx.rborder(g, cardX, cardY, cardW, cardH, 6, 0x28FFFFFF);
        Gfx.fill(g, cardX + 8, cardY, cardX + cardW - 8, cardY + 1, Gfx.alpha(Gfx.accent(), 0xC0));

        // кнопки въезжают по очереди
        for (int i = 0; i < btns.size(); i++) {
            Btn b = btns.get(i);
            b.y = baseY[i] + (int) ((1 - ease((age - 250 - i * 90) / 400.0)) * 16);
            b.render(g, mx, my);
        }

        // панель серверов
        if (showServers && !serverBtns.isEmpty()) {
            int ph = serverBtns.size() * 26 + 28;
            Gfx.shadow(g, 20, top - 10, 158, ph, 6);
            Gfx.rrect(g, 20, top - 10, 158, ph, 6, 0x90101014);
            Gfx.rborder(g, 20, top - 10, 158, ph, 6, 0x28FFFFFF);
            Gfx.fill(g, 28, top - 10, 170, top - 9, Gfx.alpha(Gfx.accent(), 0xC0));
            Gfx.text(g, "Серверы", 26, top + 3, 0xFFB8B8B8, true);
            for (int i = 0; i < serverBtns.size(); i++) {
                Btn b = serverBtns.get(i);
                b.y = serverBaseY[i] + (int) ((1 - ease((age - 500 - i * 90) / 400.0)) * 16);
                b.render(g, mx, my);
            }
        }

        for (Btn b : btns) b.tip(g, mx, my);
        Gfx.vignette(g, width, height);
        if (age < 700) Gfx.fill(g, 0, 0, width, height, ((int) (255 * (1 - age / 700.0))) << 24);

        // подвал
        String mcv = FabricLoader.getInstance().getModContainer("minecraft")
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
        Gfx.text(g, "Minecraft " + mcv + " | Fabric | LabyLite", 6, height - 12, 0xFFB8B8B8, true);
        String user = minecraft.getUser().getName();
        Gfx.text(g, user, width - 6 - Gfx.width(user), height - 12, 0xFFFFFFFF, true);
        if (ru.labylite.Updater.newer) {
            String u = "Доступно обновление LabyLite " + ru.labylite.Updater.latest;
            Gfx.text(g, u, 6, height - 24, 0xFFFFFF55, true);
        }
        String clock = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        Gfx.text(g, clock, width - 6 - Gfx.width(clock), 6, 0xFFFFFFFF, true);
    }

    private static double frac(double d) { return d - Math.floor(d); }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean dbl) {
        if (event.button() == 0) {
            for (Btn b : btns) if (b.click(event.x(), event.y())) return true;
            for (Btn b : serverBtns) if (b.click(event.x(), event.y())) return true;
        }
        return super.mouseClicked(event, dbl);
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
