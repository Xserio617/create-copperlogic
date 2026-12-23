package com.cem.create_circuit.world;

import com.cem.create_circuit.logic.Design;
import com.cem.create_circuit.logic.DesignSource;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Item component: which design a board carries. The design itself lives in the {@link DesignLibrary};
 * name, size and cost are copied so tooltips and recipes work without it.
 */
public record CircuitRef(String id, String name, int parts, int cost) {

    public static final Codec<CircuitRef> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("id").forGetter(CircuitRef::id),
            Codec.STRING.optionalFieldOf("name", "").forGetter(CircuitRef::name),
            Codec.INT.optionalFieldOf("parts", 0).forGetter(CircuitRef::parts),
            Codec.INT.optionalFieldOf("cost", 0).forGetter(CircuitRef::cost)).apply(i, CircuitRef::new));

    public static final StreamCodec<ByteBuf, CircuitRef> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, CircuitRef::id,
            ByteBufCodecs.STRING_UTF8, CircuitRef::name,
            ByteBufCodecs.VAR_INT, CircuitRef::parts,
            ByteBufCodecs.VAR_INT, CircuitRef::cost,
            CircuitRef::new);

    public static CircuitRef of(String id, Design design, DesignSource source) {
        return new CircuitRef(id, design.name, design.parts.size(), design.cost(source));
    }

    /** Component kit a board needs: 0 basic, 1 logic, 2 advanced. */
    public int tier() {
        return cost <= 64 ? 0 : cost <= 500 ? 1 : 2;
    }
}
