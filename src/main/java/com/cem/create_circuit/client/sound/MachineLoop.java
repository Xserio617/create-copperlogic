package com.cem.create_circuit.client.sound;

import com.cem.create_circuit.client.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** The loop of one machine. It winds up and down slowly, as a heavy rotor does. */
final class MachineLoop extends AbstractTickableSoundInstance {

    /** Ticks without a call to {@link #keep} after which the loop fades out. */
    private static final int PATIENCE = 12;

    private final BlockEntity machine;
    private final float gain;
    private float speed, load;
    private int left = PATIENCE;

    MachineLoop(BlockEntity machine, MachineSounds.Voice voice) {
        super(voice.sound(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.machine = machine;
        gain = voice.gain();
        looping = true;
        delay = 0;
        volume = 0;
        Vec3 at = machine.getBlockPos().getCenter();
        x = at.x;
        y = at.y;
        z = at.z;
    }

    boolean belongsTo(BlockEntity be) {
        return machine == be;
    }

    /** The machine is still among the nearest. */
    void keep() {
        left = PATIENCE;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        left--;
        boolean gone = machine.isRemoved() || machine.getLevel() != Minecraft.getInstance().level;
        MachineSounds.Voice voice = gone || left < 0 ? null : MachineSounds.voice(machine);
        float wanted = voice == null ? 0 : Math.min(1, voice.speed());
        speed = Mth.approach(speed + (wanted - speed) * 0.06f, wanted, 0.004f);
        load += ((voice == null ? 0 : Mth.clamp(voice.load(), 0, 1)) - load) * 0.15f;
        if (gone || speed <= 0 && wanted == 0) {
            stop();
            return;
        }
        // heavy load pulls the pitch down a little and makes it louder
        float tune = voice == null ? 1 : voice.tune();
        pitch = (0.55f + 0.75f * Mth.sqrt(speed) - 0.06f * load) * tune;
        volume = Math.min(1, speed * 12) * (0.6f + 0.4f * Math.max(load, speed * 0.6f)) * gain * ClientConfig.MACHINE_VOLUME.get().floatValue();
    }
}
