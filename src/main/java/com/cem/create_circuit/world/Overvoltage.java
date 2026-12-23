package com.cem.create_circuit.world;

import com.cem.create_circuit.Config;
import com.cem.create_circuit.logic.Grid;
import com.cem.create_circuit.logic.PowerMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** What too much voltage does to a block: sparks and smoke as a warning, then fire or an explosion. */
public final class Overvoltage {

    /** What the server allows. */
    public enum Damage { NONE, FIRE, EXPLOSION }

    private static final float BLAST = 2.5f;

    private Overvoltage() {
    }

    /** One tick on the wires; how many times the allowed voltage has destroyed the block, or 0. */
    static double strain(ServerLevel level, Electric device, Grid grid, int[] node) {
        double before = device.ports().strain(), now = 0, rated = device.ports().rated(), times = 0;
        for (int i = 0; i + 1 < node.length && Config.OVERVOLTAGE.get() != Damage.NONE; i += 2) {
            double volts = Math.abs(grid.seen(node[i], node[i + 1])), limit = device.maxVolts(i);
            now = Math.max(now, PowerMath.strain(before, volts, limit));
            if (volts / limit > Math.max(1, times)) {
                times = volts / limit;
                rated = limit;
            }
        }
        if (now != before) {
            device.ports().setStrain(now, rated);
            if (now > before) {
                warn(level, ((BlockEntity) device).getBlockPos(), now);
            }
        }
        return now >= 1 ? times : 0;
    }

    private static void warn(ServerLevel level, BlockPos pos, double strain) {
        Vec3 p = pos.getCenter();
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1 + (int) (strain * 4), 0.35, 0.35, 0.35, 0.1);
        if (strain > 0.4) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, p.x, p.y + 0.4, p.z, 1, 0.2, 0.1, 0.2, 0.01);
        }
        if (level.getGameTime() % 10 == 0) {
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 1.2f + (float) strain * 0.8f);
        }
    }

    /** Takes the block away. Nothing is left of it. */
    static void destroy(ServerLevel level, BlockEntity be, double times) {
        if (be.isRemoved()) {
            return; // the explosion of a neighbour was faster
        }
        BlockPos pos = be.getBlockPos();
        Vec3 p = pos.getCenter();
        boolean blast = Config.OVERVOLTAGE.get() == Damage.EXPLOSION && times >= PowerMath.EXPLODES_AT;
        level.removeBlock(pos, false);
        if (blast) {
            level.explode(null, p.x, p.y, p.z, BLAST, level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK), Level.ExplosionInteraction.BLOCK);
            return;
        }
        level.playSound(null, pos, SoundEvents.GENERIC_BURN, SoundSource.BLOCKS, 1, 0.8f);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, p.x, p.y, p.z, 20, 0.3, 0.3, 0.3, 0.02);
        if (level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK) && BaseFireBlock.canBePlacedAt(level, pos, Direction.UP)) {
            level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
        }
    }
}
