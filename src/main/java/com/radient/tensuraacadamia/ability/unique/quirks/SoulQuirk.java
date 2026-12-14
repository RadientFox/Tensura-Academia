package com.radient.tensuraacadamia.ability.unique.quirks;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.entity.PinoEntity;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import com.radient.tensuraacadamia.util.AdditiveBoost;
import com.radient.tensuraacadamia.util.Modifiers;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.effect.template.TensuraMobEffect;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.registry.effect.TensuraMobEffects;
import io.github.manasmods.tensura.registry.sound.TensuraSoundEvents;
import io.github.manasmods.tensura.util.ObjectSelectionHelper;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class SoulQuirk extends Skill {

    private static final QuirkSkillsConfig.Soul CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).Soul;

    static final int COURIER = 0;
    static final int DECOY = 1;
    static final int SUPPORT = 2;
    static final int SCOUT = 3;
    static final int RECOVERY = 4;
    static final int MODES = 5;

    private static final ResourceLocation SOUL_HEALTH = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "soul_boost_health");
    private static final ResourceLocation SOUL_REGEN = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "soul_boost_regen");

    public SoulQuirk() {
        super(Skill.SkillType.UNIQUE);
    }

    public @Nullable ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath("tracadamia", "textures/skill/unique/soul.png");
    }

    @Override
    public int getMaxMastery() {
        return (int) CONFIG.masteryPoints;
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
            case COURIER -> "soul.courier";
            case DECOY -> "soul.decoy";
            case SUPPORT -> "soul.support";
            case SCOUT -> "soul.scout";
            case RECOVERY -> "soul.recovery";
            default -> super.getModeId(instance, mode);
        };
    }

    public static Optional<ManasSkillInstance> getSoul(LivingEntity entity) {
        return SkillAPI.getSkillsFrom(entity).getSkill(QuirkSkills.SOUL.get()).filter(instance -> instance.getMastery() >= 0.0D);
    }

    static @Nullable LivingEntity aimed(LivingEntity user, double range) {
        return ObjectSelectionHelper.getTargetingEntity(user, range, false, true);
    }

    @Override
    public boolean canBeToggled(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public void onToggleOn(ManasSkillInstance instance, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            Pino.summon(player, instance);
        }
    }

    @Override
    public void onToggleOff(ManasSkillInstance instance, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            Pino.dismiss(player, instance);
        }
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (!(entity instanceof ServerPlayer player)) {
            return;
        }

        switch (mode) {
            case COURIER -> Pino.toggleCourier(player, instance);
            case DECOY -> Pino.decoy(player, instance);
            case SUPPORT -> Pino.support(player, instance);
            case SCOUT -> Pino.scout(player, instance, player.isShiftKeyDown());
            case RECOVERY -> Pino.recovery(player, instance, player.isShiftKeyDown());
            default -> {
            }
        }
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        soulBoost(entity, true);
        if (instance.isToggled()) {
            instance.addMasteryPoint(entity);
        }
    }

    @Override
    public void onLearnSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onLearnSkill(instance, entity);
        if (instance.getMastery() >= 0.0D) {
            soulBoost(entity, true);
        }
    }

    @Override
    public void onForgetSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onForgetSkill(instance, entity);
        soulBoost(entity, false);
        if (entity instanceof ServerPlayer player) {
            Pino.forget(player);
        }
    }

    private static void soulBoost(LivingEntity entity, boolean on) {
        Modifiers.set(entity, TensuraAttributes.MAX_SPIRITUAL_HEALTH, SOUL_HEALTH, on ? CONFIG.soulHealthMultiplier - 1.0D : 0.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        Modifiers.set(entity, TensuraAttributes.SPIRITUAL_HEALTH_REGENERATION, SOUL_REGEN, on ? CONFIG.soulRegenMultiplier - 1.0D : 0.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        ManasSkillInstance instance = getSoul(player).orElse(null);
        if (instance == null) {
            return;
        }
        if (player.tickCount % 20 == 0) {
            soulBoost(player, true);
        }
        Pino.tick(player, instance);
    }

    @EventBusSubscriber(modid = TensuraAcadamia.MODID)
    public static final class Pino {

        private static final QuirkSkillsConfig.Soul CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).Soul;

        public static final String STATE_TAG = "PinoState";
        public static final String COLOR_TAG = "PinoColor";
        private static final String COMMAND_TAG = "PinoCommand";
        private static final String REVIVE_TAG = "PinoRevive";
        private static final String COURIER_TAG = "Courier";

        public static final int RESTING = 0;
        public static final int OUT = 1;
        public static final int DEAD = 2;

        private static final int NONE = 0;
        private static final int COURIER = 1;
        private static final int DECOY = 2;
        private static final int SUPPORT = 3;
        private static final int SCOUT = 4;
        private static final int RECOVERY = 5;
        private static final int RETURN = 6;

        private static final double ARRIVE = 1.0D;
        private static final double HOVER = 1.0D;
        private static final double LEASH = 128.0D;
        private static final int REVEAL_TICKS = 60;
        private static final int REGEN_TICKS = 40;
        private static final ResourceLocation SUPPORT_BOOST = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "soul_support_boost");
        private static final ResourceLocation REVEALED = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "soul_scout_reveal");

        private static final List<Holder<Attribute>> BOOSTS = List.of(TensuraAttributes.EARTH_BOOST, TensuraAttributes.DARKNESS_BOOST, TensuraAttributes.FLAME_BOOST,
                TensuraAttributes.LIGHT_BOOST, TensuraAttributes.SPACE_BOOST, TensuraAttributes.WATER_BOOST, TensuraAttributes.WIND_BOOST, TensuraAttributes.GRAVITY_BOOST,
                TensuraAttributes.LIGHTNING_BOOST, TensuraAttributes.SOUND_BOOST);

        private static final class Flight {
            private final ServerPlayer owner;
            private final ManasSkillInstance instance;
            private final PinoEntity pino;
            private final Set<Integer> spotted = new HashSet<>();
            private int command;
            private long end;
            private @Nullable LivingEntity target;
            private Vec3 point = Vec3.ZERO;
            private @Nullable ItemEntity item;
            private boolean carrying;
            private boolean controlling;
            private @Nullable SoulPayloads.ControlPayload input;
            private @Nullable LivingEntity boosted;
            private int ticks;

            private Flight(ServerPlayer owner, ManasSkillInstance instance, PinoEntity pino) {
                this.owner = owner;
                this.instance = instance;
                this.pino = pino;
            }
        }

        private record Reveal(LivingEntity target, long until) {}

        private static final Map<UUID, Flight> FLIGHTS = new HashMap<>();
        private static final List<Reveal> REVEALS = new ArrayList<>();
        private static final Set<LivingEntity> HEALING = new HashSet<>();

        private Pino() {
        }

        public static boolean isTracked(PinoEntity pino) {
            Flight flight = pino.getMaster() == null ? null : FLIGHTS.get(pino.getMaster());
            return flight != null && flight.pino == pino;
        }

        public static boolean isHealing(LivingEntity entity) {
            return !HEALING.isEmpty() && HEALING.contains(entity);
        }

        public static int getState(@Nullable ManasSkillInstance instance) {
            CompoundTag tag = instance == null ? null : instance.getTag();
            return tag == null ? RESTING : tag.getInt(STATE_TAG);
        }

        public static boolean isOnShoulder(LivingEntity entity) {
            ManasSkillInstance instance = SoulQuirk.getSoul(entity).filter(ManasSkillInstance::isToggled).orElse(null);
            return instance != null && getState(instance) == RESTING;
        }

        public static int getColor(LivingEntity entity) {
            CompoundTag tag = SoulQuirk.getSoul(entity).map(ManasSkillInstance::getTag).orElse(null);
            return tag == null ? 0 : tag.getInt(COLOR_TAG);
        }

        static boolean isCourier(ManasSkillInstance instance) {
            CompoundTag tag = instance.getTag();
            return tag != null && tag.getBoolean(COURIER_TAG);
        }

        private static void dirty(ManasSkillInstance instance, LivingEntity entity) {
            instance.markDirty();
            SkillAPI.getSkillsFrom(entity).markDirty();
        }

        private static void setState(ManasSkillInstance instance, LivingEntity owner, int state) {
            CompoundTag tag = instance.getOrCreateTag();
            if (tag.getInt(STATE_TAG) != state) {
                tag.putInt(STATE_TAG, state);
                dirty(instance, owner);
            }
        }

        private static void message(ServerPlayer owner, Component message) {
            owner.displayClientMessage(message, true);
        }

        private static void fail(ServerPlayer owner, Component message) {
            owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(), TensuraSoundEvents.GENERIC_CAST_FAIL.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            message(owner, message.copy().withStyle(ChatFormatting.RED));
        }

        private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
            level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
        }

        static Vec3 shoulder(LivingEntity owner) {
            float yaw = owner.yBodyRot * Mth.DEG_TO_RAD;
            Vec3 left = new Vec3(Mth.cos(yaw), 0.0D, Mth.sin(yaw));
            return owner.position().add(0.0D, owner.getBbHeight() * (owner.isCrouching() ? 0.78D : 0.86D), 0.0D).add(left.scale(0.42D * owner.getScale()));
        }

        private static void wisp(ServerLevel level, Vec3 at, int count) {
            level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, count, 0.2D, 0.2D, 0.2D, 0.02D);
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, count, 0.15D, 0.15D, 0.15D, 0.03D);
        }

        static void summon(ServerPlayer owner, ManasSkillInstance instance) {
            CompoundTag tag = instance.getOrCreateTag();
            tag.putInt(COLOR_TAG, Mth.clamp(CONFIG.pinoColor, 0, Parrot.Variant.values().length - 1));
            if (getState(instance) != DEAD) {
                setState(instance, owner, RESTING);
            }
            dirty(instance, owner);
            Vec3 at = shoulder(owner);
            wisp(owner.serverLevel(), at, 8);
            sound(owner.serverLevel(), at, SoundEvents.PARROT_AMBIENT, 1.0F, 1.1F);
            sound(owner.serverLevel(), at, SoundEvents.SOUL_ESCAPE.value(), 0.8F, 1.4F);
        }

        static void dismiss(ServerPlayer owner, ManasSkillInstance instance) {
            Flight flight = FLIGHTS.get(owner.getUUID());
            if (flight != null) {
                land(flight, false);
            }
            CompoundTag tag = instance.getOrCreateTag();
            tag.remove(COURIER_TAG);
            if (getState(instance) != DEAD) {
                setState(instance, owner, RESTING);
            }
            dirty(instance, owner);
            wisp(owner.serverLevel(), shoulder(owner), 8);
        }

        private static boolean ready(ServerPlayer owner, ManasSkillInstance instance) {
            if (!instance.isToggled()) {
                fail(owner, Component.translatable("tracadamia.skill.soul.not_summoned"));
                return false;
            }
            if (getState(instance) == DEAD) {
                long left = Math.max(0L, instance.getOrCreateTag().getLong(REVIVE_TAG) - owner.level().getGameTime());
                fail(owner, Component.translatable("tracadamia.skill.soul.reviving", (left + 19L) / 20L));
                return false;
            }
            return true;
        }

        private static Flight launch(ServerPlayer owner, ManasSkillInstance instance, int command) {
            Flight flight = FLIGHTS.get(owner.getUUID());
            if (flight != null) {
                dropItem(flight);
                stopControl(flight);
                clearSupport(flight);
                endCommand(flight);
            } else {
                PinoEntity pino = new PinoEntity(PinoEntity.TYPE.get(), owner.level());
                pino.setMaster(owner);
                pino.setVariant(Parrot.Variant.byId(instance.getOrCreateTag().getInt(COLOR_TAG)));
                Vec3 at = shoulder(owner);
                pino.moveTo(at.x, at.y, at.z, owner.getYRot(), 0.0F);
                double health = Math.max(1.0D, owner.getMaxHealth() * CONFIG.pinoHealthPercent);
                AttributeInstance maxHealth = pino.getAttribute(Attributes.MAX_HEALTH);
                if (maxHealth != null) {
                    maxHealth.setBaseValue(health);
                }
                pino.setHealth((float) health);
                flight = new Flight(owner, instance, pino);
                FLIGHTS.put(owner.getUUID(), flight);
                owner.level().addFreshEntity(pino);
                wisp(owner.serverLevel(), at, 6);
            }

            flight.command = command;
            flight.ticks = 0;
            flight.spotted.clear();
            instance.getOrCreateTag().putInt(COMMAND_TAG, command);
            setState(instance, owner, OUT);
            sound(owner.serverLevel(), flight.pino.position(), SoundEvents.PARROT_AMBIENT, 1.0F, 1.3F);
            sound(owner.serverLevel(), flight.pino.position(), SoundEvents.PARROT_FLY, 1.0F, 1.0F);
            instance.addMasteryPoint(owner);
            return flight;
        }

        private static void endCommand(Flight flight) {
            int mode = switch (flight.command) {
                case DECOY -> SoulQuirk.DECOY;
                case SUPPORT -> SoulQuirk.SUPPORT;
                case SCOUT -> SoulQuirk.SCOUT;
                default -> -1;
            };
            int cooldown = switch (flight.command) {
                case DECOY -> CONFIG.decoyCooldown;
                case SUPPORT -> CONFIG.supportCooldown;
                case SCOUT -> CONFIG.scoutCooldown;
                default -> 0;
            };
            if (mode >= 0 && cooldown > 0) {
                flight.instance.setCoolDown(cooldown, mode);
                dirty(flight.instance, flight.owner);
            }
        }

        private static void recall(Flight flight) {
            dropItem(flight);
            stopControl(flight);
            clearSupport(flight);
            endCommand(flight);
            flight.command = RETURN;
            flight.target = null;
            flight.instance.getOrCreateTag().putInt(COMMAND_TAG, RETURN);
        }

        private static void land(Flight flight, boolean home) {
            dropItem(flight);
            stopControl(flight);
            clearSupport(flight);
            if (flight.command != RETURN) {
                endCommand(flight);
            }
            FLIGHTS.remove(flight.owner.getUUID());
            HEALING.remove(flight.target);
            if (!flight.pino.isRemoved()) {
                wisp(flight.owner.serverLevel(), flight.pino.position(), home ? 4 : 8);
                flight.pino.discard();
            }
            flight.instance.getOrCreateTag().putInt(COMMAND_TAG, NONE);
            if (getState(flight.instance) != DEAD) {
                setState(flight.instance, flight.owner, RESTING);
            }
            if (home) {
                sound(flight.owner.serverLevel(), shoulder(flight.owner), SoundEvents.PARROT_AMBIENT, 0.8F, 1.5F);
            }
        }

        public static void onDeath(PinoEntity pino) {
            Flight flight = pino.getMaster() == null ? null : FLIGHTS.get(pino.getMaster());
            if (flight == null || flight.pino != pino) {
                return;
            }

            int seconds = flight.command == RECOVERY ? CONFIG.recoveryReviveSeconds : CONFIG.reviveSeconds;
            dropItem(flight);
            stopControl(flight);
            clearSupport(flight);
            endCommand(flight);
            FLIGHTS.remove(flight.owner.getUUID());
            HEALING.remove(flight.target);
            CompoundTag tag = flight.instance.getOrCreateTag();
            tag.putLong(REVIVE_TAG, flight.owner.level().getGameTime() + seconds * 20L);
            tag.putInt(COMMAND_TAG, NONE);
            setState(flight.instance, flight.owner, DEAD);
            dirty(flight.instance, flight.owner);
            wisp(flight.owner.serverLevel(), pino.position(), 12);
            fail(flight.owner, Component.translatable("tracadamia.skill.soul.died", seconds));
        }

        static void toggleCourier(ServerPlayer owner, ManasSkillInstance instance) {
            if (!ready(owner, instance)) {
                return;
            }

            CompoundTag tag = instance.getOrCreateTag();
            boolean on = !tag.getBoolean(COURIER_TAG);
            tag.putBoolean(COURIER_TAG, on);
            dirty(instance, owner);
            Flight flight = FLIGHTS.get(owner.getUUID());
            if (!on && flight != null && flight.command == COURIER) {
                recall(flight);
            }
            message(owner, Component.translatable(on ? "tracadamia.skill.soul.courier_on" : "tracadamia.skill.soul.courier_off"));
            sound(owner.serverLevel(), shoulder(owner), SoundEvents.PARROT_AMBIENT, 0.8F, on ? 1.4F : 0.9F);
        }

        static void decoy(ServerPlayer owner, ManasSkillInstance instance) {
            if (!ready(owner, instance)) {
                return;
            }
            Flight current = FLIGHTS.get(owner.getUUID());
            if (current != null && current.command == DECOY) {
                recall(current);
                return;
            }

            Vec3 eye = owner.getEyePosition();
            Vec3 end = eye.add(owner.getViewVector(1.0F).scale(CONFIG.decoyRange));
            BlockHitResult hit = owner.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
            Vec3 spot = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation().subtract(owner.getViewVector(1.0F).scale(0.5D));
            Vec3 ground = groundBelow(owner.serverLevel(), spot);
            Flight flight = launch(owner, instance, DECOY);
            flight.point = ground.add(0.0D, HOVER, 0.0D);
            flight.end = owner.level().getGameTime() + CONFIG.decoySeconds * 20L;
        }

        static void support(ServerPlayer owner, ManasSkillInstance instance) {
            if (!ready(owner, instance)) {
                return;
            }

            Flight current = FLIGHTS.get(owner.getUUID());
            LivingEntity target = SoulQuirk.aimed(owner, CONFIG.supportRange);
            if (current != null && current.command == SUPPORT && (target == null || target == current.target)) {
                recall(current);
                return;
            }
            if (target == null) {
                fail(owner, Component.translatable("tracadamia.skill.soul.no_target"));
                return;
            }

            Flight flight = launch(owner, instance, SUPPORT);
            flight.target = target;
            flight.end = Long.MAX_VALUE;
            message(owner, Component.translatable("tracadamia.skill.soul.support", target.getDisplayName()));
        }

        static void scout(ServerPlayer owner, ManasSkillInstance instance, boolean control) {
            if (!ready(owner, instance)) {
                return;
            }

            Flight current = FLIGHTS.get(owner.getUUID());
            if (current != null && current.command == SCOUT) {
                if (control && !current.controlling) {
                    startControl(current);
                } else if (control) {
                    stopControl(current);
                } else {
                    recall(current);
                }
                return;
            }

            Vec3 eye = owner.getEyePosition();
            Vec3 look = owner.getViewVector(1.0F);
            BlockHitResult hit = owner.level().clip(new ClipContext(eye, eye.add(look.scale(CONFIG.scoutRange)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
            Vec3 spot = hit.getType() == HitResult.Type.MISS ? eye.add(look.scale(CONFIG.scoutRange)) : hit.getLocation().subtract(look.scale(1.0D));
            Flight flight = launch(owner, instance, SCOUT);
            flight.point = spot.add(0.0D, 6.0D, 0.0D);
            flight.end = owner.level().getGameTime() + CONFIG.scoutSeconds * 20L;
            if (control) {
                startControl(flight);
            }
            message(owner, Component.translatable("tracadamia.skill.soul.scout"));
        }

        static void recovery(ServerPlayer owner, ManasSkillInstance instance, boolean self) {
            if (!ready(owner, instance)) {
                return;
            }

            LivingEntity target = self ? owner : SoulQuirk.aimed(owner, CONFIG.recoveryRange);
            if (target == null) {
                fail(owner, Component.translatable("tracadamia.skill.soul.no_target"));
                return;
            }

            Flight flight = launch(owner, instance, RECOVERY);
            flight.target = target;
            flight.end = owner.level().getGameTime() + CONFIG.recoverySeconds * 20L;
            instance.setCoolDown(CONFIG.recoveryCooldown, SoulQuirk.RECOVERY);
            dirty(instance, owner);
            message(owner, Component.translatable("tracadamia.skill.soul.recovery", target.getDisplayName()));
        }

        static void control(ServerPlayer owner, SoulPayloads.ControlPayload payload) {
            Flight flight = FLIGHTS.get(owner.getUUID());
            if (flight != null && flight.controlling) {
                flight.input = payload;
            }
        }

        private static void startControl(Flight flight) {
            flight.controlling = true;
            flight.input = null;
            PacketDistributor.sendToPlayer(flight.owner, new SoulPayloads.CameraPayload(flight.pino.getId()));
            sound(flight.owner.serverLevel(), flight.owner.position(), SoundEvents.PARROT_AMBIENT, 0.8F, 1.6F);
        }

        private static void stopControl(Flight flight) {
            if (!flight.controlling) {
                return;
            }
            flight.controlling = false;
            flight.input = null;
            PacketDistributor.sendToPlayer(flight.owner, new SoulPayloads.CameraPayload(-1));
        }

        private static void dropItem(Flight flight) {
            ItemEntity item = flight.item;
            flight.item = null;
            if (item != null && flight.carrying && item.isAlive()) {
                item.setNoGravity(false);
                item.setPickUpDelay(10);
            }
            flight.carrying = false;
        }

        private static void clearSupport(Flight flight) {
            if (flight.boosted != null) {
                for (Holder<Attribute> boost : BOOSTS) {
                    AdditiveBoost.apply(flight.boosted, boost, SUPPORT_BOOST, 0.0D);
                }
                flight.boosted = null;
            }
        }

        private static Vec3 groundBelow(ServerLevel level, Vec3 at) {
            BlockHitResult hit = level.clip(new ClipContext(at, at.add(0.0D, -24.0D, 0.0D), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, CollisionContext.empty()));
            return hit.getType() == HitResult.Type.MISS ? at : hit.getLocation();
        }

        static void tick(ServerPlayer owner, ManasSkillInstance instance) {
            ServerLevel level = owner.serverLevel();
            long now = level.getGameTime();
            CompoundTag tag = instance.getOrCreateTag();
            if (getState(instance) == DEAD && now >= tag.getLong(REVIVE_TAG)) {
                setState(instance, owner, RESTING);
                if (instance.isToggled()) {
                    wisp(level, shoulder(owner), 10);
                    sound(level, shoulder(owner), SoundEvents.PARROT_AMBIENT, 1.0F, 1.2F);
                    message(owner, Component.translatable("tracadamia.skill.soul.revived"));
                }
            }

            Flight flight = FLIGHTS.get(owner.getUUID());
            if (!instance.isToggled() || !owner.isAlive()) {
                if (flight != null) {
                    land(flight, false);
                }
                return;
            }

            if (flight == null) {
                if (getState(instance) == OUT) {
                    setState(instance, owner, RESTING);
                }
                if (getState(instance) == RESTING && isCourier(instance) && now % 10L == 0L) {
                    ItemEntity item = findItem(owner, null);
                    if (item != null) {
                        Flight courier = launch(owner, instance, COURIER);
                        courier.item = item;
                    }
                }
                return;
            }

            tickFlight(level, flight, now);
        }

        private static @Nullable ItemEntity findItem(ServerPlayer owner, @Nullable ItemEntity except) {
            double half = CONFIG.courierRange * 0.5D;
            AABB area = owner.getBoundingBox().inflate(half, 4.0D, half);
            return owner.level().getEntitiesOfClass(ItemEntity.class, area, item -> item != except && item.isAlive() && !item.hasPickUpDelay() && !isClaimed(item)
                            && !(item.getOwner() == owner && item.getAge() < 200) && !item.isNoGravity())
                    .stream().min(Comparator.comparingDouble(item -> item.distanceToSqr(owner))).orElse(null);
        }

        private static boolean isClaimed(ItemEntity item) {
            for (Flight flight : FLIGHTS.values()) {
                if (flight.item == item) {
                    return true;
                }
            }
            return false;
        }

        private static void tickFlight(ServerLevel level, Flight flight, long now) {
            PinoEntity pino = flight.pino;
            ServerPlayer owner = flight.owner;
            if (pino.isRemoved() || !pino.isAlive()) {
                if (FLIGHTS.get(owner.getUUID()) == flight) {
                    land(flight, false);
                }
                return;
            }
            if (pino.level() != owner.level() || pino.distanceToSqr(owner) > LEASH * LEASH) {
                land(flight, false);
                return;
            }

            flight.ticks++;
            double speed = CONFIG.pinoSpeed / 20.0D;
            switch (flight.command) {
                case COURIER -> tickCourier(level, flight, speed);
                case DECOY -> {
                    if (now >= flight.end) {
                        recall(flight);
                        break;
                    }
                    Vec3 hover = flight.point.add(Math.cos(flight.ticks * 0.15D) * 0.6D, Math.sin(flight.ticks * 0.2D) * 0.25D, Math.sin(flight.ticks * 0.15D) * 0.6D);
                    fly(pino, hover, speed);
                    if (flight.ticks % 5 == 0) {
                        taunt(level, flight);
                    }
                    if (flight.ticks % 30 == 0) {
                        sound(level, pino.position(), SoundEvents.PARROT_AMBIENT, 1.2F, 0.9F + pino.getRandom().nextFloat() * 0.4F);
                    }
                }
                case SUPPORT -> {
                    LivingEntity target = flight.target;
                    if (target == null || !target.isAlive() || target.level() != owner.level() || target.distanceToSqr(owner) > CONFIG.supportRange * CONFIG.supportRange * 4.0D) {
                        recall(flight);
                        break;
                    }
                    orbit(pino, target, flight.ticks, speed);
                    boolean close = pino.distanceToSqr(target) < 16.0D;
                    if (close && flight.boosted != target) {
                        clearSupport(flight);
                        flight.boosted = target;
                    }
                    if (close) {
                        double boost = flight.instance.isMastered(owner) ? CONFIG.supportBoostMastered : CONFIG.supportBoost;
                        for (Holder<Attribute> attribute : BOOSTS) {
                            AdditiveBoost.apply(target, attribute, SUPPORT_BOOST, boost);
                        }
                        if (flight.ticks % 10 == 0) {
                            level.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY(0.6D), target.getZ(), 3, target.getBbWidth() * 0.4D, target.getBbHeight() * 0.3D, target.getBbWidth() * 0.4D, 0.01D);
                            level.sendParticles(ParticleTypes.SOUL, target.getX(), target.getY(0.2D), target.getZ(), 1, 0.3D, 0.1D, 0.3D, 0.01D);
                        }
                        if (flight.ticks % 100 == 0) {
                            flight.instance.addMasteryPoint(owner);
                        }
                    }
                }
                case SCOUT -> {
                    if (now >= flight.end) {
                        recall(flight);
                        break;
                    }
                    if (flight.controlling) {
                        steer(flight, speed);
                    } else {
                        double angle = flight.ticks * 0.06D;
                        fly(pino, flight.point.add(Math.cos(angle) * 5.0D, Math.sin(flight.ticks * 0.1D) * 0.5D, Math.sin(angle) * 5.0D), speed);
                    }
                    if (flight.ticks % 10 == 0) {
                        spot(level, flight, now);
                    }
                }
                case RECOVERY -> {
                    LivingEntity target = flight.target;
                    if (now >= flight.end || target == null || !target.isAlive() || target.level() != owner.level()) {
                        HEALING.remove(target);
                        recall(flight);
                        break;
                    }
                    orbit(pino, target, flight.ticks, speed);
                    if (pino.distanceToSqr(target) < 16.0D) {
                        HEALING.add(target);
                        if (flight.ticks % 10 == 0) {
                            heal(flight, target);
                        }
                    } else {
                        HEALING.remove(target);
                    }
                }
                case RETURN -> {
                    Vec3 home = shoulder(owner);
                    fly(pino, home, speed * 1.4D);
                    if (pino.position().distanceTo(home) <= ARRIVE + 0.3D) {
                        land(flight, true);
                    }
                }
                default -> recall(flight);
            }

            if (flight.ticks % 6 == 0 && !pino.isRemoved()) {
                level.sendParticles(ParticleTypes.END_ROD, pino.getX(), pino.getY(0.5D), pino.getZ(), 1, 0.1D, 0.1D, 0.1D, 0.0D);
            }
        }

        private static void tickCourier(ServerLevel level, Flight flight, double speed) {
            PinoEntity pino = flight.pino;
            ServerPlayer owner = flight.owner;
            if (!isCourier(flight.instance)) {
                recall(flight);
                return;
            }

            ItemEntity item = flight.item;
            if (!flight.carrying) {
                if (item == null || !item.isAlive() || item.distanceToSqr(owner) > CONFIG.courierRange * CONFIG.courierRange) {
                    flight.item = findItem(owner, item);
                    if (flight.item == null) {
                        recall(flight);
                    }
                    return;
                }
                Vec3 above = item.position().add(0.0D, 0.4D, 0.0D);
                fly(pino, above, speed);
                if (pino.position().distanceTo(above) <= ARRIVE) {
                    flight.carrying = true;
                    item.setNoGravity(true);
                    item.setNeverPickUp();
                    sound(level, pino.position(), SoundEvents.ITEM_PICKUP, 0.5F, 1.4F);
                }
                return;
            }

            if (item == null || !item.isAlive()) {
                flight.carrying = false;
                flight.item = null;
                return;
            }
            item.setPos(pino.getX(), pino.getY() - 0.3D, pino.getZ());
            item.setDeltaMovement(Vec3.ZERO);
            Vec3 home = shoulder(owner);
            fly(pino, home, speed);
            if (pino.position().distanceTo(home) <= ARRIVE + 0.5D) {
                ItemStack stack = item.getItem().copy();
                int count = stack.getCount();
                owner.getInventory().add(stack);
                int taken = count - stack.getCount();
                if (taken > 0) {
                    owner.take(item, taken);
                }
                if (stack.isEmpty()) {
                    item.discard();
                } else {
                    item.setItem(stack);
                    item.setNoGravity(false);
                    item.setPickUpDelay(40);
                    item.setPos(owner.getX(), owner.getY() + 0.2D, owner.getZ());
                }
                sound(level, home, SoundEvents.ITEM_PICKUP, 0.6F, 1.2F);
                flight.carrying = false;
                flight.item = findItem(owner, item);
                if (flight.item == null) {
                    land(flight, true);
                }
            }
        }

        private static void fly(PinoEntity pino, Vec3 to, double speed) {
            Vec3 delta = to.subtract(pino.position());
            double distance = delta.length();
            Vec3 wanted = distance < 1.0E-3D ? Vec3.ZERO : delta.scale(Math.min(speed, distance * 0.4D + 0.02D) / distance);
            pino.setDeltaMovement(pino.getDeltaMovement().lerp(wanted, 0.45D));
            face(pino, pino.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4D ? pino.getDeltaMovement() : delta);
        }

        private static void face(PinoEntity pino, Vec3 direction) {
            if (direction.horizontalDistanceSqr() < 1.0E-6D) {
                return;
            }
            float yaw = (float) (Mth.atan2(direction.z, direction.x) * Mth.RAD_TO_DEG) - 90.0F;
            pino.setYRot(yaw);
            pino.yBodyRot = yaw;
            pino.yHeadRot = yaw;
        }

        private static void orbit(PinoEntity pino, LivingEntity target, int ticks, double speed) {
            double angle = ticks * 0.12D;
            double radius = Math.max(0.9D, target.getBbWidth() * 0.9D);
            Vec3 around = target.position().add(Math.cos(angle) * radius, target.getBbHeight() + 0.35D + Math.sin(ticks * 0.2D) * 0.15D, Math.sin(angle) * radius);
            fly(pino, around, speed * 1.2D);
        }

        private static void steer(Flight flight, double speed) {
            PinoEntity pino = flight.pino;
            SoulPayloads.ControlPayload input = flight.input;
            if (input == null) {
                pino.setDeltaMovement(pino.getDeltaMovement().scale(0.6D));
                return;
            }

            Vec3 look = Vec3.directionFromRotation(input.pitch(), input.yaw());
            Vec3 flat = Vec3.directionFromRotation(0.0F, input.yaw());
            Vec3 right = flat.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize();
            Vec3 wish = look.scale(input.forward()).add(right.scale(-input.strafe())).add(0.0D, input.vertical(), 0.0D);
            if (wish.lengthSqr() > 1.0D) {
                wish = wish.normalize();
            }
            Vec3 next = pino.position().add(wish.scale(speed * 1.5D));
            if (next.distanceTo(flight.owner.position()) > CONFIG.controlRange) {
                wish = Vec3.ZERO;
            }
            pino.setDeltaMovement(pino.getDeltaMovement().lerp(wish.scale(speed * 1.5D), 0.5D));
            pino.setYRot(input.yaw());
            pino.setXRot(input.pitch());
            pino.yBodyRot = input.yaw();
            pino.yHeadRot = input.yaw();
        }

        private static void taunt(ServerLevel level, Flight flight) {
            ServerPlayer owner = flight.owner;
            PinoEntity pino = flight.pino;
            double radius = CONFIG.decoyRadius;
            for (Mob mob : level.getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(radius), mob -> mob.isAlive() && mob != pino)) {
                if (mob.getTarget() == owner) {
                    mob.setTarget(pino);
                }
                if (mob.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET) && mob.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == owner) {
                    mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, (LivingEntity) pino);
                }
            }
        }

        private static void spot(ServerLevel level, Flight flight, long now) {
            PinoEntity pino = flight.pino;
            double sees = flight.instance.isMastered(flight.owner) ? CONFIG.scoutConcealmentMastered : CONFIG.scoutConcealment;
            double radius = CONFIG.scoutRadius;
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, pino.getBoundingBox().inflate(radius),
                    target -> target != flight.owner && target != pino && target.isAlive() && !target.isSpectator() && target.distanceTo(pino) <= radius)) {
                double concealment = getConcealment(target);
                boolean hidden = target.isInvisible() || concealment >= 1.0D;
                if (!hidden || concealment >= sees) {
                    continue;
                }

                reveal(target, concealment);
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, REVEAL_TICKS, 0, false, false, true), flight.owner);
                REVEALS.removeIf(old -> old.target() == target);
                REVEALS.add(new Reveal(target, now + REVEAL_TICKS));
                if (flight.spotted.add(target.getId())) {
                    message(flight.owner, Component.translatable("tracadamia.skill.soul.spotted", target.getDisplayName()));
                    sound(level, pino.position(), SoundEvents.PARROT_AMBIENT, 1.2F, 1.8F);
                    level.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY(0.5D), target.getZ(), 10, target.getBbWidth() * 0.5D, target.getBbHeight() * 0.4D, target.getBbWidth() * 0.5D, 0.02D);
                    flight.instance.addMasteryPoint(flight.owner);
                }
            }
        }

        private static double getConcealment(LivingEntity target) {
            AttributeInstance concealment = target.getAttribute(TensuraAttributes.PRESENCE_CONCEALMENT);
            if (concealment == null) {
                return 0.0D;
            }
            AttributeModifier revealed = concealment.getModifier(REVEALED);
            return concealment.getValue() - (revealed == null ? 0.0D : revealed.amount());
        }

        private static void reveal(LivingEntity target, double concealment) {
            AttributeInstance attribute = target.getAttribute(TensuraAttributes.PRESENCE_CONCEALMENT);
            if (attribute != null && attribute.getModifier(REVEALED) == null && concealment > 0.0D) {
                attribute.addTransientModifier(new AttributeModifier(REVEALED, -concealment, AttributeModifier.Operation.ADD_VALUE));
            }
            target.setInvisible(false);
        }

        private static void unreveal(LivingEntity target) {
            AttributeInstance attribute = target.getAttribute(TensuraAttributes.PRESENCE_CONCEALMENT);
            if (attribute != null) {
                attribute.removeModifier(REVEALED);
            }
            target.setInvisible(target.hasEffect(MobEffects.INVISIBILITY));
        }

        private static void heal(Flight flight, LivingEntity target) {
            boolean mastered = flight.instance.isMastered(flight.owner);
            Holder<MobEffect> regeneration = TensuraMobEffects.getReference(mastered ? TensuraMobEffects.INSTANT_REGENERATION : TensuraMobEffects.SELF_REGENERATION);
            MobEffectInstance current = target.getEffect(regeneration);
            if (current == null || current.getDuration() < REGEN_TICKS / 2) {
                TensuraMobEffect.addEffect(target, new MobEffectInstance(regeneration, REGEN_TICKS, 0, false, false, true), flight.owner, QuirkSkills.SOUL.get());
            }
            if (target.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX(), target.getY(0.6D), target.getZ(), 2, target.getBbWidth() * 0.4D, target.getBbHeight() * 0.3D, target.getBbWidth() * 0.4D, 0.0D);
                level.sendParticles(ParticleTypes.SOUL, target.getX(), target.getY(0.8D), target.getZ(), 1, 0.2D, 0.2D, 0.2D, 0.01D);
            }
            if (flight.ticks % 100 == 0) {
                flight.instance.addMasteryPoint(flight.owner);
            }
        }

        @SubscribeEvent
        public static void onServerTick(ServerTickEvent.Post event) {
            if (REVEALS.isEmpty()) {
                return;
            }
            REVEALS.removeIf(reveal -> {
                LivingEntity target = reveal.target();
                if (!target.isAlive() || target.isRemoved() || target.level().getGameTime() >= reveal.until()) {
                    unreveal(target);
                    return true;
                }
                return false;
            });
        }

        @SubscribeEvent
        public static void onChangeTarget(LivingChangeTargetEvent event) {
            if (!(event.getNewAboutToBeSetTarget() instanceof ServerPlayer owner)) {
                return;
            }
            Flight flight = FLIGHTS.get(owner.getUUID());
            if (flight != null && flight.command == DECOY && !flight.pino.isRemoved() && event.getEntity() != flight.pino && event.getEntity().distanceTo(owner) <= CONFIG.decoyRadius) {
                event.setNewAboutToBeSetTarget(flight.pino);
            }
        }

        @SubscribeEvent
        public static void onOwnerHurt(LivingIncomingDamageEvent event) {
            if (event.getEntity() instanceof ServerPlayer owner) {
                Flight flight = FLIGHTS.get(owner.getUUID());
                if (flight != null && flight.controlling) {
                    stopControl(flight);
                }
            }
        }

        static void forget(ServerPlayer owner) {
            Flight flight = FLIGHTS.get(owner.getUUID());
            if (flight != null) {
                land(flight, false);
            }
        }


        @SubscribeEvent
        public static void onServerStopping(ServerStoppingEvent event) {
            FLIGHTS.clear();
            REVEALS.clear();
            HEALING.clear();
        }

    }

    @EventBusSubscriber(modid = TensuraAcadamia.MODID)
    public static final class SoulPayloads {

        private static int clientCamera = -1;
        private static boolean cameraChanged;

        private SoulPayloads() {
        }

        public static boolean takeCameraChange() {
            boolean changed = cameraChanged;
            cameraChanged = false;
            return changed;
        }

        public static int getClientCamera() {
            return clientCamera;
        }

        public static void clearClient() {
            clientCamera = -1;
            cameraChanged = true;
        }

        public record CameraPayload(int pinoId) implements CustomPacketPayload {
            public static final Type<CameraPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "pino_camera"));
            public static final StreamCodec<FriendlyByteBuf, CameraPayload> STREAM_CODEC = StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, CameraPayload::pinoId,
                    CameraPayload::new
            );

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        public record ControlPayload(float forward, float strafe, float vertical, float yaw, float pitch) implements CustomPacketPayload {
            public static final Type<ControlPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "pino_control"));
            public static final StreamCodec<FriendlyByteBuf, ControlPayload> STREAM_CODEC = StreamCodec.composite(
                    ByteBufCodecs.FLOAT, ControlPayload::forward,
                    ByteBufCodecs.FLOAT, ControlPayload::strafe,
                    ByteBufCodecs.FLOAT, ControlPayload::vertical,
                    ByteBufCodecs.FLOAT, ControlPayload::yaw,
                    ByteBufCodecs.FLOAT, ControlPayload::pitch,
                    ControlPayload::new
            );

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        @SubscribeEvent
        public static void registerPayloads(RegisterPayloadHandlersEvent event) {
            PayloadRegistrar registrar = event.registrar("1");
            registrar.playToClient(CameraPayload.TYPE, CameraPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> {
                clientCamera = payload.pinoId();
                cameraChanged = true;
            }));
            registrar.playToServer(ControlPayload.TYPE, ControlPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    Pino.control(player, payload);
                }
            }));
        }

    }

}
