package com.radient.tensuraacadamia.ability.unique.quirks;

import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.regestry.skills.QuirkSkills;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.ability.skill.Skill;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import com.radient.tensuraacadamia.util.Modifiers;

public class MultiplierQuirk extends Skill {

    private static final QuirkSkillsConfig.Multiplier CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).Multiplier;

    private static final int INCREASE = 0;

    private static final int HOLD_INTERVAL = 10;

    private static final String LEVEL_TAG = "outputLevel";

    private static final ResourceLocation OUTPUT = ResourceLocation.fromNamespaceAndPath("tracadamia", "multiplier_output");
    private static final ResourceLocation BOOST = ResourceLocation.fromNamespaceAndPath("tracadamia", "multiplier_boost");

    public MultiplierQuirk() {
        super(Skill.SkillType.UNIQUE);
    }

    @Override
    public int getMaxMastery() {
        return (int) CONFIG.masteryPoints;
    }

    @Override
    public double getAuraCost(LivingEntity entity, ManasSkillInstance instance, int mode) {
        return CONFIG.auraCost;
    }

    @Override
    public int getModes(ManasSkillInstance instance) {
        return 1;
    }

    @Override
    public String getModeId(ManasSkillInstance instance, int mode) {
        return mode == INCREASE ? "multiplier.increase" : super.getModeId(instance, mode);
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (mode != INCREASE || entity.level().isClientSide) {
            return;
        }

        if (getNextLevel(instance, entity) != getLevel(instance) && EnergyHelper.isOutOfEnergy(entity, instance, mode)) {
            return;
        }

        changeLevel(instance, entity);
    }

    @Override
    public boolean onHeld(ManasSkillInstance instance, LivingEntity entity, int heldTicks, int mode) {
        if (mode != INCREASE || entity.level().isClientSide) {
            return false;
        }

        if (heldTicks > 0 && heldTicks % HOLD_INTERVAL == 0) {
            changeLevel(instance, entity);
        }

        return true;
    }

    private static int getNextLevel(ManasSkillInstance instance, LivingEntity entity) {
        return Mth.clamp(getLevel(instance) + (entity.isShiftKeyDown() ? -1 : 1), 0, CONFIG.maxLevel);
    }

    private static void changeLevel(ManasSkillInstance instance, LivingEntity entity) {
        int outputLevel = getNextLevel(instance, entity);
        if (outputLevel != getLevel(instance)) {
            instance.getOrCreateTag().putInt(LEVEL_TAG, outputLevel);
            instance.markDirty();
            updateOutput(instance, entity);
        }

        if (entity instanceof Player player) {
            player.displayClientMessage(Component.translatable("tracadamia.skill.multiplier.output_level", outputLevel, CONFIG.maxLevel).withStyle(ChatFormatting.GOLD), true);
        }
    }

    private static int getLevel(ManasSkillInstance instance) {
        CompoundTag tag = instance.getTag();
        return tag == null ? 0 : Mth.clamp(tag.getInt(LEVEL_TAG), 0, CONFIG.maxLevel);
    }
    // boost for other quirks
    private static double getBonus(ManasSkillInstance instance, LivingEntity entity) {
        double perLevel = instance.isMastered(entity) ? CONFIG.multiplierPerLevelMastered : CONFIG.multiplierPerLevel;
        return getLevel(instance) * perLevel;
    }


    public static boolean isBoosting(LivingEntity entity) {
        return SkillAPI.getSkillsFrom(entity).getSkill(QuirkSkills.MULTIPLIER.get()).filter(instance -> instance.getMastery() >= 0.0D && instance.isToggled()).isPresent();
    }

    public static double getGlacierMultiplier(LivingEntity entity) {
        return isBoosting(entity) ? CONFIG.glacierMultiplier : 1.0D;
    }

    public static double getSpringEnergyMultiplier(LivingEntity entity) {
        return isBoosting(entity) ? CONFIG.springEnergyMultiplier : 1.0D;
    }

    @Override
    public boolean canBeToggled(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public void onToggleOn(ManasSkillInstance instance, LivingEntity entity) {
        updateBoost(instance, entity);
    }

    @Override
    public void onToggleOff(ManasSkillInstance instance, LivingEntity entity) {
        updateBoost(instance, entity);
    }

    private static void updateBoost(ManasSkillInstance instance, LivingEntity entity) {
        if (!entity.level().isClientSide) {
            HeavyPayloadQuirk.applyElementBoosts(entity, BOOST, instance.isToggled() && instance.getMastery() >= 0.0D ? CONFIG.elementBoost : 0.0D);
        }
    }

    public static double getOutput(LivingEntity entity) {
        return SkillAPI.getSkillsFrom(entity).getSkill(QuirkSkills.MULTIPLIER.get()).filter(instance -> instance.getMastery() >= 0.0D)
                .map(instance -> 1.0D + getBonus(instance, entity)).orElse(1.0D);
    }

    // Multiplies attack damage
    private static void updateOutput(ManasSkillInstance instance, LivingEntity entity) {
        AttributeInstance attack = entity.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack == null || entity.level().isClientSide) {
            return;
        }

        double armor = getLevel(instance) * (instance.isMastered(entity) ? CONFIG.armorPerLevelMastered : CONFIG.armorPerLevel);
        Modifiers.set(entity, Attributes.ARMOR, OUTPUT, armor, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

        double bonus = getBonus(instance, entity);
        if (bonus <= 0.0D) {
            attack.removeModifier(OUTPUT);
            return;
        }

        AttributeModifier current = attack.getModifier(OUTPUT);
        if (current != null && current.amount() == bonus) {
            return;
        }

        attack.addOrReplacePermanentModifier(new AttributeModifier(OUTPUT, bonus, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    @Override
    public boolean canTick(ManasSkillInstance instance, LivingEntity entity) {
        return instance.getMastery() >= 0.0D;
    }

    @Override
    public void onTick(ManasSkillInstance instance, LivingEntity entity) {
        updateOutput(instance, entity);
        updateBoost(instance, entity);
        if (getLevel(instance) <= 0) {
            return;
        }

        CompoundTag tag = instance.getOrCreateTag();
        int time = tag.getInt("activatedTimes");
        if (time % BASE_CONFIG.Mastery.masteryActivateTime == 0) {
            instance.addMasteryPoint(entity);
        }

        tag.putInt("activatedTimes", time + 1);
    }

    @Override
    public void onRespawn(ManasSkillInstance instance, ServerPlayer owner, boolean conqueredEnd) {
        updateOutput(instance, owner);
        updateBoost(instance, owner);
    }

    @Override
    public void onForgetSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onForgetSkill(instance, entity);
        HeavyPayloadQuirk.applyElementBoosts(entity, BOOST, 0.0D);
        Modifiers.set(entity, Attributes.ARMOR, OUTPUT, 0.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

        AttributeInstance attack = entity.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            attack.removeModifier(OUTPUT);
        }
    }

}
