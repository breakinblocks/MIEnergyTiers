package com.breakinblocks.mienergytiers.overload;

import aztech.modern_industrialization.api.energy.CableTier;
import com.breakinblocks.mienergytiers.MIEnergyTiers;
import com.breakinblocks.mienergytiers.config.HardEnergyConfig;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jspecify.annotations.Nullable;

/** Queues destructive work so it is never performed while MI iterates a network. */
public final class OverloadManager {
    private static final Queue<Overload> PENDING = new ConcurrentLinkedQueue<>();
    private static final Set<DamageTarget> PENDING_TARGETS = ConcurrentHashMap.newKeySet();
    private static final Map<LogKey, Long> LAST_LOGGED = new ConcurrentHashMap<>();
    private static final long LOG_INTERVAL_TICKS = 6000L;

    public enum Outcome {
        REJECTED,
        DESTRUCTION_QUEUED
    }

    public static Outcome reject(
            ServerLevel level, @Nullable BlockPos cable, BlockPos endpoint, CableTier offered, CableTier accepted) {
        BlockPos logged = cable != null ? cable : endpoint;
        log(level, logged, offered, accepted);
        if (HardEnergyConfig.OVERLOAD_POLICY.get() == HardEnergyConfig.OverloadPolicy.REJECT) {
            return Outcome.REJECTED;
        }
        DamageTarget target =
                new DamageTarget(level.dimension(), cable == null ? null : cable.immutable(), endpoint.immutable());
        if (PENDING_TARGETS.add(target)) {
            PENDING.add(new Overload(target, offered, accepted));
        }
        return Outcome.DESTRUCTION_QUEUED;
    }

    public static void afterServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) return;
        MinecraftServer server = event.getServer();
        Set<Damaged> damaged = new HashSet<>();
        Overload overload;
        while ((overload = PENDING.poll()) != null) {
            PENDING_TARGETS.remove(overload.target);
            // A server owner may switch back to safe rejection before this deferred work runs.
            if (HardEnergyConfig.OVERLOAD_POLICY.get() != HardEnergyConfig.OverloadPolicy.DESTRUCTIVE) continue;
            ServerLevel level = server.getLevel(overload.target.dimension);
            if (level == null) continue;
            HardEnergyConfig.OverloadEffect effect = HardEnergyConfig.OVERLOAD_EFFECT.get();
            for (BlockPos position : targets(overload.target)) {
                if (!level.isLoaded(position) || level.getBlockState(position).isAir()) continue;
                if (!damaged.add(new Damaged(overload.target.dimension, position))) continue;
                apply(level, position, effect, overload.offered);
            }
        }
    }

    static List<BlockPos> targets(DamageTarget target) {
        if (target.cable == null) return List.of(target.endpoint);
        return switch (HardEnergyConfig.OVERLOAD_TARGET.get()) {
            case CABLE -> List.of(target.cable);
            case MACHINE -> List.of(target.endpoint);
            case CABLE_AND_MACHINE -> List.of(target.cable, target.endpoint);
        };
    }

    public static float explosionPower(CableTier offered) {
        int index = CableTier.allTiers().indexOf(offered);
        return Math.min(16, Math.max(0, index) + 2);
    }

    private static void apply(
            ServerLevel level, BlockPos position, HardEnergyConfig.OverloadEffect effect, CableTier offered) {
        double x = position.getX() + 0.5;
        double y = position.getY() + 0.5;
        double z = position.getZ() + 0.5;
        level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 12, 0.25, 0.25, 0.25, 0.02);
        switch (effect) {
            case BREAK -> {
                level.playSound(null, position, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.6f, 1.4f);
                level.destroyBlock(position, true);
            }
            case BURN -> {
                level.sendParticles(ParticleTypes.FLAME, x, y, z, 16, 0.3, 0.3, 0.3, 0.02);
                level.playSound(null, position, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0f, 1.0f);
                level.removeBlock(position, false);
                BlockState fire = BaseFireBlock.getState(level, position);
                if (level.getBlockState(position).isAir() && fire.canSurvive(level, position)) {
                    level.setBlock(position, fire, Block.UPDATE_ALL_IMMEDIATE);
                }
            }
            case EXPLODE -> {
                level.removeBlock(position, false);
                level.explode(
                        null,
                        x,
                        y,
                        z,
                        explosionPower(offered),
                        HardEnergyConfig.OVERLOAD_EXPLOSION_DAMAGES_TERRAIN.get()
                                ? Level.ExplosionInteraction.BLOCK
                                : Level.ExplosionInteraction.NONE);
            }
        }
    }

    private static void log(ServerLevel level, BlockPos position, CableTier offered, CableTier accepted) {
        if (HardEnergyConfig.DIAGNOSTIC_LEVEL.get() == HardEnergyConfig.DiagnosticLevel.OFF) return;
        long now = level.getGameTime();
        LogKey key = new LogKey(level.dimension(), position.immutable(), offered, accepted);
        Long last = LAST_LOGGED.get(key);
        if (last != null && now - last < LOG_INTERVAL_TICKS && now >= last) return;
        if (LAST_LOGGED.size() > 1024) {
            LAST_LOGGED.values().removeIf(time -> now - time >= LOG_INTERVAL_TICKS || now < time);
        }
        LAST_LOGGED.put(key, now);
        String message = "Rejected MI overvoltage in {} at {}: offered {}, accepted {}";
        switch (HardEnergyConfig.DIAGNOSTIC_LEVEL.get()) {
            case OFF -> {}
            case DEBUG ->
                MIEnergyTiers.LOGGER.debug(message, level.dimension().location(), position, offered, accepted);
            case INFO -> MIEnergyTiers.LOGGER.info(message, level.dimension().location(), position, offered, accepted);
            case WARN -> MIEnergyTiers.LOGGER.warn(message, level.dimension().location(), position, offered, accepted);
        }
    }

    record DamageTarget(
            ResourceKey<Level> dimension, @Nullable BlockPos cable, BlockPos endpoint) {}

    private record Damaged(ResourceKey<Level> dimension, BlockPos position) {}

    private record LogKey(ResourceKey<Level> dimension, BlockPos position, CableTier offered, CableTier accepted) {}

    private record Overload(DamageTarget target, CableTier offered, CableTier accepted) {}

    private OverloadManager() {}
}
