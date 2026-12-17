package com.radient.tensuraacadamia.quirks.binging_ball;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.radient.tensuraacadamia.TensuraAcadamia;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = TensuraAcadamia.MODID, value = Dist.CLIENT)
public final class BingingBallRenderer extends EntityRenderer<BingingBall> {
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final RenderType METAL = RenderType.entityCutoutNoCull(WHITE);
    private static final int OUTLINE = 0x222034;
    private static final int SHELL = 0x33334D;
    private static final int SHELL_TOP = 0x4B4D68;
    private static final int SHELL_REFLECTION = 0x686F92;
    private static final int INSET = 0x171323;
    private static final int MOUTH_RIM = 0x382A48;
    private static final int MOUTH_PAD = 0x2C2236;
    private static final int TOOTH_FACE = 0xF9F7FF;
    private static final int TOOTH_SIDE = 0xB7B8D0;
    private static final int HARDWARE = 0x696A6A;
    private static final int SHELL_SIDES = 16, SHELL_RINGS = 5;
    private static final double HINGE = -0.77;
    private static final double SOCKET_DEPTH = 1.14;
    private static final double GUM_HEIGHT = 0.13;
    private static final double RIM_LATITUDE = Math.asin(GUM_HEIGHT);
    private static final double TOOTH_STEP = 0.20;
    private static final double TOOTH_RADIUS = 0.91;
    private static final List<Face> UPPER_JAW = makeJaw(1);
    private static final List<Face> LOWER_JAW = makeJaw(-1);
    private static final List<Face> SOCKET = makeSocket();
    private static final List<Face> LINK = makeLink();

