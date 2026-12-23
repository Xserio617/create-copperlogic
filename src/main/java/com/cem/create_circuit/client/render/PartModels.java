package com.cem.create_circuit.client.render;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.PartSpec;
import com.cem.create_circuit.logic.Port;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The parts on a board, drawn from the models in models/block/part. A cell is 4 units there, north is the top of the part
 * and up is away from the board. How tall and thick a part is comes from the model alone.
 */
final class PartModels {

    private static final float CELL = 4;
    /** Parts of the panel keep their height whatever the size of the cells: a unit is a hundredth of a block. */
    private static final float PANEL_UNIT = 0.01f;
    /** What is nearer than this to the end of a chip keeps its distance from it when the chip gets longer. */
    private static final float END = 0.8f;

    private static final Map<String, Shape> SHAPES = new HashMap<>();

    static {
        for (String kind : List.of("", "_memory", "_math", "_analog", "_computer")) {
            add(3, "chip" + kind);
        }
        for (String kind : List.of("", "_memory", "_math", "_computer")) {
            add(7, "chip_large" + kind);
        }
        for (String kind : List.of("", "_analog", "_computer")) {
            add(3, "chip_wide" + kind);
        }
        for (String kind : List.of("", "_analog", "_computer")) {
            add(2, "chip_tiny" + kind);
        }
        add(1, "chip_leg", "chip_large_leg", "splitter_pin", "relay", "buzzer", "led", "led_lamp", "led_glow", "hex", "switch_off", "switch_on",
                "button_base", "button_up", "button_down", "probe_off", "probe_on", "dial", "dial_pointer");
        add(3, "crystal", "relay_large", "splitter", "diode", "diode_led", "resistor", "capacitor", "battery", "pot", "pot_pointer");
        add(7, "splitter_large");
        add(0, "rack_card", "rack_lamp");
    }

    private PartModels() {
    }

    /** Partial models have to exist before the game loads its models. */
    static void loadModels() {
    }

