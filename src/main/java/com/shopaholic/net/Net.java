package com.shopaholic.net;

import com.shopaholic.PhoneServer;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class Net {
    private Net() {}

    // действия клиента
    public static final int A_BUY_CASE = 1;
    public static final int A_BUY_GADGET = 2;
    public static final int A_SELL = 3;
    public static final int A_SPIN = 4;
    public static final int A_FLIP = 5;
    public static final int A_OPEN_CRATE = 6;
    public static final int A_SYNC = 7;

    // ответы сервера
    public static final int R_CASE_SCREEN = 0;
    public static final int R_SLOT = 1;
    public static final int R_FLIP = 2;
    public static final int R_CASE_RESULT = 3;
    public static final int R_REJECT = 4;

    public static void registerCommon() {
        PayloadTypeRegistry.playC2S().register(ActionPayload.TYPE, ActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(StatePayload.TYPE, StatePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ResultPayload.TYPE, ResultPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE,
                (payload, context) -> PhoneServer.handle(context.player(), payload));
    }
}
