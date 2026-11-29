package net.donila.friend.skills;

import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record ОкноШахты() implements CustomPacketPayload {
    public static final Type<ОкноШахты> TYPE = new Type<>(McFriend.id("mine_window_open"));
    public static final StreamCodec<FriendlyByteBuf, ОкноШахты> CODEC = CustomPacketPayload.codec(ОкноШахты::write, ОкноШахты::read);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private void write(FriendlyByteBuf buf) {
    }

    private static ОкноШахты read(FriendlyByteBuf buf) {
        return new ОкноШахты();
    }
}
