package com.cem.create_circuit.client.render;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.world.RingGeneratorBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

/** The turning rotor of a large generator with its shaft. */
public final class RotorRenderer extends KineticBlockEntityRenderer<RingGeneratorBlock.Entity> {

    private static final PartialModel INDUSTRIAL = model("industrial_rotor"), UTILITY = model("utility_rotor");

    public RotorRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    private static PartialModel model(String id) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "block/" + id));
    }

    /** Partial models have to exist before the game loads its models. */
    static void loadModels() {
    }

    @Override
    protected void renderSafe(RingGeneratorBlock.Entity be, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = be.getBlockState();
        VertexConsumer out = buffers.getBuffer(RenderType.cutoutMipped());
        renderRotatingBuffer(be, CachedBuffers.block(KINETIC_BLOCK, shaft(getRotationAxisOf(be))), pose, out, light);
        renderRotatingBuffer(be, CachedBuffers.partialFacing(state.is(Reg.UTILITY_GENERATOR.get()) ? UTILITY : INDUSTRIAL, state,
                state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING)), pose, out, light);
    }

    @Override
    public int getViewDistance() {
        return WireRenderer.DISTANCE;
    }
}
