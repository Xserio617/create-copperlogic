package com.cem.create_circuit.client.render;

import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.world.ResistorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;

/** The rings of a resistor belong to its block model and get their colors from here. */
final class ResistorRenderer {

    private ResistorRenderer() {
    }

    /** Color of a ring for the block model. */
    static int ring(ColorCode code, int index) {
        return index < 0 ? -1 : 0xFF000000 | ColorCode.COLORS[code.ring(index)];
    }

    static ColorCode code(BlockAndTintGetter level, BlockPos pos) {
        return level != null && pos != null && level.getBlockEntity(pos) instanceof ResistorBlock.Entity e ? e.code() : ColorCode.DEFAULT;
    }
}
