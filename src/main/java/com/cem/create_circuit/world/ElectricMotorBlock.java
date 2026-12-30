package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Grid;
import com.cem.create_circuit.logic.PowerMath;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.KineticScrollValueBehaviour;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBoard;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Turns power back into rotation. Speed and direction are set on its control panel; too little voltage slows it
 * down and swapped wires turn it round. Magnets around it set the strength, and it takes as much power as the
 * shaft needs.
 */
public final class ElectricMotorBlock extends DirectionalKineticBlock implements IBE<ElectricMotorBlock.Entity>, Turnable.Standing {

    public ElectricMotorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(Pose.TURN, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(Pose.TURN);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return turned(state, rotation);
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return mirrored(state, mirror);
    }

    /** Turns the shaft to the one it is placed beside; without this Create turns it the other way. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction shaft = getPreferredFacing(context);
        if (shaft == null || context.isSecondaryUseActive()) {
            shaft = super.getStateForPlacement(context).getValue(FACING);
        }
        return placed(defaultBlockState(), context, Aim.or(context, shaft), true);
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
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
        return Reg.MOTOR_ENTITY.get();
    }

    public static final class Entity extends GeneratingKineticBlockEntity implements ElectromagnetBlock.Machine {
        /** Speed changes make the whole shaft start again, so small wobbles of the voltage are left out. */
        private static final int STEP = 8;
        private static final int DEFAULT_RPM = 96;
        private static final double IDLE_WATTS = 2;

