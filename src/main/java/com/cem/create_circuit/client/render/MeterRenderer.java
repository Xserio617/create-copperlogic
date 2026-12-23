package com.cem.create_circuit.client.render;

import com.cem.create_circuit.world.MeterBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** The needles of a voltmeter or ammeter, and the wires on it. */
public final class MeterRenderer implements BlockEntityRenderer<MeterBlock.Entity> {

    /** Height and depth of the point the needle turns around. */
    private static final float PIVOT = 5.75f / 16;

    public MeterRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(MeterBlock.Entity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = be.getBlockState();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (MeterBlock.dial(state, side)) {
                CachedBuffers.partial(AllPartialModels.GAUGE_DIAL, state).rotateCentered((-side.toYRot() - 90) * Mth.DEG_TO_RAD, Direction.UP)
                        .translate(0, PIVOT, PIVOT).rotate(-Mth.HALF_PI * be.needle(partialTick), Direction.EAST).translate(0, -PIVOT, -PIVOT)
                        .light(light).renderInto(pose, buffers.getBuffer(RenderType.solid()));
            }
        }
        WireRenderer.draw(be, pose, buffers);
    }

    @Override
    public AABB getRenderBoundingBox(MeterBlock.Entity be) {
        return WireRenderer.bounds(be);
    }

    @Override
    public boolean shouldRenderOffScreen(MeterBlock.Entity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return WireRenderer.DISTANCE;
    }
}
