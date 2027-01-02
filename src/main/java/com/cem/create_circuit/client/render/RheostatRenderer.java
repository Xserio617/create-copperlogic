package com.cem.create_circuit.client.render;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.world.RheostatBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

final class RheostatRenderer extends LabelRenderer<RheostatBlock.Entity> {

    private static final PartialModel SLIDER = PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "block/rheostat_slider"));

    private static final float WAY = 3.1f / 16;

    RheostatRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    static void loadModels() {
    }

    @Override
    public void render(RheostatBlock.Entity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        super.render(be, partialTick, pose, buffers, light, overlay);
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(turn(be.getBlockState()));
        pose.translate(WAY * (1 - 2f * be.dial() / RheostatBlock.Entity.TOP) - 0.5, -0.5, -0.5);
        CachedBuffers.partial(SLIDER, be.getBlockState()).light(light).renderInto(pose, buffers.getBuffer(RenderType.solid()));
        pose.popPose();
    }
}
