package net.donila.friend.face;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;

public final class Trick {
    public static final int НЕТ = 0;
    public static final int СТРЕЛЬНУТЬ = 1;
    public static final int ОПУСТИТЬ = 2;
    public static final int ПРИЩУР = 3;
    public static final int КОШАЧИЙ = 4;
    public static final int УДАР = 5;
    public static final int УДИВЛЕНИЕ = 6;
    public static final int СИЛЬНЫЙ_ПРИЩУР = 7;
    public static final int ВОПРОС = 8;
    public static final int РАДОСТЬ = 9;
    public static final int НЕ_ИСПУГАЛСЯ = 10;
    public static final int ЗЛОСТЬ = 11;
    public static final int ГРУСТЬ = 12;
    public static final int ОБИДА = 13;
    public static final int НЕДОВОЛЬНЫЙ = 14;
    public static final int НАСТОРОЖЕННЫЙ = 15;
    public static final int СТРАХ = 16;
    public static final int ОХОТА = 17;
    public static final int СЛУЧАЙНЫХ = 4;
    public static final int ВСЕГО = 17;
    public static final int СВОИ_С = 18;
    private static final float СВОЁ_ВЫЕЗД = 0.15F;
    private static final float СВОЁ_ВОЗВРАТ = 0.45F;
    public static final String[] ИМЕНА = new String[]{
        "—",
        "стрельнуть глазами",
        "опустить взгляд",
        "прищуриться",
        "кошачий взгляд",
        "испуг от удара",
        "удивление",
        "сильный прищур",
        "вопрос",
        "радость",
        "не испугался",
        "злость",
        "грусть",
        "обида",
        "недовольный",
        "настороженный",
        "страх",
        "охотничий"
    };
    private static final float[] ВЫЕЗД = new float[]{
        0.0F, 0.09F, 0.15F, 0.12F, 0.2F, 0.0F, 0.12F, 0.25F, 0.12F, 0.2F, 0.25F, 0.15F, 0.25F, 0.15F, 0.3F, 0.15F, 0.12F, 0.15F
    };
    private static final float[] ВОЗВРАТ = new float[]{
        0.0F, 0.13F, 0.22F, 0.18F, 0.3F, 0.0F, 0.45F, 0.35F, 0.35F, 0.45F, 0.45F, 0.45F, 0.45F, 0.45F, 5.0F, 0.45F, 0.45F, 0.45F
    };
    private static final float[] ДЕРЖ_ДОЛЯ = new float[]{
        0.0F, 0.45F, 1.2F, 1.0F, 1.6F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F
    };
    private static final float[][] ЛИЦО = new float[][]{
        {8.7F, 0.0F, 14.0F, -1.1F, 22.0F, -10.0F, 12.0F, 4.0F, 1.0F, 0.0F},
        {4.0F, 0.0F, 29.0F, -1.0F, 4.0F, 0.0F, 29.0F, 1.0F, 0.917F, 6.0F},
        {12.0F, 0.0F, 18.0F, 0.0F, 12.0F, 0.0F, 18.0F, 0.0F, 1.0F, 0.0F},
        {44.0F, 24.0F, 12.0F, -6.0F, 44.0F, -24.0F, 12.0F, 6.0F, 0.74242425F, -17.0F},
        {18.8F, -8.2F, 10.0F, 0.0F, 18.8F, 8.2F, 10.0F, 0.0F, 0.945F, -35.0F},
        {34.0F, 14.0F, 28.0F, -6.0F, 34.0F, -14.0F, 28.0F, 6.0F, 0.84F, -10.0F},
        {44.3F, 8.4F, 14.0F, -2.0F, 44.3F, -8.4F, 14.0F, 2.0F, 0.93F, 0.0F},
        {13.0F, 9.0F, 11.0F, -1.5F, 13.0F, -9.0F, 11.0F, 1.5F, 0.9F, 0.0F},
        {-2.0F, 1.2F, -2.0F, 0.0F, -2.0F, -1.2F, -2.0F, 0.0F, 0.759F, -1.1F},
        {-10.0F, 0.0F, -2.0F, 0.0F, -10.0F, 0.0F, -2.0F, 0.0F, 1.3F, 1.0F}
    };
    private static final float СТРАХ_ЩЕЛЬ = 0.781F;
    private static final float ОХОТА_ЩЕЛЬ = 1.025F;
    private static final float ОХОТА_ВЕРХ_ОТ = -10.0F;
    private static final float ОХОТА_ВЕРХ_ДО = 20.0F;
    private static final float ИСПУГ_НАКЛОН = 1.2F;
    private static final float ИСПУГ_ЗРАЧОК = 0.628F;
    private static final float ИСПУГ_ВВЕРХ = -1.1F;
    private static final float РАЗМАХ = 1.5F;
    public static final int ЧИСЕЛ = 12;
    public static final float ШИРЕ = 0.35F;
    private static final float У_ЗАКРЫТЬ = 0.05F;
    private static final float У_ЗАКРЫТО = 0.03F;
    private static final float У_РАСПАХНУТЬ = 0.09F;
    private static final float У_ВЕРНУТЬ_ПО_УМОЛЧАНИЮ = 3.0F;
    private static final float У_ВЕРНУТЬ_ПОЛ = 0.05F;
    private static final float У_РАСПАХ = -2.0F;
    private static final float ПРИЩУР_ДОЛЯ = 0.6F;
    private static final float СИЛЬНЫЙ_ПРИЩУР_ДОЛЯ = 0.2F;
    private static final float ПРИЩУР_ВЕРХУ = 0.6F;
    public static final float ЩЕЛЬ_Ш = 28.0F;
    public static final float ЩЕЛЬ_В = 293.0F;
    static final float ЩЕЛЬ_НЕ_УЖЕ = 20.0F;

