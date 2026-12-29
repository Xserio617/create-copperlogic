package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.PowerMath;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The rotor of a large generator. It makes nothing until {@link GeneratorHousingBlock housing} closes the
 * whole ring around it, corners too. The wires hang on the housing, not on the rotor.
 */
public final class RingGeneratorBlock extends HorizontalKineticBlock implements IBE<RingGeneratorBlock.Entity> {

    /**
     * @param radius      blocks from the middle to the ring
     * @param voltsPerRpm voltage without load
     */
    public record Size(int radius, double voltsPerRpm, GeneratorEntity.Winding winding) {
    }

    public static final Size INDUSTRIAL = new Size(1, 2, new GeneratorEntity.Winding(64, 40, 0.3, PowerMath.INDUSTRIAL_SU, 1000));
    public static final Size UTILITY = new Size(2, 8, new GeneratorEntity.Winding(256, 120, 0.2, PowerMath.UTILITY_SU, 4000));

    public final Size size;

    public RingGeneratorBlock(Properties properties, Size size) {
        super(properties);
        this.size = size;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state.setValue(HORIZONTAL_FACING, Aim.around(context, state.getValue(HORIZONTAL_FACING)));
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face.getAxis() == getRotationAxis(state);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(HORIZONTAL_FACING).getAxis();
    }

    /** Turning it would tear it out of its housing, and the big one out of its own parts; sneaking with a wrench still picks it up. */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        for (BlockPos p : ring(context.getClickedPos(), getRotationAxis(state), size.radius)) {
            if (size.radius > 1 || context.getLevel().getBlockEntity(p) instanceof GeneratorHousingBlock.Entity housing && housing.generator() != null) {
                return InteractionResult.PASS;
            }
        }
        return super.onWrenched(state, context);
    }

    /** A place in the plane of the ring, seen along the shaft. */
    static BlockPos beside(BlockPos middle, Direction.Axis axis, int right, int up) {
        return axis == Direction.Axis.Z ? middle.offset(right, up, 0) : middle.offset(0, up, right);
    }

    /** The places of the housing around a rotor. */
    public static List<BlockPos> ring(BlockPos middle, Direction.Axis axis, int radius) {
        List<BlockPos> out = new ArrayList<>();
        for (int up = radius; up >= -radius; up--) {
            for (int right = -radius; right <= radius; right++) {
                if (Math.max(Math.abs(up), Math.abs(right)) == radius) {
                    out.add(beside(middle, axis, right, up));
                }
            }
        }
        return out;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!level.isClientSide && !old.is(this) && size.radius > 1) {
            if (moved) { // its parts are still to come
                level.scheduleTick(pos, this, 3);
            } else {
                RotorPartBlock.placeAround(level, pos, getRotationAxis(state));
            }
        }
    }

    /** After a move, when parts that did not fit are gone. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.tick(state, level, pos, random);
        if (size.radius > 1) {
            RotorPartBlock.placeAround(level, pos, getRotationAxis(state));
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        boolean gone = !level.isClientSide && !state.is(now.getBlock());
        PowerGrids.removed(state, level, pos, now, moved);
        super.onRemove(state, level, pos, now, moved);
        if (gone) {
            for (BlockPos p : ring(pos, getRotationAxis(state), size.radius)) {
                if (level.isLoaded(p) && level.getBlockEntity(p) instanceof GeneratorHousingBlock.Entity housing && housing.generator() == null) {
                    housing.release();
                }
            }
            if (size.radius > 1 && moved) {
                RotorPartBlock.leaveAround(level, pos, getRotationAxis(state));
            } else if (size.radius > 1) {
                RotorPartBlock.removeAround(level, pos, getRotationAxis(state));
            }
        }
    }

    @Override
    public Class<Entity> getBlockEntityClass() {
        return Entity.class;
    }

    @Override
    public BlockEntityType<? extends Entity> getBlockEntityType() {
        return Reg.RING_GENERATOR_ENTITY.get();
    }

    public static final class Entity extends GeneratorEntity {
        private final Size size;
        private int missing;
        private boolean checked;
        /** The housing magnetises itself while the rotor turns, 0..1. */
        private double field;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.RING_GENERATOR_ENTITY.get(), pos, state, ((RingGeneratorBlock) state.getBlock()).size.winding);
            size = ((RingGeneratorBlock) state.getBlock()).size;
            missing = size.radius * 8;
        }

        public Size size() {
            return size;
        }

        /** Housing blocks that are not there yet. */
        public int missing() {
            return missing;
        }

        public boolean complete() {
            return missing == 0;
        }

        /** Whether a place belongs to the ring of this rotor. */
        boolean surrounds(BlockPos pos) {
            BlockPos d = pos.subtract(worldPosition);
            int right = shaftAxis() == Direction.Axis.Z ? d.getX() : d.getZ(), along = shaftAxis() == Direction.Axis.Z ? d.getZ() : d.getX();
            return along == 0 && Math.max(Math.abs(right), Math.abs(d.getY())) == size.radius;
        }

        /** Counts the housing and tells every block of it where it stands. */
        private void check() {
            int count = 0;
            int r = size.radius;
            Direction.Axis axis = shaftAxis();
            for (BlockPos p : ring(worldPosition, axis, r)) {
                if (!level.isLoaded(p)) {
                    return; // stays as it was until the chunk is back
                }
            }
            for (int up = -r; up <= r; up++) {
                for (int right = -r; right <= r; right++) {
                    if (Math.max(Math.abs(up), Math.abs(right)) == r && !(level.getBlockEntity(beside(worldPosition, axis, right, up))
                            instanceof GeneratorHousingBlock.Entity housing && housing.join(this, axis, right, up, r))) {
                        count++;
                    }
                }
            }
            if (count != missing || !checked) {
                checked = true;
                missing = count;
                setChanged();
                PowerGrids.changed(level);
            }
        }

        @Override
        public Vec3 terminal(BlockState state, int index) {
            return new Vec3(0.5, 0.5, 0.5);
        }

        @Override
        public boolean takesWires() {
            return false;
        }

        @Override
        protected double openVolts() {
            return Math.abs(getSpeed()) * size.voltsPerRpm * field;
        }

        @Override
        protected void update() {
            if (level.getGameTime() % 10 == 0 || !checked) {
                check();
            }
            field = Math.clamp(field + (complete() && getSpeed() != 0 ? 0.02 : -0.1), 0, 1);
        }

        @Override
        protected int extraState() {
            return missing;
        }

        @Override
        protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
            super.write(tag, registries, clientPacket);
            tag.putDouble("Field", field);
            tag.putInt("Missing", missing);
        }

        @Override
        protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
            super.read(tag, registries, clientPacket);
            field = Math.clamp(tag.getDouble("Field"), 0, 1);
            missing = tag.contains("Missing") ? tag.getInt("Missing") : missing;
        }

        @Override
        protected void state(List<Component> tooltip) {
            ElectricBlock.line(tooltip, (complete() ? Component.translatable("goggles.create_circuit.housing.complete")
                    : Component.translatable("goggles.create_circuit.housing.missing", missing, size.radius * 8))
                    .withStyle(complete() ? ChatFormatting.GOLD : ChatFormatting.RED));
        }

        @Override
        protected AABB createRenderBoundingBox() {
            return new AABB(worldPosition).inflate(size.radius - 1);
        }
    }
}
