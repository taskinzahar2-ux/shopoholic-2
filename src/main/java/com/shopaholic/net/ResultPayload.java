package com.shopaholic.net;

import java.util.List;

import com.shopaholic.ShopaholicMod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/** Сервер -> клиент: результат игры/кейса для анимации. */
public record ResultPayload(int kind, List<Integer> data, ItemStack stack) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ResultPayload> TYPE =
            new CustomPacketPayload.Type<>(ShopaholicMod.id("result"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ResultPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, ResultPayload::kind,
            ByteBufCodecs.INT.apply(ByteBufCodecs.list()), ResultPayload::data,
            ItemStack.OPTIONAL_STREAM_CODEC, ResultPayload::stack,
            ResultPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
