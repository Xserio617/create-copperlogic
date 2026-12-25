package com.cem.create_circuit.client.render;

import com.cem.create_circuit.compat.Vessels;
import com.cem.create_circuit.client.LedColors;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.client.ClientDesigns;
import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.logic.Part;
import com.cem.create_circuit.logic.PartSpec;
import com.cem.create_circuit.logic.Parts;
import com.cem.create_circuit.world.BoardEntity;
import com.cem.create_circuit.world.BoardRunner;
import com.cem.create_circuit.world.CircuitRef;
import com.cem.create_circuit.world.Face;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.phys.Vec3;

/**
 * Renders a circuit board's baked PCB layout and live 3D front-panel components aligned with
 * {@link Face}.
 */
public final class BoardRenderer implements BlockEntityRenderer<BoardEntity> {

    private static final double DETAIL_DIST_SQ = 14.0 * 14.0;
    /** Front of the 2px PCB slab (from block center along -front). */
    private static final float SURFACE_OFFSET = -5.45f / 16.0f;

    public BoardRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(BoardEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        CircuitRef ref = be.circuit(0);
        if (ref == null) {
            return;
        }
        Design design = ClientDesigns.INSTANCE.design(ref.id());
        if (design == null) {
            return;
        }

        boolean fitted = be.card(0).getOrDefault(Reg.FITTED.get(), false);
        boolean soldered = be.ready(0);
        byte[] panel = be.panel(0);
        BoardRunner.Status status = be.status(0);

        Direction front = be.front();
        Direction up = be.up();
        Vec3i fn = front.getNormal();

        poseStack.pushPose();
        poseStack.translate(
                0.5 + fn.getX() * SURFACE_OFFSET,
                0.5 + fn.getY() * SURFACE_OFFSET,
                0.5 + fn.getZ() * SURFACE_OFFSET);
        RenderUtils.alignFace(poseStack, front, up);

        float cell = (float) Face.scale(design.width, design.height);
        float halfW = design.width * cell * 0.5f;
        float halfH = design.height * cell * 0.5f;

        // baked PCB texture
        ResourceLocation tex = BoardTextures.get(ref.id(), design);
        VertexConsumer pcbVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(tex));
        int tint = soldered ? 0xFFFFFF : (fitted ? 0xCFD6D2 : 0xB8C4BE);
        RenderUtils.quadZ(pcbVc, poseStack.last(),
                -halfW, -halfH, halfW, halfH, 0.0f,
                0.0f, 0.0f, 1.0f, 1.0f, tint, packedLight);

        // 3D parts & live panel elements
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        // the small worlds behind W are not where the camera is
        boolean close = be.getLevel() != Minecraft.getInstance().level || cam.distanceToSqr(Vessels.place(be.getLevel(), be.getBlockPos().getCenter())) < DETAIL_DIST_SQ;

        PoseStack.Pose pose = poseStack.last();

        if (fitted || soldered) {
            // the digits come last: a buffer is done as soon as the next one is asked for
            for (boolean digits : new boolean[]{false, true}) {
                VertexConsumer vc = bufferSource.getBuffer(digits ? RenderUtils.solidWhite() : PartModels.renderType());
                for (int i = 0; i < design.parts.size(); i++) {
                    Part p = design.parts.get(i);
                    if (digits && !p.type.equals("hex")) {
                        continue;
                    }
                    PartSpec spec = Parts.resolve(p, ClientDesigns.INSTANCE);
                    if (spec == null) {
                        continue;
                    }
                    int val = i < panel.length ? (panel[i] & 0xFF) : 0;
                    PartModels.Place at = new PartModels.Place(vc, pose, (p.x - design.width * 0.5f) * cell, -(p.y - design.height * 0.5f) * cell,
                            cell, spec.w(), spec.h(), p.rot & 3);
                    if (digits) {
                        digits(at, spec, val, soldered, packedLight);
                    } else {
                        renderPart(at, p, spec, val, soldered, close, packedLight);
                    }
                }
            }
        }

