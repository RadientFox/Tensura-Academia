package com.radient.tensuraacadamia.quirks.electrification;

import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.quirks.shared.vfx.LightningVfxPayload;
import com.radient.tensuraacadamia.regestry.MHAEffects;
import com.radient.tensuraacadamia.regestry.MHASounds;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.SkillUtils;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.damage.TensuraDamageSource;
import io.github.manasmods.tensura.damage.TensuraDamageTypes;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.registry.effect.TensuraMobEffects;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ElectrificationQuirk extends Skill {
    private static final QuirkSkillsConfig.Electrification CONFIG =
            ConfigRegistry.getConfig(QuirkSkillsConfig.class).Electrification;

    private static final int SHOCK = 0;
    private static final int POINTER = 1;
    private static final int POINTER_FLIGHT_TICKS = 100;
    private static final int CHAIN_STEP_TICKS = 3;
    private static final int VISUAL_INTERVAL = 4;
    private static final int AURA_SLOT = 0, DISCHARGE_SLOT = 1;
    private static final int PALETTE = LightningVfxPayload.YELLOW;

    private static final ResourceKey<DamageType> DISCHARGE_DAMAGE = damageType("electric_discharge");
    private static final ResourceKey<DamageType> TARGETED_DAMAGE = damageType("electric_targeted");
    private static final ResourceKey<DamageType> SHORT_CIRCUIT_DAMAGE = damageType("electric_short_circuit");

    private static final Map<UUID, List<Pointer>> POINTERS = new HashMap<>();
    private static final Map<UUID, Discharge> DISCHARGES = new HashMap<>();
    private static final Map<UUID, Chain> CHAINS = new HashMap<>();

    private static final class Pointer {
        final LivingEntity owner;
        final int key = LightningVfxPayload.oneShot();
        @Nullable Snowball projectile;
        @Nullable Vec3 anchor;
        @Nullable Entity attached;
        Vec3 offset = Vec3.ZERO;
        int flightTicks;
        int stuckTicks;

        Pointer(LivingEntity owner, Snowball projectile) {
            this.owner = owner;
            this.projectile = projectile;
        }

        Vec3 position() {
            if (projectile != null) return projectile.position();
            if (attached != null && attached.isAlive()) return attached.position().add(offset);
            return anchor == null ? owner.position() : anchor;
        }

        void discard(ServerLevel level) {
            if (projectile != null) projectile.discard();
            LightningVfxPayload.clear(level, key, position());
        }
    }

    private static final class Discharge {
        final LivingEntity owner;
        final boolean mastered;
        int ticks;

        Discharge(LivingEntity owner, boolean mastered) {
            this.owner = owner;
            this.mastered = mastered;
        }
    }

    private static final class Chain {
        final LivingEntity owner;
        final boolean mastered;
        final List<Pointer> stops;
        Vec3 last;
        int index;
        int ticks;

        Chain(LivingEntity owner, boolean mastered, List<Pointer> stops) {
            this.owner = owner;
            this.mastered = mastered;
            this.stops = stops;
            this.last = chest(owner);
        }
    }

    public ElectrificationQuirk() {
        super(SkillType.UNIQUE);
    }

    private static ResourceKey<DamageType> damageType(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("tracadamia", name));
    }

    @Override
    public @Nullable ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath("tracadamia", "textures/skill/unique/electrification.png");
    }

    @Override
    public double getDefaultAcquiringMagiculeCost() {
        return 50000.0;
    }

    @Override
    public boolean canBeToggled(ManasSkillInstance instance, LivingEntity entity) {
        return true;
    }

    @Override
    public int getModes(ManasSkillInstance instance) {
        return 2;
    }

    @Override
    public int nextMode(LivingEntity entity, ManasSkillInstance instance, int mode, boolean reverse) {
        return Math.floorMod(mode + (reverse ? -1 : 1), 2);
    }

    @Override
    public String getModeId(ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case SHOCK -> "electrification.indiscriminate_shock";
            case POINTER -> "electrification.pointer";
            default -> super.getModeId(instance, mode);
        };
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        if (instance.isToggled() && entity.tickCount % 10 == 0 && entity.level() instanceof ServerLevel level) {
            double scale = entity.hasEffect(MHAEffects.ELECTRIC_BOOST) ? 1.6 : 1.0;
            LightningVfxPayload.send(level, LightningVfxPayload.stable(entity, AURA_SLOT), entity,
                    LightningVfxPayload.AURA, PALETTE, chest(entity), Vec3.ZERO, scale, 14);
        }
    }

    @Override
    public boolean onBeingDamaged(ManasSkillInstance instance, LivingEntity owner, DamageSource source, float amount) {
        if (!(owner.level() instanceof ServerLevel level) || !instance.isToggled()
                || !(source.getDirectEntity() instanceof LivingEntity attacker) || attacker == owner) {
            return true;
        }
        MobEffectInstance old = attacker.getEffect(TensuraMobEffects.getReference(TensuraMobEffects.PARALYSIS));
        int amplifier = old == null ? 0 : Math.min(4, old.getAmplifier() + 1);
        attacker.addEffect(new MobEffectInstance(TensuraMobEffects.getReference(TensuraMobEffects.PARALYSIS), 40, amplifier));
        LightningVfxPayload.bolt(level, PALETTE, chest(owner), chest(attacker), 0.8, 6);
        electricSound(level, owner.position(), 0.45F, 1.25F);
        return true;
    }

    @Override
    public boolean onDamageEntity(ManasSkillInstance instance, LivingEntity owner, LivingEntity target,
                                  DamageSource source, Changeable<Float> amount) {
        if (owner.hasEffect(MHAEffects.ELECTRIC_BOOST) && !isElectrification(source)) {
            amount.set(amount.get() * 1.5F);
        }
        return true;
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (!(entity.level() instanceof ServerLevel level) || mode < 0 || mode > 1) return;
        if (entity.hasEffect(TensuraMobEffects.getReference(TensuraMobEffects.ANTI_SKILL))) return;
        boolean mastered = instance.isMastered(entity);
        UUID id = entity.getUUID();
        if (mode == SHOCK) {
            if (DISCHARGES.containsKey(id) || !payAura(entity)) return;
            if (!chargeWattage(level, entity, instance)) return;
            DISCHARGES.put(id, new Discharge(entity, mastered));
            LightningVfxPayload.send(level, LightningVfxPayload.stable(entity, DISCHARGE_SLOT), entity,
                    LightningVfxPayload.DISCHARGE, PALETTE, chest(entity), Vec3.ZERO,
                    dischargeRadius(mastered), CONFIG.dischargeTicks);
            electricSound(level, entity.position(), 1.0F, 0.95F);
        } else {
            List<Pointer> pointers = POINTERS.computeIfAbsent(id, key -> new ArrayList<>());
            int max = mastered ? CONFIG.maxPointersMastered : CONFIG.maxPointers;
            if (entity.isShiftKeyDown() || pointers.size() >= max) {
                if (pointers.isEmpty()) {
                    message(entity, Component.translatable("tracadamia.skill.electrification.no_pointers"));
                    return;
                }
                if (CHAINS.containsKey(id) || !payAura(entity)) return;
                if (!chargeWattage(level, entity, instance)) return;
                CHAINS.put(id, new Chain(entity, mastered, new ArrayList<>(pointers)));
                pointers.clear();
                electricSound(level, entity.position(), 1.0F, 1.15F);
            } else {
                if (!payAura(entity)) return;
                Snowball launched = new Snowball(level, entity);
                launched.setInvisible(true);
                launched.setPos(entity.getX(), entity.getEyeY() - 0.2, entity.getZ());
                launched.shootFromRotation(entity, entity.getXRot(), entity.getYRot(), 0, 1.7F, 0);
                level.addFreshEntity(launched);
                Pointer pointer = new Pointer(entity, launched);
                pointers.add(pointer);
                LightningVfxPayload.send(level, pointer.key, launched, LightningVfxPayload.POINTER, PALETTE,
                        launched.position(), Vec3.ZERO, 1.0, POINTER_FLIGHT_TICKS + 5);
                electricSound(level, entity.position(), 0.5F, 1.6F);
                message(entity, Component.translatable("tracadamia.skill.electrification.pointers", pointers.size(), max));
            }
        }
        instance.addMasteryPoint(entity);
    }

    private static boolean payAura(LivingEntity entity) {
        double cost = Math.max(1.0, Math.ceil(EnergyHelper.getBaseMaxAura(entity) * CONFIG.auraCostPercent));
        var existence = TensuraStorages.getExistenceFrom(entity);
        double available = existence.getAura();
        if (available < cost) {
            message(entity, Component.translatable("tracadamia.skill.electrification.no_aura"));
            return false;
        }
        existence.setAura(available - cost);
        existence.markDirty();
        return true;
    }

    private static boolean chargeWattage(ServerLevel level, LivingEntity entity, ManasSkillInstance instance) {
        boolean mastered = instance.isMastered(entity);
        MobEffectInstance current = entity.getEffect(MHAEffects.WATTAGE);
        int stacks = current == null ? 1 : current.getAmplifier() + 2;
        if (stacks > (mastered ? CONFIG.wattageLimitMastered : CONFIG.wattageLimit)) {
            shortCircuit(level, entity, instance);
            return false;
        }
        entity.addEffect(new MobEffectInstance(MHAEffects.WATTAGE, CONFIG.wattageSeconds * 20, stacks - 1));
        return true;
    }

    private static void shortCircuit(ServerLevel level, LivingEntity owner, ManasSkillInstance instance) {
        boolean mastered = instance.isMastered(owner);
        owner.removeEffect(MHAEffects.WATTAGE);
        clearAll(level, owner.getUUID());
        double radius = mastered ? CONFIG.shortCircuitRadiusMastered : CONFIG.shortCircuitRadius;
        float damage = (float) (damageCap(true, mastered) * CONFIG.shortCircuitMultiplier * lightningBoost(owner));
        Vec3 center = chest(owner);
        LightningVfxPayload.send(level, LightningVfxPayload.oneShot(), null, LightningVfxPayload.OVERLOAD, PALETTE,
                center, Vec3.ZERO, radius, 24);
        AABB area = new AABB(center, center).inflate(radius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                target -> target != owner && target.isAlive() && target.distanceToSqr(owner) <= radius * radius)) {
            shock(level, owner, target, SHORT_CIRCUIT_DAMAGE, damage, false);
            target.addEffect(new MobEffectInstance(TensuraMobEffects.getReference(TensuraMobEffects.PARALYSIS), 60, 1));
        }
        int daze = (mastered ? CONFIG.dazeSecondsMastered : CONFIG.dazeSeconds) * 20;
        owner.addEffect(new MobEffectInstance(MobEffects.CONFUSION, daze, 0));
        owner.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, daze, 2));
        owner.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, daze, 1));
        owner.addEffect(new MobEffectInstance(TensuraMobEffects.getReference(TensuraMobEffects.ANTI_SKILL), daze, 0));
        level.playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER,
                SoundSource.PLAYERS, 1.2F, 1.4F);
        electricSound(level, owner.position(), 1.6F, 0.7F);
        message(owner, Component.translatable("tracadamia.skill.electrification.short_circuit")
                .withStyle(ChatFormatting.YELLOW));
        instance.addMasteryPoint(owner);
    }

    @SubscribeEvent
    public static void onLightningHit(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (victim.level().isClientSide || !SkillUtils.hasSkill(victim, QuirkSkills.ELECTRIFICATION.get())) return;
        if (!source.is(DamageTypeTags.IS_LIGHTNING) && !source.is(DamageTypes.LIGHTNING_BOLT)
                && !source.is(TensuraDamageTypes.LIGHTNING)
                && !source.is(TensuraDamageTypes.LIGHTNING_ELEMENTAL)
                && !source.is(TensuraDamageTypes.BLACK_LIGHTNING)
                && !source.is(TensuraDamageTypes.THUNDER_BREATH)) return;
        event.setCanceled(true);
        victim.addEffect(new MobEffectInstance(MHAEffects.ELECTRIC_BOOST, 200, 0));
        if (victim.level() instanceof ServerLevel level) {
            LightningVfxPayload.send(level, LightningVfxPayload.stable(victim, AURA_SLOT), victim,
                    LightningVfxPayload.AURA, PALETTE, chest(victim), Vec3.ZERO, 2.0, 20);
        }
    }

    @SubscribeEvent
    public static void capElectricDamage(LivingDamageEvent.Pre event) {
        DamageSource source = event.getSource();
        boolean discharge = source.is(DISCHARGE_DAMAGE);
        if (!discharge && !source.is(TARGETED_DAMAGE)) return;
        LivingEntity attacker = source.getEntity() instanceof LivingEntity living ? living : null;
        ManasSkillInstance skill = attacker == null ? null : SkillAPI.getSkillsFrom(attacker)
                .getSkill(QuirkSkills.ELECTRIFICATION.get().getRegistryName()).orElse(null);
        boolean mastered = skill != null && skill.isMastered(attacker);
        // cap our damage without removing tensuras lightning boost
        float cap = (float) (damageCap(discharge, mastered) * lightningBoost(attacker));
        if (event.getNewDamage() > cap) event.setNewDamage(cap);
    }

    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof Snowball snowball) || !(snowball.level() instanceof ServerLevel level)) return;
        for (List<Pointer> pointers : POINTERS.values()) {
            for (Pointer pointer : pointers) {
                if (pointer.projectile != snowball) continue;
                HitResult hit = event.getRayTraceResult();
                pointer.anchor = hit.getLocation();
                if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() != pointer.owner) {
                    pointer.attached = entityHit.getEntity();
                    pointer.offset = pointer.anchor.subtract(pointer.attached.position());
                }
                stick(level, pointer);
                event.setCanceled(true);
                electricSound(level, pointer.anchor, 0.5F, 1.3F);
                return;
            }
        }
    }

    private static void stick(ServerLevel level, Pointer pointer) {
        if (pointer.projectile != null) {
            if (pointer.anchor == null) pointer.anchor = pointer.projectile.position();
            pointer.projectile.discard();
            pointer.projectile = null;
        }
        pointer.stuckTicks = 0;
        int lifetime = CONFIG.pointerSeconds * 20;
        if (pointer.attached != null) {
            LightningVfxPayload.send(level, pointer.key, pointer.attached, LightningVfxPayload.POINTER, PALETTE,
                    pointer.position(), pointer.offset, 1.0, lifetime);
        } else {
            LightningVfxPayload.send(level, pointer.key, null, LightningVfxPayload.POINTER, PALETTE,
                    pointer.anchor, Vec3.ZERO, 1.0, lifetime);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        tickPointers();
        tickDischarges();
        tickChains();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        POINTERS.clear();
        DISCHARGES.clear();
        CHAINS.clear();
    }

    private static void tickPointers() {
        Iterator<List<Pointer>> lists = POINTERS.values().iterator();
        while (lists.hasNext()) {
            List<Pointer> pointers = lists.next();
            Iterator<Pointer> iterator = pointers.iterator();
            while (iterator.hasNext()) {
                Pointer pointer = iterator.next();
                if (!(pointer.owner.level() instanceof ServerLevel level) || !pointer.owner.isAlive()) {
                    if (pointer.projectile != null) pointer.projectile.discard();
                    iterator.remove();
                    continue;
                }
                if (pointer.projectile != null) {
                    if (!pointer.projectile.isAlive()) {
                        iterator.remove();
                        continue;
                    }
                    if (++pointer.flightTicks > POINTER_FLIGHT_TICKS) stick(level, pointer);
                    continue;
                }
                boolean lostHost = pointer.attached != null && !pointer.attached.isAlive();
                if (++pointer.stuckTicks > CONFIG.pointerSeconds * 20 || lostHost) {
                    pointer.discard(level);
                    iterator.remove();
                }
            }
            if (pointers.isEmpty()) lists.remove();
        }
    }

    private static void tickDischarges() {
        Iterator<Discharge> iterator = DISCHARGES.values().iterator();
        while (iterator.hasNext()) {
            Discharge discharge = iterator.next();
            LivingEntity owner = discharge.owner;
            if (!owner.isAlive() || !(owner.level() instanceof ServerLevel level) || discharge.ticks >= CONFIG.dischargeTicks
                    || owner.hasEffect(TensuraMobEffects.getReference(TensuraMobEffects.ANTI_SKILL))) {
                if (owner.level() instanceof ServerLevel level) {
                    LightningVfxPayload.clear(level, LightningVfxPayload.stable(owner, DISCHARGE_SLOT), owner.position());
                }
                iterator.remove();
                continue;
            }
            discharge.ticks++;
            double radius = dischargeRadius(discharge.mastered);
            double aura = TensuraStorages.getExistenceFrom(owner).getAura();
            float damage = (float) Math.max(0, Math.min(damageCap(true, discharge.mastered), aura / CONFIG.dischargeAuraDivisor));
            if (damage <= 0) continue;
            boolean visual = discharge.ticks % VISUAL_INTERVAL == 1;
            Vec3 center = chest(owner);
            AABB area = new AABB(center.x - radius, owner.getY() - 3, center.z - radius,
                    center.x + radius, owner.getY() + owner.getBbHeight() + 3, center.z + radius);
            List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area,
                    target -> target != owner && target.isAlive());
            Set<LivingEntity> hit = new HashSet<>(targets);
            int bolts = 0;
            for (LivingEntity target : targets) {
                shock(level, owner, target, DISCHARGE_DAMAGE, damage, false);
                if (visual && bolts++ < 6) LightningVfxPayload.bolt(level, PALETTE, center, chest(target), 1.0, 5);
                conduct(level, owner, target, DISCHARGE_DAMAGE, damage, discharge.mastered, visual, hit);
            }
        }
    }

    private static void tickChains() {
        Iterator<Chain> iterator = CHAINS.values().iterator();
        while (iterator.hasNext()) {
            Chain chain = iterator.next();
            LivingEntity owner = chain.owner;
            if (!owner.isAlive() || !(owner.level() instanceof ServerLevel level)) {
                iterator.remove();
                continue;
            }
            if (chain.index >= chain.stops.size()) {
                iterator.remove();
                continue;
            }
            if (chain.ticks++ % CHAIN_STEP_TICKS != 0) continue;
            Pointer stop = chain.stops.get(chain.index++);
            Vec3 point = stop.position();
            Vec3 from = chain.index == 1 ? chest(owner) : chain.last;
            float damage = (float) Math.max(1, Math.min(damageCap(false, chain.mastered),
                    TensuraStorages.getExistenceFrom(owner).getAura() / CONFIG.pointerAuraDivisor));
            LightningVfxPayload.bolt(level, PALETTE, from, point, 1.4, 7);
            stop.discard(level);
            Set<LivingEntity> hit = new HashSet<>();
            if (stop.attached instanceof LivingEntity carrier && carrier.isAlive() && carrier != owner) hit.add(carrier);
            AABB swept = new AABB(from, point).inflate(1.5);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, swept,
                    target -> target != owner && target.isAlive())) {
                if (distanceToSegment(chest(target), from, point) <= 1.0 + target.getBbWidth() * 0.5) hit.add(target);
            }
            for (LivingEntity target : new ArrayList<>(hit)) {
                shock(level, owner, target, TARGETED_DAMAGE, damage, true);
                target.addEffect(new MobEffectInstance(TensuraMobEffects.getReference(TensuraMobEffects.PARALYSIS),
                        CONFIG.pointerParalysisTicks, 0));
                conduct(level, owner, target, TARGETED_DAMAGE, damage, chain.mastered, true, hit);
            }
            electricSound(level, point, 0.7F, 1.4F);
            chain.last = point;
        }
    }

    private static void conduct(ServerLevel level, LivingEntity owner, LivingEntity origin, ResourceKey<DamageType> type,
                                float damage, boolean mastered, boolean visual, Set<LivingEntity> hit) {
        if (!origin.isInWaterOrRain()) return;
        double range = mastered ? CONFIG.conductionRangeMastered : CONFIG.conductionRange;
        List<LivingEntity> wet = level.getEntitiesOfClass(LivingEntity.class, origin.getBoundingBox().inflate(range),
                target -> target != owner && target.isAlive() && !hit.contains(target) && target.isInWaterOrRain());
        wet.sort(Comparator.comparingDouble(origin::distanceToSqr));
        for (LivingEntity target : wet.subList(0, Math.min(4, wet.size()))) {
            hit.add(target);
            shock(level, owner, target, type, (float) (damage * CONFIG.conductionDamage), false);
            if (visual) LightningVfxPayload.bolt(level, PALETTE, chest(origin), chest(target), 0.7, 5);
        }
    }

    private static void shock(ServerLevel level, LivingEntity owner, LivingEntity target, ResourceKey<DamageType> type,
                              float damage, boolean bypass) {
        target.invulnerableTime = 0;
        DamageSource source = level.damageSources().source(type, owner);
        if (bypass) ((TensuraDamageSource) source).tensura$setResistanceBypassLevel(2.0F);
        if (target.hurt(source, damage)) disruptSkills(target);
    }

    private static void disruptSkills(LivingEntity target) {
        for (ManasSkillInstance skill : SkillAPI.getSkillsFrom(target).getLearnedSkills()) {
            boolean changed = false;
            for (int mode = 0; mode < skill.getCooldownList().size(); mode++) {
                if (skill.getCoolDown(mode) < 1) {
                    skill.setCoolDown(1, mode);
                    changed = true;
                }
            }
            if (changed) skill.markDirty();
        }
    }

    private static void clearAll(ServerLevel level, UUID id) {
        List<Pointer> pointers = POINTERS.remove(id);
        if (pointers != null) pointers.forEach(pointer -> pointer.discard(level));
        Discharge discharge = DISCHARGES.remove(id);
        if (discharge != null) {
            LightningVfxPayload.clear(level, LightningVfxPayload.stable(discharge.owner, DISCHARGE_SLOT),
                    discharge.owner.position());
        }
        Chain chain = CHAINS.remove(id);
        if (chain != null) chain.stops.forEach(pointer -> pointer.discard(level));
    }

    private static boolean isElectrification(DamageSource source) {
        return source.is(DISCHARGE_DAMAGE) || source.is(TARGETED_DAMAGE) || source.is(SHORT_CIRCUIT_DAMAGE);
    }

    private static double dischargeRadius(boolean mastered) {
        return mastered ? CONFIG.dischargeRadiusMastered : CONFIG.dischargeRadius;
    }

    private static double damageCap(boolean discharge, boolean mastered) {
        return discharge ? (mastered ? CONFIG.dischargeCapMastered : CONFIG.dischargeCap)
                : (mastered ? CONFIG.pointerCapMastered : CONFIG.pointerCap);
    }

    private static double lightningBoost(@Nullable LivingEntity entity) {
        return entity == null ? 1.0 : Math.max(1.0, entity.getAttributeValue(TensuraAttributes.LIGHTNING_BOOST));
    }

    private static Vec3 chest(Entity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.5, 0);
    }

    private static double distanceToSegment(Vec3 point, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double lengthSqr = ab.lengthSqr();
        if (lengthSqr < 1e-6) return point.distanceTo(a);
        double t = Math.clamp(point.subtract(a).dot(ab) / lengthSqr, 0, 1);
        return point.distanceTo(a.add(ab.scale(t)));
    }

    private static void message(LivingEntity entity, Component message) {
        if (entity instanceof Player player) player.displayClientMessage(message, true);
    }

    private static void electricSound(ServerLevel level, Vec3 point, float volume, float pitch) {
        level.playSound(null, point.x, point.y, point.z, MHASounds.ELECTRIFICATION.get(),
                SoundSource.PLAYERS, volume * 0.5F, pitch);
    }
}
