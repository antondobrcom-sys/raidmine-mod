package raidmine;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Загрузка расписания с API сервера и расчёт состояния ивентов. */
public class RaidData {
    // Пусто = используется расписание, вписанное ниже (DEFAULT_*).
    // Если хотите грузить с сервера, впишите адрес, например "http://1.2.3.4:8080/events.json"
    public static final String API_URL = "";

    public record Srv(String id, String name, int online, int max) {}
    public record State(boolean live, long left, double frac) {}
    public record Act(String server, String type, String name, int period, int duration, int offset) {
        public State state(long nowMs) {
            long p = period * 60L, d = duration * 60L;
            long ph = (((nowMs / 1000L - offset * 60L) % p) + p) % p;
            if (ph < d) return new State(true, d - ph, (double) ph / d);
            return new State(false, p - ph, 0);
        }
    }

    // >>> РАСПИСАНИЕ: меняйте названия и время под свой сервер <<<
    // Act(сервер, "event" или "mine", название, период в минутах, длительность в минутах, сдвиг в минутах)
    static final List<Srv> DEFAULT_SERVERS = List.of(
            new Srv("lobby", "Лобби", 84, 200),
            new Srv("raid1", "Raid-1", 132, 200),
            new Srv("raid2", "Raid-2", 97, 200),
            new Srv("mines", "Шахты", 61, 150));
    static final List<Act> DEFAULT_ACTS = List.of(
            new Act("raid1", "event", "Рейд на босса", 30, 10, 0),
            new Act("raid2", "event", "Нашествие драконов", 60, 15, 20),
            new Act("lobby", "event", "Дроп-пати", 20, 3, 5),
            new Act("raid1", "event", "Захват флага", 45, 12, 10),
            new Act("mines", "mine", "Алмазная шахта", 30, 10, 12),
            new Act("mines", "mine", "Изумрудная шахта", 60, 15, 35),
            new Act("raid2", "mine", "Незер-шахта", 40, 10, 3),
            new Act("mines", "mine", "Золотая жила", 25, 8, 7));

    public static volatile List<Srv> servers = DEFAULT_SERVERS;
    public static volatile List<Act> acts = DEFAULT_ACTS;
    public static volatile String error = API_URL.isEmpty() ? null : "Загрузка...";
    private static volatile long last = 0;
    private static volatile boolean busy = false;

    public static void refresh(boolean force) {
        if (API_URL.isEmpty()) return;
        long now = System.currentTimeMillis();
        if (busy || (!force && now - last < 30_000)) return;
        busy = true;
        CompletableFuture.runAsync(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(API_URL).openConnection();
                c.setConnectTimeout(4000);
                c.setReadTimeout(5000);
                JsonObject root;
                try (InputStreamReader r = new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8)) {
                    root = JsonParser.parseReader(r).getAsJsonObject();
                }
                List<Srv> s = new ArrayList<>();
                for (JsonElement e : root.getAsJsonArray("servers")) {
                    JsonObject o = e.getAsJsonObject();
                    s.add(new Srv(o.get("id").getAsString(), o.get("name").getAsString(),
                            o.get("online").getAsInt(), o.get("max").getAsInt()));
                }
                List<Act> a = new ArrayList<>();
                JsonArray arr = root.getAsJsonArray("activities");
                for (JsonElement e : arr) {
                    JsonObject o = e.getAsJsonObject();
                    a.add(new Act(o.get("server").getAsString(), o.get("type").getAsString(),
                            o.get("name").getAsString(), o.get("period").getAsInt(),
                            o.get("duration").getAsInt(), o.get("offset").getAsInt()));
                }
                servers = s;
                acts = a;
                error = null;
            } catch (Exception ex) {
                error = "Нет связи с API";
            } finally {
                last = System.currentTimeMillis();
                busy = false;
            }
        });
    }

    public static String fmt(long sec) {
        sec = Math.max(0, sec);
        return String.format("%02d:%02d", sec / 60, sec % 60);
    }
}
