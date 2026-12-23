package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Grid;
import com.cem.create_circuit.logic.PowerMath;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Two insulators on a foot, to lead wires along walls and over roofs. */
public final class ConnectorBlock extends ElectricBlock.Standing {

    public ConnectorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return foot(state.getValue(FACING), 3, 8);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    public static final class Entity extends Base {
        public Entity(BlockPos pos, BlockState state) {
            super(Reg.CONNECTOR_ENTITY.get(), pos, state);
        }

        @Override
        public Vec3 terminal(BlockState state, int index) {
            return ((Turnable) state.getBlock()).point(state, new Vec3(index == 0 ? 5 / 16.0 : 11 / 16.0, 7.5 / 16, 0.5));
        }

        @Override
        public double maxVolts(int terminal) {
            return PowerMath.LOW_VOLTAGE;
        }

        @Override
        public void solved(Grid grid, int[] node) {
            ports().measure(grid.seen(node[0], node[1]), 0, 0);
            ports().share();
        }
    }
}
