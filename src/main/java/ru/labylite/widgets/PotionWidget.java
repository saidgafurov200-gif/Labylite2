package ru.labylite.widgets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.effect.MobEffectInstance;
import ru.labylite.Config;
import ru.labylite.Gfx;

import java.util.ArrayList;
import java.util.List;

/** Список активных эффектов зелий с таймером */
public class PotionWidget extends Widget {
    private static final int ROW = 12;

    public PotionWidget() { super("effects", "Эффекты зелий", true, 1.0f, 0.32f); }

    @Override
    public void render(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Config c = Config.I;
        List<String> lines = new ArrayList<>();
        for (MobEffectInstance e : mc.player.getActiveEffects()) {
            if (!e.isVisible()) continue; // скрытые (например наш фуллбрайт) не показываем
            String name = e.getEffect().value().getDisplayName().getString();
            String time;
            if (e.isInfiniteDuration()) time = "∞";
            else { int s = e.getDuration() / 20; time = (s / 60) + ":" + String.format("%02d", s % 60); }
            lines.add(name + " " + (e.getAmplifier() + 1) + "  " + time);
        }
        if (lines.isEmpty()) {
            if (preview) lines.add("Эффекты зелий");
            else { w = 0; h = 0; return; }
        }
        int maxW = 0;
        for (String l : lines) maxW = Math.max(maxW, Gfx.width(l));
        w = maxW + 8;
        h = lines.size() * ROW + 2;
        if (c.panel) Gfx.rounded(g, x, y, w, h, Gfx.plate());
        for (int i = 0; i < lines.size(); i++) {
            int col = c.rainbow ? Gfx.rainbow(i * 0.08f) : Gfx.widgetColor(cfg().color, 0xFFFFFFFF);
            Gfx.text(g, lines.get(i), x + 4, y + 2 + i * ROW, col, c.shadow);
        }
    }
}
