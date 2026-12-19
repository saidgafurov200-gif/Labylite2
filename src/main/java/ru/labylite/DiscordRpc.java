package ru.labylite;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;

/**
 * Статус в профиле Discord ("Играет в Minecraft" + сервер/ник/измерение).
 * Работает без сторонних библиотек: говорит с запущенным Discord по локальному IPC.
 * Нужен Application ID (discord.com/developers/applications) - вписывается в меню LabyLite -> Discord.
 */
public final class DiscordRpc {
    private static volatile boolean enabled;
    private static volatile String appId = "";
    private static volatile String details = "", state = "";
    private static volatile String status = "выключено";
    private static volatile String nick = "";
    private static Thread thread;
    private static final long START = Instant.now().getEpochSecond();

    // состояние соединения (трогает только фоновый поток)
    private static Pipe pipe;
    private static String connectedId = "";
    private static final ByteArrayOutputStream IN = new ByteArrayOutputStream();

    public static String status() { return status; }

    public static void start() {
        if (thread != null) return;
        thread = new Thread(DiscordRpc::loop, "LabyLite-Discord");
        thread.setDaemon(true);
        thread.start();
    }

    /** Вызывается из главного потока раз в пару секунд: собирает текст статуса */
    public static void refresh(Minecraft mc) {
        Config c = Config.I;
        enabled = c.discord;
        appId = c.discordAppId == null ? "" : c.discordAppId.trim();
        boolean in = mc.level != null && mc.player != null;
        String d, s = "";
        if (!in) {
            d = "В главном меню";
        } else {
            var cs = mc.getCurrentServer();
            if (mc.getSingleplayerServer() != null) d = "Одиночная игра";
            else if (c.dcServer && cs != null && cs.ip != null) d = "Играет на " + cs.ip;
            else d = "Играет на сервере";
            StringBuilder sb = new StringBuilder();
            if (c.dcNick) sb.append(mc.player.getName().getString());
            if (c.dcDim) {
                String dm = String.valueOf(mc.level.dimension());
                String name = dm.contains("nether") ? "Незер" : dm.contains("the_end") ? "Энд" : "Верхний мир";
                if (sb.length() > 0) sb.append(" | ");
                sb.append(name);
            }
            s = sb.toString();
        }
        nick = in ? mc.player.getName().getString() : "";
        details = d;
        state = s;
    }

    // ---------------- фоновый поток ----------------

