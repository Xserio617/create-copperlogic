package com.cem.create_circuit.client.guide;

import com.cem.create_circuit.CreateCircuit;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/**
 * The moving parts of the handbook. Leaves and cover are drawn picture by picture (textures/gui/turn, from
 * design/aseprite/gui/turn), so the book has one of a few fixed sizes and no pixel is ever stretched. What lies flat
 * under them is a picture of the real pages.
 */
final class BookPages {

    /** Pictures of the open book: what was there, what comes, and an empty one. */
    enum Picture { OLD, NEW, BLANK }

    /** Pictures of a turning leaf and of the cover. The cover's first one is the closed book, its last one lies open. */
    static final int FRAMES = 8;

    private static final int[][] SIZES = {{680, 400}, {584, 340}, {424, 256}, {372, 228}, {284, 228}};
    private static final int MARGIN = 20;

    private final RenderTarget[] targets = new RenderTarget[Picture.values().length];
    private int x, y, w, h;

    /** The largest size there are pictures for that fits; the smallest one if none does. */
    static int[] fitting(int width, int height) {
        for (int[] size : SIZES) {
            if (size[0] <= width && size[1] <= height) {
                return size;
            }
        }
        return SIZES[SIZES.length - 1];
    }

    void place(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    void capture(Picture picture, GuiGraphics g, Runnable drawing) {
        g.flush();
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        RenderTarget target = targets[picture.ordinal()];
        if (target == null || target.width != main.width || target.height != main.height) {
            if (target != null) {
                target.destroyBuffers();
            }
            target = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            target.setFilterMode(GL11.GL_NEAREST);
            targets[picture.ordinal()] = target;
        }
        target.setClearColor(0, 0, 0, 0);
        target.clear(Minecraft.ON_OSX);
        target.bindWrite(true);
        try {
            drawing.run();
            g.flush();
        } finally {
            main.bindWrite(true);
        }
    }

    void free() {
        for (int i = 0; i < targets.length; i++) {
            if (targets[i] != null) {
                targets[i].destroyBuffers();
                targets[i] = null;
            }
        }
    }

    /** One half of the open book, lying flat. */
    void half(GuiGraphics g, Picture picture, boolean right, int dx, int dy) {
        g.flush();
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShaderTexture(0, targets[picture.ordinal()].getColorTextureId());
        int x0 = right ? x + w / 2 : x, x1 = x0 + w / 2;
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        Matrix4f m = g.pose().last().pose();
        vertex(b, m, x0, y, dx, dy);
        vertex(b, m, x0, y + h, dx, dy);
        vertex(b, m, x1, y + h, dx, dy);
        vertex(b, m, x1, y, dx, dy);
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private static void vertex(BufferBuilder b, Matrix4f m, int px, int py, int dx, int dy) {
        Window window = Minecraft.getInstance().getWindow();
        float scale = (float) window.getGuiScale();
        b.addVertex(m, px + dx, py + dy, 0).setUv(px * scale / window.getWidth(), 1 - py * scale / window.getHeight());
    }

    /** @param frame 0 to 7, from the right to the left */
    void leaf(GuiGraphics g, int frame) {
        frame(g, "leaf", frame, 0, 0);
    }

    void cover(GuiGraphics g, int frame, int dx, int dy) {
        frame(g, "cover", frame, dx, dy);
    }

    private void frame(GuiGraphics g, String what, int frame, int dx, int dy) {
        int fw = w + 2 * MARGIN, fh = h + 2 * MARGIN;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        g.blit(ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "textures/gui/turn/" + what + "_" + w + ".png"),
                x - MARGIN + dx, y - MARGIN + dy, 0, fh * frame, fw, fh, fw, fh * FRAMES);
        RenderSystem.enableDepthTest();
    }
}
