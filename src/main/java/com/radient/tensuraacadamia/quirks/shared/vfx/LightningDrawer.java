package com.radient.tensuraacadamia.quirks.shared.vfx;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.radient.tensuraacadamia.quirks.shared.BeamGeometry;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public record LightningDrawer(VertexConsumer core, VertexConsumer glow, Matrix4f matrix, Vec3 camera,
                              double time, Palette palette) {
    private static final int SIDES = 6;

    public record Palette(int inner, int hot, int outer) {}

    public static final Palette COBALT = new Palette(0x60DEFF, 0xEDF9FF, 0x286FFF);
    public static final Palette YELLOW = new Palette(0xFFE14A, 0xFFFDE8, 0xFFA200);

    public static final RenderType GLOW = GlowType.TYPE;

    public LightningDrawer withPalette(Palette other) {
        return new LightningDrawer(core, glow, matrix, camera, time, other);
    }

    public Vec3[] bolt(Vec3 from, Vec3 to, double width, double jitter, double alpha, long seed) {
        Vec3 delta = to.subtract(from);
        double length = delta.length();
        if (length < 0.025 || alpha <= 0) return new Vec3[]{from};
        Vec3 forward = delta.scale(1 / length), right = BeamGeometry.perpendicular(forward);
        Vec3 up = forward.cross(right);
        int segments = Math.clamp((int) (length * 1.65), 3, 26);
        RandomSource random = RandomSource.create(seed);
        double amount = Math.min(jitter, length * 0.27);
        Vec3[] path = new Vec3[segments + 1];
        double[] radius = new double[segments + 1];
        path[0] = from;
        path[segments] = to;
        radius[0] = width * 0.85;
        radius[segments] = width * 0.18;
        for (int i = 1; i < segments; i++) {
            double t = (double) i / segments;
            double phase = random.nextDouble() * Math.TAU;
            path[i] = from.lerp(to, t)
                    .add(right.scale((random.nextDouble() - 0.5) * amount * 1.79 + Math.sin(time * 1.3 + phase) * amount * 0.23))
                    .add(up.scale((random.nextDouble() - 0.5) * amount * 1.65 + Math.cos(time * 1.1 + phase) * amount * 0.19));
            radius[i] = width * (1.14 - 0.48 * t) * (0.65 + random.nextDouble() * 0.67);
        }

        Vec3[] radial = new Vec3[SIDES];
        for (int side = 0; side < SIDES; side++) {
            double angle = side * Math.TAU / SIDES;
            radial[side] = right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
        }
        double power = alpha * (0.92 + 0.08 * Math.sin(time * 2.7 + (seed & 31)));
        Vec3 previousSide = billboardSide(from, path[1].subtract(from)).scale(radius[0] * 4);
        for (int i = 1; i <= segments; i++) {
            Vec3 tangent = path[Math.min(i + 1, segments)].subtract(path[i - 1]);
            Vec3 side = billboardSide(path[i], tangent).scale(radius[i] * 4);
            if (previousSide.dot(side) < 0) side = side.reverse();
            Vec3 a = path[i - 1].subtract(camera), b = path[i].subtract(camera);
            for (int face = 0; face < SIDES; face++) {
                Vec3 v = radial[face], w = radial[(face + 1) % SIDES];
                int color = face % 2 == 0 ? palette.inner : palette.hot;
                quad(core, a.add(v.scale(radius[i - 1])), b.add(v.scale(radius[i])),
                        b.add(w.scale(radius[i])), a.add(w.scale(radius[i - 1])), color, power);
            }
            fringe(a, b, previousSide, side, power * 0.48);
            previousSide = side;
        }
        return path;
    }

    public Vec3[] forkedBolt(Vec3 from, Vec3 to, double width, double jitter, double alpha, long seed, int forks) {
        Vec3[] path = bolt(from, to, width, jitter, alpha, seed);
        if (path.length <= 2) return path;
        Vec3 right = BeamGeometry.perpendicular(to.subtract(from));
        Vec3 up = right.cross(to.subtract(from).normalize());
        RandomSource random = RandomSource.create(seed * 31 + 7);
        double length = from.distanceTo(to);
        for (int i = 0; i < forks; i++) {
            int joint = 1 + random.nextInt(Math.max(1, path.length - 2));
            Vec3 root = path[joint];
            double reach = length * (0.18 + random.nextDouble() * 0.22);
            Vec3 direction = to.subtract(from).normalize().scale(0.6)
                    .add(right.scale(random.nextDouble() - 0.5).scale(1.6))
                    .add(up.scale(random.nextDouble() - 0.5).scale(1.6)).normalize();
            bolt(root, root.add(direction.scale(reach)), width * 0.45, jitter * 0.9, alpha * 0.7, seed + 97L * (i + 1));
        }
        return path;
    }

    public void sparks(Vec3 center, double reach, double alpha, long seed, int count) {
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < count; i++) {
            Vec3 end = center.add(new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5)
                    .normalize().scale(reach * (0.45 + random.nextDouble() * 0.55)));
            bolt(center, end, 0.014, 0.13, alpha, seed + i);
        }
    }

    public void flash(Vec3 world, double radius, double alpha) {
        if (alpha <= 0) return;
        Vec3 center = world.subtract(camera);
        Vec3 normal = center.normalize();
        if (normal.lengthSqr() < 1e-8) return;
        Vec3 right = BeamGeometry.perpendicular(normal), up = normal.cross(right);
        for (int i = 0; i < 10; i++) {
            double a = Math.TAU * i / 10, b = Math.TAU * (i + 1) / 10;
            Vec3 rimA = center.add(right.scale(Math.cos(a) * radius)).add(up.scale(Math.sin(a) * radius));
            Vec3 rimB = center.add(right.scale(Math.cos(b) * radius)).add(up.scale(Math.sin(b) * radius));
            point(glow, center, palette.hot, alpha);
            point(glow, rimA, palette.outer, 0);
            point(glow, rimB, palette.outer, 0);
            point(glow, center, palette.hot, alpha);
        }
    }

    private Vec3 billboardSide(Vec3 point, Vec3 direction) {
        Vec3 side = direction.cross(camera.subtract(point)).normalize();
        return side.lengthSqr() < 1e-8 ? BeamGeometry.perpendicular(direction) : side;
    }

    private void fringe(Vec3 a, Vec3 b, Vec3 sideA, Vec3 sideB, double alpha) {
        point(glow, a.subtract(sideA), palette.outer, 0);
        point(glow, b.subtract(sideB), palette.outer, 0);
        point(glow, b, palette.inner, alpha);
        point(glow, a, palette.inner, alpha);
        point(glow, a, palette.inner, alpha);
        point(glow, b, palette.inner, alpha);
        point(glow, b.add(sideB), palette.outer, 0);
        point(glow, a.add(sideA), palette.outer, 0);
    }

    private void quad(VertexConsumer vertices, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color, double alpha) {
        point(vertices, a, color, alpha);
        point(vertices, b, color, alpha);
        point(vertices, c, color, alpha);
        point(vertices, d, color, alpha);
    }

    private void point(VertexConsumer vertices, Vec3 point, int color, double alpha) {
        vertices.addVertex(matrix, (float) point.x, (float) point.y, (float) point.z)
                .setColor(color >> 16 & 255, color >> 8 & 255, color & 255, (int) (255 * Math.clamp(alpha, 0, 1)));
    }

    private static final class GlowType extends RenderType {
        private static final RenderType TYPE = create("tracadamia_lightning_glow", DefaultVertexFormat.POSITION_COLOR,
                VertexFormat.Mode.QUADS, 1536, false, true, CompositeState.builder()
                        .setShaderState(POSITION_COLOR_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY)
                        .setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL)
                        .setOutputState(PARTICLES_TARGET).createCompositeState(false));

        private GlowType() {
            super("", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 0, false, false, () -> {}, () -> {});
        }
    }
}
