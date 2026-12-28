package com.evandev.under_the_weather.weather;

import com.evandev.under_the_weather.Constants;
//? if fabric
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
//? if neoforge
//import net.neoforged.neoforge.network.PacketDistributor;

public record SkyPayload(CloudCover cover, boolean fog, boolean mist, boolean fast) implements CustomPacketPayload {
    public static final Type<SkyPayload> TYPE = new Type<>(Constants.id("sky"));
    public static final StreamCodec<FriendlyByteBuf, SkyPayload> CODEC = StreamCodec.composite(
            CloudCover.STREAM_CODEC, SkyPayload::cover,
            ByteBufCodecs.BOOL, SkyPayload::fog,
            ByteBufCodecs.BOOL, SkyPayload::mist,
            ByteBufCodecs.BOOL, SkyPayload::fast,
            SkyPayload::new);

    public void send(ServerPlayer player) {
        //? if fabric {
        if (ServerPlayNetworking.canSend(player, TYPE)) ServerPlayNetworking.send(player, this);
        //?} else
        //if (player.connection.hasChannel(TYPE)) PacketDistributor.sendToPlayer(player, this);
    }

    @Override
    public Type<SkyPayload> type() {
        return TYPE;
    }
}
