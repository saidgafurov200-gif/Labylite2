package ru.labylite.widgets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import ru.labylite.Config;
import ru.labylite.Gfx;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Предметы на перезарядке (жемчуг, яблоки, щит...) с оставшимися секундами. Игра сама это показывает значком, тут цифры. */
public class CooldownWidget extends Widget {
    private static class Track { float last; long t; float total; }
    private final Map<Item, Track> tracks = new HashMap<>();

    public CooldownWidget() { super("cooldowns", "Кулдауны предметов", true, 0.5f, 0.6f); }

    @Override
    public void render(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Config c = Config.I;
        List<ItemStack> stacks = new ArrayList<>();
        List<String> texts = new ArrayList<>();
        Set<Item> seen = new HashSet<>();
        var inv = mc.player.getInventory();
        long now = System.nanoTime();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty() || !seen.add(st.getItem())) continue;
            float pct = mc.player.getCooldowns().getCooldownPercent(st, 0f);
            if (pct <= 0f) { tracks.remove(st.getItem()); continue; }
            Track tr = tracks.computeIfAbsent(st.getItem(), k -> new Track());
            if (tr.t == 0) { tr.last = pct; tr.t = now; }
            else if (pct != tr.last) {
                // по скорости убывания процента вычисляем полную длительность кулдауна
                float dt = (now - tr.t) / 1e9f;
                if (dt > 0.001f && tr.last > pct) {
                    float tot = 1f / ((tr.last - pct) / dt);
                    tr.total = tr.total == 0 ? tot : tr.total * 0.8f + tot * 0.2f;
                }
                tr.last = pct; tr.t = now;
            }
            stacks.add(st);
            texts.add(tr.total > 0 ? String.format(java.util.Locale.ROOT, "%.1fс", pct * tr.total) : "...");
        }
        tracks.keySet().removeIf(k -> !seen.contains(k));

        if (stacks.isEmpty()) {
            if (preview) {
                w = 90; h = 16;
                Gfx.rounded(g, x, y, w, h, Gfx.plate());
                Gfx.text(g, "Кулдауны", x + 4, y + 4, 0xFFFFFFFF, c.shadow);
            } else { w = 0; h = 0; }
            return;
        }
        int maxW = 0;
        for (String s : texts) maxW = Math.max(maxW, Gfx.width(s));
        w = 22 + maxW + 6;
        h = stacks.size() * 18;
        for (int i = 0; i < stacks.size(); i++) {
            int ry = y + i * 18;
            if (c.panel) Gfx.rounded(g, x, ry, w, 17, Gfx.plate());
            Gfx.item(g, stacks.get(i), x + 1, ry + 1);
            Gfx.text(g, texts.get(i), x + 21, ry + 5, Gfx.widgetColor(cfg().color, 0xFFFFFF55), c.shadow);
        }
    }
}
