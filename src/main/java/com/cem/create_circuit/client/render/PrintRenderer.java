package com.cem.create_circuit.client.render;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.net.Net;
import com.cem.create_circuit.world.Pictures;
import com.cem.create_circuit.world.Print;
import com.cem.create_circuit.world.PrintEntity;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public final class PrintRenderer extends EntityRenderer<PrintEntity> {

    private static final ResourceLocation PAPER = ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png");

    private static final Map<String, ResourceLocation> LOADED = new HashMap<>();
    private static final float DEPTH = 1 / 32f;

    public PrintRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static ResourceLocation texture(String id) {
        if (!LOADED.containsKey(id)) {
            LOADED.put(id, PAPER);
            if (Pictures.isId(id)) {
                Net.requestPicture(id);
            }
        }
        return LOADED.get(id);
    }

    public static void accept(String id, byte[] jpeg) {
        if (!LOADED.containsKey(id) || LOADED.get(id) != PAPER || Pictures.size(jpeg) == null) {
            return;
        }
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(jpeg));
            NativeImage pixels = new NativeImage(image.getWidth(), image.getHeight(), false);
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int c = image.getRGB(x, y);
                    pixels.setPixelRGBA(x, y, 0xFF000000 | (c & 255) << 16 | c & 0xFF00 | c >> 16 & 255);
                }
            }
            ResourceLocation at = ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "print/" + id);
            Minecraft.getInstance().getTextureManager().register(at, new DynamicTexture(pixels));
            LOADED.put(id, at);
        } catch (IOException | RuntimeException e) {
            CreateCircuit.LOGGER.warn("Picture {} cannot be shown", id, e);
        }
    }

    static void clear() {
        for (ResourceLocation at : LOADED.values()) {
            if (at != PAPER) {
                Minecraft.getInstance().getTextureManager().release(at);
            }
        }
        LOADED.clear();
    }

    @Override
    public ResourceLocation getTextureLocation(PrintEntity e) {
        return texture(e.print().id());
    }

    @Override
    public void render(PrintEntity e, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Print print = e.print();
        Direction side = e.getDirection();
        ResourceLocation picture = getTextureLocation(e);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - side.toYRot()));

        int w = print.width(), h = print.height();
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                float right = w / 2f - x, left = right - 1, top = h / 2f - y, low = top - 1;
                int lit = light(e, side, (left + right) / 2, (top + low) / 2);
                quad(buffers.getBuffer(RenderType.entitySolid(picture)), pose.last(), left, right, low, top, -DEPTH,
                        (float) (x + 1) / w, (float) x / w, (float) (y + 1) / h, (float) y / h, lit);
            }
        }
        VertexConsumer paper = buffers.getBuffer(RenderType.entitySolid(PAPER));
        edges(paper, pose.last(), w / 2f, h / 2f, light);
        pose.popPose();
        super.render(e, yaw, partialTick, pose, buffers, light);
    }

    private static int light(PrintEntity e, Direction side, float x, float y) {
        Direction right = side.getCounterClockWise();
        return LevelRenderer.getLightColor(e.level(), BlockPos.containing(e.getX() - right.getStepX() * x, e.getY() + y, e.getZ() - right.getStepZ() * x));
    }

    private static void quad(VertexConsumer c, PoseStack.Pose p, float x0, float x1, float y0, float y1, float z,
                             float u0, float u1, float v0, float v1, int light) {
        vertex(c, p, x0, y0, z, u0, v0, 0, 0, -1, light);
        vertex(c, p, x0, y1, z, u0, v1, 0, 0, -1, light);
        vertex(c, p, x1, y1, z, u1, v1, 0, 0, -1, light);
        vertex(c, p, x1, y0, z, u1, v0, 0, 0, -1, light);
    }

    private static void edges(VertexConsumer c, PoseStack.Pose p, float x, float y, int light) {
        float n = -DEPTH, f = DEPTH;
        side(c, p, -x, y, x, y, n, f, 0, 1, light);
        side(c, p, x, -y, -x, -y, n, f, 0, -1, light);
        side(c, p, x, y, x, -y, n, f, 1, 0, light);
        side(c, p, -x, -y, -x, y, n, f, -1, 0, light);
    }

    private static void side(VertexConsumer c, PoseStack.Pose p, float x0, float y0, float x1, float y1, float near, float far,
                             int nx, int ny, int light) {
        vertex(c, p, x0, y0, near, 0, 0, nx, ny, 0, light);
        vertex(c, p, x0, y0, far, 0, 1, nx, ny, 0, light);
        vertex(c, p, x1, y1, far, 1, 1, nx, ny, 0, light);
        vertex(c, p, x1, y1, near, 1, 0, nx, ny, 0, light);
    }

    private static void vertex(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, float u, float v, int nx, int ny, int nz, int light) {
        c.addVertex(p, x, y, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
    }
}
