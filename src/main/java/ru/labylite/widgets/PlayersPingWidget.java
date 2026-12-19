package ru.labylite.widgets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import ru.labylite.Compat;
import ru.labylite.Config;
import ru.labylite.Gfx;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Пинг всех игроков на сервере цифрами: список по возрастанию пинга, цвет по качеству связи */
public class PlayersPingWidget extends Widget {
    private static final int MAX = 12, ROW = 11;
    private List<String[]> cache = new ArrayList<>();
    private long last;

    public PlayersPingWidget() { super("pingall", "Пинг всех игроков", false, 1.0f, 0.5f); }

    @Override
    public void render(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        Config c = Config.I;
        long now = System.currentTimeMillis();
        if (now - last > 500 && mc.getConnection() != null) {
            last = now;
            List<PlayerInfo> all = new ArrayList<>(mc.getConnection().getOnlinePlayers());
            all.sort(Comparator.comparingInt(PlayerInfo::getLatency));
            List<String[]> l = new ArrayList<>();
            for (PlayerInfo pi : all) {
                if (l.size() >= MAX) break;
                l.add(new String[]{Compat.profileName(pi), Integer.toString(pi.getLatency())});
            }
            cache = l;
        }
        if (cache.isEmpty()) {
            if (preview) { w = 84; h = 15; Gfx.rounded(g, x, y, w, h, Gfx.plate()); Gfx.text(g, "Пинг игроков", x + 5, y + 4, 0xFFFFFFFF, c.shadow); }
            else { w = 0; h = 0; }
            return;
        }
        int nameW = 0, pingW = 0;
        for (String[] r : cache) { nameW = Math.max(nameW, Gfx.width(r[0])); pingW = Math.max(pingW, Gfx.width(r[1])); }
        w = nameW + pingW + 16;
        h = cache.size() * ROW + 4;
        if (c.panel) Gfx.rounded(g, x, y, w, h, Gfx.plate());
        for (int i = 0; i < cache.size(); i++) {
            String[] r = cache.get(i);
            int p = 0;
            try { p = Integer.parseInt(r[1]); } catch (NumberFormatException ignored) { }
            int col = p <= 0 ? 0xFF9A9AA8 : p < 80 ? 0xFF55E08A : p < 150 ? 0xFFFFD25A : 0xFFFF6B6B;
            int ry = y + 3 + i * ROW;
            Gfx.text(g, r[0], x + 5, ry, c.rainbow ? Gfx.rainbow(i * 0.07f) : 0xFFE4E4EC, c.shadow);
            Gfx.text(g, r[1], x + w - 5 - Gfx.width(r[1]), ry, col, c.shadow);
        }
    }
}
