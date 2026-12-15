package ru.labylite;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Настройки мода, хранятся в config/labylite.json */
public final class Config {
    public static Config I = new Config();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public boolean hud = true;          // общий переключатель HUD
    public boolean panel = true;        // фон-плашка у виджетов
    public boolean shadow = true;       // тень текста
    public boolean rainbow = false;     // радужный текст
    public boolean customMenu = true;   // новое главное меню
    public boolean menuPackBg = true;   // фон меню из ресурспака (panorama_overlay.png)
    public boolean toggleSprint = false;
    public boolean fullbright = false;
    public float scale = 1.0f;          // масштаб HUD
    public int accent = 0;              // индекс цвета акцента
    public int plateIdx = 3;            // индекс прозрачности плашек
    public boolean zoom = true;         // зум на клавишу C
    public boolean lowHpWarn = true;    // красная пульсация по краям при низком HP
    public boolean noHurtShake = true;  // без тряски камеры при уроне
    public String[] bindCmds = {"/clan home mist", "", "", "", "", "", "", ""}; // команды на клавиши
    public boolean constFov = true;     // постоянный FOV: без изменений от бега, зелий скорости, лука
    public double savedFovFx = -1;
    public double savedTilt = -1;       // прежняя сила тряски, чтобы вернуть при выключении

    public Map<String, WCfg> w = new LinkedHashMap<>();

    public static class WCfg {
        public boolean on;
        public float x, y;          // 0..1 от свободного места на экране
        public int color = 0;       // индекс цвета текста (0 = авто)
        public boolean label = true; // показывать подпись ("FPS", "Ping"...)
        public float scale = 1f;    // масштаб именно этого виджета

        public WCfg copy() {
            WCfg c = new WCfg();
            c.on = on; c.x = x; c.y = y; c.color = color; c.label = label; c.scale = scale;
            return c;
        }
    }

    // профили HUD: у каждого свои виджеты, позиции и настройки
    public int profileIdx = 0;
    public Map<String, Map<String, WCfg>> profiles = new LinkedHashMap<>();

    // последний сервер для кнопки быстрого входа
    public String lastName = "", lastIp = "";

    private static Map<String, WCfg> copyMap(Map<String, WCfg> m) {
        Map<String, WCfg> r = new LinkedHashMap<>();
        for (var e : m.entrySet()) r.put(e.getKey(), e.getValue().copy());
        return r;
    }

    public void switchProfile(int idx) {
        profiles.put(String.valueOf(profileIdx), copyMap(w));
        profileIdx = idx;
        Map<String, WCfg> t = profiles.get(String.valueOf(idx));
        w = copyMap(t != null ? t : w);
    }

    public WCfg of(String id, boolean on, float x, float y) {
        return w.computeIfAbsent(id, k -> {
            WCfg c = new WCfg();
            c.on = on; c.x = x; c.y = y;
            return c;
        });
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("labylite.json");
    }

    public static void load() {
        try {
            Path p = path();
            if (Files.exists(p)) {
                Config c = GSON.fromJson(Files.readString(p), Config.class);
                if (c != null) {
                    if (c.w == null) c.w = new LinkedHashMap<>();
                    if (c.profiles == null) c.profiles = new LinkedHashMap<>();
                    I = c;
                }
            }
        } catch (Exception e) {
            System.err.println("[LabyLite] не удалось прочитать конфиг: " + e);
        }
        save();
    }

    public static void save() {
        try {
            Files.writeString(path(), GSON.toJson(I));
        } catch (Exception e) {
            System.err.println("[LabyLite] не удалось сохранить конфиг: " + e);
        }
    }
}
