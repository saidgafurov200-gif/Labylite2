package ru.labylite;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Метки (точки ивента и т.п.).
 * Пишешь в чат "200 20 200" или "200 20 200 Арена" - сообщение НЕ уходит на сервер, вместо него ставится метка.
 * Две цифры "200 200" = X и Z (высота не важна).
 */
public final class Waypoints {
    public static class WP {
        public String name = "";
        public double x, y, z;
        public boolean hasY = true;
        public String dim = "";
        public long eventAt;   // время ивента (мс), 0 = нет таймера
        public int remStage;   // какие напоминания уже были: 1 - за 5 мин, 2 - за 1 мин, 3 - началось
    }

    public static final int[] COLORS = {0xFFFF5C8A, 0xFF3CD07A, 0xFF3CA0FF, 0xFFFFA83C, 0xFF8B7BFF, 0xFF35D6D0};
    private static final String NUM = "([-+]?\\d+(?:[.,]\\d+)?)";
    private static final Pattern MAIN = Pattern.compile(
            "^\\s*" + NUM + "[\\s,;]+" + NUM + "(?:[\\s,;]+" + NUM + ")?(?:\\s+(\\D.*?|\\d{1,2}:\\d{2}\\b.*?))?\\s*$");
    private static final Pattern ONLY_NUMS = Pattern.compile("^[\\s\\d.,;:/xyzXYZ+\\-]+$");
    private static final Pattern ANY_NUM = Pattern.compile("[-+]?\\d+(?:\\.\\d+)?");
    private static final Pattern TIME = Pattern.compile("(?:^|\\s)([01]?\\d|2[0-3]):([0-5]\\d)(?=\\s|$)");
    private static long lastCheck, lastRem;

    private static Minecraft mc() { return Minecraft.getInstance(); }

    private static double num(String s) { return Double.parseDouble(s.replace(',', '.')); }

    private static String dimNow() {
        var m = mc();
        return m.level == null ? "" : String.valueOf(m.level.dimension());
    }

    /** Разбирает текст вида "200 20 200 название" и добавляет метку. null - если это не координаты. */
    public static WP add(String text) {
        if (text == null) return null;
        String name = "";
        double x, y = 0, z;
        boolean hasY = true;
        Matcher m = MAIN.matcher(text);
        try {
            if (m.matches()) {
                String a = m.group(1), b = m.group(2), c = m.group(3);
                name = m.group(4) == null ? "" : m.group(4).trim();
                if (c != null) { x = num(a); y = num(b); z = num(c); }
                else { x = num(a); z = num(b); hasY = false; }
            } else if (ONLY_NUMS.matcher(text).matches()) { // вставка из F3: "XYZ: 200.1 / 64.0 / -300.5"
                List<Double> n = new ArrayList<>();
                Matcher am = ANY_NUM.matcher(text);
                while (am.find()) n.add(Double.parseDouble(am.group()));
                if (n.size() == 3) { x = n.get(0); y = n.get(1); z = n.get(2); }
                else if (n.size() == 2) { x = n.get(0); z = n.get(1); hasY = false; }
                else return null;
            } else return null;
        } catch (NumberFormatException e) {
            return null;
        }
        WP w = new WP();
        w.x = x; w.y = y; w.z = z; w.hasY = hasY;
        Matcher tm = TIME.matcher(name);
        boolean timed = false;
        if (tm.find()) { // "Арена 20:30" - время ивента, перед ним напомним
            w.eventAt = nextTime(Integer.parseInt(tm.group(1)), Integer.parseInt(tm.group(2)));
            name = (name.substring(0, tm.start()) + " " + name.substring(tm.end())).trim();
            timed = true;
            long left = w.eventAt - System.currentTimeMillis();
            w.remStage = left <= 60_000 ? 2 : left <= 300_000 ? 1 : 0;
        }
        w.name = name.isEmpty() ? (timed ? "Ивент" : "Метка " + (Config.I.waypoints.size() + 1)) : name;
        w.dim = dimNow();
        Config.I.waypoints.add(w);
        Config.save();
        Notify.push("Метка: " + w.name + " (" + fmt(w) + ")");
        return w;
    }

