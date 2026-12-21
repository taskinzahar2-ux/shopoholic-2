package com.shopaholic.client;

import com.shopaholic.net.ResultPayload;
import com.shopaholic.net.StatePayload;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class ShopaholicClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(StatePayload.TYPE,
                (payload, context) -> PhoneClient.onState(payload));
        ClientPlayNetworking.registerGlobalReceiver(ResultPayload.TYPE,
                (payload, context) -> PhoneClient.onResult(payload));
    }
}
