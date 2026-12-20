package ru.labylite;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Всё, где API Minecraft 26.2 мог чуть отличаться, сделано через рефлексию:
 * если что-то названо иначе, мод не падает при сборке, а просто пропускает эту мелочь.
 * Неудачи пишутся в лог один раз.
 */
public final class Compat {
    private static final Map<String, Method> METHODS = new HashMap<>();
    private static final Map<String, Field> FIELDS = new HashMap<>();
    private static final Set<String> WARNED = new HashSet<>();

    private static void warn(String what, Throwable t) {
        if (WARNED.add(what)) System.err.println("[LabyLite] Compat: " + what + " недоступно: " + t);
    }

    // ---------------- методы ----------------

    private static Method findMethod(Class<?> c, String name, Class<?>... params) {
        String key = c.getName() + "#" + name + "/" + params.length;
        if (METHODS.containsKey(key)) return METHODS.get(key);
        Method found = null;
        try {
            found = c.getMethod(name, params);
        } catch (NoSuchMethodException e) {
            for (Class<?> k = c; k != null && found == null; k = k.getSuperclass()) {
                try { found = k.getDeclaredMethod(name, params); } catch (NoSuchMethodException ignored) { }
            }
        }
        if (found != null) { try { found.setAccessible(true); } catch (Throwable ignored) { } }
        METHODS.put(key, found);
        return found;
    }

    private static Object call(Object o, String name, Class<?>[] types, Object... args) {
        try {
            Method m = findMethod(o.getClass(), name, types);
            return m == null ? null : m.invoke(o, args);
        } catch (Throwable t) {
            warn(name, t);
            return null;
        }
    }

    /** Доля текущего тика для плавной анимации (0..1) */
    public static float partialTick() {
        try {
            Minecraft mc = Minecraft.getInstance();
            Object dt = call(mc, "getDeltaTracker", new Class<?>[0]);
            if (dt == null) return 1f;
            Class<?> iface = Class.forName("net.minecraft.client.DeltaTracker");
            Method m = findMethod(iface, "getGameTimeDeltaPartialTick", boolean.class);
            if (m == null) return 1f;
            return (Float) m.invoke(dt, false);
        } catch (Throwable t) {
            warn("partialTick", t);
            return 1f;
        }
    }

    /** Рисует вложенный виджет (EditBox и т.п.), как бы он ни назывался в этой версии */
    public static void renderChild(Object widget, GuiGraphicsExtractor g, int mx, int my, float pt) {
        try {
            Method m = null;
            for (String n : new String[]{"extractRenderState", "render"}) {
                m = findMethod(widget.getClass(), n, GuiGraphicsExtractor.class, int.class, int.class, float.class);
                if (m != null) break;
            }
            if (m != null) m.invoke(widget, g, mx, my, pt);
        } catch (Throwable t) {
            warn("renderChild", t);
        }
    }

    /** Сообщение только для тебя в чат (displayClientMessage убрали в 26.x, поэтому пробуем несколько путей) */
    public static void chat(String text) {
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.network.chat.Component c = net.minecraft.network.chat.Component.literal(text);
        try {
            Object chat = mc.gui == null ? null : call(mc.gui, "getChat", new Class<?>[0]);
            if (chat != null && invokeWithComponent(chat, "addMessage", c, false)) return;
            if (mc.player != null) {
                if (invokeWithComponent(mc.player, "sendSystemMessage", c, false)) return;
                if (invokeWithComponent(mc.player, "displayClientMessage", c, true)) return;
            }
        } catch (Throwable t) {
            warn("chat", t);
        }
        Notify.push(text); // запасной вариант - уведомление на экране
    }

    private static boolean invokeWithComponent(Object o, String name, Object comp, boolean withBool) {
        try {
            for (Method m : o.getClass().getMethods()) {
                if (!m.getName().equals(name)) continue;
                Class<?>[] p = m.getParameterTypes();
                if (p.length == (withBool ? 2 : 1) && p[0].isInstance(comp) && (!withBool || p[1] == boolean.class)) {
                    m.invoke(o, withBool ? new Object[]{comp, false} : new Object[]{comp});
                    return true;
                }
            }
        } catch (Throwable t) {
            warn(name, t);
        }
        return false;
    }

    /** Короткий интерфейсный звук по имени константы из SoundEvents (например NOTE_BLOCK_PLING) */
    public static void beep(String soundField, float pitch) {
        if (!Config.I.sounds) return;
        try {
            Object snd = Class.forName("net.minecraft.sounds.SoundEvents").getField(soundField).get(null);
            for (Method m : SimpleSoundInstance.class.getMethods()) {
                if (!m.getName().equals("forUI") || !java.lang.reflect.Modifier.isStatic(m.getModifiers())) continue;
                Class<?>[] p = m.getParameterTypes();
                if (p.length < 2 || p.length > 3 || !p[0].isInstance(snd) || p[1] != float.class) continue;
                if (p.length == 3 && p[2] != float.class) continue;
                Object inst = p.length == 2 ? m.invoke(null, snd, pitch) : m.invoke(null, snd, pitch, 1f);
                Minecraft.getInstance().getSoundManager().play((SoundInstance) inst);
                return;
            }
        } catch (Throwable t) {
            warn("beep", t);
        }
    }

    /** Отправить сообщение в общий чат от своего имени */
    public static void sendChat(String text) {
        try {
            Object conn = Minecraft.getInstance().getConnection();
            if (conn != null) call(conn, "sendChat", new Class<?>[]{String.class}, text);
        } catch (Throwable t) {
            warn("sendChat", t);
        }
    }

    /** Ник игрока из PlayerInfo (GameProfile.name() или getName()) */
    public static String profileName(PlayerInfo pi) {
        try {
            Object prof = call(pi, "getProfile", new Class<?>[0]);
            if (prof == null) return "?";
            Object n = call(prof, "name", new Class<?>[0]);
            if (n == null) n = call(prof, "getName", new Class<?>[0]);
            return n == null ? "?" : n.toString();
        } catch (Throwable t) {
            warn("profileName", t);
            return "?";
        }
    }

    /** Выбранный слот хотбара */
    public static int selectedSlot(Object inventory) {
        try {
            Object r = call(inventory, "getSelectedSlot", new Class<?>[0]);
            if (r instanceof Integer i) return i;
            Field f = findField(inventory.getClass(), "selected");
            if (f != null) return f.getInt(inventory);
        } catch (Throwable t) {
            warn("selectedSlot", t);
        }
        return -1;
    }

    // ---------------- поля ----------------

    private static Field findField(Class<?> c, String name) {
        String key = c.getName() + "." + name;
        if (FIELDS.containsKey(key)) return FIELDS.get(key);
        Field found = null;
        for (Class<?> k = c; k != null && found == null; k = k.getSuperclass()) {
            try { found = k.getDeclaredField(name); } catch (NoSuchFieldException ignored) { }
        }
        if (found != null) { try { found.setAccessible(true); } catch (Throwable ignored) { } }
        FIELDS.put(key, found);
        return found;
    }

    public static float getF(Object o, String name, float def) {
        try {
            Field f = findField(o.getClass(), name);
            return f == null ? def : f.getFloat(o);
        } catch (Throwable t) {
            return def;
        }
    }

    public static void setF(Object o, String name, float v) {
        try {
            Field f = findField(o.getClass(), name);
            if (f != null) f.setFloat(o, v);
        } catch (Throwable t) {
            warn("setF " + name, t);
        }
    }
}
