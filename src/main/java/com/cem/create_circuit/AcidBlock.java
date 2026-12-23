package com.cem.create_circuit;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

import java.util.ArrayList;
import java.util.List;

/**
 * Acid poured into the world burns whoever stands in it and wears down the blocks it touches.
 * Dropped items are left alone.
 */
public class AcidBlock extends LiquidBlock {

    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "acid"));

    /** What acid turns a block into; data packs can add their own in {@code data_maps/block/corrosion.json}. */
    public static final DataMapType<Block, Block> CORROSION = DataMapType.builder(
            ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "corrosion"),
            Registries.BLOCK, BuiltInRegistries.BLOCK.byNameCodec()).build();

    /** Acid flows sideways and down, so the block above stays dry. */
    private static final Direction[] TOUCHED = {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    private final float damage;
    private final int interval;
    private final int corrosionTime;

    /**
     * @param interval      ticks between two burns
     * @param corrosionTime average ticks until the next touching block is worn down
     */
    public AcidBlock(FlowingFluid fluid, Properties properties, float damage, int interval, int corrosionTime) {
        super(fluid, properties);
        this.damage = damage;
        this.interval = interval;
        this.corrosionTime = corrosionTime;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        corrodeLater(level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        corrodeLater(level, pos);
        return super.updateShape(state, side, neighbor, level, pos, neighborPos);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        List<BlockPos> targets = corrodible(level, pos);
        if (targets.isEmpty()) {
            return;
        }
        BlockPos target = targets.get(random.nextInt(targets.size()));
        BlockState old = level.getBlockState(target);
        level.setBlockAndUpdate(target, old.getBlockHolder().getData(CORROSION).withPropertiesOf(old));
        level.playSound(null, target, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.15f, 1.6f + random.nextFloat() * 0.4f);
        level.sendParticles(ParticleTypes.WHITE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
                4, 0.25, 0.1, 0.25, 0.01);
        corrodeLater(level, pos);
    }

    /** Sleeps when nothing around can be worn down; a changed neighbour wakes it again. */
    private void corrodeLater(LevelAccessor level, BlockPos pos) {
        if (!level.isClientSide() && !level.getBlockTicks().hasScheduledTick(pos, this) && !corrodible(level, pos).isEmpty()) {
            level.scheduleTick(pos, this, corrosionTime / 2 + level.getRandom().nextInt(corrosionTime));
        }
    }

    private static List<BlockPos> corrodible(LevelAccessor level, BlockPos pos) {
        List<BlockPos> found = new ArrayList<>(TOUCHED.length);
        for (Direction d : TOUCHED) {
            BlockPos at = pos.relative(d);
            if (level.hasChunkAt(at) && level.getBlockState(at).getBlockHolder().getData(CORROSION) != null) {
                found.add(at);
            }
        }
        return found;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity && entity.tickCount % interval == 0
                && entity.getY() < pos.getY() + state.getFluidState().getHeight(level, pos)) {
            entity.hurt(level.damageSources().source(DAMAGE), damage);
        }
    }
}
