package com.cem.create_circuit.compat;

import com.cem.create_circuit.CreateCircuit;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Airships and cars of Create: Aeronautics. Their blocks stay blocks and go on ticking, but they are kept in a far corner of the
 * level by Sable, which only shows them where the vessel is. Whoever wants to know a real place has to ask Sable for it.
 */
public final class Vessels {
    private static final MethodHandle PLACE = ModList.get().isLoaded("sable") ? find() : null;

    private Vessels() {
    }

    private static MethodHandle find() {
        try {
            Class<?> sable = Class.forName("dev.ryanhcode.sable.companion.SableCompanion");
            return MethodHandles.publicLookup().findVirtual(sable, "projectOutOfSubLevel", MethodType.methodType(Vec3.class, Level.class, Vec3.class))
                    .bindTo(sable.getField("INSTANCE").get(null)).asType(MethodType.methodType(Vec3.class, Level.class, Vec3.class));
        } catch (ReflectiveOperationException e) {
            CreateCircuit.LOGGER.warn("Boards on airships do not know where they are, this version of Sable is unknown", e);
            return null;
        }
    }

    /** Where a point of a block is in the world, also when the block is part of a vessel. */
    public static Vec3 place(Level level, Vec3 point) {
        if (PLACE == null || level == null) {
            return point;
        }
        try {
            return (Vec3) PLACE.invokeExact(level, point);
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    /** Whether that block is part of a vessel. */
    public static boolean aboard(Level level, Vec3 point) {
        return PLACE != null && place(level, point).distanceToSqr(point) > 1;
    }

    /** Which way a direction at that point of a block goes in the world. */
    public static Vec3 way(Level level, Vec3 point, Vec3 way) {
        // half a block at most, so that both ends belong to the same vessel
        return PLACE == null ? way : place(level, point.add(way.scale(0.25))).subtract(place(level, point)).normalize();
    }
}