    /** Метка на месте смерти: старая метка «Смерть» заменяется новой */
    public static void addDeath(double x, double y, double z) {
        Config.I.waypoints.removeIf(w -> "Смерть".equals(w.name));
        WP w = new WP();
        w.name = "Смерть"; w.x = x; w.y = y; w.z = z; w.hasY = true; w.dim = dimNow();
        Config.I.waypoints.add(w);
        Config.save();
        Notify.push("Метка смерти поставлена: " + fmt(w));
    }

    /** Ближайшее наступление HH:MM по местному времени (если было недавно - ещё считается сегодняшним) */
    private static long nextTime(int h, int m) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime t = now.withHour(h).withMinute(m).withSecond(0).withNano(0);
        if (t.isBefore(now.minusMinutes(10))) t = t.plusDays(1);
        return t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    /** Расстояние до метки в блоках, -1 если метка в другом измерении */
    public static double distance(WP w) {
        Minecraft m = mc();
        if (m.player == null) return -1;
        if (!w.dim.isEmpty() && !w.dim.equals(dimNow())) return -1;
        double dy = w.hasY ? m.player.getY() - w.y : 0;
        return Math.sqrt(sq(m.player.getX() - w.x) + dy * dy + sq(m.player.getZ() - w.z));
    }

    /** "через 12:30" / "идёт!" / "" если таймера нет */
    public static String countdown(WP w) {
        if (w.eventAt <= 0) return "";
        long left = w.eventAt - System.currentTimeMillis();
        if (left <= 0) return "идёт!";
        long s = left / 1000;
        return s >= 3600 ? (s / 3600) + "ч " + (s % 3600 / 60) + "м" : (s / 60) + ":" + String.format("%02d", s % 60);
    }

    public static String fmt(WP w) {
        return w.hasY ? (int) Math.floor(w.x) + " " + (int) Math.floor(w.y) + " " + (int) Math.floor(w.z)
                : (int) Math.floor(w.x) + " " + (int) Math.floor(w.z);
    }

    public static void remove(WP w) { Config.I.waypoints.remove(w); Config.save(); }
    public static void clear() { Config.I.waypoints.clear(); Config.save(); }

    /** true = сообщение съедено (на сервер не уходит) */
    public static boolean handleChat(String msg) {
        if (!Config.I.wpChat) return false;
        return add(msg) != null;
    }

    /** /wp 200 20 200 [имя], /wp clear, /wp list */
    public static boolean handleCommand(String cmd) {
        String c = cmd.trim();
        String low = c.toLowerCase(Locale.ROOT);
        if (!(low.equals("wp") || low.startsWith("wp "))) return false;
        String arg = c.length() > 2 ? c.substring(2).trim() : "";
        var p = mc().player;
        if (arg.equalsIgnoreCase("clear")) { clear(); Notify.push("Все метки удалены"); return true; }
        if (arg.equalsIgnoreCase("list") || arg.isEmpty()) {
            if (p != null) {
                if (Config.I.waypoints.isEmpty()) Compat.chat("Меток нет. Напиши в чат: 200 20 200");
                for (WP w : Config.I.waypoints) Compat.chat("- " + w.name + ": " + fmt(w));
            }
            return true;
        }
        if (add(arg) == null && p != null) Compat.chat("Не понял координаты. Пример: /wp 200 20 200 Арена");
        return true;
    }

