package com.shopaholic;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;

/** Главный экран телефона. */
public class PhoneMenu extends GuiMenu {
    public PhoneMenu(int id, Inventory inv, ServerPlayer player) {
        super(id, inv, 3, player);
        showBalance(4);

        button(10, Gui.icon(Items.CHEST, Gui.text("Магазин", ChatFormatting.AQUA),
                Gui.text("Кейсы (падают с неба) и техника", ChatFormatting.GRAY)),
                () -> later(() -> ShopMenu.open(owner)));
        button(12, Gui.icon(Items.HOPPER, Gui.text("Продать предметы", ChatFormatting.GREEN),
                Gui.text("Любой предмет можно продать", ChatFormatting.GRAY)),
                () -> later(() -> SellMenu.open(owner)));
        button(14, Gui.icon(Items.BELL, Gui.text("Игровой автомат", ChatFormatting.LIGHT_PURPLE),
                Gui.text("777 - джекпот!", ChatFormatting.GRAY)),
                () -> later(() -> SlotMenu.open(owner)));
        button(16, Gui.icon(Items.GOLD_NUGGET, Gui.text("Орёл или решка", ChatFormatting.YELLOW),
                Gui.text("Ставки: удвой или потеряй", ChatFormatting.GRAY)),
                () -> later(() -> CoinFlipMenu.open(owner)));
        button(22, Gui.icon(Items.BARRIER, Gui.text("Закрыть", ChatFormatting.RED)),
                () -> later(owner::closeContainer));
        fillAll();
    }

    public static void open(ServerPlayer player) {
        Gui.open(player, "Телефон", PhoneMenu::new);
    }
}
