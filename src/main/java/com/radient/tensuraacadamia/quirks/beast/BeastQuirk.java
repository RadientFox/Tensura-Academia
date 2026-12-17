package com.radient.tensuraacadamia.quirks.beast;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.quirks.shared.CloseCombat;
import com.radient.tensuraacadamia.quirks.shared.QuirkCastCosts;
import com.radient.tensuraacadamia.regestry.MHAEffects;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import com.radient.tensuraacadamia.util.Modifiers;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.registry.sound.TensuraSoundEvents;
import io.github.manasmods.tensura.storage.effect.EffectStorage;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public final class BeastQuirk extends Skill {
    private static final int TRANSFORM = 0, RAGE = 1, CRYPTID = 2;
    private static final int MAX_MASTERY = 2500;
    private static final double AURA_PER_TICK = 50.0 / 20;
    private static final int RAGE_MAX_TICKS = 60;
    private static final double CONTACT_EPSILON = 0.025;
    static final double SLAM_HALF_WIDTH = 15 * Math.sqrt(2);
    private static final String FORM = "BeastForm", DEADLINE = "CryptidUntil";
    private static final String ACTIVE = "tracadamia_beast_active";
    private static final String SLAM = "CryptidSlam", APEX = "CryptidApex", START = "CryptidJumpStart";
    private static final String DIMENSION = "CryptidJumpDimension";
    private static final String HIGHEST = "CryptidHighestY", LAST_RISE = "CryptidLastRise";
    private static final ResourceLocation CRYPTID_STATS = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "cryptid_stats");
    private static final ResourceLocation SIZE = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "beast_scale");
    private static final Set<Holder<Attribute>> STAT_EXCEPTIONS = Set.of(
            Attributes.SCALE, TensuraAttributes.HEIGHT_MULTIPLIER, TensuraAttributes.WIDTH_MULTIPLIER,
            Attributes.GRAVITY, Attributes.FALL_DAMAGE_MULTIPLIER, Attributes.BURNING_TIME,
            TensuraAttributes.MAGIC_COST_MULTIPLIER, TensuraAttributes.VIEW_ZOOM);
    private static final Map<LivingEntity, RageLeap> RAGE_LEAPS = new WeakHashMap<>();

    private static final class RageLeap {
        private final ResourceKey<Level> dimension;
        private final long start;
        private final float damage;
        private final Set<UUID> hit = new HashSet<>();
        private Vec3 lastPosition;
        private boolean airborne;

        private RageLeap(ServerLevel level, Vec3 position, float damage) {
            this.dimension = level.dimension();
            this.start = level.getGameTime();
            this.damage = damage;
            this.lastPosition = position;
        }
    }

    public BeastQuirk() { super(SkillType.UNIQUE); }
    @Override public int getMaxMastery() { return MAX_MASTERY; }
    @Override public double getDefaultAcquiringMagiculeCost() { return 0; }
    @Override public boolean checkAcquiringRequirement(Player player, double cost) { return false; }
    @Override public ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "textures/skill/unique/beast.png");
    }
    @Override public MutableComponent getSkillDescription() { return Component.translatable("tracadamia.skill.beast.description"); }
    @Override public int getModes(ManasSkillInstance skill) {
        return skill.getMastery() >= MAX_MASTERY ? 3 : skill.getMastery() >= MAX_MASTERY * 0.30 ? 2 : 1;
    }
    @Override public String getModeId(ManasSkillInstance skill, int mode) {
        return switch (mode) { case RAGE -> "beast.rage"; case CRYPTID -> "beast.cryptid"; default -> "beast.transform"; };
    }
    @Override public int nextMode(LivingEntity owner, ManasSkillInstance skill, int mode, boolean reverse) {
        return Math.floorMod(mode + (reverse ? -1 : 1), getModes(skill));
    }
    @Override public boolean canTick(ManasSkillInstance skill, LivingEntity owner) {
        return false;
    }

    @SubscribeEvent
    public static void tickForm(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity owner) || owner.level().isClientSide
                || !owner.getPersistentData().getBoolean(ACTIVE)) return;
        BeastQuirk beast = QuirkSkills.BEAST.get();
        var skill = SkillAPI.getSkillsFrom(owner).getSkill(beast).orElse(null);
        if (skill != null) {
            beast.onTick(skill, owner);
        } else {
            RAGE_LEAPS.remove(owner);
            owner.getPersistentData().remove(ACTIVE);
            owner.removeEffect(MHAEffects.BEAST_FORM);
            updateStats(owner, false, false);
            capPools(owner);
        }
    }

    @SubscribeEvent
    public static void protectSlamLanding(LivingFallEvent event) {
        LivingEntity owner = event.getEntity();
        if (!(owner.level() instanceof ServerLevel) || !owner.getPersistentData().getBoolean(ACTIVE)) return;
        var skill = SkillAPI.getSkillsFrom(owner).getSkill(QuirkSkills.BEAST.get()).orElse(null);
        if (skill != null && skill.getTag() != null && skill.getTag().contains(SLAM)
                && owner.level().dimension().location().toString().equals(skill.getTag().getString(DIMENSION))) {
            event.setCanceled(true);
        }
    }

    @Override
    public void onPressed(ManasSkillInstance skill, LivingEntity owner, int key, int mode) {
        if (!(owner.level() instanceof ServerLevel level) || !owner.isAlive() || owner.isSpectator()
                || skill.getMastery() < 0 || mode < 0 || mode >= getModes(skill)) return;
        var tag = skill.getOrCreateTag();
        if (mode == TRANSFORM) {
            if (tag.getBoolean(FORM)) {
                endForm(skill, owner);
            } else if (QuirkCastCosts.hasAura(owner, AURA_PER_TICK)
                    && MHAEffects.BEAST_FORM.get() instanceof QuirkBeastEffect effect
                    && !effect.failedToActivate(owner, MHAEffects.BEAST_FORM)
                    && owner.addEffect(new MobEffectInstance(MHAEffects.BEAST_FORM, -1, 0, false, false, false))) {
                tag.putBoolean(FORM, true);
                owner.getPersistentData().putBoolean(ACTIVE, true);
                updateStats(owner, true, false);
                level.playSound(null, owner.blockPosition(), TensuraSoundEvents.TRANSFORM_BEAST.get(), SoundSource.PLAYERS, 1, 1);
                EffectStorage.setCameraShake(owner, 10, 0.14F, 10);
                skill.addMasteryPoint(owner);
                skill.markDirty();
            }
            return;
        }
        if (!tag.getBoolean(FORM) || !owner.hasEffect(MHAEffects.BEAST_FORM)) {
            message(owner, "tracadamia.skill.beast.need_form");
            return;
        }
        long time = level.getGameTime();
        if (tag.contains(DEADLINE) && time >= tag.getLong(DEADLINE)) finishCryptid(skill, owner);
        boolean cryptid = tag.contains(DEADLINE);
        if (mode == RAGE && !tag.contains(SLAM)) {
            rage(level, skill, owner, cryptid);
        } else if (mode == CRYPTID) {
            if (!cryptid) {
                tag.putLong(DEADLINE, time + 600);
                updateStats(owner, true, true);
                level.playSound(null, owner.blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.PLAYERS, 1.5F, 0.62F);
                EffectStorage.setCameraShake(owner, 18, 0.26F, 16);
                skill.markDirty();
            } else if (!tag.contains(SLAM)) {
                startSlam(level, skill, owner);
            }
        }
    }

    @Override
    public void onTick(ManasSkillInstance skill, LivingEntity owner) {
        if (!(owner.level() instanceof ServerLevel level)) return;
        var tag = skill.getOrCreateTag();
        if (!owner.isAlive() || !tag.getBoolean(FORM) || !owner.hasEffect(MHAEffects.BEAST_FORM)
                || TensuraStorages.getExistenceFrom(owner).getAura() < AURA_PER_TICK) {
            endForm(skill, owner);
            return;
        }
        QuirkCastCosts.spendAura(owner, AURA_PER_TICK);
        if (tag.contains(DEADLINE) && level.getGameTime() >= tag.getLong(DEADLINE)) finishCryptid(skill, owner);
        tickRage(level, skill, owner);
        if (tag.contains(SLAM)) tickSlam(level, skill, owner);
    }

    @Override public void onForgetSkill(ManasSkillInstance skill, LivingEntity owner) {
        if (owner.level() instanceof ServerLevel) endForm(skill, owner);
    }
    @Override public void onRespawn(ManasSkillInstance skill, ServerPlayer owner, boolean conqueredEnd) {
        if (!conqueredEnd) endForm(skill, owner);
    }

    private static void updateStats(LivingEntity owner, boolean form, boolean cryptid) {
        Modifiers.set(owner, Attributes.SCALE, SIZE, cryptid ? 6 : form ? 0.8 : 0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        BuiltInRegistries.ATTRIBUTE.holders().filter(stat -> !STAT_EXCEPTIONS.contains(stat)).forEach(stat ->
                Modifiers.set(owner, stat, CRYPTID_STATS, cryptid ? 9 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    private static void finishCryptid(ManasSkillInstance skill, LivingEntity owner) {
        var tag = skill.getOrCreateTag();
        if (!tag.contains(DEADLINE)) return;
        tag.remove(DEADLINE);
        updateStats(owner, tag.getBoolean(FORM), false);
        // EP capacity is the sum of max aura and max magicules. Retain their existing split.
        EnergyHelper.setMaxAura(owner, EnergyHelper.getBaseMaxAura(owner) * 0.95);
        EnergyHelper.setMaxMagicule(owner, EnergyHelper.getBaseMaxMagicule(owner) * 0.95);
        capPools(owner);
        skill.markDirty();
    }

    private static void endForm(ManasSkillInstance skill, LivingEntity owner) {
        var tag = skill.getOrCreateTag();
        RAGE_LEAPS.remove(owner);
        owner.getPersistentData().remove(ACTIVE);
        if (!tag.getBoolean(FORM) && !tag.contains(DEADLINE)) return;
        tag.remove(FORM);
        owner.removeEffect(MHAEffects.BEAST_FORM);
        if (tag.contains(DEADLINE)) finishCryptid(skill, owner);
        else updateStats(owner, false, false);
        cancelSlam(skill, owner);
        capPools(owner);
        skill.markDirty();
    }

    private static void capPools(LivingEntity owner) {
        var energy = TensuraStorages.getExistenceFrom(owner);
        energy.setAura(Math.min(energy.getAura(), EnergyHelper.getMaxAura(owner)));
        energy.setMagicule(Math.min(energy.getMagicule(), EnergyHelper.getMaxMagicule(owner)));
        energy.markDirty();
    }

    private void rage(ServerLevel level, ManasSkillInstance skill, LivingEntity owner, boolean cryptid) {
        if (owner.isPassenger() || RAGE_LEAPS.containsKey(owner)) return;
        Vec3 forward = CloseCombat.forward(owner);
        Vec3 movement = currentMovement(owner);
        RAGE_LEAPS.put(owner, new RageLeap(level, owner.position(), cryptid ? 900 : 30));
        launch(owner, forward.scale(2.7).add(movement.x * 0.2, Math.max(0.58, movement.y), movement.z * 0.2));
        level.playSound(null, owner.blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.PLAYERS, 1, 0.9F);
        groundDust(level, owner.position(), 1.7, 8);
        skill.addMasteryPoint(owner);
    }

    private void tickRage(ServerLevel level, ManasSkillInstance skill, LivingEntity owner) {
        RageLeap leap = RAGE_LEAPS.get(owner);
        if (leap == null) return;
        long elapsed = level.getGameTime() - leap.start;
        AABB body = owner.getBoundingBox();
        Vec3 center = body.getCenter();
        Vec3 position = owner.position();
        Vec3 step = position.subtract(leap.lastPosition);
        if (elapsed < 0 || elapsed > RAGE_MAX_TICKS || owner.isPassenger() || owner.isSpectator()
                || !level.dimension().equals(leap.dimension) || step.lengthSqr() > 25) {
            RAGE_LEAPS.remove(owner);
            return;
        }
        Vec3 start = center.subtract(step);
        leap.lastPosition = position;
        Vec3 direction = step.multiply(1, 0, 1).normalize();
        if (direction.lengthSqr() == 0) direction = CloseCombat.forward(owner);
        var source = createSource(skill, owner, DamageTypes.MOB_ATTACK, RAGE);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                body.expandTowards(step.reverse()).inflate(CONTACT_EPSILON),
                victim -> !leap.hit.contains(victim.getUUID()) && CloseCombat.canHit(level, owner, victim))) {
            AABB bounds = target.getBoundingBox();
            // Sweep the player's full hitbox between its previous and current positions.
            AABB contact = bounds.inflate(body.getXsize() / 2 + CONTACT_EPSILON,
                    body.getYsize() / 2 + CONTACT_EPSILON, body.getZsize() / 2 + CONTACT_EPSILON);
            Vec3 at = contact.contains(start) ? start : contact.clip(start, center).orElse(null);
            if (at == null) continue;
            Vec3 nearest = new Vec3(Math.clamp(at.x, bounds.minX, bounds.maxX), Math.clamp(at.y, bounds.minY, bounds.maxY),
                    Math.clamp(at.z, bounds.minZ, bounds.maxZ));
            if (!CloseCombat.hasClearPath(level, owner, at, nearest)) continue;
            leap.hit.add(target.getUUID());
            if (target.hurt(source, leap.damage)) CloseCombat.move(target, direction.scale(1.45).add(0, 0.38, 0));
        }
        if (!owner.onGround()) leap.airborne = true;
        else if (leap.airborne || elapsed >= 10) RAGE_LEAPS.remove(owner);
    }

    private static void startSlam(ServerLevel level, ManasSkillInstance skill, LivingEntity owner) {
        if (cannotSlam(owner)) return;
        double apex = Math.min(owner.getY() + 30, level.getMaxBuildHeight() - owner.getBbHeight() - 0.5);
        if (apex <= owner.getY()) return;
        RAGE_LEAPS.remove(owner);
        var tag = skill.getOrCreateTag();
        tag.putInt(SLAM, 1);
        tag.putDouble(APEX, apex);
        tag.putLong(START, level.getGameTime());
        tag.putString(DIMENSION, level.dimension().location().toString());
        tag.putDouble(HIGHEST, owner.getY());
        tag.putLong(LAST_RISE, level.getGameTime());
        owner.resetFallDistance();
        Vec3 movement = currentMovement(owner);
        launch(owner, new Vec3(movement.x * 0.45, jumpSpeed(apex - owner.getY(), owner.getGravity()), movement.z * 0.45));
        level.playSound(null, owner.blockPosition(), SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS, 1, 0.65F);
        groundDust(level, owner.position(), 1.5, 10);
        skill.markDirty();
    }

    private static double jumpSpeed(double height, double gravity) {
        double low = 0, high = 3.9;
        for (int i = 0; i < 14; i++) {
            double speed = (low + high) / 2;
            double rise = 0;
            for (double vertical = speed; vertical > 0 && rise < height; vertical = (vertical - Math.max(0.01, gravity)) * 0.98) {
                rise += vertical;
            }
            if (rise >= height) high = speed;
            else low = speed;
        }
        return high;
    }

    private void tickSlam(ServerLevel level, ManasSkillInstance skill, LivingEntity owner) {
        var tag = skill.getOrCreateTag();
        long now = level.getGameTime();
        long elapsed = now - tag.getLong(START);
        if (elapsed > 120 || elapsed < 0 || cannotSlam(owner)
                || !tag.getString(DIMENSION).equals(level.dimension().location().toString())) {
            cancelSlam(skill, owner);
            return;
        }
        owner.resetFallDistance();
        if (tag.getInt(SLAM) == 1) {
            double y = owner.getY();
            double highest = tag.getDouble(HIGHEST);
            if (y > highest + 0.01) {
                tag.putDouble(HIGHEST, y);
                tag.putLong(LAST_RISE, now);
            }
            boolean startedFalling = tag.getLong(LAST_RISE) > tag.getLong(START) && y < highest - 0.08;
            boolean stoppedRising = elapsed >= 8 && now - tag.getLong(LAST_RISE) >= 4;
            if (y < tag.getDouble(APEX) - 0.10 && !startedFalling && !stoppedRising) return;
            tag.putInt(SLAM, 2);
            Vec3 movement = currentMovement(owner);
            if (!owner.onGround()) {
                launch(owner, new Vec3(movement.x, Math.min(movement.y, -0.95), movement.z));
            }
            skill.markDirty();
            return;
        }
        if (owner.onGround()) {
            cancelSlam(skill, owner);
            impact(level, skill, owner);
        }
    }

    private static boolean cannotSlam(LivingEntity owner) {
        return owner.isPassenger() || owner.isInLiquid() || owner.isFallFlying()
                || owner instanceof Player player && player.getAbilities().flying;
    }

    private static Vec3 currentMovement(LivingEntity owner) {
        return owner instanceof ServerPlayer player ? player.getKnownMovement() : owner.getDeltaMovement();
    }

    private static void launch(LivingEntity owner, Vec3 motion) {
        owner.setDeltaMovement(motion);
        if (owner instanceof ServerPlayer player) player.connection.send(new ClientboundSetEntityMotionPacket(player));
        else owner.hurtMarked = true;
    }

    private static void cancelSlam(ManasSkillInstance skill, LivingEntity owner) {
        var tag = skill.getOrCreateTag();
        if (!tag.contains(SLAM)) return;
        tag.remove(SLAM);
        tag.remove(APEX);
        tag.remove(START);
        tag.remove(DIMENSION);
        tag.remove(HIGHEST);
        tag.remove(LAST_RISE);
        owner.resetFallDistance();
        skill.markDirty();
    }

    private void impact(ServerLevel level, ManasSkillInstance skill, LivingEntity owner) {
        Vec3 center = owner.position();
        double reach = SLAM_HALF_WIDTH;
        AABB square = new AABB(center.add(-reach, -3, -reach), center.add(reach, 4, reach));
        var targets = level.getEntitiesOfClass(LivingEntity.class, square,
                target -> CloseCombat.canHit(level, owner, target));
        AABB footprint = owner.getBoundingBox().inflate(0.10, 0, 0);
        AABB contact = new AABB(footprint.minX, center.y - 1, footprint.minZ, footprint.maxX, center.y + 2, footprint.maxZ);
        LivingEntity direct = targets.stream().filter(target -> contact.intersects(target.getBoundingBox()))
                .min(Comparator.comparingDouble(target -> target.position().distanceToSqr(center))).orElse(null);
        var source = createSource(skill, owner, DamageTypes.MOB_ATTACK, CRYPTID);
        for (LivingEntity target : targets) {
            if (target.hurt(source, target == direct ? 1000 : 300)) {
                Vec3 away = target.position().subtract(center).multiply(1, 0, 1).normalize();
                CloseCombat.move(target, away.scale(1.25).add(0, 0.48, 0));
            }
        }
        EffectStorage.setCameraShake(owner, 33, 0.45F, 24);
        for (ServerPlayer nearby : level.players()) {
            if (nearby != owner && square.inflate(0, 4, 0).contains(nearby.position())) {
                EffectStorage.setCameraShake(nearby, 24, 0.28F, 18);
            }
        }
        level.playSound(null, owner.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.2F, 0.57F);
        level.playSound(null, owner.blockPosition(), SoundEvents.GENERIC_BIG_FALL, SoundSource.PLAYERS, 2.4F, 0.61F);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(owner, new CryptidImpactPayload(center));
        groundDust(level, center, 3, 20);
        groundDust(level, center, 6.5, 14);
        skill.addMasteryPoint(owner);
    }

    private static void groundDust(ServerLevel level, Vec3 center, double radius, int count) {
        var random = level.getRandom();
        for (int i = 0; i < count; i++) {
            double angle = Math.TAU * i / count;
            double distance = radius * (0.5 + random.nextDouble() * 0.5);
            Vec3 point = center.add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
            BlockPos pos = BlockPos.containing(point.add(0, -0.1, 0));
            if (!level.hasChunkAt(pos)) continue;
            var state = level.getBlockState(pos);
            if (!state.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                    point.x, point.y + 0.18, point.z, 9, 0.33, 0.17, 0.33, 0.25);
        }
    }

    private static void message(LivingEntity owner, String key) {
        if (owner instanceof Player player) player.displayClientMessage(Component.translatable(key), true);
    }

    public static boolean isBeast(LivingEntity entity) { return entity.hasEffect(MHAEffects.BEAST_FORM); }

    public static boolean isCryptid(LivingEntity entity) {
        var scale = entity.getAttribute(Attributes.SCALE);
        var modifier = scale == null ? null : scale.getModifier(SIZE);
        return modifier != null && modifier.amount() > 1;
    }
}
