package com.radient.tensuraacadamia.client;


import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.entity.DecayCrumbleEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public class DecayCrumbleRenderer extends EntityRenderer<DecayCrumbleEntity> {

    private static final int STATUE = DecayCrumbleEntity.STATUE_TICKS;
    private static final int CREEP = DecayCrumbleEntity.CREEP_TICKS;
    private static final int SPAN = DecayCrumbleEntity.SPAN;
    private static final int SPLIT = 2;

    private static final float[][] STONE = {
            {0.50F, 0.50F, 0.52F}, {0.42F, 0.42F, 0.44F}, {0.58F, 0.58F, 0.60F},
            {0.36F, 0.36F, 0.38F}, {0.65F, 0.64F, 0.62F}, {0.47F, 0.46F, 0.45F}
    };
    private static final float[] DUST = {0.78F, 0.75F, 0.69F};

    public DecayCrumbleRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    private static final class QuadCapture implements VertexConsumer {
        final List<float[]> quads = new ArrayList<>();
        private float[] cur = new float[12];
        private int n = 0;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            cur[n * 3] = x;
            cur[n * 3 + 1] = y;
            cur[n * 3 + 2] = z;
            if (++n == 4) {
                quads.add(cur);
                cur = new float[12];
                n = 0;
            }
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }

    private static <T extends Entity> void renderInto(T victim, float partialTick, MultiBufferSource source) {
        EntityRenderer<? super T> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(victim);
        renderer.render(victim, victim.getYRot(), partialTick, new PoseStack(), source, 0xF000F0);
    }

    private static void capture(DecayCrumbleEntity statue, float partialTick) {
        Entity victim = statue.level().getEntity(statue.getVictimId());
        if (victim == null) return;

        QuadCapture body = new QuadCapture();
        QuadCapture junk = new QuadCapture();
        DecayCrumbleEntity.CAPTURING = true;
        try {
            renderInto(victim, partialTick, type -> type.toString().startsWith("RenderType[text") ? junk : body);
        } catch (Exception ex) {
            TensuraAcadamia.LOGGER.warn("Decay crumble capture failed", ex);
        } finally {
            DecayCrumbleEntity.CAPTURING = false;
        }

        if (!body.quads.isEmpty()) {
            statue.shape = body.quads;
        }
    }

    private static void corner(float[] q, float u, float v, float[] out, int at) {
        float w0 = (1.0F - u) * (1.0F - v);
        float w1 = u * (1.0F - v);
        float w2 = u * v;
        float w3 = (1.0F - u) * v;
        for (int k = 0; k < 3; k++) {
            out[at + k] = q[k] * w0 + q[3 + k] * w1 + q[6 + k] * w2 + q[9 + k] * w3;
        }
    }

    private static void piece(VertexConsumer vc, Matrix4f m, int i, float[] q, int a, int b, float h, float time) {
        float u0 = a / (float) SPLIT, u1 = (a + 1) / (float) SPLIT;
        float v0 = b / (float) SPLIT, v1 = (b + 1) / (float) SPLIT;

        float[] c = new float[12];
        corner(q, u0, v0, c, 0);
        corner(q, u1, v0, c, 3);
        corner(q, u1, v1, c, 6);
        corner(q, u0, v1, c, 9);

        float cx = (c[0] + c[3] + c[6] + c[9]) * 0.25F;
        float cy = (c[1] + c[4] + c[7] + c[10]) * 0.25F;
        float cz = (c[2] + c[5] + c[8] + c[11]) * 0.25F;
        float hy = Mth.clamp(cy / h, 0.0F, 1.0F);

        float sweep = hy * CREEP + hash(i, 1, 3) * 4.0F;
        if (time < sweep) return;

        float dx = 0.0F, dy = 0.0F, dz = 0.0F;
        float scale = 1.0F;
        float alpha = 1.0F;
        float dust = 0.0F;
        float yaw = 0.0F;

        float crumbleT = time - STATUE;
        float release = (1.0F - hy) * 24.0F + hash(i, 2, 3) * 12.0F;
        float life = 18.0F + hash(i, 3, 3) * 10.0F;
        float age = crumbleT - release;

        if (age < 0.0F) {
            if (crumbleT > -8.0F) {
                float j = 0.025F * Mth.clamp((crumbleT + 8.0F) / 8.0F, 0.0F, 1.0F);
                dx = (hash(i, 4, 3) - 0.5F) * j;
                dy = (hash(i, 5, 3) - 0.5F) * j;
                dz = (hash(i, 6, 3) - 0.5F) * j;
            }
        } else {
            if (age >= life) return;
            float p = age / life;
            float e = 1.0F - (1.0F - p) * (1.0F - p) * (1.0F - p);

            float rad = Mth.sqrt(cx * cx + cz * cz);
            float ox, oz;
            if (rad > 1.0E-3F) {
                ox = cx / rad;
                oz = cz / rad;
            } else {
                float ang = hash(i, 7, 3) * Mth.TWO_PI;
                ox = Mth.cos(ang);
                oz = Mth.sin(ang);
            }
            float spread = (0.1F + 0.45F * hash(i, 8, 3)) * e;
            dx = ox * spread;
            dz = oz * spread;
            float fallenY = Math.max(0.05F, cy - (cy + 0.1F) * p * p);
            dy = fallenY - cy;

            yaw = (hash(i, 10, 3) - 0.5F) * 3.0F * p;
            dust = Mth.clamp(p * 1.6F, 0.0F, 1.0F);
            float fade = Mth.clamp((p - 0.5F) / 0.5F, 0.0F, 1.0F);
            alpha = 1.0F - fade * fade * (3.0F - 2.0F * fade);
            scale = 1.0F - 0.5F * p;
        }

        if (alpha < 0.01F) return;

        float e1x = c[3] - c[0], e1y = c[4] - c[1], e1z = c[5] - c[2];
        float e2x = c[9] - c[0], e2y = c[10] - c[1], e2z = c[11] - c[2];
        float nx = e1y * e2z - e1z * e2y;
        float ny = e1z * e2x - e1x * e2z;
        float nz = e1x * e2y - e1y * e2x;
        float len = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        float shade = len > 1.0E-6F ? 0.72F + 0.28F * Math.abs(ny / len) : 0.85F;

        float[] base = STONE[(int) (hash(i, 11, 3) * STONE.length) % STONE.length];
        float r = Mth.lerp(dust, base[0] * shade, DUST[0]);
        float g = Mth.lerp(dust, base[1] * shade, DUST[1]);
        float bl = Mth.lerp(dust, base[2] * shade, DUST[2]);

        float cs = Mth.cos(yaw), sn = Mth.sin(yaw);
        for (int k = 0; k < 4; k++) {
            float ox = (c[k * 3] - cx) * scale;
            float oy = (c[k * 3 + 1] - cy) * scale;
            float oz = (c[k * 3 + 2] - cz) * scale;
            float rx = ox * cs - oz * sn;
            float rz = ox * sn + oz * cs;
            vc.addVertex(m, cx + dx + rx, cy + dy + oy, cz + dz + rz).setColor(r, g, bl, alpha);
        }
    }

    private static float hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    @Override
    public boolean shouldRender(DecayCrumbleEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(DecayCrumbleEntity entity) {
        return ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    }

    @Override
    public void render(DecayCrumbleEntity entity, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int light) {
        float time = entity.tickCount + partialTick;
        if (time > SPAN) return;

        if (entity.shape == null && !entity.captureTried) {
            entity.captureTried = true;
            capture(entity, partialTick);
        }
        List<float[]> quads = entity.shape;
        if (quads == null) return;

        float h = Math.max(0.1F, entity.getBoxHeight());
        Matrix4f m = new Matrix4f(poseStack.last().pose());
        VertexConsumer vc = buffer.getBuffer(RenderType.debugQuads());

        int index = 0;
        for (float[] q : quads) {
            for (int a = 0; a < SPLIT; a++) {
                for (int b = 0; b < SPLIT; b++) {
                    piece(vc, m, index++, q, a, b, h, time);
                }
            }
        }

        super.render(entity, yaw, partialTick, poseStack, buffer, light);
    }
}