    /** Раз в полсекунды: убирает метку, к которой подошёл вплотную */
    public static void tick(Minecraft m) {
        long nowMs = System.currentTimeMillis();
        if (nowMs - lastRem >= 1000) {
            lastRem = nowMs;
            for (WP w : new ArrayList<>(Config.I.waypoints)) {
                if (w.eventAt <= 0) continue;
                long left = w.eventAt - nowMs;
                if (left <= 300_000 && w.remStage < 1) { w.remStage = 1; Notify.alert(w.name + ": через 5 минут"); Config.save(); }
                if (left <= 60_000 && w.remStage < 2) { w.remStage = 2; Notify.alert(w.name + ": через 1 минуту!"); Config.save(); }
                if (left <= 0 && w.remStage < 3) { w.remStage = 3; Notify.alert(w.name + ": началось!"); Config.save(); }
                if (left < -600_000) { w.eventAt = 0; Config.save(); }
            }
        }
        if (!Config.I.wpAutoRemove || m.player == null || Config.I.waypoints.isEmpty()) return;
        long now = System.currentTimeMillis();
        if (now - lastCheck < 500) return;
        lastCheck = now;
        String dim = dimNow();
        for (WP w : new ArrayList<>(Config.I.waypoints)) {
            if (!w.dim.isEmpty() && !w.dim.equals(dim)) continue;
            double dy = w.hasY ? m.player.getY() - w.y : 0;
            double d = Math.sqrt(sq(m.player.getX() - w.x) + dy * dy + sq(m.player.getZ() - w.z));
            if (d < 3.5) { remove(w); Notify.push("Дошёл до метки: " + w.name); }
        }
    }

    private static double sq(double v) { return v * v; }

    /** Рисует метки поверх экрана: проекция мира -> экран через направление камеры */
    public static void render(GuiGraphicsExtractor g) {
        Minecraft m = mc();
        if (Config.I.safeMode || !Config.I.wpShow || m.player == null || m.level == null || Config.I.waypoints.isEmpty()) return;
        float pt = Compat.partialTick();
        Vec3 eye = m.player.getEyePosition(pt);
        double ex = eye.x(), ey = eye.y(), ez = eye.z();
        double yaw = Math.toRadians(m.player.getViewYRot(pt)), pitch = Math.toRadians(m.player.getViewXRot(pt));
        double sy = Math.sin(yaw), cy = Math.cos(yaw), sp = Math.sin(pitch), cp = Math.cos(pitch);
        double fx = -sy * cp, fy = -sp, fz = cy * cp;      // вперёд
        double rx = -cy, ry = 0, rz = -sy;                  // вправо
        double ux = -sy * sp, uy = cp, uz = cy * sp;        // вверх
        int sw = m.getWindow().getGuiScaledWidth(), sh = m.getWindow().getGuiScaledHeight();
        double tanV = Math.tan(Math.toRadians(m.options.fov().get()) / 2.0), tanH = tanV * sw / (double) sh;
        String dim = dimNow();
        int idx = 0;
        for (WP w : Config.I.waypoints) {
            int col = COLORS[idx++ % COLORS.length];
            if (!w.dim.isEmpty() && !w.dim.equals(dim)) continue;
            double ty = w.hasY ? w.y + 0.5 : ey;
            double dx = w.x - ex, dy = ty - ey, dz = w.z - ez;
            double zc = dx * fx + dy * fy + dz * fz, xc = dx * rx + dy * ry + dz * rz, yc = dx * ux + dy * uy + dz * uz;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            int cx = sw / 2, cyy = sh / 2, margin = 14;
            double px, py;
            boolean on = zc > 0.05;
            if (on) {
                px = cx + xc / zc / tanH * cx;
                py = cyy - yc / zc / tanV * cyy;
                on = px >= margin && px <= sw - margin && py >= margin && py <= sh - margin;
            } else { px = 0; py = 0; }
            if (!on) {
                // за краем экрана: прижимаем маркер к границе в нужную сторону
                double vx = xc, vy = -yc, len = Math.max(1e-6, Math.hypot(vx, vy));
                vx /= len; vy /= len;
                double k = Math.min(Math.abs(vx) < 1e-6 ? 1e9 : (cx - margin) / Math.abs(vx),
                        Math.abs(vy) < 1e-6 ? 1e9 : (cyy - margin) / Math.abs(vy));
                px = cx + vx * k; py = cyy + vy * k;
            }
            marker(g, (int) px, (int) py, col, w.eventAt > 0 ? w.name + " " + countdown(w) : w.name, dist, on, (int) Math.hypot(px - cx, py - cyy));
        }
    }

