package com.cem.create_circuit.client.sound;

import com.cem.create_circuit.Reg;
import com.cem.create_circuit.client.ClientConfig;
import com.cem.create_circuit.world.DynamoBlock;
import com.cem.create_circuit.world.ElectricDeployerBlock;
import com.cem.create_circuit.world.ElectricMachine;
import com.cem.create_circuit.world.ElectricMixerBlock;
import com.cem.create_circuit.world.ElectricMotorBlock;
import com.cem.create_circuit.world.ElectricSawBlock;
import com.cem.create_circuit.world.GeneratorEntity;
import com.cem.create_circuit.world.HydraulicPressBlock;
import com.cem.create_circuit.world.RingGeneratorBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Gives every running machine near the player its own loop. Only the nearest ones sound, so a big hall stays bearable. */
public final class MachineSounds {

    private static final int EVERY = 5, CHUNKS = 3, MOST = 12;
    private static final Map<BlockPos, MachineLoop> LOOPS = new HashMap<>();

    /**
     * What a machine sounds like right now.
     *
     * @param speed 0 at rest, 1 at 256 RPM
     * @param load  how hard it works, 0..1
     * @param tune  changes the pitch for the size of the machine
     * @param gain  quieter loops leave room for the strokes of the machine
     */
    record Voice(SoundEvent sound, float speed, float load, float tune, float gain) {
        Voice(SoundEvent sound, float speed, float load, float tune) {
            this(sound, speed, load, tune, 1);
        }
    }

    private MachineSounds() {
    }

    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            LOOPS.clear();
            return;
        }
        if (mc.isPaused() || mc.level.getGameTime() % EVERY != 0) {
            return;
        }
        LOOPS.values().removeIf(MachineLoop::isStopped);
        if (ClientConfig.MACHINE_VOLUME.get() <= 0) {
            return;
        }

        Vec3 ear = mc.gameRenderer.getMainCamera().getPosition();
        ChunkPos center = new ChunkPos(BlockPos.containing(ear));
        List<BlockEntity> running = new ArrayList<>();
        for (int x = -CHUNKS; x <= CHUNKS; x++) {
            for (int z = -CHUNKS; z <= CHUNKS; z++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunkNow(center.x + x, center.z + z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    Voice voice = voice(be);
                    if (voice != null && voice.speed > 0) {
                        running.add(be);
                    }
                }
            }
        }
        running.sort(Comparator.comparingDouble(be -> be.getBlockPos().distToCenterSqr(ear)));
        List<BlockEntity> near = running.subList(0, Math.min(MOST, running.size()));
        for (BlockEntity be : near) {
            MachineLoop loop = LOOPS.get(be.getBlockPos());
            if (loop == null || !loop.belongsTo(be)) {
                loop = new MachineLoop(be, voice(be));
                LOOPS.put(be.getBlockPos().immutable(), loop);
                mc.getSoundManager().play(loop);
            }
            loop.keep();
        }
    }

    static Voice voice(BlockEntity be) {
        return switch (be) {
            case ElectricMotorBlock.Entity motor ->
                    new Voice(Reg.SOUND_MOTOR.get(), Math.abs(motor.getGeneratedSpeed()) / 256, motor.powerWatts() / 400f, 1);
            case RingGeneratorBlock.Entity ring -> {
                boolean utility = ring.getBlockState().is(Reg.UTILITY_GENERATOR.get());
                yield new Voice(Reg.SOUND_LARGE_GENERATOR.get(), Math.abs(ring.getSpeed()) / 256, ring.powerWatts() / (utility ? 20_000f : 4000f), utility ? 0.8f : 1);
            }
            case GeneratorEntity generator ->
                    new Voice(Reg.SOUND_GENERATOR.get(), Math.abs(generator.getSpeed()) / 256, generator.powerWatts() / 600f, 1);
            case DynamoBlock.Entity dynamo -> new Voice(Reg.SOUND_GENERATOR.get(), Math.abs(dynamo.getSpeed()) / 256, dynamo.output() / 64f, 1.25f);
            case ElectricMachine machine -> {
                SoundEvent sound = switch (be) {
                    case ElectricSawBlock.Entity saw -> Reg.SOUND_SAW.get();
                    case HydraulicPressBlock.Entity press -> Reg.SOUND_PUMP.get();
                    case ElectricMixerBlock.Entity mixer -> Reg.SOUND_GEARBOX.get();
                    case ElectricDeployerBlock.Entity deployer -> Reg.SOUND_ARM.get();
                    default -> Reg.SOUND_MOTOR.get();
                };
                yield new Voice(sound, Math.abs(machine.drive().rpm()) / 256f, machine.busy() ? 1 : 0, 1, be instanceof HydraulicPressBlock.Entity ? 0.4f : 1);
            }
            default -> null;
        };
    }
}
