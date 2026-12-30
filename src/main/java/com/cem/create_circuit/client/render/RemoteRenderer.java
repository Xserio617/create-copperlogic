package com.cem.create_circuit.client.render;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.item.RemoteItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModelRenderer;
import com.simibubi.create.foundation.item.render.PartialItemModelRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * The One-Button Remote moves like Create's Linked Controller: the hand lifts and turns it while it sends, and the
 * button goes down.
 */
public final class RemoteRenderer extends CustomRenderedItemModelRenderer {

    private static final PartialModel ON = model("remote_on"), BUTTON = model("remote_button"), BUTTON_ON = model("remote_button_on");
    /** How far the button goes down, in blocks. */
    private static final float DEPTH = 0.75f / 16;

    private static final LerpedFloat LIFT = LerpedFloat.linear().startWithValue(0), PRESS = LerpedFloat.linear().startWithValue(0);
    private static boolean pressed;

    private static PartialModel model(String id) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "item/" + id));
    }

    /** Partial models have to exist before the game loads its models. */
    static void loadModels() {
    }

    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) {
            return;
        }
        boolean now = mc.player != null && (mc.player.isUsingItem() && mc.player.getUseItem().is(Reg.REMOTE.get())
                || RemoteItem.sending(mc.player.getMainHandItem()) || RemoteItem.sending(mc.player.getOffhandItem()));
        if (now != pressed) {
            pressed = now;
            if (mc.player != null) {
                AllSoundEvents.CONTROLLER_CLICK.playAt(mc.level, mc.player.blockPosition(), 1, now ? 0.75f : 0.5f, true);
            }
        }
        LIFT.chase(now ? 1 : 0, 0.2, LerpedFloat.Chaser.EXP);
        LIFT.tickChaser();
        PRESS.chase(now ? 1 : 0, 0.4, LerpedFloat.Chaser.EXP);
        PRESS.tickChaser();
    }

    @Override
    protected void render(ItemStack stack, CustomRenderedItemModel model, PartialItemModelRenderer renderer, ItemDisplayContext context,
                          PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float time = AnimationTickHolder.getPartialTicks();
        boolean mine = context.firstPerson() && inUse(context);
        pose.pushPose();
        if (mine) {
            float lift = LIFT.getValue(time);
            int side = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND ? -1 : 1;
            pose.translate(0, lift / 4, lift / 4 * side);
            pose.mulPose(Axis.YP.rotationDegrees(lift * -30 * side));
            pose.mulPose(Axis.ZP.rotationDegrees(lift * -30));
        }
        boolean on = mine && pressed || RemoteItem.sending(stack);
        renderer.render(on ? ON.get() : model.getOriginalModel(), light);
        pose.translate(0, mine ? -DEPTH * PRESS.getValue(time) : 0, 0);
        renderer.render(on ? BUTTON_ON.get() : BUTTON.get(), light);
        pose.popPose();
    }

    /** With a remote in each hand only the one in the main hand sends. */
    private static boolean inUse(ItemDisplayContext context) {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return false;
        }
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        boolean main = (context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND) == right;
        return main || !player.getMainHandItem().is(Reg.REMOTE.get());
    }
}
