package com.cem.create_circuit.world;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.logic.Design;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** A single circuit board on a wall, floor or ceiling. */
public final class BoardEntity extends CircuitHostEntity {

    private CompoundTag legacy;

    public BoardEntity(BlockPos pos, BlockState state) {
        super(Reg.BOARD_ENTITY.get(), pos, state, 1, 20_000);
    }

    @Override
    public Direction front() {
        return getBlockState().getValue(BoardBlock.FACING);
    }

    @Override
    public Direction up() {
        Direction f = front();
        return f.getAxis().isHorizontal() ? Direction.UP : getBlockState().getValue(BoardBlock.TURN);
    }

    @Override
    public void serverTick() {
        if (legacy != null) {
            setCard(0, importLegacy(legacy));
            legacy = null;
        }
        super.serverTick();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        // boards placed before version 3 kept their drawing in the block
        if (tag.contains("Design") && cards.get(0).isEmpty()) {
            legacy = tag.getCompound("Design");
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (legacy != null) {
            tag.put("Design", legacy);
        }
    }

    private ItemStack importLegacy(CompoundTag old) {
        ItemStack stack = new ItemStack(Reg.DRILLED_PCB.get());
        Design d = LegacyDesign.convert(old);
        if (d != null) {
            DesignLibrary lib = DesignLibrary.get(level().getServer());
            stack.set(Reg.CIRCUIT.get(), CircuitRef.of(lib.add(d), d, lib));
        }
        return stack;
    }
}
