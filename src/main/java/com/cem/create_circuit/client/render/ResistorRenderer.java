package com.cem.create_circuit.client.render;

import com.cem.create_circuit.logic.ColorCode;
import com.cem.create_circuit.world.Pose;
import com.cem.create_circuit.world.ResistorBlock;
import com.cem.create_circuit.world.Turnable;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Writes the value of a resistor on both sides of its foot and draws its wires. The rings belong to the block model. */
public final class ResistorRenderer implements BlockEntityRenderer<ResistorBlock.Entity> {

    private static final int INK = 0xFF2B2620;

    private final Font font;

    public ResistorRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
    }

    /** Color of a ring for the block model. */
    static int ring(ColorCode code, int index) {
        return index < 0 ? -1 : 0xFF000000 | ColorCode.COLORS[code.ring(index)];
    }

    static ColorCode code(BlockAndTintGetter level, BlockPos pos) {
        return level != null && pos != null && level.getBlockEntity(pos) instanceof ResistorBlock.Entity e ? e.code() : ColorCode.DEFAULT;
    }

    @Override
    public void render(ResistorBlock.Entity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        WireRenderer.draw(be, pose, buffers);
        String text = be.code().toString();
        Turnable block = (Turnable) be.getBlockState().getBlock();
        Direction top = block.top(be.getBlockState()), front = block.front(be.getBlockState());
        Vec3i right = Pose.right(top, front);
        Quaternionf turn = new Quaternionf().setFromNormalized(new Matrix3f(new Vector3f(right.getX(), right.getY(), right.getZ()),
                top.step(), front.getOpposite().step()));
        for (int side = 0; side < 2; side++) {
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
    public AABB getRenderBoundingBox(ResistorBlock.Entity be) {
        return WireRenderer.bounds(be);
    }

    @Override
    public boolean shouldRenderOffScreen(ResistorBlock.Entity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return WireRenderer.DISTANCE;
    }
}
