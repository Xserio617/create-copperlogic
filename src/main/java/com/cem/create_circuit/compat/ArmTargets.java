package com.cem.create_circuit.compat;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

final class ArmTargets {

    private ArmTargets() {
    }

    static void register(IEventBus bus) {
        DeferredRegister<ArmInteractionPointType> types = DeferredRegister.create(CreateRegistries.ARM_INTERACTION_POINT_TYPE, CreateCircuit.MOD_ID);
        types.register("electric_deployer", Deployer::new);
        types.register("electric_saw", Saw::new);
        types.register("printer", Printer::new);
        types.register(bus);
    }

    private static final class Deployer extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.is(Reg.ELECTRIC_DEPLOYER);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new AllArmInteractionPointTypes.DeployerPoint(this, level, pos, state);
        }
    }

    private static final class Saw extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.is(Reg.ELECTRIC_SAW) && state.getValue(DirectionalKineticBlock.FACING) == Direction.UP
                    && level.getBlockEntity(pos) instanceof KineticBlockEntity saw && saw.getSpeed() != 0;
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new AllArmInteractionPointTypes.DepotPoint(this, level, pos, state);
        }
    }

    private static final class Printer extends ArmInteractionPointType {
        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.is(Reg.PRINTER);
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new AllArmInteractionPointTypes.DepositOnlyArmInteractionPoint(this, level, pos, state);
        }
    }
}
