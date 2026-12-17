package com.radient.tensuraacadamia.quirks.amplivolt;

import com.radient.tensuraacadamia.TensuraAcadamia;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record AmplivoltVisualPayload(int owner, int style, Vec3 from, Vec3 to) implements CustomPacketPayload {
    static final int STEP = 0, SHOCK = 1, FIELD = 2, CHARGE = 3, NET = 4;
    public static final Type<AmplivoltVisualPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "amplivolt_visual"));
    public static final StreamCodec<FriendlyByteBuf, AmplivoltVisualPayload> STREAM_CODEC =
            CustomPacketPayload.codec(AmplivoltVisualPayload::write, AmplivoltVisualPayload::new);

    private AmplivoltVisualPayload(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), buffer.readUnsignedByte(), buffer.readVec3(), buffer.readVec3());
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(owner);
        buffer.writeByte(style);
        buffer.writeVec3(from);
        buffer.writeVec3(to);
    }

    static void send(ServerLevel level, LivingEntity owner, int style, Vec3 from, Vec3 to) {
        PacketDistributor.sendToPlayersNear(level, null, from.x, from.y, from.z, 96,
                new AmplivoltVisualPayload(owner.getId(), style, from, to));
    }

    public static void handle(AmplivoltVisualPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> AmplivoltClient.show(payload));
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
