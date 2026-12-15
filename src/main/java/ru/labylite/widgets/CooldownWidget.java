package ru.labylite.widgets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import ru.labylite.Config;
import ru.labylite.Gfx;
import ru.labylite.Notify;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Предметы на перезарядке: иконка, целые секунды и плавная полоска. */
public class CooldownWidget extends Widget {
    private static class Track { float startPct; long start; float total; }
    private final Map<Item, Track> tracks = new HashMap<>();

    public CooldownWidget() { super("cooldowns", "Кулдауны предметов", true, 0.5f, 0.6f); }

    @Override
    public void render(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Config c = Config.I;
        List<ItemStack> stacks = new ArrayList<>();
        List<String> texts = new ArrayList<>();
        List<Float> pcts = new ArrayList<>();
        Set<Item> seen = new HashSet<>();
        var inv = mc.player.getInventory();
        long now = System.nanoTime();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty() || !seen.add(st.getItem())) continue;
            float pct = mc.player.getCooldowns().getCooldownPercent(st, 0f);
            if (pct <= 0f) {
                if (tracks.remove(st.getItem()) != null) Notify.push("Готово: " + st.getHoverName().getString());
                continue;
            }
            Track tr = tracks.computeIfAbsent(st.getItem(), k -> new Track());
            if (tr.start == 0) { tr.startPct = pct; tr.start = now; }
            // полная длительность = прошедшее время / доля, на которую упал процент; округляем до 0,25 с
            float drop = tr.startPct - pct;
            if (drop >= 0.05f) {
                float elapsed = (now - tr.start) / 1e9f;
                tr.total = Math.round(elapsed / drop * 4f) / 4f;
            }
            stacks.add(st);
            pcts.add(pct);
            // только целые секунды, округляем вверх: 3с, 2с, 1с
            texts.add(tr.total > 0 ? ((int) Math.ceil(pct * tr.total)) + "с" : "...");
        }
        tracks.keySet().removeIf(k -> !seen.contains(k));

        boolean cp = c.compact;
        int row = cp ? 16 : 18;
        if (stacks.isEmpty()) {
            if (preview) {
                w = 70; h = 14;
                Gfx.rounded(g, x, y, w, h, Gfx.plate());
                Gfx.text(g, "Кулдауны", x + 3, y + 3, 0xFFFFFFFF, c.shadow);
            } else { w = 0; h = 0; }
            return;
        }
        int maxW = 0;
        for (String s : texts) maxW = Math.max(maxW, Gfx.width(s));
        w = row + 4 + maxW + 6;
        h = stacks.size() * row;
        for (int i = 0; i < stacks.size(); i++) {
            int ry = y + i * row;
            if (c.panel) Gfx.rounded(g, x, ry, w, row - 1, Gfx.plate());
            Gfx.item(g, stacks.get(i), x + 1, ry + (row - 16) / 2);
            Gfx.text(g, texts.get(i), x + row + 3, ry + (row - 8) / 2 - 1, Gfx.widgetColor(cfg().color, 0xFFFFFF55), c.shadow);
            // полоска оставшегося времени
            int barW = Math.round((w - 4) * pcts.get(i));
            Gfx.fill(g, x + 2, ry + row - 3, x + 2 + barW, ry + row - 2, Gfx.accent());
        }
    }
}
