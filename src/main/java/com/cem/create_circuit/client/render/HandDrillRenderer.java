package com.cem.create_circuit.client.render;

import com.cem.create_circuit.CreateCircuit;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModelRenderer;
import com.simibubi.create.foundation.item.render.PartialItemModelRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** The Hand Drill: a small wheel with a crank turns slowly on its side, and the bit turns with it. */
public final class HandDrillRenderer extends CustomRenderedItemModelRenderer {

    private static final PartialModel BIT = model("hand_drill_bit"), WHEEL = model("hand_drill_wheel");
    /** The axle of the wheel, in sixteenths above the middle of the model. */
    private static final float WHEEL_Y = 3;
    /** Degrees in a tick, and turns of the bit for one of the wheel. */
    private static final float SPEED = 3, GEAR = 2;

    private static PartialModel model(String id) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "item/tool/" + id));
    }

    /** Partial models have to exist before the game loads its models. */
    static void loadModels() {
    }

    @Override
    protected void render(ItemStack stack, CustomRenderedItemModel model, PartialItemModelRenderer renderer, ItemDisplayContext context,
                          PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        renderer.render(model.getOriginalModel(), light);
        float angle = AnimationTickHolder.getRenderTime() * SPEED % 360;

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(angle * GEAR));
        renderer.render(BIT.get(), light);
        pose.popPose();

        pose.pushPose();
        pose.translate(0, WHEEL_Y / 16, 0);
        pose.mulPose(Axis.XP.rotationDegrees(angle));
        pose.translate(0, -WHEEL_Y / 16, 0);
        renderer.render(WHEEL.get(), light);
        pose.popPose();
    }
}
