package ru.labylite;

import net.minecraft.client.Minecraft;

import java.util.ArrayDeque;

/** CPS, скорость и прочая статистика */
public final class Stats {
    private static final ArrayDeque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean lastL, lastR;
    public static double speed;
    public static int combo;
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
        if (mc.player == null) { hasPos = false; speed = 0; return; }
        double x = mc.player.getX(), z = mc.player.getZ();
        if (hasPos) speed = Math.sqrt((x - lx) * (x - lx) + (z - lz) * (z - lz)) * 20.0;
        lx = x; lz = z; hasPos = true;
    }
}