    private static void marker(GuiGraphicsExtractor g, int x, int y, int col, String name, double dist, boolean visible, int fromCenter) {
        // ромб
        int r = visible ? 5 : 4;
        for (int i = -r; i <= r; i++) {
            int half = r - Math.abs(i);
            Gfx.fill(g, x - half - 1, y + i, x + half + 2, y + i + 1, 0xAA000000);
        }
        for (int i = -r + 1; i <= r - 1; i++) {
            int half = r - 1 - Math.abs(i);
            Gfx.fill(g, x - half, y + i, x + half + 1, y + i + 1, col);
        }
        String d = dist >= 1000 ? String.format(Locale.ROOT, "%.1fкм", dist / 1000) : (int) dist + "м";
        // имя показываем, когда смотришь примерно на метку - чтобы не засорять экран
        boolean near = visible && fromCenter < 110;
        if (near) {
            int a = (int) (255 * Math.min(1.0, (110 - fromCenter) / 50.0));
            if (a > 12) {
                int tw = Gfx.width(name);
                Gfx.text(g, name, x - tw / 2, y - r - 12, (a << 24) | 0xFFFFFF, true);
                Gfx.text(g, d, x - Gfx.width(d) / 2, y + r + 4, (a << 24) | (col & 0xFFFFFF), true);
            }
        } else if (visible) {
            Gfx.text(g, d, x - Gfx.width(d) / 2, y + r + 4, 0xCCFFFFFF, true);
        } else {
            Gfx.text(g, d, x - Gfx.width(d) / 2, y + r + 3, 0xCCFFFFFF, true);
        }
    }

    /** Компас-полоска сверху: деления, N/E/S/W и ромбы меток в нужном направлении */
    public static void renderCompass(GuiGraphicsExtractor g) {
        Minecraft m = mc();
        if (Config.I.safeMode || !Config.I.compass || m.player == null || m.level == null) return;
        float pt = Compat.partialTick();
        float yaw = m.player.getViewYRot(pt);
        int sw = m.getWindow().getGuiScaledWidth();
        int half = 110, cx = sw / 2, y = 5, h = 15;
        Gfx.rrect(g, cx - half - 6, y, half * 2 + 12, h, 4, 0x70101014);
        // деления каждые 15 градусов; направления подписаны (yaw 0 = юг)
        for (int k = 0; k < 24; k++) {
            float rel = Mth.wrapDegrees(k * 15f - yaw);
            if (Math.abs(rel) > 90f) continue;
            int x = cx + Math.round(rel / 90f * half);
            int a = (int) (200 * (1f - Math.abs(rel) / 90f));
            String card = k == 0 ? "S" : k == 6 ? "W" : k == 12 ? "N" : k == 18 ? "E" : null;
            if (card != null) {
                Gfx.centered(g, card, x, y + 4, ((Math.max(40, a)) << 24) | (card.equals("N") ? 0xFF6B6B : 0xFFFFFF), true);
            } else {
                Gfx.fill(g, x, y + 10, x + 1, y + 13, (a / 2 << 24) | 0xFFFFFF);
            }
        }
        // метки
        String dim = dimNow();
        int idx = 0;
        for (WP w : Config.I.waypoints) {
            int col = COLORS[idx++ % COLORS.length];
            if (!w.dim.isEmpty() && !w.dim.equals(dim)) continue;
            double dx = w.x - m.player.getX(), dz = w.z - m.player.getZ();
            float bearing = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float rel = Mth.wrapDegrees(bearing - yaw);
            float clamped = Math.max(-90f, Math.min(90f, rel));
            int x = cx + Math.round(clamped / 90f * half);
            int a = Math.abs(rel) > 90f ? 0x77 : 0xFF;
            for (int i = -3; i <= 3; i++) {
                int hw = 3 - Math.abs(i);
                Gfx.fill(g, x - hw, y + h + 2 + i + 3, x + hw + 1, y + h + 3 + i + 3, (a << 24) | (col & 0xFFFFFF));
            }
        }
        // центральная отметка
        Gfx.fill(g, cx, y + 1, cx + 1, y + 4, Gfx.alpha(Gfx.accent(), 0xFF));
        String deg = (int) ((yaw % 360 + 360 + 180) % 360) + "°";
        Gfx.centered(g, deg, cx, y + h + 1, 0x99FFFFFF, true);
    }
}
