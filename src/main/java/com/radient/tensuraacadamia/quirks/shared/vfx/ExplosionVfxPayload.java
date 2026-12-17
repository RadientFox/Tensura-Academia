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

public record ExplosionVfxPayload(int follow, int style, int variant, Vec3 position, Vec3 direction,
                                  float size) implements CustomPacketPayload {
    public static final int BLAST = 0;
    public static final int THRUST = 1;
    public static final int BEAM = 2;
    public static final int FLASHBANG = 3;
    public static final int GROUND_FIELD = 4;
    public static final int SPIRAL = 5;
    public static final int IMPACT = 6;

    public static final int NORMAL = 0, CLUSTER = 1;

    public static final Type<ExplosionVfxPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "explosion_vfx"));
    public static final StreamCodec<FriendlyByteBuf, ExplosionVfxPayload> STREAM_CODEC =
            CustomPacketPayload.codec(ExplosionVfxPayload::write, ExplosionVfxPayload::new);

    private ExplosionVfxPayload(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), buffer.readUnsignedByte(), buffer.readUnsignedByte(), buffer.readVec3(),
                buffer.readVec3(), buffer.readFloat());
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(follow);
        buffer.writeByte(style);
        buffer.writeByte(variant);
        buffer.writeVec3(position);
        buffer.writeVec3(direction);
        buffer.writeFloat(size);
    }

    public static void send(ServerLevel level, int style, int variant, Vec3 position, Vec3 direction, double size) {
        send(level, null, style, variant, position, direction, size);
    }

    public static void send(ServerLevel level, Entity follow, int style, int variant, Vec3 position, Vec3 direction,
                            double size) {
        double range = Math.max(96, size * 8);
        PacketDistributor.sendToPlayersNear(level, null, position.x, position.y, position.z, range,
                new ExplosionVfxPayload(follow == null ? -1 : follow.getId(), style, variant, position, direction,
                        (float) size));
    }

    public static void handle(ExplosionVfxPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ExplosionVfxClient.show(payload));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