    private Trick() {
    }

    public static int всего() {
        return 17 + Trick.Свои.ВСЕ.size();
    }

    public static Integer свой(String имя) {
        String и = имя == null ? "" : имя.trim().toLowerCase(Locale.ROOT);

        for (int к = 0; к < Trick.Свои.ВСЕ.size(); к++) {
            if (Trick.Свои.ВСЕ.get(к).имя().equals(и)) {
                return 18 + к;
            }
        }

        return null;
    }

    public static String имя(int какая) {
        int i = Math.abs(какая);
        if (i < ИМЕНА.length) {
            return ИМЕНА[i];
        } else {
            return i <= всего() ? Trick.Свои.ВСЕ.get(i - 18).имя() : "выходка " + какая;
        }
    }

    private static List<Trick.Своё> прочитатьСвои() {
        List<Trick.Своё> свои = new ArrayList<>();
        String файл = "assets/mcfriend/faces.json";

        try (InputStream in = Trick.class.getClassLoader().getResourceAsStream(файл)) {
            if (in == null) {
                return List.of();
            }

            JsonObject всё = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            Set<String> были = new HashSet<>(List.of(ИМЕНА));

            for (JsonElement э : всё.getAsJsonArray("лица")) {
                try {
                    JsonObject л = э.getAsJsonObject();
                    String имя = л.get("имя").getAsString().trim().toLowerCase(Locale.ROOT);
                    JsonObject ч = л.getAsJsonObject("ч");
                    if (!имя.isEmpty() && были.add(имя)) {
                        свои.add(
                            new Trick.Своё(
                                имя,
                                new float[]{
                                    веко(ч, "лвв"),
                                    наклон(ч, "лвн"),
                                    веко(ч, "лнв"),
                                    наклон(ч, "лнн"),
                                    веко(ч, "пвв"),
                                    наклон(ч, "пвн"),
                                    веко(ч, "пнв"),
                                    наклон(ч, "пнн"),
                                    Math.max(40.0F, Math.min(150.0F, число(ч, "размер", 100.0F))) / 100.0F,
                                    Math.max(-130.0F, Math.min(130.0F, число(ч, "зу", 0.0F)))
                                }
                            )
                        );
                    } else {
                        McFriend.LOGGER.warn("Лица: «{}» — пустое имя или уже есть, пропускаю", имя);
                    }
                } catch (RuntimeException беда) {
                    McFriend.LOGGER.warn("Лица: запись {} не разобрал — {}", э, беда.toString());
                }
            }

            McFriend.LOGGER.info("Лица: своих {} из {}", свои.size(), файл);
        } catch (Exception беда) {
            McFriend.LOGGER.warn("Лица: {} не прочитался — {}", файл, беда.toString());
        }

        return List.copyOf(свои);
    }

