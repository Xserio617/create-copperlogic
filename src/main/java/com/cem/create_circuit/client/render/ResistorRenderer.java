package com.cem.create_circuit.client.render;

import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.world.ResistorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;

final class ResistorRenderer {

    private ResistorRenderer() {
    }

    static int ring(ColorCode code, int index) {
        return index < 0 ? -1 : 0xFF000000 | ColorCode.COLORS[code.ring(index)];
    }

    static ColorCode code(BlockAndTintGetter level, BlockPos pos) {
        return level != null && pos != null && level.getBlockEntity(pos) instanceof ResistorBlock.Entity e ? e.code() : ColorCode.DEFAULT;
    }
}
