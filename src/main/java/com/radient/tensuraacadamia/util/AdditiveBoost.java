package com.radient.tensuraacadamia.util;

import com.radient.tensuraacadamia.TensuraAcadamia;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public final class AdditiveBoost {

    private static final ResourceLocation COMBINED = ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "additive_boost");
    private static final String TAG = "tracadamia_additive_boosts";
    private static final int REFRESH_TICKS = 10;

    private AdditiveBoost() {
    }

    public static void apply(LivingEntity entity, Holder<Attribute> attribute, ResourceLocation id, double added) {
        AttributeInstance boost = entity.getAttribute(attribute);
        if (boost == null || entity.level().isClientSide) {
            return;
        }

        if (boost.getModifier(id) != null) {
            boost.removeModifier(id);
        }

        String key = attribute.getRegisteredName();
        CompoundTag all = entity.getPersistentData().getCompound(TAG);
        CompoundTag sources = all.getCompound(key);
        String source = id.toString();
        if (added <= 0.0D) {
            if (!sources.contains(source)) {
                refresh(entity, attribute, sources);
                return;
            }
            sources.remove(source);
        } else if (sources.getDouble(source) == added) {
            refresh(entity, attribute, sources);
            return;
        } else {
            sources.putDouble(source, added);
        }

        if (sources.isEmpty()) {
            all.remove(key);
        } else {
            all.put(key, sources);
        }
        if (all.isEmpty()) {
            entity.getPersistentData().remove(TAG);
        } else {
            entity.getPersistentData().put(TAG, all);
        }
        refresh(entity, attribute, sources);
    }

    private static void refresh(LivingEntity entity, Holder<Attribute> attribute, CompoundTag sources) {
        AttributeInstance boost = entity.getAttribute(attribute);
        if (boost == null) {
            return;
        }

        double total = 0.0D;
        for (String source : sources.getAllKeys()) {
            total += sources.getDouble(source);
        }

        AttributeModifier current = boost.getModifier(COMBINED);
        if (total <= 0.0D) {
            if (current != null) {
                boost.removeModifier(COMBINED);
            }
            return;
        }

        double factor = current == null ? 1.0D : 1.0D + current.amount();
        double others = factor > 0.0D ? boost.getValue() / factor : 0.0D;
        if (others <= 1.0E-4D) {
            if (current != null) {
                boost.removeModifier(COMBINED);
            }
            return;
        }

        double amount = total / others;
        if (current == null || Math.abs(current.amount() - amount) > 1.0E-9D) {
            boost.addOrReplacePermanentModifier(new AttributeModifier(COMBINED, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity) || entity.level().isClientSide || entity.tickCount % REFRESH_TICKS != 0
                || !entity.getPersistentData().contains(TAG)) {
            return;
        }

        CompoundTag all = entity.getPersistentData().getCompound(TAG);
        for (String key : all.getAllKeys()) {
            ResourceLocation name = ResourceLocation.tryParse(key);
            if (name != null) {
                BuiltInRegistries.ATTRIBUTE.getHolder(name).ifPresent(attribute -> refresh(entity, attribute, all.getCompound(key)));
            }
        }
    }

}
