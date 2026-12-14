package com.radient.tensuraacadamia.ability.extra.cloning;

import com.radient.tensuraacadamia.config.skills.QuirkSkillsConfig;
import com.radient.tensuraacadamia.race.NomuRace;
import io.github.manasmods.manascore.config.ConfigRegistry;
import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.tensura.race.TensuraRace;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;
import java.util.UUID;

public class DnaSequencerBlockEntity extends BlockEntity implements MenuProvider {

    private static final QuirkSkillsConfig.QuirkCloning CONFIG = ConfigRegistry.getConfig(QuirkSkillsConfig.class).QuirkCloning;

    public static final int READY = 0;
    public static final int NO_CLONE = 1;
    public static final int NO_VAT = 2;
    public static final int NO_SUBJECT = 3;
    public static final int HAS_QUIRK = 4;
    public static final int RUNNING = 5;

    private static final int MAX_DEPTH = 8;
    private static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.35F, 0.95F, 0.4F), 1.2F);

    private final SimpleContainer items = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            DnaSequencerBlockEntity.this.setChanged();
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    };
    private boolean powered;
    private @Nullable UUID subject;
    private int progress;
    private int duration;

    public DnaSequencerBlockEntity(BlockPos pos, BlockState state) {
        super(CloningRegistry.DNA_SEQUENCER_ENTITY.get(), pos, state);
    }

    public SimpleContainer getItems() {
        return this.items;
    }

    public boolean isRunning() {
        return this.subject != null;
    }

    // Incubation thingy
    //
    //      cap                   tank                floor
    //    x Q Q x               x G G x              x Q Q x
    //    Q G G Q               G F F G              Q P P Q
    //    Q G G Q               G F F G              Q P P Q
    //    x Q Q x               x G G x              x Q Q x
    //
    // Q = quartz block, G = glass, F = incubation fluid, P = prismarine

    // findVat(level, sequencerPos) -> Vat[x=10, z=4, floor=63, top=66]

    public record Vat(int x, int z, int floor, int top) {
        public AABB tank() {
            return new AABB(this.x, this.floor + 1, this.z, this.x + 2, this.top + 1, this.z + 2);
        }

        public Vec3 center() {
            return new Vec3(this.x + 1.0D, this.floor + 1.0D, this.z + 1.0D);
        }
    }

    public static @Nullable Vat findVat(Level level, BlockPos sequencer) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos core = sequencer.relative(side);
            if (!isFluid(level, core)) {
                continue;
            }
            for (Direction across : new Direction[]{side.getClockWise(), side.getCounterClockWise()}) {
                BlockPos far = core.relative(side).relative(across);
                Vat vat = check(level, Math.min(core.getX(), far.getX()), Math.min(core.getZ(), far.getZ()), core.getY());
                if (vat != null) {
                    return vat;
                }
            }
        }
        return null;
    }

    private static @Nullable Vat check(Level level, int x, int z, int y) {
        if (!fluidLayer(level, x, z, y)) {
            return null;
        }
        int floor = y - 1;
        while (floor > level.getMinBuildHeight() && fluidLayer(level, x, z, floor)) {
            floor--;
        }
        int top = y + 1;
        while (top < level.getMaxBuildHeight() && fluidLayer(level, x, z, top)) {
            top++;
        }
        top--;
        if (top - floor < 2 || top - floor > MAX_DEPTH) {
            return null;
        }

        for (BlockPos pos : core(x, z, floor)) {
            if (!isPrismarine(level.getBlockState(pos))) {
                return null;
            }
        }
        for (BlockPos pos : ring(x, z, floor)) {
            if (!isQuartz(level.getBlockState(pos))) {
                return null;
            }
        }
        for (int layer = floor + 1; layer <= top; layer++) {
            for (BlockPos pos : ring(x, z, layer)) {
                BlockState state = level.getBlockState(pos);
                if (!state.is(Tags.Blocks.GLASS_BLOCKS) && !state.is(CloningRegistry.DNA_SEQUENCER.get())) {
                    return null;
                }
            }
        }
        for (BlockPos pos : core(x, z, top + 1)) {
            if (!level.getBlockState(pos).is(Tags.Blocks.GLASS_BLOCKS)) {
                return null;
            }
        }
        for (BlockPos pos : ring(x, z, top + 1)) {
            if (!isQuartz(level.getBlockState(pos))) {
                return null;
            }
        }
        return new Vat(x, z, floor, top);
    }

    private static List<BlockPos> core(int x, int z, int y) {
        return List.of(new BlockPos(x, y, z), new BlockPos(x + 1, y, z), new BlockPos(x, y, z + 1), new BlockPos(x + 1, y, z + 1));
    }

    private static List<BlockPos> ring(int x, int z, int y) {
        return List.of(new BlockPos(x - 1, y, z), new BlockPos(x - 1, y, z + 1), new BlockPos(x + 2, y, z), new BlockPos(x + 2, y, z + 1),
                new BlockPos(x, y, z - 1), new BlockPos(x + 1, y, z - 1), new BlockPos(x, y, z + 2), new BlockPos(x + 1, y, z + 2));
    }

    private static boolean fluidLayer(Level level, int x, int z, int y) {
        for (BlockPos pos : core(x, z, y)) {
            if (!isFluid(level, pos)) {
                return false;
            }
        }
        return true;
    }

    public static boolean isFluid(Level level, BlockPos pos) {
        return level.getFluidState(pos).isSourceOfType(CloningRegistry.INCUBATION_FLUID.get());
    }

    private static boolean isQuartz(BlockState state) {
        return state.is(Blocks.QUARTZ_BLOCK) || state.is(Blocks.SMOOTH_QUARTZ) || state.is(Blocks.QUARTZ_BRICKS) || state.is(Blocks.QUARTZ_PILLAR) || state.is(Blocks.CHISELED_QUARTZ_BLOCK);
    }

    private static boolean isPrismarine(BlockState state) {
        return state.is(Blocks.PRISMARINE) || state.is(Blocks.PRISMARINE_BRICKS) || state.is(Blocks.DARK_PRISMARINE);
    }

    private static boolean submerged(Level level, Player player) {
        BlockPos feet = BlockPos.containing(player.getX(), player.getY() + 0.1D, player.getZ());
        return isFluid(level, feet) && isFluid(level, feet.above());
    }

    public static @Nullable Player findSubject(Level level, Vat vat) {
        for (Player player : level.getEntitiesOfClass(Player.class, vat.tank(), player -> player.isAlive() && !player.isSpectator())) {
            if (submerged(level, player)) {
                return player;
            }
        }
        return null;
    }

    public record Status(int code, @Nullable Player subject, double success, double nomu) {
    }

    public Status status() {
        Level level = this.level;
        ResourceLocation quirk = ClonedQuirkItem.getQuirk(this.items.getItem(0));
        Vat vat = level == null ? null : findVat(level, this.worldPosition);
        Player player = null;
        if (level != null && vat != null) {
            player = this.subject != null ? level.getPlayerByUUID(this.subject) : findSubject(level, vat);
        }

        int code;
        if (this.subject != null) {
            code = RUNNING;
        } else if (quirk == null) {
            code = NO_CLONE;
        } else if (vat == null) {
            code = NO_VAT;
        } else if (player == null) {
            code = NO_SUBJECT;
        } else if (SkillAPI.getSkillsFrom(player).getSkill(quirk).isPresent()) {
            code = HAS_QUIRK;
        } else {
            code = READY;
        }
        return new Status(code, player, player == null ? 0.0D : QuirkCloningSkill.implantChance(player), player == null ? 0.0D : QuirkCloningSkill.nomuChance(player));
    }

    public CloningPayloads.SequencerPayload payload(int containerId) {
        Status status = status();
        Player player = status.subject();
        List<ResourceLocation> quirks = player == null ? List.of() : QuirkCloningSkill.quirksOf(player).stream().map(ManasSkillInstance::getSkillId).toList();
        return new CloningPayloads.SequencerPayload(containerId, status.code(), player == null ? -1 : player.getId(), player == null ? "" : player.getName().getString(), quirks,
                (int) Math.round(status.success() * 100.0D), (int) Math.round(status.nomu() * 100.0D), this.progress, this.subject == null ? implantTicks() : Math.max(1, this.duration));
    }


    public static int implantTicks() {
        int ticks = CONFIG.implantSeconds < 0 ? TensuraRace.BASE_CONFIG.DemonLord.harvestFestivalTick : CONFIG.implantSeconds * 20;
        return Math.max(20, ticks);
    }

    public void setPowered(boolean on) {
        if (on && !this.powered) {
            start();
        }
        if (on != this.powered) {
            this.powered = on;
            setChanged();
        }
    }

    private void start() {
        if (!(this.level instanceof ServerLevel level) || this.subject != null) {
            return;
        }
        Status status = status();
        Player player = status.subject();
        if (status.code() != READY || player == null) {
            sound(level, SoundEvents.DISPENSER_FAIL, 1.0F, 1.2F);
            return;
        }

        this.subject = player.getUUID();
        this.progress = 0;
        this.duration = implantTicks();
        setChanged();
        sound(level, SoundEvents.BEACON_ACTIVATE, 1.2F, 1.4F);
        sound(level, SoundEvents.CONDUIT_ACTIVATE, 1.0F, 1.0F);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DnaSequencerBlockEntity sequencer) {
        if (sequencer.subject != null && level instanceof ServerLevel server) {
            sequencer.tick(server);
        }
    }

    private void tick(ServerLevel level) {
        Player player = this.subject == null ? null : level.getPlayerByUUID(this.subject);
        Vat vat = findVat(level, this.worldPosition);
        if (player == null || !player.isAlive() || vat == null || ClonedQuirkItem.getQuirk(this.items.getItem(0)) == null
                || !vat.tank().inflate(0.5D).contains(player.position()) || !submerged(level, player)) {
            interrupt();
            return;
        }

        ImplantSleep.sleep(player, vat.center());

        if (this.progress % 4 == 0) {
            AABB tank = vat.tank();
            level.sendParticles(GREEN, tank.getCenter().x, tank.minY + 0.2D, tank.getCenter().z, 3, 0.5D, 0.1D, 0.5D, 0.0D);
            level.sendParticles(GREEN, player.getX(), player.getY(0.6D), player.getZ(), 2, 0.3D, 0.5D, 0.3D, 0.0D);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D, this.worldPosition.getZ() + 0.5D, 1, 0.4D, 0.4D, 0.4D, 0.05D);
        }
        if (this.progress % 80 == 0) {
            sound(level, SoundEvents.CONDUIT_AMBIENT, 1.0F, 0.8F);
        }

        this.progress++;
        setChanged();
        if (this.progress >= this.duration) {
            finish(level, player);
        }
    }

    // 2 quirks -> 0.9 - 2 * 0.15 = 60% success, 40% Nomu

    private void finish(ServerLevel level, Player player) {
        ResourceLocation quirk = ClonedQuirkItem.getQuirk(this.items.getItem(0));
        ManasSkill skill = quirk == null ? null : SkillAPI.getSkillRegistry().get(quirk);
        boolean took = level.random.nextDouble() < QuirkCloningSkill.implantChance(player);
        boolean nomu = !took && !NomuRace.isNomu(player) && level.random.nextDouble() < Mth.clamp(CONFIG.nomuChance, 0.0D, 1.0D);

        release(player);
        this.subject = null;
        this.progress = 0;
        this.items.removeItem(0, 1);
        setChanged();

        if (skill != null && (took || nomu)) {
            QuirkCloningSkill.implant(player, skill);
        }
        if (nomu) {
            NomuRace.turn(player);
        }

        Vec3 at = player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D);
        if (took) {
            player.displayClientMessage(Component.translatable("tracadamia.dna_sequencer.implanted", skill == null ? QuirkDnaItem.quirkName(quirk) : skill.getName()).withStyle(ChatFormatting.GREEN), false);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y, at.z, 20, 0.5D, 0.7D, 0.5D, 0.0D);
            sound(level, SoundEvents.PLAYER_LEVELUP, 1.0F, 0.8F);
        } else if (nomu) {
            level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 16, 0.5D, 0.7D, 0.5D, 0.02D);
            sound(level, SoundEvents.ZOMBIE_VILLAGER_CONVERTED, 1.2F, 0.6F);
        } else {
            player.displayClientMessage(Component.translatable("tracadamia.dna_sequencer.failed").withStyle(ChatFormatting.RED), false);
            sound(level, SoundEvents.BEACON_DEACTIVATE, 1.2F, 0.8F);
        }
    }

    public void interrupt() {
        if (this.subject == null) {
            return;
        }
        Player player = this.level == null ? null : this.level.getPlayerByUUID(this.subject);
        this.subject = null;
        this.progress = 0;
        setChanged();
        release(player);
        if (player != null) {
            player.displayClientMessage(Component.translatable("tracadamia.dna_sequencer.interrupted").withStyle(ChatFormatting.RED), false);
        }
        if (this.level instanceof ServerLevel level) {
            sound(level, SoundEvents.BEACON_DEACTIVATE, 1.2F, 1.0F);
        }
    }

    private static void release(@Nullable Player player) {
        ImplantSleep.wake(player);
    }

    private void sound(ServerLevel level, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, this.worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.tracadamia.dna_sequencer");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new DnaSequencerMenu(id, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items.getItems(), registries);
        tag.putBoolean("Powered", this.powered);
        if (this.subject != null) {
            tag.putUUID("Subject", this.subject);
            tag.putInt("Progress", this.progress);
            tag.putInt("Duration", this.duration);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items.getItems().clear();
        ContainerHelper.loadAllItems(tag, this.items.getItems(), registries);
        this.powered = tag.getBoolean("Powered");
        this.subject = tag.hasUUID("Subject") ? tag.getUUID("Subject") : null;
        this.progress = tag.getInt("Progress");
        this.duration = tag.getInt("Duration");
    }

}
