package net.donila.friend.okno;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Meter;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.world.item.ItemStack;

public record ОкноБориСостояние(
    int боря,
    int x,
    int y,
    int z,
    float здоровье,
    float здоровьеИз,
    float сытость,
    float сытостьИз,
    float силы,
    float силыИз,
    String дело,
    ItemStack значок,
    int значокОсобый,
    ItemStack вРуке,
    ItemStack вЛевой,
    float солнце,
    float дождь,
    float гроза,
    float блоки,
    int вещи
) implements CustomPacketPayload {
    public static final Type<ОкноБориСостояние> TYPE = new Type<>(McFriend.id("borya_window_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ОкноБориСостояние> CODEC = StreamCodec.of(
        ОкноБориСостояние::записать, ОкноБориСостояние::прочитать
    );

    public static ОкноБориСостояние из(BoryaEntity б) {
        Meter сыт = б.meters().get("сытость");
        Meter сил = б.meters().get("энергия");
        ДелоСтрокой.Дело дело = ДелоСтрокой.из(б);
        return new ОкноБориСостояние(
            б.getId(),
            б.getBlockX(),
            б.getBlockY(),
            б.getBlockZ(),
            б.getHealth(),
            б.getMaxHealth(),
            сыт == null ? 0.0F : (float)сыт.value(),
            сыт == null ? 0.0F : (float)сыт.max(),
            сил == null ? 0.0F : (float)сил.value(),
            сил == null ? 0.0F : (float)сил.max(),
            дело.строка(),
            дело.значок(),
            дело.особый(),
            б.getMainHandItem().copy(),
            б.getOffhandItem().copy(),
            б.level().dimensionType().timeOfDay(б.level().getDayTime()),
            б.level().getRainLevel(1.0F),
            б.level().getThunderLevel(1.0F),
            б.запасБлоков().доляВОкне(б),
            б.запасДерева().вещиВОкне() | б.запасЖелеза().вОкне()
        );
    }

    private static void записать(RegistryFriendlyByteBuf buf, ОкноБориСостояние с) {
        buf.writeVarInt(с.боря);
        buf.writeVarInt(с.x);
        buf.writeVarInt(с.y);
        buf.writeVarInt(с.z);
        buf.writeFloat(с.здоровье);
        buf.writeFloat(с.здоровьеИз);
        buf.writeFloat(с.сытость);
        buf.writeFloat(с.сытостьИз);
        buf.writeFloat(с.силы);
        buf.writeFloat(с.силыИз);
        buf.writeUtf(с.дело);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, с.значок);
        buf.writeByte(с.значокОсобый);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, с.вРуке);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, с.вЛевой);
        buf.writeFloat(с.солнце);
        buf.writeFloat(с.дождь);
        buf.writeFloat(с.гроза);
        buf.writeFloat(с.блоки);
        buf.writeVarInt(с.вещи);
    }

    private static ОкноБориСостояние прочитать(RegistryFriendlyByteBuf buf) {
        return new ОкноБориСостояние(
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readUtf(),
            ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
            buf.readByte(),
            ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
            ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
            buf.readFloat(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readFloat(),
            buf.readVarInt()
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
