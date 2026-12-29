package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Grid;
import com.cem.create_circuit.logic.PowerMath;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * A copper coil around an iron core (id {@code copper_coil}). Its pole against the side of a generator or
 * motor makes that machine stronger. Without wires it runs on the machine it touches; with wires the
 * player decides how strong it is. Anywhere else it pulls dropped items towards its pole.
 */
public final class ElectromagnetBlock extends ElectricBlock.Standing {

    /** Blocks in front of the pole from which items are pulled. */
    private static final int REACH = 6;

    /** Generators and motors: machines with a shaft that magnets can stand around. */
    public interface Machine extends Electric {
        Direction.Axis shaftAxis();
    }

    public ElectromagnetBlock(Properties properties) {
        super(properties);
    }

    /** The pole goes against the machine that was clicked; otherwise the coil stands on the block. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        BlockPos on = context.getClickedPos().relative(face.getOpposite());
        boolean machine = context.getLevel().getBlockEntity(on) instanceof Machine m && m.shaftAxis() != face.getAxis();
        return placed(defaultBlockState(), context, Aim.or(context, machine ? face.getOpposite() : face), true);
    }

    /** Field of all magnets whose pole touches a machine, 0..4. */
    static double fieldAround(Level level, BlockPos pos, Direction.Axis axis) {
        double sum = 0;
        for (Direction d : Direction.values()) {
            // a grid also runs where its neighbours are not loaded, and asking would load them
            if (d.getAxis() != axis && level.isLoaded(pos.relative(d)) && level.getBlockEntity(pos.relative(d)) instanceof Entity e
                    && e.getBlockState().getValue(FACING) == d.getOpposite()) {
                sum += e.field;
            }
        }
        return sum;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    public static final class Entity extends Base {
        private double field;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.COPPER_COIL_ENTITY.get(), pos, state);
        }

        /** 0..1 */
        public double field() {
            return field;
        }

        @Override
        public double maxVolts(int terminal) {
            return PowerMath.LOW_VOLTAGE;
        }

        @Override
        public Vec3 terminal(BlockState state, int index) {
            return ((Turnable) state.getBlock()).point(state, new Vec3(index == 0 ? 2.75 / 16 : 13.25 / 16, 4 / 16.0, 13.25 / 16));
        }

        private Machine machine() {
            Direction facing = getBlockState().getValue(FACING);
            return level != null && level.isLoaded(worldPosition.relative(facing)) && level.getBlockEntity(worldPosition.relative(facing)) instanceof Machine m
                    && m.shaftAxis() != facing.getAxis() ? m : null;
        }

        @Override
        public Electric feeder() {
            return ports().links().isEmpty() ? machine() : null;
        }

        @Override
        public void stamp(Grid grid, int[] node) {
            grid.resistor(node[0], node[1], PowerMath.MAGNET_OHMS);
        }

        @Override
        public void solved(Grid grid, int[] node) {
            double volts = grid.seen(node[0], node[1]);
            double amps = volts / PowerMath.MAGNET_OHMS;
            // the field of the iron follows the current slowly
            field += (PowerMath.field(Math.abs(amps)) - field) * 0.1;
            ports().measure(volts, amps, volts * amps);
            if (field > 0.3 && machine() == null) {
                pull();
            }
            ports().share(Math.round(field * 50));
        }

        private void pull() {
            Direction facing = getBlockState().getValue(FACING);
            Vec3 pole = Vec3.atCenterOf(worldPosition).relative(facing, 0.7);
            AABB area = new AABB(worldPosition).expandTowards(Vec3.atLowerCornerOf(facing.getNormal()).scale(REACH));
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, facing.getAxis().isVertical() ? area.inflate(1, 0, 1) : area.inflate(0, 1, 0))) {
                Vec3 way = pole.subtract(item.position());
                if (way.lengthSqr() > 0.2) {
                    item.setDeltaMovement(item.getDeltaMovement().scale(0.8).add(way.normalize().scale(0.09 * field)));
                    item.hurtMarked = true;
                }
            }
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putDouble("Field", field);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            field = tag.getDouble("Field");
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            super.addToGoggleTooltip(tooltip, sneaking);
            line(tooltip, Component.translatable("goggles.create_circuit.magnet.field", Math.round(field * 100)).withStyle(ChatFormatting.GOLD));
            line(tooltip, Component.translatable("goggles.create_circuit.magnet."
                    + (machine() == null ? "free" : ports().links().isEmpty() ? "auto" : "wired")).withStyle(ChatFormatting.GRAY));
            return true;
        }
    }
}
