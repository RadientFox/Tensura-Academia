package com.radient.tensuraacadamia.entity;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.ability.unique.quirks.FrostQuirk;
import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.TensuraSkill;
import io.github.manasmods.tensura.entity.magic.spike.IcePillarEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = TensuraAcadamia.MODID)
public class GlacierEntity extends IcePillarEntity {

    public static final DeferredHolder<EntityType<?>, EntityType<GlacierEntity>> TYPE = DeferredHolder.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(TensuraAcadamia.MODID, "frost_glacier"));

    private static final QuirkSkillsConfig.Frost CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).Frost;

    public GlacierEntity(EntityType<? extends GlacierEntity> type, Level level) {
        super(type, level);
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.ENTITY_TYPE, TYPE.getId(), () -> EntityType.Builder.<GlacierEntity>of(GlacierEntity::new, MobCategory.MISC)
                .sized(1.0F, 1.0F)
                .clientTrackingRange(16)
                .noSummon()
                .build(TYPE.getId().toString()));
    }

    public static GlacierEntity create(ServerLevel level, LivingEntity owner, ManasSkillInstance instance, LivingEntity target, int life) {
        GlacierEntity glacier = new GlacierEntity(TYPE.get(), level);
        glacier.setOwner(owner);
        glacier.setBlockState(Blocks.ICE.defaultBlockState());
        float width = Math.max(1.4F, target.getBbWidth() + 1.0F);
        float height = target.getBbHeight() + 0.7F;
        glacier.setSize(width);
        glacier.setHeight(height / width);
        glacier.setLife(life);
        glacier.setExtendingTick(10);
        glacier.setHealth((float) CONFIG.freezeHealth);
        glacier.setSkill(owner, instance, (TensuraSkill) instance.getSkill(), FrostQuirk.FREEZE);
        glacier.setPos(target.getX(), target.getY() - 0.1D, target.getZ());
        return glacier;
    }

    @Override
    public boolean canHitEntity(Entity target) {
        return false;
    }

}
