package net.donila.friend.okno;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record ОкноБориМир(int боря, List<ОкноБориМир.Кусок> куски, long[] убрать) implements CustomPacketPayload {
    public static final Type<ОкноБориМир> TYPE = new Type<>(McFriend.id("borya_window_world"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ОкноБориМир> CODEC = StreamCodec.of(ОкноБориМир::записать, ОкноБориМир::прочитать);

    private static void записать(RegistryFriendlyByteBuf buf, ОкноБориМир м) {
        buf.writeVarInt(м.боря);
        buf.writeVarInt(м.куски.size());

        for (ОкноБориМир.Кусок к : м.куски) {
            buf.writeLong(к.где);
            buf.writeByteArray(к.блоки);
            buf.writeByteArray(к.небо);
            buf.writeByteArray(к.свет);
        }

        buf.writeVarInt(м.убрать.length);

        for (long где : м.убрать) {
            buf.writeLong(где);
        }
    }

    private static ОкноБориМир прочитать(RegistryFriendlyByteBuf buf) {
        int боря = buf.readVarInt();
        int сколько = buf.readVarInt();
        List<ОкноБориМир.Кусок> куски = new ArrayList<>(сколько);

        for (int i = 0; i < сколько; i++) {
            куски.add(new ОкноБориМир.Кусок(buf.readLong(), buf.readByteArray(), buf.readByteArray(), buf.readByteArray()));
        }

        long[] убрать = new long[buf.readVarInt()];

        for (int i = 0; i < убрать.length; i++) {
            убрать[i] = buf.readLong();
        }

        return new ОкноБориМир(боря, куски, убрать);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record Кусок(long где, byte[] блоки, byte[] небо, byte[] свет) {
    }
}
