package net.donila.friend.debug;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.skills.SkillTiers;
import net.fabricmc.loader.api.FabricLoader;

public final class SkillsPanel {
    private static boolean включено;

    private SkillsPanel() {
    }

    public static void register() {
        включено = FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    public static void routes(HttpServer server) {
        if (включено) {
            server.createContext("/navyki", SkillsPanel::страница);
            server.createContext("/navyki/data", SkillsPanel::данные);
            server.createContext("/navyki/set", SkillsPanel::поставить);
            server.createContext("/povyshenie", SkillsPanel::страницаПовышения);
            server.createContext("/povyshenie/data", SkillsPanel::данныеПовышения);
            server.createContext("/povyshenie/up", SkillsPanel::повысить);
        }
    }

    public static void адреса(int port, List<String> сети) {
        if (включено) {
            String код = WeatherPanel.кодОкна();
            StringBuilder файл = new StringBuilder("Окно ступеней навыков. Код: " + код + "\n\n");
            String здесь = "http://127.0.0.1:" + port + "/navyki";
            McFriend.LOGGER.info("Навыки, окно ступеней на этом компьютере: {}", здесь);
            файл.append("На этом компьютере: ").append(здесь).append('\n');

            for (String host : сети) {
                String там = "http://" + host + ":" + port + "/navyki?k=" + код;
                McFriend.LOGGER.info("Навыки, окно ступеней с телефона (тот же вайфай): {}", там);
                файл.append("С телефона (тот же вайфай): ").append(там).append('\n');
            }

            записать("окно-навыков.txt", файл.toString());
            StringBuilder файл2 = new StringBuilder("Окно повышения навыков. Код: " + код + "\n\n");
            String здесь2 = "http://127.0.0.1:" + port + "/povyshenie";
            McFriend.LOGGER.info("Навыки, окно повышения на этом компьютере: {}", здесь2);
            файл2.append("На этом компьютере: ").append(здесь2).append('\n');

            for (String host : сети) {
                String там = "http://" + host + ":" + port + "/povyshenie?k=" + код;
                McFriend.LOGGER.info("Навыки, окно повышения с телефона (тот же вайфай): {}", там);
                файл2.append("С телефона (тот же вайфай): ").append(там).append('\n');
            }

            записать("окно-повышения.txt", файл2.toString());
        }
    }

    private static void записать(String имя, String текст) {
        try {
            Path путь = FabricLoader.getInstance().getGameDir().resolve("mcfriend").resolve(имя);
            Files.createDirectories(путь.getParent());
            Files.writeString(путь, текст, StandardCharsets.UTF_8);
        } catch (IOException беда) {
            McFriend.LOGGER.warn("Навыки: не записал {} — {}", имя, беда.getMessage());
        }
    }

    private static boolean свой(HttpExchange обмен) {
        InetAddress откуда = обмен.getRemoteAddress().getAddress();
        if (откуда != null && откуда.isLoopbackAddress()) {
            return true;
        }

        String запрос = обмен.getRequestURI().getRawQuery();
        return запрос != null && запрос.matches("(.*&)?k=" + WeatherPanel.кодОкна() + "(&.*)?");
    }

    private static void страница(HttpExchange обмен) throws IOException {
        String путь = обмен.getRequestURI().getPath();
        if (!"/navyki".equals(путь) && !"/navyki/".equals(путь)) {
            отдать(обмен, 404, "text/plain; charset=utf-8", "нет такого");
        } else if (!свой(обмен)) {
            отдать(обмен, 403, "text/plain; charset=utf-8", "нужен код: ?k=…");
        } else {
            try (InputStream in = SkillsPanel.class.getClassLoader().getResourceAsStream("assets/mcfriend/navyki.html")) {
                if (in == null) {
                    отдать(обмен, 404, "text/plain; charset=utf-8", "navyki.html не нашлась");
                    return;
                }

                отдать(обмен, 200, "text/html; charset=utf-8", in.readAllBytes());
            }
        }
    }

    private static void данные(HttpExchange обмен) throws IOException {
        if (!свой(обмен)) {
            отдать(обмен, 403, "text/plain; charset=utf-8", "нужен код");
        } else {
            StringBuilder json = new StringBuilder("{");

            for (int i = 0; i < SkillTiers.ВЕТКИ.length; i++) {
                String в = SkillTiers.ВЕТКИ[i];
                json.append(i == 0 ? "" : ",").append('"').append(в).append("\":").append(SkillTiers.ступень(в));
            }

            отдать(обмен, 200, "application/json; charset=utf-8", json.append('}').toString());
        }
    }

    private static void поставить(HttpExchange обмен) throws IOException {
        if (!свой(обмен)) {
            отдать(обмен, 403, "text/plain; charset=utf-8", "нужен код");
        } else {
            String запрос = обмен.getRequestURI().getRawQuery();
            String ветка = "";
            int n = 0;

            for (String пара : запрос == null ? new String[0] : запрос.split("&")) {
                if (пара.startsWith("branch=")) {
                    ветка = пара.substring(7);
                } else if (пара.startsWith("n=")) {
                    try {
                        n = Integer.parseInt(пара.substring(2));
                    } catch (NumberFormatException не) {
                        n = 0;
                    }
                }
            }

            if (n >= 1 && n <= 5 && ("all".equals(ветка) || SkillTiers.есть(ветка))) {
                for (String в : SkillTiers.ВЕТКИ) {
                    if ("all".equals(ветка) || в.equals(ветка)) {
                        SkillTiers.поставить(в, n);
                    }
                }

                отдать(обмен, 200, "text/plain; charset=utf-8", "ок");
            } else {
                отдать(обмен, 400, "text/plain; charset=utf-8", "не понял: ветка и ступень 1–5");
            }
        }
    }

    private static void страницаПовышения(HttpExchange обмен) throws IOException {
        String путь = обмен.getRequestURI().getPath();
        if (!"/povyshenie".equals(путь) && !"/povyshenie/".equals(путь)) {
            отдать(обмен, 404, "text/plain; charset=utf-8", "нет такого");
        } else if (!свой(обмен)) {
            отдать(обмен, 403, "text/plain; charset=utf-8", "нужен код: ?k=…");
        } else {
            try (InputStream in = SkillsPanel.class.getClassLoader().getResourceAsStream("assets/mcfriend/povyshenie.html")) {
                if (in == null) {
                    отдать(обмен, 404, "text/plain; charset=utf-8", "povyshenie.html не нашлась");
                    return;
                }

                отдать(обмен, 200, "text/html; charset=utf-8", in.readAllBytes());
            }
        }
    }

    private static void данныеПовышения(HttpExchange обмен) throws IOException {
        if (!свой(обмен)) {
            отдать(обмен, 403, "text/plain; charset=utf-8", "нужен код");
        } else {
            StringBuilder json = new StringBuilder("{");

            for (int i = 0; i < SkillTiers.ВЕТКИ.length; i++) {
                String в = SkillTiers.ВЕТКИ[i];
                json.append(i == 0 ? "" : ",")
                    .append('"')
                    .append(в)
                    .append("\":[")
                    .append(SkillTiers.ступень(в))
                    .append(',')
                    .append(SkillTiers.показано(в))
                    .append(']');
            }

            отдать(обмен, 200, "application/json; charset=utf-8", json.append('}').toString());
        }
    }

    private static void повысить(HttpExchange обмен) throws IOException {
        if (!свой(обмен)) {
            отдать(обмен, 403, "text/plain; charset=utf-8", "нужен код");
        } else {
            String запрос = обмен.getRequestURI().getRawQuery();
            String ветка = "";

            for (String пара : запрос == null ? new String[0] : запрос.split("&")) {
                if (пара.startsWith("branch=")) {
                    ветка = пара.substring(7);
                }
            }

            if (!"all".equals(ветка) && !SkillTiers.есть(ветка)) {
                отдать(обмен, 400, "text/plain; charset=utf-8", "не понял ветку");
            } else {
                int выросло = 0;

                for (String в : SkillTiers.ВЕТКИ) {
                    if (("all".equals(ветка) || в.equals(ветка)) && SkillTiers.повысить(в)) {
                        выросло++;
                    }
                }

                отдать(обмен, 200, "text/plain; charset=utf-8", выросло > 0 ? "ок" : "уже пятая");
            }
        }
    }

    private static void отдать(HttpExchange обмен, int статус, String тип, String тело) throws IOException {
        отдать(обмен, статус, тип, тело.getBytes(StandardCharsets.UTF_8));
    }

    private static void отдать(HttpExchange обмен, int статус, String тип, byte[] тело) throws IOException {
        обмен.getResponseHeaders().add("Content-Type", тип);
        обмен.getResponseHeaders().add("Cache-Control", "no-store");
        обмен.sendResponseHeaders(статус, тело.length);

        try (OutputStream out = обмен.getResponseBody()) {
            out.write(тело);
        }
    }
}
