package com.cem.create_circuit.client.render;

import com.cem.create_circuit.logic.Sim;
import com.cem.create_circuit.world.ScreenBlock;
import com.cem.create_circuit.world.Side;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

/**
 * Renders the controller of a single or joined multi-block CRT screen in either 32x12 text mode or
 * 64x64 pixel mode, in warm amber on dark phosphor glass.
 */
public final class ScreenRenderer implements BlockEntityRenderer<ScreenBlock.Entity> {

    private static final int AMBER = 0xFFC24A;
    private static final int AMBER_ARGB = 0xFFFFC24A;
    private static final int CRT_BG = 0x120E08;
    private static final float FRONT_Z = 0.379f;
    private static final float MARGIN = 2 / 16.0f;

    private final Font font;
    /** Every letter and its distance from the left of its column, made when first drawn. */
    private final String[] letters = new String[256];
    private final float[] indent = new float[256];

    public ScreenRenderer(BlockEntityRendererProvider.Context context) {
        this.font = context.getFont();
    }

    @Override
    public boolean shouldRenderOffScreen(ScreenBlock.Entity be) {
        return be.isController() && (be.columns() > 1 || be.rows() > 1);
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public AABB getRenderBoundingBox(ScreenBlock.Entity be) {
        if (!be.isController()) {
            return new AABB(be.getBlockPos());
        }
        Direction front = be.getBlockState().getValue(ScreenBlock.FACING);
        Direction right = Side.right(front, Direction.UP);
        BlockPos p0 = be.getBlockPos();
        BlockPos p1 = p0.relative(right, be.columns() - 1).below(be.rows() - 1);
        return AABB.encapsulatingFullBlocks(p0, p1).inflate(0.25);
    }

    @Override
    public void render(ScreenBlock.Entity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (!be.isController()) {
            return;
        }
        byte[] content = be.content();
        Direction front = be.getBlockState().getValue(ScreenBlock.FACING);
        Direction right = Side.right(front, Direction.UP);
        Vec3i fn = front.getNormal();
        Vec3i rn = right.getNormal();

        int cols = Math.max(1, be.columns());
        int rows = Math.max(1, be.rows());

        // Top-left outer corner of the controller block's front face
        poseStack.pushPose();
        poseStack.translate(
                0.5 + fn.getX() * FRONT_Z - rn.getX() * 0.5,
                1.0,
                0.5 + fn.getZ() * FRONT_Z - rn.getZ() * 0.5);
        RenderUtils.alignFace(poseStack, front, Direction.UP);

        float x0 = MARGIN;
        float x1 = cols - MARGIN;
        float yTop = -MARGIN;
        float yBot = -(rows - MARGIN);
        float innerW = x1 - x0;
        float innerH = yTop - yBot;

        // without a picture the dark glass of the block itself is seen
        if (content.length > 0) {
            VertexConsumer vc = bufferSource.getBuffer(RenderUtils.solidWhite());
            PoseStack.Pose pose = poseStack.last();
            RenderUtils.quadZ(vc, pose, x0, yBot, x1, yTop, 0.0f, 0, 0, 1, 1, CRT_BG, LightTexture.FULL_BRIGHT);
            if (be.pixels()) {
                renderPixels(vc, pose, be.lit(), x0, yBot, innerW, innerH);
            } else {
                renderTerminal(poseStack, bufferSource, content, x0, yTop, innerW, innerH);
            }
        }

        poseStack.popPose();
    }

    private static void renderPixels(VertexConsumer vc, PoseStack.Pose pose, int[] lit,
                                     float x0, float yBot, float innerW, float innerH) {
        float size = Math.min(innerW, innerH);
        float px = size / Sim.PIXELS;
        float ox = x0 + (innerW - size) * 0.5f;
        float top = yBot + (innerH + size) * 0.5f;
        for (int r : lit) {
            int x = r & 255, y = r >> 8 & 255, w = r >> 16 & 255, h = r >>> 24;
            RenderUtils.quadZ(vc, pose, ox + x * px, top - (y + h) * px, ox + (x + w) * px, top - y * px, 0.002f,
                    0, 0, 1, 1, AMBER, LightTexture.FULL_BRIGHT);
        }
    }

    private void renderTerminal(PoseStack poseStack, MultiBufferSource bufferSource, byte[] content,
                                float x0, float yTop, float innerW, float innerH) {
        if (content.length < Sim.COLS * Sim.ROWS) {
            return;
        }
        float padX = innerW * 0.03f;
        float padY = innerH * 0.04f;
        float usableW = innerW - padX * 2.0f;
        float usableH = innerH - padY * 2.0f;

        // Typical monospace-ish width ~6px per char, 9px per line in MC font
        float scaleX = usableW / (Sim.COLS * 6.0f);
        float scaleY = usableH / (Sim.ROWS * 9.5f);
        float scale = Math.min(scaleX, scaleY);

        poseStack.pushPose();
        poseStack.translate(x0 + padX, yTop - padY, 0.003f);
        // Font draws with +Y downward, while our local +Y is upward
        poseStack.scale(scale, -scale, scale);

        // fixed columns: the game font is proportional, programs count in characters
        Matrix4f at = poseStack.last().pose();
        for (int i = 0; i < Sim.COLS * Sim.ROWS; i++) {
            int c = content[i] & 255;
            if (c > 32) {
                if (letters[c] == null) {
                    letters[c] = String.valueOf((char) c);
                    indent[c] = (6 - font.width(letters[c])) / 2f;
                }
                font.drawInBatch(letters[c], i % Sim.COLS * 6 + indent[c], i / Sim.COLS * 9.5f, AMBER_ARGB, false,
                        at, bufferSource, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            }
        }
        poseStack.popPose();
    }
}