        private final Ports ports = new Ports(this);
        private boolean enabled = true;
        private double field;
        private int rpm;
        private ScrollValueBehaviour speed;
        /** Gets alternating current: it would push back and forth and never turn. */
        private boolean wrong;
        private float torque = (float) PowerMath.motorTorque(0);
        private double siemens = 1 / 1000.0;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.MOTOR_ENTITY.get(), pos, state);
        }

        @Override
        public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
            super.addBehaviours(behaviours);
            speed = new Speed(this).between(-PowerMath.MOTOR_RPM, PowerMath.MOTOR_RPM);
            speed.value = DEFAULT_RPM;
            behaviours.add(speed);
        }

        /** @param rpm below zero for the other direction */
        public void setTarget(int rpm) {
            speed.setValue(rpm);
        }

        @Override
        public Ports ports() {
            return ports;
        }

        @Override
        public Direction.Axis shaftAxis() {
            return getBlockState().getValue(FACING).getAxis();
        }

        @Override
        public double maxVolts(int terminal) {
            return PowerMath.LOW_VOLTAGE;
        }

        @Override
        public Vec3 terminal(BlockState state, int index) {
            return ((Turnable) state.getBlock()).point(state, new Vec3(index == 0 ? 4.5 / 16 : 11.5 / 16, 6.5 / 16, 15.7 / 16));
        }

        @Override
        public void onLoad() {
            super.onLoad();
            PowerGrids.join(this);
        }

        @Override
        public void initialize() {
            super.initialize();
            if (!hasSource() || getGeneratedSpeed() > getTheoreticalSpeed()) {
                updateGeneratedRotation();
            }
        }

        @Override
        public float getGeneratedSpeed() {
            return convertToDirection(rpm, getBlockState().getValue(FACING));
        }

        @Override
        public float calculateAddedStressCapacity() {
            lastCapacityProvided = torque;
            return torque;
        }

        @Override
        public void stamp(Grid grid, int[] node) {
            if (enabled) {
                grid.resistor(node[0], node[1], 1 / siemens);
            }
        }

        @Override
        public void solved(Grid grid, int[] node) {
            double volts = grid.volts(node[0], node[1]);
            double amps = enabled ? volts * siemens : 0;
            wrong = Math.abs(grid.wave(node[0], node[1])) > 0.1;
            ports.measure(wrong ? grid.seen(node[0], node[1]) : volts, amps, volts * amps);
            field = ElectromagnetBlock.fieldAround(level, worldPosition, shaftAxis());

            if (level.getGameTime() % 10 == 0) {
                float strength = (float) PowerMath.motorTorque(field);
                if (Math.abs(strength - torque) > 0.5) {
                    torque = strength;
                    if (hasNetwork()) {
                        notifyStressCapacityChange(torque);
                    }
                }
                int target = speed.getValue();
                double wanted = enabled ? PowerMath.motorRpm(volts, target) : 0;
                int next = Math.abs(wanted) == Math.abs(target) ? (int) wanted : (int) Math.round(wanted / STEP) * STEP;
                if (next != rpm && (next == wanted || Math.abs(wanted - rpm) >= STEP || Math.abs(wanted) < STEP && rpm != 0)) {
                    rpm = next;
                    updateGeneratedRotation();
                }
            }

            double watts = IDLE_WATTS;
            if (rpm != 0 && hasNetwork() && capacity > 0) {
                // several motors on one shaft share the work by their strength
                watts += torque * Math.abs(rpm) / PowerMath.MOTOR_SU * Math.min(1, stress / capacity);
            }
            double wanted = Math.abs(volts) < 4 ? 1 / 1000.0 : Math.clamp(watts / (volts * volts), 1 / 1000.0, 2);
            siemens += (wanted - siemens) * 0.2;
            if (Math.abs(wanted - siemens) < siemens * 1e-3) {
                siemens = wanted;
            }
            ports.share(enabled, Math.round(field * 20), rpm, wrong);
        }

        @Override
        public int voltage() {
            return Math.round(Math.abs(ports.volts()));
        }

        @Override
        public int powerWatts() {
            return Math.round(ports.watts());
        }

        @Override
        public boolean overloaded() {
            return ports.strain() > 0;
        }

        @Override
        public void setRemoteControl(boolean on) {
            if (enabled != on) {
                enabled = on;
                setChanged();
            }
        }

        @Override
        protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
            super.write(tag, registries, clientPacket);
            ports.write(tag);
            tag.putBoolean("Enabled", enabled);
            tag.putDouble("Field", field);
            tag.putInt("Rpm", rpm);
            tag.putBoolean("Wrong", wrong);
            tag.putFloat("Torque", torque);
            tag.putDouble("Siemens", siemens);
        }

        @Override
        protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
            super.read(tag, registries, clientPacket);
            ports.read(tag);
            enabled = !tag.contains("Enabled") || tag.getBoolean("Enabled");
            field = tag.getDouble("Field");
            rpm = tag.getInt("Rpm");
            wrong = tag.getBoolean("Wrong");
            torque = tag.contains("Torque") ? tag.getFloat("Torque") : torque;
            siemens = tag.contains("Siemens") ? Math.clamp(tag.getDouble("Siemens"), 1e-3, 2) : siemens;
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            super.addToGoggleTooltip(tooltip, sneaking);
            ElectricBlock.line(tooltip, ElectricBlock.reading(ports));
            ElectricBlock.line(tooltip, Component.translatable("goggles.create_circuit.machine.field",
                    ElectricBlock.number(field, 1)).withStyle(ChatFormatting.GOLD));
            ElectricBlock.line(tooltip, Component.translatable("goggles.create_circuit.machine.set", Math.abs(rpm), Math.abs(speed.getValue()))
                    .withStyle(ChatFormatting.GRAY));
            if (!wrong && enabled && Math.abs(rpm) < Math.abs(speed.getValue())) {
                ElectricBlock.line(tooltip, Component.translatable("goggles.create_circuit.machine.weak", (int) PowerMath.MOTOR_VOLTS)
                        .withStyle(ChatFormatting.YELLOW));
            }
            if (wrong) {
                ElectricBlock.needs(tooltip, "dc");
            }
            if (!enabled) {
                ElectricBlock.line(tooltip, Component.translatable("goggles.create_circuit.power.off").withStyle(ChatFormatting.RED));
            }
            ElectricBlock.strain(tooltip, this);
            return true;
        }
    }

    /** The board of Create's own motor, but only up to what this one can do. */
    private static final class Speed extends KineticScrollValueBehaviour {
        Speed(Entity be) {
            super(Component.translatable("machine.create_circuit.speed"), be, new Slot());
        }

        @Override
        public ValueSettingsBoard createBoard(Player player, BlockHitResult hit) {
            ValueSettingsBoard board = super.createBoard(player, hit);
            return new ValueSettingsBoard(board.title(), PowerMath.MOTOR_RPM, 16, board.rows(), board.formatter());
        }
    }

    /** On the control panels at both sides. */
    private static final class Slot extends ValueBoxTransform.Sided {
        private static final double Y = 7 / 16.0, OUT = 0.9 / 16;

        private static Vec3 panel(BlockState state, int index) {
            return ((Turnable) state.getBlock()).point(state, new Vec3(index == 0 ? OUT : 1 - OUT, Y, 0.5));
        }

        private static Direction side(BlockState state, int index) {
            Vec3 out = ((Turnable) state.getBlock()).point(state, new Vec3(index, 0.5, 0.5)).subtract(0.5, 0.5, 0.5);
            return Direction.getNearest(out.x, out.y, out.z);
        }

        @Override
        public Vec3 getLocalOffset(LevelAccessor level, BlockPos pos, BlockState state) {
            return panel(state, getSide() == side(state, 0) ? 0 : 1);
        }

        @Override
        protected Vec3 getSouthLocation() {
            return Vec3.ZERO;
        }

        @Override
        protected boolean isSideActive(BlockState state, Direction side) {
            return side == side(state, 0) || side == side(state, 1);
        }
    }
}