    private static float число(JsonObject ч, String ключ, float нет) {
        return ч.has(ключ) ? ч.get(ключ).getAsFloat() : нет;
    }

    private static float веко(JsonObject ч, String ключ) {
        return Math.max(-10.0F, Math.min(100.0F, число(ч, ключ, 0.0F)));
    }

    private static float наклон(JsonObject ч, String ключ) {
        return Math.max(-35.0F, Math.min(35.0F, число(ч, ключ, 0.0F)));
    }

    private static float выезд(int i) {
        return i <= 17 ? ВЫЕЗД[i] : 0.15F;
    }

    private static float возврат(int i) {
        return i <= 17 ? ВОЗВРАТ[i] : 0.45F;
    }

    private static float держДоля(int i) {
        return i <= 17 ? ДЕРЖ_ДОЛЯ[i] : 1.0F;
    }

    public static float сменаЗа(int какая) {
        int i = Math.abs(какая);
        if (i > 0 && i <= всего()) {
            return i == 5 ? 0.08F : Math.max(0.05F, выезд(i));
        } else {
            return 0.2F;
        }
    }

    public static float испугИграет(float держит) {
        return 0.17F + Math.max(0.0F, держит) * ДЕРЖ_ДОЛЯ[5];
    }

    public static float длится(int какая, float держит) {
        return длится(какая, держит, 3.0F);
    }

    public static float длится(int какая, float держит, float вернутьЗа) {
        int i = Math.abs(какая);
        if (i <= 0 || i > всего()) {
            return 0.0F;
        } else {
            return i == 5
                ? 0.17F + Math.max(0.0F, держит) * держДоля(i) + Math.max(0.05F, вернутьЗа)
                : выезд(i) + Math.max(0.0F, держит) * держДоля(i) + возврат(i);
        }
    }

    public static float держатьДо(int какая, float прошло) {
        int i = Math.abs(какая);
        if (i > 0 && i <= всего() && !(держДоля(i) <= 0.0F)) {
            float выезд = i == 5 ? 0.17F : выезд(i);
            return Math.max(0.0F, (прошло - выезд) / держДоля(i));
        } else {
            return 0.0F;
        }
    }

    public static float держатьЕщё(int какая, float прошло, float ещё) {
        int i = Math.abs(какая);
        if (i > 0 && i <= всего() && !(держДоля(i) <= 0.0F)) {
            float выезд = i == 5 ? 0.17F : выезд(i);
            return Math.max(0.0F, (прошло - выезд + ещё) / держДоля(i));
        } else {
            return 0.0F;
        }
    }

    public static boolean возвращается(int какая, float прошло, float держит) {
        int i = Math.abs(какая);
        if (i > 0 && i <= всего()) {
            float выезд = i == 5 ? 0.17F : выезд(i);
            return прошло >= выезд + Math.max(0.0F, держит) * держДоля(i);
        } else {
            return false;
        }
    }

    public static float[] шаг(int какая, float прошло, float держит, float базаВерх, float базаНиз) {
        return шаг(какая, прошло, держит, базаВерх, базаНиз, 3.0F);
    }

