package com.cem.create_circuit.client.render;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.world.Electric;
import com.cem.create_circuit.world.HangingWires;
import com.cem.create_circuit.world.Ports;
import com.cem.create_circuit.world.WireKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.Util;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Draws the wires of a block, each one hanging between its two terminals. */
public final class WireRenderer<T extends BlockEntity & Electric> implements BlockEntityRenderer<T> {

    private static final RenderType TYPE = RenderType.entitySolid(
            ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "textures/block/wire.png"));
    private static final int COPPER = 0xFFD98850, PLUS = 0xFFC2463A, MINUS = 0xFF3C5488, HOT = 0xFFFFA040;
    private static final int LINE = 0xFF5A5D64, KELP = 0xFF5B6B3A;
    /** Length of the coloured sleeves at both ends of a high-voltage line. */
    private static final double SLEEVE = 0.14;
    /** How much thicker a wrapped wire is. */
    private static final float COVER = 0.02f;
    private static final float SLEEVE_RADIUS = 0.045f;
    static final int DISTANCE = 128;
    /** Weak, so a wire that is cut or unloaded takes its shape along. */
    private static final Map<Ports.Link, Shape> SHAPES = new WeakHashMap<>();

    public WireRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(T be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        draw(be, pose, buffers);
    }

    static void draw(BlockEntity be, PoseStack pose, MultiBufferSource buffers) {
        Level level = be.getLevel();
        if (level == null) {
            return;
        }
        for (Ports.Link link : ((Electric) be).ports().links()) {
            if (!link.owned()) {
                continue;
            }
            BlockPos far = be.getBlockPos().offset(link.offset);
            if (!(level.getBlockEntity(far) instanceof Electric)) {
                continue;
            }
            Vec3 origin = Vec3.atLowerCornerOf(be.getBlockPos());
            Vec3 a = Ports.end(be, link.from).subtract(origin), b = Ports.end(level.getBlockEntity(far), link.to).subtract(origin);
            VertexConsumer out = buffers.getBuffer(TYPE);
            int pole = link.from % 2 == 0 ? PLUS : MINUS;
            Shape shape = SHAPES.get(link);
            if (shape == null || !shape.a.equals(a) || !shape.b.equals(b) || shape.covered != link.covered()) {
                shape = new Shape(link.kind, link.covered(), a, b);
                SHAPES.put(link, shape);
            }
            int wrapping = link.color() == null ? KELP : link.color().getTextureDiffuseColor();
            int main = link.kind == WireKind.CORD ? pole : link.covered() ? wrapping : link.kind == WireKind.COPPER ? COPPER : LINE;
            shape.draw(out, pose.last(), level, be.getBlockPos(), shade(main, link.heat()), shade(pole, link.heat()), link.heat());
        }
    }

    /**
     * The corners of one wire. They only move when an end moves, so they are worked out once and not in every frame.
     * The light along the wire is read again a few times per second.
     */
    private static final class Shape {
        private static final int STRIDE = 8, LIGHT_MILLIS = 200;

        final Vec3 a, b;
        final boolean covered;
        private final List<Vec3> points = new ArrayList<>();
        private float[] corners = new float[1024];
        /** For each corner the point that lights it, negative on a sleeve. */
        private int[] lit = new int[128];
        private int size;
        private final int[] light;
        private long read = Long.MIN_VALUE;

        Shape(WireKind kind, boolean covered, Vec3 a, Vec3 b) {
            this.a = a;
            this.b = b;
            this.covered = covered;
            Vec3[] path = HangingWires.path(a, b);
            Vec3 side = side(a, b);
            float cover = covered ? COVER : 0;
            switch (kind) {
                case COPPER -> tube(path, side, covered ? 6 : 4, 0.025f + cover, false);
                case CORD -> tube(path, side, 4, 0.035f, false);
                case HIGH_VOLTAGE -> {
                    tube(path, side, 6, 0.034f + cover, false);
                    int last = path.length - 1;
                    sleeve(path[0], path[1], side, SLEEVE_RADIUS + cover);
                    sleeve(path[last], path[last - 1], side, SLEEVE_RADIUS + cover);
                }
            }
            corners = Arrays.copyOf(corners, size * STRIDE);
            lit = Arrays.copyOf(lit, size);
            light = new int[points.size()];
        }

        void draw(VertexConsumer out, PoseStack.Pose pose, Level level, BlockPos origin, int main, int sleeve, float heat) {
            long now = Util.getMillis();
            if (read == Long.MIN_VALUE || now - read > LIGHT_MILLIS) {
                read = now;
                for (int i = 0; i < light.length; i++) {
                    Vec3 at = points.get(i);
                    light[i] = LevelRenderer.getLightColor(level, origin.offset(Mth.floor(at.x), Mth.floor(at.y), Mth.floor(at.z)));
                }
            }
            int glow = (int) (heat * 15);
            for (int i = 0; i < size; i++) {
                int k = i * STRIDE, at = lit[i], l = light[at < 0 ? ~at : at];
                out.addVertex(pose, corners[k], corners[k + 1], corners[k + 2]).setColor(at < 0 ? sleeve : main).setUv(corners[k + 6], corners[k + 7])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(glow == 0 ? l : LightTexture.pack(Math.max(LightTexture.block(l), glow), LightTexture.sky(l)))
                        .setNormal(pose, corners[k + 3], corners[k + 4], corners[k + 5]);
            }
        }

        private int point(Vec3 at) {
            points.add(at);
            return points.size() - 1;
        }

        private void corner(Vec3 p, float u, float v, int point, boolean sleeve, Vec3 normal) {
            if (size == lit.length) {
                lit = Arrays.copyOf(lit, size * 2);
                corners = Arrays.copyOf(corners, size * 2 * STRIDE);
            }
            int k = size * STRIDE;
            corners[k] = (float) p.x;
            corners[k + 1] = (float) p.y;
            corners[k + 2] = (float) p.z;
            corners[k + 3] = (float) normal.x;
            corners[k + 4] = (float) normal.y;
            corners[k + 5] = (float) normal.z;
            corners[k + 6] = u;
            corners[k + 7] = v;
            lit[size++] = sleeve ? ~point : point;
        }

        private void sleeve(Vec3 end, Vec3 next, Vec3 side, float radius) {
            Vec3 along = next.subtract(end).normalize();
            Vec3 to = end.add(along.scale(SLEEVE));
            tube(new Vec3[]{end, to}, side, 6, radius, true);
            cap(to, side, along, radius);
            cap(end, side, along.reverse(), radius);
        }

        private void cap(Vec3 at, Vec3 side, Vec3 along, float radius) {
            Vec3[] ring = ring(side, along, 6);
            int point = point(at);
            for (int k = 0; k < 6; k += 3) {
                for (int j = 0; j < 4; j++) {
                    corner(at.add(ring[(k + j) % 6].scale(radius)), j / 16f, 0, point, true, along);
                }
            }
        }

        /** One texture pixel is a sixteenth of a block, as on the machines. */
        private void tube(Vec3[] path, Vec3 side, int sides, float radius, boolean sleeve) {
            int last = path.length - 1;
            float wide = (float) (2 * radius * Math.tan(Math.PI / sides)), u = 0;
            Vec3[] before = ring(side, path[1].subtract(path[0]).normalize(), sides);
            int from = point(path[0]);
            for (int i = 1; i <= last; i++) {
                // halfway between both directions at a joint, so that neighbours share their corners
                Vec3[] now = ring(side, path[Math.min(i + 1, last)].subtract(path[i - 1]).normalize(), sides);
                int to = point(path[i]);
                float next = u + (float) path[i].distanceTo(path[i - 1]);
                for (int k = 0; k < sides; k++) {
                    int j = (k + 1) % sides;
                    Vec3 normal = before[k].add(before[j]).normalize();
                    corner(path[i - 1].add(before[k].scale(radius)), u, k * wide, from, sleeve, normal);
                    corner(path[i - 1].add(before[j].scale(radius)), u, (k + 1) * wide, from, sleeve, normal);
                    corner(path[i].add(now[j].scale(radius)), next, (k + 1) * wide, to, sleeve, normal);
                    corner(path[i].add(now[k].scale(radius)), next, k * wide, to, sleeve, normal);
                }
                before = now;
                from = to;
                u = next;
            }
        }
    }

    /** A wire hangs in one upright plane; this is square to it all the way, so the wire never twists. */
    private static Vec3 side(Vec3 a, Vec3 b) {
        Vec3 flat = new Vec3(b.x - a.x, 0, b.z - a.z);
        return flat.length() < 1e-3 ? new Vec3(1, 0, 0) : flat.normalize().cross(new Vec3(0, 1, 0));
    }

    /** Corners of the cross-section, anticlockwise when seen from where {@code along} points to. */
    private static Vec3[] ring(Vec3 side, Vec3 along, int sides) {
        Vec3 up = along.cross(side).normalize();
        Vec3[] ring = new Vec3[sides];
        double corner = 1 / Math.cos(Math.PI / sides);
        for (int k = 0; k < sides; k++) {
            double angle = Math.PI * (2 * k + 1) / sides;
            ring[k] = side.scale(Math.cos(angle) * corner).add(up.scale(Math.sin(angle) * corner));
        }
        return ring;
    }

    private static int shade(int color, float heat) {
        return FastColor.ARGB32.lerp(heat, color, HOT);
    }

    /** The block and everything its wires reach. */
    static AABB bounds(BlockEntity be) {
        AABB box = new AABB(be.getBlockPos());
        double sag = 0;
        for (Ports.Link link : ((Electric) be).ports().links()) {
            if (link.owned()) {
                box = box.minmax(new AABB(be.getBlockPos().offset(link.offset)));
                sag = Math.max(sag, Ports.sag(Math.sqrt(link.offset.distSqr(BlockPos.ZERO)) + 1));
            }
        }
        return box.expandTowards(0, -sag, 0);
    }

    @Override
    public AABB getRenderBoundingBox(T be) {
        return bounds(be);
    }

    /** The block may be out of sight while its wires are not. */
    @Override
    public boolean shouldRenderOffScreen(T be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return DISTANCE;
    }
}
