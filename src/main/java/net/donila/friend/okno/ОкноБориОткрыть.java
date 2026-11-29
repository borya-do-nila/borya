package net.donila.friend.okno;

import net.donila.friend.McFriend;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record ОкноБориОткрыть() implements CustomPacketPayload {
    public static final Type<ОкноБориОткрыть> TYPE = new Type<>(McFriend.id("borya_window_open"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ОкноБориОткрыть> CODEC = StreamCodec.unit(new ОкноБориОткрыть());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
