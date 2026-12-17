package com.radient.tensuraacadamia.quirks.amplivolt;

import com.radient.tensuraacadamia.TensuraAcadamia;
import com.radient.tensuraacadamia.quirks.shared.BeamGeometry;
import com.radient.tensuraacadamia.quirks.shared.vfx.LightningDrawer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.HashMap;
import java.util.Map;

import static com.radient.tensuraacadamia.quirks.amplivolt.AmplivoltVisualPayload.*;

@EventBusSubscriber(modid = TensuraAcadamia.MODID, value = Dist.CLIENT)
public final class AmplivoltClient {
    private static final int NET_FORKS = 11;
    private static final Map<Integer, ArcCast[]> ACTIVE = new HashMap<>();
    private static ClientLevel currentLevel;

    private record ArcCast(AmplivoltVisualPayload payload, long start, Vec3[] netTips) {
        int duration() {
            return switch (payload.style()) {
                case STEP -> 7;
                case SHOCK -> 4;
                case FIELD -> 8;
                case CHARGE -> 13;
                default -> 14;
            };
        }
    }

    private AmplivoltClient() {}

    static void show(AmplivoltVisualPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || payload.style() < STEP || payload.style() > NET) return;
        syncLevel(level);
        ArcCast[] casts = ACTIVE.computeIfAbsent(payload.owner(), key -> new ArcCast[NET + 1]);
        if (payload.style() == NET) casts[CHARGE] = null;
        casts[payload.style()] = new ArcCast(payload, level.getGameTime(),
                payload.style() == NET ? netTips(level, payload) : null);
    }

    private static void syncLevel(ClientLevel level) {
        if (currentLevel != level) ACTIVE.clear();
        currentLevel = level;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        syncLevel(level);
        if (level == null) return;
        long now = level.getGameTime();
        ACTIVE.values().removeIf(casts -> {
            boolean empty = true;
            for (int i = 0; i < casts.length; i++) {
                if (casts[i] != null && now - casts[i].start >= casts[i].duration()) casts[i] = null;
                empty &= casts[i] == null;
            }
            return empty;
        });
    }

    public static void pose(PlayerModel<?> model, LivingEntity owner, float ageInTicks) {
        if (ageInTicks == 0 || owner.level() != currentLevel) return;
        ArcCast[] casts = ACTIVE.get(owner.getId());
        if (casts == null) return;
        ArcCast charge = casts[CHARGE];
        ArcCast net = casts[NET];
        if (charge == null && net == null) return;
        double age = owner.level().getGameTime() - (charge == null ? net.start : charge.start);
        float thrust = charge != null ? (float) Math.clamp(age / 10, 0, 1) : (float) Math.clamp(1 - age / 8, 0, 1);
        if (thrust == 0 && charge == null) return;
        model.rightArm.xRot = model.leftArm.xRot = -0.92F - 0.65F * thrust + model.head.xRot * 0.65F;
        model.rightArm.yRot = -0.42F + 0.21F * thrust;
        model.leftArm.yRot = 0.42F - 0.21F * thrust;
        model.rightArm.zRot = model.leftArm.zRot = 0;
        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) return;
        Minecraft client = Minecraft.getInstance();
        ClientLevel level = client.level;
        if (level == null || currentLevel != level) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        var buffers = client.renderBuffers().bufferSource();
        var type = RenderType.debugQuads();
        // Separate builders let the luminous fringe blend over surrounding terrain without writing depth.
        var glowBuffer = client.renderBuffers().crumblingBufferSource();
        var draw = new LightningDrawer(buffers.getBuffer(type), glowBuffer.getBuffer(LightningDrawer.GLOW),
                event.getPoseStack().last().pose(), camera, (level.getGameTime() % 4096) + partial, LightningDrawer.COBALT);
        for (ArcCast[] casts : ACTIVE.values()) {
            for (ArcCast cast : casts) {
                if (cast == null || cast.payload.from().distanceToSqr(camera) > 128 * 128) continue;
                double age = level.getGameTime() - cast.start + partial;
                if (age < 0 || age >= cast.duration()) continue;
                long seed = cast.start * 37 + cast.payload.owner() * 101L;
                Vec3 from = cast.payload.from(), to = cast.payload.to();
                var actor = level.getEntity(cast.payload.owner());
                Vec3 attached = actor == null ? from : actor.getPosition(partial);
                switch (cast.payload.style()) {
                    case STEP -> {
                        Vec3 heel = from.add(0, 0.09, 0);
                        Vec3 trail = heel.subtract(to.scale(0.78)).add(0, 0.22, 0);
                        double fade = 0.88 - age / 9;
                        Vec3[] path = draw.bolt(heel, trail, 0.028, 0.18, fade, seed);
                        if (path.length > 2) draw.bolt(path[1], heel.add(0.21, 0.45, -0.18), 0.018, 0.14, fade, seed + 47);
                        draw.flash(heel, 0.16, fade * 0.6);
                    }
                    case SHOCK -> shock(draw, from, to, age, seed);
                    case FIELD -> field(draw, level, attached, level.getGameTime() + partial, cast.payload.owner());
                    case CHARGE -> {
                        Vec3 aim = actor == null ? to : actor.getViewVector(partial);
                        double height = actor == null ? 1.8 : actor.getBbHeight();
                        charge(draw, attached, aim, height, age, seed);
                    }
                    case NET -> net(draw, cast, age, seed);
                }
            }
        }
        buffers.endBatch(type);
        glowBuffer.endBatch(LightningDrawer.GLOW);
    }

    private static void shock(LightningDrawer draw, Vec3 from, Vec3 to, double age, long seed) {
        double length = from.distanceTo(to);
        if (length < 0.01) return;
        from = from.lerp(to, Math.min(0.24 / length, 0.24));
        double fade = 1 - age * 0.10;
        Vec3[] path = draw.bolt(from, to, 0.040, 0.28, fade, seed);
        Vec3 right = BeamGeometry.perpendicular(to.subtract(from));
        if (path.length > 2) {
            draw.bolt(path[path.length / 4], from.lerp(to, 0.56).add(right.scale(0.38)).add(0, -0.32, 0),
                    0.020, 0.32, fade * 0.72, seed + 3);
            draw.bolt(path[path.length / 2], from.lerp(to, 0.81).subtract(right.scale(0.43)).add(0, 0.39, 0),
                    0.017, 0.26, fade * 0.67, seed + 8);
        }
        draw.flash(from, 0.20, fade * 0.68);
        draw.flash(to, 0.22, fade * 0.56);
        draw.sparks(to, 0.32, fade * 0.78, seed + 18, 4);
    }

    private static void field(LightningDrawer draw, ClientLevel level, Vec3 feet, double time, int owner) {
        double floor = VoltageTerrain.underCaster(level, feet);
        if (Double.isNaN(floor)) return;
        double radius = AmplivoltQuirk.FIELD_HALF_WIDTH;
        Vec3 center = new Vec3(feet.x, floor, feet.z);
        Vec3[] corners = {center.add(-radius, 0, -radius), center.add(radius, 0, -radius),
                center.add(radius, 0, radius), center.add(-radius, 0, radius)};
        long seed = (long) (time / 4) * 351 + owner * 91L;
        for (int side = 0; side < corners.length; side++) {
            Vec3 from = corners[side], to = corners[(side + 1) % corners.length];
            floorArc(draw, level, from, to, floor, 0.018, 0.62, seed + side);
            double travel = (time * 0.075 + side * 0.21) % 1;
            Vec3 point = from.lerp(to, travel);
            Vec3 fork = point.lerp(center, 0.32);
            floorArc(draw, level, point, fork, floor, 0.028, 0.88, seed + side + 10);
            Vec3 branch = fork.lerp(center, 0.3).add((side % 2 == 0 ? 1 : -1) * 0.85, 0, 0.62);
            floorArc(draw, level, fork, branch, floor, 0.020, 0.65, seed + side + 19);
        }
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < 7; i++) {
            Vec3 base = center.add((random.nextDouble() - 0.5) * 13, 0, (random.nextDouble() - 0.5) * 13);
            double surface = VoltageTerrain.surface(level, base.x, base.z, floor);
            if (Double.isNaN(surface)) continue;
            base = new Vec3(base.x, surface + 0.06, base.z);
            Vec3 tip = base.add((random.nextDouble() - 0.5) * 0.25, 0.11 + random.nextDouble() * 0.23,
                    (random.nextDouble() - 0.5) * 0.25);
            draw.bolt(base, tip, 0.016, 0.055, 0.7, seed + i * 13);
        }
    }

    private static void floorArc(LightningDrawer draw, ClientLevel level, Vec3 from, Vec3 to, double floor,
                                 double width, double alpha, long seed) {
        int steps = Math.max(1, (int) Math.ceil(from.distanceTo(to) / 0.8));
        Vec3 previous = null;
        for (int i = 0; i <= steps; i++) {
            Vec3 sample = from.lerp(to, (double) i / steps);
            double surface = VoltageTerrain.surface(level, sample.x, sample.z, floor);
            if (Double.isNaN(surface)) {
                previous = null;
                continue;
            }
            Vec3 point = new Vec3(sample.x, surface + 0.09, sample.z);
            if (previous != null && Math.abs(previous.y - point.y) <= 1.01) {
                if (point.y != previous.y) {
                    Vec3 step = previous.lerp(point, 0.5);
                    Vec3 lower = new Vec3(step.x, Math.min(point.y, previous.y), step.z);
                    Vec3 upper = new Vec3(step.x, Math.max(point.y, previous.y), step.z);
                    boolean rising = point.y > previous.y;
                    draw.bolt(previous, rising ? lower : upper, width, 0.05, alpha, seed + i * 23L);
                    draw.bolt(lower, upper, width, 0.035, alpha, seed + i * 23L + 8);
                    draw.bolt(rising ? upper : lower, point, width, 0.05, alpha, seed + i * 23L + 15);
                } else {
                    draw.bolt(previous, point, width, 0.06, alpha, seed + i * 23L);
                }
            }
            previous = point;
        }
    }

    private static void charge(LightningDrawer draw, Vec3 feet, Vec3 aim, double height, double age, long seed) {
        Vec3 right = BeamGeometry.perpendicular(aim);
        double progress = Math.clamp(age / 10, 0, 1);
        Vec3 middle = feet.add(0, height * 0.66, 0).add(aim.scale(height * (0.22 + 0.18 * progress)));
        Vec3 left = middle.add(right.scale(height * (0.30 - progress * 0.07)));
        Vec3 rightHand = middle.subtract(right.scale(height * (0.30 - progress * 0.07)));
        draw.bolt(left, rightHand, 0.051 + progress * 0.055, 0.33, 0.96, seed);
        Vec3 upper = feet.add(0, height * (0.86 + progress * 0.37), 0);
        draw.bolt(left, upper.add(right.scale(0.23)), 0.036 + progress * 0.017, 0.34, 0.8, seed + 29);
        draw.bolt(rightHand, upper.subtract(right.scale(0.21)).add(0, -0.28, 0), 0.038, 0.31, 0.84, seed + 33);
        draw.flash(middle, 0.28 + progress * 0.38, 0.74 + progress * 0.2);
        draw.sparks(middle, 0.25 + progress * 0.5, 0.87, seed + 11, 6);
    }

    private static Vec3[] netTips(ClientLevel level, AmplivoltVisualPayload payload) {
        Vec3 forward = payload.to(), right = BeamGeometry.perpendicular(forward);
        Vec3 up = right.cross(forward);
        Vec3[] tips = new Vec3[NET_FORKS];
        var actor = level.getEntity(payload.owner());
        RandomSource random = RandomSource.create(payload.owner() * 719L);
        for (int i = 0; i < tips.length; i++) {
            double angle = i == 1 ? 0 : i == 2 ? Math.PI : (i - 2) * 2.399963;
            double spread = i == 0 ? 0 : i <= 2 ? 1 : 0.6 + 0.4 * random.nextDouble();
            double reach = i <= 3 ? 1 : 0.69 + 0.31 * random.nextDouble();
            Vec3 tip = payload.from().add(forward.scale(AmplivoltQuirk.NET_LENGTH * reach))
                    .add(right.scale(Math.cos(angle) * AmplivoltQuirk.NET_HALF_WIDTH * spread * reach))
                    .add(up.scale(Math.sin(angle) * (AmplivoltQuirk.NET_VERTICAL_FLARE + 0.65) * spread));
            tips[i] = actor == null ? tip : level.clip(new ClipContext(payload.from(), tip, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, actor)).getLocation();
        }
        return tips;
    }

    private static void net(LightningDrawer draw, ArcCast cast, double age, long seed) {
        Vec3 origin = cast.payload.from().lerp(cast.netTips[0], 0.033);
        double extension = Math.min(1, (age + 1.4) / 3.3);
        double intensity = 1 - Math.pow(Math.max(0, age - 2) / 12, 1.25);
        double pulse = Math.max(0, 1 - age / 8);
        Vec3 centerTip = origin.lerp(cast.netTips[0], extension);
        Vec3[] trunk = draw.bolt(origin, centerTip, 0.135 + pulse * 0.15, 0.65, intensity, seed + 109);
        draw.flash(origin, 0.55 + pulse * 0.93, intensity * (0.52 + pulse * 0.45));
        for (int i = 1; i < cast.netTips.length; i++) {
            double fraction = Math.clamp(extension - (i % 3) * 0.095, 0, 1);
            Vec3 tip = origin.lerp(cast.netTips[i], fraction);
            int joint = Math.min(trunk.length - 1, (int) (trunk.length * (0.12 + (i % 4) * 0.07)));
            Vec3 root = trunk[joint];
            if (tip.subtract(root).dot(cast.payload.to()) <= 0) root = origin;
            double strength = intensity * (i % 3 == 0 ? 0.91 : 0.72);
            Vec3[] fork = draw.bolt(root, tip, 0.060 + pulse * 0.048, 0.71, strength, seed + i * 137);
            if (fork.length <= 2) continue;
            Vec3 neighbor = origin.lerp(cast.netTips[i == 1 ? 2 : i - 1], fraction);
            draw.bolt(fork[fork.length / 2], tip.lerp(neighbor, 0.29).lerp(root, 0.12),
                    0.030, 0.46, strength * 0.75, seed + i * 113);
            if (i % 3 == 0) draw.flash(root, 0.36 + pulse * 0.24, strength * 0.55);
        }
        draw.sparks(origin, 1.3 + pulse, intensity * 0.82, seed + 22, 9);
    }

}
