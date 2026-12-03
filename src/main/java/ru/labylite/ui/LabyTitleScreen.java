package ru.labylite.ui;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import ru.labylite.Config;
import ru.labylite.Gfx;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Главное меню в стиле LabyMod: логотип, две большие кнопки, ряд маленьких, фон из рп */
public class LabyTitleScreen extends Screen {
    private static final Identifier BG = Identifier.withDefaultNamespace("textures/gui/title/background/panorama_overlay.png");
    private final List<Btn> btns = new ArrayList<>();
    private final int bgW, bgH;
    private final long opened = System.currentTimeMillis();

    public LabyTitleScreen() {
        super(Component.literal("LabyLite"));
        int[] sz = Gfx.textureSize(BG);
        // у ванильного overlay ширина 16 - берём только "фото" из пака
        boolean photo = Config.I.menuPackBg && sz[0] >= 512;
        bgW = photo ? sz[0] : 0;
        bgH = photo ? sz[1] : 0;
    }

    @Override
    protected void init() {
        btns.clear();
        btns.add(new Btn(() -> "Одиночная игра", () -> minecraft.gui.setScreen(new SelectWorldScreen(this))));
        btns.add(new Btn(() -> "Сетевая игра", () -> minecraft.gui.setScreen(new JoinMultiplayerScreen(this))));
        btns.add(new Btn(() -> "Настройки", () -> minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options, true))));
        btns.add(new Btn(() -> "LabyLite", () -> minecraft.gui.setScreen(new SettingsScreen(this))));
        btns.add(new Btn(() -> "Выход", () -> minecraft.stop()));
        int cx = width / 2, y0 = height / 2 - 14, bw = 200, small = (bw - 8) / 3;
        place(btns.get(0), cx - bw / 2, y0, bw, 26);
        place(btns.get(1), cx - bw / 2, y0 + 30, bw, 26);
        place(btns.get(2), cx - bw / 2, y0 + 62, small, 22);
        place(btns.get(3), cx - bw / 2 + small + 4, y0 + 62, small, 22);
        place(btns.get(4), cx - bw / 2 + (small + 4) * 2, y0 + 62, small, 22);
    }

    private static void place(Btn b, int x, int y, int w, int h) { b.x = x; b.y = y; b.w = w; b.h = h; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        long t = System.currentTimeMillis();
        // фон
        if (bgW > 0) {
            float pan = 0.5f + 0.5f * (float) Math.sin((t - opened) / 12000.0);
            Gfx.blitCover(g, BG, bgW, bgH, width, height, pan);
            Gfx.fill(g, 0, 0, width, height, 0x66000000);
        } else {
            for (int y = 0; y < height; y += 4) {
                Gfx.fill(g, 0, y, width, y + 4, Gfx.lerp(0xFF0E1F17, 0xFF05080A, (float) y / height));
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
            Gfx.fill(g, px, py, px + sz, py + sz, (a << 24) | 0x7CFFB0);
        }
        // логотип
        String logo = "LABYLITE";
        float ls = 4f;
        int total = 0;
        for (char ch : logo.toCharArray()) total += Gfx.width(String.valueOf(ch)) + 1;
        Gfx.push(g, width / 2f - total * ls / 2f, height / 2f - 84, ls);
        int ax = 0;
        for (int i = 0; i < logo.length(); i++) {
            String s = String.valueOf(logo.charAt(i));
            int col = Gfx.lerp(0xFF3CD07A, 0xFFB6FFD6, (float) (0.5 + 0.5 * Math.sin(t / 700.0 + i * 0.6)));
            Gfx.text(g, s, ax, 0, col, true);
            ax += Gfx.width(s) + 1;
        }
        Gfx.pop(g);
        Gfx.centered(g, "Fabric edition", width / 2, height / 2 - 40, 0xFFBFC7C2, true);

        for (Btn b : btns) b.render(g, mx, my);

        // подвал
        String mcv = FabricLoader.getInstance().getModContainer("minecraft")
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
        Gfx.text(g, "Minecraft " + mcv + " | Fabric | LabyLite", 6, height - 12, 0xFFB8B8B8, true);
        String user = minecraft.getUser().getName();
        Gfx.text(g, user, width - 6 - Gfx.width(user), height - 12, 0xFFFFFFFF, true);
        String clock = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        Gfx.text(g, clock, width - 6 - Gfx.width(clock), 6, 0xFFFFFFFF, true);
    }

    private static double frac(double d) { return d - Math.floor(d); }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean dbl) {
        if (event.button() == 0) for (Btn b : btns) if (b.click(event.x(), event.y())) return true;
        return super.mouseClicked(event, dbl);
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
