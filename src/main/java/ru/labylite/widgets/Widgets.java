package ru.labylite.widgets;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import ru.labylite.Config;
import ru.labylite.Gfx;
import ru.labylite.Stats;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Widgets {
    public static final List<Widget> ALL = new ArrayList<>();
    private static final int GREEN = 0xFF55FF55, YELLOW = 0xFFFFFF55, RED = 0xFFFF5555, WHITE = 0xFFFFFFFF, AQUA = 0xFF55FFFF;
    private static final String[] DIRS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private static Minecraft mc() { return Minecraft.getInstance(); }

    static int ping() {
        Minecraft m = mc();
        if (m.getConnection() == null || m.player == null) return -1;
        PlayerInfo pi = m.getConnection().getPlayerInfo(m.player.getUUID());
        return pi == null ? -1 : pi.getLatency();
    }

    private static int count(Item item) {
        var p = mc().player;
        if (p == null) return 0;
        int n = 0;
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.is(item)) n += st.getCount();
        }
        return n;
    }

    static {
        // --- левая колонка ---
        ALL.add(new TextWidget("fps", "FPS", "FPS", true, 0.01f, 0.01f,
                () -> Integer.toString(mc().getFps()),
                () -> { int f = mc().getFps(); return f >= 60 ? GREEN : f >= 30 ? YELLOW : RED; }));

        ALL.add(new TextWidget("fpsstat", "FPS мин/ср за 10с", "FPS 10с", false, 0.01f, 0.97f,
                () -> Stats.fpsMin() + " / " + Stats.fpsAvg(),
                () -> Stats.fpsMin() >= 60 ? GREEN : Stats.fpsMin() >= 30 ? YELLOW : RED));

        ALL.add(new TextWidget("ping", "Пинг (Ping)", "Ping", true, 0.01f, 0.07f,
                () -> {
                    if (mc().getSingleplayerServer() != null) return "SP";
                    int p = ping();
                    return p < 0 ? "?" : p + " ms";
                },
                () -> { int p = ping(); return p < 0 ? WHITE : p < 80 ? GREEN : p < 150 ? YELLOW : RED; }));

        ALL.add(new TextWidget("cps", "CPS", "CPS", true, 0.01f, 0.13f,
                () -> Stats.cpsL() + " | " + Stats.cpsR(), () -> WHITE));

        ALL.add(new TextWidget("coords", "Координаты (XYZ)", "XYZ", true, 0.01f, 0.19f,
                () -> {
                    var p = mc().player;
                    return p == null ? "-" : String.format(Locale.ROOT, "%.1f %.1f %.1f", p.getX(), p.getY(), p.getZ());
                }, () -> WHITE));

        ALL.add(new TextWidget("direction", "Направление", "Facing", true, 0.01f, 0.25f,
                () -> {
                    var p = mc().player;
                    if (p == null) return "-";
                    float yaw = Mth.wrapDegrees(p.getYRot());
                    int idx = ((int) Math.floor((yaw + 180f) / 45f + 0.5f)) % 8;
                    return DIRS[idx] + " (" + (int) yaw + ")";
                }, () -> AQUA));

        ALL.add(new TextWidget("speed", "Скорость", "Speed", false, 0.01f, 0.31f,
                () -> String.format(Locale.ROOT, "%.2f b/s", Stats.speed), () -> WHITE));

        ALL.add(new TextWidget("sprint", "Статус спринта", "Sprint", false, 0.01f, 0.37f,
                () -> {
                    var p = mc().player;
                    if (!Config.I.toggleSprint) return "Hold";
                    return p != null && p.isSprinting() ? "Toggled ON" : "Toggled";
                }, () -> GREEN));

        // --- правая колонка ---
        ALL.add(new TextWidget("clock", "Часы", "Time", true, 1.0f, 0.01f,
                () -> LocalTime.now().format(TIME), () -> WHITE));

        ALL.add(new TextWidget("memory", "Память (RAM)", "RAM", true, 1.0f, 0.07f,
                () -> {
                    Runtime r = Runtime.getRuntime();
                    long used = (r.totalMemory() - r.freeMemory()) >> 20, max = r.maxMemory() >> 20;
                    return used + "/" + max + " MB";
                },
                () -> {
                    Runtime r = Runtime.getRuntime();
                    double f = (double) (r.totalMemory() - r.freeMemory()) / r.maxMemory();
                    return f < 0.6 ? GREEN : f < 0.85 ? YELLOW : RED;
                }));

        ALL.add(new TextWidget("days", "Дни в мире", "Days", false, 1.0f, 0.13f,
                () -> mc().level == null ? "-" : Long.toString(mc().level.getGameTime() / 24000L), () -> WHITE));

        ALL.add(new TextWidget("server", "Сервер (IP)", "IP", false, 1.0f, 0.19f,
                () -> mc().getCurrentServer() != null ? mc().getCurrentServer().ip : "Singleplayer", () -> WHITE));

        ALL.add(new TextWidget("players", "Игроков онлайн", "Players", false, 1.0f, 0.25f,
                () -> mc().getConnection() == null ? "-" : Integer.toString(mc().getConnection().getOnlinePlayers().size()),
                () -> WHITE));

        ALL.add(new TextWidget("held", "Предмет в руке", "Item", false, 0.01f, 0.43f,
                () -> {
                    var p = mc().player;
                    if (p == null || p.getMainHandItem().isEmpty()) return "-";
                    return p.getMainHandItem().getHoverName().getString();
                }, () -> WHITE));

        ALL.add(new TextWidget("items", "Счётчик расходников", "T/G/P", false, 0.01f, 0.49f,
                () -> count(Items.TOTEM_OF_UNDYING) + " / " + count(Items.GOLDEN_APPLE) + " / " + count(Items.ENDER_PEARL),
                () -> WHITE));

        ALL.add(new TextWidget("combo", "Комбо (удары подряд)", "Combo", false, 0.01f, 0.55f,
                () -> Integer.toString(Stats.combo),
                () -> Stats.combo >= 5 ? 0xFFFF5555 : Stats.combo >= 2 ? 0xFFFFFF55 : 0xFFFFFFFF));

        ALL.add(new TextWidget("reach", "Дистанция до цели", "Reach", false, 0.01f, 0.61f,
                () -> {
                    Minecraft m = mc();
                    if (m.player == null || !(m.hitResult instanceof EntityHitResult)) return "-";
                    double d = m.hitResult.getLocation().distanceTo(m.player.getEyePosition());
                    return String.format(Locale.ROOT, "%.2f", d);
                }, () -> WHITE));

        ALL.add(new TextWidget("durability", "Прочность в руке", "Dur", false, 0.01f, 0.67f,
                () -> {
                    var p = mc().player;
                    if (p == null) return "-";
                    ItemStack st = p.getMainHandItem();
                    if (st.isEmpty() || !st.isDamageableItem()) return "-";
                    return (st.getMaxDamage() - st.getDamageValue()) + "/" + st.getMaxDamage();
                },
                () -> {
                    var p = mc().player;
                    if (p == null) return WHITE;
                    ItemStack st = p.getMainHandItem();
                    if (st.isEmpty() || !st.isDamageableItem()) return WHITE;
                    return Gfx.lerp(0xFFFF5555, 0xFF55FF55, 1f - (float) st.getDamageValue() / Math.max(1, st.getMaxDamage()));
                }));

        ALL.add(new GraphWidget("fpsgraph", "График FPS", false, 0.01f, 0.75f));
        ALL.add(new GraphWidget("pinggraph", "График пинга", true, 0.01f, 0.87f));

        ALL.add(new TextWidget("death", "Координаты смерти", "Смерть", true, 0.01f, 0.79f,
                () -> {
                    var p = mc().player;
                    if (p == null) return "-";
                    var o = p.getLastDeathLocation();
                    if (o.isEmpty()) return "нет";
                    var gp = o.get();
                    var bp = gp.pos();
                    String d = String.valueOf(gp.dimension());
                    String dim = d.contains("nether") ? "Незер" : d.contains("the_end") ? "Энд" : "Мир";
                    String s = bp.getX() + " " + bp.getY() + " " + bp.getZ() + " " + dim;
                    if (mc().level != null && mc().level.dimension().equals(gp.dimension())) {
                        int dist = (int) Math.sqrt(p.distanceToSqr(bp.getX() + 0.5, bp.getY(), bp.getZ() + 0.5));
                        s += " (" + dist + " м)";
                    }
                    return s;
                }, () -> WHITE));

        ALL.add(new TextWidget("session", "Время сессии", "Сессия", false, 1.0f, 0.37f,
                () -> {
                    if (Stats.sessionStart == 0) return "0:00:00";
                    long sec = (System.currentTimeMillis() - Stats.sessionStart) / 1000;
                    return String.format(Locale.ROOT, "%d:%02d:%02d", sec / 3600, (sec / 60) % 60, sec % 60);
                }, () -> WHITE));

        ALL.add(new TextWidget("sessionstats", "Итоги сессии", "Итоги", false, 1.0f, 0.43f,
                () -> Stats.deaths + " смерт. | " + (int) Stats.distance + " бл.", () -> 0xFFFFFFFF));
        ALL.add(new PlayersPingWidget());
        ALL.add(new CooldownWidget());
        ALL.add(new InventoryWidget());

        // --- особые ---
        ALL.add(new PotionWidget());
        ALL.add(new KeystrokesWidget());
        ALL.add(new ArmorWidget());
    }

    public static void init() { /* форсирует загрузку static-блока */ }
}
