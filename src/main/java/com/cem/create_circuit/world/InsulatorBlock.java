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

/** Two tall insulators that carry a high-voltage line, on the ground or on top of a mast of any blocks. */
public final class InsulatorBlock extends ElectricBlock.Standing {

    public InsulatorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return foot(state.getValue(FACING), 1, 16);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    public static final class Entity extends Base {
        public Entity(BlockPos pos, BlockState state) {
            super(Reg.INSULATOR_ENTITY.get(), pos, state);
        }

        @Override
        public Vec3 terminal(BlockState state, int index) {
            return ((Turnable) state.getBlock()).point(state, new Vec3(index == 0 ? 3.5 / 16 : 12.5 / 16, 15.5 / 16, 0.5));
        }

        @Override
        public double maxVolts(int terminal) {
            return PowerMath.HIGH_VOLTAGE;
        }

        @Override
        public void solved(Grid grid, int[] node) {
            ports().measure(grid.seen(node[0], node[1]), 0, 0);
            ports().share();
        }
    }
}
