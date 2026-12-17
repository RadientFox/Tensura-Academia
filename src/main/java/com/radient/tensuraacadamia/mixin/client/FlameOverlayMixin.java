package com.radient.tensuraacadamia.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.radient.tensuraacadamia.client.FlameClient;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public abstract class FlameOverlayMixin {

    @Inject(method = "renderFlame", at = @At("HEAD"))
    private void tracadamia$flameStart(PoseStack poseStack, MultiBufferSource buffers, Entity entity, Quaternionf rotation, CallbackInfo ci) {
        FlameClient.beginFlame(entity);
    }

    @Inject(method = "renderFlame", at = @At("RETURN"))
    private void tracadamia$flameEnd(PoseStack poseStack, MultiBufferSource buffers, Entity entity, Quaternionf rotation, CallbackInfo ci) {
        FlameClient.endFlame();
    }

    @Redirect(method = "renderFlame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/Material;sprite()Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;", ordinal = 0))
    private TextureAtlasSprite tracadamia$firstFlame(Material material) {
        return FlameClient.flameSprite(material, 0);
    }

    @Redirect(method = "renderFlame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/Material;sprite()Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;", ordinal = 1))
    private TextureAtlasSprite tracadamia$secondFlame(Material material) {
        return FlameClient.flameSprite(material, 1);
    }

    @ModifyArg(method = "fireVertex", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;setColor(I)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private static int tracadamia$flameColor(int color) {
        return FlameClient.flameColor(color);
    }

}
