package ru.labylite;

import net.minecraft.client.Minecraft;

import java.util.ArrayDeque;
import java.util.Deque;

/** CPS, скорость и прочая статистика */
public final class Stats {
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean lastL, lastR;
    private static final Deque<long[]> FPS = new ArrayDeque<>(); // {время, fps} за последние 10 с
    public static double speed;
    public static int combo;
    public static long sessionStart;
    public static int deaths;        // смертей за сессию
    public static double distance;   // пройдено блоков за сессию
    private static double dx0, dz0;
    private static boolean dHas;

    /** считает пройденное расстояние по горизонтали (телепорты игнорируются) */
    public static void walk(Minecraft mc) {
        if (mc.player == null) { dHas = false; return; }
        double x = mc.player.getX(), z = mc.player.getZ();
        if (dHas) {
            double d = Math.hypot(x - dx0, z - dz0);
            if (d < 12) distance += d;
        }
        dx0 = x; dz0 = z; dHas = true;
    }
    private static long lastHit;

    /** удар по сущности (вызывается из события атаки) */
    public static void hit() {
        long now = System.currentTimeMillis();
        if (now - lastHit > 3000) combo = 0;
        combo++;
        lastHit = now;
    }
    private static double lx, lz;
    private static boolean hasPos;

    /** вызывать каждый кадр - так ловятся быстрые клики */
    public static void poll(Minecraft mc) {
        long now = System.currentTimeMillis();
        boolean l = mc.mouseHandler.isLeftPressed(), r = mc.mouseHandler.isRightPressed();
        if (l && !lastL) LEFT.add(now);
        if (r && !lastR) RIGHT.add(now);
        lastL = l; lastR = r;
        prune(now);
        FPS.add(new long[]{now, mc.getFps()});
        while (!FPS.isEmpty() && now - FPS.peekFirst()[0] > 10000) FPS.pollFirst();
    }

    public static int fpsMin() {
        long m = Long.MAX_VALUE;
        for (long[] s : FPS) m = Math.min(m, s[1]);
        return FPS.isEmpty() ? 0 : (int) m;
    }

    public static int fpsAvg() {
        if (FPS.isEmpty()) return 0;
        long sum = 0;
        for (long[] s : FPS) sum += s[1];
        return (int) (sum / FPS.size());
    }

    private static void prune(long now) {
        while (!LEFT.isEmpty() && now - LEFT.peekFirst() > 1000) LEFT.pollFirst();
        while (!RIGHT.isEmpty() && now - RIGHT.peekFirst() > 1000) RIGHT.pollFirst();
    }

    public static int cpsL() { prune(System.currentTimeMillis()); return LEFT.size(); }
    public static int cpsR() { prune(System.currentTimeMillis()); return RIGHT.size(); }
    public static boolean leftDown() { return lastL; }
    public static boolean rightDown() { return lastR; }

    /** вызывать каждый тик (20 раз в секунду) */
    public static void tick(Minecraft mc) {
        if (mc.player != null && mc.player.hurtTime == 9) combo = 0; // получили урон - комбо сброшено
        if (combo > 0 && System.currentTimeMillis() - lastHit > 3000) combo = 0;
        if (mc.player == null) { hasPos = false; speed = 0; sessionStart = 0; return; }
        if (sessionStart == 0) sessionStart = System.currentTimeMillis();
        double x = mc.player.getX(), z = mc.player.getZ();
        if (hasPos) speed = Math.sqrt((x - lx) * (x - lx) + (z - lz) * (z - lz)) * 20.0;
        lx = x; lz = z; hasPos = true;
    }
}
