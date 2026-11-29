package net.donila.friend.wheel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record WheelShow(String вопрос, List<WheelShow.Ответ> ответы, long кровать) implements CustomPacketPayload {
    public static final String ПАПКА = "папка:";
    public static final Type<WheelShow> TYPE = new Type<>(McFriend.id("wheel_show"));
    public static final StreamCodec<FriendlyByteBuf, WheelShow> CODEC = CustomPacketPayload.codec(WheelShow::write, WheelShow::read);

    public static List<WheelShow.Ответ> вПапке(List<WheelShow.Ответ> все, String папка) {
        List<WheelShow.Ответ> круг = new ArrayList<>();
        Set<String> уже = new HashSet<>();
        String начало = папка.isEmpty() ? "" : папка + "/";

        for (WheelShow.Ответ о : все) {
            if (о.папка().equals(папка)) {
                круг.add(о);
            } else if (о.папка().startsWith(начало) && о.папка().length() > начало.length()) {
                int конец = о.папка().indexOf(47, начало.length());
                String путь = конец < 0 ? о.папка() : о.папка().substring(0, конец);
                if (уже.add(путь)) {
                    круг.add(new WheelShow.Ответ("папка:" + путь, путь.substring(начало.length()), true, "", папка));
                }
            }
        }

        return круг;
    }

    public static String имяПапки(String папка) {
        return папка.substring(папка.lastIndexOf(47) + 1);
    }

    public static String выше(String папка) {
        int i = папка.lastIndexOf(47);
        return i < 0 ? "" : папка.substring(0, i);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeUtf(this.вопрос);
        buf.writeVarInt(this.ответы.size());

        for (WheelShow.Ответ о : this.ответы) {
            buf.writeUtf(о.id());
            buf.writeUtf(о.текст());
            buf.writeBoolean(о.можно());
            buf.writeUtf(о.почему());
            buf.writeUtf(о.папка());
        }

        buf.writeLong(this.кровать);
    }

    private static WheelShow read(FriendlyByteBuf buf) {
        String вопрос = buf.readUtf();
        int n = buf.readVarInt();
        List<WheelShow.Ответ> ответы = new ArrayList<>(n);

        for (int i = 0; i < n; i++) {
            ответы.add(new WheelShow.Ответ(buf.readUtf(), buf.readUtf(), buf.readBoolean(), buf.readUtf(), buf.readUtf()));
        }

        return new WheelShow(вопрос, ответы, buf.readLong());
    }

    public record Ответ(String id, String текст, boolean можно, String почему, String папка) {
        public Ответ(String id, String текст, boolean можно, String почему) {
            this(id, текст, можно, почему, "");
        }

        public boolean папкаЛи() {
            return this.id.startsWith("папка:");
        }

        public String открывает() {
            return this.id.substring("папка:".length());
        }
    }
}
