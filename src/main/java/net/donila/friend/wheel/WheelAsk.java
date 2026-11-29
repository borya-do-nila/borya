package net.donila.friend.wheel;

import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record WheelAsk(long смотрю) implements CustomPacketPayload {
    public static final long НИКУДА = Long.MIN_VALUE;
    public static final Type<WheelAsk> TYPE = new Type<>(McFriend.id("wheel_ask"));
    public static final StreamCodec<FriendlyByteBuf, WheelAsk> CODEC = CustomPacketPayload.codec(WheelAsk::write, WheelAsk::read);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeLong(this.смотрю);
    }

    private static WheelAsk read(FriendlyByteBuf buf) {
        return new WheelAsk(buf.readLong());
    }
}
