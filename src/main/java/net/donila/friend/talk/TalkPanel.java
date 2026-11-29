package net.donila.friend.talk;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.atomic.AtomicReference;
import net.donila.friend.McFriend;
import net.donila.friend.debug.SkillsPanel;
import net.donila.friend.debug.WeatherPanel;
import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;

public final class TalkPanel {
    private static final int PORT = 7670;
    private static final int TRIES = 20;
    private static HttpServer server;
    private static int port;
    private static final AtomicReference<String[]> СКАЗАТЬ = new AtomicReference<>();
    private static final AtomicReference<Boolean> ЗА_МНОЙ = new AtomicReference<>();
    private static final AtomicReference<ResourceLocation> ВНИМАНИЕ = new AtomicReference<>();
    private static final AtomicReference<String> ЗАБЫТЬ = new AtomicReference<>();
    private static final AtomicReference<String> СБРОСИТЬ = new AtomicReference<>();
    private static volatile Map<ResourceLocation, Integer> ВСТРЕЧИ = Map.of();
    private static volatile Map<ResourceLocation, Long> МОЛЧИТ = Map.of();

    private TalkPanel() {
    }

    public static void take(BoryaEntity who) {
        Boolean за = ЗА_МНОЙ.getAndSet(null);
        if (за != null) {
            who.flip("ходить за мной", за);
        }

        String забыть = ЗАБЫТЬ.getAndSet(null);
        if (забыть != null) {
            if ("всех".equals(забыть)) {
                who.said().забыть();
            } else {
                ResourceLocation вид = ResourceLocation.tryParse(забыть);
                if (вид != null) {
                    who.said().забыть(вид);
                }
            }
        }

        String сбросить = СБРОСИТЬ.getAndSet(null);
        if (сбросить != null) {
            ResourceLocation вид = ResourceLocation.tryParse(сбросить);
            if (вид != null) {
                who.met().забыть(вид);
                who.said().забыть(вид);
                McFriend.LOGGER.info("Внимание: встречи с «{}» сброшены", вид);
            }
        }

        if (who.tickCount % 20 == 0) {
            ВСТРЕЧИ = who.met().снимок();
            МОЛЧИТ = молчание(who);
        }

        ResourceLocation кого = ВНИМАНИЕ.getAndSet(null);
        if (кого != null) {
            who.велеть(кого);
            McFriend.LOGGER.info("Внимание: велено посмотреть на «{}»", кого);
        }

        String[] фраза = СКАЗАТЬ.getAndSet(null);
        if (фраза != null) {
            who.bubble().сказать(фраза[0], фраза[1]);
            McFriend.LOGGER.info("Речь: Боря {} говорит «{}» голосом «{}»", who.getId(), фраза[0], фраза[1]);
        }
    }

