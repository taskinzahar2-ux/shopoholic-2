package com.shopaholic.net;

import com.shopaholic.ShopaholicMod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Клиент -> сервер: действие в телефоне. */
public record ActionPayload(int action, int a, int b, int c) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ActionPayload> TYPE =
            new CustomPacketPayload.Type<>(ShopaholicMod.id("action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, ActionPayload::action,
            ByteBufCodecs.INT, ActionPayload::a,
            ByteBufCodecs.INT, ActionPayload::b,
            ByteBufCodecs.INT, ActionPayload::c,
            ActionPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