    public static float[] шаг(int какая, float прошло, float держит, float базаВерх, float базаНиз, float вернутьЗа) {
        return шаг(какая, прошло, держит, new float[]{базаВерх, 0.0F, базаНиз, 0.0F, базаВерх, 0.0F, базаНиз, 0.0F}, вернутьЗа);
    }

    public static float[] шаг(int какая, float прошло, float держит, float[] веки, float вернутьЗа) {
        return шаг(какая, прошло, держит, веки, вернутьЗа, 0.0F);
    }

    public static float[] шаг(int какая, float прошло, float держит, float[] веки, float вернутьЗа, float сонные) {
        return шаг(какая, прошло, держит, веки, вернутьЗа, сонные, 0.0F);
    }

    public static float[] шаг(int какая, float прошло, float держит, float[] веки, float вернутьЗа, float сонные, float сила) {
        int i = Math.abs(какая);
        if (i <= 0 || i > всего() || прошло < 0.0F || прошло >= длится(какая, держит, вернутьЗа)) {
            return null;
        }

        if (i >= 8) {
            return лицо(i, доля(какая, прошло, держит), веки, сонные, сила);
        }

        float базаВерх = Math.max(веки[0], веки[4]);
        float базаНиз = Math.max(веки[2], веки[6]);
        float[] шесть = i == 5 ? испуг(прошло, держит, базаВерх, базаНиз, вернутьЗа) : дельта(какая, доля(какая, прошло, держит), базаВерх, базаНиз);
        float[] из = new float[12];
        System.arraycopy(шесть, 0, из, 0, шесть.length);
        из[6] = шесть[2];
        из[7] = шесть[3];
        if (i == 5) {
            float д = шесть[4];
            из[8] = (1.2F - веки[1]) * д;
            из[10] = (-1.2F - веки[5]) * д;
            из[5] = -1.0628572F * д;
            из[1] = -0.73333335F * д;
        }

        return из;
    }

    private static float[] лицо(int i, float доля, float[] веки, float сонные, float сила) {
        float[] из = new float[12];
        if (доля <= 0.0F) {
            return из;
        }

        float[] к = i > 17 ? Trick.Свои.ВСЕ.get(i - 18).ч() : ЛИЦО[i - 8];
        float верхКартинкиЛ = к[0];
        float верхКартинкиП = к[4];
        if (i == 17) {
            верхКартинкиЛ = -10.0F + 30.0F * Math.max(0.0F, Math.min(1.0F, сила));
            верхКартинкиП = верхКартинкиЛ;
        }

        float верхЛ = сонныйВерх(верхКартинкиЛ, к[2], сонные);
        float верхП = сонныйВерх(верхКартинкиП, к[6], сонные);
        из[2] = (верхЛ - веки[0]) * доля;
        из[8] = (к[1] - веки[1]) * доля;
        из[3] = (к[2] - веки[2]) * доля;
        из[9] = (к[3] - веки[3]) * доля;
        из[6] = (верхП - веки[4]) * доля;
        из[10] = (к[5] - веки[5]) * доля;
        из[7] = (к[6] - веки[6]) * доля;
        из[11] = (к[7] - веки[7]) * доля;
        из[5] = (к[8] - 1.0F) / 0.35F * доля;
        из[1] = к[9] / 1.5F * доля;
        if (i == 16) {
            из[4] = 0.781F * доля;
        }

        if (i == 17) {
            из[4] = 1.025F * доля;
        }

        return из;
    }

    static float сонныйВерх(float верх, float низ, float сонные) {
        return Math.max(верх, Math.min(верх + сонные, 100.0F - низ - 20.0F));
    }

