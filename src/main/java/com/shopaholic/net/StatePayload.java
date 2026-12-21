package com.shopaholic.net;

import java.util.List;

import com.shopaholic.ShopaholicMod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Сервер -> клиент: баланс, заказы, коллекции. page >= 0 - открыть телефон на этой странице. */
public record StatePayload(int balance, int orders, List<Integer> collected, int page) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<StatePayload> TYPE =
            new CustomPacketPayload.Type<>(ShopaholicMod.id("state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StatePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, StatePayload::balance,
            ByteBufCodecs.INT, StatePayload::orders,
            ByteBufCodecs.INT.apply(ByteBufCodecs.list()), StatePayload::collected,
            ByteBufCodecs.INT, StatePayload::page,
            StatePayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
