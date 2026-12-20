package ru.labylite.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import ru.labylite.Config;
import ru.labylite.Gfx;
import ru.labylite.Notify;

import java.util.ArrayList;
import java.util.List;

/** Быстрая панель (клавиша K): главные переключатели без захода в большое меню */
public class QuickPanelScreen extends Screen {
    private final Screen parent;
    private final List<Btn> btns = new ArrayList<>();
    private final long opened = System.currentTimeMillis();

    public QuickPanelScreen(Screen parent) {
        super(Component.literal("Быстрая панель"));
        this.parent = parent;
    }

    private void tog(String label, java.util.function.BooleanSupplier on, Runnable flip) {
        btns.add(new Btn(() -> label, on, () -> { flip.run(); Config.save(); }));
    }

    @Override
    protected void init() {
        btns.clear();
        Config c = Config.I;
        tog("Безопасный режим", () -> c.safeMode, () -> {
            c.safeMode = !c.safeMode;
            Notify.push(c.safeMode ? "Безопасный режим ВКЛ: компас, метки, друзья и фуллбрайт скрыты" : "Безопасный режим выключен");
        });
        tog("HUD", () -> c.hud, () -> c.hud = !c.hud);
        tog("Компас", () -> c.compass, () -> c.compass = !c.compass);
        tog("Метки на экране", () -> c.wpShow, () -> c.wpShow = !c.wpShow);
        tog("Фуллбрайт", () -> c.fullbright, () -> c.fullbright = !c.fullbright);
        tog("Авто-спринт", () -> c.toggleSprint, () -> c.toggleSprint = !c.toggleSprint);
        tog("Пинг в табе", () -> c.tabPing, () -> c.tabPing = !c.tabPing);
        tog("Звуки", () -> c.sounds, () -> c.sounds = !c.sounds);
        btns.add(new Btn(() -> "Список меток (J)", () -> minecraft.gui.setScreen(new WaypointsScreen(this)))
                .icon(Items.ENDER_EYE, false));
        btns.add(new Btn(() -> "Все настройки", () -> minecraft.gui.setScreen(new SettingsScreen(this)))
                .icon(Items.NETHER_STAR, false));
    }

    private int pw() { return Math.min(width - 16, 300); }
    private int rows() { return (btns.size() + 1) / 2; }
    private int ph() { return 40 + rows() * 24 + 8; }
    private int px() { return (width - pw()) / 2; }
    private int py() { return (height - ph()) / 2; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        float e = Gfx.ease((System.currentTimeMillis() - opened) / 180.0);
        Gfx.fill(g, 0, 0, width, height, (int) (0x90 * e) << 24);
        Gfx.window(g, px(), py(), pw(), ph());
        Gfx.text(g, "Быстрая панель", px() + 12, py() + 11, Gfx.accent(), true);
        Gfx.text(g, Config.I.safeMode ? "безопасный режим" : "", px() + pw() - 12 - Gfx.width("безопасный режим"), py() + 11, Gfx.WARN, false);
        int bw = (pw() - 30) / 2;
        for (int i = 0; i < btns.size(); i++) {
            Btn b = btns.get(i);
            b.w = bw; b.h = 20;
            b.x = px() + 10 + (i % 2) * (bw + 10);
            b.y = py() + 30 + (i / 2) * 24;
            b.render(g, mx, my);
        }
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
