package com.shopaholic;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public class ShopaholicMod implements ModInitializer {
    public static final String MOD_ID = "shopaholic";

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        Coins.init();
        ModItems.init();
        ModBlocks.init();

        // Анимации в окнах: тикаем открытые интерфейсы
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (p.containerMenu instanceof GuiMenu menu) {
                    menu.tick();
                }
            }
        });

        // Телефон выдаётся один раз при первом входе
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer p = handler.getPlayer();
            if (!p.getAttachedOrCreate(Coins.GOT_PHONE)) {
                Coins.giveItem(p, new ItemStack(ModItems.PHONE));
                p.setAttached(Coins.GOT_PHONE, true);
            }
        });

        CreativeModeTab tab = FabricItemGroup.builder()
                .icon(() -> new ItemStack(ModItems.PHONE))
                .title(Component.translatable("itemGroup.shopaholic"))
                .displayItems((params, output) -> {
                    output.accept(ModItems.PHONE);
                    output.accept(ModItems.KEY_APARTMENT);
                    output.accept(ModItems.KEY_STUDIO);
                    output.accept(ModItems.KEY_MANSION);
                    for (Gadget g : Gadget.values()) {
                        output.accept(ModItems.gadget(g));
                    }
                    output.accept(ModBlocks.SHOP);
                    output.accept(ModBlocks.SLOT_MACHINE);
                    output.accept(ModBlocks.COIN_FLIP);
                    output.accept(ModBlocks.BRONZE_CASE);
                    output.accept(ModBlocks.SILVER_CASE);
                    output.accept(ModBlocks.GOLD_CASE);
                })
                .build();

        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB,
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, id("main")), tab);
    }
}
