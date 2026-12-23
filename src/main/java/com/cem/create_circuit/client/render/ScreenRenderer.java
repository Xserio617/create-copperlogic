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

import java.util.List;

/**
 * Renders the controller of a single or joined multi-block CRT screen in either 32x12 text mode or
 * 64x64 pixel mode, in warm amber on dark phosphor glass.
 */
public final class ScreenRenderer implements BlockEntityRenderer<ScreenBlock.Entity> {

    private static final int AMBER = 0xFFC24A;
    private static final int AMBER_ARGB = 0xFFFFC24A;
    private static final int CRT_BG = 0x0A0E0C;
    private static final float FRONT_Z = 0.506f;
    private static final float MARGIN = 1.5f / 16.0f;

    private final Font font;

    public ScreenRenderer(BlockEntityRendererProvider.Context context) {
        this.font = context.getFont();
    }

    @Override
    public boolean shouldRenderOffScreen(ScreenBlock.Entity be) {
        return be.isController() && (be.columns() > 1 || be.rows() > 1);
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

        // Dark CRT backdrop over the joined glass area so inner block seams disappear
        VertexConsumer vc = bufferSource.getBuffer(RenderUtils.solidWhite());
        PoseStack.Pose pose = poseStack.last();
        RenderUtils.quadZ(vc, pose, x0, yBot, x1, yTop, 0.0f, 0, 0, 1, 1, CRT_BG, LightTexture.FULL_BRIGHT);

        if (be.pixels()) {
            renderPixels(vc, pose, content, x0, yBot, innerW, innerH);
        } else {
            renderTerminal(poseStack, bufferSource, content, x0, yTop, innerW, innerH);
        }

        poseStack.popPose();
    }

    private static void renderPixels(VertexConsumer vc, PoseStack.Pose pose, byte[] content,
                                     float x0, float yBot, float innerW, float innerH) {
        if (content.length < Sim.PIXELS * Sim.PIXELS / 8) {
            return;
        }
        float size = Math.min(innerW, innerH);
        float px = size / Sim.PIXELS;
        float ox = x0 + (innerW - size) * 0.5f;
        float oy = yBot + (innerH - size) * 0.5f;

        for (int y = 0; y < Sim.PIXELS; y++) {
            float py1 = oy + (Sim.PIXELS - y) * px;
            float py0 = py1 - px;
            int rowBase = y * Sim.PIXELS;
            for (int x = 0; x < Sim.PIXELS; x++) {
                int i = rowBase + x;
                if ((content[i >> 3] & (1 << (i & 7))) != 0) {
                    float px0 = ox + x * px;
                    RenderUtils.quadZ(vc, pose, px0, py0, px0 + px, py1, 0.002f,
                            0, 0, 1, 1, AMBER, LightTexture.FULL_BRIGHT);
                }
            }
        }
    }

    private void renderTerminal(PoseStack poseStack, MultiBufferSource bufferSource, byte[] content,
                                float x0, float yTop, float innerW, float innerH) {
        if (content.length < Sim.COLS * Sim.ROWS) {
            return;
        }
        List<String> lines = Sim.lines(content);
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

        for (int row = 0; row < lines.size(); row++) {
            String line = lines.get(row);
            // fixed columns: the game font is proportional, programs count in characters
            for (int col = 0; col < line.length(); col++) {
                char c = line.charAt(col);
                if (c != ' ') {
                    String letter = String.valueOf(c);
                    font.drawInBatch(letter, col * 6.0f + (6 - font.width(letter)) / 2, row * 9.5f, AMBER_ARGB, false,
                            poseStack.last().pose(), bufferSource, Font.DisplayMode.NORMAL,
                            0, LightTexture.FULL_BRIGHT);
                }
            }
        }
        poseStack.popPose();
    }
}