    static RenderType renderType() {
        return RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS);
    }

    static boolean has(String name) {
        return SHAPES.containsKey(name);
    }

    private static void add(int height, String... names) {
        for (String name : names) {
            SHAPES.put(name, new Shape(PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "block/part/" + name)), height));
        }
    }

    /** Where a part lies: its corner at the upper left as the board is seen, its size before turning, and how it is turned. */
    record Place(VertexConsumer out, PoseStack.Pose pose, float left, float top, float cell, int w, int h, int rot) {

        void draw(String name, int light, int... tints) {
            model(name, light, 0, 0, false, false, tints);
        }

        /** A part of the panel. */
        void panel(String name, int light, int... tints) {
            model(name, light, 0, 0, true, false, tints);
        }

        /** A part of the panel, moved by some cells on the board however the part is turned. */
        void panelAt(String name, int light, float right, float up) {
            model(name, light, right, up, true, false);
        }

        /** A piece one cell long beside a pin; on the right it is turned around. */
        void pin(String name, int light, int row, boolean right) {
            SHAPES.get(name).draw(this, light, 0, 0, false, right, row, 1);
        }

        private void model(String name, int light, float right, float up, boolean panel, boolean around, int... tints) {
            SHAPES.get(name).draw(this, light, right, up, panel, around, 0, h, tints);
        }
    }

    static void chip(Place at, Part part, PartSpec spec, int light) {
        int w = spec.w(), h = spec.h();
        switch (part.type) {
            case "diode", "buzzer" -> at.draw(part.type, light);
            default -> {
                switch (spec.category()) {
                    case WIRING -> {
                        at.draw(w < 6 ? "splitter" : "splitter_large", light);
                        for (Port p : spec.ports()) {
                            at.pin("splitter_pin", light, p.y(), p.x() != 0);
                        }
                    }
                    case TIME -> at.draw("crystal", light);
                    case WORLD, PANEL -> at.draw(h == 1 ? "relay" : "relay_large", light);
                    default -> {
                        String size = w < 4 ? "chip_tiny" : w < 6 ? "chip" : h < 4 ? "chip_wide" : "chip_large";
                        String kind = switch (spec.category()) {
                            case MEMORY -> "_memory";
                            case MATH -> "_math";
                            case ANALOG -> "_analog";
                            case COMPUTER, CHIP -> "_computer";
                            default -> "";
                        };
                        at.draw(has(size + kind) ? size + kind : size, light);
                        long rows = 0;
                        for (Port p : spec.ports()) {
                            if ((rows >> p.y() & 1) == 0) {
                                rows |= 1L << p.y();
                                at.pin(w < 6 ? "chip_leg" : "chip_large_leg", light, p.y(), false);
                                at.pin(w < 6 ? "chip_leg" : "chip_large_leg", light, p.y(), true);
                            }
                        }
                    }
                }
            }
        }
    }

    /** A model of a whole block, drawn around its middle. */
    static void block(String name, VertexConsumer out, PoseStack.Pose pose, float right, int light, int tint) {
        Shape shape = SHAPES.get(name);
        Matrix4f m = pose.pose();
        for (Face f : shape.faces()) {
            Vector3f n = pose.transformNormal(f.side.getStepX(), f.side.getStepY(), f.side.getStepZ(), new Vector3f());
            int color = shaded(f.tint < 0 ? 0xFFFFFF : tint, f.side.getStepX(), f.side.getStepY(), f.side.getStepZ());
            for (int i = 0; i < 20; i += 5) {
                vertex(out, m, f.at[i] - 0.5f + right, f.at[i + 1] - 0.5f, f.at[i + 2] - 0.5f, f.at[i + 3], f.at[i + 4], color, light, n);
            }
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f m, float x, float y, float z, float u, float v, int color, int light, Vector3f n) {
        out.addVertex(m, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(n.x, n.y, n.z);
    }

    /** The front of a board is the brightest, what looks down the darkest. */
    private static int shaded(int rgb, int x, int y, int z) {
        float f = z != 0 ? 1 : y > 0 ? 0.92f : y < 0 ? 0.65f : x > 0 ? 0.8f : 0.85f;
        return 0xFF000000 | Math.round((rgb >> 16 & 255) * f) << 16 | Math.round((rgb >> 8 & 255) * f) << 8 | Math.round((rgb & 255) * f);
    }

    /** Four corners of x, y, z, u, v. */
    private record Face(float[] at, Direction side, int tint) {
    }

    /** A model with the height of its part in cells, read once after the game has loaded its models. */
    private static final class Shape {

        private final PartialModel model;
        private final int height;
        private BakedModel read;
        private Face[] faces;

        Shape(PartialModel model, int height) {
            this.model = model;
            this.height = height;
        }

        Face[] faces() {
            BakedModel now = model.get();
            if (now != read) {
                faces = now.getQuads(null, null, RandomSource.create(0)).stream().map(Shape::face).toArray(Face[]::new);
                read = now;
            }
            return faces;
        }

        private static Face face(BakedQuad quad) {
            int[] data = quad.getVertices();
            float[] at = new float[20];
            for (int i = 0; i < 4; i++) {
                int from = i * IQuadTransformer.STRIDE;
                for (int k = 0; k < 3; k++) {
                    at[i * 5 + k] = Float.intBitsToFloat(data[from + IQuadTransformer.POSITION + k]);
                }
                at[i * 5 + 3] = Float.intBitsToFloat(data[from + IQuadTransformer.UV0]);
                at[i * 5 + 4] = Float.intBitsToFloat(data[from + IQuadTransformer.UV0 + 1]);
            }
            return new Face(at, quad.getDirection(), quad.getTintIndex());
        }

        void draw(Place p, int light, float right, float up, boolean panel, boolean around, int row, int length, int... tints) {
            Matrix4f m = p.pose.pose();
            float scale = 16 / CELL, high = panel ? 16 * PANEL_UNIT : scale * p.cell;
            for (Face f : faces()) {
                int nx = f.side.getStepX(), ny = f.side.getStepZ();
                if (around) {
                    nx = -nx;
                    ny = -ny;
                }
                int sx = turnX(nx, ny, p.rot), sy = -turnY(nx, ny, p.rot), sz = f.side.getStepY();
                Vector3f n = p.pose.transformNormal(sx, sy, sz, new Vector3f());
                int color = shaded(f.tint < 0 || f.tint >= tints.length ? 0xFFFFFF : tints[f.tint], sx, sy, sz);
                for (int i = 0; i < 20; i += 5) {
                    float x = f.at[i] * scale, y = f.at[i + 2] * scale;
                    if (length != height) {
                        y = y < END ? y : y > height - END ? length - height + y : y * length / height;
                    }
                    if (around) {
                        x = p.w - x;
                        y = length - y;
                    }
                    y += row;
                    float bx = switch (p.rot) {
                        case 1 -> p.h - y;
                        case 2 -> p.w - x;
                        case 3 -> y;
                        default -> x;
                    };
                    float by = switch (p.rot) {
                        case 1 -> x;
                        case 2 -> p.h - y;
                        case 3 -> p.w - x;
                        default -> y;
                    };
                    vertex(p.out, m, p.left + (bx + right) * p.cell, p.top - (by - up) * p.cell, f.at[i + 1] * high, f.at[i + 3], f.at[i + 4], color, light, n);
                }
            }
        }

        private static int turnX(int x, int y, int rot) {
            return switch (rot) {
                case 1 -> -y;
                case 2 -> -x;
                case 3 -> y;
                default -> x;
            };
        }

        private static int turnY(int x, int y, int rot) {
            return switch (rot) {
                case 1 -> x;
                case 2 -> -y;
                case 3 -> -x;
                default -> y;
            };
        }
    }
}
