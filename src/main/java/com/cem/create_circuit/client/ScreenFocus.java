package com.cem.create_circuit.client;

import com.cem.create_circuit.world.ScreenBlock;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Brings the view in front of a Screen while the keyboard window is open. Only the camera moves; the
 * player stays and keeps looking where they looked.
 */
public final class ScreenFocus {

    private static final float MILLIS = 350;
    /** How much of the free picture a screen fills, and the height the keyboard window needs. */
    private static final double FILL = 0.85;
    private static final int WINDOW = 92;

    private static Vec3 middle;
    private static Direction front = Direction.NORTH;
    private static double width;
    private static double height;
    private static boolean on;
    private static long since;
    /** Where the last change began, 0 to 1. */
    private static float from;

    private ScreenFocus() {
    }

    /** Looks at the joined screen with this upper left block. */
    public static void start(BlockPos screen) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getBlockEntity(screen) instanceof ScreenBlock.Entity e)) {
            return;
        }
        float before = raw();
        middle = e.middle();
        front = e.getBlockState().getValue(ScreenBlock.FACING);
        width = e.columns();
        height = e.rows();
        turn(true, before);
    }

    public static void stop() {
        if (on) {
            turn(false, raw());
        }
    }

    public static void clear() {
        on = false;
        middle = null;
    }

    private static void turn(boolean to, float before) {
        from = before;
        since = Util.getMillis();
        on = to;
    }

    private static float raw() {
        float gone = (Util.getMillis() - since) / MILLIS;
        return middle == null ? 0 : Mth.clamp(on ? from + gone : from - gone, 0, 1);
    }

    /** The place from which the screen fills the picture above the keyboard window. */
    private static Vec3 place(Minecraft mc) {
        var window = mc.getWindow();
        double free = Math.max(0.4, 1 - WINDOW / (double) window.getGuiScaledHeight());
        double aspect = window.getWidth() / (double) Math.max(1, window.getHeight());
        double half = Math.tan(Math.toRadians(mc.options.fov().get() / 2.0));
        double far = Math.max(height / free, width / aspect) / 2 / half / FILL;
        // a little lower than the screen, so it stands in the middle of the free part, but not in the floor
        double low = Math.min((1 - free) * half * far, height / 2 - 0.2);
        Vec3 out = Vec3.atLowerCornerOf(front.getNormal());
        Vec3 glass = middle.add(out.scale(0.05));
        Vec3 place = middle.add(out.scale(far)).add(0, -low, 0);
        HitResult wall = mc.level.clip(new ClipContext(glass, place, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
        return wall.getType() == HitResult.Type.MISS ? place : wall.getLocation().lerp(glass, 0.15);
    }

    /** Where the camera is right now, or null while nobody types. */
    public static View view(Camera camera) {
        Minecraft mc = Minecraft.getInstance();
        float t = raw();
        if (t == 0 || mc.level == null || mc.player == null) {
            return null;
        }
        t = t * t * (3 - 2 * t);
        return new View(camera.getPosition().lerp(place(mc), t), Mth.rotLerp(t, camera.getYRot(), front.getOpposite().toYRot()),
                Mth.lerp(t, camera.getXRot(), 0), Mth.lerp(t, camera.getRoll(), 0));
    }

    public record View(Vec3 position, float yaw, float pitch, float roll) {
    }
}
