package com.radient.tensuraacadamia.ability.unique.quirks;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import com.radient.tensuraacadamia.util.AdditiveBoost;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.magic.Element;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.damage.TensuraDamageHelper;
import io.github.manasmods.tensura.damage.TensuraDamageSource;
import io.github.manasmods.tensura.damage.TensuraDamageTypes;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class SprayBottleQuirk extends Skill {

    private static final QuirkSkillsConfig.SprayBottle CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).SprayBottle;

    public static final int LIQUID = 0;
    public static final int STREAM = 1;
    public static final int JET = 2;
    public static final int MIST = 3;
    public static final int MIXTURE = 4;
    static final int MODES = 5;

    public static final int NONE = -1;
    public static final int WATER = 0;
    public static final int POISON = 1;
    public static final int CORROSION = 2;
    public static final int MEDICINAL = 3;
    static final int LIQUIDS = 4;

    public static final String LIQUID_TAG = "Liquid";
    public static final String MAIN_TAG = "MainLiquid";
    public static final String MIXTURE_TAG = "MixtureLiquid";
    private static final String SHOWN_TAG = "LiquidShown";
    private static final int SYNC_STEP = 10;

    private static final ResourceLocation WATER_BOOST = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "spray_bottle_water_boost");
    private static final ResourceLocation POISON_BOOST = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "spray_bottle_poison_boost");
    private static final ResourceLocation CORROSION_BOOST = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "spray_bottle_corrosion_boost");
    private static final ResourceLocation POISON_ATTRIBUTE = ResourceLocation.fromNamespaceAndPath("tensura", "poison_boost");
    private static final ResourceLocation CORROSION_ATTRIBUTE = ResourceLocation.fromNamespaceAndPath("tensura", "corrosion_boost");

    public SprayBottleQuirk() {
        super(Skill.SkillType.UNIQUE);
    }

    public @Nullable ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath("tracadamia", "textures/skill/unique/spray_bottle.png");
    }

    @Override
    public int getMaxMastery() {
        return (int) CONFIG.masteryPoints;
    }

    @Override
    public double getAuraCost(LivingEntity entity, ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case STREAM -> CONFIG.streamAuraCost;
            case JET -> CONFIG.jetAuraCost;
            case MIST -> CONFIG.mistAuraCost;
            default -> 0.0D;
        };
    }

    @Override
    public int getModes(ManasSkillInstance instance) {
        return MODES;
    }

    @Override
    public int nextMode(LivingEntity entity, ManasSkillInstance instance, int mode, boolean reverse) {
        return Math.floorMod(mode + (reverse ? -1 : 1), MODES);
    }

    @Override
    public String getModeId(ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case LIQUID -> "spray_bottle.liquid";
            case STREAM -> "spray_bottle.stream";
            case JET -> "spray_bottle.jet";
            case MIST -> "spray_bottle.mist";
            case MIXTURE -> "spray_bottle.spray_mixture";
            default -> super.getModeId(instance, mode);
        };
    }

    public static Optional<ManasSkillInstance> getSprayBottle(LivingEntity entity) {
        return SkillAPI.getSkillsFrom(entity).getSkill(QuirkSkills.SPRAY_BOTTLE.get()).filter(instance -> instance.getMastery() >= 0.0D);
    }

    @Override
    public boolean canBeToggled(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public void onToggleOn(ManasSkillInstance instance, LivingEntity entity) {
        updateBoosts(instance, entity);
        if (entity.level() instanceof ServerLevel level) {
            FlameCombat.sound(level, entity.position(), SoundEvents.BUCKET_FILL, 1.0F, 1.2F);
        }
    }

    @Override
    public void onToggleOff(ManasSkillInstance instance, LivingEntity entity) {
        updateBoosts(instance, entity);
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        BlueflameQuirk.fixCooldowns(instance, MODES);
        if (!(entity instanceof ServerPlayer)) {
            updateBoosts(instance, entity);
            generate(instance, entity, 100);
            noHelmet(entity);
        }
    }

    @Override
    public void onForgetSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onForgetSkill(instance, entity);
        AdditiveBoost.apply(entity, TensuraAttributes.WATER_BOOST, WATER_BOOST, 0.0D);
        attribute(POISON_ATTRIBUTE).ifPresent(boost -> AdditiveBoost.apply(entity, boost, POISON_BOOST, 0.0D));
        attribute(CORROSION_ATTRIBUTE).ifPresent(boost -> AdditiveBoost.apply(entity, boost, CORROSION_BOOST, 0.0D));
    }

    private static Optional<Holder.Reference<Attribute>> attribute(ResourceLocation id) {
        return BuiltInRegistries.ATTRIBUTE.getHolder(id);
    }

    private static void updateBoosts(ManasSkillInstance instance, LivingEntity entity) {
        double boost = instance.isToggled() ? CONFIG.proficiencyBoost : 0.0D;
        AdditiveBoost.apply(entity, TensuraAttributes.WATER_BOOST, WATER_BOOST, boost);
        attribute(POISON_ATTRIBUTE).ifPresent(attribute -> AdditiveBoost.apply(entity, attribute, POISON_BOOST, boost));
        attribute(CORROSION_ATTRIBUTE).ifPresent(attribute -> AdditiveBoost.apply(entity, attribute, CORROSION_BOOST, boost));
    }

    public static double getLiquid(@Nullable ManasSkillInstance instance) {
        CompoundTag tag = instance == null ? null : instance.getTag();
        return tag == null ? 0.0D : tag.getDouble(LIQUID_TAG);
    }

    public static double getMaxLiquid(ManasSkillInstance instance, LivingEntity entity) {
        return Math.max(1.0D, instance.isMastered(entity) ? CONFIG.maxLiquidMastered : CONFIG.maxLiquid);
    }

    public static int getMain(@Nullable ManasSkillInstance instance) {
        CompoundTag tag = instance == null ? null : instance.getTag();
        return tag == null ? WATER : Math.floorMod(tag.getInt(MAIN_TAG), LIQUIDS);
    }

    public static int getMixture(@Nullable ManasSkillInstance instance) {
        CompoundTag tag = instance == null ? null : instance.getTag();
        if (tag == null || !tag.contains(MIXTURE_TAG)) {
            return NONE;
        }
        int mixture = tag.getInt(MIXTURE_TAG);
        return mixture < 0 || mixture >= LIQUIDS || mixture == getMain(instance) ? NONE : mixture;
    }

    private static void setLiquid(ManasSkillInstance instance, LivingEntity entity, double liquid) {
        CompoundTag tag = instance.getOrCreateTag();
        double clamped = Math.max(0.0D, Math.min(getMaxLiquid(instance, entity), liquid));
        tag.putDouble(LIQUID_TAG, clamped);
        int shown = (int) Math.floor(clamped / SYNC_STEP);
        if (shown != tag.getInt(SHOWN_TAG)) {
            tag.putInt(SHOWN_TAG, shown);
            FlameCombat.dirty(instance, entity);
        }
    }

    public static Component liquidName(int liquid) {
        return Component.translatable(switch (liquid) {
            case POISON -> "tracadamia.skill.spray_bottle.poison";
            case CORROSION -> "tracadamia.skill.spray_bottle.corrosion";
            case MEDICINAL -> "tracadamia.skill.spray_bottle.medicinal";
            case NONE -> "tracadamia.skill.spray_bottle.none";
            default -> "tracadamia.skill.spray_bottle.water";
        });
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }

        switch (mode) {
            case LIQUID -> {
                CompoundTag tag = instance.getOrCreateTag();
                int main = Math.floorMod(getMain(instance) + (entity.isShiftKeyDown() ? -1 : 1), LIQUIDS);
                tag.putInt(MAIN_TAG, main);
                if (tag.contains(MIXTURE_TAG) && tag.getInt(MIXTURE_TAG) == main) {
                    tag.putInt(MIXTURE_TAG, NONE);
                }
                FlameCombat.dirty(instance, entity);
                FlameCombat.message(entity, Component.translatable("tracadamia.skill.spray_bottle.liquid_set", liquidName(main)));
                FlameCombat.sound(level, entity.position(), SoundEvents.BOTTLE_FILL, 0.8F, 1.0F + main * 0.15F);
            }
            case MIXTURE -> {
                CompoundTag tag = instance.getOrCreateTag();
                int main = getMain(instance);
                int mixture = getMixture(instance);
                do {
                    mixture = mixture + 1 >= LIQUIDS ? NONE : mixture + 1;
                } while (mixture == main);
                tag.putInt(MIXTURE_TAG, mixture);
                FlameCombat.dirty(instance, entity);
                FlameCombat.message(entity, Component.translatable("tracadamia.skill.spray_bottle.mixture_set", liquidName(mixture)));
                FlameCombat.sound(level, entity.position(), SoundEvents.BREWING_STAND_BREW, 0.6F, 1.4F);
            }
            case STREAM -> stream(level, instance, entity);
            case JET -> jet(level, instance, entity);
            case MIST -> mist(level, instance, entity);
            default -> {
            }
        }
    }

    private static boolean useLiquid(ManasSkillInstance instance, LivingEntity entity, double amount) {
        if (amount <= 0.0D) {
            return true;
        }
        double liquid = getLiquid(instance);
        if (liquid < amount) {
            FlameCombat.fail(entity, Component.translatable("tracadamia.skill.spray_bottle.empty"));
            return false;
        }
        setLiquid(instance, entity, liquid - amount);
        return true;
    }

    private static Vec3 nozzle(LivingEntity entity) {
        return entity.getEyePosition().add(entity.getLookAngle().scale(0.35D)).subtract(0.0D, 0.05D, 0.0D);
    }

    private static @Nullable LivingEntity firstHit(ServerLevel level, LivingEntity entity, Vec3 from, Vec3 to, boolean anyone) {
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, entity, from, to, new AABB(from, to).inflate(0.6D),
                target -> target instanceof LivingEntity living && living.isAlive() && !living.isSpectator() && (anyone || FlameCombat.canHit(entity, living)), 0.3F);
        return hit != null && hit.getEntity() instanceof LivingEntity living ? living : null;
    }

    private static void stream(ServerLevel level, ManasSkillInstance instance, LivingEntity entity) {
        int main = getMain(instance);
        Vec3 from = entity.getEyePosition();
        Vec3 end = FlameCombat.beamEnd(level, entity, from, entity.getLookAngle(), CONFIG.streamRange);
        LivingEntity target = firstHit(level, entity, from, end, main == MEDICINAL);
        if (!useLiquid(instance, entity, CONFIG.streamLiquid) || EnergyHelper.isOutOfEnergy(entity, instance, STREAM)) {
            return;
        }

        if (target != null) {
            end = target.getBoundingBox().getCenter();
            soak(level, instance, entity, STREAM, target, (float) (instance.isMastered(entity) ? CONFIG.streamDamageMastered : CONFIG.streamDamage));
            if (main != MEDICINAL) {
                FlameCombat.knock(target, entity, instance, entity.getLookAngle(), 1.5D, 0.05D);
            }
        }
        spray(level, entity, instance, SprayPayload.STREAM, end, 0.24F, 10);
        FlameCombat.sound(level, entity.position(), SoundEvents.BUCKET_EMPTY, 1.0F, 1.6F);
        instance.setCoolDown(CONFIG.streamCooldown, STREAM);
        instance.addMasteryPoint(entity);
    }

    private static void jet(ServerLevel level, ManasSkillInstance instance, LivingEntity entity) {
        double liquid = getLiquid(instance);
        double used = Math.min(liquid, getMaxLiquid(instance, entity) * CONFIG.jetLiquidPercent);
        if (used < 1.0D) {
            FlameCombat.fail(entity, Component.translatable("tracadamia.skill.spray_bottle.empty"));
            return;
        }
        if (EnergyHelper.isOutOfEnergy(entity, instance, JET)) {
            return;
        }

        setLiquid(instance, entity, liquid - used);
        int main = getMain(instance);
        Vec3 from = entity.getEyePosition();
        Vec3 end = FlameCombat.beamEnd(level, entity, from, entity.getLookAngle(), CONFIG.jetRange);
        float damage = (float) (used * CONFIG.jetDamagePerLiquid);
        List<LivingEntity> hit = main == MEDICINAL
                ? level.getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(1.0D), target -> target != entity && target.isAlive() && FlameCombat.touches(target.getBoundingBox(), from, end.subtract(from).normalize(), from.distanceTo(end), 0.6D))
                : FlameCombat.inBeam(level, entity, from, end, 0.6D);
        for (LivingEntity target : hit) {
            soak(level, instance, entity, JET, target, damage);
            if (main != MEDICINAL) {
                FlameCombat.knock(target, entity, instance, entity.getLookAngle(), 4.0D, 0.15D);
            }
        }
        spray(level, entity, instance, SprayPayload.JET, end, 0.34F, 14);
        FlameCombat.sound(level, entity.position(), SoundEvents.BUCKET_EMPTY, 1.4F, 0.7F);
        FlameCombat.sound(level, end, SoundEvents.GENERIC_SPLASH, 1.2F, 0.8F);
        FlameCombat.message(entity, Component.translatable("tracadamia.skill.spray_bottle.used", (int) Math.round(used), (int) Math.round(getLiquid(instance))));
        instance.setCoolDown(CONFIG.jetCooldown, JET);
        instance.addMasteryPoint(entity);
    }

    private static void mist(ServerLevel level, ManasSkillInstance instance, LivingEntity entity) {
        int main = getMain(instance);
        Vec3 from = entity.getEyePosition();
        Vec3 end = FlameCombat.beamEnd(level, entity, from, entity.getLookAngle(), CONFIG.mistRange);
        LivingEntity aimed = firstHit(level, entity, from, end, main == MEDICINAL);
        if (aimed != null) {
            end = aimed.getBoundingBox().getCenter();
        }
        if (!useLiquid(instance, entity, CONFIG.mistLiquid) || EnergyHelper.isOutOfEnergy(entity, instance, MIST)) {
            return;
        }

        boolean mastered = instance.isMastered(entity);
        double radius = (mastered ? CONFIG.mistSizeMastered : CONFIG.mistSize) * 0.5D;
        float damage = (float) (mastered ? CONFIG.mistDamageMastered : CONFIG.mistDamage);
        Vec3 center = end;
        List<LivingEntity> hit = level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius + 1.0D),
                target -> target.isAlive() && (main == MEDICINAL || FlameCombat.canHit(entity, target)) && target.getBoundingBox().inflate(radius).contains(center));
        for (LivingEntity target : hit) {
            soak(level, instance, entity, MIST, target, damage);
        }
        spray(level, entity, instance, SprayPayload.MIST, center, (float) radius, 16);
        FlameCombat.sound(level, entity.position(), SoundEvents.BREWING_STAND_BREW, 1.0F, 1.8F);
        FlameCombat.sound(level, center, SoundEvents.FIRE_EXTINGUISH, 0.6F, 1.6F);
        instance.setCoolDown(CONFIG.mistCooldown, MIST);
        instance.addMasteryPoint(entity);
    }

    // Main liquid first
    private static void soak(ServerLevel level, ManasSkillInstance instance, LivingEntity entity, int mode, LivingEntity target, float amount) {
        int main = getMain(instance);
        int mixture = getMixture(instance);
        hit(level, instance, entity, mode, target, amount, main);
        if (mixture != NONE && target.isAlive()) {
            hit(level, instance, entity, mode, target, (float) (amount * CONFIG.mixtureDamagePercent), mixture);
        }
    }

    private static void hit(ServerLevel level, ManasSkillInstance instance, LivingEntity entity, int mode, LivingEntity target, float amount, int liquid) {
        if (amount <= 0.0F) {
            return;
        }
        Vec3 at = target.getBoundingBox().getCenter();
        if (liquid == MEDICINAL) {
            target.heal(amount);
            level.sendParticles(ParticleTypes.HEART, at.x, at.y + target.getBbHeight() * 0.4D, at.z, 2, 0.3D, 0.2D, 0.3D, 0.0D);
            return;
        }
        target.invulnerableTime = 0;
        target.hurt(source(instance, entity, mode, liquid), amount);
    }

    public static DamageSource source(ManasSkillInstance instance, LivingEntity entity, int mode, int liquid) {
        Skill skill = (Skill) instance.getSkill();
        return switch (liquid) {
            case POISON -> skill.createSource(instance, entity, TensuraDamageTypes.FATAL_POISON, mode);
            case CORROSION -> skill.createSource(instance, entity, TensuraDamageTypes.CORROSION, mode);
            default -> {
                DamageSource source = skill.createSource(instance, entity, TensuraDamageTypes.WATER_ELEMENTAL, mode);
                ((TensuraDamageSource) source).tensura$setElement(Element.WATER);
                yield source;
            }
        };
    }

    private static void spray(ServerLevel level, LivingEntity entity, ManasSkillInstance instance, int kind, Vec3 to, float width, int ticks) {
        FlameCombat.send(level, to, new SprayPayload(entity.getId(), nozzle(entity), to, kind, getMain(instance), getMixture(instance), width, ticks));
    }

    // liquid storage
    // if you get hit by water or poison it fills up
    public static boolean isWaterOrPoison(DamageSource source) {
        return TensuraDamageHelper.isWaterDamage(source) || TensuraDamageHelper.isPoison(source) || ((TensuraDamageSource) source).tensura$getElement() == Element.WATER
                || source.getMsgId().contains("water");
    }

    @SubscribeEvent
    public static void onHurt(LivingDamageEvent.Post event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || event.getNewDamage() <= 0.0F || !isWaterOrPoison(event.getSource())) {
            return;
        }
        getSprayBottle(entity).ifPresent(instance -> {
            double before = getLiquid(instance);
            setLiquid(instance, entity, before + event.getNewDamage() * CONFIG.storedDamagePercent);
            if (getLiquid(instance) > before && entity.level() instanceof ServerLevel level) {
                FlameCombat.sound(level, entity.position(), SoundEvents.BOTTLE_FILL, 0.6F, 1.3F);
            }
        });
    }

    private static void generate(ManasSkillInstance instance, LivingEntity entity, int ticks) {
        if (instance.isToggled() && instance.isMastered(entity) && CONFIG.generatedLiquid > 0.0D) {
            setLiquid(instance, entity, getLiquid(instance) + CONFIG.generatedLiquid * ticks / 20.0D);
        }
    }

    private static void noHelmet(LivingEntity entity) {
        ItemStack helmet = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (helmet.isEmpty()) {
            return;
        }
        entity.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        if (entity instanceof Player player) {
            if (!player.getInventory().add(helmet)) {
                player.drop(helmet, false);
            }
            FlameCombat.fail(entity, Component.translatable("tracadamia.skill.spray_bottle.no_helmet"));
        } else {
            entity.spawnAtLocation(helmet);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ManasSkillInstance instance = getSprayBottle(player).orElse(null);
        if (instance == null) {
            return;
        }
        generate(instance, player, 1);
        if (player.tickCount % 5 == 0) {
            noHelmet(player);
        }
        if (player.tickCount % 20 == 0) {
            updateBoosts(instance, player);
            if (getLiquid(instance) > getMaxLiquid(instance, player)) {
                setLiquid(instance, player, getLiquid(instance));
            }
        }
    }

    @EventBusSubscriber(modid = TensuraAcadamia.MODID)
    public static final class SprayPayloads {

        private static final List<SprayPayload> CLIENT_SPRAYS = new ArrayList<>();

        private SprayPayloads() {
        }

        public static List<SprayPayload> getClientSprays() {
            return CLIENT_SPRAYS;
        }

        @SubscribeEvent
        public static void registerPayloads(RegisterPayloadHandlersEvent event) {
            PayloadRegistrar registrar = event.registrar("1");
            registrar.playToClient(SprayPayload.TYPE, SprayPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_SPRAYS.add(payload)));
        }

    }

    public record SprayPayload(int userId, Vec3 from, Vec3 to, int kind, int liquid, int mixture, float width, int ticks) implements CustomPacketPayload {
        public static final int STREAM = 0;
        public static final int JET = 1;
        public static final int MIST = 2;
        public static final Type<SprayPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "spray_bottle_spray"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SprayPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
            buf.writeVarInt(payload.userId());
            buf.writeVec3(payload.from());
            buf.writeVec3(payload.to());
            buf.writeVarInt(payload.kind());
            buf.writeInt(payload.liquid());
            buf.writeInt(payload.mixture());
            buf.writeFloat(payload.width());
            buf.writeVarInt(payload.ticks());
        }, buf -> new SprayPayload(buf.readVarInt(), buf.readVec3(), buf.readVec3(), buf.readVarInt(), buf.readInt(), buf.readInt(), buf.readFloat(), buf.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

}
