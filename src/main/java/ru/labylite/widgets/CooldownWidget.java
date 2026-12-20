package ru.labylite.widgets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import ru.labylite.Compat;
import ru.labylite.Config;
import ru.labylite.Gfx;
import ru.labylite.Notify;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Кулдауны предметов: «пилюли» с иконкой, цветной заливкой, тающей по мере готовности, секундами,
 * плавным появлением и зелёной вспышкой «Готов» когда перезарядка закончилась.
 */
public class CooldownWidget extends Widget {
    private static class Track { float startPct; long start; float total; long appeared = System.currentTimeMillis(); }
    private static class Flash { ItemStack st; long until; }
    private static final long FLASH = 900;
    private final Map<Item, Track> tracks = new HashMap<>();
    private final Map<Item, Flash> flashes = new HashMap<>();

    public CooldownWidget() { super("cooldowns", "Кулдауны предметов", true, 0.5f, 0.6f); }

    private static final class Entry { ItemStack st; String text; float pct; float appear; boolean flash; }

    @Override
    public void render(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Config c = Config.I;
        List<Entry> entries = new ArrayList<>();
        Set<Item> seen = new HashSet<>();
        var inv = mc.player.getInventory();
        long now = System.nanoTime(), ms = System.currentTimeMillis();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty() || !seen.add(st.getItem())) continue;
            float pct = mc.player.getCooldowns().getCooldownPercent(st, 0f);
            if (pct <= 0f) {
                if (tracks.remove(st.getItem()) != null) {
                    Notify.push("Готово: " + st.getHoverName().getString());
                    Compat.beep("EXPERIENCE_ORB_PICKUP", 1.6f);
                    Flash f = new Flash(); f.st = st.copy(); f.until = ms + FLASH;
                    flashes.put(st.getItem(), f);
                }
                continue;
            }
            flashes.remove(st.getItem());
            Track tr = tracks.computeIfAbsent(st.getItem(), k -> new Track());
            if (tr.start == 0) { tr.startPct = pct; tr.start = now; }
            // полная длительность = прошедшее время / доля, на которую упал процент; округляем до 0,25 с
            float drop = tr.startPct - pct;
            if (drop >= 0.05f) {
                float elapsed = (now - tr.start) / 1e9f;
                tr.total = Math.round(elapsed / drop * 4f) / 4f;
            }
            Entry e = new Entry();
            e.st = st; e.pct = pct;
            e.text = tr.total > 0 ? ((int) Math.ceil(pct * tr.total)) + "с" : "...";
            e.appear = Gfx.ease((ms - tr.appeared) / 220.0);
            entries.add(e);
        }
        tracks.keySet().removeIf(k -> !seen.contains(k));
        for (Iterator<Map.Entry<Item, Flash>> it = flashes.entrySet().iterator(); it.hasNext(); ) {
            Flash f = it.next().getValue();
            if (f.until <= ms) { it.remove(); continue; }
            Entry e = new Entry();
            e.st = f.st; e.text = "Готов"; e.pct = 0; e.flash = true; e.appear = Math.min(1f, (f.until - ms) / 300f);
            entries.add(e);
        }

        int row = c.compact ? 20 : 22;
        if (entries.isEmpty()) {
            if (preview) {
                w = 74; h = 18;
                Gfx.rounded(g, x, y, w, h, Gfx.plate());
                Gfx.text(g, "Кулдауны", x + 6, y + 5, 0xFFFFFFFF, c.shadow);
            } else { w = 0; h = 0; }
            return;
        }
        int maxW = Gfx.width("Готов");
        for (Entry e : entries) maxW = Math.max(maxW, Gfx.width(e.text));
        w = 26 + maxW + 8;
        h = entries.size() * row - 2;
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            int ry = y + i * row, rh = row - 2;
            int fadeA = Math.max(8, (int) (255 * e.appear));
            int dx = (int) ((1 - e.appear) * -10);
            int rx = x + dx;
            int bg = e.flash ? Gfx.lerpA(Gfx.plate(), 0xE02E9E5A, 0.85f) : Gfx.plate();
            Gfx.rrect(g, rx, ry, w, rh, 3, (bg & 0xFFFFFF) | (Math.min(bg >>> 24, fadeA) << 24));
            if (!e.flash) {
                // заливка тает слева направо: чем меньше осталось, тем она короче и зеленее
                int fw = Math.round((w - 2) * e.pct);
                if (fw > 1) {
                    int col = Gfx.lerp(0xFF4CE08A, 0xFFFF6A55, e.pct);
                    Gfx.rrect(g, rx + 1, ry + 1, Math.max(2, fw), rh - 2, 2, Gfx.alpha(col, 0x55));
                    Gfx.fill(g, rx + 1, ry + rh - 2, rx + 1 + Math.max(2, fw), ry + rh - 1, Gfx.alpha(col, 0xCC));
                }
            }
            // иконка: сверху тёмная «шторка», которая поднимается по мере готовности
            Gfx.item(g, e.st, rx + 3, ry + (rh - 16) / 2);
            if (!e.flash && e.pct > 0) {
                int cover = Math.round(16 * e.pct);
                Gfx.fill(g, rx + 3, ry + (rh - 16) / 2, rx + 19, ry + (rh - 16) / 2 + cover, 0x77000000);
            }
            int tcol = e.flash ? 0xFFFFFFFF : Gfx.widgetColor(cfg().color, Gfx.lerp(0xFFFFFFFF, 0xFFFFE08A, e.pct));
            Gfx.text(g, e.text, rx + 24, ry + (rh - 8) / 2, (tcol & 0xFFFFFF) | (fadeA << 24), c.shadow);
        }
    }
}
