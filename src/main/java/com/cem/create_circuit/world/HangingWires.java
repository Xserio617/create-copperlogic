package com.cem.create_circuit.world;

import com.cem.create_circuit.CreateCircuit;
import com.cem.create_circuit.logic.PowerMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Where wires hang in the world: which one a player points at, and who touches a bare one. */
public final class HangingWires {

    public static final ResourceKey<DamageType> SHOCK = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(CreateCircuit.MOD_ID, "shock"));

    /** Ticks between two shocks, as long as an entity cannot be hurt again. */
    static final int SHOCK_INTERVAL = 10;
    /** How far beside a wire a player may point. */
    private static final double AIM = 0.12;
    /** Half as thick as a bare wire looks, with a little air for the spark. */
    private static final double TOUCH = 0.06;
    /** The longest line, in chunks. */
    private static final int CHUNKS = 5;

    /** A wire, seen from the end that owns it. */
    public record Hit(BlockEntity be, Ports.Link link, Vec3 at) {
    }

    private HangingWires() {
    }

    /** Points along a hanging wire. */
    public static Vec3[] path(Vec3 a, Vec3 b) {
        double length = a.distanceTo(b), sag = Ports.sag(length);
        Vec3[] path = new Vec3[Mth.clamp((int) (length * 2), 4, 48) + 1];
        for (int i = 0; i < path.length; i++) {
            double t = (double) i / (path.length - 1);
            path[i] = a.lerp(b, t).subtract(0, sag * 4 * t * (1 - t), 0);
        }
        return path;
    }

    /** Points along a wire in the world, or null while its other end is not loaded. */
    public static Vec3[] path(BlockEntity be, Ports.Link link) {
        BlockEntity far = be.getLevel().getBlockEntity(be.getBlockPos().offset(link.offset));
        return far instanceof Electric ? path(Ports.end(be, link.from), Ports.end(far, link.to)) : null;
    }

    /** The wire a player points at, or null. A block in front of it hides it. */
    public static Hit aimed(Player player) {
        double reach = player.blockInteractionRange();
        Vec3 eye = player.getEyePosition();
        // wires end inside the terminal, so look a little into the block
        Vec3 end = eye.add(player.getViewVector(1).scale(Math.min(reach, player.pick(reach, 1, false).getLocation().distanceTo(eye) + 0.15)));
        Level level = player.level();
        int cx = SectionPos.blockToSectionCoord(eye.x), cz = SectionPos.blockToSectionCoord(eye.z);
        AABB near = new AABB(eye, end).inflate(AIM);
        Hit best = null;
        for (int x = cx - CHUNKS; x <= cx + CHUNKS; x++) {
            for (int z = cz - CHUNKS; z <= cz + CHUNKS; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (!(be instanceof Electric e)) {
                        continue;
                    }
                    for (Ports.Link link : e.ports().links()) {
                        Vec3 at = link.owned() ? crossing(be, link, eye, end, near) : null;
                        if (at != null && (best == null || at.distanceToSqr(eye) < best.at.distanceToSqr(eye))) {
                            best = new Hit(be, link, at);
                        }
                    }
                }
            }
        }
        return best;
    }

    private static Vec3 crossing(BlockEntity be, Ports.Link link, Vec3 eye, Vec3 end, AABB near) {
        Vec3[] path = path(be, link);
        Vec3 best = null;
        double beside = AIM * AIM;
        for (int i = 1; path != null && i < path.length; i++) {
            if (near.intersects(path[i - 1], path[i])) {
                Vec3[] closest = closest(eye, end, path[i - 1], path[i]);
                double now = closest[0].distanceToSqr(closest[1]);
                if (now < beside) {
                    beside = now;
                    best = closest[0];
                }
            }
        }
        return best;
    }

    /** The two points where the lines a-b and c-d come closest to each other. */
    static Vec3[] closest(Vec3 a, Vec3 b, Vec3 c, Vec3 d) {
        Vec3 u = b.subtract(a), v = d.subtract(c), w = a.subtract(c);
        double uu = u.lengthSqr(), uv = u.dot(v), vv = v.lengthSqr(), uw = u.dot(w), vw = v.dot(w);
        double across = uu * vv - uv * uv;
        double s = across < 1e-9 ? 0 : Mth.clamp((uv * vw - vv * uw) / across, 0, 1);
        double t = vv < 1e-9 ? 0 : Mth.clamp((uv * s + vw) / vv, 0, 1);
        s = uu < 1e-9 ? 0 : Mth.clamp((uv * t - uw) / uu, 0, 1);
        return new Vec3[]{a.add(u.scale(s)), c.add(v.scale(t))};
    }

    /** Hurts everyone who touches this bare wire. */
    static void shock(ServerLevel level, BlockEntity be, Ports.Link link, double volts) {
        float damage = (float) PowerMath.shock(volts);
        Vec3[] path = damage > 0 ? path(be, link) : null;
        if (path == null) {
            return;
        }
        AABB around = new AABB(path[0], path[path.length - 1]).expandTowards(0, -Ports.sag(path[0].distanceTo(path[path.length - 1])), 0).inflate(TOUCH);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, around, EntitySelector.NO_CREATIVE_OR_SPECTATOR)) {
            Vec3 at = touching(entity.getBoundingBox().inflate(TOUCH), path);
            if (at != null && entity.hurt(level.damageSources().source(SHOCK), damage)) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 8, 0.1, 0.1, 0.1, 0.2);
                level.playSound(null, BlockPos.containing(at), SoundEvents.FIRE_EXTINGUISH, entity.getSoundSource(), 0.3f, 2);
            }
        }
    }

    private static Vec3 touching(AABB box, Vec3[] path) {
        for (int i = 1; i < path.length; i++) {
            if (box.contains(path[i])) {
                return path[i];
            }
            Vec3 in = box.clip(path[i - 1], path[i]).orElse(null);
            if (in != null) {
                return in;
            }
        }
        return null;
    }
}
