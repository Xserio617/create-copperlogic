package com.cem.create_circuit.client.render;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.world.GaugeHand;
import com.cem.create_circuit.world.GaugePanelBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;

/** The four needles of a gauge panel. */
final class GaugePanelRenderer implements BlockEntityRenderer<GaugePanelBlock.Entity> {

    private static final PartialModel RED = model("red"), BLACK = model("black");
    /** In the model, which lies on the floor with twelve o'clock in the south: x, height and z in pixels, and the size. */
    private static final float[][] PLACES = {{12.5f, 2, 4.5f, 0.62f}, {8, 3, 10, 1}, {8, 3, 10, 1}, {3.5f, 2, 4.5f, 0.62f}};

    private static PartialModel model(String color) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "block/gauge_panel_needle_" + color));
    }

    /** Partial models have to exist before the game loads its models. */
    static void loadModels() {
    }

    @Override
    public void render(GaugePanelBlock.Entity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = be.getBlockState();
        AttachFace face = state.getValue(GaugePanelBlock.FACE);
        float y = -state.getValue(GaugePanelBlock.FACING).toYRot() + (face == AttachFace.WALL ? 180 : 0);
        float x = face == AttachFace.FLOOR ? 0 : face == AttachFace.WALL ? -90 : 180;
        for (int i = 0; i < PLACES.length; i++) {
            GaugeHand hand = be.hands().get(i);
            if (i == GaugePanelBlock.BLACK && hand.value() < 0) {
                continue;
            }
            float[] p = PLACES[i];
            // from the lower left over the top to the lower right
            CachedBuffers.partial(i == GaugePanelBlock.BLACK ? BLACK : RED, state).rotateCentered(y * Mth.DEG_TO_RAD, Direction.UP)
                    .rotateCentered(x * Mth.DEG_TO_RAD, Direction.EAST).translate(p[0] / 16, p[1] / 16, p[2] / 16)
                    .rotate((135 - 270 * hand.needle(partialTick)) * Mth.DEG_TO_RAD, Direction.UP).scale(p[3]).translate(-0.5f, 0, -0.5f)
                    .light(light).renderInto(pose, buffers.getBuffer(RenderType.solid()));
        }
    }
}
