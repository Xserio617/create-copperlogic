package com.cem.create_circuit.client.render;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.world.ElectricDeployerBlock;
import com.cem.create_circuit.world.ElectricGrinderBlock;
import com.cem.create_circuit.world.ElectricMixerBlock;
import com.cem.create_circuit.world.ElectricSawBlock;
import com.cem.create_circuit.world.HydraulicPressBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.deployer.DeployerRenderer;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import com.simibubi.create.content.kinetics.saw.SawBlockEntity;
import com.simibubi.create.content.kinetics.saw.SawRenderer;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The moving parts of the electric machines. Create's own renderers would add a shaft and leave the rest to Flywheel. */
final class ElectricMachineRenderers {

    private static final PartialModel MIXER_ROTOR = model("electric_mixer_rotor"), MIXER_POLE = model("electric_mixer_pole"),
            MIXER_HEAD = model("electric_mixer_head"), RAM = model("hydraulic_press_ram"), DEPLOYER_POLE = model("electric_deployer_pole"),
            GRINDER_ROLLER = model("electric_grinder_roller");

    private ElectricMachineRenderers() {
    }

    private static PartialModel model(String id) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "block/" + id));
    }

    /** Partial models have to exist before the game loads its models. */
    static void loadModels() {
    }

    /** The machine, its wires and what it does two blocks below. */
    private static AABB reach(BlockEntity be) {
        return WireRenderer.bounds(be).expandTowards(0, -1.5, 0);
    }

    private static float turned(BlockEntity be, float rpm) {
        return AnimationTickHolder.getRenderTime(be.getLevel()) * rpm * 0.3f % 360 * Mth.DEG_TO_RAD;
    }

    static final class Mixer extends SafeBlockEntityRenderer<ElectricMixerBlock.Entity> {
        @Override
        protected void renderSafe(ElectricMixerBlock.Entity be, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            BlockState state = be.getBlockState();
            float down = be.getRenderedHeadOffset(partialTicks);
            VertexConsumer solid = buffers.getBuffer(RenderType.solid());
            CachedBuffers.partial(MIXER_ROTOR, state).rotateCentered(turned(be, be.getSpeed()), Direction.UP).light(light).renderInto(pose, solid);
            CachedBuffers.partial(MIXER_POLE, state).translate(0, -down, 0).light(light).renderInto(pose, solid);
            CachedBuffers.partial(MIXER_HEAD, state).rotateCentered(turned(be, be.getRenderedHeadRotationSpeed(partialTicks) * 2), Direction.UP)
                    .translate(0, -down, 0).light(light).renderInto(pose, buffers.getBuffer(RenderType.cutoutMipped()));
            WireRenderer.draw(be, pose, buffers);
        }

        @Override
        public AABB getRenderBoundingBox(ElectricMixerBlock.Entity be) {
            return reach(be);
        }

        @Override
        public boolean shouldRenderOffScreen(ElectricMixerBlock.Entity be) {
            return true;
        }

        @Override
        public int getViewDistance() {
            return WireRenderer.DISTANCE;
        }
    }

    static final class Grinder extends SafeBlockEntityRenderer<ElectricGrinderBlock.Entity> {
        @Override
        protected void renderSafe(ElectricGrinderBlock.Entity be, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            BlockState state = be.getBlockState();
            // from above into the hopper, the block itself is solid
            int above = net.minecraft.client.renderer.LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().above());
            float yaw = AngleHelper.horizontalAngle(state.getValue(ElectricGrinderBlock.FACING)) * Mth.DEG_TO_RAD;
            for (int side = -1; side <= 1; side += 2) {
                CachedBuffers.partial(GRINDER_ROLLER, state).rotateCentered(yaw, Direction.UP).translate(0, 3 / 16f, side * 2.5f / 16)
                        .rotateCentered(side * turned(be, be.getSpeed()), Direction.EAST).light(above).renderInto(pose, buffers.getBuffer(RenderType.solid()));
            }
            WireRenderer.draw(be, pose, buffers);
        }

        @Override
        public AABB getRenderBoundingBox(ElectricGrinderBlock.Entity be) {
            return WireRenderer.bounds(be);
        }

        @Override
        public boolean shouldRenderOffScreen(ElectricGrinderBlock.Entity be) {
            return true;
        }

        @Override
        public int getViewDistance() {
            return WireRenderer.DISTANCE;
        }
    }

    static final class Press extends SafeBlockEntityRenderer<HydraulicPressBlock.Entity> {
        @Override
        protected void renderSafe(HydraulicPressBlock.Entity be, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            BlockState state = be.getBlockState();
            PressingBehaviour press = be.getPressingBehaviour();
            CachedBuffers.partialFacing(RAM, state, state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING))
                    .translate(0, -press.getRenderedHeadOffset(partialTicks) * press.mode.headOffset, 0).light(light)
                    .renderInto(pose, buffers.getBuffer(RenderType.solid()));
            WireRenderer.draw(be, pose, buffers);
        }

        @Override
        public AABB getRenderBoundingBox(HydraulicPressBlock.Entity be) {
            return reach(be);
        }

        @Override
        public boolean shouldRenderOffScreen(HydraulicPressBlock.Entity be) {
            return true;
        }

        @Override
        public int getViewDistance() {
            return WireRenderer.DISTANCE;
        }
    }

    static final class Saw extends SawRenderer {
        Saw(BlockEntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        protected void renderSafe(SawBlockEntity be, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            super.renderSafe(be, partialTicks, pose, buffers, light, overlay);
            WireRenderer.draw(be, pose, buffers);
        }

        @Override
        protected void renderShaft(SawBlockEntity be, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        }

        @Override
        public AABB getRenderBoundingBox(SawBlockEntity be) {
            return be instanceof ElectricSawBlock.Entity ? WireRenderer.bounds(be).inflate(0.125) : super.getRenderBoundingBox(be);
        }

        @Override
        public boolean shouldRenderOffScreen(SawBlockEntity be) {
            return true;
        }

        @Override
        public int getViewDistance() {
            return WireRenderer.DISTANCE;
        }
    }

    static final class Deployer extends DeployerRenderer {
        Deployer(BlockEntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        protected void renderSafe(DeployerBlockEntity be, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            renderItem(be, partialTicks, pose, buffers, light, overlay);
            FilteringRenderer.renderOnBlockEntity(be, partialTicks, pose, buffers, light, overlay);
            BlockState state = be.getBlockState();
            Direction facing = state.getValue(DirectionalKineticBlock.FACING);
            Vec3 out = getHandOffset(be, partialTicks, state);
            boolean across = state.getValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE) ^ facing.getAxis() == Direction.Axis.Z;
            VertexConsumer solid = buffers.getBuffer(RenderType.solid());
            aim(CachedBuffers.partial(DEPLOYER_POLE, state), out, facing, across ? 90 : 0).light(light).renderInto(pose, solid);
            aim(CachedBuffers.partial(be.getHandPose(), state), out, facing, 0).light(light).renderInto(pose, solid);
            WireRenderer.draw(be, pose, buffers);
        }

        private static SuperByteBuffer aim(SuperByteBuffer part, Vec3 out, Direction facing, float roll) {
            return part.translate(out.x, out.y, out.z).rotateCentered(AngleHelper.horizontalAngle(facing) * Mth.DEG_TO_RAD, Direction.UP)
                    .rotateCentered((facing == Direction.UP ? 270 : facing == Direction.DOWN ? 90 : 0) * Mth.DEG_TO_RAD, Direction.EAST)
                    .rotateCentered(roll * Mth.DEG_TO_RAD, Direction.SOUTH);
        }

        @Override
        public AABB getRenderBoundingBox(DeployerBlockEntity be) {
            return be instanceof ElectricDeployerBlock.Entity ? WireRenderer.bounds(be).inflate(3) : super.getRenderBoundingBox(be);
        }

        @Override
        public boolean shouldRenderOffScreen(DeployerBlockEntity be) {
            return true;
        }

        @Override
        public int getViewDistance() {
            return WireRenderer.DISTANCE;
        }
    }
}
