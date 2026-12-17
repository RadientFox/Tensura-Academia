package com.radient.tensuraacadamia.quirks.binging_ball;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.EventHooks;

import java.util.Comparator;
import java.util.List;

final class BingingBallMining {
    private static final int MAX_PER_BLOCK = 10;
    static final int CHEW_INTERVAL = 12;

    static final class Work {
        final BlockState state;
        final ItemStack pickaxe;
        final int slot;
        double progress;

        Work(BlockState state, ItemStack pickaxe, int slot) {
            this.state = state;
            this.pickaxe = pickaxe;
            this.slot = slot;
        }
    }

    private BingingBallMining() {}

    static boolean attach(ServerLevel level, BingingBall ball, LivingEntity owner, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!canMine(level, pos, state, owner)) return false;
        ItemStack pickaxe = switch (ball.masteryTier()) {
            case 0 -> new ItemStack(Items.WOODEN_PICKAXE);
            case 1 -> new ItemStack(Items.STONE_PICKAXE);
            case 2 -> new ItemStack(Items.IRON_PICKAXE);
            case 3 -> new ItemStack(Items.DIAMOND_PICKAXE);
            default -> new ItemStack(Items.NETHERITE_PICKAXE);
        };
        if (state.requiresCorrectToolForDrops() && !pickaxe.isCorrectToolForDrops(state)) return false;

        boolean[] occupied = new boolean[MAX_PER_BLOCK];
        for (BingingBall other : group(level, pos, state)) occupied[other.miningWork.slot] = true;
        for (int slot = 0; slot < MAX_PER_BLOCK; slot++) {
            if (occupied[slot]) continue;
            ball.miningWork = new Work(state, pickaxe, slot);
            ball.latchToBlock(level, hit, slot);
            return true;
        }
        return false;
    }

    static void chew(ServerLevel level, BingingBall ball, LivingEntity owner, long elapsed) {
        BlockPos pos = ball.chewingBlock();
        BlockState state = ball.miningWork.state;
        if (!level.hasChunkAt(pos) || level.getBlockState(pos) != state || !canMine(level, pos, state, owner)) {
            ball.discard();
            return;
        }

        if (BingingBall.isChewTick(elapsed, ball.chewInterval())) {
            var contact = ball.position();
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                    contact.x, contact.y, contact.z, 4, 0.14, 0.12, 0.14, 0.04);
            level.broadcastEntityEvent(ball, BingingBall.CHOMP);
        }

        var crew = group(level, pos, state);
        BingingBall leader = crew.stream().min(Comparator.comparingInt(BingingBall::getId)).orElse(ball);
        if (leader != ball) return;
        double hardness = state.getDestroySpeed(level, pos);
        double progress = 0;
        double work = 0;
        BingingBall strongest = ball;
        for (BingingBall miner : crew) {
            progress = Math.max(progress, miner.miningWork.progress);
            work += mineSpeed(miner, state);
            if (miner.masteryTier() > strongest.masteryTier()) strongest = miner;
        }
        double nextProgress = progress + work / (30 * Math.max(0.05, hardness));
        if (nextProgress < 1) {
            for (BingingBall miner : crew) miner.miningWork.progress = nextProgress;
            if (BingingBall.isChewTick(elapsed, ball.chewInterval())) {
                level.playSound(null, pos, state.getSoundType(level, pos, owner).getHitSound(),
                        SoundSource.BLOCKS, 0.45F, 1.3F);
            }
            return;
        }
        if (strongest.getOwner() instanceof LivingEntity miner)
            finish(level, pos, state, miner, strongest.miningWork.pickaxe);
        for (BingingBall member : crew) member.discard();
    }

    private static double mineSpeed(BingingBall miner, BlockState state) {
        double speed = miner.miningWork.pickaxe.getDestroySpeed(state);
        return speed + Math.max(0, miner.masteryTier() - 4) + (speed <= 1 ? miner.masteryTier() : 0);
    }

    private static List<BingingBall> group(ServerLevel level, BlockPos pos, BlockState state) {
        return level.getEntitiesOfClass(BingingBall.class, new AABB(pos).inflate(1.1),
                ball -> ball.miningWork != null && ball.miningWork.state == state && pos.equals(ball.chewingBlock())
                        && ball.phaseAge() <= ball.mode().latchTicks
                        && ball.getOwner() instanceof LivingEntity owner && owner.isAlive()
                        && owner.level() == level && !owner.isSpectator());
    }

    private static boolean canMine(ServerLevel level, BlockPos pos, BlockState state, LivingEntity owner) {
        if (!level.getWorldBorder().isWithinBounds(pos) || state.isAir() || state.getDestroySpeed(level, pos) < 0) return false;
        if (owner instanceof ServerPlayer player) {
            return level.mayInteract(player, pos) && player.getAbilities().mayBuild
                    && (!(state.getBlock() instanceof GameMasterBlock) || player.canUseGameMasterBlocks());
        }
        return !(state.getBlock() instanceof GameMasterBlock) && EventHooks.canEntityGrief(level, owner);
    }

    private static void finish(ServerLevel level, BlockPos pos, BlockState state, LivingEntity owner, ItemStack tool) {
        if (!canMine(level, pos, state, owner)) return;
        if (owner instanceof ServerPlayer player
                && CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, pos, state).isCanceled()) return;
        if (level.getBlockState(pos) != state) return;
        var blockEntity = level.getBlockEntity(pos);
        if (level.destroyBlock(pos, false, owner)) Block.dropResources(state, level, pos, blockEntity, owner, tool);
    }
}
