package com.radient.tensuraacadamia.quirks.shared.vfx;

import com.radient.tensuraacadamia.TensuraAcadamia;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.concurrent.atomic.AtomicInteger;

public record LightningVfxPayload(int key, int follow, int style, int palette, Vec3 from, Vec3 to,
                                  float scale, int duration) implements CustomPacketPayload {
    public static final int BOLT = 0;
    public static final int AURA = 1;
    public static final int DISCHARGE = 2;
    public static final int POINTER = 3;
    public static final int OVERLOAD = 4;

    public static final int YELLOW = 0, COBALT = 1;

    public static final Type<LightningVfxPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "lightning_vfx"));
    public static final StreamCodec<FriendlyByteBuf, LightningVfxPayload> STREAM_CODEC =
            CustomPacketPayload.codec(LightningVfxPayload::write, LightningVfxPayload::new);

    private static final AtomicInteger NEXT_KEY = new AtomicInteger(1);
    private static final double RANGE = 96;

    private LightningVfxPayload(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), buffer.readVarInt(), buffer.readUnsignedByte(), buffer.readUnsignedByte(),
                buffer.readVec3(), buffer.readVec3(), buffer.readFloat(), buffer.readVarInt());
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(key);
        buffer.writeVarInt(follow);
        buffer.writeByte(style);
        buffer.writeByte(palette);
        buffer.writeVec3(from);
        buffer.writeVec3(to);
        buffer.writeFloat(scale);
        buffer.writeVarInt(duration);
    }

    public static int oneShot() {
        return NEXT_KEY.getAndIncrement() & 0x3FFFFFFF;
    }

    public static int stable(Entity entity, int slot) {
        return 0x40000000 | (entity.getId() * 8 + (slot & 7)) & 0x3FFFFFFF;
    }

    public static void send(ServerLevel level, int key, Entity follow, int style, int palette, Vec3 from, Vec3 to,
                            double scale, int duration) {
        PacketDistributor.sendToPlayersNear(level, null, from.x, from.y, from.z, RANGE,
                new LightningVfxPayload(key, follow == null ? -1 : follow.getId(), style, palette, from, to,
                        (float) scale, duration));
    }

    public static void bolt(ServerLevel level, int palette, Vec3 from, Vec3 to, double width, int duration) {
        send(level, oneShot(), null, BOLT, palette, from, to, width, duration);
    }

    public static void clear(ServerLevel level, int key, Vec3 near) {
        send(level, key, null, BOLT, YELLOW, near, near, 0, 0);
    }

    public static void handle(LightningVfxPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> LightningVfxClient.show(payload));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
