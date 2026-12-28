package com.evandev.under_the_weather.weather;

import com.evandev.under_the_weather.Constants;
import com.evandev.under_the_weather.config.ModConfig;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
//? if <26.1 {
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.storage.ServerLevelData;
//?} else {
/*import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.saveddata.WeatherData;
*///?}
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

public class SkyData extends SavedData {
    private static final int RAIN_LEAD_TICKS = 2400;
    private static final int MIST_DAWN = 22500;
    private static final int MIST_CLEAR_TICKS = 5000;
    private static final int MIN_FOG_TICKS = 6000;
    private static final int MAX_FOG_TICKS = 18000;
    private static final float FOG_CHANCE = 0.06F;
    private static final float FOG_CHANCE_AFTER_RAIN = 0.35F;
    private static final long NO_DAY = Long.MIN_VALUE;

    private static final Codec<SkyData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            CloudCover.CODEC.fieldOf("cover").forGetter(data -> data.cover),
            Codec.INT.fieldOf("ticks_left").forGetter(data -> data.ticksLeft),
            Codec.BOOL.fieldOf("commanded").forGetter(data -> data.commanded),
            Codec.BOOL.fieldOf("stormy").forGetter(data -> data.stormy),
            Codec.INT.fieldOf("fog_ticks").forGetter(data -> data.fogTicks),
            Codec.BOOL.fieldOf("mist").forGetter(data -> data.mist),
            Codec.BOOL.fieldOf("rained_tonight").forGetter(data -> data.rainedTonight),
            Codec.LONG.optionalFieldOf("mist_day", NO_DAY).forGetter(data -> data.mistDay)
    ).apply(instance, SkyData::new));

    //? if >=26.1
    //private static final SavedDataType<SkyData> TYPE = new SavedDataType<>(Constants.id("sky"), SkyData::new, CODEC, null);

    private CloudCover cover = CloudCover.PARTLY_CLOUDY;
    private int ticksLeft = -1;
    private boolean commanded;
    private boolean stormy;
    private int fogTicks;
    private boolean mist;
    private boolean rainedTonight;
    private long mistDay = NO_DAY;

    private SkyData() {
    }

    private SkyData(CloudCover cover, int ticksLeft, boolean commanded, boolean stormy, int fogTicks, boolean mist, boolean rainedTonight, long mistDay) {
        this.cover = cover;
        this.ticksLeft = ticksLeft;
        this.commanded = commanded;
        this.stormy = stormy;
        this.fogTicks = fogTicks;
        this.mist = mist;
        this.rainedTonight = rainedTonight;
        this.mistDay = mistDay;
    }

    public static SkyData get(ServerLevel overworld) {
        //? if >=26.1 {
        //return overworld.getDataStorage().computeIfAbsent(TYPE);
        //?} else
        return overworld.getDataStorage().computeIfAbsent(new SavedData.Factory<>(SkyData::new, SkyData::load, null), Constants.MOD_ID);
    }

    public static int sampleFogDuration(ServerLevel level) {
        return level.getRandom().nextIntBetweenInclusive(MIN_FOG_TICKS, MAX_FOG_TICKS);
    }

    public void tick(ServerLevel level) {
        ModConfig config = ModConfig.get();
        boolean cycle = weatherCycles(level);
        boolean raining = isRaining(level);
        if (config.fogWeather) tickMist(level, raining);
        else clearFog(level);
        if (!config.cloudCover && cover != CloudCover.PARTLY_CLOUDY) change(level, CloudCover.PARTLY_CLOUDY, -1, false);
        if (ticksLeft < 0) ticksLeft = cover.sampleDuration(level.getRandom());

        if (raining || cycle && !commanded && ticksUntilRain(level) <= RAIN_LEAD_TICKS) {
            stormy = true;
            setFog(level, 0, false);
            change(level, CloudCover.CLOUDY, ticksLeft, false);
            return;
        }
        if (stormy) {
            stormy = false;
            commanded = false;
            change(level, CloudCover.PARTLY_CLOUDY, CloudCover.PARTLY_CLOUDY.sampleDuration(level.getRandom()), false);
            if (cycle) rollFog(level, FOG_CHANCE_AFTER_RAIN);
            return;
        }
        if (fogTicks > 0) {
            setDirty();
            if (--fogTicks > 0) return;
            send(level, false);
        }
        if (!cycle) return;

        if (--ticksLeft <= 0) {
            commanded = false;
            CloudCover next = cover.next(level.getRandom());
            change(level, next, next.sampleDuration(level.getRandom()), false);
            rollFog(level, FOG_CHANCE);
        }
        setDirty();
    }

    public void commandCover(ServerLevel level, CloudCover cover, int duration) {
        commanded = true;
        stormy = false;
        setFog(level, 0, false);
        change(level, cover, duration, true);
    }

    public void commandFog(ServerLevel level, int duration) {
        commanded = true;
        stormy = false;
        setFog(level, duration, true);
    }

    public void onVanillaCommand(ServerLevel level) {
        setFog(level, 0, false);
        send(level, true);
    }

    public void sendTo(ServerPlayer player) {
        payload(false).send(player);
    }

    private SkyPayload payload(boolean fast) {
        boolean enabled = ModConfig.get().fogWeather;
        return new SkyPayload(cover, enabled && fogTicks > 0, enabled && mist, fast);
    }

    private void send(ServerLevel level, boolean fast) {
        SkyPayload payload = payload(fast);
        level.getServer().getPlayerList().getPlayers().forEach(payload::send);
    }

    private void rollFog(ServerLevel level, float chance) {
        if (ModConfig.get().fogWeather && fogTicks <= 0 && level.getRandom().nextFloat() < chance) setFog(level, sampleFogDuration(level), false);
    }

    private void setFog(ServerLevel level, int ticks, boolean fast) {
        boolean was = fogTicks > 0;
        if (!was && ticks == 0) return;
        fogTicks = ticks;
        setDirty();
        if (ticks > 0) change(level, CloudCover.CLEAR, ticks, false);
        if (was != ticks > 0 || fast) send(level, fast);
    }

    private void clearFog(ServerLevel level) {
        if (fogTicks == 0 && !mist) return;
        fogTicks = 0;
        mist = false;
        setDirty();
        send(level, false);
    }

    private void tickMist(ServerLevel level, boolean raining) {
        long time = LevelTime.total(level);
        long timeOfDay = Math.floorMod(time, (long) LevelTime.DAY);
        if (raining && timeOfDay >= LevelTime.DAY / 2 && timeOfDay < MIST_DAWN) rainedTonight = true;
        long day = Math.floorDiv(time + LevelTime.DAY - MIST_DAWN, (long) LevelTime.DAY);
        if (day == mistDay) return;
        boolean first = mistDay == NO_DAY;
        mistDay = day;
        boolean next = !first && (rainedTonight || level.getRandom().nextInt(3) == 0);
        rainedTonight = false;
        setDirty();
        if (next && !raining) change(level, CloudCover.CLEAR, MIST_CLEAR_TICKS, false);
        if (next != mist) {
            mist = next;
            send(level, false);
        }
    }

    private void change(ServerLevel level, CloudCover next, int duration, boolean fast) {
        if (!ModConfig.get().cloudCover) next = CloudCover.PARTLY_CLOUDY;
        boolean changed = next != cover;
        cover = next;
        ticksLeft = duration;
        setDirty();
        if (changed || fast) send(level, fast);
    }

    private static boolean weatherCycles(ServerLevel level) {
        //? if >=26.1 {
        //return level.getGameRules().get(GameRules.ADVANCE_WEATHER);
        //?} else
        return level.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE);
    }

    private static boolean isRaining(ServerLevel level) {
        //? if >=26.1 {
        //return level.getServer().getWeatherData().isRaining();
        //?} else
        return level.getLevelData().isRaining();
    }

    private static int ticksUntilRain(ServerLevel level) {
        //? if >=26.1 {
        //WeatherData data = level.getServer().getWeatherData();
        //?} else
        ServerLevelData data = (ServerLevelData) level.getLevelData();
        if (data.getClearWeatherTime() > 0) return data.getClearWeatherTime() + 1;
        return data.getRainTime() > 0 ? data.getRainTime() : Integer.MAX_VALUE;
    }

    //? if <26.1 {
    private static SkyData load(CompoundTag tag, HolderLookup.@Nullable Provider registries) {
        return CODEC.parse(NbtOps.INSTANCE, tag).resultOrPartial(Constants.LOG::error).orElseGet(SkyData::new);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        return CODEC.encodeStart(NbtOps.INSTANCE, this).resultOrPartial(Constants.LOG::error).map(saved -> tag.merge((CompoundTag) saved)).orElse(tag);
    }
    //?}
}
