package com.cem.create_circuit.client.render;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.world.Side;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Small shared drawing helpers for block entity renderers. */
final class RenderUtils {

    /** 7-segment bitmasks for hex digits 0-F: bit 0=top, 1=tr, 2=br, 3=bot, 4=bl, 5=tl, 6=mid. */
    private static final int[] SEG7 = {
            0x3F, 0x06, 0x5B, 0x4F, 0x66, 0x6D, 0x7D, 0x07,
            0x7F, 0x6F, 0x77, 0x7C, 0x39, 0x5E, 0x79, 0x71
    };

    private static ResourceLocation whiteTex;

    private RenderUtils() {
    }

    static ResourceLocation white() {
        if (whiteTex == null) {
            NativeImage img = new NativeImage(1, 1, false);
            img.setPixelRGBA(0, 0, 0xFFFFFFFF);
            DynamicTexture tex = new DynamicTexture(img);
            whiteTex = ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "dynamic/white");
            Minecraft.getInstance().getTextureManager().register(whiteTex, tex);
        }
        return whiteTex;
    }

    static RenderType solidWhite() {
        return RenderType.entityCutoutNoCull(white());
    }

    /**
     * Rotates the pose stack so local +X = right, +Y = up, +Z = front (right-handed orthonormal).
     * Caller should translate to the desired origin first.
     */
    static void alignFace(PoseStack poseStack, Direction front, Direction up) {
        Vec3i r = Side.right(front, up).getNormal();
        Vec3i u = up.getNormal();
        Vec3i f = front.getNormal();
        Matrix3f basis = new Matrix3f(
                r.getX(), r.getY(), r.getZ(),
                u.getX(), u.getY(), u.getZ(),
                f.getX(), f.getY(), f.getZ());
        poseStack.mulPose(new Quaternionf().setFromUnnormalized(basis));
    }

    /** Draws a quad facing +Z in the current pose. */
    static void quadZ(VertexConsumer vc, PoseStack.Pose pose,
                      float x0, float y0, float x1, float y1, float z,
                      float u0, float v0, float u1, float v1,
                      int rgb, int light) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        Matrix4f m = pose.pose();
        vc.addVertex(m, x0, y1, z).setColor(r, g, b, 255).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
        vc.addVertex(m, x0, y0, z).setColor(r, g, b, 255).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
        vc.addVertex(m, x1, y0, z).setColor(r, g, b, 255).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
        vc.addVertex(m, x1, y1, z).setColor(r, g, b, 255).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
    }

    /** Draws an axis-aligned 3D box in local coordinates with simple directional shading. Its back lies on a board and is left out. */
    static void box(VertexConsumer vc, PoseStack.Pose pose,
                    float x0, float y0, float z0, float x1, float y1, float z1,
                    int rgb, int light) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        Matrix4f m = pose.pose();

        Vector3f x = pose.transformNormal(1, 0, 0, new Vector3f());
        Vector3f y = pose.transformNormal(0, 1, 0, new Vector3f());
        Vector3f z = pose.transformNormal(0, 0, 1, new Vector3f());

        // +Z (front, brightest)
        face(vc, m, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, r, g, b, light, z.x, z.y, z.z);
        // +Y (top)
        face(vc, m, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, shade(r, 0.92f), shade(g, 0.92f), shade(b, 0.92f), light, y.x, y.y, y.z);
        // -Y (bottom)
        face(vc, m, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, shade(r, 0.65f), shade(g, 0.65f), shade(b, 0.65f), light, -y.x, -y.y, -y.z);
        // +X (right)
        face(vc, m, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, shade(r, 0.8f), shade(g, 0.8f), shade(b, 0.8f), light, x.x, x.y, x.z);
        // -X (left)
        face(vc, m, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, shade(r, 0.85f), shade(g, 0.85f), shade(b, 0.85f), light, -x.x, -x.y, -x.z);
    }

    private static void face(VertexConsumer vc, Matrix4f m,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             int r, int g, int b, int light,
                             float nx, float ny, float nz) {
        vc.addVertex(m, x0, y0, z0).setColor(r, g, b, 255).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, 255).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
        vc.addVertex(m, x2, y2, z2).setColor(r, g, b, 255).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
        vc.addVertex(m, x3, y3, z3).setColor(r, g, b, 255).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
    }

    private static int shade(int c, float f) {
        return Math.clamp(Math.round(c * f), 0, 255);
    }

    /** Renders one 7-segment hex digit inside [x0, x1] x [y0, y1] at z. */
    static void drawHexDigit(VertexConsumer vc, PoseStack.Pose pose, int digit,
                             float x0, float y0, float x1, float y1, float z,
                             int litRgb, int offRgb, int litLight, int offLight) {
        int mask = SEG7[digit & 15];
        float w = x1 - x0;
        float h = y1 - y0;
        float t = Math.min(w, h) * 0.18f;
        float ym = (y0 + y1) * 0.5f;
        // 0: top
        seg(vc, pose, x0 + t, y1 - t, x1 - t, y1, z, (mask & 1) != 0, litRgb, offRgb, litLight, offLight);
        // 1: top-right
        seg(vc, pose, x1 - t, ym + t * 0.3f, x1, y1 - t, z, (mask & 2) != 0, litRgb, offRgb, litLight, offLight);
        // 2: bottom-right
        seg(vc, pose, x1 - t, y0 + t, x1, ym - t * 0.3f, z, (mask & 4) != 0, litRgb, offRgb, litLight, offLight);
        // 3: bottom
        seg(vc, pose, x0 + t, y0, x1 - t, y0 + t, z, (mask & 8) != 0, litRgb, offRgb, litLight, offLight);
        // 4: bottom-left
        seg(vc, pose, x0, y0 + t, x0 + t, ym - t * 0.3f, z, (mask & 16) != 0, litRgb, offRgb, litLight, offLight);
        // 5: top-left
        seg(vc, pose, x0, ym + t * 0.3f, x0 + t, y1 - t, z, (mask & 32) != 0, litRgb, offRgb, litLight, offLight);
        // 6: middle
        seg(vc, pose, x0 + t, ym - t * 0.5f, x1 - t, ym + t * 0.5f, z, (mask & 64) != 0, litRgb, offRgb, litLight, offLight);
    }

    private static void seg(VertexConsumer vc, PoseStack.Pose pose,
                            float x0, float y0, float x1, float y1, float z,
                            boolean on, int litRgb, int offRgb, int litLight, int offLight) {
        quadZ(vc, pose, x0, y0, x1, y1, z, 0, 0, 1, 1, on ? litRgb : offRgb, on ? litLight : offLight);
    }
}
