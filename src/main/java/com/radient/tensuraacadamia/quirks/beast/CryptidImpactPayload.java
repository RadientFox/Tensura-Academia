package com.radient.tensuraacadamia.quirks.beast;

import com.radient.tensuraacadamia.TensuraAcadamia;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CryptidImpactPayload(Vec3 center) implements CustomPacketPayload {
    public static final Type<CryptidImpactPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "cryptid_impact"));
    public static final StreamCodec<FriendlyByteBuf, CryptidImpactPayload> STREAM_CODEC =
            CustomPacketPayload.codec((payload, buffer) -> buffer.writeVec3(payload.center),
                    buffer -> new CryptidImpactPayload(buffer.readVec3()));

    public static void handle(CryptidImpactPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> CryptidImpactClient.show(payload.center));
    }

    @Override public Type<CryptidImpactPayload> type() { return TYPE; }
}
