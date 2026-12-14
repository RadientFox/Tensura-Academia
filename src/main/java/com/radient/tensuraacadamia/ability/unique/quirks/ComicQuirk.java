package com.radient.tensuraacadamia.ability.unique.quirks;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.BlueflameQuirk.FlameCombat;
import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.entity.ComicWordEntity;
import com.radient.tensuraacadamia.entity.StormBoltEntity;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import com.radient.tensuraacadamia.util.Modifiers;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.SkillUtils;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.ability.skill.intrinsic.CharmSkill;
import io.github.manasmods.tensura.config.ability.skill.IntrinsicSkillConfig;
import io.github.manasmods.tensura.damage.TensuraDamageTypes;
import io.github.manasmods.tensura.effect.template.TensuraMobEffect;
import io.github.manasmods.tensura.entity.template.subclass.ISubordinate;
import io.github.manasmods.tensura.event.TensuraEntityEvents;
import io.github.manasmods.tensura.particle.option.ShockWaveParticleOptions;
import io.github.manasmods.tensura.registry.effect.TensuraMobEffects;
import io.github.manasmods.tensura.registry.particle.TensuraParticleTypes;
import io.github.manasmods.tensura.registry.skill.ResistanceSkills;
import io.github.manasmods.tensura.registry.sound.TensuraSoundEvents;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import io.github.manasmods.tensura.util.EnergyHelper;
import io.github.manasmods.tensura.util.SubordinateHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class ComicQuirk extends Skill {

    private static final QuirkSkillsConfig.Comic CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).Comic;

    public static final int BOING = 0;
    public static final int KA_BOOM = 1;
    public static final int ZAP = 2;
    public static final int ZZZ = 3;
    public static final int SMOOCH = 4;
    static final int MODES = 5;
    public static final int SNORE = 5;

    public static final String THROAT_TAG = "Throat";
    private static final String USED_TAG = "ThroatUsed";
    private static final String SHOWN_TAG = "ThroatShown";
    public static final String BOING_TAG = "Boing";
    public static final double MAX_THROAT = 100.0D;
    public static final double SORE_THROAT = 50.0D;
    public static final double RAW_THROAT = 75.0D;
    private static final int SYNC_STEP = 2;
    private static final int CHAIN_GAP = 3;
    private static final int SNORE_GAP = 16;
    private static final double BOING_FALL_PER_JUMP = 6.0D;

    private static final ResourceLocation BOING_JUMP = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "comic_boing_jump");
    private static final ResourceLocation BOING_FALL = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "comic_boing_fall");

    private static final Map<LivingEntity, Long> BOINGED = new WeakHashMap<>();
    private static final Map<LivingEntity, Long> SLEEPERS = new WeakHashMap<>();

    private static final class Chain {
        private final ServerLevel level;
        private final LivingEntity owner;
        private final ManasSkillInstance instance;
        private final float damage;
        private final boolean storm;
        private final Map<LivingEntity, Integer> hits = new HashMap<>();
        private LivingEntity current;
        private int left;
        private int wait = CHAIN_GAP;

        private Chain(ServerLevel level, LivingEntity owner, ManasSkillInstance instance, LivingEntity first, float damage, boolean storm, int chains) {
            this.level = level;
            this.owner = owner;
            this.instance = instance;
            this.current = first;
            this.damage = damage;
            this.storm = storm;
            this.left = chains;
        }
    }

    private static final List<Chain> CHAINS = new ArrayList<>();

    public ComicQuirk() {
        super(Skill.SkillType.UNIQUE);
    }

    public @Nullable ResourceLocation getSkillIcon() {
        return ResourceLocation.fromNamespaceAndPath("tracadamia", "textures/skill/unique/comic.png");
    }

    @Override
    public int getMaxMastery() {
        return (int) CONFIG.masteryPoints;
    }

    @Override
    public double getAuraCost(LivingEntity entity, ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case BOING -> CONFIG.boingAuraCost;
            case KA_BOOM -> CONFIG.kaboomAuraCost;
            case ZAP -> CONFIG.zapAuraCost;
            case ZZZ -> CONFIG.zzzAuraCost;
            case SMOOCH -> CONFIG.smoochAuraCost;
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
            case BOING -> "comic.boing";
            case KA_BOOM -> "comic.ka_boom";
            case ZAP -> "comic.zap";
            case ZZZ -> "comic.zzz";
            case SMOOCH -> "comic.smooch";
            default -> super.getModeId(instance, mode);
        };
    }

    public static Optional<ManasSkillInstance> getComic(LivingEntity entity) {
        return SkillAPI.getSkillsFrom(entity).getSkill(QuirkSkills.COMIC.get()).filter(instance -> instance.getMastery() >= 0.0D);
    }

    public static String word(int kind) {
        return switch (kind) {
            case BOING -> "BOING!";
            case KA_BOOM -> "KA-BOOM!";
            case ZAP -> "ZAP";
            case ZZZ -> "Zzz";
            case SMOOCH -> "SMOOCH";
            case SNORE -> "z";
            default -> "!";
        };
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        BlueflameQuirk.fixCooldowns(instance, MODES);
        if (!(entity instanceof ServerPlayer)) {
            tickThroat(instance, entity, 100);
            updateBoing(instance, entity);
        }
    }

    @Override
    public void onForgetSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onForgetSkill(instance, entity);
        instance.getOrCreateTag().putBoolean(BOING_TAG, false);
        setBoing(entity, BOINGED.containsKey(entity));
        CHAINS.removeIf(chain -> chain.owner == entity);
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }

        switch (mode) {
            case BOING -> boing(level, instance, entity);
            case KA_BOOM, ZAP, ZZZ, SMOOCH -> shout(level, instance, entity, mode);
            default -> {
            }
        }
    }

    private static void boing(ServerLevel level, ManasSkillInstance instance, LivingEntity entity) {
        CompoundTag tag = instance.getOrCreateTag();
        if (entity.isShiftKeyDown()) {
            LivingEntity target = FlameCombat.aimed(entity, CONFIG.boingRange);
            if (target == null) {
                FlameCombat.fail(entity, Component.translatable("tracadamia.skill.comic.no_target"));
                return;
            }
            if (EnergyHelper.isOutOfEnergy(entity, instance, BOING)) {
                return;
            }
            BOINGED.put(target, level.getGameTime() + Math.max(1, CONFIG.boingSeconds) * 20L);
            setBoing(target, true);
            pop(level, target.position().add(0.0D, target.getBbHeight() + 0.5D, 0.0D), BOING, 1.0F, 30);
        } else if (tag.getBoolean(BOING_TAG)) {
            tag.putBoolean(BOING_TAG, false);
            FlameCombat.dirty(instance, entity);
            setBoing(entity, BOINGED.containsKey(entity));
            FlameCombat.sound(level, entity.position(), SoundEvents.SLIME_SQUISH_SMALL, 0.8F, 1.4F);
            instance.setCoolDown(CONFIG.boingCooldown, BOING);
            return;
        } else {
            if (EnergyHelper.isOutOfEnergy(entity, instance, BOING)) {
                return;
            }
            tag.putBoolean(BOING_TAG, true);
            FlameCombat.dirty(instance, entity);
            setBoing(entity, true);
            pop(level, entity.position().add(0.0D, 0.3D, 0.0D), BOING, 0.9F, 24);
        }
        FlameCombat.sound(level, entity.position(), SoundEvents.SLIME_JUMP, 1.0F, 1.6F);
        strain(instance, entity, CONFIG.boingThroat);
        instance.setCoolDown(CONFIG.boingCooldown, BOING);
        instance.addMasteryPoint(entity);
    }

    public static boolean isBoinged(LivingEntity entity) {
        if (BOINGED.containsKey(entity)) {
            return true;
        }
        CompoundTag tag = getComic(entity).map(ManasSkillInstance::getTag).orElse(null);
        return tag != null && tag.getBoolean(BOING_TAG);
    }

    private static void updateBoing(ManasSkillInstance instance, LivingEntity entity) {
        CompoundTag tag = instance.getTag();
        setBoing(entity, tag != null && tag.getBoolean(BOING_TAG) || BOINGED.containsKey(entity));
    }

    private static void setBoing(LivingEntity entity, boolean on) {
        double boost = Math.max(0.0D, CONFIG.boingJumpPercent);
        Modifiers.set(entity, Attributes.JUMP_STRENGTH, BOING_JUMP, on ? boost : 0.0D, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        Modifiers.set(entity, Attributes.SAFE_FALL_DISTANCE, BOING_FALL, on ? boost * BOING_FALL_PER_JUMP : 0.0D, AttributeModifier.Operation.ADD_VALUE);
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level() instanceof ServerLevel level && isBoinged(entity)) {
            pop(level, entity.position().add(0.0D, 0.25D, 0.0D), BOING, 0.8F, 20);
            FlameCombat.sound(level, entity.position(), SoundEvents.SLIME_JUMP, 0.8F, 1.7F);
        }
    }

    private static void shout(ServerLevel level, ManasSkillInstance instance, LivingEntity entity, int mode) {
        if (EnergyHelper.isOutOfEnergy(entity, instance, mode)) {
            return;
        }

        Vec3 look = entity.getLookAngle();
        Vec3 from = entity.getEyePosition().add(look.scale(0.9D)).subtract(0.0D, 0.1D, 0.0D);
        ComicWordEntity word = ComicWordEntity.create(level, entity, instance, mode);
        word.setPos(from.x, from.y - word.getBbHeight() * 0.5D, from.z);
        word.launch(look.scale(CONFIG.wordSpeed));
        word.setLife((int) Math.ceil(CONFIG.wordRange / Math.max(0.2D, CONFIG.wordSpeed)));
        level.addFreshEntity(word);
        entity.swing(InteractionHand.MAIN_HAND, true);

        switch (mode) {
            case KA_BOOM -> {
                FlameCombat.sound(level, from, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.2F, 0.7F);
                strain(instance, entity, CONFIG.kaboomThroat);
                instance.setCoolDown(CONFIG.kaboomCooldown, KA_BOOM);
            }
            case ZAP -> {
                FlameCombat.sound(level, from, TensuraSoundEvents.CAST_LIGHTNING.get(), 1.0F, 1.6F);
                strain(instance, entity, CONFIG.zapThroat);
                instance.setCoolDown(CONFIG.zapCooldown, ZAP);
            }
            case ZZZ -> {
                FlameCombat.sound(level, from, SoundEvents.FOX_SLEEP, 1.4F, 0.9F);
                strain(instance, entity, CONFIG.zzzThroat);
                instance.setCoolDown(CONFIG.zzzCooldown, ZZZ);
            }
            default -> {
                FlameCombat.sound(level, from, SoundEvents.AMETHYST_BLOCK_CHIME, 1.6F, 1.8F);
                strain(instance, entity, CONFIG.smoochThroat);
                instance.setCoolDown(CONFIG.smoochCooldown, SMOOCH);
            }
        }
        instance.addMasteryPoint(entity);
    }

    public static void wordHit(ServerLevel level, ComicWordEntity word, LivingEntity owner, ManasSkillInstance instance, @Nullable LivingEntity target, Vec3 at) {
        boolean mastered = instance.isMastered(owner);
        switch (word.getKind()) {
            case KA_BOOM -> {
                double radius = (mastered ? CONFIG.kaboomSizeMastered : CONFIG.kaboomSize) * 0.5D;
                float damage = (float) (mastered ? CONFIG.kaboomDamageMastered : CONFIG.kaboomDamage);
                FlameCombat.explode(level, owner, instance, KA_BOOM, at, radius, damage, target, true);
                level.sendParticles(new ShockWaveParticleOptions(0.98F, 0.54F, 0.09F, 1.0F, (float) (1.0D + radius * 1.5D), 0.0F, false), at.x, at.y + 0.1D, at.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                level.sendParticles(TensuraParticleTypes.HEAT_EFFECT.get(), at.x, at.y, at.z, 12 + (int) (radius * 6.0D), radius * 0.3D, radius * 0.3D, radius * 0.3D, 0.12D);
                level.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 6, 0.2D, 0.2D, 0.2D, 0.0D);
                FlameCombat.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 2.0F, 0.9F);
                pop(level, at.add(0.0D, 0.6D, 0.0D), KA_BOOM, (float) (1.3D + radius * 0.4D), 36);
            }
            case ZAP -> {
                if (target != null) {
                    startZap(level, owner, instance, target, at);
                } else {
                    level.sendParticles(TensuraParticleTypes.YELLOW_LIGHTNING_SPARK.get(), at.x, at.y, at.z, 5, 0.3D, 0.3D, 0.3D, 0.05D);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 10, 0.2D, 0.2D, 0.2D, 0.3D);
                    pop(level, at.add(0.0D, 0.3D, 0.0D), ZAP, 0.9F, 18);
                    FlameCombat.sound(level, at, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.6F, 1.8F);
                }
            }
            case ZZZ -> {
                if (target != null) {
                    sleep(level, owner, instance, target);
                } else {
                    pop(level, at.add(0.0D, 0.3D, 0.0D), ZZZ, 0.8F, 18);
                }
            }
            case SMOOCH -> {
                if (target != null) {
                    smooch(level, owner, instance, target);
                } else {
                    level.sendParticles(ParticleTypes.HEART, at.x, at.y, at.z, 4, 0.3D, 0.3D, 0.3D, 0.0D);
                    pop(level, at.add(0.0D, 0.3D, 0.0D), SMOOCH, 0.8F, 18);
                }
            }
            default -> {
            }
        }
    }

    private static void startZap(ServerLevel level, LivingEntity owner, ManasSkillInstance instance, LivingEntity first, Vec3 from) {
        boolean storm = level.isThundering();
        boolean mastered = instance.isMastered(owner);
        float damage = (float) (storm ? (mastered ? CONFIG.zapStormDamageMastered : CONFIG.zapStormDamage) : (mastered ? CONFIG.zapDamageMastered : CONFIG.zapDamage));
        int chains = storm ? CONFIG.zapStormChains : mastered ? CONFIG.zapChainsMastered : CONFIG.zapChains;
        Chain chain = new Chain(level, owner, instance, first, damage, storm, Math.max(0, chains));
        strike(chain, from, first, true);
        if (chain.left > 0) {
            CHAINS.add(chain);
        }
    }

    private static void strike(Chain chain, Vec3 from, LivingEntity target, boolean first) {
        ServerLevel level = chain.level;
        Vec3 to = target.getBoundingBox().getCenter();
        if (first || chain.storm) {
            StormBoltEntity bolt = StormBoltEntity.TYPE.get().create(level);
            if (bolt != null) {
                bolt.moveTo(target.position());
                level.addFreshEntity(bolt);
            }
            FlameCombat.sound(level, to, SoundEvents.LIGHTNING_BOLT_THUNDER, chain.storm ? 3.0F : 2.0F, 1.2F);
        }
        if (!first) {
            arc(level, from, to);
        }
        DamageSource source = ((Skill) chain.instance.getSkill()).createSource(chain.instance, chain.owner, TensuraDamageTypes.LIGHTNING_ELEMENTAL, ZAP);
        target.invulnerableTime = 0;
        target.hurt(source, chain.damage);
        double width = target.getBbWidth() * 0.5D;
        level.sendParticles(TensuraParticleTypes.YELLOW_LIGHTNING_SPARK.get(), to.x, to.y, to.z, 8, width, target.getBbHeight() * 0.4D, width, 0.05D);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 12, width, target.getBbHeight() * 0.4D, width, 0.4D);
        level.sendParticles(new ShockWaveParticleOptions(0.99F, 0.81F, 0.03F, 1.0F, 1.0F + target.getBbWidth(), 0.0F, false), to.x, target.getY() + 0.1D, to.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        FlameCombat.sound(level, to, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.5F, 1.1F);
        pop(level, to.add(0.0D, target.getBbHeight() * 0.5D + 0.4D, 0.0D), ZAP, first ? 1.2F : 0.9F, 20);
        chain.hits.merge(target, 1, Integer::sum);
        chain.current = target;
    }

    private static @Nullable LivingEntity nextZap(Chain chain) {
        LivingEntity from = chain.current;
        int most = chain.storm ? 2 : 1;
        double range = CONFIG.zapChainRange;
        LivingEntity best = null;
        double closest = Double.MAX_VALUE;
        for (LivingEntity other : chain.level.getEntitiesOfClass(LivingEntity.class, from.getBoundingBox().inflate(range), other -> other != from && FlameCombat.canHit(chain.owner, other))) {
            if (chain.hits.getOrDefault(other, 0) >= most) {
                continue;
            }
            double distance = other.distanceToSqr(from);
            if (distance <= range * range && distance < closest) {
                closest = distance;
                best = other;
            }
        }
        return best;
    }

    private static void sleep(ServerLevel level, LivingEntity owner, ManasSkillInstance instance, LivingEntity target) {
        Vec3 head = target.position().add(0.0D, target.getBbHeight() + 0.3D, 0.0D);
        double ownerEP = Math.max(1.0D, EnergyHelper.getMaxEP(owner));
        if (EnergyHelper.getMaxEP(target) >= ownerEP * CONFIG.zzzResistPercent) {
            FlameCombat.fail(owner, Component.translatable("tracadamia.skill.comic.resisted", target.getDisplayName()));
            pop(level, head, ZZZ, 0.6F, 14);
            return;
        }

        int ticks = Math.max(1, instance.isMastered(owner) ? CONFIG.zzzSecondsMastered : CONFIG.zzzSeconds) * 20;
        TensuraMobEffect.addEffect(target, new MobEffectInstance(TensuraMobEffects.getReference(TensuraMobEffects.SLEEP), ticks, 0, false, false, true), owner, instance.getSkill(), ZZZ);
        if (!target.hasEffect(TensuraMobEffects.getReference(TensuraMobEffects.SLEEP))) {
            FlameCombat.fail(owner, Component.translatable("tracadamia.skill.comic.resisted", target.getDisplayName()));
            return;
        }
        SLEEPERS.put(target, level.getGameTime() + ticks);
        pop(level, head, ZZZ, 1.1F, 26);
        FlameCombat.sound(level, head, SoundEvents.FOX_SLEEP, 1.2F, 0.8F);
    }

    private static void smooch(ServerLevel level, LivingEntity owner, ManasSkillInstance instance, LivingEntity target) {
        Vec3 head = target.position().add(0.0D, target.getBbHeight() + 0.3D, 0.0D);
        level.sendParticles(ParticleTypes.HEART, head.x, head.y, head.z, 8, target.getBbWidth() * 0.4D, 0.3D, target.getBbWidth() * 0.4D, 0.0D);
        pop(level, head, SMOOCH, 1.1F, 26);
        if (!charm(level, owner, instance, target)) {
            FlameCombat.fail(owner, Component.translatable("tracadamia.skill.comic.resisted", target.getDisplayName()));
            return;
        }
        FlameCombat.sound(level, head, TensuraSoundEvents.DEBUFF_ACTIVATE.get(), 0.8F, 1.4F);
        FlameCombat.message(owner, Component.translatable("tracadamia.skill.comic.charmed", target.getDisplayName()));
    }

    private static boolean charm(ServerLevel level, LivingEntity owner, ManasSkillInstance instance, LivingEntity target) {
        if (CharmSkill.isMindControlFailed(owner, target, level, true) || target.hasEffect(TensuraMobEffects.getReference(TensuraMobEffects.RAMPAGE))) {
            return false;
        }

        IntrinsicSkillConfig.Charm charm = ConfigRegistry.getConfig(IntrinsicSkillConfig.class).Charm;
        double ep = EnergyHelper.getMaxEP(owner);
        double resisted = SkillUtils.hasSkill(target, ResistanceSkills.SPIRITUAL_ATTACK_RESISTANCE.get()) ? ep * charm.resistedMultiplier : 0.0D;
        UUID uuid = owner.getUUID();
        IExistence existence = TensuraStorages.getExistenceFrom(target);
        if (EnergyHelper.getMaxEP(target) > ep * charm.fullMultiplier - resisted || uuid.equals(existence.getPermanentOwner())) {
            return false;
        }

        int ticks = Math.max(1, instance.isMastered(owner) ? CONFIG.smoochSecondsMastered : CONFIG.smoochSeconds) * 20;
        if (TensuraEntityEvents.FORCE_TAME_EVENT.invoker().tame(target, owner, true).isFalse()) {
            return false;
        }
        TensuraMobEffect.addEffect(target, new MobEffectInstance(TensuraMobEffects.getReference(TensuraMobEffects.MIND_CONTROL), ticks, 0, false, false, false), owner, instance.getSkill(), SMOOCH);
        if (!target.hasEffect(TensuraMobEffects.getReference(TensuraMobEffects.MIND_CONTROL))) {
            return false;
        }
        existence.setTemporaryOwner(uuid);
        if (target instanceof Mob mob) {
            SubordinateHelper.removeTarget(mob);
        }
        if (target instanceof ISubordinate subordinate && owner instanceof Player player) {
            subordinate.tame(player);
        }
        existence.markDirty();
        return true;
    }

    public static double getThroat(@Nullable ManasSkillInstance instance) {
        CompoundTag tag = instance == null ? null : instance.getTag();
        return tag == null ? 0.0D : tag.getDouble(THROAT_TAG);
    }

    private static void strain(ManasSkillInstance instance, LivingEntity entity, double amount) {
        if (amount <= 0.0D) {
            return;
        }
        CompoundTag tag = instance.getOrCreateTag();
        double before = tag.getDouble(THROAT_TAG);
        double throat = Math.min(MAX_THROAT, before + amount);
        tag.putDouble(THROAT_TAG, throat);
        tag.putLong(USED_TAG, entity.level().getGameTime());
        boolean crossed = before < SORE_THROAT && throat >= SORE_THROAT || before < RAW_THROAT && throat >= RAW_THROAT || before < MAX_THROAT && throat >= MAX_THROAT;
        syncThroat(instance, entity, crossed);
    }

    private static void tickThroat(ManasSkillInstance instance, LivingEntity entity, int ticks) {
        CompoundTag tag = instance.getOrCreateTag();
        double throat = tag.getDouble(THROAT_TAG);
        if (throat <= 0.0D) {
            return;
        }

        long now = entity.level().getGameTime();
        if (throat >= SORE_THROAT && (ticks >= 20 || now % 20L == 0L) && entity.isAlive()) {
            double percent = throat >= MAX_THROAT ? CONFIG.throatHealthPercentFull : throat >= RAW_THROAT ? CONFIG.throatHealthPercentHigh : CONFIG.throatHealthPercent;
            float damage = (float) (entity.getMaxHealth() * percent * Math.max(1, ticks / 20));
            if (damage > 0.0F) {
                entity.invulnerableTime = 0;
                entity.hurt(entity.damageSources().magic(), damage);
                if (entity.level() instanceof ServerLevel level) {
                    Vec3 mouth = entity.getEyePosition().add(entity.getLookAngle().scale(0.3D));
                    level.sendParticles(ParticleTypes.POOF, mouth.x, mouth.y, mouth.z, 3, 0.05D, 0.05D, 0.05D, 0.02D);
                    FlameCombat.sound(level, mouth, SoundEvents.PLAYER_HURT_DROWN, 0.5F, 1.4F);
                }
            }
        }
        if (now - tag.getLong(USED_TAG) > CONFIG.throatRestSeconds * 20L) {
            tag.putDouble(THROAT_TAG, Math.max(0.0D, throat - CONFIG.throatLoss * ticks / 20.0D));
        }
        syncThroat(instance, entity, false);
    }

    private static void syncThroat(ManasSkillInstance instance, LivingEntity entity, boolean force) {
        CompoundTag tag = instance.getOrCreateTag();
        int shown = (int) Math.ceil(tag.getDouble(THROAT_TAG) / SYNC_STEP);
        if (force || shown != tag.getInt(SHOWN_TAG)) {
            tag.putInt(SHOWN_TAG, shown);
            FlameCombat.dirty(instance, entity);
        }
    }

    private static void arc(ServerLevel level, Vec3 from, Vec3 to) {
        int steps = Mth.clamp((int) (from.distanceTo(to) * 2.0D), 2, 32);
        for (int i = 1; i < steps; i++) {
            Vec3 at = from.lerp(to, (double) i / steps);
            level.sendParticles(TensuraParticleTypes.YELLOW_LIGHTNING_SPARK.get(), at.x, at.y, at.z, 1, 0.08D, 0.08D, 0.08D, 0.0D);
        }
    }

    public static void pop(ServerLevel level, Vec3 at, int kind, float size, int ticks) {
        FlameCombat.send(level, at, new ComicPayloads.PopPayload(at, kind, size, ticks));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ManasSkillInstance instance = getComic(player).orElse(null);
        if (instance == null) {
            return;
        }
        tickThroat(instance, player, 1);
        if (player.tickCount % 10 == 0) {
            updateBoing(instance, player);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!BOINGED.isEmpty()) {
            Iterator<Map.Entry<LivingEntity, Long>> boinged = BOINGED.entrySet().iterator();
            while (boinged.hasNext()) {
                Map.Entry<LivingEntity, Long> entry = boinged.next();
                LivingEntity entity = entry.getKey();
                if (!entity.isAlive() || entity.level().getGameTime() >= entry.getValue()) {
                    boinged.remove();
                    CompoundTag tag = getComic(entity).map(ManasSkillInstance::getTag).orElse(null);
                    setBoing(entity, tag != null && tag.getBoolean(BOING_TAG));
                }
            }
        }

        if (!SLEEPERS.isEmpty()) {
            Iterator<Map.Entry<LivingEntity, Long>> sleepers = SLEEPERS.entrySet().iterator();
            while (sleepers.hasNext()) {
                Map.Entry<LivingEntity, Long> entry = sleepers.next();
                LivingEntity sleeper = entry.getKey();
                if (!sleeper.isAlive() || !(sleeper.level() instanceof ServerLevel level) || level.getGameTime() >= entry.getValue()
                        || !sleeper.hasEffect(TensuraMobEffects.getReference(TensuraMobEffects.SLEEP))) {
                    sleepers.remove();
                    continue;
                }
                if (sleeper.tickCount % SNORE_GAP == 0) {
                    pop(level, sleeper.position().add(0.2D, sleeper.getBbHeight() + 0.2D, 0.0D), SNORE, 0.7F, 30);
                }
            }
        }

        if (!CHAINS.isEmpty()) {
            Iterator<Chain> chains = CHAINS.iterator();
            List<Chain> due = new ArrayList<>();
            while (chains.hasNext()) {
                Chain chain = chains.next();
                if (!chain.owner.isAlive() || chain.left <= 0) {
                    chains.remove();
                } else if (--chain.wait <= 0) {
                    due.add(chain);
                }
            }
            for (Chain chain : due) {
                LivingEntity next = nextZap(chain);
                if (next == null) {
                    CHAINS.remove(chain);
                    continue;
                }
                strike(chain, chain.current.getBoundingBox().getCenter(), next, false);
                chain.left--;
                chain.wait = CHAIN_GAP;
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        BOINGED.clear();
        SLEEPERS.clear();
        CHAINS.clear();
    }

    @EventBusSubscriber(modid = TensuraAcadamia.MODID)
    public static final class ComicPayloads {

        private static final List<PopPayload> CLIENT_POPS = new ArrayList<>();

        private ComicPayloads() {
        }

        public static List<PopPayload> getClientPops() {
            return CLIENT_POPS;
        }

        public record PopPayload(Vec3 at, int kind, float size, int ticks) implements CustomPacketPayload {
            public static final Type<PopPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "comic_pop"));
            public static final StreamCodec<RegistryFriendlyByteBuf, PopPayload> STREAM_CODEC = StreamCodec.of((buf, payload) -> {
                buf.writeVec3(payload.at());
                buf.writeVarInt(payload.kind());
                buf.writeFloat(payload.size());
                buf.writeVarInt(payload.ticks());
            }, buf -> new PopPayload(buf.readVec3(), buf.readVarInt(), buf.readFloat(), buf.readVarInt()));

            @Override
            public Type<? extends CustomPacketPayload> type() {
                return TYPE;
            }
        }

        @SubscribeEvent
        public static void registerPayloads(RegisterPayloadHandlersEvent event) {
            PayloadRegistrar registrar = event.registrar("1");
            registrar.playToClient(PopPayload.TYPE, PopPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> CLIENT_POPS.add(payload)));
        }

    }

}
