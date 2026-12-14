package com.radient.tensuraacadamia.ability.extra.cloning;

import com.radient.tensuraacadamia.TensuraAcadamia;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public final class CloningPayloads {

    private static @Nullable ClonesPayload clientClones;
    private static @Nullable SequencerPayload clientStatus;
    private static boolean clientAsleep;

    private CloningPayloads() {
    }

    public static @Nullable ClonesPayload takeClientClones() {
        ClonesPayload payload = clientClones;
        clientClones = null;
        return payload;
    }

    public static boolean isClientAsleep() {
        return clientAsleep;
    }

    public static void clearClient() {
        clientClones = null;
        clientStatus = null;
        clientAsleep = false;
    }

    public static @Nullable SequencerPayload clientStatus(int containerId) {
        return clientStatus != null && clientStatus.containerId() == containerId ? clientStatus : null;
    }


    public record Need(ResourceLocation dna, int amount, int have) {
        public boolean met() {
            return this.have < 0 || this.have >= this.amount;
        }

        private static void write(RegistryFriendlyByteBuf buf, Need need) {
            buf.writeResourceLocation(need.dna());
            buf.writeVarInt(need.amount());
            buf.writeInt(need.have());
        }

        private static Need read(RegistryFriendlyByteBuf buf) {
            return new Need(buf.readResourceLocation(), buf.readVarInt(), buf.readInt());
        }
    }

    public record Entry(ResourceLocation quirk, int recipe, List<Need> needs) {
        public boolean ready() {
            return this.needs.stream().allMatch(Need::met);
        }
    }

    public record ClonesPayload(List<Entry> entries) implements CustomPacketPayload {
        public static final Type<ClonesPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "quirk_cloning_clones"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ClonesPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
            buf.writeVarInt(payload.entries().size());
            for (Entry entry : payload.entries()) {
                buf.writeResourceLocation(entry.quirk());
                buf.writeInt(entry.recipe());
                buf.writeVarInt(entry.needs().size());
                for (Need need : entry.needs()) {
                    Need.write(buf, need);
                }
            }
        }, buf -> {
            int count = Math.min(512, buf.readVarInt());
            List<Entry> entries = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                ResourceLocation quirk = buf.readResourceLocation();
                int recipe = buf.readInt();
                int needCount = Math.min(32, buf.readVarInt());
                List<Need> needs = new ArrayList<>();
                for (int j = 0; j < needCount; j++) {
                    needs.add(Need.read(buf));
                }
                entries.add(new Entry(quirk, recipe, needs));
            }
            return new ClonesPayload(entries);
        });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ClonePayload(ResourceLocation quirk, int recipe) implements CustomPacketPayload {
        public static final Type<ClonePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "quirk_cloning_clone"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ClonePayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
            buf.writeResourceLocation(payload.quirk());
            buf.writeInt(payload.recipe());
        }, buf -> new ClonePayload(buf.readResourceLocation(), buf.readInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SequencerPayload(int containerId, int code, int subjectId, String subjectName, List<ResourceLocation> quirks, int success, int nomu, int progress, int duration) implements CustomPacketPayload {
        public static final Type<SequencerPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "dna_sequencer_status"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SequencerPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
            buf.writeVarInt(payload.containerId());
            buf.writeVarInt(payload.code());
            buf.writeInt(payload.subjectId());
            buf.writeUtf(payload.subjectName());
            buf.writeVarInt(payload.quirks().size());
            for (ResourceLocation quirk : payload.quirks()) {
                buf.writeResourceLocation(quirk);
            }
            buf.writeVarInt(payload.success());
            buf.writeVarInt(payload.nomu());
            buf.writeVarInt(payload.progress());
            buf.writeVarInt(payload.duration());
        }, buf -> {
            int containerId = buf.readVarInt();
            int code = buf.readVarInt();
            int subjectId = buf.readInt();
            String subjectName = buf.readUtf();
            int count = Math.min(256, buf.readVarInt());
            List<ResourceLocation> quirks = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                quirks.add(buf.readResourceLocation());
            }
            return new SequencerPayload(containerId, code, subjectId, subjectName, quirks, buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
        });

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record AsleepPayload(boolean asleep) implements CustomPacketPayload {
        public static final Type<AsleepPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "dna_sequencer_asleep"));
        public static final StreamCodec<RegistryFriendlyByteBuf, AsleepPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> buf.writeBoolean(payload.asleep()), buf -> new AsleepPayload(buf.readBoolean()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(ClonesPayload.TYPE, ClonesPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> clientClones = payload));
        registrar.playToClient(SequencerPayload.TYPE, SequencerPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> clientStatus = payload));
        registrar.playToClient(AsleepPayload.TYPE, AsleepPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> clientAsleep = payload.asleep()));
        registrar.playToServer(ClonePayload.TYPE, ClonePayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                QuirkCloningSkill.makeClone(player, payload.quirk(), payload.recipe());
            }
        }));
    }

}
