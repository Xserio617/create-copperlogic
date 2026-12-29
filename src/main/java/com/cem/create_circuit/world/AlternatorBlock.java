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
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The Workshop Generator (id {@code alternator}). Turning it gives a voltage; {@link ElectromagnetBlock magnets}
 * around it give more. It needs as much stress as the circuit takes power from it.
 */
public final class AlternatorBlock extends HorizontalKineticBlock implements IBE<AlternatorBlock.Entity> {

    /** Stress for each RPM without any load. */
    public static final double IMPACT = 6;

    public AlternatorBlock(Properties properties) {
        super(properties);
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

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        PowerGrids.removed(state, level, pos, now, moved);
        super.onRemove(state, level, pos, now, moved);
    }

    @Override
    public Class<Entity> getBlockEntityClass() {
        return Entity.class;
    }

    @Override
    public BlockEntityType<? extends Entity> getBlockEntityType() {
        return Reg.ALTERNATOR_ENTITY.get();
    }

    public static final class Entity extends GeneratorEntity implements ElectromagnetBlock.Machine {
        private static final Winding WINDING = new Winding(IMPACT, 20, 0.5, PowerMath.GENERATOR_SU, PowerMath.LOW_VOLTAGE);

        private double field;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.ALTERNATOR_ENTITY.get(), pos, state, WINDING);
        }

        @Override
        public Vec3 terminal(BlockState state, int index) {
            return Electric.spin(new Vec3(index == 0 ? 0.5 / 16 : 15.5 / 16, 15.5 / 16, 0.5), state.getValue(HORIZONTAL_FACING));
        }

        public double field() {
            return field;
        }

        @Override
        protected double openVolts() {
            return PowerMath.generatorVolts(getSpeed(), field);
        }

        @Override
        protected void update() {
            field = ElectromagnetBlock.fieldAround(level, worldPosition, shaftAxis());
        }

        @Override
        protected int extraState() {
            return (int) Math.round(field * 20);
        }

        @Override
        protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
            super.write(tag, registries, clientPacket);
            tag.putDouble("Field", field);
        }

        @Override
        protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
            super.read(tag, registries, clientPacket);
            field = tag.getDouble("Field");
        }

        @Override
        protected void state(List<Component> tooltip) {
            ElectricBlock.line(tooltip, Component.translatable("goggles.create_circuit.machine.field",
                    ElectricBlock.number(field, 1)).withStyle(ChatFormatting.GOLD));
        }
    }
}
