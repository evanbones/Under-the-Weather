package com.evandev.under_the_weather.weather;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;

public enum CloudCover implements StringRepresentable {
    CLEAR("clear", 6000, 18000),
    MOSTLY_CLEAR("mostly_clear", 6000, 18000),
    PARTLY_CLOUDY("partly_cloudy", 12000, 24000),
    CLOUDY("cloudy", 6000, 18000);

    public static final Codec<CloudCover> CODEC = StringRepresentable.fromEnum(CloudCover::values);
    public static final StreamCodec<ByteBuf, CloudCover> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(Enum::ordinal, values(), ByIdMap.OutOfBoundsStrategy.CLAMP), Enum::ordinal);

    private final String name;
    private final int minDuration;
    private final int maxDuration;

    CloudCover(String name, int minDuration, int maxDuration) {
        this.name = name;
        this.minDuration = minDuration;
        this.maxDuration = maxDuration;
    }

    public int sampleDuration(RandomSource random) {
        return random.nextIntBetweenInclusive(minDuration, maxDuration);
    }

    public CloudCover next(RandomSource random) {
        return switch (this) {
            case CLEAR -> MOSTLY_CLEAR;
            case MOSTLY_CLEAR -> random.nextBoolean() ? CLEAR : PARTLY_CLOUDY;
            case PARTLY_CLOUDY -> random.nextBoolean() ? MOSTLY_CLEAR : CLOUDY;
            case CLOUDY -> PARTLY_CLOUDY;
        };
    }

    public float overcast() {
        return this == CLOUDY ? 1.0F : 0.0F;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
