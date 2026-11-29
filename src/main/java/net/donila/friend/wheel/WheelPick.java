package net.donila.friend.wheel;

import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record WheelPick(String id, long кровать) implements CustomPacketPayload {
    public static final Type<WheelPick> TYPE = new Type<>(McFriend.id("wheel_pick"));
    public static final StreamCodec<FriendlyByteBuf, WheelPick> CODEC = CustomPacketPayload.codec(WheelPick::write, WheelPick::read);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeUtf(this.id);
        buf.writeLong(this.кровать);
    }

    private static WheelPick read(FriendlyByteBuf buf) {
        return new WheelPick(buf.readUtf(), buf.readLong());
    }
}
