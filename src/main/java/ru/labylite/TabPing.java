package ru.labylite;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.PlayerTeam;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Таб: пинг цифрами рядом с ником и зелёная отметка у друзей.
 * Клиентская подмена отображаемого имени; оригинал (префиксы, цвета команд сервера) запоминается и возвращается при выключении.
 */
public final class TabPing {
    private static final class Mark { Component original; Component mine; String sig = ""; }
    private static final Map<PlayerInfo, Mark> MARKS = new WeakHashMap<>();
    private static int ticks;
    private static boolean wasOn;

    public static void tick(Minecraft mc) {
        if (mc.getConnection() == null) { MARKS.clear(); return; }
        boolean on = Config.I.tabPing || !Config.I.friends.isEmpty();
        if (!on && !wasOn) return;
        if (++ticks % 10 != 0 && on == wasOn) return;
        wasOn = on;
        for (PlayerInfo pi : mc.getConnection().getOnlinePlayers()) {
            try {
                if (on) apply(pi); else restore(pi);
            } catch (Throwable ignored) { }
        }
        if (!on) MARKS.clear();
    }

    private static void apply(PlayerInfo pi) {
        Mark m = MARKS.computeIfAbsent(pi, k -> new Mark());
        Component cur = pi.getTabListDisplayName();
        if (cur != m.mine || m.mine == null) m.original = cur; // сервер сам поменял имя - берём его за основу
        String name = Compat.profileName(pi);
        boolean friend = !Config.I.safeMode && Friends.is(name);
        int ping = Config.I.tabPing ? pi.getLatency() : 0;
        String sig = ping + "|" + friend;
        if (m.mine != null && cur == m.mine && sig.equals(m.sig)) return;
        m.sig = sig;
        if (ping <= 0 && !friend) {
            m.mine = null;
            pi.setTabListDisplayName(m.original);
            return;
        }
        Component base = m.original != null ? m.original
                : PlayerTeam.formatNameForTeam(pi.getTeam(), Component.literal(name));
        var c = Component.empty();
        if (friend) c.append(Component.literal("* ").withStyle(ChatFormatting.GREEN));
        c.append(base);
        if (ping > 0) {
            ChatFormatting col = ping < 80 ? ChatFormatting.GREEN : ping < 150 ? ChatFormatting.YELLOW : ChatFormatting.RED;
            c.append(Component.literal(" " + ping + "ms").withStyle(col));
        }
        m.mine = c;
        pi.setTabListDisplayName(c);
    }

    private static void restore(PlayerInfo pi) {
        Mark m = MARKS.get(pi);
        if (m != null && m.mine != null && pi.getTabListDisplayName() == m.mine) pi.setTabListDisplayName(m.original);
    }
}
