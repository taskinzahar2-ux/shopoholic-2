package com.shopaholic;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

public final class Msg {
    private Msg() {}

    public static void say(Player p, String text, ChatFormatting color) {
        p.displayClientMessage(Component.literal(text).withStyle(color), false);
    }

    public static void bar(Player p, String text, ChatFormatting color) {
        p.displayClientMessage(Component.literal(text).withStyle(color), true);
    }

    public static void sound(Player p, SoundEvent event, float pitch) {
        p.level().playSound(null, p.blockPosition(), event, SoundSource.PLAYERS, 1.0f, pitch);
    }
}
