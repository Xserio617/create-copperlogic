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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.List;

/**
 * Joins wires to any block that knows FE. A consumer such as a rack is fed from the wires; a producer
 * such as the Dynamo or the cable of another mod feeds the wires. It finds out by itself which it is.
 */
public final class PowerSocketBlock extends ElectricBlock.Standing {

    public PowerSocketBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return foot(state.getValue(FACING), 3, 5);
    }

    /** The side that gives FE is another one now. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (old.is(this)) {
            level.invalidateCapabilities(pos);
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    public static final class Entity extends Base {
        private static final int CAPACITY = 1_000;
        private static final double MAX_WATTS = 500;
        /** Above 50 V it takes more: the higher the voltage, the more power a cord carries. */
        private static final double AMPS = 10;
        private static final double OHMS = 0.5;
        /** For how long a direction stays decided, so that a storage next to it cannot send power in circles. */
        private static final int HOLD = 40;

        private double stored;
        private double ohms = 1000;
        private int feeding;
        private int fed;
        private int element = -1;

        /** The side towards the block it is attached to. */
        private final IEnergyStorage input = new IEnergyStorage() {
            @Override
            public int receiveEnergy(int amount, boolean simulate) {
                int taken = feeding > 0 ? 0 : (int) Math.clamp(CAPACITY - stored, 0, Math.max(0, amount));
                if (!simulate && taken > 0) {
                    stored += taken;
                    fed = HOLD;
                }
                return taken;
            }

            @Override
            public int extractEnergy(int amount, boolean simulate) {
                return 0;
            }

            @Override
            public int getEnergyStored() {
                return (int) stored;
            }

            @Override
            public int getMaxEnergyStored() {
                return CAPACITY;
            }

            @Override
            public boolean canExtract() {
                return false;
            }

            @Override
            public boolean canReceive() {
                return feeding == 0;
            }
        };

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.SOCKET_ENTITY.get(), pos, state);
        }

        public IEnergyStorage energy(Direction side) {
            return side == null || side == getBlockState().getValue(FACING).getOpposite() ? input : null;
        }

        @Override
        public double maxVolts(int terminal) {
            return PowerMath.LOW_VOLTAGE;
        }

        @Override
        public Vec3 terminal(BlockState state, int index) {
            return ((Turnable) state.getBlock()).point(state, new Vec3(index == 0 ? 5.5 / 16 : 10.5 / 16, 4.5 / 16, 0.5));
        }

        private IEnergyStorage attached() {
            Direction to = getBlockState().getValue(FACING).getOpposite();
            BlockPos pos = worldPosition.relative(to);
            return level.isLoaded(pos) && !(level.getBlockEntity(pos) instanceof Electric)
                    ? level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, to.getOpposite()) : null;
        }

        @Override
        public void stamp(Grid grid, int[] node) {
            element = -1;
            if (fed > 0) {
                // the voltage gives way when more is taken than comes in, so both settle at the same power
                if (stored > 1) {
                    element = grid.source(node[0], node[1], 60 * Math.min(1, stored / (CAPACITY / 2.0)), OHMS, Grid.Flow.OUT);
                }
            } else {
                element = grid.resistor(node[0], node[1], ohms);
            }
        }

        @Override
        public void solved(Grid grid, int[] node) {
            double volts = grid.seen(node[0], node[1]);
            IEnergyStorage block = attached();
            if (fed > 0) {
                fed--;
                double amps = element < 0 ? 0 : grid.amps(element);
                stored = Math.max(0, stored - amps * 60 * Math.min(1, stored / (CAPACITY / 2.0)));
                ports().measure(volts, amps, volts * amps);
            } else {
                double watts = volts * volts / ohms;
                stored += watts; // may pass the capacity by what one tick brings
                ports().measure(volts, Math.abs(volts) / ohms, -watts);
                if (feeding > 0) {
                    feeding--;
                }
                if (block != null && block.canReceive()) {
                    int sent = stored >= 1 ? block.receiveEnergy((int) stored, false) : 0;
                    stored -= sent;
                    if (sent > 0) {
                        feeding = HOLD;
                    }
                }
                double most = Math.max(MAX_WATTS, Math.abs(volts) * AMPS);
                double wanted = Math.clamp((Math.max(CAPACITY, most * 2) - stored) / 4, 0, most);
                ohms = Math.abs(volts) < 8 || wanted < 0.1 ? 1000 : Math.clamp(volts * volts / wanted, 1, 1000);
            }
            if (feeding == 0 && stored < CAPACITY && block != null && block.canExtract() && !block.canReceive()) {
                // a generator that waits to be asked
                int got = block.extractEnergy(CAPACITY - (int) Math.ceil(stored), false);
                if (got > 0) {
                    stored += got;
                    fed = HOLD;
                }
            }
            setChanged();
            ports().share(fed > 0, feeding > 0);
        }

        @Override
        public int powerWatts() {
            return Math.abs(super.powerWatts());
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putDouble("Stored", stored);
            tag.putInt("Fed", fed);
            tag.putInt("Feeding", feeding);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            stored = Math.clamp(tag.getDouble("Stored"), 0, CAPACITY);
            fed = tag.getInt("Fed");
            feeding = tag.getInt("Feeding");
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            super.addToGoggleTooltip(tooltip, sneaking);
            line(tooltip, Component.translatable("goggles.create_circuit.socket." + (fed > 0 ? "in" : feeding > 0 ? "out" : "idle"))
                    .withStyle(ChatFormatting.GRAY));
            return true;
        }
    }
}
