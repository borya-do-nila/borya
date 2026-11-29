package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record ВерстакПоказ(boolean on, boolean печка) implements CustomPacketPayload {
    public static final Type<ВерстакПоказ> TYPE = new Type<>(McFriend.id("table_show"));
    public static final StreamCodec<FriendlyByteBuf, ВерстакПоказ> CODEC = CustomPacketPayload.codec(ВерстакПоказ::write, ВерстакПоказ::read);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeBoolean(this.on);
        buf.writeBoolean(this.печка);
    }

    private static ВерстакПоказ read(FriendlyByteBuf buf) {
        return new ВерстакПоказ(buf.readBoolean(), buf.readBoolean());
    }
}
