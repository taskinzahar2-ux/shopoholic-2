package com.shopaholic;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Баланс игрока (хранится вместе с данными игрока) и вспомогательные методы. */
public final class Coins {
    private Coins() {}

    public static final int START_BALANCE = 300;

    public static final AttachmentType<Integer> BALANCE = AttachmentRegistry.<Integer>builder()
            .persistent(Codec.INT)
            .copyOnDeath()
            .initializer(() -> START_BALANCE)
            .buildAndRegister(ShopaholicMod.id("balance"));

    public static final AttachmentType<Boolean> GOT_PHONE = AttachmentRegistry.<Boolean>builder()
            .persistent(Codec.BOOL)
            .copyOnDeath()
            .initializer(() -> false)
            .buildAndRegister(ShopaholicMod.id("got_phone"));

    public static void init() {
    }

    public static int balance(Player player) {
        return player.getAttachedOrCreate(BALANCE);
    }

    public static void add(Player player, int amount) {
        player.setAttached(BALANCE, balance(player) + amount);
    }

    public static boolean spend(Player player, int amount) {
        int b = balance(player);
        if (b < amount) {
            return false;
        }
        player.setAttached(BALANCE, b - amount);
        return true;
    }

    public static void giveItem(Player player, ItemStack stack) {
        player.getInventory().add(stack);
        if (!stack.isEmpty()) {
            player.drop(stack, false);
        }
    }

    public static void broadcast(ServerPlayer from, Component message) {
        MinecraftServer server = from.getServer();
        if (server != null) {
            server.getPlayerList().broadcastSystemMessage(message, false);
        }
    }
}
