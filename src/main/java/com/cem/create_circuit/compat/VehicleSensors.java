package com.cem.create_circuit.compat;

import com.cem.create_circuit.CreateCircuit;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class VehicleSensors {
    private static final String HOME = "dev.simulated_team.simulated.content.blocks.";
    private static final Map<String, MethodHandle> GETTERS = new ConcurrentHashMap<>();
    private static boolean failed;

    private VehicleSensors() {
    }

    static int read(BlockEntity be) {
        if (be == null || !be.getClass().getName().startsWith(HOME)) {
            return -1;
        }
        try {
            return switch (be.getClass().getSimpleName()) {
                case "AltitudeSensorBlockEntity" -> clip(get(be, "getWorldHeight"));
                case "VelocitySensorBlockEntity" -> clip(Math.abs(get(be, "getAdjustedVelocity")));
                case "GimbalSensorBlockEntity" -> clip(Math.toDegrees(Math.max(Math.abs(get(be, "getXAngle")), Math.abs(get(be, "getZAngle")))));
                case "OpticalSensorBlockEntity" -> {
                    double blocks = get(be, "getHitBlockDistance");
                    yield blocks >= get(be, "getRaycastLength") ? 255 : clip(blocks);
                }
                case "LaserSensorBlockEntity" -> clip(get(be, "closestHitDistance"));
                case "NavTableBlockEntity" -> clip(get(be, "distanceToTarget"));
                default -> -1;
            };
        } catch (Throwable e) {
            if (!failed) {
                failed = true;
                CreateCircuit.LOGGER.warn("Boards cannot read {}, this version of Create: Aeronautics is unknown", be.getClass().getSimpleName(), e);
            }
            return -1;
        }
    }

    private static double get(BlockEntity be, String name) throws Throwable {
        String key = be.getClass().getName() + name;
        MethodHandle getter = GETTERS.get(key);
        if (getter == null) {
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            getter = (name.startsWith("closest") ? lookup.unreflectGetter(be.getClass().getField(name)) : lookup.unreflect(be.getClass().getMethod(name)))
                    .asType(MethodType.methodType(double.class, BlockEntity.class));
            GETTERS.put(key, getter);
        }
        return (double) getter.invokeExact(be);
    }

    private static int clip(double v) {
        return (int) Math.clamp(Math.round(v), 0, 255);
    }
}
