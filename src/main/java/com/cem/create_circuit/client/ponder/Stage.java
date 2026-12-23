package com.cem.create_circuit.client.ponder;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.client.ClientDesigns;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.Examples;
import com.cem.create_circuit.logic.Rules;
import com.cem.create_circuit.world.BoardRunner;
import com.cem.create_circuit.world.CircuitHostEntity;
import com.cem.create_circuit.world.CircuitRef;
import com.cem.create_circuit.world.Electric;
import com.cem.create_circuit.world.Face;
import com.cem.create_circuit.world.Ports;
import com.cem.create_circuit.world.WireKind;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Supplier;

/**
 * What every scene needs. The English text stands in the scenes; tools/lang/ponder.py reads it from
 * there, so {@code begin} and {@code say} must be called with plain string literals.
 */
final class Stage {

    final CreateSceneBuilder scene;
    final SceneBuildingUtil util;

    private Stage(CreateSceneBuilder scene, SceneBuildingUtil util) {
        this.scene = scene;
        this.util = util;
    }

    static Stage begin(SceneBuilder builder, SceneBuildingUtil util, String id, String title) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title(id, title);
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(1.3f);
        scene.showBasePlate();
        scene.idle(5);
        return new Stage(scene, util);
    }

    static BlockPos at(int x, int y, int z) {
        return new BlockPos(x, y, z);
    }

    Selection sel(BlockPos pos) {
        return util.select().position(pos);
    }

    /** Lets blocks come in from above, one after the other. */
    Stage show(BlockPos... blocks) {
        for (BlockPos p : blocks) {
            scene.world().showSection(sel(p), Direction.DOWN);
            scene.idle(4);
        }
        scene.idle(6);
        return this;
    }

    /** One short sentence pointing at something; the scene goes on once it can be read. */
    Stage say(String text, Vec3 target) {
        int ticks = 50 + text.length();
        scene.overlay().showText(ticks).text(text).pointAt(target).placeNearTarget().attachKeyFrame();
        scene.idle(ticks + 8);
        return this;
    }

    Stage say(String text, BlockPos target) {
        return say(text, util.vector().blockSurface(target, Direction.WEST));
    }

    /** Surface of a board or wire that lies on the floor. */
    Vec3 flat(BlockPos pos) {
        return Vec3.atBottomCenterOf(pos).add(0, 0.2, 0);
    }

    /** Frames some cells of a small design on a board that faces north. */
    void mark(BlockPos board, int x, int y, int w, int h, int ticks) {
        double cell = Face.scale(Design.SIZES[0][0], Design.SIZES[0][1]);
        double east = board.getX() + 0.5 + (Design.SIZES[0][0] / 2.0 - x) * cell;
        double top = board.getY() + 0.5 + (Design.SIZES[0][1] / 2.0 - y) * cell;
        double z = board.getZ() + 0.8;
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, "mark",
                new AABB(east - w * cell, top - h * cell, z, east, top, z + 0.05).inflate(0.03, 0.03, 0), ticks);
    }

    Stage hand(ItemStack item, BlockPos target) {
        return hand(item, util.vector().topOf(target));
    }

    Stage hand(ItemStack item, Vec3 target) {
        scene.overlay().showControls(target, Pointing.DOWN, 30).rightClick().withItem(item);
        scene.idle(12);
        return this;
    }

    Stage wait(int ticks) {
        scene.idle(ticks);
        return this;
    }

    /** Puts a finished board with this design into a board block or rack. */
    Stage card(BlockPos host, int slot, Supplier<Design> design, int... panel) {
        scene.world().modifyBlockEntity(host, CircuitHostEntity.class, be -> {
            Design d = design.get();
            String id = ClientDesigns.INSTANCE.add(d);
            be.setCard(slot, Reg.finished(CircuitRef.of(id, d, Examples.SOURCE)));
            be.acceptPanel(slot, BoardRunner.Status.OK, bytes(panel));
        });
        return this;
    }

    /** Hangs a wire, or a cord with both. */
    Stage wire(BlockPos a, int from, BlockPos b, int to, boolean cord) {
        return wire(a, from, b, to, cord ? WireKind.CORD : WireKind.COPPER);
    }

    Stage wire(BlockPos a, int from, BlockPos b, int to, WireKind kind) {
        scene.world().modifyBlockEntity(a, BlockEntity.class, be -> {
            if (be.getLevel().getBlockEntity(b) instanceof Electric other) {
                Ports.join(be, from, (BlockEntity) other, to, kind);
            }
        });
        return this;
    }

    /** Wraps all wires between two blocks; {@code color} may be null. */
    Stage cover(BlockPos a, BlockPos b, DyeColor color) {
        scene.world().modifyBlockEntity(a, BlockEntity.class, be -> List.copyOf(((Electric) be).ports().links()).stream()
                .filter(l -> l.offset.equals(b.subtract(a))).forEach(l -> Ports.cover(be, l, color)));
        return this;
    }

    /** Takes all wires off two blocks. */
    Stage unwire(BlockPos... blocks) {
        for (BlockPos p : blocks) {
            scene.world().modifyBlockEntity(p, BlockEntity.class, be -> ((Electric) be).ports().links().clear());
        }
        return this;
    }

    /** Hangs up a board with these rules. */
    Stage rules(BlockPos host, List<Rules.Rule> rules) {
        scene.world().modifyBlockEntity(host, CircuitHostEntity.class, be -> {
            Design d = Rules.plan("Rules", rules).design();
            be.setCard(0, Reg.finished(CircuitRef.of(ClientDesigns.INSTANCE.add(d), d, Examples.SOURCE)));
            be.acceptPanel(0, BoardRunner.Status.OK, new byte[0]);
        });
        return this;
    }

    /** Shows what the parts of a board display, in the order in which they were placed. */
    Stage panel(BlockPos host, int slot, int... values) {
        scene.world().modifyBlockEntity(host, CircuitHostEntity.class,
                be -> be.acceptPanel(slot, BoardRunner.Status.OK, bytes(values)));
        return this;
    }

    private static byte[] bytes(int[] values) {
        byte[] out = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            out[i] = (byte) values[i];
        }
        return out;
    }

    void end() {
        scene.idle(10);
        scene.markAsFinished();
    }
}
