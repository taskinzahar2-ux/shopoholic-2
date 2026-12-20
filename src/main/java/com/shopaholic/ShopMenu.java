package com.shopaholic;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

/** Магазин: кейсы (падают с неба) и 15 приборов. Случайные скидки каждый раз. */
public class ShopMenu extends GuiMenu {
    private static final String[] CASE_NAME = {"Бронзовый кейс", "Серебряный кейс", "Золотой кейс"};
    private static final int[] CASE_PRICE = {50, 200, 800};
    private static final Item[] CASE_ICON = {Items.BARREL, Items.IRON_BLOCK, Items.GOLD_BLOCK};
    private static final int[] CASE_SLOT = {11, 13, 15};
    private static final int[] DISCOUNTS = {0, 0, 0, 0, 10, 20, 30, 50};

    private final int[] caseDiscount = new int[3];
    private final int[] gadgetDiscount = new int[Gadget.values().length];

    public ShopMenu(int id, Inventory inv, ServerPlayer player) {
        super(id, inv, 6, player);
        RandomSource r = player.getRandom();
        for (int i = 0; i < caseDiscount.length; i++) caseDiscount[i] = DISCOUNTS[r.nextInt(DISCOUNTS.length)];
        for (int i = 0; i < gadgetDiscount.length; i++) gadgetDiscount[i] = DISCOUNTS[r.nextInt(DISCOUNTS.length)];

        showBalance(4);

        decor(10, Gui.icon(Items.PAPER, Gui.text("КЕЙСЫ", ChatFormatting.GOLD),
                Gui.text("Заказ падает с неба рядом с тобой", ChatFormatting.GRAY)));
        for (int t = 0; t < 3; t++) {
            final int tier = t;
            int price = discounted(CASE_PRICE[t], caseDiscount[t]);
            ItemStack icon = Gui.icon(CASE_ICON[t], Gui.text(CASE_NAME[t], ChatFormatting.AQUA),
                    priceLine(CASE_PRICE[t], price, caseDiscount[t]),
                    Gui.text("Нажми, чтобы заказать", ChatFormatting.GRAY));
            button(CASE_SLOT[t], icon, () -> buyCase(tier));
        }

        decor(19, Gui.icon(Items.PAPER, Gui.text("ТЕХНИКА", ChatFormatting.GOLD),
                Gui.text("У каждой вещи своя функция", ChatFormatting.GRAY)));
        Gadget[] gadgets = Gadget.values();
        for (int i = 0; i < gadgets.length; i++) {
            final Gadget g = gadgets[i];
            final int idx = i;
            int slot = 18 + (i / 5) * 9 + 2 + (i % 5);
            int price = discounted(g.price, gadgetDiscount[i]);
            ItemStack stack = new ItemStack(ModItems.gadget(g));
            stack.set(DataComponents.LORE, new ItemLore(List.<Component>of(
                    Gui.text(g.description, ChatFormatting.GRAY),
                    priceLine(g.price, price, gadgetDiscount[i]),
                    Gui.text("Нажми, чтобы купить", ChatFormatting.DARK_GRAY))));
            button(slot, stack, () -> buyGadget(g, idx));
        }

        button(45, Gui.icon(Items.ARROW, Gui.text("Назад в телефон", ChatFormatting.YELLOW)),
                () -> later(() -> PhoneMenu.open(owner)));
        button(49, Gui.icon(Items.BARRIER, Gui.text("Закрыть", ChatFormatting.RED)),
                () -> later(owner::closeContainer));
        fillAll();
    }

    private static int discounted(int base, int discount) {
        return Math.max(1, base * (100 - discount) / 100);
    }

    private static Component priceLine(int base, int price, int discount) {
        if (discount > 0) {
            return Gui.text("АКЦИЯ -" + discount + "%! Было " + base + ", стало " + price + " монет", ChatFormatting.RED);
        }
        return Gui.text("Цена: " + price + " монет", ChatFormatting.GOLD);
    }

    private void buyCase(int tier) {
        int price = discounted(CASE_PRICE[tier], caseDiscount[tier]);
        if (!Coins.spend(owner, price)) {
            Gui.say(owner, "Не хватает монет! Нужно " + price + ".", ChatFormatting.RED);
            return;
        }
        CaseDrop.order(owner, tier);
        Gui.say(owner, "Заказ оформлен! " + CASE_NAME[tier] + " упадёт с неба рядом с тобой.", ChatFormatting.GREEN);
    }

    private void buyGadget(Gadget g, int idx) {
        int price = discounted(g.price, gadgetDiscount[idx]);
        if (!Coins.spend(owner, price)) {
            Gui.say(owner, "Не хватает монет! Нужно " + price + ".", ChatFormatting.RED);
            return;
        }
        Coins.giveItem(owner, new ItemStack(ModItems.gadget(g)));
        Gui.say(owner, "Куплено: " + g.ruName + " за " + price + " монет. Спасибо за покупку!", ChatFormatting.GREEN);
    }

    public static void open(ServerPlayer player) {
        Gui.open(player, "Магазин", ShopMenu::new);
    }
}
