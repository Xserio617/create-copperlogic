package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.PowerMath;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.List;

/**
 * Turns rotation into FE, so circuits can be powered with Create alone. Any other FE source works
 * just as well: TFMG cables, Power Grid device connectors, New Age, Crafts & Additions, Mekanism.
 */
public final class DynamoBlock extends HorizontalKineticBlock implements IBE<DynamoBlock.Entity> {

    /**
     * Stress per RPM: as much for one FE as the generator, which makes RPM / 4. The electric motors of New Age and Crafts & Additions make
     * 34 SU from one FE, so anything below that would be a source of free energy.
     */
    public static final double IMPACT = PowerMath.GENERATOR_SU / 4;

    public DynamoBlock(Properties properties) {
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
    public Class<Entity> getBlockEntityClass() {
        return Entity.class;
    }

    @Override
    public BlockEntityType<? extends Entity> getBlockEntityType() {
        return Reg.DYNAMO_ENTITY.get();
    }

    public static final class Entity extends KineticBlockEntity {
        private static final int CAPACITY = 10_000;

        private static final class Buffer extends EnergyStorage {
            Buffer() {
                super(CAPACITY, 0, 1000);
            }

            void add(int fe) {
                energy = Math.min(capacity, energy + fe);
            }

            void set(int fe) {
                energy = Math.clamp(fe, 0, capacity);
            }
        }

        private final Buffer buffer = new Buffer();

        public Entity(BlockPos pos, BlockState state) {
            super(Reg.DYNAMO_ENTITY.get(), pos, state);
        }

        public IEnergyStorage energy() {
            return buffer;
        }

        /** FE per tick at the current speed: 16 at 64 RPM, 64 at 256 RPM. */
        public int output() {
            return isOverStressed() ? 0 : (int) (Math.abs(getSpeed()) / 4);
        }

        @Override
        public void tick() {
            super.tick();
            if (level == null || level.isClientSide) {
                return;
            }
            int made = output();
            if (made > 0) {
                buffer.add(made);
                setChanged();
            }
            if (buffer.getEnergyStored() == 0) {
                return;
            }
            for (Direction d : Direction.values()) {
                if (d.getAxis() == getBlockState().getValue(HORIZONTAL_FACING).getAxis()) {
                    continue;
                }
                IEnergyStorage to = level.getCapability(Capabilities.EnergyStorage.BLOCK, worldPosition.relative(d), d.getOpposite());
                if (to != null && to.canReceive()) {
                    buffer.extractEnergy(to.receiveEnergy(buffer.extractEnergy(1000, true), false), false);
                }
            }
        }

        @Override
        protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
            super.write(tag, registries, clientPacket);
            tag.putInt("Energy", buffer.getEnergyStored());
        }

        @Override
        protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
            super.read(tag, registries, clientPacket);
            buffer.set(tag.getInt("Energy"));
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
            super.addToGoggleTooltip(tooltip, sneaking);
            tooltip.add(Component.literal("    ").append(Component.translatable("goggles.create_circuit.output",
                    output()).withStyle(ChatFormatting.AQUA)));
            return true;
        }
    }
}
