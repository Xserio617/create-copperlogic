package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Grid;
import com.cem.create_circuit.logic.PowerMath;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;

/**
 * Heats the Basin above it with current instead of a blaze. A click chooses the step; Create reads the heat from the
 * block state, as it does with a Blaze Burner.
 */
public final class ElectricHeaterBlock extends ElectricBlock implements IWrenchable {

    /** The side of the terminals. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<HeatLevel> HEAT = BlazeBurnerBlock.HEAT_LEVEL;

    /** Off, enough for heated recipes, enough for superheated ones. */
    public enum Step {
        OFF(0, HeatLevel.NONE), HOT(200, HeatLevel.KINDLED), SUPER(800, HeatLevel.SEETHING);

        public final double watts;
        final HeatLevel heat;

        Step(double watts, HeatLevel heat) {
            this.watts = watts;
            this.heat = heat;
        }

        Step next() {
            return values()[(ordinal() + 1) % values().length];
        }

        Component title() {
            return Component.translatable("goggles.create_circuit.heater." + name().toLowerCase(Locale.ROOT));
        }
    }

    public ElectricHeaterBlock(Properties properties) {
        super(properties.lightLevel(s -> s.getValue(HEAT) == HeatLevel.SEETHING ? 13 : s.getValue(HEAT) == HeatLevel.KINDLED ? 8 : 0));
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(HEAT, HeatLevel.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HEAT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, Aim.around(context, context.getHorizontalDirection().getOpposite()).getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof Entity e) {
            e.setStep(e.step.next());
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.3f, 0.6f + 0.2f * e.step.ordinal());
            player.displayClientMessage(e.step.title(), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    public static final class Entity extends Base {
        private static final double OPEN = 1e-3, LOWEST_VOLTS = 20;
        /** Ticks with enough power until it is hot, and until it is cold again. */
        private static final int WARM_UP = 60;

        private Step step = Step.HOT;
        private boolean enabled = true;
        private double siemens = OPEN;
        private int warmth;

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.ELECTRIC_HEATER_ENTITY.get(), pos, state);
        }

        @Override
        public Vec3 terminal(BlockState state, int index) {
            return Electric.spin(new Vec3(index == 0 ? 4.5 / 16 : 11.5 / 16, 6.5 / 16, 0), state.getValue(FACING));
        }

        public Step step() {
            return step;
        }

        public void setStep(Step step) {
            this.step = step;
            warmth = Math.min(warmth, WARM_UP / 2);
            Ports.changed(this);
        }

        @Override
        public void setRemoteControl(boolean on) {
            if (enabled != on) {
                enabled = on;
                setChanged();
            }
        }

        @Override
        public double maxVolts(int terminal) {
            return PowerMath.LOW_VOLTAGE;
        }

        private boolean on() {
            return enabled && step != Step.OFF;
        }

        @Override
        public void stamp(Grid grid, int[] node) {
            if (on()) {
                grid.resistor(node[0], node[1], 1 / siemens);
            }
        }

        @Override
        public void solved(Grid grid, int[] node) {
            double volts = Math.abs(grid.seen(node[0], node[1])), watts = on() ? volts * volts * siemens : 0;
            ports().measure(volts, on() ? volts * siemens : 0, watts);
            double next = volts < LOWEST_VOLTS ? OPEN : Math.clamp(step.watts / (volts * volts), OPEN, 2);
            siemens += (next - siemens) * 0.2;
            boolean enough = on() && watts > step.watts * 0.9;
            warmth = Math.clamp(warmth + (enough ? 1 : -1), 0, WARM_UP);
            HeatLevel now = getBlockState().getValue(HEAT);
            // hot from the top of the scale on, cold only at the bottom, so that a short dip changes nothing
            HeatLevel heat = warmth == WARM_UP ? step.heat : warmth == 0 || !on() ? HeatLevel.NONE : now;
            if (heat != now) {
                level.setBlock(worldPosition, getBlockState().setValue(HEAT, heat), Block.UPDATE_ALL);
            }
            ports().share(enabled, step);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("Step", step.ordinal());
            tag.putBoolean("Enabled", enabled);
            tag.putInt("Warmth", warmth);
            tag.putDouble("Siemens", siemens);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            step = tag.contains("Step") ? Step.values()[Math.clamp(tag.getInt("Step"), 0, Step.values().length - 1)] : Step.HOT;
            enabled = !tag.contains("Enabled") || tag.getBoolean("Enabled");
            warmth = Math.clamp(tag.getInt("Warmth"), 0, WARM_UP);
            siemens = tag.contains("Siemens") ? Math.clamp(tag.getDouble("Siemens"), OPEN, 2) : OPEN;
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            super.addToGoggleTooltip(tooltip, sneaking);
            line(tooltip, step.title().copy().withStyle(ChatFormatting.GOLD));
            if (!enabled) {
                line(tooltip, Component.translatable("goggles.create_circuit.power.off").withStyle(ChatFormatting.RED));
            } else if (step != Step.OFF && ports().watts() < step.watts * 0.9) {
                line(tooltip, Component.translatable("goggles.create_circuit.heater.weak", (int) step.watts, (int) LOWEST_VOLTS).withStyle(ChatFormatting.GRAY));
            }
            return true;
        }
    }
}
