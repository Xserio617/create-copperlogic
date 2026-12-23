package com.cem.create_circuit.client.render;

import com.cem.create_circuit.world.Electric;
import com.cem.create_circuit.world.ElectricMotorBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** The turning shaft of a generator, motor or dynamo, and the wires on it. */
public final class MachineRenderer<T extends KineticBlockEntity> extends KineticBlockEntityRenderer<T> {

    public MachineRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(T be, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        // Create's own version draws nothing while Flywheel is on and expects a visual instead
        BlockState shaft = getRenderedBlockState(be);
        renderRotatingBuffer(be, getRotatedModel(be, shaft), pose, buffers.getBuffer(getRenderType(be, shaft)), light);
        if (be instanceof Electric) {
            WireRenderer.draw(be, pose, buffers);
        }
    }

    @Override
    protected BlockState getRenderedBlockState(T be) {
        return shaft(getRotationAxisOf(be));
    }

    @Override
    protected SuperByteBuffer getRotatedModel(T be, BlockState state) {
        return be instanceof ElectricMotorBlock.Entity
                ? CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, be.getBlockState())
                : super.getRotatedModel(be, state);
    }

    @Override
    public AABB getRenderBoundingBox(T be) {
        return be instanceof Electric ? WireRenderer.bounds(be) : super.getRenderBoundingBox(be);
    }

    @Override
    public boolean shouldRenderOffScreen(T be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return WireRenderer.DISTANCE;
    }
}
