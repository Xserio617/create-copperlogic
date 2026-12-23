package com.cem.create_circuit.client.render;

import com.cem.create_circuit.world.BoardRunner;
import com.cem.create_circuit.world.Face;
import com.cem.create_circuit.world.RackBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/** Renders up to 8 vertical circuit cards inserted in a rack, with front-edge status LEDs. */
public final class RackRenderer implements BlockEntityRenderer<RackBlock.Entity> {

    public RackRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(RackBlock.Entity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        boolean any = false;
        for (int i = 0; i < RackBlock.SLOTS; i++) {
            if (!be.card(i).isEmpty()) {
                any = true;
                break;
            }
        }
        if (!any) {
            return;
        }

        Direction front = be.front();
        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        RenderUtils.alignFace(poseStack, front, Direction.UP);

        VertexConsumer vc = bufferSource.getBuffer(PartModels.renderType());
        PoseStack.Pose pose = poseStack.last();

        float slotW = (float) (Face.AREA / RackBlock.SLOTS);
        float halfArea = (float) (Face.AREA * 0.5);
        long time = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;

        for (int s = 0; s < RackBlock.SLOTS; s++) {
            if (be.card(s).isEmpty()) {
                continue;
            }
            float cx = -halfArea + (s + 0.5f) * slotW;
            PartModels.block("rack_card", vc, pose, cx, packedLight, 0);

            // Status LED near top of front edge
            boolean ready = be.ready(s);
            BoardRunner.Status st = be.status(s);
            int ledColor;
            int ledLight;
            if (!ready) {
                ledColor = 0x3A3D3B;
                ledLight = packedLight;
            } else if (st != BoardRunner.Status.OK) {
                boolean blink = (time % 16) < 8;
                ledColor = blink ? 0xD9483B : 0x4A1814;
                ledLight = blink ? LightTexture.FULL_BRIGHT : packedLight;
            } else {
                boolean active = hasActivity(be.panel(s));
                ledColor = active ? 0xFFC24A : 0x4ADE80;
                ledLight = LightTexture.FULL_BRIGHT;
            }
            PartModels.block("rack_lamp", vc, pose, cx, ledLight, ledColor);
        }

        poseStack.popPose();
    }

    private static boolean hasActivity(byte[] panel) {
        for (byte b : panel) {
            if (b != 0) {
                return true;
            }
        }
        return false;
    }
}
