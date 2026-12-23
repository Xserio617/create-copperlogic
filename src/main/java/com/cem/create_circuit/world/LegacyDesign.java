package com.cem.create_circuit.world;

import com.cem.create_circuit.logic.Design;
import net.minecraft.nbt.CompoundTag;

/** Reads drawings from version 1 and 2 of this mod: 24 x 12 cells, one byte per cell and layer. */
public final class LegacyDesign {

    private static final int W = 24, H = 12, TRACE = 1, VIA = 2;

    private LegacyDesign() {
    }

    /**
     * Keeps the copper. The old analog parts have no counterpart, so the drawing arrives as an
     * unfinished design that can be completed on the table. Null when the data is not readable.
     */
    public static Design convert(CompoundTag tag) {
        byte[] top = tag.getByteArray("cells");
        byte[] bottom = tag.getByteArray("cellsBottom");
        if (top.length != W * H) {
            return null;
        }
        Design d = new Design(0);
        d.name = "Old board";
        int ox = (d.width - W) / 2;
        int oy = (d.height - H) / 2;
        for (int layer = 0; layer < 2; layer++) {
            byte[] cells = layer == 0 ? top : bottom;
            if (cells.length != W * H) {
                continue;
            }
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    if (!copper(cells[y * W + x])) {
                        continue;
                    }
                    if (x + 1 < W && copper(cells[y * W + x + 1])) {
                        d.connect(layer, ox + x, oy + y, 1);
                    }
                    if (y + 1 < H && copper(cells[(y + 1) * W + x])) {
                        d.connect(layer, ox + x, oy + y, 2);
                    }
                    if (cells[y * W + x] == VIA) {
                        d.addVia(ox + x, oy + y);
                    }
                }
            }
        }
        return d;
    }

    private static boolean copper(byte cell) {
        return cell == TRACE || cell == VIA;
    }
}