    private static void loop() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try { if (pipe != null) { sendActivity(true); pipe.close(); } } catch (Throwable ignored) { }
        }));
        String lastD = null, lastS = null;
        long lastSend = 0;
        while (true) {
            try {
                String id = appId;
                if (!enabled || id.isEmpty()) {
                    if (pipe != null) { try { sendActivity(true); } catch (Throwable ignored) { } close(); }
                    status = !enabled ? "выключено" : "не указан Application ID";
                    Thread.sleep(1500);
                    lastD = null;
                    continue;
                }
                if (pipe != null && !id.equals(connectedId)) close();
                if (pipe == null) {
                    connect(id);
                    lastD = null;
                }
                pump();
                String d = details, s = state;
                long now = System.currentTimeMillis();
                if (!d.equals(lastD) || !s.equals(lastS) || now - lastSend > 15000) {
                    sendActivity(false);
                    lastD = d; lastS = s; lastSend = now;
                }
                Thread.sleep(400);
            } catch (InterruptedException e) {
                return;
            } catch (Throwable t) {
                close();
                status = "Discord не найден (запусти его)";
                try { Thread.sleep(5000); } catch (InterruptedException e) { return; }
            }
        }
    }

    private static void close() {
        if (pipe != null) { try { pipe.close(); } catch (Throwable ignored) { } }
        pipe = null;
        IN.reset();
    }

    private static void connect(String id) throws Exception {
        Pipe p = null;
        for (int i = 0; i < 10 && p == null; i++) p = open(i);
        if (p == null) throw new IOException("нет IPC");
        pipe = p;
        connectedId = id;
        JsonObject hs = new JsonObject();
        hs.addProperty("v", 1);
        hs.addProperty("client_id", id);
        pipe.write(frame(0, hs.toString()));
        // ждём READY
        long end = System.currentTimeMillis() + 4000;
        while (System.currentTimeMillis() < end) {
            if (pump()) { status = "подключено"; return; }
            Thread.sleep(50);
        }
        close();
        throw new IOException("нет ответа от Discord");
    }

    private static boolean windows() { return System.getProperty("os.name", "").toLowerCase().contains("win"); }

    private static Pipe open(int i) {
        try {
            if (windows()) {
                return new WinPipe(new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw"));
            }
            String[] bases = {System.getenv("XDG_RUNTIME_DIR"), System.getenv("TMPDIR"), System.getenv("TMP"), System.getenv("TEMP"), "/tmp"};
            String[] subs = {"", "snap.discord/", "app/com.discordapp.Discord/", "app/com.discordapp.DiscordCanary/"};
            for (String b : bases) {
                if (b == null || b.isEmpty()) continue;
                for (String sub : subs) {
                    Path path = Path.of(b + "/" + sub + "discord-ipc-" + i);
                    if (!Files.exists(path)) continue;
                    SocketChannel ch = SocketChannel.open(StandardProtocolFamily.UNIX);
                    ch.connect(UnixDomainSocketAddress.of(path));
                    ch.configureBlocking(false);
                    return new UnixPipe(ch);
                }
            }
        } catch (Throwable ignored) { }
        return null;
    }

    private static void sendActivity(boolean clear) throws IOException {
        if (pipe == null) return;
        JsonObject args = new JsonObject();
        args.addProperty("pid", ProcessHandle.current().pid());
        if (!clear) {
            JsonObject act = new JsonObject();
            String d = details, s = state;
            if (d.length() >= 2) act.addProperty("details", d);
            if (s.length() >= 2) act.addProperty("state", s);
            JsonObject ts = new JsonObject();
            ts.addProperty("start", START);
            act.add("timestamps", ts);
            JsonObject assets = new JsonObject();
            String img = Config.I.discordImage;
            assets.addProperty("large_image", img == null || img.isBlank() ? "logo" : img.trim());
            assets.addProperty("large_text", "LabyLite");
            String n = nick;
            if (Config.I.dcHead && !n.isEmpty()) {
                assets.addProperty("small_image", "https://mc-heads.net/avatar/" + n + "/64");
                assets.addProperty("small_text", n);
            }
            act.add("assets", assets);
            args.add("activity", act);
        }
        JsonObject root = new JsonObject();
        root.addProperty("cmd", "SET_ACTIVITY");
        root.add("args", args);
        root.addProperty("nonce", UUID.randomUUID().toString());
        pipe.write(frame(1, root.toString()));
    }

    /** Читает всё, что прислал Discord. true - если получили READY. Отвечает на PING. */
    private static boolean pump() throws IOException {
        byte[] data = pipe.readAvailable();
        if (data.length > 0) IN.write(data, 0, data.length);
        boolean ready = false;
        byte[] buf = IN.toByteArray();
        int pos = 0;
        while (buf.length - pos >= 8) {
            ByteBuffer h = ByteBuffer.wrap(buf, pos, 8).order(ByteOrder.LITTLE_ENDIAN);
            int op = h.getInt(), len = h.getInt();
            if (len < 0 || len > 1 << 20) { close(); throw new IOException("битый кадр"); }
            if (buf.length - pos - 8 < len) break;
            String json = new String(buf, pos + 8, len, StandardCharsets.UTF_8);
            pos += 8 + len;
            if (op == 3) pipe.write(frame(4, json));                       // PING -> PONG
            else if (op == 2) { close(); throw new IOException("Discord закрыл соединение"); }
            else if (op == 1) {
                try {
                    JsonObject o = JsonParser.parseString(json).getAsJsonObject();
                    if (o.has("evt") && !o.get("evt").isJsonNull() && "READY".equals(o.get("evt").getAsString())) ready = true;
                    if (o.has("evt") && !o.get("evt").isJsonNull() && "ERROR".equals(o.get("evt").getAsString())) {
                        status = "ошибка: проверь Application ID";
                    }
                } catch (Exception ignored) { }
            }
        }
        if (pos > 0) {
            IN.reset();
            IN.write(buf, pos, buf.length - pos);
        }
        return ready;
    }

    private static byte[] frame(int op, String json) {
        byte[] d = json.getBytes(StandardCharsets.UTF_8);
        ByteBuffer b = ByteBuffer.allocate(8 + d.length).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(op).putInt(d.length).put(d);
        return b.array();
    }

    // ---------------- каналы связи ----------------

    private interface Pipe {
        void write(byte[] b) throws IOException;
        byte[] readAvailable() throws IOException;
        void close() throws IOException;
    }

    private static final class WinPipe implements Pipe {
        private final RandomAccessFile f;
        WinPipe(RandomAccessFile f) { this.f = f; }
        public void write(byte[] b) throws IOException { f.write(b); }
        public byte[] readAvailable() throws IOException {
            long n = f.length();
            if (n <= 0) return new byte[0];
            byte[] b = new byte[(int) Math.min(n, 65536)];
            int r = f.read(b);
            return r <= 0 ? new byte[0] : java.util.Arrays.copyOf(b, r);
        }
        public void close() throws IOException { f.close(); }
    }

    private static final class UnixPipe implements Pipe {
        private final SocketChannel ch;
        UnixPipe(SocketChannel ch) { this.ch = ch; }
        public void write(byte[] b) throws IOException {
            ByteBuffer bb = ByteBuffer.wrap(b);
            int spins = 0;
            while (bb.hasRemaining()) {
                if (ch.write(bb) == 0 && ++spins > 2000) throw new IOException("write timeout");
            }
        }
        public byte[] readAvailable() throws IOException {
            ByteBuffer bb = ByteBuffer.allocate(65536);
            int r = ch.read(bb);
            if (r < 0) throw new IOException("закрыто");
            return r == 0 ? new byte[0] : java.util.Arrays.copyOf(bb.array(), r);
        }
        public void close() throws IOException { ch.close(); }
    }
}