    public BingingBallRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(BingingBallEntities.BALL.get(), BingingBallRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(BingingBall ball) {
        return WHITE;
    }

    @Override
    public boolean shouldRender(BingingBall ball, Frustum frustum, double x, double y, double z) {
        if (super.shouldRender(ball, frustum, x, y, z)) return true;
        LivingEntity caster = ball.clientCaster();
        if (caster == null || caster.isInvisible() || !ball.shouldRender(x, y, z)) return false;
        return frustum.isVisible(new AABB(ball.position(), caster.getEyePosition()).inflate(1));
    }

    @Override
    public void render(BingingBall ball, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers, int light) {
        double age = ball.phaseAge() + partialTick;
        float pitch = Mth.lerp(partialTick, ball.xRotO, ball.getXRot());
        float facing = Mth.rotLerp(partialTick, ball.yRotO, ball.getYRot());
        double growth = ball.phase() == BingingBall.FORMING ? smooth(age / 8) : 1;
        float radius = ball.mode().radius * (float) Mth.lerp(growth, 0.18, 1);
        int metalLight = LightTexture.pack(Math.max(8, LightTexture.block(light)), LightTexture.sky(light));
        VertexConsumer metal = buffers.getBuffer(METAL);

        poses.pushPose();
        poses.mulPose(Axis.YP.rotationDegrees(-facing));
        poses.mulPose(Axis.XP.rotationDegrees(pitch));
        poses.scale(radius, radius, radius);
        double opening = jawOpening(ball, age);
        drawJaw(poses, metal, UPPER_JAW, (float) -opening, metalLight);
        drawJaw(poses, metal, LOWER_JAW, (float) (opening * 0.48), metalLight);
        drawMesh(metal, poses.last(), SOCKET, metalLight, 0, 0);
        poses.popPose();

        LivingEntity caster = ball.clientCaster();
        if (caster != null && !caster.isInvisible()) {
            Vec3 forward = Vec3.directionFromRotation(pitch, facing);
            Vec3 socket = forward.scale(-SOCKET_DEPTH * radius);
            Vec3 anchor = caster.getPosition(partialTick).subtract(ball.getPosition(partialTick))
                    .add(0, caster.getBbHeight() * 0.72, 0);
            chain(poses, metal, ball, partialTick, socket, anchor, metalLight);
        }

        super.render(ball, yaw, partialTick, poses, buffers, light);
    }

    private static double jawOpening(BingingBall ball, double age) {
        if (ball.phase() == BingingBall.FORMING) return 0.23 * smooth(age / 8);
        if (ball.phase() == BingingBall.FLYING) return 0.29;
        int interval = ball.chewInterval();
        if (interval == 0 || ball.snapJawClosed()) return 0;
        double cycle = (age % interval) / interval;
        double windup = smooth((cycle - 0.12) / 0.70);
        double close = 1 - smooth((cycle - 0.85) / 0.15);
        return 0.46 * windup * close;
    }

    private static void drawJaw(PoseStack poses, VertexConsumer metal, List<Face> mesh, float angle, int light) {
        poses.pushPose();
        poses.translate(0, 0, HINGE);
        poses.mulPose(Axis.XP.rotation(angle));
        poses.translate(0, 0, -HINGE);
        drawMesh(metal, poses.last(), mesh, light, 0, 0);
        poses.popPose();
    }

    private static List<Face> makeJaw(int side) {
        List<Face> faces = new ArrayList<>();
        for (int i = 0; i < SHELL_SIDES; i++) {
            double a = i * Math.TAU / SHELL_SIDES;
            double b = (i + 1) * Math.TAU / SHELL_SIDES;
            for (int row = 0; row < SHELL_RINGS; row++) {
                double lower = Mth.lerp((double) row / SHELL_RINGS, RIM_LATITUDE, Math.PI / 2);
                double upper = Mth.lerp((row + 1.0) / SHELL_RINGS, RIM_LATITUDE, Math.PI / 2);
                Vec3 p = shellPoint(a, lower, side), q = shellPoint(b, lower, side);
                Vec3 r = shellPoint(b, upper, side), s = shellPoint(a, upper, side);
                Vec3 center = p.add(q).add(r).add(s).normalize();
                double highlight = Math.max(0, center.dot(new Vec3(-0.45, 0.7, 0.5)));
                int color = mix(SHELL, SHELL_TOP, Math.max(0, center.y));
                color = mix(color, SHELL_REFLECTION, Math.pow(highlight, 6) * 0.68);
                if (side > 0) face(faces, p, q, r, s, color);
                else face(faces, q, p, s, r, color);
            }
            Vec3 p = shellPoint(side > 0 ? b : a, RIM_LATITUDE, side);
            Vec3 q = shellPoint(side > 0 ? a : b, RIM_LATITUDE, side);
            Vec3 innerP = new Vec3(p.x * 0.85, side * 0.09, p.z * 0.85);
            Vec3 innerQ = new Vec3(q.x * 0.85, side * 0.09, q.z * 0.85);
            Vec3 center = new Vec3(0, side * 0.036, -0.13);
            face(faces, p, q, innerQ, innerP, MOUTH_RIM);
            face(faces, innerP, innerQ, center, center, MOUTH_PAD);
        }
        // The two rows share the same angular pitch and alternate along the rim.
        int firstTooth = side > 0 ? -4 : -3;
        for (int i = firstTooth; i <= -firstTooth; i += 2) {
            addTooth(faces, i * TOOTH_STEP, side);
        }
        return List.copyOf(faces);
    }

    private static Vec3 shellPoint(double angle, double latitude, int side) {
        double ring = Math.cos(latitude);
        return new Vec3(Math.sin(angle) * ring, side * Math.sin(latitude), Math.cos(angle) * ring);
    }

    private static void addTooth(List<Face> faces, double angle, int side) {
        double halfWidth = TOOTH_STEP - 0.015;
        Vec3 normal = shellPoint(angle, 0, side);
        double rootY = side * GUM_HEIGHT;
        Vec3 left = shellPoint(angle + side * halfWidth, 0, side).scale(TOOTH_RADIUS).add(0, rootY, 0);
        Vec3 right = shellPoint(angle - side * halfWidth, 0, side).scale(TOOTH_RADIUS).add(0, rootY, 0);
        Vec3 inside = normal.scale(TOOTH_RADIUS - 0.15).add(0, rootY, 0);
        Vec3 tip = normal.scale(TOOTH_RADIUS).add(0, -side * (GUM_HEIGHT - 0.021), 0);
        face(faces, left, right, tip, tip, TOOTH_FACE);
        face(faces, left, tip, inside, inside, TOOTH_SIDE);
        face(faces, right, inside, tip, tip, TOOTH_SIDE);
    }

    private static List<Face> makeSocket() {
        List<Face> faces = new ArrayList<>();
        Vec3 backCenter = new Vec3(0, 0, -0.86);
        Vec3 center = new Vec3(0, 0, -0.24);
        for (int i = 0; i < SHELL_SIDES; i++) {
            double a = i * Math.TAU / SHELL_SIDES, b = (i + 1) * Math.TAU / SHELL_SIDES;
            Vec3 backA = new Vec3(0.40 * Math.cos(a), 0.23 * Math.sin(a), backCenter.z);
            Vec3 backB = new Vec3(0.40 * Math.cos(b), 0.23 * Math.sin(b), backCenter.z);
            Vec3 frontA = new Vec3(0.44 * Math.cos(a), 0.20 * Math.sin(a), center.z);
            Vec3 frontB = new Vec3(0.44 * Math.cos(b), 0.20 * Math.sin(b), center.z);
            face(faces, backA, backB, frontB, frontA, INSET);
            face(faces, backB, backA, backCenter, backCenter, INSET);
            face(faces, frontA, frontB, center, center, MOUTH_PAD);
        }
        box(faces, -0.16, -0.12, -SOCKET_DEPTH, 0.16, 0.12, -0.85, HARDWARE);
        return List.copyOf(faces);
    }

    private static List<Face> makeLink() {
        List<Face> faces = new ArrayList<>();
        Vec3[] outerLow = rectangle(-0.23, 1, 0.70);
        Vec3[] outerHigh = rectangle(0.23, 1, 0.70);
        Vec3[] innerLow = rectangle(-0.23, 0.59, 0.51);
        Vec3[] innerHigh = rectangle(0.23, 0.59, 0.51);
        shell(faces, outerLow, outerHigh, 0x545264);
        shell(faces, innerHigh, innerLow, OUTLINE);
        for (int i = 0; i < outerLow.length; i++) {
            int j = (i + 1) % outerLow.length;
            face(faces, outerLow[i], outerLow[j], innerLow[j], innerLow[i], HARDWARE);
            face(faces, outerHigh[j], outerHigh[i], innerHigh[i], innerHigh[j], HARDWARE);
        }
        return List.copyOf(faces);
    }

    private static void chain(PoseStack poses, VertexConsumer metal, BingingBall ball, float partialTick,
                              Vec3 socket, Vec3 anchor, int light) {
        Vec3 span = anchor.subtract(socket);
        double length = span.length();
        if (length < 0.045) return;
        double width = 0.053 + ball.mode().radius * 0.092;
        double spacing = 0.29 + ball.mode().radius * 0.18;
        int count = Mth.clamp(Mth.ceil(length / spacing), 1, 84);
        double step = length / count;
        double sag = Math.min(0.75, length * 0.083);
        double pulse = ball.drainTicks() == 0 ? -1
                : (BingingBall.DRAIN_TICKS - ball.drainTicks() + partialTick) / BingingBall.DRAIN_TICKS;
        int energy = ball.mode() == BingingBallQuirk.Mode.BANQUET ? 0xEEE7FF : 0xC0C1DC;
        Quaternionf orientation = new Quaternionf();
        for (int i = 0; i < count; i++) {
            double t = (i + 0.5) / count;
            Vec3 point = socket.add(span.scale(t)).add(0, -4 * sag * t * (1 - t), 0);
            Vec3 tangent = span.add(0, 4 * sag * (2 * t - 1), 0).normalize();
            double glow = pulse < 0 ? 0 : smooth(1 - Math.abs(t - pulse) * 9.0);
            poses.pushPose();
            poses.translate(point.x, point.y, point.z);
            poses.mulPose(orientation.rotationTo(0, 0, 1, (float) tangent.x, (float) tangent.y, (float) tangent.z));
            poses.mulPose(Axis.ZP.rotationDegrees((i & 1) == 0 ? 15 : 105));
            poses.scale((float) Math.min(width, step * 0.44), (float) width, (float) step);
            drawMesh(metal, poses.last(), LINK, glow > 0.25 ? LightTexture.FULL_BRIGHT : light, energy, glow);
            poses.popPose();
        }
    }

    private record Face(Vec3 a, Vec3 b, Vec3 c, Vec3 d, Vec3 normal, int color) {}

    private static Vec3[] rectangle(double y, double x, double z) {
        return new Vec3[]{
                new Vec3(-x, y, -z), new Vec3(x, y, -z),
                new Vec3(x, y, z), new Vec3(-x, y, z)
        };
    }

    private static void shell(List<Face> faces, Vec3[] low, Vec3[] high, int color) {
        for (int i = 0; i < low.length; i++) {
            int j = (i + 1) % low.length;
            face(faces, low[i], high[i], high[j], low[j], color);
        }
    }

    private static void box(List<Face> faces, double x0, double y0, double z0,
                            double x1, double y1, double z1, int color) {
        Vec3 a = new Vec3(x0, y0, z0), b = new Vec3(x1, y0, z0);
        Vec3 c = new Vec3(x1, y0, z1), d = new Vec3(x0, y0, z1);
        Vec3 e = new Vec3(x0, y1, z0), f = new Vec3(x1, y1, z0);
        Vec3 g = new Vec3(x1, y1, z1), h = new Vec3(x0, y1, z1);
        face(faces, a, b, c, d, color);
        face(faces, f, e, h, g, color);
        face(faces, a, e, f, b, color);
        face(faces, b, f, g, c, color);
        face(faces, c, g, h, d, color);
        face(faces, d, h, e, a, color);
    }

    private static void face(List<Face> faces, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
        faces.add(new Face(a, b, c, d, b.subtract(a).cross(c.subtract(a)).normalize(), color));
    }

    private static void drawMesh(VertexConsumer out, PoseStack.Pose pose, List<Face> mesh,
                                 int light, int tint, double amount) {
        for (Face face : mesh) {
            int color = amount == 0 ? face.color : mix(face.color, tint, amount);
            panel(out, pose, face.a, face.b, face.c, face.d, face.normal, color, light);
        }
    }

    private static void panel(VertexConsumer out, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                              Vec3 normal, int color, int light) {
        vertex(out, pose, a, normal, color, light);
        vertex(out, pose, b, normal, color, light);
        vertex(out, pose, c, normal, color, light);
        vertex(out, pose, d, normal, color, light);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, Vec3 p, Vec3 n, int color, int light) {
        out.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
                .setColor(color >> 16 & 255, color >> 8 & 255, color & 255, 255)
                .setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
    }

    private static double smooth(double x) {
        double clamped = Mth.clamp(x, 0, 1);
        return clamped * clamped * (3 - 2 * clamped);
    }

    private static int mix(int a, int b, double amount) {
        int r = (int) Mth.lerp(amount, a >> 16 & 255, b >> 16 & 255);
        int g = (int) Mth.lerp(amount, a >> 8 & 255, b >> 8 & 255);
        int blue = (int) Mth.lerp(amount, a & 255, b & 255);
        return r << 16 | g << 8 | blue;
    }
}
