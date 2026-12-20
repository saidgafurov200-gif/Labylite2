package ru.labylite.widgets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.effect.MobEffectInstance;
import ru.labylite.Config;
import ru.labylite.Gfx;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Эффекты зелий: «пилюли» с цветом эффекта, уровнем (римскими цифрами), таймером и полоской оставшегося времени.
 * Когда осталось меньше 10 секунд, таймер краснеет и мигает.
 */
public class PotionWidget extends Widget {
    private static final int ROW = 17;
    private final Map<Object, Integer> maxDur = new HashMap<>();

    public PotionWidget() { super("effects", "Эффекты зелий", true, 1.0f, 0.32f); }

    private static final class L { String name, time; int color, dur, max; float pct; boolean soon; }

    private static String roman(int n) {
        String[] r = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return n >= 0 && n < r.length ? r[n] : Integer.toString(n);
    }

    @Override
    public void render(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Config c = Config.I;
        List<L> lines = new ArrayList<>();
        Map<Object, Integer> seen = new HashMap<>();
        for (MobEffectInstance e : mc.player.getActiveEffects()) {
            if (!e.isVisible()) continue; // скрытые (например наш фуллбрайт) не показываем
            L l = new L();
            l.name = e.getEffect().value().getDisplayName().getString() + " " + roman(e.getAmplifier() + 1);
            try { l.color = 0xFF000000 | e.getEffect().value().getColor(); } catch (Throwable t) { l.color = Gfx.accent(); }
            if (e.isInfiniteDuration()) { l.time = "∞"; l.pct = 1f; }
            else {
                int s = e.getDuration() / 20;
                l.time = (s / 60) + ":" + String.format("%02d", s % 60);
                Object key = e.getEffect();
                int max = Math.max(maxDur.getOrDefault(key, 0), e.getDuration());
                if (e.getDuration() > maxDur.getOrDefault(key, 0)) max = e.getDuration(); // эффект продлили - начинаем заново
                seen.put(key, max);
                l.pct = Math.min(1f, e.getDuration() / (float) Math.max(1, max));
                l.soon = s < 10;
            }
            lines.add(l);
        }
        maxDur.clear();
        maxDur.putAll(seen);
        if (lines.isEmpty()) {
            if (preview) {
                L l = new L(); l.name = "Эффекты зелий"; l.time = ""; l.color = Gfx.accent(); l.pct = 1f; lines.add(l);
            } else { w = 0; h = 0; return; }
        }
        int nameW = 0, timeW = 0;
        for (L l : lines) { nameW = Math.max(nameW, Gfx.width(l.name)); timeW = Math.max(timeW, Gfx.width(l.time)); }
        w = 8 + nameW + (timeW > 0 ? 10 + timeW : 0) + 4;
        h = lines.size() * ROW - 2;
        long ms = System.currentTimeMillis();
        for (int i = 0; i < lines.size(); i++) {
            L l = lines.get(i);
            int ry = y + i * ROW, rh = ROW - 2;
            if (c.panel) Gfx.rrect(g, x, ry, w, rh, 3, Gfx.plate());
            Gfx.rrect(g, x + 2, ry + 3, 3, rh - 6, 1, l.color);                       // цвет эффекта
            int tcol = c.rainbow ? Gfx.rainbow(i * 0.08f) : Gfx.widgetColor(cfg().color, 0xFFFFFFFF);
            Gfx.text(g, l.name, x + 9, ry + 3, tcol, c.shadow);
            if (!l.time.isEmpty()) {
                int a = l.soon ? (int) (150 + 105 * Math.abs(Math.sin(ms / 220.0))) : 255;
                int col = l.soon ? 0xFFFF6B6B : 0xFFBFBFCC;
                Gfx.text(g, l.time, x + w - 4 - Gfx.width(l.time), ry + 3, (a << 24) | (col & 0xFFFFFF), c.shadow);
            }
            // полоска оставшегося времени
            int bw = Math.max(1, Math.round((w - 12) * l.pct));
            Gfx.fill(g, x + 8, ry + rh - 3, x + w - 4, ry + rh - 2, 0x28FFFFFF);
            Gfx.fill(g, x + 8, ry + rh - 3, x + 8 + bw, ry + rh - 2, Gfx.alpha(l.color, 0xE0));
        }
    }
}
