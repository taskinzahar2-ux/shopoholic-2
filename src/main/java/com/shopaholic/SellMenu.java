package com.shopaholic;

import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Продажа: клади предметы в верхние слоты и жми "Продать всё". Что не купили - вернётся. */
public class SellMenu extends GuiMenu {
    private static final int LAST_FREE = 44;
    private boolean updating;

    public SellMenu(int id, Inventory inv, ServerPlayer player) {
        super(id, inv, 6, player);
        setFree(0, LAST_FREE);

        button(45, Gui.icon(Items.ARROW, Gui.text("Назад в телефон", ChatFormatting.YELLOW)),
                () -> later(() -> PhoneMenu.open(owner)));
        button(47, sellIcon(0), this::sell);
        showBalance(49);
        button(53, Gui.icon(Items.BARRIER, Gui.text("Закрыть", ChatFormatting.RED)),
                () -> later(owner::closeContainer));
        fillAll();

        container.addListener(c -> {
            if (!updating) {
                updating = true;
                container.setItem(47, sellIcon(total()));
                updating = false;
            }
        });
    }

    private int total() {
        int sum = 0;
        for (int i = 0; i <= LAST_FREE; i++) {
            sum += Prices.total(container.getItem(i));
        }
        return sum;
    }

    private static ItemStack sellIcon(int total) {
        return Gui.icon(Items.EMERALD, Gui.text("Продать всё", ChatFormatting.GREEN),
                Gui.text("Получишь: +" + total + " монет", ChatFormatting.GOLD),
                Gui.text("Клади предметы в слоты выше", ChatFormatting.GRAY));
    }

    private void sell() {
        int sum = 0;
        for (int i = 0; i <= LAST_FREE; i++) {
            ItemStack s = container.getItem(i);
            int price = Prices.total(s);
            if (price > 0) {
                sum += price;
                container.setItem(i, ItemStack.EMPTY);
            }
        }
        if (sum > 0) {
            Coins.add(owner, sum);
            Gui.say(owner, "Продано! +" + sum + " монет.", ChatFormatting.GREEN);
        } else {
            Gui.say(owner, "Нечего продавать (или предметы ничего не стоят).", ChatFormatting.RED);
        }
    }

    public static void open(ServerPlayer player) {
        Gui.open(player, "Продажа предметов", SellMenu::new);
    }
}
