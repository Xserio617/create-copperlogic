package com.cem.create_circuit.client.render;

import com.cem.create_circuit.world.Pose;
import com.cem.create_circuit.world.ElectricBlock;
import com.cem.create_circuit.world.Turnable;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Writes the value of a part on both sides of its foot and draws its wires. */
public class LabelRenderer<T extends ElectricBlock.Part> implements BlockEntityRenderer<T> {

    private static final int INK = 0xFF2B2620;

    private final Font font;

    public LabelRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
    }

    /** From how the model was made to how the block stands. */
    static Quaternionf turn(BlockState state) {
        Turnable block = (Turnable) state.getBlock();
        Direction top = block.top(state), front = block.front(state);
        Vec3i right = Pose.right(top, front);
        return new Quaternionf().setFromNormalized(new Matrix3f(new Vector3f(right.getX(), right.getY(), right.getZ()),
                top.step(), front.getOpposite().step()));
    }

    @Override
    public void render(T be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        WireRenderer.draw(be, pose, buffers);
        Quaternionf turn = turn(be.getBlockState());
        for (int side = 0; side < 2; side++) {
            String text = be.label(side == 1);
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(turn);
            pose.mulPose(Axis.YP.rotationDegrees(180 * side + 180));
            pose.translate(0, 3.55 / 16 - 0.5, 5.03 / 16);
            pose.scale(1 / 44f, -1 / 44f, 1);
            font.drawInBatch(text, -font.width(text) / 2f, 0, INK, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, light);
            pose.popPose();
        }
    }

    @Override
    public AABB getRenderBoundingBox(T be) {
        return WireRenderer.bounds(be);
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
