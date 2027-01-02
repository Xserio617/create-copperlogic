package com.cem.create_circuit.world;

import com.cem.create_circuit.logic.PrintSize;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record Print(String id, int width, int height) {

    public static final int WIDEST = 3 * PrintSize.LARGEST;

    public static final Codec<Print> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("id").forGetter(Print::id),
            Codec.intRange(1, WIDEST).fieldOf("width").forGetter(Print::width),
            Codec.intRange(1, WIDEST).fieldOf("height").forGetter(Print::height)).apply(i, Print::new));
    public static final StreamCodec<ByteBuf, Print> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(64), Print::id, ByteBufCodecs.VAR_INT, Print::width, ByteBufCodecs.VAR_INT, Print::height, Print::new);

    public Print {
        width = Math.clamp(width, 1, WIDEST);
        height = Math.clamp(height, 1, WIDEST);
    }
}
