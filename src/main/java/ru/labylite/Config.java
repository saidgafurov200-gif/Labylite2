package ru.labylite;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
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
    public boolean notify = true;       // всплывающие уведомления
    public boolean checkUpdates = true; // проверка новой версии на GitHub
    public int theme = 0;               // последняя выбранная тема
    public boolean compact = true;      // компактный HUD
    public boolean deathNotify = true;  // сообщение о смерти в чат
    public boolean noHurtShake = true;  // без тряски камеры при уроне
    public String[] bindCmds = {"/clan home mist", "", "", "", "", "", "", ""}; // команды на клавиши
    public boolean constFov = true;     // постоянный FOV: без изменений от бега, зелий скорости, лука
    public double savedFovFx = -1;
    public double savedTilt = -1;       // прежняя сила тряски, чтобы вернуть при выключении

    // --- v2.0 ---
    public boolean plateAccent = true;  // тонкая акцентная полоска слева у плашек
    public boolean invModel = true;     // 3D-модель себя в инвентаре (крутится мышкой)
    public boolean tabPing = true;      // пинг цифрами в табе
    public boolean wpChat = true;       // метка из чата: пишешь "200 20 200"
    public boolean wpShow = true;       // показывать метки на экране
    public boolean wpAutoRemove = true; // убирать метку, когда подошёл вплотную
    public List<Waypoints.WP> waypoints = new ArrayList<>();
    public boolean safeMode = false;    // безопасный режим: прячет всё, что строгий сервер может счесть подозрительным
    public boolean sounds = true;       // звуки уведомлений (ивент, кулдаун)
    public boolean deathWp = true;      // после смерти сама ставится метка "Смерть" (компас ведёт к ней)
    public boolean compass = true;      // компас-полоска сверху с метками
    public List<String> friends = new ArrayList<>(); // друзья: подсвечиваются в табе
    public boolean discord = true;      // Discord Rich Presence
    public String discordAppId = "";    // Application ID из discord.com/developers
    public boolean dcServer = true, dcNick = true, dcDim = true;
    public String discordImage = "logo"; // ключ картинки из Art Assets ИЛИ ссылка https://...png
    public boolean dcHead = true;        // маленькая голова скина в углу картинки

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

    public static final String[] THEMES = {"Графит", "Океан", "Лес", "Закат", "Неон"};

    /** Тема - набор готовых цветов и прозрачности одной кнопкой */
    public void applyTheme(int idx) {
        theme = Math.floorMod(idx, THEMES.length);
        panel = true;
        switch (theme) {
            case 0 -> { accent = 6; plateIdx = 3; rainbow = false; }
            case 1 -> { accent = 2; plateIdx = 2; rainbow = false; }
            case 2 -> { accent = 1; plateIdx = 3; rainbow = false; }
            case 3 -> { accent = 4; plateIdx = 2; rainbow = false; }
            default -> { accent = 0; plateIdx = 2; rainbow = true; }
        }
    }

    public String exportHud() { return GSON.toJson(w); }

    public boolean importHud(String json) {
        try {
            Map<String, WCfg> m = GSON.fromJson(json, new com.google.gson.reflect.TypeToken<Map<String, WCfg>>() { }.getType());
            if (m == null || m.isEmpty()) return false;
            w = new LinkedHashMap<>(m);
            save();
            return true;
        } catch (Exception e) {
            return false;
        }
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
                    if (c.waypoints == null) c.waypoints = new ArrayList<>();
                    if (c.friends == null) c.friends = new ArrayList<>();
                    if (c.discordAppId == null) c.discordAppId = "";
                    if (c.discordImage == null || c.discordImage.isBlank()) c.discordImage = "logo";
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
