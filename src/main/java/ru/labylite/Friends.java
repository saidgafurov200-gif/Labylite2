package ru.labylite;

import java.util.Locale;

/** Список друзей: /lf add ник, /lf remove ник, /lf list. Друзья подсвечиваются зелёным в табе. */
public final class Friends {
    public static boolean is(String name) {
        if (name == null) return false;
        for (String f : Config.I.friends) if (f.equalsIgnoreCase(name)) return true;
        return false;
    }

    public static boolean handleCommand(String cmd) {
        String c = cmd.trim();
        String low = c.toLowerCase(Locale.ROOT);
        if (!(low.equals("lf") || low.startsWith("lf "))) return false;
        String[] a = c.split("\\s+");
        String sub = a.length > 1 ? a[1].toLowerCase(Locale.ROOT) : "list";
        String name = a.length > 2 ? a[2] : "";
        switch (sub) {
            case "add" -> {
                if (name.isEmpty()) Compat.chat("Пример: /lf add Ник");
                else if (is(name)) Compat.chat(name + " уже в друзьях");
                else { Config.I.friends.add(name); Config.save(); Compat.chat("Друг добавлен: " + name); }
            }
            case "remove", "del" -> {
                boolean ok = Config.I.friends.removeIf(f -> f.equalsIgnoreCase(name));
                Config.save();
                Compat.chat(ok ? "Друг удалён: " + name : "Такого друга нет");
            }
            default -> Compat.chat(Config.I.friends.isEmpty() ? "Друзей нет. /lf add Ник"
                    : "Друзья: " + String.join(", ", Config.I.friends));
        }
        return true;
    }
}
