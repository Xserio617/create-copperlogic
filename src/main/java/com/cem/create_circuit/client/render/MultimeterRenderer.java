package com.cem.create_circuit.client.render;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.Reg;
import com.cem.create_circuit.item.MultimeterItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModel;
import com.simibubi.create.foundation.item.render.CustomRenderedItemModelRenderer;
import com.simibubi.create.foundation.item.render.PartialItemModelRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** The Multimeter in the hand: the dial points at the mode, the needle keeps the last value, the red probe is gone while it measures. */
public final class MultimeterRenderer extends CustomRenderedItemModelRenderer {

    private static final PartialModel DIAL = model("dial_pole"), RED = model("red_probe"), BLACK = model("black_probe"), NEEDLE = model("needle_pole"), FACE = model("face");
    /** Around these points of the model, in sixteenths from its middle. */
    private static final float DIAL_Y = -5.5f, NEEDLE_Y = 3.5f, RANGE_X = 4.4f, RANGE_Y = 3.4f, RANGE_Z = 2.1f, RANGE_WIDTH = 3f, LETTER = 0.17f;

    /** The needle in the player's own hand swings to its value. */
    private static float swing, speed;
    private static long last;

    private static PartialModel model(String id) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "block/multimeter_" + id));
    }

    /** Partial models have to exist before the game loads its models. */
    static void loadModels() {
    }

    @Override
    protected void render(ItemStack stack, CustomRenderedItemModel model, PartialItemModelRenderer renderer, ItemDisplayContext context,
                          PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        renderer.render(model.getOriginalModel(), light);
        renderer.render(FACE.get(), light);
        renderer.render(BLACK.get(), light);
        if (!stack.has(Reg.WIRE_START.get())) {
            renderer.render(RED.get(), light);
        }
        MultimeterItem.Mode mode = MultimeterItem.mode(stack);
        turned(renderer, DIAL, pose, DIAL_Y, switch (mode) {
            case VOLTS -> 45;
            case AMPS -> -45;
            case OHMS -> 135;
            case AUTO -> -135;
        }, light);
        float needle = stack.getOrDefault(Reg.METER_NEEDLE.get(), 0f);
        turned(renderer, NEEDLE, pose, NEEDLE_Y, 50 - 100 * (context.firstPerson() ? swing(needle) : needle), light);

        String text = stack.getOrDefault(Reg.METER_SCREEN.get(), switch (mode) {
            case VOLTS -> "V";
            case AMPS -> "A";
            case OHMS -> "Ω";
            case AUTO -> "";
        });
        Font font = Minecraft.getInstance().font;
        int width = font.width(text) - 1;
        float scale = Math.min(LETTER, RANGE_WIDTH / Math.max(1, width)) / 16;
        pose.pushPose();
        pose.translate(RANGE_X / 16, RANGE_Y / 16, RANGE_Z / 16);
        pose.scale(scale, -scale, scale);
        font.drawInBatch(text, -width / 2f, -3.5f, 0xFF1E2A18, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, light);
        pose.popPose();
    }

    private static void turned(PartialItemModelRenderer renderer, PartialModel part, PoseStack pose, float y, float degrees, int light) {
        pose.pushPose();
        pose.translate(0, y / 16, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(degrees));
        pose.translate(0, -y / 16, 0);
        renderer.render(part.get(), light);
        pose.popPose();
    }

    /** A spring with some damping: it overshoots once and settles within a second. */
    private static float swing(float target) {
        long now = Util.getMillis();
        float left = Math.min(now - last, 100) / 1000f;
        last = now;
        for (; left > 0; left -= 0.005f) {
            float step = Math.min(left, 0.005f);
            speed += ((target - swing) * 160 - speed * 13) * step;
            swing = Math.clamp(swing + speed * step, -0.08f, 1.08f);
        }
        return swing;
    }
}
