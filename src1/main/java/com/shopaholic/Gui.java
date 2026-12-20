package com.shopaholic;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

/** Мелкие помощники для интерфейсов. */
public final class Gui {
    private Gui() {}

    public interface Factory {
        GuiMenu create(int id, Inventory inv, ServerPlayer player);
    }

    public static MutableComponent text(String s, ChatFormatting color) {
        return Component.literal(s).setStyle(Style.EMPTY.withColor(color).withItalic(false));
    }

    public static ItemStack icon(Item item, Component name, Component... lore) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, name);
        if (lore.length > 0) {
            stack.set(DataComponents.LORE, new ItemLore(List.of(lore)));
        }
        return stack;
    }

    public static ItemStack filler() {
        return icon(Items.GRAY_STAINED_GLASS_PANE, Component.literal(" "));
    }

    public static void open(ServerPlayer player, String title, Factory factory) {
        player.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> factory.create(id, inv, (ServerPlayer) p),
                Component.literal(title)));
    }

    public static void say(Player player, String text, ChatFormatting color) {
        player.displayClientMessage(Component.literal(text).withStyle(color), false);
    }

    public static void sound(ServerPlayer player, SoundEvent event, float pitch) {
        player.level().playSound(null, player.blockPosition(), event, SoundSource.PLAYERS, 1.0f, pitch);
    }
}