    public static void start() {
        if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
            for (int step = 0; step < 20 && server == null; step++) {
                try {
                    HttpServer fresh = HttpServer.create(new InetSocketAddress("0.0.0.0", 7670 + step), 0);
                    fresh.createContext("/", TalkPanel::page);
                    fresh.createContext("/сказать", TalkPanel::say);
                    fresh.createContext("/выключатель", TalkPanel::flip);
                    fresh.createContext("/живое", TalkPanel::alivePage);
                    fresh.createContext("/звери", TalkPanel::alive);
                    fresh.createContext("/внимание", TalkPanel::notice);
                    fresh.createContext("/забыть", TalkPanel::forget);
                    fresh.createContext("/сбросить-встречи", TalkPanel::resetMet);
                    WeatherPanel.routes(fresh);
                    SkillsPanel.routes(fresh);
                    fresh.setExecutor(null);
                    fresh.start();
                    server = fresh;
                    port = 7670 + step;
                } catch (IOException var2) {
                }
            }

            if (server == null) {
                McFriend.LOGGER.warn("Речь: окно не поднялось, свободного порта не нашлось");
            } else {
                McFriend.LOGGER.info("Речь, окно на этом компьютере: http://127.0.0.1:{}/", port);

                for (String host : lan()) {
                    McFriend.LOGGER.info("Речь, окно с телефона (тот же вайфай): http://{}:{}/", host, port);
                }

                WeatherPanel.адреса(port, lan());
                SkillsPanel.адреса(port, lan());
            }
        }
    }

    public static void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    private static List<String> lan() {
        List<String> found = new ArrayList<>();

        try {
            for (NetworkInterface net : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (net.isUp() && !net.isLoopback()) {
                    for (InetAddress address : Collections.list(net.getInetAddresses())) {
                        if (address instanceof Inet4Address && address.isSiteLocalAddress()) {
                            found.add(address.getHostAddress());
                        }
                    }
                }
            }
        } catch (Exception var5) {
        }

        return found;
    }

    private static void page(HttpExchange exchange) throws IOException {
        страница(exchange, "assets/mcfriend/talk.html");
    }

    private static void страница(HttpExchange exchange, String путь) throws IOException {
        byte[] body;
        try (InputStream in = TalkPanel.class.getClassLoader().getResourceAsStream(путь)) {
            if (in == null) {
                send(exchange, 404, "text/plain; charset=utf-8", "страница не нашлась".getBytes(StandardCharsets.UTF_8));
                return;
            }

            body = in.readAllBytes();
        }

        send(exchange, 200, "text/html; charset=utf-8", body);
    }

    private static void say(HttpExchange exchange) throws IOException {
        Map<String, String> есть = query(exchange);
        String что = есть.getOrDefault("что", "").trim();
        if (что.isEmpty()) {
            send(exchange, 400, "text/plain; charset=utf-8", "нечего говорить".getBytes(StandardCharsets.UTF_8));
        } else {
            СКАЗАТЬ.set(new String[]{что, есть.getOrDefault("как", "спокойно")});
            McFriend.LOGGER.info("Речь: из окна пришло «{}»", что);
            send(exchange, 200, "text/plain; charset=utf-8", "ок".getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void alivePage(HttpExchange exchange) throws IOException {
        страница(exchange, "assets/mcfriend/alive.html");
    }

    private static Map<ResourceLocation, Long> молчание(BoryaEntity who) {
        Map<ResourceLocation, Long> снимок = new HashMap<>();
        long сейчас = who.level().getGameTime();

        for (ResourceLocation вид : Lines.звери().keySet()) {
            long тиков = who.said().ждать(вид, сейчас);
            if (тиков > 0L) {
                снимок.put(вид, (тиков + 19L) / 20L);
            }
        }

        return снимок;
    }

    private static void alive(HttpExchange exchange) throws IOException {
        StringBuilder json = new StringBuilder("[");
        boolean первый = true;

        for (Entry<ResourceLocation, String> зверь : Lines.звери().entrySet()) {
            ResourceLocation вид = зверь.getKey();
            if (!Lines.ПЛЮХ.equals(вид) && !Lines.ВЫЛЕЗ.equals(вид)) {
                boolean вода = Lines.ПЕРЕД_ВОДОЙ.equals(вид);
                boolean живой = !Lines.незверь(вид);
                boolean небо = Lines.СОЛНЦЕ.equals(вид) || Lines.ЛУНА.equals(вид);
                String зовут = вода ? "Вода — у края, плюхнулся, вылез" : зверь.getValue();
                int реплик = вода ? Lines.сколько(Lines.ПЕРЕД_ВОДОЙ) + Lines.сколько(Lines.ПЛЮХ) + Lines.сколько(Lines.ВЫЛЕЗ) : Lines.сколько(вид);
                if (!первый) {
                    json.append(',');
                }

                первый = false;
                json.append("{\"вид\":\"")
                    .append(вид)
                    .append("\",\"зовут\":\"")
                    .append(вJson(зовут))
                    .append("\",\"группа\":\"")
                    .append(живой ? "звери" : "остальное")
                    .append("\",\"смотреть\":")
                    .append(живой || небо)
                    .append(",\"сброс\":")
                    .append(живой || небо)
                    .append(",\"реплик\":")
                    .append(реплик)
                    .append(",\"встреч\":")
                    .append(ВСТРЕЧИ.getOrDefault(вид, 0))
                    .append(",\"молчит\":")
                    .append(МОЛЧИТ.getOrDefault(вид, 0L))
                    .append('}');
            }
        }

        json.append(']');
        send(exchange, 200, "application/json; charset=utf-8", json.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static String вJson(String текст) {
        return текст.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static void notice(HttpExchange exchange) throws IOException {
        String вид = query(exchange).getOrDefault("вид", "").trim();
        ResourceLocation кто = ResourceLocation.tryParse(вид);
        if (кто == null) {
            send(exchange, 400, "text/plain; charset=utf-8", "не тот вид".getBytes(StandardCharsets.UTF_8));
        } else {
            ВНИМАНИЕ.set(кто);
            send(exchange, 200, "text/plain; charset=utf-8", "ок".getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void forget(HttpExchange exchange) throws IOException {
        ЗАБЫТЬ.set(query(exchange).getOrDefault("вид", "всех").trim());
        send(exchange, 200, "text/plain; charset=utf-8", "ок".getBytes(StandardCharsets.UTF_8));
    }

    private static void resetMet(HttpExchange exchange) throws IOException {
        СБРОСИТЬ.set(query(exchange).getOrDefault("вид", "").trim());
        send(exchange, 200, "text/plain; charset=utf-8", "ок".getBytes(StandardCharsets.UTF_8));
    }

    private static void flip(HttpExchange exchange) throws IOException {
        String как = query(exchange).getOrDefault("как", "0");
        ЗА_МНОЙ.set("1".equals(как) || "да".equals(как) || "true".equals(как));
        send(exchange, 200, "text/plain; charset=utf-8", "ок".getBytes(StandardCharsets.UTF_8));
    }

    private static Map<String, String> query(HttpExchange exchange) {
        Map<String, String> есть = new HashMap<>();
        String строка = exchange.getRequestURI().getRawQuery();
        if (строка == null) {
            return есть;
        }

        for (String кусок : строка.split("&")) {
            int знак = кусок.indexOf(61);
            if (знак > 0) {
                есть.put(
                    URLDecoder.decode(кусок.substring(0, знак), StandardCharsets.UTF_8), URLDecoder.decode(кусок.substring(знак + 1), StandardCharsets.UTF_8)
                );
            }
        }

        return есть;
    }

    private static void send(HttpExchange exchange, int code, String type, byte[] body) throws IOException {
        exchange.getResponseHeaders().add("Content-Type", type);
        exchange.getResponseHeaders().add("Cache-Control", "no-store");
        exchange.sendResponseHeaders(code, body.length);

        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }
}
