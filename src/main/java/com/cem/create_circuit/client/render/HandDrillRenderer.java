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

public final class HandDrillRenderer extends CustomRenderedItemModelRenderer {

    private static final PartialModel BIT = model("hand_drill_bit"), WHEEL = model("hand_drill_wheel");

    private static final float WHEEL_Y = 3;

    private static final float SPEED = 3, GEAR = 2;

    private static PartialModel model(String id) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "item/tool/" + id));
    }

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