    private static float[] испуг(float прошло, float держит, float базаВерх, float базаНиз, float вернутьЗа) {
        float вернуть = Math.max(0.05F, вернутьЗа);
        float[] из = new float[6];
        float т1 = 0.05F;
        float т2 = т1 + 0.03F;
        float т3 = т2 + 0.09F;
        float т4 = т3 + Math.max(0.0F, держит) * ДЕРЖ_ДОЛЯ[5];
        float сомкнуть = 102.0F - базаНиз - базаВерх;
        float распахВерх = -2.0F - базаВерх;
        float распахНиз = -2.0F - базаНиз;
        if (прошло < т1) {
            из[2] = сглад(прошло / 0.05F) * сомкнуть;
        } else if (прошло < т2) {
            из[2] = сомкнуть;
        } else if (прошло < т3) {
            float д = сглад((прошло - т2) / 0.09F);
            из[2] = сомкнуть + (распахВерх - сомкнуть) * д;
            из[3] = распахНиз * д;
            из[4] = д;
        } else if (прошло < т4) {
            из[2] = распахВерх;
            из[3] = распахНиз;
            из[4] = 1.0F;
        } else {
            float д = сглад(1.0F - (прошло - т4) / вернуть);
            из[2] = распахВерх * д;
            из[3] = распахНиз * д;
            из[4] = д;
        }

        return из;
    }

    public static float доля(int какая, float прошло, float держит) {
        int i = Math.abs(какая);
        if (i > 0 && i <= всего() && !(прошло < 0.0F)) {
            float д1 = выезд(i);
            float д2 = д1 + Math.max(0.0F, держит) * держДоля(i);
            float д3 = д2 + возврат(i);
            if (прошло >= д3) {
                return -1.0F;
            } else if (прошло < д1) {
                return сглад(прошло / д1);
            } else {
                return прошло < д2 ? 1.0F : сглад(1.0F - (прошло - д2) / возврат(i));
            }
        } else {
            return -1.0F;
        }
    }

    public static float[] дельта(int какая, float доля, float базаВерх, float базаНиз) {
        float[] из = new float[6];
        if (доля <= 0.0F) {
            return из;
        }

        float сторона = какая < 0 ? -1.0F : 1.0F;
        switch (Math.abs(какая)) {
            case 1:
                из[0] = доля * 26.0F * сторона;
                break;
            case 2:
                из[1] = -доля * 38.0F;
                из[2] = доля * 10.0F;
                break;
            case 3: {
                float убрать = Math.max(0.0F, 100.0F - базаВерх - базаНиз) * 0.39999998F * доля;
                из[2] = убрать * 0.6F;
                из[3] = убрать * 0.39999998F;
                break;
            }
            case 4:
                из[4] = доля;
            case 5:
            default:
                break;
            case 6:
                из[2] = (-2.0F - базаВерх) * доля;
                из[3] = (-2.0F - базаНиз) * доля;
                из[5] = доля;
                break;
            case 7: {
                float убрать = Math.max(0.0F, 100.0F - базаВерх - базаНиз) * 0.8F * доля;
                из[2] = убрать * 0.6F;
                из[3] = убрать * 0.39999998F;
            }
        }

        return из;
    }

    public static int выбрать(double ровное, float[] веса) {
        float всего = 0.0F;

        for (int i = 0; i < 4 && i < веса.length; i++) {
            всего += Math.max(0.0F, веса[i]);
        }

        if (всего <= 0.0F) {
            return 0;
        }

        double к = ровное * всего;

        for (int i = 0; i < 4 && i < веса.length; i++) {
            к -= Math.max(0.0F, веса[i]);
            if (к <= 0.0) {
                return i + 1;
            }
        }

        return 4;
    }

    private static float сглад(float x) {
        x = Math.max(0.0F, Math.min(1.0F, x));
        return x * x * (3.0F - 2.0F * x);
    }

    private static final class Свои {
        static final List<Trick.Своё> ВСЕ = Trick.прочитатьСвои();
    }

    private record Своё(String имя, float[] ч) {
    }
}
