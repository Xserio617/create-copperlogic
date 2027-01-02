package com.cem.create_circuit.world;

import com.cem.create_circuit.compat.CreateBridge;
import com.cem.create_circuit.compat.Sensors;
import com.cem.create_circuit.world.DashboardGaugeBlock.Source;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;

public final class GaugeHand {

    public interface Holder {
        List<GaugeHand> hands();

        Direction front();

        default void configure(int hand, int source, int channel, int max) {
            if (hand >= 0 && hand < hands().size()) {
                hands().get(hand).configure(source, channel, max);
                changed();
            }
        }

        default void listen(int hand, String frequency) {
            hands().get(hand).listen(frequency);
            changed();
        }

        default void measure() {
            boolean moved = false;
            for (GaugeHand h : hands()) {
                int now = h.measure();
                moved |= now != h.value;
                h.value = now;
            }
            if (moved) {
                changed();
            }
        }

        private void changed() {
            BlockEntity be = (BlockEntity) this;
            hands().forEach(h -> h.value = h.measure());
            be.setChanged();
            be.getLevel().sendBlockUpdated(be.getBlockPos(), be.getBlockState(), be.getBlockState(), Block.UPDATE_CLIENTS);
            be.getLevel().updateNeighbourForOutputSignal(be.getBlockPos(), be.getBlockState().getBlock());
        }
    }

    private final BlockEntity owner;
    private Source source;
    private int channel, max;
    private String frequency = "";

    private int value = -1;
    private CreateBridge.Receiver receiver;
    private float needle, before;

    <T extends BlockEntity & Holder> GaugeHand(T owner, Source source) {
        this.owner = owner;
        this.source = source;
        max = source.max;
    }

    public Source source() {
        return source;
    }

    public int channel() {
        return channel;
    }

    public int value() {
        return value;
    }

    public String frequency() {
        return frequency;
    }

    public int max() {
        return max;
    }

    void configure(int newSource, int newChannel, int newMax) {
        source = Source.of(newSource);
        channel = newChannel & BusNetwork.CHANNELS - 1;
        max = Math.clamp(newMax, 1, 255);
    }

    private void listen(String text) {
        frequency = text;
        source = Source.FREQUENCY;
        max = source.max;
        silence();
    }

    void show(Source what, int newMax, int now) {
        source = what;
        max = newMax;
        value = now;
    }

    private int measure() {
        if (source != Source.FREQUENCY) {
            silence();
        }
        Level level = owner.getLevel();
        return switch (source) {
            case CHANNEL -> BusNetwork.at(level, owner.getBlockPos()).read(level, channel);
            case FREQUENCY -> {
                if (frequency.isEmpty()) {
                    yield -1;
                }
                if (receiver == null) {
                    receiver = new CreateBridge.Receiver(owner, frequency);
                    receiver.connect();
                }
                yield receiver.received();
            }
            default -> touch(source);
        };
    }

    int touch(Source what) {
        Direction front = ((Holder) owner).front();
        return Sensors.read(owner.getLevel(), owner.getBlockPos().relative(front.getOpposite()), front, what.sensor.ordinal());
    }

    void silence() {
        if (receiver != null) {
            receiver.disconnect();
            receiver = null;
        }
    }

    public float share() {
        return Mth.clamp(value / (float) max, 0, 1);
    }

    int signal() {
        return value <= 0 ? 0 : Math.max(1, Math.round(share() * 15));
    }

    void move() {
        before = needle;
        needle += (share() - needle) * 0.125f;
    }

    public float needle(float partialTick) {
        return Mth.lerp(partialTick, before, needle);
    }

    public String text() {
        return value < 0 ? "-" : value + source.unit;
    }

    void save(CompoundTag tag) {
        tag.putInt("Source", source.ordinal());
        tag.putInt("Channel", channel);
        tag.putInt("Max", max);
        tag.putInt("Value", value);
        tag.putString("Frequency", frequency);
    }

    void load(CompoundTag tag) {
        if (tag.contains("Source")) {
            source = Source.of(tag.getInt("Source"));
            channel = tag.getInt("Channel") & BusNetwork.CHANNELS - 1;
            max = Math.clamp(tag.getInt("Max"), 1, 255);
            value = tag.getInt("Value");
            frequency = tag.getString("Frequency");
        }
    }
}
