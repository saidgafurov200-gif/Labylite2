package ru.labylite;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Проверка новой версии на GitHub Releases. Только читает публичную информацию, ничего не скачивает и не ставит. */
public final class Updater {
    private static final String API = "https://api.github.com/repos/saidgafurov200-gif/Labylite2/releases/latest";
    public static volatile String latest = null;
    public static volatile boolean newer = false;

    public static String current() {
        return FabricLoader.getInstance().getModContainer("labylite")
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("0");
    }

    public static void check() {
        if (!Config.I.checkUpdates) return;
        Thread t = new Thread(() -> {
            try {
                HttpRequest req = HttpRequest.newBuilder(URI.create(API))
                        .header("Accept", "application/vnd.github+json")
                        .header("User-Agent", "LabyLite")
                        .timeout(Duration.ofSeconds(8)).build();
                HttpResponse<String> resp = HttpClient.newHttpClient().send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() != 200) return;
                JsonObject o = JsonParser.parseString(resp.body()).getAsJsonObject();
                String tag = o.get("tag_name").getAsString().replaceFirst("^[vV]", "");
                latest = tag;
                newer = compare(tag, current()) > 0;
            } catch (Exception ignored) { }
        }, "LabyLite-update-check");
        t.setDaemon(true);
        t.start();
    }

    private static int compare(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int xi = i < x.length ? num(x[i]) : 0, yi = i < y.length ? num(y[i]) : 0;
            if (xi != yi) return Integer.compare(xi, yi);
        }
        return 0;
    }

    private static int num(String s) {
        try { return Integer.parseInt(s.replaceAll("[^0-9]", "")); } catch (Exception e) { return 0; }
    }
}