        // error indicator (blinking red LED in top-right corner)
        if (soldered && status != BoardRunner.Status.OK) {
            long time = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
            boolean blink = (time % 16) < 8;
            float s = 0.032f;
            float ex = halfW - s * 1.4f;
            float ey = halfH - s * 1.4f;
            RenderUtils.box(bufferSource.getBuffer(RenderUtils.solidWhite()), pose, ex - s, ey - s, 0.0f, ex + s, ey + s, 0.022f,
                    blink ? 0xD9483B : 0x4A1814, blink ? LightTexture.FULL_BRIGHT : packedLight);
        }

        poseStack.popPose();
    }

    private static void renderPart(PartModels.Place at, Part p, PartSpec spec, int val, boolean soldered, boolean close, int light) {
        boolean on = soldered && val != 0;
        int shine = on ? LightTexture.FULL_BRIGHT : light;
        switch (p.type) {
            case "led" -> {
                int color = LedColors.of(p.param, on) & 0xFFFFFF;
                if (on) {
                    // halo around a lit lamp, so its state reads from across the room
                    at.panel("led_glow", shine, color >> 1 & 0x7F7F7F);
                }
                at.panel("led", light);
                at.panel("led_lamp", shine, color);
            }
            case "diode_led" -> {
                int color = FastColor.ARGB32.lerp(soldered ? val / 255f : 0, LedColors.of(p.param, false), LedColors.of(p.param, true)) & 0xFFFFFF;
                int glow = Math.max(val >> 4, LightTexture.block(light));
                at.panel("diode_led", on ? LightTexture.pack(glow, LightTexture.sky(light)) : light, color);
            }
            case "hex" -> at.panel("hex", light);
            case "probe" -> at.panel(on ? "probe_on" : "probe_off", shine);
            default -> {
                if (close) {
                    renderSmallPart(at, p, spec, val, soldered, light);
                }
            }
        }
    }

    /** What is too small to be seen from far away. */
    private static void renderSmallPart(PartModels.Place at, Part p, PartSpec spec, int val, boolean soldered, int light) {
        boolean on = soldered && val != 0;
        switch (p.type) {
            case "resistor" -> {
                ColorCode code = ColorCode.of(p.param);
                at.panel("resistor", light, ColorCode.COLORS[code.ring(0)], ColorCode.COLORS[code.ring(1)],
                        ColorCode.COLORS[code.ring(2)], ColorCode.COLORS[code.ring(3)]);
            }
            case "capacitor", "battery" -> at.panel(p.type, light);
            case "switch" -> at.panel(on ? "switch_on" : "switch_off", light);
            case "button" -> {
                at.panel("button_base", light);
                at.panel(on ? "button_down" : "button_up", on ? LightTexture.FULL_BRIGHT : light);
            }
            case "dial", "pot" -> {
                at.panel(p.type, light);
                double angle = Math.toRadians(225.0 - (val / 255.0) * 270.0);
                float r = p.type.equals("dial") ? 0.2075f : 0.7535f;
                at.panelAt(p.type + "_pointer", soldered ? LightTexture.FULL_BRIGHT : light, (float) Math.cos(angle) * r, (float) Math.sin(angle) * r);
            }
            default -> {
                if (spec.category() != PartSpec.Category.WIRING || spec.h() >= 3) {
                    PartModels.chip(at, p, spec, light);
                }
            }
        }
    }

    /** The two digits of a hex display. */
    private static void digits(PartModels.Place at, PartSpec spec, int val, boolean soldered, int light) {
        float cell = at.cell(), pad = cell * 0.12f;
        float x0 = at.left() + pad, x1 = at.left() + spec.width(at.rot()) * cell - pad;
        float y0 = at.top() - spec.height(at.rot()) * cell + pad, y1 = at.top() - pad;
        float edge = Math.min(x1 - x0, y1 - y0) * 0.12f, mid = (x0 + x1) * 0.5f;
        int color = soldered ? 0xFFC24A : 0x3D2E14, shine = soldered ? LightTexture.FULL_BRIGHT : light;
        RenderUtils.drawHexDigit(at.out(), at.pose(), val >> 4 & 15, x0 + edge, y0 + edge, mid - edge * 0.5f, y1 - edge, 0.0195f, color, 0x221B10, shine, light);
        RenderUtils.drawHexDigit(at.out(), at.pose(), val & 15, mid + edge * 0.5f, y0 + edge, x1 - edge, y1 - edge, 0.0195f, color, 0x221B10, shine, light);
    }
}
